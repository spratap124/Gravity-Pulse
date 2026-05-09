package com.gravityshift.core.game.config

object GameConstants {
    const val FIXED_TIMESTEP = 1f / 60f
    const val VELOCITY_ITERATIONS = 8
    const val POSITION_ITERATIONS = 3
    const val GRAVITY_MAGNITUDE = 8.8f
    const val MAX_VELOCITY = 18f

    /** Horizontal inset (each side) as a fraction of screen width for the gameplay glViewport. */
    const val PLAY_AREA_INSET_X_FRAC = 0.032f

    /**
     * Base vertical inset (each side) as a fraction of screen height.
     * [resolvePlayAreaInsetYFrac] adds more on short displays so the canvas is not overly tall on phones.
     */
    const val PLAY_AREA_INSET_Y_FRAC_BASE = 0.048f

    /** Shorter edge (px): at or below this, extra Y inset is applied. */
    const val PLAY_AREA_COMPACT_SHORT_SIDE_PX = 800

    /** Additional Y inset (each side) when the shorter screen edge ≤ [PLAY_AREA_COMPACT_SHORT_SIDE_PX]. */
    const val PLAY_AREA_COMPACT_EXTRA_Y_FRAC = 0.022f

    const val PLAY_AREA_NARROW_SHORT_SIDE_PX = 650

    /** Extra Y inset when very small (stacked on top of compact extra). */
    const val PLAY_AREA_NARROW_EXTRA_Y_FRAC = 0.018f

    /** Hard cap so insets do not swallow the whole screen. */
    const val PLAY_AREA_MAX_Y_INSET_FRAC = 0.115f

    fun resolvePlayAreaInsetYFrac(screenShortSidePx: Int): Float {
        var fy = PLAY_AREA_INSET_Y_FRAC_BASE
        if (screenShortSidePx <= PLAY_AREA_COMPACT_SHORT_SIDE_PX) {
            fy += PLAY_AREA_COMPACT_EXTRA_Y_FRAC
        }
        if (screenShortSidePx <= PLAY_AREA_NARROW_SHORT_SIDE_PX) {
            fy += PLAY_AREA_NARROW_EXTRA_Y_FRAC
        }
        return fy.coerceAtMost(PLAY_AREA_MAX_Y_INSET_FRAC)
    }
}
