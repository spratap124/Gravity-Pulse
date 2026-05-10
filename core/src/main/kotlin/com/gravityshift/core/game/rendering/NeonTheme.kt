package com.gravityshift.core.game.rendering

import com.badlogic.gdx.graphics.Color

object NeonTheme {
    // Background
    val BG_DARK = Color(0.02f, 0.02f, 0.06f, 1f)
    val BG_GRADIENT_TOP = Color(0.04f, 0.02f, 0.12f, 1f)
    val BG_GRADIENT_BOTTOM = Color(0.02f, 0.04f, 0.08f, 1f)

    // Grid
    val GRID_PRIMARY = Color(0.08f, 0.15f, 0.3f, 0.09f)
    val GRID_ACCENT = Color(0.1f, 0.4f, 0.8f, 0.04f)

    // Ball (cyan neon)
    val BALL_CORE = Color(0.1f, 0.9f, 1f, 1f)
    val BALL_GLOW = Color(0f, 0.7f, 1f, 0.4f)
    val BALL_TRAIL = Color(0f, 0.6f, 0.9f, 1f)
    val BALL_HIGHLIGHT = Color(0.7f, 1f, 1f, 0.9f)

    // Platforms (cool steel with cyan edges)
    val PLATFORM_FILL = Color(0.08f, 0.1f, 0.16f, 1f)
    val PLATFORM_EDGE = Color(0.15f, 0.5f, 0.7f, 0.9f)
    val PLATFORM_EDGE_GLOW = Color(0.1f, 0.6f, 0.9f, 0.3f)

    // Walls (darker, subtler) — arena frame uses [ARENA_BORDER]
    val WALL_FILL = Color(0.05f, 0.06f, 0.1f, 1f)
    val WALL_EDGE = Color(0.1f, 0.2f, 0.4f, 0.6f)
    /** Boundary walls around the playfield (world-space frame). */
    val ARENA_BORDER = Color(0f, 0.84f, 1f, 1f)
    /** Soft halo drawn outside arena walls / under the screen frame. */
    val ARENA_BORDER_GLOW = Color(0f, 0.78f, 1f, 0.2f)

    // Hazards - Spikes (hot magenta/red)
    val SPIKE_CORE = Color(1f, 0.05f, 0.3f, 1f)
    val SPIKE_GLOW = Color(1f, 0.1f, 0.4f, 0.35f)
    const val SPIKE_PULSE_MIN = 0.6f
    const val SPIKE_PULSE_MAX = 1f

    // Hazards - Blades (orange-red neon)
    val BLADE_CORE = Color(1f, 0.25f, 0.05f, 1f)
    val BLADE_GLOW = Color(1f, 0.3f, 0.1f, 0.35f)
    val BLADE_HUB = Color(0.6f, 0.1f, 0.02f, 1f)
    val BLADE_TRAIL = Color(1f, 0.4f, 0.1f, 0.2f)

    // Portals (per-pair, vibrant neon)
    val PORTAL_COLORS = listOf(
        PortalPalette(
            core = Color(0.6f, 0.1f, 1f, 1f),
            ring = Color(0.7f, 0.3f, 1f, 1f),
            glow = Color(0.5f, 0.1f, 0.9f, 0.4f)
        ),
        PortalPalette(
            core = Color(1f, 0.5f, 0f, 1f),
            ring = Color(1f, 0.7f, 0.2f, 1f),
            glow = Color(1f, 0.4f, 0f, 0.4f)
        ),
        PortalPalette(
            core = Color(0f, 1f, 0.6f, 1f),
            ring = Color(0.2f, 1f, 0.7f, 1f),
            glow = Color(0f, 0.9f, 0.5f, 0.4f)
        )
    )

    // Goal (green neon beacon)
    val GOAL_CORE = Color(0f, 1f, 0.4f, 1f)
    val GOAL_GLOW = Color(0f, 1f, 0.3f, 0.3f)
    val GOAL_BEACON = Color(0.2f, 1f, 0.5f, 0.6f)

    // Gravity Changer (electric purple)
    val GRAVITY_CHANGER_FILL = Color(0.3f, 0.05f, 0.6f, 1f)
    val GRAVITY_CHANGER_EDGE = Color(0.6f, 0.2f, 1f, 0.9f)
    val GRAVITY_CHANGER_GLOW = Color(0.5f, 0.1f, 1f, 0.35f)
    val GRAVITY_CHANGER_ARROW = Color(1f, 1f, 1f, 0.95f)

    // Bounce Pad (electric yellow/gold)
    val BOUNCE_PAD_FILL = Color(0.8f, 0.7f, 0f, 1f)
    val BOUNCE_PAD_GLOW = Color(1f, 0.9f, 0.1f, 0.35f)
    val BOUNCE_PAD_SPRING = Color(1f, 1f, 0.4f, 1f)

    // Moving Platform (teal neon edges)
    val MOVING_PLATFORM_FILL = Color(0.06f, 0.12f, 0.18f, 1f)
    val MOVING_PLATFORM_EDGE = Color(0f, 0.8f, 0.7f, 0.9f)
    val MOVING_PLATFORM_GLOW = Color(0f, 0.7f, 0.6f, 0.25f)

    // UI / HUD — premium cyberpunk palette (cyan primary, purple secondary, warm warning)
    val HUD_PANEL_BASE = Color(0.035f, 0.04f, 0.1f, 0.94f)
    val HUD_PANEL_RISE = Color(0.06f, 0.05f, 0.14f, 0.35f)
    val HUD_RIM_CYAN = Color(0.15f, 0.78f, 0.92f, 1f)
    val HUD_RIM_PURPLE = Color(0.58f, 0.32f, 0.95f, 1f)
    val HUD_GLOW_CYAN_SOFT = Color(0.1f, 0.75f, 0.95f, 0.22f)
    val HUD_GLOW_PURPLE_SOFT = Color(0.45f, 0.2f, 0.85f, 0.18f)
    val HUD_TEXT_PRIMARY = Color(0.88f, 0.95f, 1f, 1f)
    val HUD_TEXT_MUTED = Color(0.42f, 0.5f, 0.62f, 0.95f)
    val HUD_ACCENT_STAT = Color(0.25f, 0.92f, 1f, 1f)
    val HUD_MISSION = Color(0.82f, 0.78f, 1f, 1f)
    val HUD_WARNING = Color(1f, 0.48f, 0.12f, 1f)
    val HUD_CRITICAL = Color(1f, 0.22f, 0.18f, 1f)

    val UI_TITLE = Color(0f, 0.9f, 1f, 1f)
    val UI_TEXT = Color(0.8f, 0.9f, 1f, 1f)
    val UI_BUTTON_PRIMARY = Color(0.05f, 0.35f, 0.5f, 1f)
    val UI_BUTTON_ACCENT = Color(0.08f, 0.5f, 0.7f, 1f)
    val UI_BUTTON_DANGER = Color(0.5f, 0.05f, 0.15f, 1f)
    val UI_BUTTON_MUTED = Color(0.15f, 0.15f, 0.25f, 1f)
    val UI_STAR = Color(1f, 0.85f, 0.1f, 1f)
    val UI_OVERLAY_DIM = Color(0.02f, 0.02f, 0.06f, 0.92f)

    // Scanline effect
    const val SCANLINE_ALPHA = 0.04f
    const val SCANLINE_SPACING = 3f

    data class PortalPalette(val core: Color, val ring: Color, val glow: Color)
}
