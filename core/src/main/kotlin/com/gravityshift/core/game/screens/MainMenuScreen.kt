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
import kotlin.math.sin

class MainMenuScreen(private val game: GravityShiftGame) : ScreenAdapter() {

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
    private val buttonFont: BitmapFont = run {
        val gen = FreeTypeFontGenerator(Gdx.files.internal("fonts/orbitron_medium.ttf"))
        val param = FreeTypeFontParameter().apply {
            size = (Gdx.graphics.height * 0.042f).toInt().coerceIn(28, 72)
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }
        gen.generateFont(param).also { gen.dispose() }
    }
    private val layout = GlyphLayout()
    private var elapsed = 0f

    private var playBounds = Rectangle()
    private var settingsBounds = Rectangle()

    private val inputHandler = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val y = Gdx.graphics.height - screenY.toFloat()
            val x = screenX.toFloat()
            if (playBounds.contains(x, y)) {
                game.showLevelSelect()
                return true
            }
            if (settingsBounds.contains(x, y)) {
                game.showSettings()
                return true
            }
            return false
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = inputHandler
    }

    override fun render(delta: Float) {
        elapsed += delta
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val insets = game.safeInsets
        val safeTop = insets.top
        val safeBottom = insets.bottom
        val safeH = h - safeTop - safeBottom
        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        val centerY = safeBottom + safeH / 2f

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        val ballY = centerY + safeH * 0.22f + sin(elapsed.toDouble() * 1.5).toFloat() * 20f
        shapeRenderer.color = Color(0.2f, 0.7f, 1f, 1f)
        shapeRenderer.circle(w / 2f, ballY, 35f, 28)

        val btnW = 320f
        val btnH = 80f
        val playX = (w - btnW) / 2f
        val playY = centerY - safeH * 0.08f
        playBounds.set(playX, playY, btnW, btnH)
        drawButton(shapeRenderer, playX, playY, btnW, btnH, Color(0.1f, 0.6f, 0.3f, 1f))

        val settingsY = centerY - safeH * 0.22f
        settingsBounds.set(playX, settingsY, btnW, btnH)
        drawButton(shapeRenderer, playX, settingsY, btnW, btnH, Color(0.3f, 0.3f, 0.5f, 1f))

        shapeRenderer.end()

        batch.projectionMatrix = matrix
        batch.begin()

        titleFont.color = Color(0.2f, 0.8f, 1f, 1f)
        val title = "Gravity Funn"
        layout.setText(titleFont, title)
        titleFont.draw(batch, title, (w - layout.width) / 2f, centerY + safeH * 0.12f)

        buttonFont.color = Color.WHITE
        layout.setText(buttonFont, "PLAY")
        buttonFont.draw(batch, "PLAY", (w - layout.width) / 2f, playY + btnH / 2f + layout.height / 2f)

        layout.setText(buttonFont, "SETTINGS")
        buttonFont.draw(batch, "SETTINGS", (w - layout.width) / 2f, settingsY + btnH / 2f + layout.height / 2f)

        batch.end()
    }

    override fun hide() {
        Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        titleFont.dispose()
        buttonFont.dispose()
    }

    private fun drawButton(sr: ShapeRenderer, x: Float, y: Float, w: Float, h: Float, color: Color) {
        sr.color = color
        sr.rect(x, y, w, h)
        sr.color = Color(color.r + 0.15f, color.g + 0.15f, color.b + 0.15f, 1f)
        sr.rect(x + 3f, y + 3f, w - 6f, h - 6f)
    }
}
