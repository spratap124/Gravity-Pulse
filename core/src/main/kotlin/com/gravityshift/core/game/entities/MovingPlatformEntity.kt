package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
            if (t >= 1f) {
                t = 1f
                movingForward = false
            }
        } else {
            t -= delta * speed / startPos.dst(endPos)
            if (t <= 0f) {
                t = 0f
                movingForward = true
            }
        }

        val newX = startPos.x + (endPos.x - startPos.x) * t
        val newY = startPos.y + (endPos.y - startPos.y) * t
        body.setTransform(newX, newY, 0f)
    }

    override fun renderShapes(renderer: ShapeRenderer) {}

    override fun renderSprites(batch: SpriteBatch) {
        val pos = body.position
        val drawX = pos.x - width / 2f
        val drawY = pos.y - height / 2f
        textureInstance?.let { batch.draw(it, drawX, drawY, width, height) }
    }

    companion object {
        private const val BLACK_KEY_CUTOFF = 12

        private var textureInstance: TextureRegion? = null

        fun loadTexture() {
            val file = Gdx.files.internal("textures/moving_platform.png")
            if (!file.exists()) return
            textureInstance = textureRegionFromKeyedPixmap(file)
        }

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
            textureInstance?.texture?.dispose()
            textureInstance = null
        }
    }
}
