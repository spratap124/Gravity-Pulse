package com.gravityshift.core.game.events

import com.badlogic.gdx.physics.box2d.Body
import com.gravityshift.core.game.gravity.GravityDirection

sealed class GameEvent {
    data class SwipeRegistered(val direction: GravityDirection) : GameEvent()
    data class GravityChanged(val from: GravityDirection, val to: GravityDirection) : GameEvent()
    data object BallDeath : GameEvent()
    data class LevelCompleted(val timeSec: Float, val swipeCount: Int) : GameEvent()
    data object PauseRequested : GameEvent()
    data object ResumeRequested : GameEvent()
    data object RestartRequested : GameEvent()
    /** Fired when the ball begins contact with a bounce pad sensor; [padBody] is that pad’s Box2D body. */
    data class BouncePadHit(val padBody: Body) : GameEvent()
    data class GravityChangerHit(val direction: GravityDirection) : GameEvent()
    data class PortalEntered(val pairId: String) : GameEvent()
}
