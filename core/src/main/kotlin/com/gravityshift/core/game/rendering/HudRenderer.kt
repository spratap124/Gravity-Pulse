package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.game.gravity.GravityDirection
import com.gravityshift.core.game.state.GameSession
import com.gravityshift.core.game.state.GameState
import kotlin.math.cos
import kotlin.math.sin

enum class HudButton {
    PAUSE,
    RESUME,
    RETRY,
    NEXT_LEVEL,
    BACK_TO_MENU
}

class HudRenderer {

    private val batch = SpriteBatch()
    private val shapeRenderer = ShapeRenderer().apply { setAutoShapeType(true) }
    private val font = BitmapFont().apply {
        data.setScale(2f)
        color = Color.WHITE
    }
    private val titleFont = BitmapFont().apply {
        data.setScale(3.5f)
        color = Color.WHITE
    }
    private val btnFont = BitmapFont().apply {
        data.setScale(2.2f)
        color = Color.WHITE
    }
    private val layout = GlyphLayout()

    private val buttonBounds = mutableMapOf<HudButton, Rectangle>()

    fun hitTest(screenX: Float, screenY: Float): HudButton? {
        val y = Gdx.graphics.height - screenY
        for ((button, rect) in buttonBounds) {
            if (rect.contains(screenX, y)) return button
        }
        return null
    }

    fun render(session: GameSession, levelName: String, parSwipes: Int) {
        buttonBounds.clear()
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val hudMatrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        renderGravityArrow(hudMatrix, session.gravityDirection, w, h)

        if (session.state == GameState.PLAYING) {
            renderPauseButton(hudMatrix, w, h)
        }

        renderTextHud(hudMatrix, session, levelName, parSwipes, w, h)

        when (session.state) {
            GameState.PAUSED -> renderPausedOverlay(hudMatrix, w, h)
            GameState.GAME_OVER -> renderGameOverOverlay(hudMatrix, w, h)
            GameState.LEVEL_COMPLETE -> renderLevelCompleteOverlay(hudMatrix, session, w, h)
            else -> {}
        }
    }

    // --- Playing HUD ---

    private fun renderGravityArrow(matrix: Matrix4, direction: GravityDirection, @Suppress("UNUSED_PARAMETER") w: Float, h: Float) {
        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        val cx = 60f
        val cy = h - 60f
        val arrowLen = 30f

        shapeRenderer.color = Color(0.15f, 0.15f, 0.25f, 0.7f)
        shapeRenderer.circle(cx, cy, 40f, 24)

        shapeRenderer.color = Color(0.3f, 0.8f, 1f, 1f)
        val angle = when (direction) {
            GravityDirection.DOWN -> -Math.PI.toFloat() / 2f
            GravityDirection.UP -> Math.PI.toFloat() / 2f
            GravityDirection.LEFT -> Math.PI.toFloat()
            GravityDirection.RIGHT -> 0f
        }
        val tipX = cx + cos(angle) * arrowLen
        val tipY = cy + sin(angle) * arrowLen
        val perpX = -sin(angle) * 12f
        val perpY = cos(angle) * 12f

        shapeRenderer.triangle(
            cx - cos(angle) * 10f + perpX, cy - sin(angle) * 10f + perpY,
            cx - cos(angle) * 10f - perpX, cy - sin(angle) * 10f - perpY,
            tipX, tipY
        )
        shapeRenderer.end()
    }

    private fun renderPauseButton(matrix: Matrix4, w: Float, h: Float) {
        val btnSize = 72f
        val margin = 20f
        val bx = w - btnSize - margin
        val by = h - btnSize - margin
        buttonBounds[HudButton.PAUSE] = Rectangle(bx, by, btnSize, btnSize)

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        shapeRenderer.color = Color(0.15f, 0.15f, 0.25f, 0.7f)
        shapeRenderer.circle(bx + btnSize / 2f, by + btnSize / 2f, btnSize / 2f, 24)

        shapeRenderer.color = Color.WHITE
        val barW = 8f
        val barH = 28f
        val gap = 6f
        val cx = bx + btnSize / 2f
        val cy = by + btnSize / 2f
        shapeRenderer.rect(cx - gap - barW, cy - barH / 2f, barW, barH)
        shapeRenderer.rect(cx + gap, cy - barH / 2f, barW, barH)

        shapeRenderer.end()
    }

