package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class PlatformEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    private val platformType: PlatformType = when {
        height / width >= 4f -> PlatformType.LONG_VERTICAL
        width / height >= 4f -> PlatformType.LONG_HORIZONTAL
        else -> PlatformType.SOLID
    }

    override fun update(delta: Float) {}

    override fun renderShapes(renderer: ShapeRenderer) {}

    override fun renderSprites(batch: SpriteBatch) {
        val tex = when (platformType) {
            PlatformType.LONG_HORIZONTAL -> longHTextureInstance
            PlatformType.LONG_VERTICAL -> longVTextureInstance
            PlatformType.SOLID -> solidTextureInstance
        }
        tex?.let { batch.draw(it, x, y, width, height) }
    }

    private enum class PlatformType { SOLID, LONG_HORIZONTAL, LONG_VERTICAL }

    companion object {
        private var solidTextureInstance: TextureRegion? = null
        private var longHTextureInstance: TextureRegion? = null
        private var longVTextureInstance: TextureRegion? = null

        fun loadTexture() {
            val solidFile = Gdx.files.internal("textures/platform_solid.png")
            if (solidFile.exists()) {
                val tex = Texture(solidFile).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
                solidTextureInstance = TextureRegion(tex)
            }

            val longHFile = Gdx.files.internal("textures/platform_long.png")
            if (longHFile.exists()) {
                val tex = Texture(longHFile).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
                longHTextureInstance = TextureRegion(tex)
            }

            val longVFile = Gdx.files.internal("textures/platform_vertical.png")
            if (longVFile.exists()) {
                val tex = Texture(longVFile).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
                longVTextureInstance = TextureRegion(tex)
            }
        }

        fun disposeTexture() {
            solidTextureInstance?.texture?.dispose()
            solidTextureInstance = null
            longHTextureInstance?.texture?.dispose()
            longHTextureInstance = null
            longVTextureInstance?.texture?.dispose()
            longVTextureInstance = null
        }
    }
}
