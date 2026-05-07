package com.gravityshift.core.game.physics

import com.gravityshift.core.game.gravity.GravityDirection

sealed class BodyTag {
    data object Ball : BodyTag()
    data object Goal : BodyTag()
    data object Hazard : BodyTag()
    data object Solid : BodyTag()
    data object BouncePad : BodyTag()
    data class GravityChanger(val direction: GravityDirection) : BodyTag()
    data class Portal(val pairId: String) : BodyTag()
}
