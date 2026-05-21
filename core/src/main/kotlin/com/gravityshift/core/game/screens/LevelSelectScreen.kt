package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.GravityShiftGame
import com.gravityshift.core.game.persistence.SaveManager
import com.gravityshift.core.game.rendering.NeonTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin

private enum class TileState { LOCKED, UNLOCKED, COMPLETED, PERFECT, CURRENT }

private data class LevelTile(
    val number: Int,
    val levelId: String,
    val state: TileState,
    val stars: Int,
    val bestTimeSec: Float
) {
    fun bestTimeFormatted(): String {
        if (bestTimeSec >= Float.MAX_VALUE / 2f) return ""
        val s = bestTimeSec.toInt()
        return "%02d:%02d".format(s / 60, s % 60)
    }
}

class LevelSelectScreen(
    private val game: GravityShiftGame,
    private val saveManager: SaveManager,
    private val totalLevels: Int
) : ScreenAdapter() {

    private val batch  = SpriteBatch()
    private val sr     = ShapeRenderer()
    private val layout = GlyphLayout()
    private var t      = 0f

    private fun mkFont(path: String, frac: Float, min: Int, max: Int): BitmapFont {
        val gen = FreeTypeFontGenerator(Gdx.files.internal(path))
        val p   = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            size       = (Gdx.graphics.height * frac).toInt().coerceIn(min, max)
            characters = FreeTypeFontGenerator.DEFAULT_CHARS + "★☆·"
            minFilter  = Texture.TextureFilter.Linear
            magFilter  = Texture.TextureFilter.Linear
        }
        return gen.generateFont(p).also { gen.dispose() }
    }

    private val titleFont = mkFont("fonts/orbitron_bold.ttf",   0.028f, 16, 48)
    private val numFont   = mkFont("fonts/orbitron_bold.ttf",   0.024f, 14, 40)
    private val labelFont = mkFont("fonts/orbitron_medium.ttf", 0.016f, 10, 24)
    private val starFont  = mkFont("fonts/orbitron_medium.ttf", 0.016f, 10, 22)
    private val tinyFont  = mkFont("fonts/orbitron_medium.ttf", 0.012f,  8, 16)

    // Background stars
    private val N_STARS = 80
    private val stX   = FloatArray(N_STARS) { Math.random().toFloat() }
    private val stY   = FloatArray(N_STARS) { Math.random().toFloat() }
    private val stR   = FloatArray(N_STARS) { 0.5f + Math.random().toFloat() * 1.5f }
    private val stPh  = FloatArray(N_STARS) { Math.random().toFloat() * TWO_PI }
    private val stSpd = FloatArray(N_STARS) { 0.3f + Math.random().toFloat() * 1.8f }

    // Scroll
    private var scrollY     = 0f
    private var scrollVel   = 0f
    private var maxScroll   = 0f
    private var lastTouchY  = 0f
    private var touchStartY = 0f
    private var isDragging  = false
    private var hasTouchDown = false

    private val backRect   = Rectangle()
    private val cellBounds = mutableListOf<Pair<Rectangle, LevelTile>>()
    private var levels     = listOf<LevelTile>()

    private val inputHandler = object : InputAdapter() {
        override fun touchDown(sx: Int, sy: Int, p: Int, b: Int): Boolean {
            lastTouchY = sy.toFloat(); touchStartY = sy.toFloat()
            scrollVel = 0f; isDragging = false; hasTouchDown = true
            return true
        }
        override fun touchDragged(sx: Int, sy: Int, p: Int): Boolean {
            val dy = lastTouchY - sy.toFloat()   // negate: screen-y is top-down, world-y is bottom-up
            if (!isDragging && abs(sy.toFloat() - touchStartY) > 18f) isDragging = true
            if (isDragging) { scrollY = (scrollY + dy).coerceIn(0f, maxScroll); scrollVel = dy }
            lastTouchY = sy.toFloat(); return true
        }
        override fun touchUp(sx: Int, sy: Int, p: Int, b: Int): Boolean {
            if (hasTouchDown && !isDragging) handleTap(sx.toFloat(), sy.toFloat())
            hasTouchDown = false; return true
        }
    }

    private fun handleTap(sx: Float, sy: Float) {
        val y = Gdx.graphics.height - sy
        if (backRect.contains(sx, y)) { game.showMainMenu(); return }
        for ((rect, tile) in cellBounds) {
            if (rect.contains(sx, y) && tile.state != TileState.LOCKED) {
                game.startLevel(tile.levelId); return
            }
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = inputHandler
        levels = buildLevels()
    }

    private fun buildLevels(): List<LevelTile> {
        val highest = if (game.debugMode) totalLevels else saveManager.highestUnlockedLevel
        return (1..totalLevels).map { n ->
            val id    = "level_%03d".format(n)
            val stars = saveManager.getStars(id)
            val time  = saveManager.getBestTime(id)
            val state = when {
                n > highest  -> TileState.LOCKED
                n == highest -> TileState.CURRENT
                stars == 3   -> TileState.PERFECT
                stars > 0    -> TileState.COMPLETED
                else         -> TileState.UNLOCKED
            }
            LevelTile(n, id, state, stars, time)
        }
    }

    override fun render(delta: Float) {
        t += delta

        if (!isDragging) {
            scrollVel *= 0.91f
            scrollY = (scrollY + scrollVel).coerceIn(0f, maxScroll)
            if (abs(scrollVel) < 0.4f) scrollVel = 0f
        }

        val w    = Gdx.graphics.width.toFloat()
        val h    = Gdx.graphics.height.toFloat()
        val sTop = game.safeInsets.top
        val sBot = game.safeInsets.bottom
        val mat  = Matrix4().setToOrtho2D(0f, 0f, w, h)
        val bg   = NeonTheme.BG_DARK

        Gdx.gl.glClearColor(bg.r, bg.g, bg.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // Fixed zone heights (proportional to screen height)
        val topBarH  = (h * 0.072f).coerceIn(44f, 80f)
        val bannerH  = (h * 0.044f).coerceIn(28f, 52f)
        val botHudH  = (h * 0.066f).coerceIn(40f, 72f)
        val topBarY  = h - sTop - topBarH
        val bannerY  = topBarY - bannerH
        val botHudY  = sBot
        val gridTop  = bannerY
        val gridBot  = botHudY + botHudH

        // Grid layout
        val cols   = 3
        val padH   = w * 0.026f
        val gap    = w * 0.020f
        val cellSz = (w - padH * 2f - gap * (cols - 1)) / cols
        val rows   = (totalLevels + cols - 1) / cols
        maxScroll  = ((rows * (cellSz + gap)) - (gridTop - gridBot) + gap).coerceAtLeast(0f)
        scrollY    = scrollY.coerceIn(0f, maxScroll)

        sr.projectionMatrix = mat
        sr.begin(ShapeRenderer.ShapeType.Filled)

        drawBackground(w, h)

        // ── Tile shapes ─────────────────────────────────────────────────────────
        cellBounds.clear()
        for (tile in levels) {
            val col = (tile.number - 1) % cols
            val row = (tile.number - 1) / cols
            val tx  = padH + col * (cellSz + gap)
            val ty  = gridTop - (row + 1) * (cellSz + gap) + gap + scrollY
            if (ty + cellSz < gridBot || ty > gridTop) continue
            cellBounds.add(Rectangle(tx, ty, cellSz, cellSz) to tile)
            drawTileShape(tx, ty, cellSz, tile)
        }

        // ── Fixed overlay bars ──────────────────────────────────────────────────
        // Top bar
        sr.color = Color(0.012f, 0.032f, 0.072f, 1f)
        sr.rect(0f, topBarY, w, topBarH + sTop)
        sr.color = Color(0f, 0.96f, 1f, 0.09f)
        sr.rect(0f, topBarY - 1.2f, w, 1.2f)

        // World banner
        sr.color = Color(0.010f, 0.028f, 0.065f, 1f)
        sr.rect(0f, bannerY, w, bannerH)
        sr.color = Color(0f, 0.96f, 1f, 0.08f)
        sr.rect(0f, bannerY - 1f, w, 1f)

        // Bottom HUD
        sr.color = Color(bg.r, bg.g * 1.4f, bg.b * 1.6f, 1f)
        sr.rect(0f, sBot, w, botHudH)
        sr.color = Color(0f, 0.96f, 1f, 0.10f)
        sr.rect(0f, sBot + botHudH - 1f, w, 1.2f)
        sr.color = Color(0f, 0.96f, 1f, 0.08f)
        sr.rect(w / 3f - 0.6f,      sBot + botHudH * 0.14f, 1.2f, botHudH * 0.72f)
        sr.rect(2f * w / 3f - 0.6f, sBot + botHudH * 0.14f, 1.2f, botHudH * 0.72f)

        // Back button
        val btnW = (w * 0.20f).coerceIn(52f, 110f)
        val btnH = (topBarH * 0.52f).coerceIn(20f, 36f)
        val bx   = w * 0.038f
        val by   = topBarY + topBarH / 2f - btnH / 2f
        sr.color = Color(0f, 0.96f, 1f, 0.12f)
        sr.rect(bx, by, btnW, btnH)
        sr.color = Color(0f, 0.96f, 1f, 0.40f)
        drawBorder(bx, by, btnW, btnH, 1f)
        backRect.set(bx, by, btnW, btnH)

        sr.end()

        // ── Text pass ───────────────────────────────────────────────────────────
        batch.projectionMatrix = mat
        batch.begin()

        clippedToScrollingGrid(gridBot, bannerY) {
            drawTileText(gridBot, bannerY)
        }
        drawTopBarText(w, sTop, topBarY, topBarH, bx, by, btnW, btnH)
        drawBannerText(w, bannerY, bannerH)
        drawBottomHud(w, sBot, botHudH)

        batch.end()
    }

    // ── Background ───────────────────────────────────────────────────────────────
    private fun drawBackground(w: Float, h: Float) {
        for (i in 0 until N_STARS) {
            val tw = (sin((t * stSpd[i] + stPh[i]).toDouble()).toFloat() + 1f) / 2f
            sr.color = Color(0.5f, 0.82f, 1f, 0.07f + 0.40f * tw)
            sr.circle(stX[i] * w, stY[i] * h, stR[i], 6)
        }
        sr.color = NeonTheme.GRID_PRIMARY
        val gsx = w / 9f; val gox = (t * 5f) % gsx
        var gx = gox - gsx; while (gx <= w) { sr.rect(gx, 0f, 0.6f, h); gx += gsx }
        val gsy = h / 18f; val goy = (t * 3f) % gsy
        var gy = goy - gsy; while (gy <= h) { sr.rect(0f, gy, w, 0.6f); gy += gsy }
        for (r in 8 downTo 1) {
            sr.color = Color(0f, 0.36f, 0.58f, 0.005f * r)
            sr.circle(w * 0.5f, h * 0.32f, w * 0.55f * r / 8f, 32)
        }
        for (r in 6 downTo 1) {
            sr.color = Color(0.30f, 0f, 0.50f, 0.004f * r)
            sr.circle(w * 0.80f, h * 0.68f, w * 0.38f * r / 6f, 28)
        }
        val bg = NeonTheme.BG_DARK
        for (s in 1..4) {
            sr.color = Color(bg.r, bg.g, bg.b, 0.08f * s)
            val sw = w * 0.05f * s
            sr.rect(0f, 0f, sw, h); sr.rect(w - sw, 0f, sw, h)
        }
    }

    // ── Tile shape (ShapeRenderer) ───────────────────────────────────────────────
    private fun drawTileShape(x: Float, y: Float, sz: Float, tile: LevelTile) {
        when (tile.state) {
            TileState.LOCKED -> {
                sr.color = Color(0.014f, 0.028f, 0.046f, 1f)
                sr.rect(x, y, sz, sz)
                sr.color = Color(1f, 1f, 1f, 0.05f)
                drawBorder(x, y, sz, sz, 1.2f)
            }
            TileState.UNLOCKED -> {
                sr.color = Color(0.014f, 0.044f, 0.072f, 1f)
                sr.rect(x, y, sz, sz)
                sr.color = Color(0f, 0.96f, 1f, 0.26f)
                drawBorder(x, y, sz, sz, 1.4f)
                drawCorner(x, y, sz, Color(0f, 0.96f, 1f, 0.52f))
            }
            TileState.COMPLETED -> {
                sr.color = Color(0.016f, 0.050f, 0.080f, 1f)
                sr.rect(x, y, sz, sz)
                sr.color = Color(0f, 0.96f, 1f, 0.42f)
                drawBorder(x, y, sz, sz, 1.5f)
                drawCorner(x, y, sz, Color(0f, 0.96f, 1f, 0.55f))
            }
            TileState.PERFECT -> {
                sr.color = Color(0.014f, 0.048f, 0.028f, 1f)
                sr.rect(x, y, sz, sz)
                sr.color = Color(0f, 1f, 0.53f, 0.38f)
                drawBorder(x, y, sz, sz, 1.5f)
                drawCorner(x, y, sz, Color(0f, 1f, 0.53f, 0.55f))
            }
            TileState.CURRENT -> {
                val pa = 0.16f + 0.12f * sin(t.toDouble() * PI).toFloat()
                sr.color = Color(0f, 0.96f, 1f, pa)
                sr.rect(x - 4f, y - 4f, sz + 8f, sz + 8f)
                sr.color = Color(0.018f, 0.060f, 0.090f, 1f)
                sr.rect(x, y, sz, sz)
                val ba = 0.68f + 0.28f * sin(t.toDouble() * PI).toFloat()
                sr.color = Color(0f, 0.96f, 1f, ba)
                drawBorder(x, y, sz, sz, 1.8f)
                drawCorner(x, y, sz, Color(0f, 0.96f, 1f, 0.88f))
                // NEXT badge bg
                val bw = sz * 0.38f; val bh = sz * 0.16f
                val nbx = x + sz - bw - sz * 0.06f; val nby = y + sz - bh - sz * 0.06f
                sr.color = Color(0f, 0.96f, 1f, 0.10f)
                sr.rect(nbx, nby, bw, bh)
                sr.color = Color(0f, 0.96f, 1f, 0.32f)
                drawBorder(nbx, nby, bw, bh, 0.8f)
            }
        }
    }

    private fun drawBorder(x: Float, y: Float, w: Float, h: Float, th: Float) {
        sr.rect(x, y, w, th); sr.rect(x, y + h - th, w, th)
        sr.rect(x, y, th, h); sr.rect(x + w - th, y, th, h)
    }

    private fun drawCorner(x: Float, y: Float, sz: Float, color: Color) {
        val arm = sz * 0.22f; val th = (sz * 0.032f).coerceAtLeast(1.5f)
        sr.color = color
        // Top-left L bracket
        sr.rect(x, y + sz - arm, arm, th)
        sr.rect(x, y + sz - arm, th, arm)
    }

    // ── Top bar text ─────────────────────────────────────────────────────────────
    private fun drawTopBarText(
        w: Float, @Suppress("UNUSED_PARAMETER") sTop: Float, topBarY: Float, topBarH: Float,
        bx: Float, by: Float, btnW: Float, btnH: Float,
    ) {
        val cx = w / 2f
        val barMid = topBarY + topBarH / 2f

        titleFont.color = Color(0.90f, 0.96f, 1f, 1f)
        drawCentered(titleFont, "SELECT LEVEL", cx, barMid + titleFont.capHeight * 0.38f)

        labelFont.color = Color(0f, 0.96f, 1f, 0.95f)
        drawCentered(labelFont, "< BACK", bx + btnW / 2f, by + btnH / 2f + labelFont.capHeight / 2f)
    }

    // ── Banner text ──────────────────────────────────────────────────────────────
    private fun drawBannerText(w: Float, bannerY: Float, bannerH: Float) {
        val highest = if (game.debugMode) totalLevels else saveManager.highestUnlockedLevel
        val cleared = (highest - 1).coerceIn(0, totalLevels)
        val ty = bannerY + bannerH / 2f + labelFont.capHeight / 2f

        // Measure full string to centre it
        val full = "WORLD 1 — SECTOR ALPHA   $cleared / $totalLevels CLEARED"
        layout.setText(labelFont, full)
        var x = w / 2f - layout.width / 2f

        labelFont.color = Color(0f, 0.96f, 1f, 0.44f)
        labelFont.draw(batch, "WORLD 1 — ", x, ty); x += measure(labelFont, "WORLD 1 — ")

        labelFont.color = Color(0f, 0.96f, 1f, 1f)
        labelFont.draw(batch, "SECTOR ALPHA", x, ty); x += measure(labelFont, "SECTOR ALPHA")

        // Blinking dot
        val dotPulse = 0.4f + 0.6f * ((sin(t.toDouble() * TWO_PI / 2.0).toFloat() + 1f) / 2f)
        tinyFont.color = Color(0f, 0.96f, 1f, dotPulse)
        tinyFont.draw(batch, "  ·  ", x, ty); x += measure(tinyFont, "  ·  ")

        labelFont.color = Color(0f, 0.96f, 1f, 0.44f)
        labelFont.draw(batch, "$cleared / $totalLevels CLEARED", x, ty)
    }

    // ── Tile text (clipped to scrolling strip by [clippedToScrollingGrid]) ───────
    private fun drawTileText(gridBot: Float, bannerY: Float) {
        for ((rect, tile) in cellBounds) {
            if (rect.y + rect.height < gridBot || rect.y >= bannerY) continue
            val cx = rect.x + rect.width / 2f
            val cy = rect.y + rect.height / 2f
            val sz = rect.width

            when (tile.state) {
                TileState.LOCKED -> {
                    numFont.color = Color(1f, 1f, 1f, 0.14f)
                    drawCentered(numFont, "%02d".format(tile.number), cx, cy + numFont.capHeight / 2f)
                }
                TileState.UNLOCKED -> {
                    numFont.color = Color(0.80f, 0.90f, 1f, 0.88f)
                    drawCentered(numFont, "%02d".format(tile.number), cx, cy + sz * 0.10f + numFont.capHeight / 2f)
                    drawStars(cx, cy - sz * 0.20f, 0, TileState.UNLOCKED)
                }
                TileState.COMPLETED -> {
                    numFont.color = Color(0f, 0.96f, 1f, 0.92f)
                    drawCentered(numFont, "%02d".format(tile.number), cx, cy + sz * 0.14f + numFont.capHeight / 2f)
                    drawStars(cx, cy - sz * 0.08f, tile.stars, TileState.COMPLETED)
                    if (tile.bestTimeSec < Float.MAX_VALUE / 2f) {
                        tinyFont.color = Color(0f, 0.96f, 1f, 0.40f)
                        drawCentered(tinyFont, tile.bestTimeFormatted(), cx, cy - sz * 0.30f + tinyFont.capHeight / 2f)
                    }
                }
                TileState.PERFECT -> {
                    numFont.color = Color(0f, 1f, 0.53f, 0.92f)
                    drawCentered(numFont, "%02d".format(tile.number), cx, cy + sz * 0.14f + numFont.capHeight / 2f)
                    drawStars(cx, cy - sz * 0.08f, 3, TileState.PERFECT)
                    if (tile.bestTimeSec < Float.MAX_VALUE / 2f) {
                        tinyFont.color = Color(0f, 1f, 0.53f, 0.40f)
                        drawCentered(tinyFont, tile.bestTimeFormatted(), cx, cy - sz * 0.30f + tinyFont.capHeight / 2f)
                    }
                }
                TileState.CURRENT -> {
                    val pulse = 0.82f + 0.18f * sin(t.toDouble() * PI).toFloat()
                    numFont.color = Color(1f, 1f, 1f, pulse)
                    drawCentered(numFont, "%02d".format(tile.number), cx, cy + sz * 0.10f + numFont.capHeight / 2f)
                    drawStars(cx, cy - sz * 0.20f, 0, TileState.CURRENT)
                    val bw = sz * 0.38f; val bh = sz * 0.16f
                    val nbx = rect.x + sz - bw - sz * 0.06f
                    val nby = rect.y + sz - bh - sz * 0.06f
                    tinyFont.color = Color(0f, 0.96f, 1f, 0.95f)
                    drawCentered(tinyFont, "NEXT", nbx + bw / 2f, nby + bh / 2f + tinyFont.capHeight / 2f)
                }
            }
        }
    }

    private fun drawStars(cx: Float, cy: Float, earned: Int, state: TileState) {
        val starW = measure(starFont, "★")
        val gap   = starW * 1.15f
        val startX = cx - gap
        for (i in 0..2) {
            val filled = i < earned
            starFont.color = when {
                filled && state == TileState.PERFECT -> Color(0f, 1f, 0.53f, 0.95f)
                filled -> Color(1f, 0.84f, 0.10f, 0.95f)
                else   -> Color(1f, 1f, 1f, 0.18f)
            }
            drawCentered(starFont, "★", startX + i * gap, cy + starFont.capHeight / 2f)
        }
    }

    // ── Bottom HUD text ──────────────────────────────────────────────────────────
    private fun drawBottomHud(w: Float, sBot: Float, botHudH: Float) {
        val highest   = if (game.debugMode) totalLevels else saveManager.highestUnlockedLevel
        val cleared   = (highest - 1).coerceIn(0, totalLevels)
        val totalSt   = (1..totalLevels).sumOf { saveManager.getStars("level_%03d".format(it)) }
        val bestTimeSec = (1..totalLevels)
            .map { saveManager.getBestTime("level_%03d".format(it)) }
            .filter { it < Float.MAX_VALUE / 2f }
            .minOrNull()

        val bestStr = if (bestTimeSec != null) {
            val s = bestTimeSec.toInt(); "%02d:%02d".format(s / 60, s % 60)
        } else "--:--"

        val hudTopPad = (botHudH * 0.13f).coerceIn(10f, 26f)
        val hudMidY = sBot + botHudH * 0.50f
        val items = listOf(
            "CLEARED"  to "%02d/%d".format(cleared, totalLevels),
            "STARS"    to "★ $totalSt/${totalLevels * 3}",
            "BEST RUN" to bestStr
        )
        items.forEachIndexed { idx, (label, value) ->
            val scx    = w / 3f * idx + w / 6f
            val labelY = hudMidY + labelFont.capHeight + tinyFont.lineHeight * 1.1f - hudTopPad
            val valueY = hudMidY + labelFont.capHeight * 0.2f - hudTopPad
            tinyFont.color = Color(0f, 0.96f, 1f, 0.36f)
            drawCentered(tinyFont, label, scx, labelY)
            labelFont.color = if (label == "STARS") Color(1f, 0.84f, 0.10f, 0.90f)
                              else Color(0f, 0.96f, 1f, 0.85f)
            drawCentered(labelFont, value, scx, valueY)
        }
    }

    /**
     * GL scissor in window pixels for the scrolling grid band `[gridBot .. bannerY)` (y‑up math space).
     * Level digits use baselines above tile centres, so without clipping they could paint over the sticky
     * world banner text even when drawn before the banner pass.
     */
    private inline fun clippedToScrollingGrid(gridBot: Float, bannerY: Float, crossinline draw: () -> Unit) {
        batch.flush()
        val band = bannerY - gridBot
        if (band <= 0f) {
            draw()
            return
        }
        val wPix = kotlin.math.max(1, Gdx.graphics.width)
        val hPix = kotlin.math.max(1, Gdx.graphics.height)
        val ySci = floor(gridBot.toDouble()).toInt().coerceIn(0, kotlin.math.max(0, hPix - 1))
        val hSci = ceil(band.toDouble()).toInt().coerceIn(1, hPix - ySci)
        try {
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST)
            Gdx.gl.glScissor(0, ySci, wPix, hSci)
            draw()
            batch.flush()
        } finally {
            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST)
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────
    private fun drawCentered(font: BitmapFont, text: String, cx: Float, y: Float) {
        layout.setText(font, text)
        font.draw(batch, text, cx - layout.width / 2f, y)
    }

    private fun measure(font: BitmapFont, text: String): Float {
        layout.setText(font, text); return layout.width
    }

    override fun hide()    { Gdx.input.inputProcessor = null }

    override fun dispose() {
        batch.dispose()
        sr.dispose()
        titleFont.dispose()
        numFont.dispose()
        labelFont.dispose()
        starFont.dispose()
        tinyFont.dispose()
    }

    companion object {
        private val TWO_PI = (2.0 * PI).toFloat()
    }
}
