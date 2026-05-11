package com.gravityshift.core

import com.badlogic.gdx.Game
import com.gravityshift.core.game.audio.AudioManager
import com.gravityshift.core.game.config.SafeInsets
import com.gravityshift.core.game.entities.BouncePadEntity
import com.gravityshift.core.game.entities.GravityChangerEntity
import com.gravityshift.core.game.entities.MovingPlatformEntity
import com.gravityshift.core.game.entities.PlatformEntity
import com.gravityshift.core.game.entities.GoalEntity
import com.gravityshift.core.game.entities.SpikeEntity
import com.gravityshift.core.game.haptics.HapticsProvider
import com.gravityshift.core.game.haptics.NoOpHapticsProvider
import com.gravityshift.core.game.persistence.SaveManager
import com.gravityshift.core.game.screens.*

class GravityShiftGame(
    val haptics: HapticsProvider = NoOpHapticsProvider(),
    val debugMode: Boolean = false
) : Game() {

    val saveManager = SaveManager()
    val audioManager = AudioManager()
    val safeInsets = SafeInsets()

    private val totalLevels = 51

    override fun create() {
        saveManager.init()
        audioManager.sfxVolume = saveManager.sfxVolume
        audioManager.musicVolume = saveManager.musicVolume
        audioManager.loadSounds()
        audioManager.loadMusic("audio/bg_music.ogg")
        GravityChangerEntity.loadTexture()
        PlatformEntity.loadTexture()
        BouncePadEntity.loadTexture()
        MovingPlatformEntity.loadTexture()
        SpikeEntity.loadTexture()
        GoalEntity.loadTexture()

        setScreen(SplashScreen(this))
    }

    fun showMainMenu() {
        screen?.dispose()
        setScreen(MainMenuScreen(this))
    }

    fun showLevelSelect() {
        screen?.dispose()
        setScreen(LevelSelectScreen(this, saveManager, totalLevels))
    }

    fun showSettings() {
        screen?.dispose()
        setScreen(SettingsScreen(this, saveManager, audioManager))
    }

    fun startLevel(levelId: String) {
        screen?.dispose()
        setScreen(GameplayScreen(this, levelId, audioManager, saveManager, haptics))
    }

    override fun dispose() {
        screen?.dispose()
        audioManager.dispose()
        GravityChangerEntity.disposeTexture()
        PlatformEntity.disposeTexture()
        BouncePadEntity.disposeTexture()
        MovingPlatformEntity.disposeTexture()
        SpikeEntity.disposeTexture()
        GoalEntity.disposeTexture()
    }
}
