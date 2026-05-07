package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.gravity.GravityDirection
import kotlin.math.cos
import kotlin.math.sin

class GravityChangerEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val direction: GravityDirection
) : GameEntity(id) {

    private var pulsePhase = 0f

    override fun update(delta: Float) {
        pulsePhase += delta * 5f
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val pulse = 0.5f + 0.5f * sin(pulsePhase.toDouble()).toFloat()
        val cx = x + width / 2f
        val cy = y + height / 2f
        val halfW = width / 2f
        val halfH = height / 2f

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(0.6f * pulse, 0.2f, 1f * pulse, 0.3f)
        renderer.rect(x - 0.15f, y - 0.15f, width + 0.3f, height + 0.3f)

        renderer.color = Color(0.6f, 0.2f, 1f, 0.8f)
        renderer.rect(x, y, width, height)

        renderer.color = Color.WHITE
        val arrowSize = halfW.coerceAtMost(halfH) * 0.6f
        when (direction) {
            GravityDirection.UP -> renderer.triangle(
                cx - arrowSize, cy - arrowSize * 0.5f,
                cx + arrowSize, cy - arrowSize * 0.5f,
                cx, cy + arrowSize
            )
            GravityDirection.DOWN -> renderer.triangle(
                cx - arrowSize, cy + arrowSize * 0.5f,
                cx + arrowSize, cy + arrowSize * 0.5f,
                cx, cy - arrowSize
            )
            GravityDirection.LEFT -> renderer.triangle(
                cx + arrowSize * 0.5f, cy - arrowSize,
                cx + arrowSize * 0.5f, cy + arrowSize,
                cx - arrowSize, cy
            )
            GravityDirection.RIGHT -> renderer.triangle(
                cx - arrowSize * 0.5f, cy - arrowSize,
                cx - arrowSize * 0.5f, cy + arrowSize,
                cx + arrowSize, cy
            )
        }
    }
}
