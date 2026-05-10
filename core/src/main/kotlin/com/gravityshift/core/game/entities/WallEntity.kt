package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.rendering.NeonTheme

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
        val g = NeonTheme.ARENA_BORDER_GLOW
        val e = GLOW
        when (id) {
            "wall_bottom" -> {
                renderer.color = g
                renderer.rect(x - e, y - e, width + e * 2f, height + e)
            }
            "wall_top" -> {
                renderer.color = g
                renderer.rect(x - e, y, width + e * 2f, height + e)
            }
            "wall_left" -> {
                renderer.color = g
                renderer.rect(x - e, y - e, width + e, height + e * 2f)
            }
            "wall_right" -> {
                renderer.color = g
                renderer.rect(x, y - e, width + e, height + e * 2f)
            }
        }
        renderer.color = NeonTheme.ARENA_BORDER
        renderer.rect(x, y, width, height)
    }

    private companion object {
        /** World units: glow bleeds slightly outside the physics edge. */
        private const val GLOW = 0.12f
    }
}
