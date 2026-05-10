package com.gravityshift.core.game.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound

class AudioManager {

    private val sounds = mutableMapOf<SfxType, Sound>()
    private var bgMusic: Music? = null

    var sfxVolume: Float = 1f
    var musicVolume: Float = 0.6f
        set(value) {
            field = value
            bgMusic?.volume = value
        }

    fun loadSounds() {
        for (sfx in SfxType.entries) {
            val file = Gdx.files.internal("audio/${sfx.filename}")
            if (file.exists()) {
                sounds[sfx] = Gdx.audio.newSound(file)
            }
        }
    }

    fun loadMusic(path: String) {
        val file = Gdx.files.internal(path)
        if (file.exists()) {
            bgMusic = Gdx.audio.newMusic(file).apply {
                isLooping = true
                volume = musicVolume
            }
        }
    }

    fun play(sfx: SfxType) {
        try {
            sounds[sfx]?.play(sfxVolume)
        } catch (t: Throwable) {
            Gdx.app.error("AudioManager", "play failed for $sfx", t)
        }
    }

    fun startMusic() {
        bgMusic?.play()
    }

    fun pauseMusic() {
        bgMusic?.pause()
    }

    fun resumeMusic() {
        if (bgMusic?.isPlaying == false) bgMusic?.play()
    }

    fun stopMusic() {
        bgMusic?.stop()
    }

    fun dispose() {
        sounds.values.forEach { it.dispose() }
        sounds.clear()
        bgMusic?.dispose()
        bgMusic = null
    }
}

enum class SfxType(val filename: String) {
    SWIPE("swipe.wav"),
    GRAVITY_CHANGE("gravity_change.wav"),
    BOUNCE("bounce.wav"),
    DEATH("death.wav"),
    LEVEL_COMPLETE("level_complete.wav"),
    BUTTON_CLICK("button_click.wav")
}
