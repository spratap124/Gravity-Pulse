package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.gravityshift.core.game.entities.BallEntity
import com.gravityshift.core.game.entities.GameEntity
import com.gravityshift.core.game.entities.WallEntity
import kotlin.math.min
import kotlin.math.sin

class GameRenderer(private val camera: OrthographicCamera) {

    private val shapeRenderer = ShapeRenderer().apply { setAutoShapeType(true) }
    private val batch = SpriteBatch()
    private var elapsed = 0f

    private val bgTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/bg_gameplay.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val screenMatrix = Matrix4()

    fun clearScreen() {
        val bg = NeonTheme.BG_DARK
        Gdx.gl.glClearColor(bg.r, bg.g, bg.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
    }

    /** Decorative layer: full-window, independent of gameplay camera. */
    fun renderBackgroundFullScreen(screenW: Float, screenH: Float) {
        elapsed += Gdx.graphics.deltaTime
        screenMatrix.setToOrtho2D(0f, 0f, screenW, screenH)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        val tex = bgTexture
        if (tex != null) {
            batch.projectionMatrix = screenMatrix
            batch.begin()
            batch.draw(tex, 0f, 0f, screenW, screenH)
            batch.end()
        } else {
            shapeRenderer.projectionMatrix = screenMatrix
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
            renderGradientBackground(screenW, screenH)
            shapeRenderer.end()
        }
    }

    /** Thin neon frame in screen pixels around the gameplay glViewport. */
    fun renderGameplayBorderScreenSpace(rectX: Float, rectY: Float, rectW: Float, rectH: Float) {
        val sw = Gdx.graphics.width.toFloat()
        val sh = Gdx.graphics.height.toFloat()
        val th = (1.45f * Gdx.graphics.density).coerceIn(1.4f, 3.2f)
        val pulse = 0.72f + 0.28f * sin((elapsed * 1.5f).toDouble()).toFloat()
        screenMatrix.setToOrtho2D(0f, 0f, sw, sh)

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.projectionMatrix = screenMatrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        val borderRgb = NeonTheme.ARENA_BORDER
        val gWide = th + 2.1f
        val haloWide = 0.05f * pulse
        shapeRenderer.color = Color(borderRgb.r, borderRgb.g, borderRgb.b, haloWide)
        shapeRenderer.rect(rectX - gWide, rectY - gWide, rectW + gWide * 2f, gWide)
        shapeRenderer.rect(rectX - gWide, rectY + rectH, rectW + gWide * 2f, gWide)
        shapeRenderer.rect(rectX - gWide, rectY, gWide, rectH)
        shapeRenderer.rect(rectX + rectW, rectY, gWide, rectH)

        val g = th + 0.55f
        val glow = 0.048f * pulse
        shapeRenderer.color = Color(borderRgb.r, borderRgb.g, borderRgb.b, glow)
        shapeRenderer.rect(rectX - g, rectY - g, rectW + g * 2f, g)
        shapeRenderer.rect(rectX - g, rectY + rectH, rectW + g * 2f, g)
        shapeRenderer.rect(rectX - g, rectY, g, rectH)
        shapeRenderer.rect(rectX + rectW, rectY, g, rectH)

        shapeRenderer.color = Color(borderRgb.r, borderRgb.g, borderRgb.b, 0.58f * pulse)
        shapeRenderer.rect(rectX, rectY, rectW, th)
        shapeRenderer.rect(rectX, rectY + rectH - th, rectW, th)
        shapeRenderer.rect(rectX, rectY, th, rectH)
        shapeRenderer.rect(rectX + rectW - th, rectY, th, rectH)

        val corner = (min(rectW, rectH) * 0.032f).coerceIn(8f, 20f)
        shapeRenderer.color = Color(borderRgb.r, borderRgb.g, borderRgb.b, 0.62f)
        shapeRenderer.rect(rectX, rectY, corner, th * 1.45f)
        shapeRenderer.rect(rectX, rectY, th * 1.45f, corner)
        shapeRenderer.rect(rectX + rectW - corner, rectY, corner, th * 1.45f)
        shapeRenderer.rect(rectX + rectW - th * 1.45f, rectY, th * 1.45f, corner)
        shapeRenderer.rect(rectX, rectY + rectH - th * 1.45f, corner, th * 1.45f)
        shapeRenderer.rect(rectX, rectY + rectH - corner, th * 1.45f, corner)
        shapeRenderer.rect(rectX + rectW - corner, rectY + rectH - th * 1.45f, corner, th * 1.45f)
        shapeRenderer.rect(rectX + rectW - th * 1.45f, rectY + rectH - corner, th * 1.45f, corner)

        shapeRenderer.end()
    }

    private fun renderGradientBackground(worldWidth: Float, worldHeight: Float) {
        val top = NeonTheme.BG_GRADIENT_TOP
        val bot = NeonTheme.BG_GRADIENT_BOTTOM
        val strips = 20
        val stripH = worldHeight / strips

        for (i in 0 until strips) {
            val t = i.toFloat() / strips
            val r = bot.r + (top.r - bot.r) * t
            val g = bot.g + (top.g - bot.g) * t
            val b = bot.b + (top.b - bot.b) * t
            shapeRenderer.color = Color(r, g, b, 1f)
            shapeRenderer.rect(0f, i * stripH, worldWidth, stripH)
        }
    }

    fun renderEntities(entities: List<GameEntity>, ball: BallEntity) {
        camera.update()
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        try {
            shapeRenderer.projectionMatrix = camera.combined
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

            for (entity in entities) {
                if (entity is WallEntity) continue
                entity.renderShapes(shapeRenderer)
            }
            ball.renderShapes(shapeRenderer)

            shapeRenderer.end()

            batch.projectionMatrix = camera.combined
            batch.enableBlending()
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
            batch.begin()
            for (entity in entities) {
                entity.renderSprites(batch)
            }
            batch.end()

            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
            for (entity in entities) {
                if (entity is WallEntity) continue
                entity.renderShapesForeground(shapeRenderer)
            }
            shapeRenderer.end()

            // Arena frame: after level sprites so borders sit above platforms at the edges.
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
            for (entity in entities) {
                if (entity is WallEntity) entity.renderShapes(shapeRenderer)
            }
            shapeRenderer.end()

            batch.begin()
            ball.renderSprites(batch)
            batch.end()
        } finally {
            if (batch.isDrawing) {
                runCatching { batch.end() }
            }
            if (shapeRenderer.isDrawing) {
                runCatching { shapeRenderer.end() }
            }
        }
    }

    fun dispose() {
        shapeRenderer.dispose()
        batch.dispose()
        bgTexture?.dispose()
    }
}