    private fun renderTextHud(
        matrix: Matrix4, session: GameSession, levelName: String,
        parSwipes: Int, w: Float, h: Float
    ) {
        batch.projectionMatrix = matrix
        batch.begin()

        layout.setText(font, levelName)
        font.draw(batch, levelName, (w - layout.width) / 2f, h - 30f)

        val timerText = "%.1f s".format(session.timerSec)
        layout.setText(font, timerText)
        font.draw(batch, timerText, w - layout.width - 24f, 60f)

        val swipeText = "Swipes: ${session.swipeCount} / $parSwipes"
        font.draw(batch, swipeText, 24f, 60f)

        batch.end()
    }

    // --- Overlay backgrounds ---

    private fun renderDimmedBackground(matrix: Matrix4, w: Float, h: Float, color: Color) {
        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = color
        shapeRenderer.rect(0f, 0f, w, h)
        shapeRenderer.end()
    }

    // --- Paused overlay ---

    private fun renderPausedOverlay(matrix: Matrix4, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h, Color(0.1f, 0.1f, 0.25f, 0.88f))

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val resumeY = h / 2f + 30f
        val backY = h / 2f - 65f

        drawOverlayButton(matrix, cx, resumeY, btnW, btnH, "RESUME", HudButton.RESUME, Color(0.15f, 0.55f, 0.3f, 1f))
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU, Color(0.4f, 0.25f, 0.25f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()
        titleFont.color = Color.WHITE
        layout.setText(titleFont, "PAUSED")
        titleFont.draw(batch, "PAUSED", (w - layout.width) / 2f, h / 2f + 180f)
        batch.end()
    }

    // --- Game over overlay ---

    private fun renderGameOverOverlay(matrix: Matrix4, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h, Color(0.3f, 0.06f, 0.06f, 0.88f))

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val retryY = h / 2f + 10f
        val backY = h / 2f - 85f

        drawOverlayButton(matrix, cx, retryY, btnW, btnH, "RETRY", HudButton.RETRY, Color(0.6f, 0.2f, 0.2f, 1f))
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU, Color(0.35f, 0.2f, 0.2f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()
        titleFont.color = Color(1f, 0.3f, 0.3f, 1f)
        layout.setText(titleFont, "GAME OVER")
        titleFont.draw(batch, "GAME OVER", (w - layout.width) / 2f, h / 2f + 160f)
        batch.end()
    }

    // --- Level complete overlay ---

    private fun renderLevelCompleteOverlay(matrix: Matrix4, session: GameSession, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h, Color(0.04f, 0.18f, 0.08f, 0.88f))

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val nextY = h / 2f - 40f
        val backY = h / 2f - 135f

        drawOverlayButton(matrix, cx, nextY, btnW, btnH, "NEXT LEVEL", HudButton.NEXT_LEVEL, Color(0.12f, 0.5f, 0.25f, 1f))
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU, Color(0.3f, 0.3f, 0.4f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()

        titleFont.color = Color(0.2f, 1f, 0.4f, 1f)
        layout.setText(titleFont, "LEVEL COMPLETE!")
        titleFont.draw(batch, "LEVEL COMPLETE!", (w - layout.width) / 2f, h / 2f + 180f)

        font.color = Color.WHITE
        val timeText = "Time: ${"%.2f".format(session.timerSec)}s"
        layout.setText(font, timeText)
        font.draw(batch, timeText, (w - layout.width) / 2f, h / 2f + 90f)

        val swipeText = "Swipes: ${session.swipeCount}"
        layout.setText(font, swipeText)
        font.draw(batch, swipeText, (w - layout.width) / 2f, h / 2f + 45f)

        batch.end()
    }

    // --- Button drawing helper ---

    private fun drawOverlayButton(
        matrix: Matrix4, x: Float, y: Float, w: Float, h: Float,
        label: String, button: HudButton, color: Color
    ) {
        buttonBounds[button] = Rectangle(x, y, w, h)

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        shapeRenderer.color = Color(color.r + 0.12f, color.g + 0.12f, color.b + 0.12f, 1f)
        shapeRenderer.rect(x, y, w, h)

        shapeRenderer.color = color
        shapeRenderer.rect(x + 3f, y + 3f, w - 6f, h - 6f)

        shapeRenderer.end()

        batch.projectionMatrix = matrix
        batch.begin()
        btnFont.color = Color.WHITE
        layout.setText(btnFont, label)
        btnFont.draw(batch, label, x + (w - layout.width) / 2f, y + h / 2f + layout.height / 2f)
        batch.end()
    }

    fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        font.dispose()
        titleFont.dispose()
        btnFont.dispose()
    }
}
