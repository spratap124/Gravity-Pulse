package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.rendering.NeonTheme
import kotlin.math.max
import kotlin.math.sqrt

class SpikeEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    private val variant: Int = (Math.random() * 2).toInt()

    private class FireParticle {
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var life = 0f
        var maxLife = 1f
        var size = 0.1f
    }

    private val fireParticles = Array(FIRE_PARTICLE_COUNT) { FireParticle() }

    init {
        for (p in fireParticles) {
            resetFireParticle(p)
        }
    }

    override fun update(delta: Float) {
        for (p in fireParticles) {
            p.life -= delta
            if (p.life <= 0f) {
                resetFireParticle(p)
                continue
            }
            p.x += p.vx * delta
            p.y += p.vy * delta
            p.vx += (Math.random().toFloat() - 0.5f) * 1.0f * delta
            p.vy += (0.2f + Math.random().toFloat() * 0.15f) * delta
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {}

    override fun renderShapesForeground(renderer: ShapeRenderer) {
        renderer.set(ShapeRenderer.ShapeType.Filled)
        for (p in fireParticles) {
            val t = max(0f, p.life / p.maxLife)
            if (t <= 0f) continue
            val alpha = t * 0.42f
            val core = 0.35f + 0.65f * sqrt(t)
            renderer.color = Color(
                NeonTheme.SPIKE_CORE.r,
                NeonTheme.SPIKE_CORE.g * core,
                NeonTheme.SPIKE_CORE.b * (0.4f + 0.5f * t),
                alpha
            )
            val r = p.size * (0.55f + 0.45f * sqrt(t))
            renderer.circle(p.x, p.y, r, 8)
        }
    }

    override fun renderSprites(batch: SpriteBatch) {
        val tex = if (variant == 0) twoSpikeTexture else threeSpikeTexture
        tex?.let {
            val vw = width * VISUAL_SCALE
            val vh = height * VISUAL_SCALE
            batch.draw(it, x - (vw - width) / 2f, y, vw, vh)
        }
    }

    private fun resetFireParticle(p: FireParticle) {
        p.x = x + Math.random().toFloat() * width
        p.y = y + height * (0.62f + Math.random().toFloat() * 0.33f)
        p.vx = (Math.random().toFloat() - 0.5f) * 1.2f
        p.vy = 1.4f + Math.random().toFloat() * 1.6f
        p.maxLife = 0.22f + Math.random().toFloat() * 0.2f
        p.life = p.maxLife
        p.size = 0.04f + Math.random().toFloat() * 0.04f
    }

    companion object {
        private const val FIRE_PARTICLE_COUNT = 14
        private const val VISUAL_SCALE = 1.5f

        /** Pixels at or below this RGB (0–255) become fully transparent (matte black / JPEG background). */
        private const val BLACK_KEY_CUTOFF = 12

        private var twoSpikeTexture: TextureRegion? = null
        private var threeSpikeTexture: TextureRegion? = null

        fun loadTexture() {
            twoSpikeTexture = loadSpikeTexture("textures/spike_two.png")
            threeSpikeTexture = loadSpikeTexture("textures/spike_three.png")
        }

        private fun loadSpikeTexture(path: String): TextureRegion? {
            val file = Gdx.files.internal(path)
            if (!file.exists()) return null
            return textureRegionFromKeyedPixmap(file)
        }

        /**
         * Builds a texture from disk, turning near-black matte into transparency.
         * Spike files are often saved as JPEG-with-.png; those have no alpha and show a black box in-game.
         */
        private fun textureRegionFromKeyedPixmap(file: FileHandle): TextureRegion? {
            val loaded = Pixmap(file)
            val pixmap = if (loaded.format == Pixmap.Format.RGBA8888) {
                loaded
            } else {
                val rgba = Pixmap(loaded.width, loaded.height, Pixmap.Format.RGBA8888)
                rgba.drawPixmap(loaded, 0, 0)
                loaded.dispose()
                rgba
            }

            pixmap.setBlending(Pixmap.Blending.None)
            val c = BLACK_KEY_CUTOFF
            for (y in 0 until pixmap.height) {
                for (x in 0 until pixmap.width) {
                    val pixel = pixmap.getPixel(x, y)
                    val r = pixel ushr 24 and 0xff
                    val g = pixel ushr 16 and 0xff
                    val b = pixel ushr 8 and 0xff
                    if (r <= c && g <= c && b <= c) {
                        pixmap.drawPixel(x, y, 0)
                    }
                }
            }

            val texture = Texture(pixmap)
            pixmap.dispose()
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            return TextureRegion(texture)
        }

        fun disposeTexture() {
            twoSpikeTexture?.texture?.dispose()
            twoSpikeTexture = null
            threeSpikeTexture?.texture?.dispose()
            threeSpikeTexture = null
        }
    }
}
