package com.gravityshift.core.game.haptics

interface HapticsProvider {
    fun lightPulse()
    fun strongPulse()
    fun doublePulse()
    fun triplePulse()
}

class NoOpHapticsProvider : HapticsProvider {
    override fun lightPulse() {}
    override fun strongPulse() {}
    override fun doublePulse() {}
    override fun triplePulse() {}
}
