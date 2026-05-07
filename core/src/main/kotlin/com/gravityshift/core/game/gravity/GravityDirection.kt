package com.gravityshift.core.game.gravity

import com.badlogic.gdx.math.Vector2

enum class GravityDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    fun toVector(magnitude: Float): Vector2 = when (this) {
        UP -> Vector2(0f, magnitude)
        DOWN -> Vector2(0f, -magnitude)
        LEFT -> Vector2(-magnitude, 0f)
        RIGHT -> Vector2(magnitude, 0f)
    }
}
