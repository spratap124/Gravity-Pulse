package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class GoalEntity(
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity("goal") {

    private var glowPhase = 0f

    override fun update(delta: Float) {
        glowPhase += delta * 3f
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val pulse = 0.6f + 0.4f * kotlin.math.sin(glowPhase.toDouble()).toFloat()

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(0.1f * pulse, 1f * pulse, 0.3f * pulse, 0.3f)
        renderer.rect(x - 0.2f, y - 0.2f, width + 0.4f, height + 0.4f)

        renderer.color = Color(0.1f, 1f, 0.3f, pulse)
        renderer.rect(x, y, width, height)
    }
}
