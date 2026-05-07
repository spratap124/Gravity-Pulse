package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.GravityShiftGame
import com.gravityshift.core.game.audio.AudioManager
import com.gravityshift.core.game.persistence.SaveManager

class SettingsScreen(
    private val game: GravityShiftGame,
    private val saveManager: SaveManager,
    private val audioManager: AudioManager
) : ScreenAdapter() {

    private val batch = SpriteBatch()
    private val shapeRenderer = ShapeRenderer()
    private val titleFont = BitmapFont().apply { data.setScale(3f) }
    private val labelFont = BitmapFont().apply { data.setScale(2f) }
    private val layout = GlyphLayout()

    private val backBounds = Rectangle()
    private val sfxSliderBounds = Rectangle()
    private val musicSliderBounds = Rectangle()
    private val hapticToggleBounds = Rectangle()

    private val inputHandler = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val y = Gdx.graphics.height - screenY.toFloat()
            val x = screenX.toFloat()

            if (backBounds.contains(x, y)) {
                game.showMainMenu()
                return true
            }
            if (sfxSliderBounds.contains(x, y)) {
                val pct = ((x - sfxSliderBounds.x) / sfxSliderBounds.width).coerceIn(0f, 1f)
                saveManager.sfxVolume = pct
                audioManager.sfxVolume = pct
                return true
            }
            if (musicSliderBounds.contains(x, y)) {
                val pct = ((x - musicSliderBounds.x) / musicSliderBounds.width).coerceIn(0f, 1f)
                saveManager.musicVolume = pct
                audioManager.musicVolume = pct
                return true
            }
            if (hapticToggleBounds.contains(x, y)) {
                saveManager.hapticsEnabled = !saveManager.hapticsEnabled
                return true
            }
            return false
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = inputHandler
    }

    override fun render(delta: Float) {
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val insets = game.safeInsets
        val safeTop = insets.top
        val safeBottom = insets.bottom
        val safeLeft = insets.left
        val safeRight = insets.right
        val safeH = h - safeTop - safeBottom
        val centerY = safeBottom + safeH / 2f
        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        val sliderW = (w - safeLeft - safeRight) * 0.6f
        val sliderH = 40f
        val sliderX = (w - sliderW) / 2f

        val sfxY = centerY + safeH * 0.12f
        sfxSliderBounds.set(sliderX, sfxY, sliderW, sliderH)

        val musicY = centerY - safeH * 0.05f
        musicSliderBounds.set(sliderX, musicY, sliderW, sliderH)

        val toggleSize = 60f
        hapticToggleBounds.set((w - toggleSize) / 2f, centerY - safeH * 0.2f, toggleSize, toggleSize)

        val backX = 20f + safeLeft
        val backY = h - safeTop - 65f
        backBounds.set(backX, backY, 120f, 50f)

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        shapeRenderer.color = Color(0.25f, 0.25f, 0.35f, 0.85f)
        shapeRenderer.rect(backBounds.x, backBounds.y, backBounds.width, backBounds.height)

        drawSlider(shapeRenderer, sfxSliderBounds, saveManager.sfxVolume, Color(0.2f, 0.6f, 0.3f, 1f))
        drawSlider(shapeRenderer, musicSliderBounds, saveManager.musicVolume, Color(0.3f, 0.4f, 0.7f, 1f))

        val hOn = saveManager.hapticsEnabled
        shapeRenderer.color = if (hOn) Color(0.2f, 0.7f, 0.3f, 1f) else Color(0.4f, 0.2f, 0.2f, 1f)
        shapeRenderer.rect(hapticToggleBounds.x, hapticToggleBounds.y, hapticToggleBounds.width, hapticToggleBounds.height)

        shapeRenderer.end()

        batch.projectionMatrix = matrix
        batch.begin()

        titleFont.color = Color(0.2f, 0.8f, 1f, 1f)
        val title = "Settings"
        layout.setText(titleFont, title)
        titleFont.draw(batch, title, (w - layout.width) / 2f, h - safeTop - 20f)

        labelFont.color = Color.WHITE
        layout.setText(labelFont, "< Back")
        labelFont.draw(batch, "< Back", backX + 10f, backY + 38f)

        labelFont.draw(batch, "SFX Volume", sliderX, sfxY + sliderH + 40f)
        labelFont.draw(batch, "Music Volume", sliderX, musicY + sliderH + 40f)

        val hapLabel = "Haptics: ${if (hOn) "ON" else "OFF"}"
        layout.setText(labelFont, hapLabel)
        labelFont.draw(batch, hapLabel, (w - layout.width) / 2f, hapticToggleBounds.y + hapticToggleBounds.height + 40f)

        batch.end()
    }

    override fun hide() {
        Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        titleFont.dispose()
        labelFont.dispose()
    }

    private fun drawSlider(sr: ShapeRenderer, bounds: Rectangle, value: Float, fillColor: Color) {
        sr.color = Color(0.2f, 0.2f, 0.25f, 1f)
        sr.rect(bounds.x, bounds.y, bounds.width, bounds.height)
        sr.color = fillColor
        sr.rect(bounds.x, bounds.y, bounds.width * value, bounds.height)
        sr.color = Color.WHITE
        val knobX = bounds.x + bounds.width * value
        sr.circle(knobX, bounds.y + bounds.height / 2f, bounds.height * 0.6f, 16)
    }
}
