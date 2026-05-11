package com.gravityshift.core.game.layout

import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2

/**
 * Layout for the screen-space bottom HUD art panel ([textures/bottom_hud_panel.png]).
 * Panel uses the same full usable width as the top HUD ([HudLayoutContext.topBarContentW]);
 * height follows texture aspect ratio (width × height/width).
 */
object BottomHudLayout {

    /** Source asset pixel size (must match bundled PNG). */
    const val TEXTURE_WIDTH_PX = 1024f
    const val TEXTURE_HEIGHT_PX = 168f

    /** Horizontal anchor centers, fraction of panel width from [Rectangle.x]. */
    const val ANCHOR_WORLD_FRAC = 0.18f
    const val ANCHOR_LEVEL_FRAC = 0.50f
    const val ANCHOR_GRAVITY_FRAC = 0.78f
    const val ANCHOR_RESTART_FRAC = 0.90f

    /** Label row above value row (GL y up — higher fraction = higher on screen). */
    private const val LABEL_ROW_Y_FRAC = 0.70f
    private const val VALUE_ROW_Y_FRAC = 0.51f

    fun textureAspectHeightOverWidth(): Float =
        (TEXTURE_HEIGHT_PX / TEXTURE_WIDTH_PX).coerceAtLeast(1e-4f)

    /**
     * @param hudRect Panel bounds in GL screen space (origin bottom-left, y up).
     */
    fun computeMetrics(hudRect: Rectangle, density: Float, uiScale: Float): BottomHudMetrics {
        val d = density.coerceAtLeast(0.75f)
        val u = uiScale.coerceIn(0.92f, 1.2f)
        val x = hudRect.x
        val y = hudRect.y
        val w = hudRect.width
        val h = hudRect.height

        val worldCx = x + w * ANCHOR_WORLD_FRAC
        val levelCx = x + w * ANCHOR_LEVEL_FRAC
        val gravityCx = x + w * ANCHOR_GRAVITY_FRAC
        val restartCx = x + w * ANCHOR_RESTART_FRAC
        val midY = y + h * 0.5f

        val iconSize = (h * 0.42f).coerceIn(24f * d, 56f * d)
        val labelScale = (h * 0.155f / 18f).coerceIn(0.88f, 1.72f) * u
        val valueScale = (h * 0.168f / 18f).coerceIn(0.72f, 1.42f) * u

        return BottomHudMetrics(
            hudRect = Rectangle(hudRect),
            worldAnchor = Vector2(worldCx, midY),
            levelAnchor = Vector2(levelCx, midY),
            gravityAnchor = Vector2(gravityCx, midY),
            restartAnchor = Vector2(restartCx, midY),
            iconSize = iconSize,
            worldLabelBaselineY = y + h * LABEL_ROW_Y_FRAC,
            worldValueBaselineY = y + h * VALUE_ROW_Y_FRAC,
            levelLabelBaselineY = y + h * LABEL_ROW_Y_FRAC,
            levelNumberBaselineY = y + h * VALUE_ROW_Y_FRAC,
            labelFontScale = labelScale,
            valueFontScale = valueScale
        )
    }

    /** Shortest-path lerp between two angles in degrees. */
    fun lerpAngleDeg(from: Float, to: Float, t: Float): Float {
        val tt = t.coerceIn(0f, 1f)
        var delta = (to - from) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return from + delta * tt
    }
}

data class BottomHudMetrics(
    val hudRect: Rectangle,
    val worldAnchor: Vector2,
    val levelAnchor: Vector2,
    val gravityAnchor: Vector2,
    val restartAnchor: Vector2,
    val iconSize: Float,
    val worldLabelBaselineY: Float,
    val worldValueBaselineY: Float,
    val levelNumberBaselineY: Float,
    val levelLabelBaselineY: Float,
    val labelFontScale: Float,
    val valueFontScale: Float
)
