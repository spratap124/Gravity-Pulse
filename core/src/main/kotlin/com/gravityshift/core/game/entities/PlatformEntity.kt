package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class PlatformEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    override fun update(delta: Float) {}

    override fun renderShapes(renderer: ShapeRenderer) {
        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = BORDER_COLOR
        renderer.rect(x - BORDER, y - BORDER, width + BORDER * 2, height + BORDER * 2)

        renderer.color = PLATFORM_COLOR
        renderer.rect(x, y, width, height)
    }

    companion object {
        private const val BORDER = 0.08f
        private val PLATFORM_COLOR = Color(0.35f, 0.35f, 0.45f, 1f)
        private val BORDER_COLOR = Color(0.5f, 0.5f, 0.6f, 1f)
    }
}
