package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.gravityshift.core.GravityShiftGame
import kotlin.math.sin

class SplashScreen(private val game: GravityShiftGame) : ScreenAdapter() {

    private val batch = SpriteBatch()
    private val shapeRenderer = ShapeRenderer()
    private val titleFont = BitmapFont().apply { data.setScale(4f) }
    private val subtitleFont = BitmapFont().apply { data.setScale(1.8f) }
    private val layout = GlyphLayout()
    private var elapsed = 0f

    override fun render(delta: Float) {
        elapsed += delta

        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        val ballY = h / 2f + 120f + sin(elapsed.toDouble() * 2.0).toFloat() * 30f
        val pulse = 0.7f + 0.3f * sin(elapsed.toDouble() * 3.0).toFloat()
        shapeRenderer.color = Color(0.2f * pulse, 0.7f * pulse, 1f * pulse, 0.4f)
        shapeRenderer.circle(w / 2f, ballY, 60f, 32)
        shapeRenderer.color = Color(0.2f, 0.7f, 1f, 1f)
        shapeRenderer.circle(w / 2f, ballY, 45f, 32)
        shapeRenderer.color = Color(0.5f, 0.85f, 1f, 0.6f)
        shapeRenderer.circle(w / 2f - 12f, ballY + 12f, 15f, 16)
        shapeRenderer.end()

        batch.projectionMatrix = matrix
        batch.begin()

        titleFont.color = Color(0.2f, 0.8f, 1f, 1f)
        val title = "Gravity Pulse"
        layout.setText(titleFont, title)
        titleFont.draw(batch, title, (w - layout.width) / 2f, h / 2f + 10f)

        val fadeIn = (elapsed - 0.5f).coerceIn(0f, 1f)
        subtitleFont.color = Color(0.6f, 0.6f, 0.7f, fadeIn)
        val subtitle = "Tap to start"
        layout.setText(subtitleFont, subtitle)
        subtitleFont.draw(batch, subtitle, (w - layout.width) / 2f, h / 2f - 80f)

        batch.end()

        if (elapsed > 0.5f && Gdx.input.justTouched()) {
            game.showMainMenu()
        }
    }

    override fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        titleFont.dispose()
        subtitleFont.dispose()
    }
}
