package com.gravityshift.core.game.entities

import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.physics.box2d.Body

class WallEntity(
    id: String,
    override val body: Body,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) : GameEntity(id) {

    override fun update(delta: Float) {}

    /** Physics only; screen-space [GameplayCyberFrameDrawer] draws the visible frame. */
    override fun renderShapes(renderer: ShapeRenderer) {}
}
