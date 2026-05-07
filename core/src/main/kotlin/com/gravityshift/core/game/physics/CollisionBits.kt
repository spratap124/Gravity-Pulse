package com.gravityshift.core.game.physics

object CollisionBits {
    const val BALL: Short = 0x0001
    const val SOLID: Short = 0x0002
    const val HAZARD: Short = 0x0004
    const val GOAL: Short = 0x0008
    const val GRAVITY_CHANGER: Short = 0x0010
    const val BOUNCE_PAD: Short = 0x0020
    const val PORTAL: Short = 0x0040

    const val BALL_COLLIDES_WITH: Short =
        (SOLID.toInt() or HAZARD.toInt() or GOAL.toInt() or GRAVITY_CHANGER.toInt()
                or BOUNCE_PAD.toInt() or PORTAL.toInt()).toShort()
}
