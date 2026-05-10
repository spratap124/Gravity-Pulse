package com.gravityshift.core.game.layout

import com.gravityshift.core.game.config.SafeInsets
import kotlin.math.max
import kotlin.math.min

/**
 * Gameplay viewport + vertical stack: top HUD (full usable width), arena (module width),
 * bottom HUD (module width). Side gutters and safe insets apply horizontally.
 */
data class GameplayLayout(
    val viewportX: Int,
    val viewportY: Int,
    val viewportWidth: Int,
    val viewportHeight: Int,
    val worldWidth: Float,
    val worldHeight: Float,
    val screenRectX: Float,
    val screenRectY: Float,
    val screenRectW: Float,
    val screenRectH: Float
)

data class HudLayoutContext(
    val screenWidth: Float,
    val screenHeight: Float,
    val safeLeft: Float,
    val safeRight: Float,
    val safeTop: Float,
    val safeBottom: Float,
    val topBarHeightPx: Float,
    val bottomBarHeightPx: Float,
    val uiScale: Float,
    val minTouchPx: Float,
    /** GL x / width of arena-aligned module (bottom bar, gameplay border). */
    val moduleContentX: Float,
    val moduleContentW: Float,
    /** Top bar spans full usable width (inside horizontal safe area + gutters). */
    val topBarContentX: Float,
    val topBarContentW: Float,
    /** GL y of bottom edge of top HUD bar. */
    val topHudRectBottomY: Float,
    /** GL y of bottom edge of bottom HUD bar. */
    val bottomHudRectBottomY: Float,
    /** min(screenW, screenH) in dp; portrait phones ~360. */
    val smallestWidthDp: Float
)

object GameLayout {

    const val BREAKPOINT_TABLET_DP = 600f

    const val ARENA_WIDTH_FRAC_PHONE = 0.87f
    const val ARENA_WIDTH_FRAC_TABLET = 0.70f

    const val GAMEPLAY_MAX_TABLET_DP = 780f

    const val HORIZONTAL_GUTTER_FRAC_PHONE = 0.015f
    const val HORIZONTAL_GUTTER_FRAC_TABLET = 0.022f

    const val TOP_HUD_DP = 40f
    const val BOTTOM_HUD_DP = 36f

    /** Target ~7–9% of screen height for top command bar (clamped against dp). */
    const val TOP_HUD_SCREEN_FRAC = 0.082f

    /** Target ~6–8% for bottom control deck. */
    const val BOTTOM_HUD_SCREEN_FRAC = 0.068f

    const val UI_SCALE_REF_SMALL_SIDE_DP = 400f

    const val UI_SCALE_MIN = 0.92f
    const val UI_SCALE_MAX = 1.2f

    const val MIN_GAMEPLAY_HEIGHT_DP = 600f
    const val MAX_GAMEPLAY_HEIGHT_DP = 960f

    /** Decorative top breathing; content stays below [sh - topReserve, …]. */
    const val TOP_BREATHING_FRAC = 0.05f

    /** Decorative bottom breathing; content stays above y = bottomReserve. */
    const val BOTTOM_BREATHING_FRAC = 0.05f

    private const val TALL_ASPECT_RATIO = 1.95f

    private fun isTabletBucket(smallestWidthDp: Float): Boolean =
        smallestWidthDp >= BREAKPOINT_TABLET_DP

    private fun constrainArenaBandHeightPx(innerBandHeight: Float, density: Float): Float {
        val d = density.coerceAtLeast(0.75f)
        val targetMinPx = MIN_GAMEPLAY_HEIGHT_DP * d
        val targetMaxPx = MAX_GAMEPLAY_HEIGHT_DP * d
        val floorPx = min(targetMinPx, innerBandHeight)
        val ceilingPx = min(targetMaxPx, innerBandHeight)
        return if (ceilingPx >= floorPx) innerBandHeight.coerceIn(floorPx, ceilingPx) else innerBandHeight
    }

    private fun viewportDensityRelax(isTablet: Boolean, longShortRatio: Float): Float {
        val tall = longShortRatio >= TALL_ASPECT_RATIO
        return when {
            isTablet -> 0.88f
            tall -> 0.93f
            else -> 0.97f
        }
    }

    private fun horizontalGutterFrac(isTablet: Boolean): Float =
        if (isTablet) HORIZONTAL_GUTTER_FRAC_TABLET else HORIZONTAL_GUTTER_FRAC_PHONE

    private fun targetArenaWidthPx(sw: Float, density: Float, isTablet: Boolean): Float {
        val d = density.coerceAtLeast(0.75f)
        return if (isTablet) {
            min(sw * ARENA_WIDTH_FRAC_TABLET, GAMEPLAY_MAX_TABLET_DP * d)
        } else {
            sw * ARENA_WIDTH_FRAC_PHONE
        }
    }

