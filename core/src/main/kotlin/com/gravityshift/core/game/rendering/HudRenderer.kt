package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Application
import com.badlogic.gdx.files.FileHandle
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
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.Hinting
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.game.config.SafeInsets
import com.gravityshift.core.game.gravity.GravityDirection
import com.gravityshift.core.game.layout.BottomHudLayout
import com.gravityshift.core.game.layout.GameLayout
import com.gravityshift.core.game.layout.HudLayoutContext
import com.gravityshift.core.game.state.GameSession
import com.gravityshift.core.game.state.GameState
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.exp
import kotlin.math.roundToInt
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
    /** Bold Orbitron for swipe count, world #, level #; timer uses [labelFont] (medium). */
    private var valueFont: BitmapFont = BitmapFont()
    private val layout = GlyphLayout()

    private var orbitronAttempted = false

    private val restartTexture: Texture? =
        loadKeyedHudIconTexture("textures/btn_restart.png", RESTART_BLACK_KEY_THRESHOLD)

    private val topHudBgTexture: Texture? = loadTopHudBackgroundTexture()

    private val pauseButtonTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/pause_button.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val bottomHudPanelTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/bottom_hud_panel.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val gravityDirectionTexture: Texture? =
        loadKeyedHudIconTexture("textures/gravity_direction_up.png", GRAVITY_ICON_BLACK_KEY_THRESHOLD)

    /**
     * Active / inactive lifeline panel art (flat black matte outside frame). Loaded via
     * [loadKeyedHudIconTexture] so RGBA near-black becomes transparent — required whenever HUD
     * PNGs use a black backdrop instead of real alpha.
     */
    private val lifelineActiveTexture: Texture? =
        loadKeyedHudIconTexture("textures/lifeline_active.png", LIFELINE_ICON_BLACK_KEY_THRESHOLD)
    private val lifelineInactiveTexture: Texture? =
        loadKeyedHudIconTexture("textures/lifeline_inactive.png", LIFELINE_ICON_BLACK_KEY_THRESHOLD)

    private var gravityIconRotationDeg = 0f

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
                renderBottomBar(matrix, session, info, ctx)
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
     * Snap HUD text to device pixels to reduce subpixel blur; call after layout, before [BitmapFont.draw].
     */
    private fun snapHudPx(v: Float): Float = v.roundToInt().toFloat()

    private fun forEachHudFontPageTexture(font: BitmapFont, block: (Texture) -> Unit) {
        val seen = HashSet<Texture>()
        val regs = font.regions
        for (i in 0 until regs.size) {
            val tex = regs[i].texture
            if (seen.add(tex)) block(tex)
        }
    }

    private fun configureHudFontIntegerPositions() {
        for (f in arrayOf(titleFont, labelFont, smallFont, valueFont, bigTitleFont, btnFont)) {
            f.setUseIntegerPositions(true)
        }
    }

    /** Default 15px Arial bitmap scaled up is soft; Nearest keeps edges readable when vector fonts fail. */
    private fun applyFallbackHudFontFilters() {
        for (f in arrayOf(titleFont, labelFont, smallFont, valueFont, bigTitleFont, btnFont)) {
            forEachHudFontPageTexture(f) { tex ->
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
            }
        }
        configureHudFontIntegerPositions()
    }

    private fun applyVectorHudFontFilters() {
        for (f in arrayOf(titleFont, labelFont, smallFont, valueFont, bigTitleFont, btnFont)) {
            forEachHudFontPageTexture(f) { tex ->
                tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }
        }
        configureHudFontIntegerPositions()
    }

    private fun hudOrbitronCharset(): String =
        FreeTypeFontGenerator.DEFAULT_CHARS + ORBITRON_EXTRA_CHARS

    private fun orbitronPixelSize(uiScale: Float, mult: Float): Int {
        val d = Gdx.graphics.density.coerceIn(1f, 4f)
        val u = uiScale.coerceIn(0.92f, 1.2f)
        return (18f * mult * u * sqrt(d)).toInt().coerceIn(16, 72)
    }

    private fun orbitronBaseParam(uiScale: Float, mult: Float, spaceX: Int, incremental: Boolean) =
        FreeTypeFontParameter().apply {
            size = orbitronPixelSize(uiScale, mult)
            characters = hudOrbitronCharset()
            this.incremental = incremental
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
            hinting = Hinting.Slight
            borderWidth = 0f
            this.spaceX = spaceX
        }

    /** League of Moveable Type static Orbitron (Medium + Bold): reliable on Android FreeType. */
    private fun tryLoadOrbitronStatic(uiScale: Float, medium: FileHandle, bold: FileHandle): Boolean {
        val genM = try {
            FreeTypeFontGenerator(medium)
        } catch (t: Throwable) {
            Gdx.app.error(TAG, "Orbitron Medium generator failed", t)
            return false
        }
        val genB = try {
            FreeTypeFontGenerator(bold)
        } catch (t: Throwable) {
            Gdx.app.error(TAG, "Orbitron Bold generator failed", t)
            genM.dispose()
            return false
        }
        val built = mutableListOf<BitmapFont>()
        return try {
            built.add(genM.generateFont(orbitronBaseParam(uiScale, 1.42f, 1, false)))
            built.add(genM.generateFont(orbitronBaseParam(uiScale, 1.12f, 0, false)))
            built.add(genM.generateFont(orbitronBaseParam(uiScale, 0.70f, 0, false)))
            built.add(genB.generateFont(orbitronBaseParam(uiScale, 1.12f, 0, false)))
            built.add(genB.generateFont(orbitronBaseParam(uiScale, 1.62f, 0, false)))
            built.add(genM.generateFont(orbitronBaseParam(uiScale, 0.96f, 0, false)))
            val old = arrayOf(titleFont, labelFont, smallFont, valueFont, bigTitleFont, btnFont)
            titleFont = built[0]
            labelFont = built[1]
            smallFont = built[2]
            valueFont = built[3]
            bigTitleFont = built[4]
            btnFont = built[5]
            built.clear()
            old.forEach { it.dispose() }
            applyVectorHudFontFilters()
            true
        } catch (t: Throwable) {
            built.forEach { it.dispose() }
            Gdx.app.error(TAG, "Orbitron static face load failed", t)
            false
        } finally {
            genM.dispose()
            genB.dispose()
        }
    }

    /** Variable Orbitron fallback (non-Android only): pre-baked glyphs, no incremental raster. */
    private fun tryLoadOrbitronVariable(uiScale: Float, file: FileHandle): Boolean {
        val gen = try {
            FreeTypeFontGenerator(file)
        } catch (t: Throwable) {
            Gdx.app.error(TAG, "FreeType (variable Orbitron) failed", t)
            return false
        }
        val built = mutableListOf<BitmapFont>()
        return try {
            fun p(m: Float, sx: Int = 0) = orbitronBaseParam(uiScale, m, sx, false)
            built.add(gen.generateFont(p(1.42f, 1)))
            built.add(gen.generateFont(p(1.12f)))
            built.add(gen.generateFont(p(0.70f)))
            built.add(gen.generateFont(p(1.14f)))
            built.add(gen.generateFont(p(1.62f)))
            built.add(gen.generateFont(p(0.96f)))
            val old = arrayOf(titleFont, labelFont, smallFont, valueFont, bigTitleFont, btnFont)
            titleFont = built[0]
            labelFont = built[1]
            smallFont = built[2]
            valueFont = built[3]
            bigTitleFont = built[4]
            btnFont = built[5]
            built.clear()
            old.forEach { it.dispose() }
            applyVectorHudFontFilters()
            true
        } catch (t: Throwable) {
            built.forEach { it.dispose() }
            Gdx.app.error(TAG, "Orbitron variable generation failed", t)
            false
        } finally {
            gen.dispose()
        }
    }

    /**
     * Loads real Orbitron for the HUD: **static Medium + Bold** from [ORBITRON_STATIC_MEDIUM] /
     * [ORBITRON_STATIC_BOLD] (bundled; works on Android). Falls back to Google variable TTF on desktop
     * only if static files are missing; last resort is default bitmap + Nearest.
     */
    private fun ensureOrbitronFonts(uiScale: Float) {
        if (orbitronAttempted) return
        orbitronAttempted = true

        val medium = Gdx.files.internal(ORBITRON_STATIC_MEDIUM)
        val bold = Gdx.files.internal(ORBITRON_STATIC_BOLD)
        if (medium.exists() && bold.exists() && tryLoadOrbitronStatic(uiScale, medium, bold)) {
            return
        }
        if (Gdx.app.type != Application.ApplicationType.Android) {
            val variable = Gdx.files.internal(ORBITRON_VARIABLE)
            if (variable.exists() && tryLoadOrbitronVariable(uiScale, variable)) {
                return
            }
        }
        applyFallbackHudFontFilters()
    }

    /** Uniform scale for ui density; relative emphasis uses temporary setScale multipliers in draw methods. */
    private fun applyFontScales(uiScale: Float) {
        val u = uiScale.coerceIn(0.92f, 1.2f)
        titleFont.data.setScale(u)
        labelFont.data.setScale(u)
        smallFont.data.setScale(u)
        bigTitleFont.data.setScale(u)
        valueFont.data.setScale(u)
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

        val pausePlay = session.state == GameState.PLAYING
        val padSide = barH * 0.06f
        /** Pull pause + timer band left vs full right zone (fraction of full HUD width). */
        val rightClusterShift = min(hudW * 0.052f, z.rightW * 0.32f)
        val pauseSize = if (pausePlay) {
            val pauseLo = max(36f * d, ctx.minTouchPx * 0.72f)
            val pauseHi = min(barH * 0.5f, z.rightW * 0.85f)
            val base = (barH * 0.42f).coerceIn(min(pauseLo, pauseHi), max(pauseLo, pauseHi))
            base * 0.8f
        } else 0f
        val timerPauseGap = barH * 0.065f
        var pauseX = 0f
        var pauseY = 0f
        if (pausePlay) {
            pauseX = z.rightX + z.rightW - padSide - pauseSize - rightClusterShift + 6f
            pauseY = barMidY - pauseSize * 0.5f - 7f
            val padTouch = max(4f * s, (ctx.minTouchPx - pauseSize) / 2f)
            buttonBounds[HudButton.PAUSE] = Rectangle(
                pauseX - padTouch, pauseY - padTouch,
                pauseSize + padTouch * 2f, pauseSize + padTouch * 2f
            )
        }

        val timerAreaLeft = z.rightX + padSide
        val timerAreaRight = if (pausePlay) {
            pauseX - timerPauseGap
        } else {
            z.rightX + z.rightW - padSide - rightClusterShift
        }
        val timerBandW = max(4f, timerAreaRight - timerAreaLeft)
        val timerCx = timerAreaLeft + timerBandW * 0.40f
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

        val heartIconSize = max(7f, barH * 0.12f)
        val heartCx = titleCx - barH * 0.04f
        val topOfTopHud = topBarBottom + barH
        val gapAboveBar = max(8f * d, barH * 0.12f)
        val heartCyDesired = topOfTopHud + gapAboveBar + heartIconSize * 0.42f
        val heartCyCeiling = ctx.screenHeight - ctx.safeTop - max(10f * d, heartIconSize * 0.65f)
        val heartCy = min(heartCyDesired, heartCyCeiling).coerceAtLeast(topOfTopHud + gapAboveBar * 0.35f)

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
        if (pausePlay) {
            pauseButtonTexture?.let { tex ->
                batch.draw(tex, pauseX, pauseY, pauseSize, pauseSize)
            }
        }

        titleFont.data.setScale(titleScale)
        titleFont.color = NeonTheme.HUD_TEXT_PRIMARY
        layout.setText(titleFont, titleStr)
        titleFont.draw(
            batch, titleStr,
            snapHudPx(titleCx - layout.width * 0.5f),
            snapHudPx(titleBaseline)
        )

        val totalSec = session.timerSec.toInt().coerceAtLeast(0)
        val timerStr = "%02d:%02d".format(totalSec / 60, totalSec % 60)
        val warn = session.timerSec
        val timerCol = when {
            warn < 5f -> NeonTheme.HUD_CRITICAL.cpy().lerp(NeonTheme.HUD_WARNING, pulse01(hudAnimTime, 2.8f))
            warn < 10f -> NeonTheme.HUD_WARNING
            else -> NeonTheme.HUD_TEXT_PRIMARY
        }
        val timerScale = (u * barH * 0.115f / textK).coerceIn(0.5f, 1.12f)
        labelFont.data.setScale(timerScale * 0.94f, timerScale)
        labelFont.color = timerCol
        layout.setText(labelFont, timerStr)
        labelFont.draw(
            batch, timerStr,
            snapHudPx(timerCx - layout.width * 0.5f),
            snapHudPx(timerMidY + layout.height * 0.5f)
        )

        val swipeColX = hudX + hudW * 0.065f
        val swipeValStr = "${session.swipeCount}"
        val swipeLblScale = (u * barH * 0.138f / textK).coerceIn(0.5f, 1.28f)
        val swipeValScale = (u * barH * 0.148f / textK).coerceIn(0.5f, 1.32f)
        valueFont.data.setScale(swipeValScale)
        valueFont.color = NeonTheme.HUD_TEXT_PRIMARY
        layout.setText(valueFont, swipeValStr)
        val hNum = layout.height
        smallFont.color = NeonTheme.HUD_RIM_CYAN.cpy().lerp(NeonTheme.HUD_TEXT_PRIMARY, 0.42f).apply { a = 0.9f }
        smallFont.data.setScale(swipeLblScale)
        layout.setText(smallFont, "SWIPES")
        val hLbl = layout.height
        val swipeLineGap = barH * 0.028f
        val numBaseline = barMidY - (hLbl + swipeLineGap + hNum) * 0.5f + hNum * 0.32f
        val lblBaseline = numBaseline + hNum + swipeLineGap + hLbl * 0.3f

        valueFont.data.setScale(swipeValScale)
        valueFont.draw(batch, swipeValStr, snapHudPx(swipeColX), snapHudPx(numBaseline))
        smallFont.draw(batch, "SWIPES", snapHudPx(swipeColX), snapHudPx(lblBaseline))

        batch.end()

        renderLifelineHearts(session, heartCx, heartCy, barH, d, matrix)

        batch.projectionMatrix = matrix
        batch.begin()
        applyFontScales(ctx.uiScale)
        smallFont.color = NeonTheme.HUD_TEXT_MUTED

        batch.end()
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

    /** Lifeline row: keyed textures above top HUD, or vector fallback if assets missing. */
    private fun renderLifelineHearts(
        session: GameSession,
        cx: Float,
        cy: Float,
        barH: Float,
        density: Float,
        matrix: Matrix4
    ) {
        val active = lifelineActiveTexture
        val inactive = lifelineInactiveTexture
        val n = GameSession.MAX_LIFELINES

        if (active != null && inactive != null) {
            val ih = max(8f, barH * 0.17f)
            val iw = ih * (active.width.toFloat() / active.height.toFloat())
            val spacing = maxOf(12f * density, barH * 0.16f, iw * 1.06f)
            val totalW = (n - 1) * spacing
            val x0 = cx - totalW * 0.5f

            batch.projectionMatrix = matrix
            batch.begin()
            batch.setColor(1f, 1f, 1f, 1f)
            for (i in 0 until n) {
                val tex = if (i < session.lifelinesRemaining) active else inactive
                val w = ih * (tex.width.toFloat() / tex.height.toFloat())
                val ix = x0 + i * spacing - w * 0.5f
                val iy = cy - ih * 0.5f
                batch.draw(tex, ix, iy, w, ih)
            }
            batch.end()
        } else {
            val spacing = max(12f * density, barH * 0.16f)
            val size = max(7f, barH * 0.11f)
            val totalW = (n - 1) * spacing
            val x0 = cx - totalW * 0.5f
            sr.projectionMatrix = matrix
            sr.begin(ShapeRenderer.ShapeType.Filled)
            for (i in 0 until n) {
                val filled = i < session.lifelinesRemaining
                drawHeartIcon(sr, x0 + i * spacing, cy, size, filled)
            }
            sr.end()
        }
    }

    private fun drawHeartIcon(sr: ShapeRenderer, cx: Float, cy: Float, size: Float, filled: Boolean) {
        val r = size * 0.28f
        val bump = size * 0.16f
        sr.color = if (filled) {
            Color(1f, 0.28f, 0.42f, 0.95f)
        } else {
            Color(0.32f, 0.32f, 0.4f, 0.65f)
        }
        sr.circle(cx - bump, cy + bump * 0.35f, r, 12)
        sr.circle(cx + bump, cy + bump * 0.35f, r, 12)
        sr.triangle(
            cx - size * 0.48f, cy + bump * 0.05f,
            cx + size * 0.48f, cy + bump * 0.05f,
            cx, cy - size * 0.52f
        )
    }

    private fun targetGravityIconRotation(dir: GravityDirection): Float = when (dir) {
        GravityDirection.UP -> 0f
        GravityDirection.RIGHT -> -90f
        GravityDirection.DOWN -> 180f
        GravityDirection.LEFT -> 90f
    }

    private fun renderBottomBar(matrix: Matrix4, session: GameSession, info: HudLevelInfo, ctx: HudLayoutContext) {
        val m = ctx.bottomHudMetrics
        val breath = pulse01(hudAnimTime + 0.5f, 0.29f)
        val d = Gdx.graphics.density.coerceAtLeast(0.75f)

        val targetRot = targetGravityIconRotation(session.gravityDirection)
        val dt = Gdx.graphics.deltaTime.coerceAtMost(0.05f)
        gravityIconRotationDeg = BottomHudLayout.lerpAngleDeg(
            gravityIconRotationDeg, targetRot, 1f - exp(-dt * 10f)
        )

        val hitPad = max(6f * ctx.uiScale, (ctx.minTouchPx - m.iconSize) * 0.5f).coerceAtLeast(4f * d)
        val restartHit = m.iconSize + 2f * hitPad
        buttonBounds[HudButton.RESTART] = Rectangle(
            m.restartAnchor.x - restartHit * 0.5f,
            m.restartAnchor.y - restartHit * 0.5f,
            restartHit,
            restartHit
        )

        val hudLabelTint = NeonTheme.HUD_RIM_CYAN.cpy().lerp(NeonTheme.HUD_TEXT_PRIMARY, 0.42f).apply { a = 0.9f }

        batch.projectionMatrix = matrix
        batch.begin()

        bottomHudPanelTexture?.let { tex ->
            batch.setColor(1f, 1f, 1f, 1f)
            batch.draw(tex, m.hudRect.x, m.hudRect.y, m.hudRect.width, m.hudRect.height)
        }

        smallFont.color = hudLabelTint
        smallFont.data.setScale(m.labelFontScale)
        layout.setText(smallFont, "WORLD")
        smallFont.draw(
            batch, "WORLD",
            snapHudPx(m.worldAnchor.x - layout.width * 0.5f),
            snapHudPx(m.worldLabelBaselineY)
        )

        valueFont.data.setScale(m.valueFontScale * 0.92f)
        valueFont.color = Color(NeonTheme.HUD_TEXT_PRIMARY.r, NeonTheme.HUD_TEXT_PRIMARY.g, NeonTheme.HUD_TEXT_PRIMARY.b, 0.95f)
        val worldNum = info.worldNumber.toString()
        layout.setText(valueFont, worldNum)
        valueFont.draw(
            batch, worldNum,
            snapHudPx(m.worldAnchor.x - layout.width * 0.5f),
            snapHudPx(m.worldValueBaselineY)
        )

        smallFont.color = hudLabelTint
        smallFont.data.setScale(m.labelFontScale)
        layout.setText(smallFont, "LEVEL")
        smallFont.draw(
            batch, "LEVEL",
            snapHudPx(m.levelAnchor.x - layout.width * 0.5f),
            snapHudPx(m.levelLabelBaselineY)
        )

        valueFont.data.setScale(m.valueFontScale * 0.92f)
        valueFont.color = NeonTheme.HUD_MISSION.cpy().lerp(NeonTheme.HUD_RIM_CYAN, 0.12f + 0.08f * breath)
        val lvlNum = "%02d".format(info.levelNumber)
        layout.setText(valueFont, lvlNum)
        valueFont.draw(
            batch, lvlNum,
            snapHudPx(m.levelAnchor.x - layout.width * 0.5f),
            snapHudPx(m.levelNumberBaselineY)
        )

        gravityDirectionTexture?.let { tex ->
            val sz = m.iconSize
            val half = sz * 0.5f
            val cx = m.gravityAnchor.x
            val cy = m.gravityAnchor.y
            batch.setColor(1f, 1f, 1f, 0.94f)
            batch.draw(
                tex,
                cx - half, cy - half,
                half, half,
                sz, sz,
                1f, 1f,
                gravityIconRotationDeg,
                0, 0, tex.width, tex.height,
                false, false
            )
            batch.setColor(1f, 1f, 1f, 1f)
        }

        restartTexture?.let { tex ->
            val ih = m.iconSize
            val iw = min(ih * (tex.width.toFloat() / tex.height.toFloat()), m.hudRect.width * 0.12f)
            val ix = m.restartAnchor.x - iw * 0.5f
            val iy = m.restartAnchor.y - ih * 0.5f
            batch.draw(tex, ix, iy, iw, ih)
        }

        applyFontScales(ctx.uiScale)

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
        bigTitleFont.draw(
            batch, "PAUSED",
            snapHudPx((w - layout.width) / 2f),
            snapHudPx(h / 2f + btnH + gap * 3f)
        )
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
        bigTitleFont.draw(
            batch, "GAME OVER",
            snapHudPx((w - layout.width) / 2f),
            snapHudPx(h / 2f + btnH + gap * 2.6f)
        )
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
        bigTitleFont.draw(
            batch, "LEVEL COMPLETE!",
            snapHudPx((w - layout.width) / 2f),
            snapHudPx(h / 2f + btnH + gap * 3.2f)
        )

        labelFont.data.setScale(ou * 1.14f)
        labelFont.color = NeonTheme.UI_TEXT
        val timeText = "TIME  ${"%.2f".format(session.timerSec)}S"
        layout.setText(labelFont, timeText)
        labelFont.draw(
            batch, timeText,
            snapHudPx((w - layout.width) / 2f),
            snapHudPx(h / 2f + gap * 2.2f)
        )

        val swipeText = "SWIPES  ${session.swipeCount}"
        layout.setText(labelFont, swipeText)
        labelFont.draw(
            batch, swipeText,
            snapHudPx((w - layout.width) / 2f),
            snapHudPx(h / 2f + gap * 1.35f)
        )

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
        btnFont.draw(
            batch, label,
            snapHudPx(x + (w - layout.width) / 2f),
            snapHudPx(y + h / 2f + layout.height / 2f)
        )
        batch.end()
    }

    /**
     * HUD icons (restart, gravity, lifeline, …) often ship with a flat black matte instead of alpha.
     * RGBA with real alpha loads as-is; otherwise copy to RGBA8888 and key near-black so transparent
     * regions stay transparent (same approach as [GoalEntity] keyed goal art).
     */
    private fun loadKeyedHudIconTexture(path: String, blackKeyThreshold: Int): Texture? = runCatching {
        val file = Gdx.files.internal(path)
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
            applyBlackKeyToPixmap(rgba, blackKeyThreshold)
            Texture(rgba).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }.also { rgba.dispose() }
        }
    }.getOrNull()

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
        valueFont.dispose()
        restartTexture?.dispose()
        bottomHudPanelTexture?.dispose()
        gravityDirectionTexture?.dispose()
        lifelineActiveTexture?.dispose()
        lifelineInactiveTexture?.dispose()
        topHudBgTexture?.dispose()
        pauseButtonTexture?.dispose()
    }

    companion object {
        private const val TAG = "HudRenderer"
        /** Static cuts from League Orbitron; required on Android (variable TTF is unreliable with FreeType). */
        private const val ORBITRON_STATIC_MEDIUM = "fonts/orbitron_medium.ttf"
        private const val ORBITRON_STATIC_BOLD = "fonts/orbitron_bold.ttf"
        private const val ORBITRON_VARIABLE = "fonts/Orbitron-VariableFont_wght.ttf"
        /**
         * Channels ≤ this (0–255) become fully transparent after RGBA conversion.
         * Too high eats into dark metal; too low leaves black fringes on JPEG exports.
         */
        private const val TOP_HUD_BG_BLACK_KEY_THRESHOLD = 9
        /** Matte black around restart / gravity icon art; avoid eating dark non-black UI detail. */
        private const val RESTART_BLACK_KEY_THRESHOLD = 14
        private const val GRAVITY_ICON_BLACK_KEY_THRESHOLD = 14
        /** Lifeline icons: matte black surround keyed out (same policy as restart / gravity / goal art). */
        private const val LIFELINE_ICON_BLACK_KEY_THRESHOLD = 14
        private val ORBITRON_EXTRA_CHARS = "·•…\u25CF\u25CB\u25C6\u25C7█"
    }
}
