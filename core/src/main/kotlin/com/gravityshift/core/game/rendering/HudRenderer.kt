package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Application
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.game.config.SafeInsets
import com.gravityshift.core.game.gravity.GravityDirection
import com.gravityshift.core.game.layout.GameLayout
import com.gravityshift.core.game.layout.HudLayoutContext
import com.gravityshift.core.game.state.GameSession
import com.gravityshift.core.game.state.GameState
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class HudButton {
    PAUSE,
    RESUME,
    RETRY,
    RESTART,
    NEXT_LEVEL,
    BACK_TO_MENU
}

data class HudLevelInfo(
    val levelName: String,
    val levelNumber: Int,
    val worldNumber: Int,
    val parSwipes: Int,
    val stars: Int
)

class HudRenderer {

    private val batch = SpriteBatch()
    private val sr = ShapeRenderer().apply { setAutoShapeType(true) }
    private var titleFont: BitmapFont = BitmapFont()
    private var labelFont: BitmapFont = BitmapFont()
    private var smallFont: BitmapFont = BitmapFont()
    private var bigTitleFont: BitmapFont = BitmapFont()
    private var btnFont: BitmapFont = BitmapFont()
    private val layout = GlyphLayout()

    private var orbitronAttempted = false

    private val restartTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/btn_restart.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val topHudBgTexture: Texture? = loadTopHudBackgroundTexture()

    private val pauseButtonTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/pause_button.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    /** Points +Y when rotation = 0; see [renderGravityDirectionIcon]. */
    private val gravityDirectionIconTexture: Texture? = loadGravityDirectionIcon()

    private val buttonBounds = mutableMapOf<HudButton, Rectangle>()
    private var hudAnimTime = 0f

    fun hitTest(screenX: Float, screenY: Float): HudButton? {
        val y = Gdx.graphics.height - screenY
        for ((button, rect) in buttonBounds.entries.toList()) {
            if (rect.contains(screenX, y)) return button
        }
        return null
    }

    fun render(session: GameSession, info: HudLevelInfo, ctx: HudLayoutContext) {
        buttonBounds.clear()
        hudAnimTime += Gdx.graphics.deltaTime.coerceAtMost(0.083f)
        ensureOrbitronFonts(ctx.uiScale)
        applyFontScales(ctx.uiScale)

        val w = ctx.screenWidth
        val h = ctx.screenHeight
        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        try {
            if (session.state == GameState.PLAYING || session.state == GameState.PAUSED ||
                session.state == GameState.GAME_OVER || session.state == GameState.LEVEL_COMPLETE) {
                renderTopBar(matrix, session, info, ctx)
                renderBottomBar(matrix, info, ctx)
            }

            when (session.state) {
                GameState.PAUSED -> renderPausedOverlay(matrix, ctx)
                GameState.GAME_OVER -> renderGameOverOverlay(matrix, ctx)
                GameState.LEVEL_COMPLETE -> renderLevelCompleteOverlay(matrix, session, ctx)
                else -> {}
            }
        } finally {
            if (batch.isDrawing) {
                runCatching { batch.end() }
            }
            if (sr.isDrawing) {
                runCatching { sr.end() }
            }
        }
    }

    fun render(session: GameSession, info: HudLevelInfo) {
        val sw = Gdx.graphics.width
        val sh = Gdx.graphics.height
        val (_, ctx) = GameLayout.compute(
            sw, sh, Gdx.graphics.density, SafeInsets(), 36f, 64f
        )
        render(session, info, ctx)
    }

    fun render(session: GameSession, levelName: String, parSwipes: Int) {
        render(session, HudLevelInfo(levelName, 1, 1, parSwipes, 0))
    }

    /**
     * Desktop/iOS: loads Orbitron via FreeType. **Android:** skipped — gdx-freetype + variable TTFs are a
     * common source of native crashes; HUD uses the default LibGDX bitmap font there.
     */
    private fun ensureOrbitronFonts(uiScale: Float) {
        if (orbitronAttempted) return
        if (Gdx.app.type == Application.ApplicationType.Android) {
            orbitronAttempted = true
            return
        }

        val file = Gdx.files.internal(ORBITRON_VARIABLE)
        if (!file.exists()) {
            orbitronAttempted = true
            return
        }

        val gen = try {
            FreeTypeFontGenerator(file)
        } catch (t: Throwable) {
            Gdx.app.error(TAG, "FreeType generator failed for Orbitron", t)
            orbitronAttempted = true
            return
        }

        val chars = FreeTypeFontGenerator.DEFAULT_CHARS + ORBITRON_EXTRA_CHARS
        val d = Gdx.graphics.density.coerceIn(1f, 4f)
        val u = uiScale.coerceIn(0.92f, 1.2f)

        fun pixelSize(mult: Float): Int =
            (17f * mult * u * sqrt(d)).toInt().coerceIn(11, 56)

        fun param(mult: Float) = FreeTypeFontParameter().apply {
            size = pixelSize(mult)
            characters = chars
            incremental = true
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }

        val built = mutableListOf<BitmapFont>()
        try {
            built.add(gen.generateFont(param(1.42f)))
            built.add(gen.generateFont(param(1.12f)))
            built.add(gen.generateFont(param(0.70f)))
            built.add(gen.generateFont(param(1.62f)))
            built.add(gen.generateFont(param(0.96f)))
            titleFont.dispose()
            labelFont.dispose()
            smallFont.dispose()
            bigTitleFont.dispose()
            btnFont.dispose()
            titleFont = built[0]
            labelFont = built[1]
            smallFont = built[2]
            bigTitleFont = built[3]
            btnFont = built[4]
            built.clear()
        } catch (t: Throwable) {
            built.forEach { it.dispose() }
            Gdx.app.error(TAG, "Orbitron font generation failed", t)
        } finally {
            gen.dispose()
            orbitronAttempted = true
        }
    }

