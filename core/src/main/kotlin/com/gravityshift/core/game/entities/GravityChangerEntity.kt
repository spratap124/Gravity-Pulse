package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.gravity.GravityDirection
import com.gravityshift.core.game.rendering.NeonTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class GravityChangerEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val direction: GravityDirection
) : GameEntity(id) {

    private val rotation: Float = when (direction) {
        GravityDirection.UP -> 0f
        GravityDirection.RIGHT -> -90f
        GravityDirection.DOWN -> 180f
        GravityDirection.LEFT -> 90f
    }

    private val flowX: Float
    private val flowY: Float

    private class StreamParticle {
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var life = 0f
        var maxLife = 1f
        var size = 0.08f
    }

    private val particles = Array(PARTICLE_COUNT) { StreamParticle() }

    init {
        val v = direction.toVector(1f)
        flowX = v.x
        flowY = v.y
        for (p in particles) {
            resetParticle(p)
        }
    }

    override fun update(delta: Float) {
        for (p in particles) {
            p.life -= delta
            if (p.life <= 0f || isPastOutflow(p)) {
                resetParticle(p)
                continue
            }
            p.x += p.vx * delta
            p.y += p.vy * delta
            p.vx += flowX * 2.4f * delta
            p.vy += flowY * 2.4f * delta
            p.vx += -flowY * (Math.random().toFloat() - 0.5f) * 2.2f * delta
            p.vy += flowX * (Math.random().toFloat() - 0.5f) * 2.2f * delta
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {}

    override fun renderShapesForeground(renderer: ShapeRenderer) {
        renderer.set(ShapeRenderer.ShapeType.Filled)
        val edge = NeonTheme.GRAVITY_CHANGER_EDGE
        for (p in particles) {
            val t = max(0f, p.life / p.maxLife)
            if (t <= 0f) continue
            val alpha = t * 0.58f
            val bright = 0.65f + 0.35f * sqrt(t)
            renderer.color = Color(
                min(1f, edge.r * bright),
                edge.g * (0.75f + 0.25f * t),
                min(1f, edge.b * (0.9f + 0.1f * t)),
                alpha
            )
            val r = p.size * (0.45f + 0.55f * sqrt(t))
            renderer.circle(p.x, p.y, r, 8)
        }
    }

    override fun renderSprites(batch: SpriteBatch) {
        val tex = textureInstance ?: return
        batch.draw(
            tex,
            x, y,
            width / 2f, height / 2f,
            width, height,
            1f, 1f,
            rotation
        )
    }

    override fun dispose() {}

    private fun resetParticle(p: StreamParticle) {
        when (direction) {
            GravityDirection.UP -> {
                p.x = x + Math.random().toFloat() * width
                p.y = y + Math.random().toFloat() * height * 0.22f
            }
            GravityDirection.DOWN -> {
                p.x = x + Math.random().toFloat() * width
                p.y = y + height - Math.random().toFloat() * height * 0.22f
            }
            GravityDirection.RIGHT -> {
                p.x = x + Math.random().toFloat() * width * 0.22f
                p.y = y + Math.random().toFloat() * height
            }
            GravityDirection.LEFT -> {
                p.x = x + width - Math.random().toFloat() * width * 0.22f
                p.y = y + Math.random().toFloat() * height
            }
        }
        val speed = 1.5f + Math.random().toFloat() * 1.5f
        p.vx = flowX * speed + (Math.random().toFloat() - 0.5f) * 0.5f
        p.vy = flowY * speed + (Math.random().toFloat() - 0.5f) * 0.5f
        p.maxLife = 0.38f + Math.random().toFloat() * 0.32f
        p.life = p.maxLife
        p.size = 0.045f + Math.random().toFloat() * 0.055f
    }

    /** True when the particle has left the sprite along the flow axis. */
    private fun isPastOutflow(p: StreamParticle): Boolean {
        val margin = 0.45f
        return when (direction) {
            GravityDirection.UP -> p.y > y + height + margin
            GravityDirection.DOWN -> p.y < y - margin
            GravityDirection.RIGHT -> p.x > x + width + margin
            GravityDirection.LEFT -> p.x < x - margin
        }
    }

    companion object {
        private const val PARTICLE_COUNT = 20

        private var textureInstance: TextureRegion? = null

        fun loadTexture() {
            val file = Gdx.files.internal("textures/gravity_changer.png")
            if (file.exists()) {
                val tex = Texture(file).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
                textureInstance = TextureRegion(tex)
            }
        }

        fun disposeTexture() {
            textureInstance?.texture?.dispose()
            textureInstance = null
        }
    }
}
