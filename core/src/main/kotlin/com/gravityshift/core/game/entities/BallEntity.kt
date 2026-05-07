package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.config.GameConstants

class BallEntity(
    override val body: Body,
    val radius: Float = 0.8f
) : GameEntity("ball") {

    private val trailPositions = ArrayDeque<Pair<Float, Float>>(TRAIL_LENGTH)

    override fun update(delta: Float) {
        clampVelocity()
        val pos = body.position
        trailPositions.addFirst(pos.x to pos.y)
        while (trailPositions.size > TRAIL_LENGTH) {
            trailPositions.removeLast()
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val pos = body.position

        renderer.set(ShapeRenderer.ShapeType.Filled)

        for (i in trailPositions.indices) {
            val (tx, ty) = trailPositions[i]
            val alpha = 1f - (i.toFloat() / trailPositions.size)
            renderer.color = Color(0.3f, 0.8f, 1f, alpha * 0.3f)
            renderer.circle(tx, ty, radius * (1f - i * 0.03f), 16)
        }

        renderer.color = BALL_COLOR
        renderer.circle(pos.x, pos.y, radius, 24)

        renderer.color = HIGHLIGHT_COLOR
        renderer.circle(pos.x - radius * 0.25f, pos.y + radius * 0.25f, radius * 0.3f, 12)
    }

    private fun clampVelocity() {
        val velocity = body.linearVelocity
        if (velocity.len2() > GameConstants.MAX_VELOCITY * GameConstants.MAX_VELOCITY) {
            body.linearVelocity = velocity.nor().scl(GameConstants.MAX_VELOCITY)
        }
    }

    companion object {
        private val BALL_COLOR = Color(0.2f, 0.7f, 1f, 1f)
        private val HIGHLIGHT_COLOR = Color(0.6f, 0.9f, 1f, 0.8f)
        private const val TRAIL_LENGTH = 12
    }
}