    fun compute(
        screenWidth: Int,
        screenHeight: Int,
        density: Float,
        safe: SafeInsets,
        worldWidth: Float,
        worldHeight: Float
    ): Pair<GameplayLayout, HudLayoutContext> {
        val sw = screenWidth.toFloat().coerceAtLeast(2f)
        val sh = screenHeight.toFloat().coerceAtLeast(2f)
        val d = density.coerceAtLeast(0.75f)
        val minSidePx = min(sw, sh)
        val smallestWidthDp = minSidePx / d
        val longShortRatio = max(sw, sh) / minSidePx
        val tablet = isTabletBucket(smallestWidthDp)

        val uiScale = (smallestWidthDp / UI_SCALE_REF_SMALL_SIDE_DP).coerceIn(UI_SCALE_MIN, UI_SCALE_MAX)

        val topBar = (sh * TOP_HUD_SCREEN_FRAC).coerceIn(
            TOP_HUD_DP * d * uiScale * 0.9f,
            min(92f * d * uiScale, sh * 0.095f)
        )
        val bottomBar = (sh * BOTTOM_HUD_SCREEN_FRAC).coerceIn(
            BOTTOM_HUD_DP * d * uiScale * 0.9f,
            min(82f * d * uiScale, sh * 0.085f)
        )
        val minTouch = 48f * d

        val topReserve = max(sh * TOP_BREATHING_FRAC, safe.top)
        val bottomReserve = max(sh * BOTTOM_BREATHING_FRAC, safe.bottom)
        val contentTopMax = sh - topReserve
        val availableH = (contentTopMax - bottomReserve).coerceAtLeast(64f)

        val gap = (8f * d * uiScale).coerceIn(6f, 15f)
        val innerBand = (availableH - topBar - bottomBar - 2f * gap).coerceAtLeast(32f)
        val constrainedInnerH = constrainArenaBandHeightPx(innerBand, d)

        val gutterFrac = horizontalGutterFrac(tablet)
        val gutter = sw * gutterFrac
        val marginLeft = safe.left + gutter
        val marginRight = safe.right + gutter
        val usableW = (sw - marginLeft - marginRight).coerceAtLeast(40f)

        val rawTargetW = targetArenaWidthPx(sw, density, tablet)
        val arenaW = min(rawTargetW, usableW)

        val worldW = worldWidth.coerceAtLeast(0.01f)
        val worldH = worldHeight.coerceAtLeast(0.01f)
        val worldAspect = (worldW / worldH).coerceAtLeast(1e-4f)

        val scaleFit = min(arenaW / worldW, constrainedInnerH / worldH)
        val relax = viewportDensityRelax(tablet, longShortRatio)
        val scale = (scaleFit * relax).coerceAtMost(scaleFit).coerceAtLeast(1e-4f)

        var vpW = worldW * scale
        var vpH = worldH * scale

        fun clampWidth() {
            if (vpW > usableW + 0.5f) {
                vpW = usableW
                vpH = vpW / worldAspect
            }
        }
        fun clampHeight() {
            if (vpH > constrainedInnerH + 0.5f) {
                vpH = constrainedInnerH
                vpW = vpH * worldAspect
            }
        }
        clampWidth()
        clampHeight()
        clampWidth()

        val vpX = marginLeft + (usableW - vpW) / 2f

        val stackH = bottomBar + gap + vpH + gap + topBar
        val verticalPad = ((availableH - stackH).coerceAtLeast(0f)) * 0.5f

        val bottomHudBottomY = bottomReserve + verticalPad
        val arenaBottomY = bottomHudBottomY + bottomBar + gap
        val vpY = arenaBottomY
        val topHudBottomY = arenaBottomY + vpH + gap

        val hudCtx = HudLayoutContext(
            screenWidth = sw,
            screenHeight = sh,
            safeLeft = safe.left,
            safeRight = safe.right,
            safeTop = safe.top,
            safeBottom = safe.bottom,
            topBarHeightPx = topBar,
            bottomBarHeightPx = bottomBar,
            uiScale = uiScale,
            minTouchPx = minTouch,
            moduleContentX = vpX,
            moduleContentW = vpW,
            topBarContentX = marginLeft,
            topBarContentW = usableW,
            topHudRectBottomY = topHudBottomY,
            bottomHudRectBottomY = bottomHudBottomY,
            smallestWidthDp = smallestWidthDp
        )

        val layout = GameplayLayout(
            viewportX = vpX.toInt().coerceAtLeast(0),
            viewportY = vpY.toInt().coerceAtLeast(0),
            viewportWidth = vpW.toInt().coerceAtLeast(2),
            viewportHeight = vpH.toInt().coerceAtLeast(2),
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            screenRectX = vpX,
            screenRectY = vpY,
            screenRectW = vpW,
            screenRectH = vpH
        )

        return layout to hudCtx
    }
}
