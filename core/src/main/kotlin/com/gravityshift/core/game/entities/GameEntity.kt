package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

abstract class GameEntity(val id: String) {
    open val body: Body? = null

    abstract fun update(delta: Float)
    abstract fun renderShapes(renderer: ShapeRenderer)
    open fun renderSprites(batch: SpriteBatch) {}
    open fun dispose() {}
}
