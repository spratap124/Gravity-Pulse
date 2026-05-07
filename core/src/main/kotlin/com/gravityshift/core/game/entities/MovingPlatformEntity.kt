package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Body

class MovingPlatformEntity(
    id: String,
    override val body: Body,
    val width: Float,
    val height: Float,
    private val startPos: Vector2,
    private val endPos: Vector2,
    private val speed: Float = 2f
) : GameEntity(id) {

    private var t = 0f
    private var movingForward = true

    override fun update(delta: Float) {
        if (movingForward) {
            t += delta * speed / startPos.dst(endPos)
            if (t >= 1f) { t = 1f; movingForward = false }
        } else {
            t -= delta * speed / startPos.dst(endPos)
            if (t <= 0f) { t = 0f; movingForward = true }
        }

        val newX = startPos.x + (endPos.x - startPos.x) * t
        val newY = startPos.y + (endPos.y - startPos.y) * t
        body.setTransform(newX, newY, 0f)
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val pos = body.position
        val drawX = pos.x - width / 2f
        val drawY = pos.y - height / 2f

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = PLATFORM_COLOR
        renderer.rect(drawX, drawY, width, height)

        renderer.color = STRIPE_COLOR
        val stripeWidth = width / 6f
        var sx = drawX + stripeWidth
        while (sx < drawX + width - stripeWidth) {
            renderer.rect(sx, drawY + 0.1f, stripeWidth * 0.5f, height - 0.2f)
            sx += stripeWidth * 1.5f
        }
    }

    companion object {
        private val PLATFORM_COLOR = Color(0.4f, 0.5f, 0.7f, 1f)
        private val STRIPE_COLOR = Color(0.5f, 0.6f, 0.8f, 0.5f)
    }
}
