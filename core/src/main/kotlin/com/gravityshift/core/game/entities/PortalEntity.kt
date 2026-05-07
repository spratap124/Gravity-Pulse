package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import kotlin.math.cos
import kotlin.math.sin

class PortalEntity(
    id: String,
    override val body: Body,
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val pairId: String,
    private val colorIndex: Int = 0
) : GameEntity(id) {

    private var phase = 0f
    private var teleportFlash = 0f

    val colors = PORTAL_COLORS[colorIndex % PORTAL_COLORS.size]

    fun triggerFlash() {
        teleportFlash = 1f
    }

    override fun update(delta: Float) {
        phase += delta * 3f
        if (teleportFlash > 0f) {
            teleportFlash = (teleportFlash - delta * 4f).coerceAtLeast(0f)
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        renderer.set(ShapeRenderer.ShapeType.Filled)

        val pulse = 0.6f + 0.4f * sin(phase.toDouble()).toFloat()
        val flashBoost = teleportFlash * 0.5f

        renderer.color = Color(
            colors.outer.r * pulse + flashBoost,
            colors.outer.g * pulse + flashBoost,
            colors.outer.b * pulse + flashBoost,
            0.25f + flashBoost
        )
        renderer.circle(cx, cy, radius * 1.4f * pulse, 28)

        val ringSegments = 16
        for (i in 0 until ringSegments) {
            val angle = phase + i * (Math.PI.toFloat() * 2f / ringSegments)
            val dist = radius * (0.9f + 0.15f * sin((phase * 2f + i).toDouble()).toFloat())
            val dotX = cx + cos(angle) * dist
            val dotY = cy + sin(angle) * dist
            val alpha = 0.4f + 0.6f * ((i.toFloat() / ringSegments + sin(phase.toDouble()).toFloat()) % 1f)
            renderer.color = Color(colors.ring.r, colors.ring.g, colors.ring.b, alpha)
            renderer.circle(dotX, dotY, radius * 0.12f, 6)
        }

        renderer.color = Color(
            colors.core.r + flashBoost,
            colors.core.g + flashBoost,
            colors.core.b + flashBoost,
            0.9f
        )
        renderer.circle(cx, cy, radius * 0.55f, 20)

        renderer.color = Color(0f, 0f, 0f, 0.7f)
        renderer.circle(cx, cy, radius * 0.3f, 16)

        renderer.color = Color(colors.ring.r, colors.ring.g, colors.ring.b, 0.6f + flashBoost)
        val highlightX = cx + cos(phase * 1.5f) * radius * 0.15f
        val highlightY = cy + sin(phase * 1.5f) * radius * 0.15f
        renderer.circle(highlightX, highlightY, radius * 0.1f, 8)
    }

    data class PortalColors(val outer: Color, val ring: Color, val core: Color)

    companion object {
        private val PORTAL_COLORS = listOf(
            PortalColors(
                outer = Color(0.4f, 0.1f, 0.8f, 1f),
                ring = Color(0.6f, 0.3f, 1f, 1f),
                core = Color(0.5f, 0.2f, 0.9f, 1f)
            ),
            PortalColors(
                outer = Color(0.8f, 0.4f, 0.1f, 1f),
                ring = Color(1f, 0.6f, 0.2f, 1f),
                core = Color(0.9f, 0.5f, 0.15f, 1f)
            ),
            PortalColors(
                outer = Color(0.1f, 0.7f, 0.5f, 1f),
                ring = Color(0.2f, 1f, 0.7f, 1f),
                core = Color(0.15f, 0.85f, 0.6f, 1f)
            )
        )
    }
}
