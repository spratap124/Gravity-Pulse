package com.kiwigamez.grvitypulse

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.kiwigamez.grvitypulse.BuildConfig
import com.gravityshift.core.GravityShiftGame

class AndroidLauncher : AndroidApplication() {

    private lateinit var game: GravityShiftGame

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
        }
        val haptics = AndroidHapticsProvider(this)
        game = GravityShiftGame(haptics, debugMode = BuildConfig.DEBUG)
        initialize(game, config)

        val decorView = window.decorView
        decorView.post { applySafeInsets(decorView) }
        ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
            applySafeInsetsCompat(insets)
            insets
        }
    }

    private fun applySafeInsets(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = view.rootWindowInsets ?: return
            val systemBars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            game.safeInsets.top = systemBars.top.toFloat()
            game.safeInsets.bottom = systemBars.bottom.toFloat()
            game.safeInsets.left = systemBars.left.toFloat()
            game.safeInsets.right = systemBars.right.toFloat()
        } else {
            @Suppress("DEPRECATION")
            view.rootWindowInsets?.let { insets ->
                game.safeInsets.top = insets.systemWindowInsetTop.toFloat()
                game.safeInsets.bottom = insets.systemWindowInsetBottom.toFloat()
                game.safeInsets.left = insets.systemWindowInsetLeft.toFloat()
                game.safeInsets.right = insets.systemWindowInsetRight.toFloat()
            }
        }
    }

    private fun applySafeInsetsCompat(insets: WindowInsetsCompat) {
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        game.safeInsets.top = bars.top.toFloat()
        game.safeInsets.bottom = bars.bottom.toFloat()
        game.safeInsets.left = bars.left.toFloat()
        game.safeInsets.right = bars.right.toFloat()
    }
}
