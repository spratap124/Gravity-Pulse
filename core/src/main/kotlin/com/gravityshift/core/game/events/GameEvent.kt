package com.gravityshift.core.game.events

import com.gravityshift.core.game.gravity.GravityDirection

sealed class GameEvent {
    data class SwipeRegistered(val direction: GravityDirection) : GameEvent()
    data class GravityChanged(val from: GravityDirection, val to: GravityDirection) : GameEvent()
    data object BallDeath : GameEvent()
    data class LevelCompleted(val timeSec: Float, val swipeCount: Int) : GameEvent()
    data object PauseRequested : GameEvent()
    data object ResumeRequested : GameEvent()
    data object RestartRequested : GameEvent()
    data class BouncePadHit(val x: Float, val y: Float) : GameEvent()
    data class GravityChangerHit(val direction: GravityDirection) : GameEvent()
    data class PortalEntered(val pairId: String) : GameEvent()
}
