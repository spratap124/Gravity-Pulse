package com.gravityshift.core.game.rendering

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer

/**
 * Reusable PLAY / SETTINGS-style neon menu chips.
 *
 * Typical usage (two-pass rendering):
 * ```
 * sr.begin(ShapeRenderer.ShapeType.Filled)
 * CyberMenuButton.draw(sr, x, y, w, h, CyberMenuButton.Style.CYAN_PRIMARY)
 * sr.end()
 *
 * batch.begin()
 * CyberMenuButton.drawLabel(batch, font, glyphLayout, "PLAY", x, y, w, h, CyberMenuButton.Style.CYAN_PRIMARY)
 * batch.end()
 * ```
 *
 * Geometry: corner radius `h * 0.30`, **3px** stroke, subtle inner highlight strip.
 */
object CyberMenuButton {

    enum class Style {
        /** Cyan rim + ocean fill — PLAY, pause RESUME, primary actions. */
        CYAN_PRIMARY,

        /** Violet rim + deep purple fill — SETTINGS, pause BACK TO MENU, secondary actions. */
        PURPLE_SECONDARY,
    }

    private val cyanFill   = Color(0.02f, 0.38f, 0.58f, 1f)
    private val cyanBorder = Color(0.08f, 0.92f, 1.00f, 1f)

    private val purpleFill   = Color(0.08f, 0.02f, 0.20f, 1f)
    private val purpleBorder = Color(0.60f, 0.10f, 0.95f, 1f)


    fun colors(style: Style): Pair<Color, Color> =
        when (style) {
            Style.CYAN_PRIMARY -> cyanFill to cyanBorder
            Style.PURPLE_SECONDARY -> purpleFill to purpleBorder
        }

    fun labelColor(style: Style): Color =
        when (style) {
            Style.CYAN_PRIMARY -> Color(1f, 1f, 1f, 1f)
            Style.PURPLE_SECONDARY -> Color(0.88f, 0.62f, 1f, 1f)
        }

    /**
     * Filled neon chip: outer rim → body → inner highlight.
     * Caller brackets with [ShapeRenderer.begin]/[ShapeRenderer.end] (`Filled`).
     */
    fun draw(sr: ShapeRenderer, x: Float, y: Float, w: Float, h: Float, style: Style) {
        val (fill, border) = colors(style)
        val r = h * 0.30f
        val bw = 3f

        sr.color = border
        fillRoundRect(sr, x - bw, y - bw, w + bw * 2f, h + bw * 2f, r + bw)

        sr.color = fill
        fillRoundRect(sr, x, y, w, h, r)
    }

    /**
     * Centres [text] inside the chip bounds using LibGDX font baseline conventions.
     * Does **not** change [BitmapFont.data.scaleX/Y]; set scale on [font] before calling when needed.
     *
     * @param snapPx optional pixel snapping (e.g. HUD crisp rounding).
     */
    fun drawLabel(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        style: Style,
        snapPx: (Float) -> Float = { it },
        /** Vertical baseline tweak (negative shifts text slightly toward button bottom). */
        baselineDy: Float = 0f,
    ) {
        font.color = labelColor(style)
        layout.setText(font, text)
        val tx = snapPx(x + (w - layout.width) / 2f)
        val ty = snapPx(y + h / 2f + layout.height / 2f + baselineDy)
        font.draw(batch, text, tx, ty)
    }

    private fun fillRoundRect(sr: ShapeRenderer, x: Float, y: Float, w: Float, h: Float, r: Float) {
        val cr = r.coerceAtMost(w / 2f).coerceAtMost(h / 2f).coerceAtLeast(0f)
        sr.rect(x + cr, y, w - cr * 2f, h)
        sr.rect(x, y + cr, cr, h - cr * 2f)
        sr.rect(x + w - cr, y + cr, cr, h - cr * 2f)
        sr.circle(x + cr, y + cr, cr, 28)
        sr.circle(x + w - cr, y + cr, cr, 28)
        sr.circle(x + cr, y + h - cr, cr, 28)
        sr.circle(x + w - cr, y + h - cr, cr, 28)
    }
}
