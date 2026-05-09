package com.gravityshift.core.game.physics

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.physics.box2d.Contact
import com.badlogic.gdx.physics.box2d.ContactImpulse
import com.badlogic.gdx.physics.box2d.ContactListener
import com.badlogic.gdx.physics.box2d.Manifold
import com.gravityshift.core.game.events.EventBus
import com.gravityshift.core.game.events.GameEvent

class GameplayContactListener(
    private val eventBus: EventBus
) : ContactListener {

    override fun beginContact(contact: Contact) {
        try {
            val tagA = contact.fixtureA.body.userData as? BodyTag ?: return
            val tagB = contact.fixtureB.body.userData as? BodyTag ?: return
            val (_, other) = orderBallFirst(tagA, tagB) ?: return

            when (other) {
                is BodyTag.Hazard -> eventBus.post(GameEvent.BallDeath)
                is BodyTag.Goal -> eventBus.post(GameEvent.LevelCompleted(0f, 0))
                is BodyTag.GravityChanger -> eventBus.post(GameEvent.GravityChangerHit(other.direction))
                is BodyTag.BouncePad -> {
                    val padBody = if (tagA is BodyTag.Ball) contact.fixtureB.body else contact.fixtureA.body
                    eventBus.post(GameEvent.BouncePadHit(padBody))
                }
                is BodyTag.Portal -> eventBus.post(GameEvent.PortalEntered(other.pairId))
                else -> {}
            }
        } catch (t: Throwable) {
            Gdx.app.error("GameplayContact", "beginContact failed", t)
        }
    }

    override fun endContact(contact: Contact) = Unit
    override fun preSolve(contact: Contact, oldManifold: Manifold) = Unit
    override fun postSolve(contact: Contact, impulse: ContactImpulse) = Unit

    private fun orderBallFirst(a: BodyTag, b: BodyTag): Pair<BodyTag.Ball, BodyTag>? {
        return when {
            a is BodyTag.Ball -> a to b
            b is BodyTag.Ball -> b to a
            else -> null
        }
    }
}
