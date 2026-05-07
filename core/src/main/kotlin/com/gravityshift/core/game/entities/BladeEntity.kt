package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import kotlin.math.cos
import kotlin.math.sin

class BladeEntity(
    id: String,
    override val body: Body,
    val cx: Float,
    val cy: Float,
    val radius: Float,
    private val angularSpeed: Float = 3f
) : GameEntity(id) {

    private var angle = 0f

    override fun update(delta: Float) {
        angle += angularSpeed * delta
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        renderer.set(ShapeRenderer.ShapeType.Filled)

        val bladeCount = 4
        for (i in 0 until bladeCount) {
            val bladeAngle = angle + i * (Math.PI.toFloat() * 2f / bladeCount)
            val tipX = cx + cos(bladeAngle) * radius
            val tipY = cy + sin(bladeAngle) * radius
            val perpX = -sin(bladeAngle) * radius * 0.15f
            val perpY = cos(bladeAngle) * radius * 0.15f

            renderer.color = BLADE_COLOR
            renderer.triangle(
                cx + perpX, cy + perpY,
                cx - perpX, cy - perpY,
                tipX, tipY
            )
        }

        renderer.color = HUB_COLOR
        renderer.circle(cx, cy, radius * 0.2f, 12)
    }

    companion object {
        private val BLADE_COLOR = Color(0.9f, 0.2f, 0.2f, 0.9f)
        private val HUB_COLOR = Color(0.5f, 0.1f, 0.1f, 1f)
    }
}
