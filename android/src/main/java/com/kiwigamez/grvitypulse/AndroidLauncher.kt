package com.kiwigamez.grvitypulse

import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.gravityshift.core.GravityShiftGame

class AndroidLauncher : AndroidApplication() {

    private lateinit var game: GravityShiftGame

    /** System chrome only (navigation bar etc.); combined with banner in [pushInsetsToGame]. */
    private var systemInsetTopPx = 0f
    private var systemInsetBottomPx = 0f
    private var systemInsetLeftPx = 0f
    private var systemInsetRightPx = 0f

    private var bannerInsetBottomPx = 0f
    private var bannerAdView: AdView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MobileAds.initialize(this)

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
        val gameView = initializeForView(game, config)

        val root = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }
        root.addView(
            gameView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        if (resources.getBoolean(R.bool.ads_banner_enabled)) {
            val adView = AdView(this).apply {
                adUnitId = getString(R.string.admob_banner_ad_unit_id)
                val adWidthDp = adaptiveBannerWidthDp()
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                        this@AndroidLauncher,
                        adWidthDp,
                    ),
                )
                visibility = View.VISIBLE
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM,
                )
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    updateBannerBottomInset()
                }
            }
            bannerAdView = adView
            root.addView(adView)
            adView.loadAd(AdRequest.Builder().build())
        }

        setContentView(root)

        val decorView = window.decorView
        decorView.post {
            applySafeInsets(decorView)
            updateBannerBottomInset()
        }
        ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
            applySafeInsetsCompat(insets)
            insets
        }
    }

    private fun adaptiveBannerWidthDp(): Int {
        val dm = resources.displayMetrics
        return (dm.widthPixels / dm.density).toInt().coerceIn(320, 9999)
    }

    private fun updateBannerBottomInset() {
        val ad = bannerAdView
        val enabled = resources.getBoolean(R.bool.ads_banner_enabled)
        bannerInsetBottomPx =
            if (enabled && ad != null && ad.visibility == View.VISIBLE) {
                ad.height.toFloat()
            } else {
                0f
            }
        pushInsetsToGame()
    }

    private fun pushInsetsToGame() {
        game.safeInsets.top = systemInsetTopPx
        game.safeInsets.bottom = systemInsetBottomPx + bannerInsetBottomPx
        game.safeInsets.left = systemInsetLeftPx
        game.safeInsets.right = systemInsetRightPx
    }

    override fun onResume() {
        super.onResume()
        bannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        super.onDestroy()
    }

    private fun applySafeInsets(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = view.rootWindowInsets ?: return
            val systemBars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            systemInsetTopPx = systemBars.top.toFloat()
            systemInsetBottomPx = systemBars.bottom.toFloat()
            systemInsetLeftPx = systemBars.left.toFloat()
            systemInsetRightPx = systemBars.right.toFloat()
        } else {
            @Suppress("DEPRECATION")
            view.rootWindowInsets?.let { wi ->
                systemInsetTopPx = wi.systemWindowInsetTop.toFloat()
                systemInsetBottomPx = wi.systemWindowInsetBottom.toFloat()
                systemInsetLeftPx = wi.systemWindowInsetLeft.toFloat()
                systemInsetRightPx = wi.systemWindowInsetRight.toFloat()
            }
        }
        pushInsetsToGame()
        updateBannerBottomInset()
    }

    private fun applySafeInsetsCompat(insets: WindowInsetsCompat) {
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
        )
        systemInsetTopPx = bars.top.toFloat()
        systemInsetBottomPx = bars.bottom.toFloat()
        systemInsetLeftPx = bars.left.toFloat()
        systemInsetRightPx = bars.right.toFloat()
        pushInsetsToGame()
        updateBannerBottomInset()
    }
}
