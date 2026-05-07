package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class BouncePadEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    private var compressPhase = 0f
    private var isCompressed = false

    fun triggerBounce() {
        isCompressed = true
        compressPhase = 1f
    }

    override fun update(delta: Float) {
        if (isCompressed) {
            compressPhase -= delta * 8f
            if (compressPhase <= 0f) {
                compressPhase = 0f
                isCompressed = false
            }
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val squeeze = compressPhase * 0.3f
        val drawHeight = height * (1f - squeeze)
        val drawY = y + (height - drawHeight)

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = PAD_COLOR
        renderer.rect(x, drawY, width, drawHeight)

        renderer.color = SPRING_COLOR
        val springY = drawY + drawHeight * 0.7f
        renderer.rect(x + width * 0.1f, springY, width * 0.8f, drawHeight * 0.25f)
    }

    companion object {
        private val PAD_COLOR = Color(1f, 0.85f, 0.2f, 1f)
        private val SPRING_COLOR = Color(1f, 0.95f, 0.5f, 1f)
    }
}