    /** Uniform scale for ui density; relative emphasis uses temporary setScale multipliers in draw methods. */
    private fun applyFontScales(uiScale: Float) {
        val u = uiScale.coerceIn(0.92f, 1.2f)
        titleFont.data.setScale(u)
        labelFont.data.setScale(u)
        smallFont.data.setScale(u)
        bigTitleFont.data.setScale(u)
        btnFont.data.setScale(u)
    }

    private fun pulse01(t: Float, hz: Float): Float =
        sin(t * hz * Math.PI.toFloat() * 2f) * 0.5f + 0.5f

    /** Single command strip: dark layered panel, minimal outline; accent toward gameplay edge. */
    private fun renderCommandStripBase(
        x: Float, y: Float, w: Float, h: Float, s: Float,
        accentTowardTop: Boolean,
        breath: Float
    ) {
        sr.color = NeonTheme.HUD_PANEL_BASE
        sr.rect(x, y, w, h)
        sr.color = Color(NeonTheme.HUD_PANEL_RISE.r, NeonTheme.HUD_PANEL_RISE.g, NeonTheme.HUD_PANEL_RISE.b, 0.38f)
        if (accentTowardTop) {
            sr.rect(x, y + h * 0.45f, w, h * 0.55f)
        } else {
            sr.rect(x, y, w, h * 0.55f)
        }
        val edgeA = 0.11f + 0.12f * breath
        val edgeH = max(1.8f, 2.2f * s)
        sr.color = Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, edgeA * 0.55f)
        if (accentTowardTop) {
            sr.rect(x, y + h - edgeH, w, edgeH)
        } else {
            sr.rect(x, y, w, edgeH)
        }
        sr.color = Color(NeonTheme.HUD_RIM_CYAN.r, NeonTheme.HUD_RIM_CYAN.g, NeonTheme.HUD_RIM_CYAN.b, edgeA)
        if (accentTowardTop) {
            sr.rect(x, y + h - edgeH * 0.55f, w, edgeH * 0.55f)
        } else {
            sr.rect(x, y, w, edgeH * 0.55f)
        }
    }

    /**
     * Logical regions for the top HUD: left 24% · center 40% · right 24% with equal gutters
     * spanning the inner width (after horizontal padding). All positions derive from these bounds.
     */
    private data class TopHudZones(
        val leftX: Float,
        val leftW: Float,
        val centerX: Float,
        val centerW: Float,
        val rightX: Float,
        val rightW: Float
    ) {
        companion object {
            private const val LEFT_FRAC = 0.24f
            private const val CENTER_FRAC = 0.40f
            private const val RIGHT_FRAC = 0.24f

            fun fromBar(hudX: Float, hudW: Float, barH: Float): TopHudZones {
                val padH = barH * 0.06f
                val innerW = (hudW - 2f * padH).coerceAtLeast(40f)
                val g = (1f - LEFT_FRAC - CENTER_FRAC - RIGHT_FRAC) * 0.5f * innerW
                val lw = LEFT_FRAC * innerW
                val cw = CENTER_FRAC * innerW
                val rw = RIGHT_FRAC * innerW
                val lx = hudX + padH
                val cx = lx + lw + g
                val rx = cx + cw + g
                return TopHudZones(lx, lw, cx, cw, rx, rw)
            }
        }
    }

    // ─── TOP BAR — unified modular command bar ──────────────────────────────────

    private fun renderTopBar(matrix: Matrix4, session: GameSession, info: HudLevelInfo, ctx: HudLayoutContext) {
        val s = ctx.uiScale
        val d = Gdx.graphics.density.coerceAtLeast(0.75f)
        val barH = ctx.topBarHeightPx
        val topBarBottom = ctx.topHudRectBottomY
        val hudX = ctx.topBarContentX
        val hudW = ctx.topBarContentW
        val z = TopHudZones.fromBar(hudX, hudW, barH)
        val breath = pulse01(hudAnimTime, 0.33f)
        val u = ctx.uiScale.coerceIn(0.92f, 1.2f)
        val barMidY = topBarBottom + barH * 0.5f

        val titleStr = info.levelName.uppercase()
        val titleCx = z.centerX + z.centerW * 0.5f

        val padLZ = barH * 0.06f
        val iconLo = 24f * d
        val iconHi = min(barH * 0.42f, z.leftW * 0.72f)
        val iconDiameter = (barH * 0.34f).coerceIn(min(iconLo, iconHi), max(iconLo, iconHi))
        val gravR = iconDiameter * 0.5f
        val gravCx = z.leftX + padLZ + gravR
        val gravCy = barMidY
        val gravTexRadius = (iconDiameter / 4.05f).coerceAtLeast(1f)

        val pausePlay = session.state == GameState.PLAYING
        val padSide = barH * 0.06f
        val pauseSize = if (pausePlay) {
            val pauseLo = max(36f * d, ctx.minTouchPx * 0.72f)
            val pauseHi = min(barH * 0.5f, z.rightW * 0.85f)
            (barH * 0.42f).coerceIn(min(pauseLo, pauseHi), max(pauseLo, pauseHi))
        } else 0f
        val timerPauseGap = barH * 0.065f
        var pauseX = 0f
        var pauseY = 0f
        if (pausePlay) {
            pauseX = z.rightX + z.rightW - padSide - pauseSize
            pauseY = barMidY - pauseSize * 0.5f
            val padTouch = max(4f * s, (ctx.minTouchPx - pauseSize) / 2f)
            buttonBounds[HudButton.PAUSE] = Rectangle(
                pauseX - padTouch, pauseY - padTouch,
                pauseSize + padTouch * 2f, pauseSize + padTouch * 2f
            )
        }

        val timerAreaLeft = z.rightX + padSide
        val timerAreaRight = if (pausePlay) pauseX - timerPauseGap else z.rightX + z.rightW - padSide
        val timerCx = (timerAreaLeft + timerAreaRight) * 0.5f
        val timerMidY = barMidY

        val titleBandW = z.centerW * 0.88f
        val titleBandX = z.centerX + (z.centerW - titleBandW) * 0.5f
        val titleBandH = min(barH - barH * 0.12f, barH * 0.78f)
        val titleBandY = topBarBottom + barH - titleBandH - barH * 0.06f

        // Text scale from bar height (px); bar already reflects density — avoid extra /d damping.
        val textK = 18f
        var titleScale = (u * barH * 0.38f / textK).coerceIn(1.05f, 2.65f)
        titleFont.data.setScale(titleScale)
        layout.setText(titleFont, titleStr)
        val maxTitleW = z.centerW * 0.9f
        while (layout.width > maxTitleW && titleScale > u * 0.82f) {
            titleScale -= 0.04f * u
            titleFont.data.setScale(titleScale)
            layout.setText(titleFont, titleStr)
        }
        val titleBaseline = barMidY + layout.height * 0.38f
        val dotsAboveY = titleBaseline + layout.height * 0.95f + barH * 0.1f

        val useArtBanner = topHudBgTexture != null

        batch.projectionMatrix = matrix
        batch.begin()
        batch.setColor(1f, 1f, 1f, 1f)
        if (useArtBanner) {
            topHudBgTexture?.let { tex -> batch.draw(tex, hudX, topBarBottom, hudW, barH) }
        }
        batch.end()

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        if (!useArtBanner) {
            renderCommandStripBase(hudX, topBarBottom, hudW, barH, s, accentTowardTop = false, breath = breath)
            val divA = 0.045f + 0.02f * breath
            sr.color = Color(1f, 1f, 1f, divA)
            val divW = max(1f, s * 0.75f)
            sr.rect(z.centerX - 0.5f * divW, topBarBottom + barH * 0.12f, divW, barH * 0.76f)
            sr.rect(z.rightX - 0.5f * divW, topBarBottom + barH * 0.12f, divW, barH * 0.76f)
        }

        if (gravityDirectionIconTexture == null) {
            renderGravityIndicatorDisc(gravCx, gravCy, gravR)
            renderGravityIndicatorProceduralArrow(session.gravityDirection, gravCx, gravCy, gravR)
        }

        if (!useArtBanner) {
            if (pausePlay) {
                renderPauseIntegrated(pauseX, pauseY, pauseSize, s, breath)
            }

            sr.color = Color(0.07f, 0.06f, 0.14f, 0.52f)
            sr.rect(titleBandX, titleBandY, titleBandW, titleBandH)
            sr.color = Color(
                NeonTheme.HUD_GLOW_PURPLE_SOFT.r,
                NeonTheme.HUD_GLOW_PURPLE_SOFT.g,
                NeonTheme.HUD_GLOW_PURPLE_SOFT.b,
                0.12f + 0.06f * breath
            )
            sr.rect(titleBandX, titleBandY + titleBandH - max(2f, 2f * s), titleBandW, max(2f, 2f * s))

            val scanW = barH * 0.42f
            val scanTravel = titleBandW - scanW - barH * 0.12f
            val scanX = titleBandX + barH * 0.06f + (floor((hudAnimTime * 38f) % max(1f, scanTravel + 1f)))
            sr.color = Color(
                NeonTheme.HUD_RIM_CYAN.r,
                NeonTheme.HUD_RIM_CYAN.g,
                NeonTheme.HUD_RIM_CYAN.b,
                0.18f + 0.12f * pulse01(hudAnimTime, 0.9f)
            )
            sr.rect(scanX, titleBandY + barH * 0.08f, scanW, max(1f, barH * 0.022f))
        } else {
            if (pausePlay && pauseButtonTexture == null) {
                renderPauseIntegrated(pauseX, pauseY, pauseSize, s, breath)
            }
        }

        if (!useArtBanner) {
            val accentY = topBarBottom + barH * 0.13f
            val accA = 0.32f + 0.22f * breath
            val accentHalfW = barH * 1.35f
            sr.color = Color(NeonTheme.HUD_RIM_CYAN.r, NeonTheme.HUD_RIM_CYAN.g, NeonTheme.HUD_RIM_CYAN.b, accA * 0.65f)
            sr.rect(titleCx - accentHalfW, accentY, accentHalfW * 2f, max(1.1f, barH * 0.028f))
            sr.color = Color(NeonTheme.HUD_RIM_CYAN.r, NeonTheme.HUD_RIM_CYAN.g, NeonTheme.HUD_RIM_CYAN.b, 0.88f + 0.12f * pulse01(hudAnimTime, 1.2f))
            sr.circle(titleCx, accentY + max(0.75f, barH * 0.017f), max(3f, barH * 0.065f), 16)
        }

        sr.end()

        batch.projectionMatrix = matrix
        batch.begin()
        batch.setColor(1f, 1f, 1f, 1f)
        gravityDirectionIconTexture?.let { tex ->
            renderGravityDirectionIcon(batch, session.gravityDirection, gravCx, gravCy, gravTexRadius, tex)
        }
        if (pausePlay) {
            pauseButtonTexture?.let { tex ->
                batch.draw(tex, pauseX, pauseY, pauseSize, pauseSize)
            }
        }

        smallFont.data.setScale((u * barH * 0.30f / textK).coerceIn(1.0f, 2.0f))
        renderMissionDots(info.stars, titleCx, dotsAboveY, s, barH)

        titleFont.data.setScale(titleScale)
        titleFont.color = NeonTheme.HUD_TEXT_PRIMARY
        layout.setText(titleFont, titleStr)
        titleFont.draw(batch, titleStr, titleCx - layout.width * 0.5f, titleBaseline)

        val totalSec = session.timerSec.toInt().coerceAtLeast(0)
        val timerStr = "%02d:%02d".format(totalSec / 60, totalSec % 60)
        val warn = session.timerSec
        val timerCol = when {
            warn < 5f -> NeonTheme.HUD_CRITICAL.cpy().lerp(NeonTheme.HUD_WARNING, pulse01(hudAnimTime, 2.8f))
            warn < 10f -> NeonTheme.HUD_WARNING
            else -> NeonTheme.HUD_TEXT_PRIMARY
        }
        val timerScale = (u * barH * 0.32f / textK).coerceIn(1.0f, 2.45f)
        labelFont.data.setScale(timerScale)
        labelFont.color = timerCol
        layout.setText(labelFont, timerStr)
        labelFont.draw(batch, timerStr, timerCx - layout.width * 0.5f, timerMidY + layout.height * 0.5f)

        val swipeColX = gravCx + gravR + barH * 0.065f
        val swipeValStr = "${session.swipeCount}"
        val swipeLblScale = (u * barH * 0.27f / textK).coerceIn(0.95f, 2.15f)
        val swipeValScale = (u * barH * 0.30f / textK).coerceIn(1.0f, 2.25f)
        labelFont.data.setScale(swipeValScale)
        labelFont.color = NeonTheme.HUD_TEXT_PRIMARY
        layout.setText(labelFont, swipeValStr)
        val hNum = layout.height
        labelFont.data.setScale(swipeLblScale)
        layout.setText(labelFont, "SWIPES")
        val hLbl = layout.height
        val swipeLineGap = barH * 0.028f
        val numBaseline = barMidY - (hLbl + swipeLineGap + hNum) * 0.5f + hNum * 0.32f
        val lblBaseline = numBaseline + hNum + swipeLineGap + hLbl * 0.3f

        labelFont.data.setScale(swipeValScale)
        labelFont.draw(batch, swipeValStr, swipeColX, numBaseline)
        labelFont.data.setScale(swipeLblScale)
        labelFont.color = NeonTheme.HUD_TEXT_PRIMARY
        labelFont.draw(batch, "SWIPES", swipeColX, lblBaseline)

        applyFontScales(ctx.uiScale)
        smallFont.color = NeonTheme.HUD_TEXT_MUTED

        batch.end()
    }

    private fun renderGravityIndicatorDisc(cx: Float, cy: Float, radius: Float) {
        val k = (radius / 28f).coerceIn(0.85f, 1.35f)
        sr.color = Color(0.035f, 0.04f, 0.1f, 0.95f)
        sr.circle(cx, cy, radius + 3f * k, 24)

        sr.color = Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, 0.35f)
        sr.circle(cx, cy, radius + 1.2f * k, 24)

        sr.color = Color(0.04f, 0.045f, 0.11f, 1f)
        sr.circle(cx, cy, radius - 1f * k, 24)
    }

    /** Fallback when art is missing: procedural triangle, same directions as before. */
    private fun renderGravityIndicatorProceduralArrow(direction: GravityDirection, cx: Float, cy: Float, radius: Float) {
        val k = (radius / 28f).coerceIn(0.85f, 1.35f)
        sr.color = Color(NeonTheme.HUD_RIM_CYAN.r, NeonTheme.HUD_RIM_CYAN.g, NeonTheme.HUD_RIM_CYAN.b, 0.95f)
        val angle = when (direction) {
            GravityDirection.DOWN -> -Math.PI.toFloat() / 2f
            GravityDirection.UP -> Math.PI.toFloat() / 2f
            GravityDirection.LEFT -> Math.PI.toFloat()
            GravityDirection.RIGHT -> 0f
        }
        val arrowLen = radius * 0.68f
        val tipX = cx + cos(angle) * arrowLen
        val tipY = cy + sin(angle) * arrowLen
        val perp = 8f * k
        val perpX = -sin(angle) * perp
        val perpY = cos(angle) * perp

        sr.triangle(
            cx - cos(angle) * 7f * k + perpX, cy - sin(angle) * 7f * k + perpY,
            cx - cos(angle) * 7f * k - perpX, cy - sin(angle) * 7f * k - perpY,
            tipX, tipY
        )
    }

    /** Texture default orientation: **up** (+Y). LibGDX [rotation] is degrees CCW. */
    private fun renderGravityDirectionIcon(
        batch: SpriteBatch,
        direction: GravityDirection,
        cx: Float,
        cy: Float,
        radius: Float,
        tex: Texture
    ) {
        val rotDeg = when (direction) {
            GravityDirection.UP -> 0f
            GravityDirection.LEFT -> 90f
            GravityDirection.DOWN -> 180f
            GravityDirection.RIGHT -> -90f
        }
        val tw = tex.width.toFloat()
        val th = tex.height.toFloat()
        val maxSide = radius * 4.05f
        val (drawW, drawH) = if (tw >= th) {
            maxSide to maxSide * (th / tw)
        } else {
            maxSide * (tw / th) to maxSide
        }
        val x = cx - drawW * 0.5f
        val y = cy - drawH * 0.5f
        val ox = drawW * 0.5f
        val oy = drawH * 0.5f
        batch.draw(tex, x, y, ox, oy, drawW, drawH, 1f, 1f, rotDeg, 0, 0, tex.width, tex.height, false, false)
    }

    private fun renderPauseIntegrated(x: Float, y: Float, size: Float, s: Float, breath: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        val dim = NeonTheme.HUD_GLOW_CYAN_SOFT.cpy()
        dim.a = 0.12f + 0.1f * breath
        sr.color = dim
        sr.circle(cx, cy, size * 0.36f, 16)

        sr.color = Color(NeonTheme.HUD_TEXT_PRIMARY.r, NeonTheme.HUD_TEXT_PRIMARY.g, NeonTheme.HUD_TEXT_PRIMARY.b, 0.9f)
        val barW = max(2.8f, 3.2f * s)
        val barH = 12.5f * s
        val gap = 3f * s
        sr.rect(cx - gap - barW, cy - barH / 2f, barW, barH)
        sr.rect(cx + gap, cy - barH / 2f, barW, barH)
    }

    private fun renderMissionDots(earned: Int, cx: Float, y: Float, s: Float, barH: Float) {
        val spacing = max(12f * s, barH * 0.17f)
        for (i in 0 until 3) {
            val filled = i < earned
            val ph = pulse01(hudAnimTime + i * 0.37f, 0.65f)
            val c = if (filled) {
                NeonTheme.HUD_RIM_PURPLE.cpy().lerp(NeonTheme.HUD_GLOW_PURPLE_SOFT, ph * 0.42f)
            } else {
                Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, 0.32f)
            }
            smallFont.color = c
            layout.setText(smallFont, if (filled) "\u25CF" else "\u25CB")
            val sx = cx + (i - 1) * spacing
            smallFont.draw(batch, layout, sx - layout.width / 2f, y + layout.height * 0.35f)
        }
    }

    // ─── BOTTOM BAR ───────────────────────────────────────────────────────────────

    private fun renderBottomBar(matrix: Matrix4, info: HudLevelInfo, ctx: HudLayoutContext) {
        val s = ctx.uiScale
        val barH = ctx.bottomBarHeightPx
        val barBottom = ctx.bottomHudRectBottomY
        val moduleX = ctx.moduleContentX
        val moduleW = ctx.moduleContentW
        val breath = pulse01(hudAnimTime + 0.5f, 0.29f)

        val pad = 10f * s
        val restartHitW = max(52f * s, ctx.minTouchPx * 1.08f).coerceAtMost(moduleW * 0.26f)
        val restartX = moduleX + moduleW - pad - restartHitW

        val leftStripEnd = moduleX + 76f * s
        val innerRight = restartX - 8f * s
        val maxPod = (innerRight - leftStripEnd - 10f * s).coerceAtLeast(88f * s)
        val levelPodW = min(min(200f * s, moduleW * 0.38f), maxPod)
        val levelPodX = leftStripEnd + (innerRight - leftStripEnd - levelPodW) / 2f
        val capH = (barH - 12f * s).coerceAtLeast(20f * s)
        val capY = barBottom + (barH - capH) / 2f

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        renderCommandStripBase(moduleX, barBottom, moduleW, barH, s, accentTowardTop = true, breath = breath)

        sr.color = Color(1f, 1f, 1f, 0.04f + 0.02f * breath)
        sr.rect(moduleX + moduleW * 0.32f - 0.5f * s, barBottom + barH * 0.14f, max(1f, s * 0.75f), barH * 0.72f)
        sr.rect(restartX - 0.5f * s, barBottom + barH * 0.14f, max(1f, s * 0.75f), barH * 0.72f)

        sr.color = Color(0.055f, 0.04f, 0.12f, 0.78f)
        sr.rect(levelPodX, capY, levelPodW, capH)
        sr.color = Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, 0.22f + 0.1f * breath)
        sr.rect(levelPodX, capY, levelPodW, max(2f, 2f * s))
        sr.color = Color(NeonTheme.HUD_GLOW_PURPLE_SOFT.r, NeonTheme.HUD_GLOW_PURPLE_SOFT.g, NeonTheme.HUD_GLOW_PURPLE_SOFT.b, 0.2f)
        sr.rect(levelPodX, capY + capH - max(2.5f, 2.8f * s), levelPodW, max(2.5f, 2.8f * s))

        val restartVisW = min(50f * s, restartHitW * 0.72f)
        val restartVisH = capH * 0.78f
        val restartVisX = restartX + (restartHitW - restartVisW) / 2f
        val restartVisY = capY + (capH - restartVisH) / 2f
        sr.color = Color(0.045f, 0.045f, 0.09f, 0.75f)
        sr.rect(restartVisX, restartVisY, restartVisW, restartVisH)
        sr.color = Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, 0.14f)
        sr.rect(restartVisX, restartVisY + restartVisH - max(1.2f, 1.4f * s), restartVisW, max(1.2f, 1.4f * s))

        val wx = moduleX + pad + 2f * s
        val globeCx = wx + 10f * s
        val globeCy = capY + capH / 2f
        val globeR = 7f * s
        sr.color = Color(NeonTheme.HUD_RIM_PURPLE.r, NeonTheme.HUD_RIM_PURPLE.g, NeonTheme.HUD_RIM_PURPLE.b, 0.45f)
        sr.circle(globeCx, globeCy, globeR + 1f, 12)
        sr.color = Color(0.04f, 0.045f, 0.1f, 1f)
        sr.circle(globeCx, globeCy, globeR, 12)

        sr.end()

        buttonBounds[HudButton.RESTART] = Rectangle(restartX, barBottom, restartHitW, barH)

        batch.projectionMatrix = matrix
        batch.begin()

        val u = ctx.uiScale.coerceIn(0.92f, 1.2f)

        val worldPadLeft = wx + 22f * s
        smallFont.color = NeonTheme.HUD_TEXT_MUTED
        smallFont.data.setScale(u * 0.98f)
        val worldTag = "WORLD"
        layout.setText(smallFont, worldTag)
        smallFont.draw(batch, worldTag, worldPadLeft, capY + capH * 0.66f)

        labelFont.data.setScale(u * 1.08f)
        labelFont.color = Color(NeonTheme.HUD_TEXT_PRIMARY.r, NeonTheme.HUD_TEXT_PRIMARY.g, NeonTheme.HUD_TEXT_PRIMARY.b, 0.92f)
        val worldNum = info.worldNumber.toString()
        layout.setText(labelFont, worldNum)
        labelFont.draw(batch, worldNum, worldPadLeft, capY + capH * 0.38f)

        titleFont.data.setScale(u * 1.28f)
        val lvlNum = "%02d".format(info.levelNumber)
        titleFont.color = NeonTheme.HUD_MISSION.cpy().lerp(NeonTheme.HUD_RIM_CYAN, 0.12f + 0.08f * breath)
        layout.setText(titleFont, lvlNum)
        titleFont.draw(batch, lvlNum, levelPodX + (levelPodW - layout.width) / 2f, capY + capH * 0.72f)

        applyFontScales(ctx.uiScale)
        smallFont.color = NeonTheme.HUD_TEXT_MUTED
        smallFont.data.setScale(u * 0.96f)
        val lvLbl = "LEVEL"
        layout.setText(smallFont, lvLbl)
        smallFont.draw(batch, lvLbl, levelPodX + (levelPodW - layout.width) / 2f, capY + capH * 0.38f)

        restartTexture?.let { tex ->
            val ih = restartVisH * 0.52f
            val iw = min(ih * (tex.width.toFloat() / tex.height.toFloat()), restartVisW * 0.62f)
            val ix = restartVisX + (restartVisW - iw) / 2f
            val iy = restartVisY + (restartVisH - ih) / 2f
            batch.setColor(1f, 1f, 1f, 0.72f)
            batch.draw(tex, ix, iy, iw, ih)
            batch.setColor(1f, 1f, 1f, 1f)
        }

        batch.end()
    }

    private fun renderDimmedBackground(matrix: Matrix4, w: Float, h: Float) {
        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)
        sr.color = NeonTheme.UI_OVERLAY_DIM
        sr.rect(0f, 0f, w, h)
        sr.end()
    }

    private fun overlayButtonSize(ctx: HudLayoutContext): Pair<Float, Float> {
        val s = ctx.uiScale
        val btnW = (268f * s).coerceIn(ctx.minTouchPx * 3f, 320f * s)
        val btnH = max(52f * s, ctx.minTouchPx)
        return btnW to btnH
    }

    private fun renderPausedOverlay(matrix: Matrix4, ctx: HudLayoutContext) {
        val w = ctx.screenWidth
        val h = ctx.screenHeight
        renderDimmedBackground(matrix, w, h)

        val (btnW, btnH) = overlayButtonSize(ctx)
        val cx = max(12f * ctx.uiScale, (w - btnW) / 2f - 36f * ctx.uiScale)
        val gap = 18f * ctx.uiScale

        val resumeY = h / 2f + gap
        val backY = h / 2f - btnH - gap * 0.35f

        drawOverlayButton(matrix, cx, resumeY, btnW, btnH, "RESUME", HudButton.RESUME,
            NeonTheme.UI_BUTTON_PRIMARY, NeonTheme.UI_BUTTON_ACCENT, ctx)
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f), ctx)

        batch.projectionMatrix = matrix
        batch.begin()
        val ou = ctx.uiScale.coerceIn(0.92f, 1.2f)
        bigTitleFont.data.setScale(ou * 1.22f)
        bigTitleFont.color = NeonTheme.UI_TITLE
        layout.setText(bigTitleFont, "PAUSED")
        bigTitleFont.draw(batch, "PAUSED", (w - layout.width) / 2f, h / 2f + btnH + gap * 3f)
        batch.end()
    }

    private fun renderGameOverOverlay(matrix: Matrix4, ctx: HudLayoutContext) {
        val w = ctx.screenWidth
        val h = ctx.screenHeight
        renderDimmedBackground(matrix, w, h)

        val (btnW, btnH) = overlayButtonSize(ctx)
        val cx = (w - btnW) / 2f
        val gap = 16f * ctx.uiScale

        val retryY = h / 2f + gap * 0.25f
        val backY = h / 2f - btnH - gap * 1.1f

        drawOverlayButton(matrix, cx, retryY, btnW, btnH, "RETRY", HudButton.RETRY,
            NeonTheme.UI_BUTTON_DANGER, Color(0.7f, 0.1f, 0.2f, 1f), ctx)
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f), ctx)

        batch.projectionMatrix = matrix
        batch.begin()
        val ou = ctx.uiScale.coerceIn(0.92f, 1.2f)
        bigTitleFont.data.setScale(ou * 1.22f)
        bigTitleFont.color = Color(1f, 0.15f, 0.3f, 1f)
        layout.setText(bigTitleFont, "GAME OVER")
        bigTitleFont.draw(batch, "GAME OVER", (w - layout.width) / 2f, h / 2f + btnH + gap * 2.6f)
        batch.end()
    }

    private fun renderLevelCompleteOverlay(matrix: Matrix4, session: GameSession, ctx: HudLayoutContext) {
        val w = ctx.screenWidth
        val h = ctx.screenHeight
        renderDimmedBackground(matrix, w, h)

        val (btnW, btnH) = overlayButtonSize(ctx)
        val cx = (w - btnW) / 2f
        val gap = 16f * ctx.uiScale

        val nextY = h / 2f - gap * 0.6f
        val backY = h / 2f - btnH - gap * 1.55f

        drawOverlayButton(matrix, cx, nextY, btnW, btnH, "NEXT LEVEL", HudButton.NEXT_LEVEL,
            NeonTheme.UI_BUTTON_PRIMARY, NeonTheme.UI_BUTTON_ACCENT, ctx)
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f), ctx)

        batch.projectionMatrix = matrix
        batch.begin()
        val ou = ctx.uiScale.coerceIn(0.92f, 1.2f)
        bigTitleFont.data.setScale(ou * 1.22f)

        bigTitleFont.color = NeonTheme.GOAL_CORE
        layout.setText(bigTitleFont, "LEVEL COMPLETE!")
        bigTitleFont.draw(batch, "LEVEL COMPLETE!", (w - layout.width) / 2f, h / 2f + btnH + gap * 3.2f)

        labelFont.data.setScale(ou * 1.14f)
        labelFont.color = NeonTheme.UI_TEXT
        val timeText = "TIME  ${"%.2f".format(session.timerSec)}S"
        layout.setText(labelFont, timeText)
        labelFont.draw(batch, timeText, (w - layout.width) / 2f, h / 2f + gap * 2.2f)

        val swipeText = "SWIPES  ${session.swipeCount}"
        layout.setText(labelFont, swipeText)
        labelFont.draw(batch, swipeText, (w - layout.width) / 2f, h / 2f + gap * 1.35f)

        batch.end()
    }

    private fun drawOverlayButton(
        matrix: Matrix4, x: Float, y: Float, w: Float, h: Float,
        label: String, button: HudButton, fill: Color, edge: Color,
        ctx: HudLayoutContext
    ) {
        buttonBounds[button] = Rectangle(x, y, w, h)

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        sr.color = Color(edge.r, edge.g, edge.b, 0.12f)
        sr.rect(x - 3f, y - 3f, w + 6f, h + 6f)

        sr.color = edge
        sr.rect(x, y, w, h)

        sr.color = fill
        sr.rect(x + 2.5f, y + 2.5f, w - 5f, h - 5f)

        sr.end()

        batch.projectionMatrix = matrix
        batch.begin()
        val u = ctx.uiScale.coerceIn(0.92f, 1.2f)
        btnFont.data.setScale(u * 1.14f)
        btnFont.color = NeonTheme.UI_TEXT
        layout.setText(btnFont, label)
        btnFont.draw(batch, label, x + (w - layout.width) / 2f, y + h / 2f + layout.height / 2f)
        batch.end()
    }

    /**
     * Top HUD bar is often shipped as JPEG or opaque PNG: "empty" regions are black with no alpha.
     * Real RGBA PNGs with transparency are loaded as-is. Otherwise we copy to RGBA8888 and key out
     * near-black pixels so the fullscreen gameplay background shows through.
     */
    private fun loadTopHudBackgroundTexture(): Texture? = runCatching {
        val file = Gdx.files.internal("textures/top_hud_bg.png")
        if (!file.exists()) return null
        val src = Pixmap(file)
        if (src.format == Pixmap.Format.RGBA8888 && pixmapHasMeaningfulAlpha(src)) {
            Texture(src).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }.also { src.dispose() }
        } else {
            val w = src.width
            val h = src.height
            val rgba = Pixmap(w, h, Pixmap.Format.RGBA8888)
            rgba.setBlending(Pixmap.Blending.SourceOver)
            rgba.drawPixmap(src, 0, 0)
            src.dispose()
            applyBlackKeyToHudBackground(rgba)
            Texture(rgba).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }.also { rgba.dispose() }
        }
    }.getOrNull()

    private fun loadGravityDirectionIcon(): Texture? = runCatching {
        val file = Gdx.files.internal("textures/gravity_direction_up.png")
        if (!file.exists()) return null
        val src = Pixmap(file)
        if (src.format == Pixmap.Format.RGBA8888 && pixmapHasMeaningfulAlpha(src)) {
            Texture(src).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }.also { src.dispose() }
        } else {
            val w = src.width
            val h = src.height
            val rgba = Pixmap(w, h, Pixmap.Format.RGBA8888)
            rgba.setBlending(Pixmap.Blending.SourceOver)
            rgba.drawPixmap(src, 0, 0)
            src.dispose()
            applyBlackKeyToPixmap(rgba, GRAVITY_ICON_BLACK_KEY_THRESHOLD)
            Texture(rgba).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }.also { rgba.dispose() }
        }
    }.getOrNull()

    private fun pixmapHasMeaningfulAlpha(px: Pixmap): Boolean {
        val w = px.width
        val h = px.height
        val stepX = max(1, w / 48)
        val stepY = max(1, h / 12)
        val tmp = Color()
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                Color.rgba8888ToColor(tmp, px.getPixel(x, y))
                if (tmp.a < 0.97f) return true
                x += stepX
            }
            y += stepY
        }
        return false
    }

    private fun applyBlackKeyToHudBackground(px: Pixmap) {
        applyBlackKeyToPixmap(px, TOP_HUD_BG_BLACK_KEY_THRESHOLD)
    }

    /** Pixels at or below threshold (0–255 per channel) become transparent. */
    private fun applyBlackKeyToPixmap(px: Pixmap, thr: Int) {
        px.setBlending(Pixmap.Blending.None)
        val tmp = Color()
        val w = px.width
        val h = px.height
        for (y in 0 until h) {
            for (x in 0 until w) {
                Color.rgba8888ToColor(tmp, px.getPixel(x, y))
                val r = (tmp.r * 255f).toInt()
                val gi = (tmp.g * 255f).toInt()
                val b = (tmp.b * 255f).toInt()
                if (r <= thr && gi <= thr && b <= thr) {
                    px.setColor(0f, 0f, 0f, 0f)
                    px.drawPixel(x, y)
                }
            }
        }
    }

    fun dispose() {
        batch.dispose()
        sr.dispose()
        titleFont.dispose()
        labelFont.dispose()
        smallFont.dispose()
        bigTitleFont.dispose()
        btnFont.dispose()
        restartTexture?.dispose()
        topHudBgTexture?.dispose()
        pauseButtonTexture?.dispose()
        gravityDirectionIconTexture?.dispose()
    }

    companion object {
        private const val TAG = "HudRenderer"
        private const val ORBITRON_VARIABLE = "fonts/Orbitron-VariableFont_wght.ttf"
        /**
         * Channels ≤ this (0–255) become fully transparent after RGBA conversion.
         * Too high eats into dark metal; too low leaves black fringes on JPEG exports.
         */
        private const val TOP_HUD_BG_BLACK_KEY_THRESHOLD = 9
        /** Matte black background on gravity icon export; slightly looser than HUD bar to keep glow. */
        private const val GRAVITY_ICON_BLACK_KEY_THRESHOLD = 14
        private val ORBITRON_EXTRA_CHARS = "·•…\u25CF\u25CB\u25C6\u25C7█"
    }
}
