package com.gravityshift.core.game.events

import com.badlogic.gdx.Gdx

class EventBus {
    @PublishedApi
    internal val listeners = mutableMapOf<Class<out GameEvent>, MutableList<(GameEvent) -> Unit>>()
    private val pendingEvents = mutableListOf<GameEvent>()

    @Suppress("UNCHECKED_CAST")
    inline fun <reified T : GameEvent> subscribe(noinline handler: (T) -> Unit) {
        val wrapper: (GameEvent) -> Unit = { event -> handler(event as T) }
        listeners.getOrPut(T::class.java) { mutableListOf() }.add(wrapper)
    }

    fun post(event: GameEvent) {
        pendingEvents.add(event)
    }

    fun flush() {
        val snapshot = pendingEvents.toList()
        pendingEvents.clear()
        for (event in snapshot) {
            listeners[event::class.java]?.forEach { handler ->
                try {
                    handler(event)
                } catch (t: Throwable) {
                    Gdx.app.error("EventBus", "Handler failed for ${event::class.simpleName}", t)
                }
            }
        }
    }

    fun clear() {
        listeners.clear()
        pendingEvents.clear()
    }
}
