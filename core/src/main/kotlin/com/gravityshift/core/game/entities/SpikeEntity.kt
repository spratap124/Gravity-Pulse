package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class SpikeEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    private var pulsePhase = 0f

    override fun update(delta: Float) {
        pulsePhase += delta * 4f
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        val pulse = 0.7f + 0.3f * kotlin.math.sin(pulsePhase.toDouble()).toFloat()

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(1f * pulse, 0.15f, 0.15f, 1f)

        val cx = x + width / 2f
        val cy = y + height / 2f
        val spikeCount = 3
        val spikeWidth = width / spikeCount

        for (i in 0 until spikeCount) {
            val baseX = x + i * spikeWidth
            renderer.triangle(
                baseX, y,
                baseX + spikeWidth, y,
                baseX + spikeWidth / 2f, y + height
            )
        }

        renderer.color = Color(1f, 0.3f, 0.3f, 0.4f)
        renderer.circle(cx, cy, width.coerceAtLeast(height) * 0.6f * pulse, 8)
    }
}
