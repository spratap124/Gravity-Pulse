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
import kotlin.math.sin

/** Same easing as [com.gravityshift.core.game.rendering.HudRenderer] restart icon. */
private fun goalPulse01(t: Float, hz: Float): Float =
    sin(t * hz * Math.PI.toFloat() * 2f) * 0.5f + 0.5f

class GoalEntity(
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity("goal") {

    private var animTime = 0f

    override fun update(delta: Float) {
        animTime += delta.coerceAtMost(0.083f)
    }

    override fun renderShapes(renderer: ShapeRenderer) {
        if (goalTexture != null) return
        val glow = 0.86f + 0.14f * goalPulse01(animTime + 0.2f, 1.1f)
        val scalePulse = 1f + 0.05f * goalPulse01(animTime, 0.85f)
        val pulse = 0.6f + 0.4f * glow
        val cx = x + width * 0.5f
        val cy = y + height * 0.5f
        val w = width * VISUAL_SCALE * scalePulse
        val h = height * VISUAL_SCALE * scalePulse
        val rx = cx - w * 0.5f
        val ry = cy - h * 0.5f

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(0.1f * pulse, 1f * pulse, 0.3f * pulse, 0.3f * glow)
        renderer.rect(rx - 0.2f, ry - 0.2f, w + 0.4f, h + 0.4f)

        renderer.color = Color(0.1f, 1f, 0.3f, pulse * glow)
        renderer.rect(rx, ry, w, h)
    }

    override fun renderSprites(batch: SpriteBatch) {
        val region = goalTexture ?: return
        val glow = 0.86f + 0.14f * goalPulse01(animTime + 0.2f, 1.1f)
        val scalePulse = 1f + 0.05f * goalPulse01(animTime, 0.85f)
        batch.setColor(1f, 1f, 1f, glow)
        val cx = x + width * 0.5f
        val cy = y + height * 0.5f
        val dw = width * VISUAL_SCALE * scalePulse
        val dh = height * VISUAL_SCALE * scalePulse
        batch.draw(region, cx - dw * 0.5f, cy - dh * 0.5f, dw, dh)
        batch.setColor(1f, 1f, 1f, 1f)
    }

    companion object {
        /** Draw larger than level goal box; hit area stays level-sized. */
        private const val VISUAL_SCALE = 2.45f

        /** Key out matte black / empty border so icon doesn't sit in a black box. */
        private const val BLACK_KEY_CUTOFF = 14

        private var goalTexture: TextureRegion? = null

        fun loadTexture() {
            goalTexture = loadGoalRegion("textures/goal_icon.png")
        }

        fun disposeTexture() {
            goalTexture?.texture?.dispose()
            goalTexture = null
        }

        private fun loadGoalRegion(path: String): TextureRegion? {
            val file = Gdx.files.internal(path)
            if (!file.exists()) return null
            return textureRegionWithKeyedBackground(file)
        }

        /**
         * Turns near-black pixels into transparent RGBA (fixes flat black backdrops on exports).
         * Uses [Color.rgba8888ToColor] so channel layout matches LibGDX pixmaps.
         */
        private fun textureRegionWithKeyedBackground(file: FileHandle): TextureRegion? {
            val loaded = runCatching { Pixmap(file) }.getOrNull() ?: return null
            val pixmap = if (loaded.format == Pixmap.Format.RGBA8888) {
                loaded
            } else {
                val rgba = Pixmap(loaded.width, loaded.height, Pixmap.Format.RGBA8888)
                rgba.drawPixmap(loaded, 0, 0)
                loaded.dispose()
                rgba
            }

            pixmap.setBlending(Pixmap.Blending.None)
            val tmp = Color()
            val thr = BLACK_KEY_CUTOFF
            for (py in 0 until pixmap.height) {
                for (px in 0 until pixmap.width) {
                    Color.rgba8888ToColor(tmp, pixmap.getPixel(px, py))
                    val r = (tmp.r * 255f).toInt()
                    val g = (tmp.g * 255f).toInt()
                    val b = (tmp.b * 255f).toInt()
                    if (r <= thr && g <= thr && b <= thr) {
                        pixmap.drawPixel(px, py, 0)
                    }
                }
            }

            val texture = Texture(pixmap)
            pixmap.dispose()
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            return TextureRegion(texture)
        }
    }
}
