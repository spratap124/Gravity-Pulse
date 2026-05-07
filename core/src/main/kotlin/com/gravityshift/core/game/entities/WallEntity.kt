package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class WallEntity(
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
        renderer.color = WALL_COLOR
        renderer.rect(x, y, width, height)
    }

    companion object {
        private val WALL_COLOR = Color(0.2f, 0.2f, 0.25f, 1f)
    }
}
