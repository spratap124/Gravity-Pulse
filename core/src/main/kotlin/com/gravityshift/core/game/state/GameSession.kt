package com.gravityshift.core.game.state

import com.gravityshift.core.game.gravity.GravityDirection

data class GameSession(
    var state: GameState = GameState.PRE_LEVEL,
    var gravityDirection: GravityDirection = GravityDirection.DOWN,
    var swipeCount: Int = 0,
    var timerSec: Float = 0f,
    /** Remaining deaths allowed before game over; displayed as hearts in the HUD. */
    var lifelinesRemaining: Int = MAX_LIFELINES
) {
    companion object {
        const val MAX_LIFELINES = 5
    }
}
