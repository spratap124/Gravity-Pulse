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
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.GravityShiftGame
import com.gravityshift.core.game.rendering.NeonTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MainMenuScreen(private val game: GravityShiftGame) : ScreenAdapter() {

    private val batch  = SpriteBatch()
    private val sr     = ShapeRenderer()
    private val layout = GlyphLayout()
    private var t      = 0f

    // Live HUD data — populated in show()
    private var hudLevels = 0
    private var hudStars  = 0
    private var hudWorld  = 1
    private var hudLevel  = 1

    // ── Fonts ─────────────────────────────────────────────────────────────────
    private fun mkFont(path: String, frac: Float, min: Int, max: Int): BitmapFont {
        val gen = FreeTypeFontGenerator(Gdx.files.internal(path))
        val p   = FreeTypeFontParameter().apply {
            size       = (Gdx.graphics.height * frac).toInt().coerceIn(min, max)
            characters = FreeTypeFontGenerator.DEFAULT_CHARS + "★·♥"
            minFilter  = Texture.TextureFilter.Linear
            magFilter  = Texture.TextureFilter.Linear
        }
        return gen.generateFont(p).also { gen.dispose() }
    }

    private val titleFont  = mkFont("fonts/orbitron_bold.ttf",   0.045f, 26, 82)
    private val buttonFont = mkFont("fonts/orbitron_medium.ttf", 0.037f, 23, 64)
    private val smallFont  = mkFont("fonts/orbitron_medium.ttf", 0.021f, 13, 34)
    private val tinyFont   = mkFont("fonts/orbitron_medium.ttf", 0.015f, 10, 22)

    // ── Stars ─────────────────────────────────────────────────────────────────
    private val N_STARS = 100
    private val stX   = FloatArray(N_STARS) { Math.random().toFloat() }
    private val stY   = FloatArray(N_STARS) { Math.random().toFloat() }
    private val stR   = FloatArray(N_STARS) { 0.5f + Math.random().toFloat() * 2f }
    private val stPh  = FloatArray(N_STARS) { Math.random().toFloat() * TWO_PI }
    private val stSpd = FloatArray(N_STARS) { 0.3f + Math.random().toFloat() * 2f }

    // ── Particles (float upward) ───────────────────────────────────────────────
    private val N_PRT = 38
    private val pX    = FloatArray(N_PRT) { Math.random().toFloat() }
    private val pSY   = FloatArray(N_PRT) { Math.random().toFloat() * 0.22f }
    private val pR    = FloatArray(N_PRT) { 0.8f + Math.random().toFloat() * 1.4f }
    private val pDr   = FloatArray(N_PRT) { (Math.random().toFloat() - 0.5f) * 0.05f }
    private val pDur  = FloatArray(N_PRT) { 7f + Math.random().toFloat() * 10f }
    private val pDel  = FloatArray(N_PRT) { Math.random().toFloat() * 14f }
    private val pCI   = IntArray(N_PRT)   { (Math.random() * 3).toInt() }

    // ── Input ─────────────────────────────────────────────────────────────────
    private val playBounds     = Rectangle()
    private val settingsBounds = Rectangle()
    private val inputHandler = object : InputAdapter() {
        override fun touchDown(sx: Int, sy: Int, p: Int, b: Int): Boolean {
            val x = sx.toFloat()
            val y = Gdx.graphics.height - sy.toFloat()
            if (playBounds.contains(x, y))     { game.showLevelSelect(); return true }
            if (settingsBounds.contains(x, y)) { game.showSettings();    return true }
            return false
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    override fun show() {
        Gdx.input.inputProcessor = inputHandler
        val save  = game.saveManager
        hudLevel  = save.highestUnlockedLevel
        hudLevels = (hudLevel - 1).coerceAtLeast(0)
        hudWorld  = levelToWorld(hudLevel)
        hudStars  = (1 until hudLevel).sumOf {
            save.getStars("level_${"$it".padStart(3, '0')}")
        }
    }

    override fun hide() { Gdx.input.inputProcessor = null }

    // ── Render ────────────────────────────────────────────────────────────────
    override fun render(delta: Float) {
        t += delta

        val w    = Gdx.graphics.width.toFloat()
        val h    = Gdx.graphics.height.toFloat()
        val sBot = game.safeInsets.bottom
        val sTop = game.safeInsets.top
        val sH   = h - sTop - sBot
        val cx   = w / 2f
        val bg   = NeonTheme.BG_DARK
        val mat  = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glClearColor(bg.r, bg.g, bg.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // Pre-compute layout positions — absolute fractions to avoid font-metric quirks
        val gravY    = sBot + sH * 0.510f   // "GRAVITY" baseline
        val funnY    = sBot + sH * 0.430f   // "FUNN" baseline (below GRAVITY)
        val divLineY = sBot + sH * 0.383f   // gradient divider
        val taglineY = sBot + sH * 0.362f   // tagline baseline
        val orbR     = (w * 0.115f).coerceIn(34f, 58f)
        val orbCy    = sBot + sH * 0.700f + sin(t.toDouble() * 1.57).toFloat() * 11f
        val btnW     = (w * 0.78f).coerceIn(220f, 460f)
        val btnH     = (sH * 0.088f).coerceIn(50f, 86f)
        val btnX     = (w - btnW) / 2f
        val shear    = (btnH * 0.22f).coerceIn(7f, 14f)
        val hudH     = sH * 0.102f
        val badgeH   = (sH * 0.050f).coerceIn(28f, 46f)
        val badgeW   = btnW * 0.68f
        val badgeX   = (w - badgeW) / 2f
        val badgeY2  = sBot + hudH + sH * 0.013f   // always above the HUD bar
        val setY     = sBot + sH * 0.190f
        val playY    = sBot + sH * 0.298f
        val statusH  = sH * 0.044f
        val statusY  = h - sTop - statusH

        playBounds.set(btnX, playY, btnW, btnH)
        settingsBounds.set(btnX, setY, btnW, btnH)

        sr.projectionMatrix = mat
        sr.begin(ShapeRenderer.ShapeType.Filled)

        // ── 1. Stars ──────────────────────────────────────────────────────────
        for (i in 0 until N_STARS) {
            val tw = (sin((t * stSpd[i] + stPh[i]).toDouble()).toFloat() + 1f) / 2f
            sr.color = Color(0.5f, 0.82f, 1f, 0.12f + 0.55f * tw)
            sr.circle(stX[i] * w, stY[i] * h, stR[i], 6)
        }

        // ── 2. Panning grid ───────────────────────────────────────────────────
        sr.color = NeonTheme.GRID_PRIMARY
        val gsx = w / 9f;  val gox = (t * 6f) % gsx
        var gx = gox - gsx; while (gx <= w) { sr.rect(gx, 0f, 0.6f, h); gx += gsx }
        val gsy = h / 16f; val goy = (t * 4f) % gsy
        var gy = goy - gsy; while (gy <= h) { sr.rect(0f, gy, w, 0.6f); gy += gsy }

        // ── 3. Nebula blobs (stacked semi-transparent circles) ────────────────
        for (r in 10 downTo 1) {
            sr.color = Color(0f, 0.36f, 0.58f, 0.006f * r)
            sr.circle(cx, sBot + sH * 0.72f, w * 0.62f * r / 10f, 36)
        }
        for (r in 7 downTo 1) {
            sr.color = Color(0.30f, 0f, 0.50f, 0.005f * r)
            sr.circle(w * 0.22f, sBot + sH * 0.50f, w * 0.44f * r / 7f, 36)
        }

        // ── 4. Particles ──────────────────────────────────────────────────────
        val pCols = arrayOf(Color(0f,0.96f,1f,1f), Color(0.62f,0f,1f,1f), Color(0f,1f,0.53f,1f))
        for (i in 0 until N_PRT) {
            val elapsed  = (t + pDel[i]) % pDur[i]
            val progress = elapsed / pDur[i]
            val alpha = when {
                progress < 0.10f -> progress / 0.10f * 0.45f
                progress > 0.85f -> (1f - progress) / 0.15f * 0.25f
                else             -> 0.30f
            }
            val c = pCols[pCI[i]]
            sr.color = Color(c.r, c.g, c.b, alpha)
            sr.circle((pX[i] + pDr[i] * progress) * w,
                      (pSY[i] + progress * 0.92f).coerceIn(0f, 1f) * h, pR[i], 6)
        }

        // ── 5. Vignette ───────────────────────────────────────────────────────
        for (s in 1..5) {
            sr.color = Color(bg.r, bg.g, bg.b, 0.10f * s)
            val sw = w * 0.05f * s
            sr.rect(0f, 0f, sw, h); sr.rect(w - sw, 0f, sw, h)
        }
        for (s in 1..4) {
            sr.color = Color(bg.r, bg.g, bg.b, 0.12f * s)
            val sh = h * 0.035f * s
            sr.rect(0f, 0f, w, sh); sr.rect(0f, h - sh, w, sh)
        }

        // (Corner brackets drawn AFTER status bar — see step 12b below)

        // ── 7. Orb glow halos ─────────────────────────────────────────────────
        for (g in 6 downTo 1) {
            sr.color = Color(0f, 0.68f, 1f, 0.034f * g)
            sr.circle(cx, orbCy, orbR + 12f + g * 12f, 48)
        }

        // Dual pulse rings (start inside orb, expand outward)
        for (phase in 0..1) {
            val pp = (t * 0.42f + phase * 1.19f) % 1f
            val pr = orbR * 0.85f + pp * orbR * 2.5f
            sr.color = Color(0f, 0.88f, 1f, (1f - pp) * 0.26f)
            sr.circle(cx, orbCy, pr, 52)
        }

        // Outer orbit ring — purple dotted, reverse spin 14s
        val outerR = orbR + 52f
        for (j in 0..71) {
            val ang = j * TWO_PI / 72f - t * TWO_PI / 14f
            sr.color = Color(0.52f, 0.04f, 0.88f,
                             0.10f + 0.06f * sin((ang * 4f + t).toDouble()).toFloat())
            sr.circle(cx + cos(ang.toDouble()).toFloat() * outerR,
                      orbCy + sin(ang.toDouble()).toFloat() * outerR, 1.5f, 5)
        }
        // Outer traveling dot
        val outerDotAng = -(t * TWO_PI / 14f)
        sr.color = Color(0.72f, 0.22f, 1f, 0.94f)
        sr.circle(cx + cos(outerDotAng.toDouble()).toFloat() * outerR,
                  orbCy + sin(outerDotAng.toDouble()).toFloat() * outerR, 4.2f, 12)

        // Inner orbit ring — cyan dotted, forward spin 8s
        val innerR = orbR + 28f
        for (j in 0..59) {
            val ang = j * TWO_PI / 60f + t * TWO_PI / 8f
            sr.color = Color(0f, 0.85f, 1f,
                             0.13f + 0.08f * sin((ang * 5f - t).toDouble()).toFloat())
            sr.circle(cx + cos(ang.toDouble()).toFloat() * innerR,
                      orbCy + sin(ang.toDouble()).toFloat() * innerR, 1.3f, 5)
        }
        // Inner traveling dot
        val innerDotAng = t * TWO_PI / 8f - PI.toFloat() / 2f
        sr.color = Color(0.2f, 1f, 1f, 1f)
        sr.circle(cx + cos(innerDotAng.toDouble()).toFloat() * innerR,
                  orbCy + sin(innerDotAng.toDouble()).toFloat() * innerR, 4.5f, 12)

        // Orb body — layered for 3-D look
        sr.color = Color(0f, 0.30f, 0.65f, 1f);    sr.circle(cx, orbCy, orbR + 5f, 48)
        sr.color = Color(0f, 0.70f, 0.95f, 1f);    sr.circle(cx, orbCy, orbR, 48)
        sr.color = Color(0.18f, 0.85f, 1f, 0.68f); sr.circle(cx, orbCy, orbR * 0.72f, 44)
        sr.color = Color(0.72f, 0.96f, 1f, 0.48f); sr.circle(cx - orbR * 0.22f, orbCy + orbR * 0.22f, orbR * 0.30f, 24)
        sr.color = Color(1f, 1f, 1f, 0.28f);       sr.circle(cx - orbR * 0.28f, orbCy + orbR * 0.28f, orbR * 0.10f, 12)

        // ── 8. Buttons ────────────────────────────────────────────────────────
        val pulse = 0.82f + 0.18f * sin(t.toDouble() * 2.6).toFloat()
        drawParaBtn(sr, btnX, playY, btnW, btnH, shear,
            fill    = Color(0f, 0.46f, 0.70f, 0.95f),
            border  = Color(0f, pulse, 0.52f * pulse, 1f),
            glow    = Color(0f, 0.80f, 0.40f, 0.22f * pulse),
            shimmer = true)
        drawParaBtn(sr, btnX, setY, btnW, btnH, shear,
            fill    = Color(0.04f, 0.03f, 0.13f, 0.95f),
            border  = NeonTheme.HUD_RIM_PURPLE,
            glow    = Color(0.36f, 0.12f, 0.76f, 0.13f),
            shimmer = false)

        // ── 9. Divider line (gradient approximation) ──────────────────────────
        val divHW = w * 0.26f
        val segs  = 12
        for (i in 0 until segs) {
            val frac = if (i < segs / 2) i.toFloat() / (segs / 2) else (segs - i).toFloat() / (segs / 2)
            sr.color = Color(0f, 0.96f, 1f, frac * 0.28f)
            sr.rect(cx - divHW + i * (divHW * 2f / segs), divLineY, divHW * 2f / segs + 0.5f, 1.5f)
        }

        // ── 10. World badge ───────────────────────────────────────────────────
        sr.color = Color(0f, 0.96f, 1f, 0.055f); sr.rect(badgeX, badgeY2, badgeW, badgeH)
        sr.color = Color(0f, 0.96f, 1f, 0.18f)
        sr.rect(badgeX, badgeY2, badgeW, 1.2f)
        sr.rect(badgeX, badgeY2 + badgeH - 1.2f, badgeW, 1.2f)
        sr.rect(badgeX, badgeY2, 1.2f, badgeH)
        sr.rect(badgeX + badgeW - 1.2f, badgeY2, 1.2f, badgeH)
        val dotPulse = 0.4f + 0.6f * ((sin(t.toDouble() * TWO_PI / 1.5).toFloat() + 1f) / 2f)
        val dotRadius = badgeH * 0.16f
        sr.color = Color(0f, 1f, 0.53f, dotPulse)
        sr.circle(badgeX - dotRadius - 6f, badgeY2 + badgeH / 2f, dotRadius, 10)

        // ── 11. Bottom HUD bar ────────────────────────────────────────────────
        sr.color = Color(bg.r, bg.g, bg.b * 1.7f, 0.97f); sr.rect(0f, sBot, w, hudH)
        sr.color = Color(0f, 0.96f, 1f, 0.10f); sr.rect(0f, sBot + hudH - 1.2f, w, 1.2f)
        sr.color = Color(0f, 0.96f, 1f, 0.09f)
        sr.rect(w / 3f - 0.6f,     sBot + hudH * 0.14f, 1.2f, hudH * 0.70f)
        sr.rect(2f * w / 3f - 0.6f, sBot + hudH * 0.14f, 1.2f, hudH * 0.70f)

        // ── 12. Status bar ────────────────────────────────────────────────────
        sr.color = Color(0.01f, 0.03f, 0.09f, 0.95f); sr.rect(0f, statusY, w, statusH + sTop)
        sr.color = Color(0f, 0.96f, 1f, 0.07f);       sr.rect(0f, statusY - 1f, w, 1.2f)
        for (i in 0..2) {
            val da = (sin(t.toDouble() * PI - i * 0.5).toFloat() + 1f) / 2f
            sr.color = when (i) {
                0    -> Color(0f, 0.96f, 1f,    0.3f + 0.7f * da)
                1    -> Color(0.62f, 0f, 1f,    0.3f + 0.7f * da)
                else -> Color(0f, 1f,    0.53f, 0.3f + 0.7f * da)
            }
            sr.circle(cx + (i - 1) * w * 0.038f, statusY + statusH / 2f, w * 0.012f, 10)
        }

        // ── 12b. Corner brackets (drawn on top of status bar) ─────────────────
        val bm   = w * 0.042f
        val bs   = w * 0.11f
        val bt   = (w * 0.006f).coerceAtLeast(2f)
        val bt2  = bt * 0.5f
        val brTY = statusY - bm          // just below status bar
        val brBY = sBot + hudH + bm      // just above bottom HUD
        drawBracket(sr, bm,     brTY,  bs,  -bs, bt, bt2)  // TL
        drawBracket(sr, w - bm, brTY, -bs,  -bs, bt, bt2)  // TR
        drawBracket(sr, bm,     brBY,  bs,   bs, bt, bt2)  // BL
        drawBracket(sr, w - bm, brBY, -bs,   bs, bt, bt2)  // BR
        val dotR = w * 0.013f
        sr.color = Color(0f, 0.96f, 1f, 0.70f)
        sr.circle(bm,     brTY, dotR, 12); sr.circle(bm,     brBY, dotR, 12)
        sr.color = Color(0.55f, 0.05f, 0.90f, 0.70f)
        sr.circle(w - bm, brTY, dotR, 12); sr.circle(w - bm, brBY, dotR, 12)

        sr.end()

        // ── Text pass ─────────────────────────────────────────────────────────
        batch.projectionMatrix = mat
        batch.begin()

        // Status bar
        val statusMidY = statusY + statusH / 2f + smallFont.capHeight / 2f
        smallFont.color = Color(0f, 0.96f, 1f, 0.42f)
        smallFont.draw(batch, "SYS:ONLINE", w * 0.045f, statusMidY)
        layout.setText(smallFont, "V1.0.0")
        smallFont.draw(batch, "V1.0.0", w - w * 0.045f - layout.width, statusMidY)

        // Tagline above title
        val tagText = "BEND THE LAWS. REACH THE GOAL."
        layout.setText(smallFont, tagText)
        smallFont.color = Color(0.62f, 0.76f, 0.90f, 0.44f)
        smallFont.draw(batch, tagText, cx - layout.width / 2f, sBot + sH * 0.563f)

        // "GRAVITY" — white with cyan glow shadow
        val gravText = "GRAVITY"
        layout.setText(titleFont, gravText)
        val gravX = cx - layout.width / 2f
        titleFont.color = Color(0.35f, 0.88f, 1f, 0.14f)
        titleFont.draw(batch, gravText, gravX - 3f, gravY - 3f)
        titleFont.draw(batch, gravText, gravX + 3f, gravY + 3f)
        titleFont.color = Color(0.92f, 0.97f, 1f, 1f)
        titleFont.draw(batch, gravText, gravX, gravY)

        // "FUNN" — cyan with glow shadow
        val funnText = "FUNN"
        layout.setText(titleFont, funnText)
        val funnX = cx - layout.width / 2f
        titleFont.color = Color(0f, 0.85f, 1f, 0.17f)
        titleFont.draw(batch, funnText, funnX - 3f, funnY - 3f)
        titleFont.draw(batch, funnText, funnX + 3f, funnY + 3f)
        titleFont.color = NeonTheme.UI_TITLE
        titleFont.draw(batch, funnText, funnX, funnY)

        // PLAY label
        buttonFont.color = Color(0f, 0f, 0f, 1f)
        val playLabel = "> PLAY"
        layout.setText(buttonFont, playLabel)
        buttonFont.draw(batch, playLabel, cx - layout.width / 2f, playY + btnH / 2f + layout.height / 2f)

        // SETTINGS label
        buttonFont.color = Color(0.72f, 0.50f, 1f, 1f)
        val setLabel = "SETTINGS"
        layout.setText(buttonFont, setLabel)
        buttonFont.draw(batch, setLabel, cx - layout.width / 2f, setY + btnH / 2f + layout.height / 2f)

        // World badge — single centred line
        val worldStr = "WORLD $hudWorld  ·  LVL ${"$hudLevel".padStart(2, '0')}"
        layout.setText(smallFont, worldStr)
        smallFont.color = Color(0f, 1f, 0.53f, 1f)
        smallFont.draw(batch, worldStr, cx - layout.width / 2f,
            badgeY2 + badgeH / 2f + smallFont.capHeight / 2f)

        // Bottom HUD stats
        val hudMidY = sBot + hudH * 0.52f
        val hudItems = listOf(
            "LEVELS"    to "${"$hudLevels".padStart(2, '0')}/51",
            "BEST TIME" to "--:--",
            "STARS"     to "★ ${"$hudStars".padStart(3, '0')}"
        )
        hudItems.forEachIndexed { idx, pair ->
            val (label, value) = pair
            val scx = w / 3f * idx + w / 6f
            layout.setText(tinyFont, label)
            tinyFont.color = Color(0f, 0.96f, 1f, 0.36f)
            tinyFont.draw(batch, label, scx - layout.width / 2f, hudMidY + tinyFont.lineHeight * 0.55f)
            layout.setText(smallFont, value)
            smallFont.color = Color(0f, 0.96f, 1f, 0.82f)
            smallFont.draw(batch, value, scx - layout.width / 2f, hudMidY - tinyFont.lineHeight * 0.05f)
        }

        batch.end()
    }

    // ── Corner bracket (L-shape HUD chrome) ───────────────────────────────────
    // ox,oy = corner origin; szX,szY = signed arm lengths (negative = flip direction)
    private fun drawBracket(
        sr: ShapeRenderer, ox: Float, oy: Float,
        szX: Float, szY: Float, thick: Float, thick2: Float
    ) {
        val ax = if (szX >= 0) ox else ox + szX
        val ay = if (szY >= 0) oy else oy + szY
        val absSzX = if (szX >= 0) szX else -szX
        val absSzY = if (szY >= 0) szY else -szY
        // Outer L
        sr.color = Color(0f, 0.96f, 1f, 0.35f)
        sr.rect(ax, oy - thick / 2f, absSzX, thick)           // horizontal arm
        sr.rect(ox - thick / 2f, ay, thick, absSzY)           // vertical arm
        // Inner L (shorter, dimmer)
        val inX = if (szX >= 0) ox + thick else ox - thick - absSzX * 0.6f
        val inY = if (szY >= 0) oy + thick else oy - thick - absSzY * 0.6f
        sr.color = Color(0f, 0.96f, 1f, 0.13f)
        sr.rect(inX, oy - thick2 / 2f, absSzX * 0.6f, thick2)
        sr.rect(ox - thick2 / 2f, inY, thick2, absSzY * 0.6f)
    }

    // ── Parallelogram button ───────────────────────────────────────────────────
    // Vertices: A=(x+shear,y+h) B=(x+w,y+h) C=(x+w-shear,y) D=(x,y)
    private fun drawParaBtn(
        sr: ShapeRenderer,
        x: Float, y: Float, w: Float, h: Float, shear: Float,
        fill: Color, border: Color, glow: Color, shimmer: Boolean
    ) {
        sr.color = glow;  sr.rect(x - 10f, y - 10f, w + 20f, h + 20f)
        sr.color = fill
        sr.triangle(x + shear, y + h, x + w, y + h, x, y)
        sr.triangle(x + w, y + h, x + w - shear, y, x, y)
        sr.color = border
        sr.rectLine(x + shear, y + h, x + w,         y + h, 2f)
        sr.rectLine(x,         y,     x + w - shear,  y,    2f)
        sr.rectLine(x,         y,     x + shear,      y + h, 2f)
        sr.rectLine(x + w - shear, y, x + w,          y + h, 2f)
        if (shimmer) {
            val prog  = (t * 0.33f) % 1f
            val shimX = x + prog * (w + w * 0.4f) - w * 0.2f
            val shimW = w * 0.20f
            sr.color = Color(1f, 1f, 1f, 0.07f)
            sr.triangle(shimX + shear, y + h, shimX + shimW, y + h, shimX, y)
            sr.triangle(shimX + shimW, y + h, shimX + shimW - shear, y, shimX, y)
        }
    }

    private fun levelToWorld(level: Int) = when {
        level <= 5  -> 1
        level <= 10 -> 2
        level <= 15 -> 3
        level <= 20 -> 4
        level <= 25 -> 5
        level <= 30 -> 6
        level <= 40 -> 7
        else        -> 8
    }

    override fun dispose() {
        batch.dispose()
        sr.dispose()
        titleFont.dispose()
        buttonFont.dispose()
        smallFont.dispose()
        tinyFont.dispose()
    }

    companion object {
        private val TWO_PI = (2.0 * PI).toFloat()
    }
}
