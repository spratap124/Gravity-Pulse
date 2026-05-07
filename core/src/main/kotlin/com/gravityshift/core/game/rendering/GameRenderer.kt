package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.gravityshift.core.game.entities.BallEntity
import com.gravityshift.core.game.entities.GameEntity

class GameRenderer(private val camera: OrthographicCamera) {

    private val shapeRenderer = ShapeRenderer().apply { setAutoShapeType(true) }
    private val batch = SpriteBatch()

    fun begin() {
        Gdx.gl.glClearColor(BG_R, BG_G, BG_B, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        camera.update()
    }

    fun renderBackground(worldWidth: Float, worldHeight: Float) {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        shapeRenderer.color = GRID_COLOR
        val step = 2f
        var x = 0f
        while (x <= worldWidth) {
            shapeRenderer.rectLine(x, 0f, x, worldHeight, 0.03f)
            x += step
        }
        var y = 0f
        while (y <= worldHeight) {
            shapeRenderer.rectLine(0f, y, worldWidth, y, 0.03f)
            y += step
        }

        shapeRenderer.end()
    }

    fun renderEntities(entities: List<GameEntity>, ball: BallEntity) {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        for (entity in entities) {
            entity.renderShapes(shapeRenderer)
        }
        ball.renderShapes(shapeRenderer)

        shapeRenderer.end()

        batch.projectionMatrix = camera.combined
        batch.begin()
        for (entity in entities) {
            entity.renderSprites(batch)
        }
        ball.renderSprites(batch)
        batch.end()
    }

    fun dispose() {
        shapeRenderer.dispose()
        batch.dispose()
    }

    companion object {
        private const val BG_R = 0.04f
        private const val BG_G = 0.05f
        private const val BG_B = 0.08f
        private val GRID_COLOR = Color(0.1f, 0.1f, 0.15f, 0.4f)
    }
}
