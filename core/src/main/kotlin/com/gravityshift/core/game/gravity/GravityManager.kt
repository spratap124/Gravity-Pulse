package com.gravityshift.core.game.gravity

import com.badlogic.gdx.physics.box2d.World

class GravityManager(
    private val world: World,
    private val gravityMagnitude: Float
) {
    var currentDirection: GravityDirection = GravityDirection.DOWN
        private set

    fun setDirection(direction: GravityDirection): Boolean {
        if (direction == currentDirection) return false
        currentDirection = direction
        world.gravity = direction.toVector(gravityMagnitude)
        return true
    }

    fun forceDirection(direction: GravityDirection) {
        currentDirection = direction
        world.gravity = direction.toVector(gravityMagnitude)
    }
}
