package com.gravityshift.core.game.persistence

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences

class SaveManager {

    private lateinit var prefs: Preferences

    fun init() {
        prefs = Gdx.app.getPreferences("GravityShiftSave")
    }

    var highestUnlockedLevel: Int
        get() = prefs.getInteger("unlocked_level", 1)
        set(value) {
            prefs.putInteger("unlocked_level", value)
            prefs.flush()
        }

    fun getBestTime(levelId: String): Float =
        prefs.getFloat("best_time_$levelId", Float.MAX_VALUE)

    fun setBestTime(levelId: String, time: Float) {
        if (time < getBestTime(levelId)) {
            prefs.putFloat("best_time_$levelId", time)
            prefs.flush()
        }
    }

    fun getBestSwipes(levelId: String): Int =
        prefs.getInteger("best_swipes_$levelId", Int.MAX_VALUE)

    fun setBestSwipes(levelId: String, swipes: Int) {
        if (swipes < getBestSwipes(levelId)) {
            prefs.putInteger("best_swipes_$levelId", swipes)
            prefs.flush()
        }
    }

    fun getStars(levelId: String): Int =
        prefs.getInteger("stars_$levelId", 0)

    fun setStars(levelId: String, stars: Int) {
        if (stars > getStars(levelId)) {
            prefs.putInteger("stars_$levelId", stars)
            prefs.flush()
        }
    }

    var sfxVolume: Float
        get() = prefs.getFloat("sfx_volume", 1f)
        set(value) {
            prefs.putFloat("sfx_volume", value)
            prefs.flush()
        }

    var musicVolume: Float
        get() = prefs.getFloat("music_volume", 0.6f)
        set(value) {
            prefs.putFloat("music_volume", value)
            prefs.flush()
        }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) {
            prefs.putBoolean("haptics_enabled", value)
            prefs.flush()
        }

    fun calculateStars(@Suppress("UNUSED_PARAMETER") levelId: String, timeSec: Float, swipeCount: Int, parTime: Int, parSwipes: Int): Int {
        var stars = 1
        if (timeSec <= parTime) stars++
        if (swipeCount <= parSwipes) stars++
        return stars
    }
}
