package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
            compressPhase -= delta * 11f
            if (compressPhase <= 0f) {
                compressPhase = 0f
                isCompressed = false
            }
        }
    }

    override fun renderShapes(renderer: ShapeRenderer) {}

    override fun renderSprites(batch: SpriteBatch) {
        val squeeze = compressPhase * 0.42f
        val drawHeight = height * (1f - squeeze)
        val drawY = y + (height - drawHeight)
        textureInstance?.let { batch.draw(it, x, drawY, width, drawHeight) }
    }

    companion object {
        private const val BLACK_KEY_CUTOFF = 12

        private var textureInstance: TextureRegion? = null

        fun loadTexture() {
            val file = Gdx.files.internal("textures/bounce_pad.png")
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
