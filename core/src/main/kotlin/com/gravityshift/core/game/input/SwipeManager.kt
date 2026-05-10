package com.gravityshift.core.game.input

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.TimeUtils
import com.gravityshift.core.game.gravity.GravityDirection
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class SwipeManager(
    private val minDistanceDp: Float = 40f,
    private val minVelocityDpPerSec: Float = 150f,
    private val directionConeDegrees: Float = 30f,
    private val cooldownMillis: Long = 150L
) : InputAdapter() {

    private var downPointer = -1
    private var start = Vector2()
    private var startTimeMs = 0L
    private var lastAcceptedSwipeMs = 0L
    private var pendingDirection: GravityDirection? = null

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (downPointer != -1) return false
        downPointer = pointer
        start.set(screenX.toFloat(), screenY.toFloat())
        startTimeMs = TimeUtils.millis()
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer != downPointer) return false

        val end = Vector2(screenX.toFloat(), screenY.toFloat())
        val dx = end.x - start.x
        val dy = end.y - start.y
        val distancePx = sqrt(dx * dx + dy * dy)
        val elapsedMs = (TimeUtils.millis() - startTimeMs).coerceAtLeast(1L)
        val velocityPxPerSec = (distancePx / elapsedMs) * 1000f

        val density = Gdx.graphics.density
        val distanceDp = distancePx / density
        val velocityDpPerSec = velocityPxPerSec / density

        if (distanceDp >= minDistanceDp && velocityDpPerSec >= minVelocityDpPerSec) {
            val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            resolveDirection(angleDeg)?.let { direction ->
                val now = TimeUtils.millis()
                if (now - lastAcceptedSwipeMs >= cooldownMillis) {
                    pendingDirection = direction
                    lastAcceptedSwipeMs = now
                }
            }
        }

        downPointer = -1
        return true
    }

    fun consumeSwipeDirection(): GravityDirection? {
        val result = pendingDirection
        pendingDirection = null
        return result
    }

    /** Drop any in-progress gesture; call when the HUD consumes the touch so swipe state cannot desync. */
    fun clearGestureTracking() {
        downPointer = -1
        pendingDirection = null
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer == downPointer) {
            downPointer = -1
            pendingDirection = null
        }
        return false
    }

    private fun resolveDirection(angle: Float): GravityDirection? {
        if (abs(angle) <= directionConeDegrees) return GravityDirection.RIGHT
        if (angle in (90f - directionConeDegrees)..(90f + directionConeDegrees)) return GravityDirection.DOWN
        if (angle in (-90f - directionConeDegrees)..(-90f + directionConeDegrees)) return GravityDirection.UP
        if (angle >= (180f - directionConeDegrees) || angle <= (-180f + directionConeDegrees)) {
            return GravityDirection.LEFT
        }
        return null
    }
}
