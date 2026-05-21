package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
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
import com.gravityshift.core.GravityShiftGame
import kotlin.math.sin

class SplashScreen(private val game: GravityShiftGame) : ScreenAdapter() {

    private val batch = SpriteBatch()
    private val shapeRenderer = ShapeRenderer()
    private val titleFont: BitmapFont = run {
        val gen = FreeTypeFontGenerator(Gdx.files.internal("fonts/orbitron_bold.ttf"))
        val param = FreeTypeFontParameter().apply {
            size = (Gdx.graphics.height * 0.065f).toInt().coerceIn(40, 130)
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }
        gen.generateFont(param).also { gen.dispose() }
    }
    private val subtitleFont: BitmapFont = run {
        val gen = FreeTypeFontGenerator(Gdx.files.internal("fonts/orbitron_medium.ttf"))
        val param = FreeTypeFontParameter().apply {
            size = (Gdx.graphics.height * 0.035f).toInt().coerceIn(22, 60)
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }
        gen.generateFont(param).also { gen.dispose() }
    }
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

        // ── Layout anchors (font-metric aware so every screen size looks right) ──
        // Title sits just above centre; subtitle follows below with a font-sized gap
        val titleY    = h * 0.50f + titleFont.capHeight * 0.5f
        val gap       = (titleFont.capHeight * 0.6f).coerceAtLeast(24f)
        val subtitleY = titleY - titleFont.capHeight - gap
        // Ball floats above the title block
        val ballBaseY = titleY + titleFont.capHeight + (h * 0.07f).coerceAtLeast(40f)
        val ballY     = ballBaseY + sin(elapsed.toDouble() * 2.0).toFloat() * 30f

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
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
        val title = "Gravity Funn"
        layout.setText(titleFont, title)
        titleFont.draw(batch, title, (w - layout.width) / 2f, titleY)

        val fadeIn = (elapsed - 0.5f).coerceIn(0f, 1f)
        subtitleFont.color = Color(0.6f, 0.6f, 0.7f, fadeIn)
        val subtitle = "Tap to start"
        layout.setText(subtitleFont, subtitle)
        subtitleFont.draw(batch, subtitle, (w - layout.width) / 2f, subtitleY)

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
