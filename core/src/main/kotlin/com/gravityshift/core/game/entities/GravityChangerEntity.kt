package com.gravityshift.core.game.entities

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.gravity.GravityDirection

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

    override fun update(delta: Float) {}

    override fun renderShapes(renderer: ShapeRenderer) {}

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

    companion object {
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
