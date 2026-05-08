package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Texture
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
    private val titleFont = BitmapFont().apply { data.setScale(2.8f) }
    private val labelFont = BitmapFont().apply { data.setScale(2f) }
    private val smallFont = BitmapFont().apply { data.setScale(1.6f) }
    private val bigTitleFont = BitmapFont().apply { data.setScale(3.5f) }
    private val btnFont = BitmapFont().apply { data.setScale(2.2f) }
    private val layout = GlyphLayout()

    private val restartTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/btn_restart.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val buttonBounds = mutableMapOf<HudButton, Rectangle>()
    private var elapsed = 0f

    fun hitTest(screenX: Float, screenY: Float): HudButton? {
        val y = Gdx.graphics.height - screenY
        for ((button, rect) in buttonBounds) {
            if (rect.contains(screenX, y)) return button
        }
        return null
    }

    fun render(session: GameSession, info: HudLevelInfo) {
        elapsed += Gdx.graphics.deltaTime
        buttonBounds.clear()
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        if (session.state == GameState.PLAYING || session.state == GameState.PAUSED ||
            session.state == GameState.GAME_OVER || session.state == GameState.LEVEL_COMPLETE) {
            renderTopBar(matrix, session, info, w, h)
            renderBottomBar(matrix, info, w, h)
        }

        when (session.state) {
            GameState.PAUSED -> renderPausedOverlay(matrix, w, h)
            GameState.GAME_OVER -> renderGameOverOverlay(matrix, w, h)
            GameState.LEVEL_COMPLETE -> renderLevelCompleteOverlay(matrix, session, w, h)
            else -> {}
        }
    }

    // Legacy compat: old signature still works
    fun render(session: GameSession, levelName: String, parSwipes: Int) {
        render(session, HudLevelInfo(levelName, 1, 1, parSwipes, 0))
    }

    // ─── TOP BAR ─────────────────────────────────────────────────────────────────

    private fun renderTopBar(matrix: Matrix4, session: GameSession, info: HudLevelInfo, w: Float, h: Float) {
        val barH = 130f
        val margin = 16f

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        // Top bar background panel
        sr.color = Color(0.02f, 0.02f, 0.06f, 0.85f)
        sr.rect(0f, h - barH, w, barH)

        // Bottom edge glow line
        sr.color = Color(0f, 0.5f, 0.8f, 0.5f)
        sr.rect(0f, h - barH, w, 1.5f)
        sr.color = Color(0f, 0.4f, 0.7f, 0.2f)
        sr.rect(0f, h - barH - 3f, w, 3f)

        // --- Gravity Direction Indicator (top-left) ---
        val gravCx = margin + 38f
        val gravCy = h - barH / 2f + 10f
        renderGravityIndicator(session.gravityDirection, gravCx, gravCy)

        // --- Pause Button (top-right) ---
        if (session.state == GameState.PLAYING) {
            val pauseSize = 56f
            val pauseX = w - margin - pauseSize
            val pauseY = h - barH / 2f - pauseSize / 2f + 10f
            buttonBounds[HudButton.PAUSE] = Rectangle(pauseX - 8f, pauseY - 8f, pauseSize + 16f, pauseSize + 16f)
            renderPauseBtn(pauseX, pauseY, pauseSize)
        }

        // --- Timer (right of center, before pause) ---
        val timerX = w - margin - 140f
        val timerY = h - barH / 2f + 10f
        renderTimerPanel(session.timerSec, timerX, timerY)

        sr.end()

        // --- Text elements ---
        batch.projectionMatrix = matrix
        batch.begin()

        // Swipe counter (below gravity indicator)
        smallFont.color = NeonTheme.UI_TEXT
        val swipeLabel = "SWIPES"
        layout.setText(smallFont, swipeLabel)
        smallFont.draw(batch, swipeLabel, gravCx - layout.width / 2f, gravCy - 38f)

        labelFont.color = NeonTheme.BALL_CORE
        val swipeVal = "${session.swipeCount}/${info.parSwipes}"
        layout.setText(labelFont, swipeVal)
        labelFont.draw(batch, swipeVal, gravCx - layout.width / 2f, gravCy - 52f)

        // Level name (center top)
        titleFont.color = NeonTheme.UI_TEXT
        layout.setText(titleFont, info.levelName)
        titleFont.draw(batch, info.levelName, (w - layout.width) / 2f, h - 18f)

        // Stars below level name
        val starsY = h - 58f
        renderStars(info.stars, w / 2f, starsY)

        // Timer value text (over the timer panel)
        labelFont.color = NeonTheme.UI_TEXT
        val timerStr = "%.1fs".format(session.timerSec)
        layout.setText(labelFont, timerStr)
        labelFont.draw(batch, timerStr, timerX - layout.width / 2f + 18f, timerY + layout.height / 2f)

        batch.end()
    }

    private fun renderGravityIndicator(direction: GravityDirection, cx: Float, cy: Float) {
        val radius = 28f

        // Dark background circle
        sr.color = Color(0.03f, 0.04f, 0.1f, 0.9f)
        sr.circle(cx, cy, radius + 4f, 24)

        // Neon ring
        sr.color = Color(NeonTheme.BALL_CORE.r, NeonTheme.BALL_CORE.g, NeonTheme.BALL_CORE.b, 0.6f)
        sr.circle(cx, cy, radius + 2f, 24)
        sr.color = Color(0.03f, 0.04f, 0.1f, 1f)
        sr.circle(cx, cy, radius - 1f, 24)

        // Direction arrow
        sr.color = NeonTheme.BALL_CORE
        val angle = when (direction) {
            GravityDirection.DOWN -> -Math.PI.toFloat() / 2f
            GravityDirection.UP -> Math.PI.toFloat() / 2f
            GravityDirection.LEFT -> Math.PI.toFloat()
            GravityDirection.RIGHT -> 0f
        }
        val arrowLen = radius * 0.7f
        val tipX = cx + cos(angle) * arrowLen
        val tipY = cy + sin(angle) * arrowLen
        val perpX = -sin(angle) * 9f
        val perpY = cos(angle) * 9f

        sr.triangle(
            cx - cos(angle) * 8f + perpX, cy - sin(angle) * 8f + perpY,
            cx - cos(angle) * 8f - perpX, cy - sin(angle) * 8f - perpY,
            tipX, tipY
        )
    }

    private fun renderPauseBtn(x: Float, y: Float, size: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        val r = size / 2f

        // Background
        sr.color = Color(0.03f, 0.04f, 0.1f, 0.9f)
        sr.circle(cx, cy, r + 3f, 20)

        // Neon ring
        sr.color = Color(NeonTheme.UI_TEXT.r, NeonTheme.UI_TEXT.g, NeonTheme.UI_TEXT.b, 0.5f)
        sr.circle(cx, cy, r + 1f, 20)
        sr.color = Color(0.03f, 0.04f, 0.1f, 1f)
        sr.circle(cx, cy, r - 2f, 20)

        // Pause bars
        sr.color = NeonTheme.UI_TEXT
        val barW = 6f
        val barH = 20f
        val gap = 5f
        sr.rect(cx - gap - barW, cy - barH / 2f, barW, barH)
        sr.rect(cx + gap, cy - barH / 2f, barW, barH)
    }

    private fun renderTimerPanel(timeSec: Float, cx: Float, cy: Float) {
        val panelW = 110f
        val panelH = 44f
        val px = cx - panelW / 2f
        val py = cy - panelH / 2f

        // Panel background
        sr.color = Color(0.03f, 0.04f, 0.1f, 0.85f)
        sr.rect(px, py, panelW, panelH)

        // Neon border
        sr.color = Color(0f, 0.6f, 0.8f, 0.5f)
        sr.rect(px, py, panelW, 1.5f)
        sr.rect(px, py + panelH - 1.5f, panelW, 1.5f)
        sr.rect(px, py, 1.5f, panelH)
        sr.rect(px + panelW - 1.5f, py, 1.5f, panelH)

        // Small clock circle
        val clockR = 8f
        val clockCx = px + 20f
        val clockCy = cy
        sr.color = NeonTheme.BALL_CORE
        sr.circle(clockCx, clockCy, clockR, 12)
        sr.color = Color(0.03f, 0.04f, 0.1f, 1f)
        sr.circle(clockCx, clockCy, clockR - 2f, 12)
        sr.color = NeonTheme.BALL_CORE
        sr.rectLine(clockCx, clockCy, clockCx, clockCy + clockR * 0.5f, 1.5f)
        sr.rectLine(clockCx, clockCy, clockCx + clockR * 0.4f, clockCy, 1.5f)
    }

    private fun renderStars(earnedStars: Int, cx: Float, y: Float) {
        val starSpacing = 26f
        val totalStars = 3
        val startX = cx - ((totalStars - 1) * starSpacing) / 2f

        for (i in 0 until totalStars) {
            val sx = startX + i * starSpacing
            val filled = i < earnedStars
            if (filled) {
                smallFont.color = NeonTheme.BALL_CORE
                layout.setText(smallFont, "\u25C6")
            } else {
                smallFont.color = Color(0.2f, 0.3f, 0.4f, 0.6f)
                layout.setText(smallFont, "\u25C7")
            }
            smallFont.draw(batch, layout, sx - layout.width / 2f, y + layout.height / 2f)
        }
    }

    // ─── BOTTOM BAR ──────────────────────────────────────────────────────────────

    private fun renderBottomBar(matrix: Matrix4, info: HudLevelInfo, w: Float, h: Float) {
        val barH = 80f
        val margin = 16f

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        // Bottom bar background
        sr.color = Color(0.02f, 0.02f, 0.06f, 0.85f)
        sr.rect(0f, 0f, w, barH)

        // Top edge glow line
        sr.color = Color(0f, 0.5f, 0.8f, 0.5f)
        sr.rect(0f, barH - 1.5f, w, 1.5f)
        sr.color = Color(0f, 0.4f, 0.7f, 0.2f)
        sr.rect(0f, barH, w, 3f)

        // --- World panel (bottom-left) ---
        val worldPanelW = 130f
        val worldPanelH = 44f
        val worldX = margin
        val worldY = (barH - worldPanelH) / 2f
        renderSmallPanel(worldX, worldY, worldPanelW, worldPanelH, Color(0f, 0.4f, 0.6f, 0.4f))

        // Globe icon
        val globeR = 10f
        val globeCx = worldX + 22f
        val globeCy = worldY + worldPanelH / 2f
        sr.color = NeonTheme.BALL_CORE
        sr.circle(globeCx, globeCy, globeR, 12)
        sr.color = Color(0.03f, 0.04f, 0.1f, 1f)
        sr.circle(globeCx, globeCy, globeR - 2.5f, 12)
        sr.color = NeonTheme.BALL_CORE
        sr.rectLine(globeCx - globeR + 2f, globeCy, globeCx + globeR - 2f, globeCy, 1.2f)

        // --- Level number panel (bottom-center) ---
        val levelPanelW = 170f
        val levelPanelH = 50f
        val levelX = (w - levelPanelW) / 2f
        val levelY = (barH - levelPanelH) / 2f
        renderHighlightPanel(levelX, levelY, levelPanelW, levelPanelH)

        // --- Restart button (bottom-right) ---
        val restartW = 150f
        val restartH = 50f
        val restartX = w - margin - restartW
        val restartY = (barH - restartH) / 2f
        buttonBounds[HudButton.RESTART] = Rectangle(restartX, restartY, restartW, restartH)

        sr.end()

        // Draw restart button texture
        batch.projectionMatrix = matrix
        batch.begin()
        restartTexture?.let { tex ->
            batch.draw(tex, restartX, restartY, restartW, restartH)
        }
        batch.end()

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)
        sr.end()

        // --- Text ---
        batch.projectionMatrix = matrix
        batch.begin()

        // World label
        smallFont.color = NeonTheme.UI_TEXT
        val worldText = "WORLD ${info.worldNumber}"
        layout.setText(smallFont, worldText)
        smallFont.draw(batch, worldText, worldX + 38f, worldY + worldPanelH / 2f + layout.height / 2f)

        // Level number
        labelFont.color = NeonTheme.UI_TEXT
        val levelText = "LEVEL ${info.levelNumber}"
        layout.setText(labelFont, levelText)
        labelFont.draw(batch, levelText, levelX + (levelPanelW - layout.width) / 2f,
            levelY + levelPanelH / 2f + layout.height / 2f)

        batch.end()
    }

    private fun renderSmallPanel(x: Float, y: Float, w: Float, h: Float, borderColor: Color) {
        sr.color = Color(0.03f, 0.04f, 0.1f, 0.9f)
        sr.rect(x, y, w, h)
        sr.color = borderColor
        sr.rect(x, y, w, 1.2f)
        sr.rect(x, y + h - 1.2f, w, 1.2f)
        sr.rect(x, y, 1.2f, h)
        sr.rect(x + w - 1.2f, y, 1.2f, h)
    }

    private fun renderHighlightPanel(x: Float, y: Float, w: Float, h: Float) {
        // Outer glow
        sr.color = Color(0f, 0.5f, 0.8f, 0.15f)
        sr.rect(x - 3f, y - 3f, w + 6f, h + 6f)

        // Background
        sr.color = Color(0.03f, 0.06f, 0.14f, 0.95f)
        sr.rect(x, y, w, h)

        // Neon border (brighter)
        sr.color = Color(0f, 0.6f, 0.9f, 0.7f)
        sr.rect(x, y, w, 2f)
        sr.rect(x, y + h - 2f, w, 2f)
        sr.rect(x, y, 2f, h)
        sr.rect(x + w - 2f, y, 2f, h)

        // Corner accents
        val cornerSize = 6f
        sr.color = NeonTheme.BALL_CORE
        sr.rect(x, y, cornerSize, 2.5f)
        sr.rect(x, y, 2.5f, cornerSize)
        sr.rect(x + w - cornerSize, y, cornerSize, 2.5f)
        sr.rect(x + w - 2.5f, y, 2.5f, cornerSize)
        sr.rect(x, y + h - 2.5f, cornerSize, 2.5f)
        sr.rect(x, y + h - cornerSize, 2.5f, cornerSize)
        sr.rect(x + w - cornerSize, y + h - 2.5f, cornerSize, 2.5f)
        sr.rect(x + w - 2.5f, y + h - cornerSize, 2.5f, cornerSize)
    }

    // ─── OVERLAYS ────────────────────────────────────────────────────────────────

    private fun renderDimmedBackground(matrix: Matrix4, w: Float, h: Float) {
        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)
        sr.color = NeonTheme.UI_OVERLAY_DIM
        sr.rect(0f, 0f, w, h)
        sr.end()
    }

    private fun renderPausedOverlay(matrix: Matrix4, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h)

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val resumeY = h / 2f + 30f
        val backY = h / 2f - 65f

        drawOverlayButton(matrix, cx, resumeY, btnW, btnH, "RESUME", HudButton.RESUME,
            NeonTheme.UI_BUTTON_PRIMARY, NeonTheme.UI_BUTTON_ACCENT)
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()
        bigTitleFont.color = NeonTheme.UI_TITLE
        layout.setText(bigTitleFont, "PAUSED")
        bigTitleFont.draw(batch, "PAUSED", (w - layout.width) / 2f, h / 2f + 180f)
        batch.end()
    }

    private fun renderGameOverOverlay(matrix: Matrix4, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h)

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val retryY = h / 2f + 10f
        val backY = h / 2f - 85f

        drawOverlayButton(matrix, cx, retryY, btnW, btnH, "RETRY", HudButton.RETRY,
            NeonTheme.UI_BUTTON_DANGER, Color(0.7f, 0.1f, 0.2f, 1f))
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()
        bigTitleFont.color = Color(1f, 0.15f, 0.3f, 1f)
        layout.setText(bigTitleFont, "GAME OVER")
        bigTitleFont.draw(batch, "GAME OVER", (w - layout.width) / 2f, h / 2f + 160f)
        batch.end()
    }

    private fun renderLevelCompleteOverlay(matrix: Matrix4, session: GameSession, w: Float, h: Float) {
        renderDimmedBackground(matrix, w, h)

        val btnW = 300f
        val btnH = 72f
        val cx = (w - btnW) / 2f

        val nextY = h / 2f - 40f
        val backY = h / 2f - 135f

        drawOverlayButton(matrix, cx, nextY, btnW, btnH, "NEXT LEVEL", HudButton.NEXT_LEVEL,
            NeonTheme.UI_BUTTON_PRIMARY, NeonTheme.UI_BUTTON_ACCENT)
        drawOverlayButton(matrix, cx, backY, btnW, btnH, "BACK TO MENU", HudButton.BACK_TO_MENU,
            NeonTheme.UI_BUTTON_MUTED, Color(0.3f, 0.3f, 0.5f, 1f))

        batch.projectionMatrix = matrix
        batch.begin()

        bigTitleFont.color = NeonTheme.GOAL_CORE
        layout.setText(bigTitleFont, "LEVEL COMPLETE!")
        bigTitleFont.draw(batch, "LEVEL COMPLETE!", (w - layout.width) / 2f, h / 2f + 180f)

        labelFont.color = NeonTheme.UI_TEXT
        val timeText = "Time: ${"%.2f".format(session.timerSec)}s"
        layout.setText(labelFont, timeText)
        labelFont.draw(batch, timeText, (w - layout.width) / 2f, h / 2f + 90f)

        val swipeText = "Swipes: ${session.swipeCount}"
        layout.setText(labelFont, swipeText)
        labelFont.draw(batch, swipeText, (w - layout.width) / 2f, h / 2f + 45f)

        batch.end()
    }

    private fun drawOverlayButton(
        matrix: Matrix4, x: Float, y: Float, w: Float, h: Float,
        label: String, button: HudButton, fill: Color, edge: Color
    ) {
        buttonBounds[button] = Rectangle(x, y, w, h)

        sr.projectionMatrix = matrix
        sr.begin(ShapeRenderer.ShapeType.Filled)

        // Glow
        sr.color = Color(edge.r, edge.g, edge.b, 0.15f)
        sr.rect(x - 4f, y - 4f, w + 8f, h + 8f)

        // Edge
        sr.color = edge
        sr.rect(x, y, w, h)

        // Fill
        sr.color = fill
        sr.rect(x + 3f, y + 3f, w - 6f, h - 6f)

        sr.end()

        batch.projectionMatrix = matrix
        batch.begin()
        btnFont.color = NeonTheme.UI_TEXT
        layout.setText(btnFont, label)
        btnFont.draw(batch, label, x + (w - layout.width) / 2f, y + h / 2f + layout.height / 2f)
        batch.end()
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
    }
}
