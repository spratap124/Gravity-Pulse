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
import com.gravityshift.core.game.audio.AudioManager
import com.gravityshift.core.game.persistence.SaveManager
import com.gravityshift.core.game.rendering.NeonTheme
import kotlin.math.cos
import kotlin.math.sin

class SettingsScreen(
    private val game: GravityShiftGame,
    private val saveManager: SaveManager,
    private val audioManager: AudioManager
) : ScreenAdapter() {

    private val batch  = SpriteBatch()
    private val sr     = ShapeRenderer()
    private val layout = GlyphLayout()
    private var t      = 0f

    // ── Floating particles ────────────────────────────────────────────────────
    private val N_PRT = 24
    private val pX   = FloatArray(N_PRT) { Math.random().toFloat() }
    private val pSY  = FloatArray(N_PRT) { Math.random().toFloat() * 0.3f }
    private val pR   = FloatArray(N_PRT) { 0.6f + Math.random().toFloat() * 1.3f }
    private val pDr  = FloatArray(N_PRT) { (Math.random().toFloat() - 0.5f) * 0.04f }
    private val pDur = FloatArray(N_PRT) { 9f  + Math.random().toFloat() * 12f }
    private val pDel = FloatArray(N_PRT) { Math.random().toFloat() * 16f }
    private val pCI  = IntArray(N_PRT)   { (Math.random() * 3).toInt() }

    // ── Fonts ─────────────────────────────────────────────────────────────────
    private fun mkFont(path: String, frac: Float, min: Int, max: Int): BitmapFont {
        val gen = FreeTypeFontGenerator(Gdx.files.internal(path))
        val p   = FreeTypeFontParameter().apply {
            size      = (Gdx.graphics.height * frac).toInt().coerceIn(min, max)
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }
        return gen.generateFont(p).also { gen.dispose() }
    }

    private val titleFont = mkFont("fonts/orbitron_bold.ttf",   0.038f, 24, 66)
    private val labelFont = mkFont("fonts/orbitron_medium.ttf", 0.026f, 16, 44)
    private val valueFont = mkFont("fonts/orbitron_medium.ttf", 0.019f, 12, 30)
    private val smallFont = mkFont("fonts/orbitron_medium.ttf", 0.015f, 10, 22)

    // ── Hit areas ─────────────────────────────────────────────────────────────
    private val backBounds        = Rectangle()
    private val sfxSliderBounds   = Rectangle()
    private val musicSliderBounds = Rectangle()
    private val hapticBounds      = Rectangle()

    private var draggingSfx   = false
    private var draggingMusic = false

    private val inputHandler = object : InputAdapter() {
        override fun touchDown(sx: Int, sy: Int, p: Int, b: Int): Boolean {
            val x = sx.toFloat(); val y = Gdx.graphics.height - sy.toFloat()
            if (backBounds.contains(x, y))        { game.showMainMenu(); return true }
            if (sfxSliderBounds.contains(x, y))   { draggingSfx   = true; updateSfx(x);   return true }
            if (musicSliderBounds.contains(x, y)) { draggingMusic = true; updateMusic(x); return true }
            if (hapticBounds.contains(x, y))      { saveManager.hapticsEnabled = !saveManager.hapticsEnabled; return true }
            return false
        }
        override fun touchDragged(sx: Int, sy: Int, p: Int): Boolean {
            val x = sx.toFloat()
            if (draggingSfx)   { updateSfx(x);   return true }
            if (draggingMusic) { updateMusic(x); return true }
            return false
        }
        override fun touchUp(sx: Int, sy: Int, p: Int, b: Int): Boolean {
            draggingSfx = false; draggingMusic = false; return false
        }
        private fun updateSfx(x: Float) {
            val pct = ((x - sfxSliderBounds.x) / sfxSliderBounds.width).coerceIn(0f, 1f)
            saveManager.sfxVolume  = pct; audioManager.sfxVolume  = pct
        }
        private fun updateMusic(x: Float) {
            val pct = ((x - musicSliderBounds.x) / musicSliderBounds.width).coerceIn(0f, 1f)
            saveManager.musicVolume = pct; audioManager.musicVolume = pct
        }
    }

    override fun show() { Gdx.input.inputProcessor = inputHandler }
    override fun hide() { Gdx.input.inputProcessor = null }

    // ── Render ────────────────────────────────────────────────────────────────
    override fun render(delta: Float) {
        t += delta

        val w    = Gdx.graphics.width.toFloat()
        val h    = Gdx.graphics.height.toFloat()
        val ins  = game.safeInsets
        val sBot = ins.bottom
        val sTop = ins.top
        val sH   = h - sTop - sBot
        val cx   = w / 2f
        val bg   = NeonTheme.BG_DARK
        val mat  = Matrix4().setToOrtho2D(0f, 0f, w, h)
        val hOn  = saveManager.hapticsEnabled

        Gdx.gl.glClearColor(bg.r, bg.g, bg.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // ── Layout ────────────────────────────────────────────────────────────
        val headerH = (sH * 0.085f).coerceIn(52f, 92f)
        val headerY = h - sTop - headerH

        val cardW   = (w * 0.88f).coerceIn(280f, 540f)
        val cardX   = (w - cardW) / 2f
        val cardH   = (sH * 0.185f).coerceIn(100f, 160f)
        val cardGap = (sH * 0.035f).coerceIn(16f, 34f)

        val footerH = (sH * 0.055f).coerceIn(28f, 46f)
        val footerY = sBot + footerH * 0.5f

        val contentH = cardH * 3f + cardGap * 2f
        val contentY = sBot + footerH + (sH - headerH - footerH - contentH) / 2f

        val sfxCardY   = contentY + (cardH + cardGap) * 2f
        val musicCardY = contentY + (cardH + cardGap)
        val hapCardY   = contentY

        val sliderPad = cardW * 0.075f
        val sliderH   = (cardH * 0.115f).coerceIn(10f, 18f)
        val sliderY   = cardH * 0.18f
        val sliderX   = cardX + sliderPad
        val sliderW   = cardW - sliderPad * 2f

        sfxSliderBounds.set(sliderX, sfxCardY + sliderY, sliderW, sliderH)
        musicSliderBounds.set(sliderX, musicCardY + sliderY, sliderW, sliderH)

        val togW = (cardW * 0.52f).coerceIn(130f, 250f)
        val togH = (cardH * 0.26f).coerceIn(26f, 44f)
        hapticBounds.set(cx - togW / 2f, hapCardY + sliderY, togW, togH)

        val backH = (headerH * 0.60f).coerceIn(30f, 52f)
        val backW = (w * 0.22f).coerceIn(80f, 150f)
        backBounds.set(ins.left + w * 0.03f, headerY + (headerH - backH) / 2f, backW, backH)

        // ── Shape pass ────────────────────────────────────────────────────────
        sr.projectionMatrix = mat
        sr.begin(ShapeRenderer.ShapeType.Filled)

        // 1. Nebula blobs
        for (r2 in 8 downTo 1) {
            sr.color = Color(0f, 0.28f, 0.50f, 0.005f * r2)
            sr.circle(cx, sBot + sH * 0.52f, w * 0.72f * r2 / 8f, 36)
        }
        for (r2 in 5 downTo 1) {
            sr.color = Color(0.24f, 0f, 0.44f, 0.004f * r2)
            sr.circle(w * 0.14f, sBot + sH * 0.34f, w * 0.48f * r2 / 5f, 36)
        }

        // 2. Scrolling grid
        sr.color = NeonTheme.GRID_PRIMARY
        val gsx = w / 10f; val gox = (t * 4f) % gsx
        var gx = gox - gsx; while (gx <= w) { sr.rect(gx, 0f, 0.45f, h); gx += gsx }
        val gsy = h / 18f;  val goy = (t * 3f) % gsy
        var gy = goy - gsy; while (gy <= h) { sr.rect(0f, gy, w, 0.45f); gy += gsy }

        // 3. Moving scanlines
        val scanSpacing = 6f
        val scanOff = (t * 20f) % scanSpacing
        var sy2 = scanOff; while (sy2 <= h) {
            sr.color = Color(0f, 0f, 0f, 0.09f); sr.rect(0f, sy2, w, 1f); sy2 += scanSpacing
        }

        // 4. Particles
        val pCols = arrayOf(Color(0f,0.96f,1f,1f), Color(0.62f,0f,1f,1f), Color(0f,1f,0.53f,1f))
        for (i in 0 until N_PRT) {
            val elapsed  = (t + pDel[i]) % pDur[i]
            val progress = elapsed / pDur[i]
            val alpha = when {
                progress < 0.10f -> progress / 0.10f * 0.28f
                progress > 0.85f -> (1f - progress) / 0.15f * 0.18f
                else             -> 0.20f
            }
            val c = pCols[pCI[i]]
            sr.color = Color(c.r, c.g, c.b, alpha)
            sr.circle((pX[i] + pDr[i] * progress) * w,
                (pSY[i] + progress * 0.90f).coerceIn(0f, 1f) * h, pR[i], 6)
        }

        // 5. Vignette
        for (s in 1..5) {
            sr.color = Color(bg.r, bg.g, bg.b, 0.11f * s)
            val sw = w * 0.05f * s
            sr.rect(0f, 0f, sw, h); sr.rect(w - sw, 0f, sw, h)
        }

        // 6. Header HUD panel
        drawHudPanel(sr, w, headerH, headerY, sTop, cx)

        // 7. Cards (breathing accent glow)
        val breathe = 0.70f + 0.30f * sin(t.toDouble() * 1.8).toFloat()
        drawHudCard(sr, cardX, sfxCardY,   cardW, cardH, Color(0f,    0.88f, 1f,    1f), breathe)
        drawHudCard(sr, cardX, musicCardY, cardW, cardH, Color(0.55f, 0.10f, 0.95f, 1f), breathe)
        drawHudCard(sr, cardX, hapCardY,   cardW, cardH, Color(0f,    0.88f, 0.42f, 1f), breathe)

        // 8. Icons (left side of each card)
        val iconCx   = cardX + cardW * 0.075f
        val iconSize = cardH * 0.22f
        drawSpeakerIcon(sr, iconCx, sfxCardY   + cardH * 0.68f, iconSize, Color(0f,    0.88f, 1f,    0.85f))
        drawMusicIcon  (sr, iconCx, musicCardY + cardH * 0.68f, iconSize, Color(0.55f, 0.10f, 0.95f, 0.85f))
        drawHapticsIcon(sr, iconCx, hapCardY   + cardH * 0.68f, iconSize, Color(0f,    0.88f, 0.42f, 0.85f))

        // 9. Segmented sliders
        drawSegmentedSlider(sr, sfxSliderBounds, saveManager.sfxVolume,
            Color(0.04f, 0.12f, 0.20f, 1f), Color(0f,    0.88f, 1f,    1f))
        drawSegmentedSlider(sr, musicSliderBounds, saveManager.musicVolume,
            Color(0.09f, 0.03f, 0.18f, 1f), Color(0.55f, 0.10f, 0.95f, 1f))

        // 10. Energy toggle
        drawEnergyToggle(sr, hapticBounds, hOn)

        // 11. Footer divider
        sr.color = Color(0f, 0.96f, 1f, 0.10f)
        sr.rect(cardX, footerY + footerH * 0.75f, cardW, 0.8f)

        sr.end()

        // ── Text pass ─────────────────────────────────────────────────────────
        batch.projectionMatrix = mat
        batch.begin()

        // Header
        titleFont.color = Color(0.10f, 0.92f, 1f, 1f)
        val titleStr = "SETTINGS"
        layout.setText(titleFont, titleStr)
        titleFont.draw(batch, titleStr,
            cx - layout.width / 2f,
            headerY + headerH / 2f + titleFont.capHeight / 2f)

        labelFont.color = Color(0f, 0.88f, 1f, 1f)
        layout.setText(labelFont, "< BACK")
        labelFont.draw(batch, "< BACK",
            backBounds.x + (backBounds.width - layout.width) / 2f,
            backBounds.y + backBounds.height / 2f + labelFont.capHeight / 2f)

        // SFX card labels
        val sfxLabelY   = sfxCardY + cardH - labelFont.capHeight * 0.55f
        val sfxPct      = "${(saveManager.sfxVolume * 100).toInt()}%"
        layout.setText(valueFont, sfxPct)
        val pctW        = layout.width
        val labelStartX = cardX + cardW * 0.17f
        val labelMaxW   = cardW - cardW * 0.17f - pctW - 24f   // gap before % value
        valueFont.color = Color(0f, 1f, 1f, 0.80f)
        valueFont.draw(batch, sfxPct, cardX + cardW - pctW - 16f, sfxLabelY)
        labelFont.color = Color(0f, 0.92f, 1f, 0.95f)
        labelFont.draw(batch, "SFX VOL", labelStartX, sfxLabelY, labelMaxW, -1, false)

        // Music card labels
        val musicLabelY = musicCardY + cardH - labelFont.capHeight * 0.55f
        val musicPct    = "${(saveManager.musicVolume * 100).toInt()}%"
        layout.setText(valueFont, musicPct)
        val musicPctW   = layout.width
        valueFont.color = Color(0.80f, 0.50f, 1f, 0.80f)
        valueFont.draw(batch, musicPct, cardX + cardW - musicPctW - 16f, musicLabelY)
        labelFont.color = Color(0.68f, 0.28f, 1f, 0.95f)
        labelFont.draw(batch, "MUSIC VOL", labelStartX, musicLabelY, labelMaxW, -1, false)

        // Haptics card labels
        val hapLabelY = hapCardY + cardH - labelFont.capHeight * 0.55f
        labelFont.color = if (hOn) Color(0f, 1f, 0.55f, 0.95f) else Color(0.45f, 0.45f, 0.62f, 0.95f)
        val hapLabel = "HAPTICS"
        layout.setText(labelFont, hapLabel)
        labelFont.draw(batch, hapLabel, cardX + cardW * 0.17f, hapLabelY)
        val hapState = if (hOn) "ACTIVE" else "OFF"
        layout.setText(valueFont, hapState)
        valueFont.color = if (hOn) Color(0f, 1f, 0.55f, 0.80f) else Color(0.45f, 0.45f, 0.62f, 0.80f)
        valueFont.draw(batch, hapState, cardX + cardW - layout.width - 16f, hapLabelY)

        // Toggle ON / OFF text labels
        val tb = hapticBounds
        val togLabelY = tb.y + tb.height / 2f + smallFont.capHeight / 2f
        smallFont.color = if (!hOn) Color(0f, 0.88f, 0.42f, 0.90f) else Color(0.32f, 0.32f, 0.48f, 0.50f)
        layout.setText(smallFont, "OFF")
        smallFont.draw(batch, "OFF", tb.x + tb.width * 0.16f - layout.width / 2f, togLabelY)
        smallFont.color = if (hOn) Color(0f, 0.88f, 0.42f, 0.90f) else Color(0.32f, 0.32f, 0.48f, 0.50f)
        layout.setText(smallFont, "ON")
        smallFont.draw(batch, "ON", tb.x + tb.width * 0.84f - layout.width / 2f, togLabelY)

        // Footer
        smallFont.color = Color(0f, 0.96f, 1f, 0.22f)
        val verStr = "V 1.0.0   ·   GRAVITY FUNN"
        layout.setText(smallFont, verStr)
        smallFont.draw(batch, verStr,
            cx - layout.width / 2f,
            footerY + footerH * 0.5f + smallFont.capHeight / 2f)

        batch.end()
    }

    // ── HUD header panel ──────────────────────────────────────────────────────
    private fun drawHudPanel(sr: ShapeRenderer, w: Float, headerH: Float,
                              headerY: Float, safeTop: Float, cx: Float) {
        // Dark fill (extends into status bar area)
        sr.color = Color(0.01f, 0.03f, 0.10f, 0.97f)
        sr.rect(0f, headerY, w, headerH + safeTop)
        // Inner top tint
        sr.color = Color(0f, 0.55f, 0.80f, 0.04f)
        sr.rect(0f, headerY + headerH * 0.55f, w, headerH * 0.45f)
        // Cyan bottom glow line
        sr.color = Color(0f, 0.96f, 1f, 0.55f);  sr.rect(0f, headerY, w, 1.8f)
        // Purple accent line just inside
        sr.color = Color(0.52f, 0.04f, 0.88f, 0.28f); sr.rect(0f, headerY + 2f, w, 0.8f)
        // Corner brackets
        val bm = w * 0.025f; val bs = w * 0.065f; val bt = 2f
        sr.color = Color(0f, 0.96f, 1f, 0.55f)
        sr.rect(bm, headerY,          bs, bt)                      // BL
        sr.rect(bm, headerY + headerH * 0.85f, bs, bt)             // TL-ish
        sr.rect(w - bm - bs, headerY, bs, bt)                      // BR
        sr.rect(w - bm - bs, headerY + headerH * 0.85f, bs, bt)    // TR-ish
        // Animated divider dots at centre bottom
        for (i in 0..2) {
            val da = (sin(t.toDouble() * 3.14f - i * 0.5f).toFloat() + 1f) / 2f
            sr.color = when (i) {
                0    -> Color(0f,    0.96f, 1f,    0.3f + 0.7f * da)
                1    -> Color(0.62f, 0f,    1f,    0.3f + 0.7f * da)
                else -> Color(0f,    1f,    0.53f, 0.3f + 0.7f * da)
            }
            sr.circle(cx + (i - 1) * w * 0.038f, headerY + 1f, w * 0.011f, 10)
        }
    }

    // ── Sci-fi setting card ───────────────────────────────────────────────────
    private fun drawHudCard(sr: ShapeRenderer, x: Float, y: Float, w: Float, h: Float,
                             accent: Color, breathe: Float) {
        val r = h * 0.10f
        // Outer glow layers (breathing)
        for (g in 3 downTo 1) {
            val pad = g * 4.5f
            sr.color = Color(accent.r, accent.g, accent.b, 0.05f * g * breathe)
            fillRoundRect(sr, x - pad, y - pad, w + pad * 2f, h + pad * 2f, r + pad)
        }
        // Metallic dark fill
        sr.color = Color(0.025f, 0.045f, 0.11f, 0.97f)
        fillRoundRect(sr, x, y, w, h, r)
        // Top inner sheen
        sr.color = Color(accent.r, accent.g, accent.b, 0.035f)
        fillRoundRect(sr, x + 2f, y + h * 0.52f, w - 4f, h * 0.44f, r * 0.55f)
        // Top glowing border (accent, brightest)
        sr.color = Color(accent.r, accent.g, accent.b, 0.80f * breathe)
        sr.rect(x + r, y + h - 2f, w - r * 2f, 2.2f)
        // Side borders (dim)
        sr.color = Color(accent.r, accent.g, accent.b, 0.22f)
        sr.rect(x, y + r, 1.5f, h - r * 2f)
        sr.rect(x + w - 1.5f, y + r, 1.5f, h - r * 2f)
        // Bottom border
        sr.rect(x + r, y, w - r * 2f, 1.2f)
        // Divider line between label row and control row
        sr.color = Color(accent.r, accent.g, accent.b, 0.16f)
        sr.rect(x + w * 0.04f, y + h * 0.44f, w * 0.92f, 0.8f)
        // Corner accent dots
        sr.color = Color(accent.r, accent.g, accent.b, 0.70f)
        val dotR = 3.2f
        sr.circle(x + r, y + h - r, dotR, 8); sr.circle(x + w - r, y + h - r, dotR, 8)
        sr.circle(x + r, y + r,     dotR, 8); sr.circle(x + w - r, y + r,     dotR, 8)
    }

    // ── Speaker icon (SFX) ────────────────────────────────────────────────────
    private fun drawSpeakerIcon(sr: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        sr.color = color
        val bw = size * 0.34f; val bh = size * 0.48f
        sr.rect(cx - size * 0.46f, cy - bh / 2f, bw, bh)
        sr.triangle(
            cx - size * 0.46f + bw, cy + bh / 2f,
            cx - size * 0.46f + bw, cy - bh / 2f,
            cx + size * 0.24f, cy
        )
        val arcC = Color(color.r, color.g, color.b, color.a * 0.60f)
        for (i in 1..2) {
            val ar = size * (0.38f + i * 0.22f)
            for (seg in -3..3) {
                val ang = seg * 0.22
                sr.color = arcC
                sr.circle(
                    cx + cos(ang).toFloat() * ar,
                    cy + sin(ang).toFloat() * ar,
                    size * 0.028f, 5
                )
            }
        }
    }

    // ── Animated waveform icon (Music) ────────────────────────────────────────
    private fun drawMusicIcon(sr: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val bars  = 5
        val barW  = size * 0.12f
        val maxH  = size * 0.55f
        val total = bars * barW + (bars - 1) * barW * 0.6f
        var bx    = cx - total / 2f
        for (i in 0 until bars) {
            val phase = t * 3.5f + i * 0.9f
            val barH  = maxH * (0.30f + 0.70f * ((sin(phase.toDouble()).toFloat() + 1f) / 2f))
            sr.color  = Color(color.r, color.g, color.b, color.a * (0.50f + 0.50f * (barH / maxH)))
            fillRoundRect(sr, bx, cy - barH / 2f, barW, barH, barW / 2f)
            bx += barW + barW * 0.6f
        }
    }

    // ── Vibration / phone icon (Haptics) ──────────────────────────────────────
    private fun drawHapticsIcon(sr: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val pulse = 0.55f + 0.45f * sin(t.toDouble() * 4.0).toFloat()
        val pw = size * 0.34f; val ph = size * 0.54f
        sr.color = Color(color.r, color.g, color.b, color.a * 0.82f)
        fillRoundRect(sr, cx - pw / 2f, cy - ph / 2f, pw, ph, pw * 0.25f)
        for (i in 1..2) {
            val ax = cx - pw / 2f - i * size * 0.18f
            val al = color.a * 0.55f * pulse / i
            sr.color = Color(color.r, color.g, color.b, al)
            sr.rectLine(ax, cy - size * 0.18f, ax, cy + size * 0.18f, size * 0.045f)
        }
        for (i in 1..2) {
            val ax = cx + pw / 2f + i * size * 0.18f
            val al = color.a * 0.55f * pulse / i
            sr.color = Color(color.r, color.g, color.b, al)
            sr.rectLine(ax, cy - size * 0.18f, ax, cy + size * 0.18f, size * 0.045f)
        }
    }

    // ── 16-segment neon slider ────────────────────────────────────────────────
    private fun drawSegmentedSlider(sr: ShapeRenderer, b: Rectangle, value: Float,
                                     trackColor: Color, accentColor: Color) {
        val segments = 16
        val segGap   = b.width * 0.012f
        val segW     = (b.width - segGap * (segments - 1)) / segments
        val r        = b.height / 2f
        val filled   = (value * segments).toInt()

        for (i in 0 until segments) {
            val sx = b.x + i * (segW + segGap)
            when {
                i < filled  -> { sr.color = accentColor; fillRoundRect(sr, sx, b.y, segW, b.height, r * 0.55f) }
                i == filled -> {
                    val partial = (value * segments - filled).coerceIn(0f, 1f)
                    sr.color = Color(trackColor.r, trackColor.g, trackColor.b, 0.80f)
                    fillRoundRect(sr, sx, b.y, segW, b.height, r * 0.55f)
                    if (partial > 0.05f) {
                        sr.color = Color(accentColor.r, accentColor.g, accentColor.b, partial)
                        fillRoundRect(sr, sx, b.y, segW * partial, b.height, r * 0.55f)
                    }
                }
                else        -> { sr.color = Color(trackColor.r, trackColor.g, trackColor.b, 0.80f); fillRoundRect(sr, sx, b.y, segW, b.height, r * 0.55f) }
            }
        }

        // Knob: glow halo → outer ring → white fill → colour core
        val kx = b.x + value * b.width
        sr.color = Color(accentColor.r, accentColor.g, accentColor.b, 0.18f)
        sr.circle(kx, b.y + r, r * 2.1f, 22)
        sr.color = Color(accentColor.r, accentColor.g, accentColor.b, 0.48f)
        sr.circle(kx, b.y + r, r * 1.28f, 22)
        sr.color = Color.WHITE
        sr.circle(kx, b.y + r, r * 0.75f, 22)
        sr.color = Color(accentColor.r, accentColor.g, accentColor.b, 0.62f)
        sr.circle(kx, b.y + r, r * 0.36f, 14)
    }

    // ── Energy pill toggle ────────────────────────────────────────────────────
    private fun drawEnergyToggle(sr: ShapeRenderer, b: Rectangle, on: Boolean) {
        val r    = b.height / 2f
        val onC  = Color(0f,    0.80f, 0.38f, 1f)
        val offC = Color(0.13f, 0.13f, 0.20f, 1f)
        val borC = if (on) Color(0f, 1f, 0.52f, 0.88f) else Color(0.28f, 0.28f, 0.45f, 0.65f)
        // Glow when ON
        if (on) {
            val gp = 0.65f + 0.35f * sin(t.toDouble() * 2.2).toFloat()
            sr.color = Color(0f, 0.78f, 0.36f, 0.18f * gp)
            fillRoundRect(sr, b.x - 6f, b.y - 6f, b.width + 12f, b.height + 12f, r + 6f)
        }
        sr.color = borC; fillRoundRect(sr, b.x - 2f, b.y - 2f, b.width + 4f, b.height + 4f, r + 2f)
        sr.color = if (on) onC else offC; fillRoundRect(sr, b.x, b.y, b.width, b.height, r)
        val kx = if (on) b.x + b.width - r else b.x + r
        sr.color = Color(1f, 1f, 1f, 0.18f); sr.circle(kx, b.y + r, r * 1.45f, 22)
        sr.color = Color.WHITE;               sr.circle(kx, b.y + r, r * 0.84f, 24)
        if (on) {
            sr.color = Color(0f, 1f, 0.52f, 0.55f); sr.circle(kx, b.y + r, r * 0.42f, 14)
        }
    }

    // ── Rounded rect fill ─────────────────────────────────────────────────────
    private fun fillRoundRect(sr: ShapeRenderer, x: Float, y: Float, w: Float, h: Float, r: Float) {
        val cr = r.coerceAtMost(w / 2f).coerceAtMost(h / 2f).coerceAtLeast(0f)
        sr.rect(x + cr, y, w - cr * 2f, h)
        sr.rect(x, y + cr, cr, h - cr * 2f)
        sr.rect(x + w - cr, y + cr, cr, h - cr * 2f)
        sr.circle(x + cr,     y + cr,     cr, 24)
        sr.circle(x + w - cr, y + cr,     cr, 24)
        sr.circle(x + cr,     y + h - cr, cr, 24)
        sr.circle(x + w - cr, y + h - cr, cr, 24)
    }

    override fun dispose() {
        batch.dispose()
        sr.dispose()
        titleFont.dispose()
        labelFont.dispose()
        valueFont.dispose()
        smallFont.dispose()
    }
}
