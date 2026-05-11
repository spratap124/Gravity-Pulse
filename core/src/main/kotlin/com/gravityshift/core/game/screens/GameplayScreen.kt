package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.physics.box2d.World
import com.badlogic.gdx.utils.viewport.FitViewport
import com.gravityshift.core.GravityShiftGame
import com.gravityshift.core.game.audio.AudioManager
import com.gravityshift.core.game.audio.SfxType
import com.gravityshift.core.game.config.GameConstants
import com.gravityshift.core.game.layout.GameLayout
import com.gravityshift.core.game.layout.GameplayLayout
import com.gravityshift.core.game.entities.BallEntity
import com.gravityshift.core.game.entities.BouncePadEntity
import com.gravityshift.core.game.entities.GameEntity
import com.gravityshift.core.game.entities.PortalEntity
import com.gravityshift.core.game.events.EventBus
import com.gravityshift.core.game.events.GameEvent
import com.gravityshift.core.game.gravity.GravityManager
import com.gravityshift.core.game.haptics.HapticsProvider
import com.gravityshift.core.game.input.SwipeManager
import com.gravityshift.core.game.levels.FallbackLevelRepository
import com.gravityshift.core.game.levels.LevelRepository
import com.gravityshift.core.game.levels.PlayableLevel
import com.gravityshift.core.game.persistence.SaveManager
import com.gravityshift.core.game.physics.GameplayContactListener
import com.gravityshift.core.game.physics.WorldFactory
import com.gravityshift.core.game.rendering.GameRenderer
import com.gravityshift.core.game.rendering.HudButton
import com.gravityshift.core.game.rendering.HudLevelInfo
import com.gravityshift.core.game.rendering.HudRenderer
import com.gravityshift.core.game.state.GameSession
import com.gravityshift.core.game.state.GameState
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameplayScreen(
    private val game: GravityShiftGame,
    private val levelId: String,
    private val audioManager: AudioManager,
    private val saveManager: SaveManager,
    private val haptics: HapticsProvider,
    initialLifelinesRemaining: Int = GameSession.MAX_LIFELINES,
) : ScreenAdapter() {

    private val camera = OrthographicCamera()
    private val viewport = FitViewport(36f, 64f, camera)
    private val eventBus = EventBus()
    private val swipeManager = SwipeManager()
    private val session = GameSession(
        state = GameState.PLAYING,
        lifelinesRemaining = initialLifelinesRemaining.coerceIn(0, GameSession.MAX_LIFELINES),
    )
    private val gameRenderer = GameRenderer(camera)
    private val hudRenderer = HudRenderer()

    private val level: PlayableLevel = runCatching {
        LevelRepository.loadLevel(levelId)
    }.getOrElse { FallbackLevelRepository.fallbackLevel() }

    private lateinit var world: World
    private lateinit var gravityManager: GravityManager
    private lateinit var ball: BallEntity
    private var entities = listOf<GameEntity>()

    private var accumulator = 0f
    private var portalCooldown = 0f
    private val PORTAL_COOLDOWN_TIME = 0.5f
    /** One hazard death per physics flush (multiple contacts in the same step only cost one life). */
    private var ballDeathConsumedThisFlush = false

    /** World-space camera offset for spike / blade hits; see [updateScreenShake]. */
    private var screenShakeTimerSec = 0f
    private var screenShakePeakMagWorld = 0f
    private var screenShakeOffsetX = 0f
    private var screenShakeOffsetY = 0f

    private val buttonHandler = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val hit = hudRenderer.hitTest(screenX.toFloat(), screenY.toFloat()) ?: return false
            swipeManager.clearGestureTracking()

            when (hit) {
                HudButton.PAUSE -> {
                    if (session.state == GameState.PLAYING) {
                        session.state = GameState.PAUSED
                        audioManager.play(SfxType.BUTTON_CLICK)
                    }
                }
                HudButton.RESUME -> {
                    if (session.state == GameState.PAUSED) {
                        session.state = GameState.PLAYING
                        audioManager.play(SfxType.BUTTON_CLICK)
                    }
                }
                HudButton.RETRY -> {
                    audioManager.play(SfxType.BUTTON_CLICK)
                    restartLevel()
                }
                HudButton.RESTART -> {
                    audioManager.play(SfxType.BUTTON_CLICK)
                    restartLevel()
                }
                HudButton.NEXT_LEVEL -> {
                    audioManager.play(SfxType.BUTTON_CLICK)
                    advanceLevel()
                }
                HudButton.BACK_TO_MENU -> {
                    audioManager.play(SfxType.BUTTON_CLICK)
                    game.showLevelSelect()
                }
            }
            return true
        }
    }

    init {
        subscribeEvents()
        initWorld()
    }

    override fun show() {
        Gdx.input.inputProcessor = InputMultiplexer(buttonHandler, swipeManager)
    }

    override fun render(delta: Float) {
        val clamped = delta.coerceAtMost(0.05f)

        if (session.state == GameState.PLAYING) {
            ballDeathConsumedThisFlush = false
            processInput()
            stepPhysics(clamped)
            updateEntities(clamped)
            if (portalCooldown > 0f) portalCooldown = (portalCooldown - clamped).coerceAtLeast(0f)
            eventBus.flush()
        }

        val sw = Gdx.graphics.width
        val sh = Gdx.graphics.height
        val (layout, hudCtx) = computeLayout()
        updateScreenShake(clamped)

        applyGameplayViewport(layout)

        gameRenderer.clearScreen()

        Gdx.gl.glViewport(0, 0, sw, sh)
        gameRenderer.renderBackgroundFullScreen(sw.toFloat(), sh.toFloat())

        Gdx.gl.glViewport(layout.viewportX, layout.viewportY, layout.viewportWidth, layout.viewportHeight)
        gameRenderer.renderEntities(entities, ball)

        Gdx.gl.glViewport(0, 0, sw, sh)
        gameRenderer.renderGameplayBorderScreenSpace(
            layout.screenRectX, layout.screenRectY, layout.screenRectW, layout.screenRectH
        )

        val currentNum = levelId.removePrefix("level_").toIntOrNull() ?: 1
        val hudInfo = HudLevelInfo(
            levelName = level.meta.name.uppercase(),
            levelNumber = currentNum,
            worldNumber = level.meta.world,
            parSwipes = level.meta.parSwipeCount,
            stars = saveManager.getStars(levelId)
        )
        hudRenderer.render(session, hudInfo, hudCtx)
    }

    override fun resize(width: Int, height: Int) {
        applyGameplayViewport(computeLayout().first)
    }

    override fun hide() {
        Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        gameRenderer.dispose()
        hudRenderer.dispose()
        world.dispose()
        eventBus.clear()
    }

    private fun subscribeEvents() {
        eventBus.subscribe<GameEvent.BallDeath> {
            if (ballDeathConsumedThisFlush) return@subscribe
            if (session.state != GameState.PLAYING) return@subscribe
            ballDeathConsumedThisFlush = true
            triggerHazardScreenShake()
            session.lifelinesRemaining--
            if (session.lifelinesRemaining <= 0) {
                session.lifelinesRemaining = 0
                session.state = GameState.GAME_OVER
                audioManager.play(SfxType.DEATH)
                if (saveManager.hapticsEnabled) haptics.strongPulse()
            } else {
                respawnBall()
                if (saveManager.hapticsEnabled) haptics.lightPulse()
            }
        }
        eventBus.subscribe<GameEvent.LevelCompleted> {
            session.state = GameState.LEVEL_COMPLETE
            audioManager.play(SfxType.LEVEL_COMPLETE)
            if (saveManager.hapticsEnabled) haptics.triplePulse()
            saveResults()
        }
        eventBus.subscribe<GameEvent.GravityChangerHit> { event ->
            if (gravityManager.setDirection(event.direction)) {
                session.gravityDirection = event.direction
                audioManager.play(SfxType.GRAVITY_CHANGE)
                if (saveManager.hapticsEnabled) haptics.doublePulse()
            }
        }
        eventBus.subscribe<GameEvent.BouncePadHit> { event ->
            entities.filterIsInstance<BouncePadEntity>().firstOrNull { it.body === event.padBody }?.triggerBounce()
            audioManager.play(SfxType.BOUNCE)
            val vel = ball.body.linearVelocity
            ball.body.linearVelocity = vel.scl(-1.5f, -1.5f)
            if (saveManager.hapticsEnabled) haptics.lightPulse()
        }
        eventBus.subscribe<GameEvent.PortalEntered> { event ->
            if (portalCooldown > 0f) return@subscribe
            val portals = entities.filterIsInstance<PortalEntity>()
                .filter { it.pairId == event.pairId }
            val ballPos = ball.body.position
            val entryPortal = portals.minByOrNull {
                val dx = it.cx - ballPos.x
                val dy = it.cy - ballPos.y
                dx * dx + dy * dy
            }
            val exitPortal = portals.firstOrNull { it !== entryPortal }
            if (exitPortal != null) {
                ball.body.setTransform(exitPortal.cx, exitPortal.cy, 0f)
                entryPortal?.triggerFlash()
                exitPortal.triggerFlash()
                portalCooldown = PORTAL_COOLDOWN_TIME
                audioManager.play(SfxType.GRAVITY_CHANGE)
                if (saveManager.hapticsEnabled) haptics.doublePulse()
            }
        }
    }

    private fun initWorld() {
        world = World(level.meta.startGravity.toVector(GameConstants.GRAVITY_MAGNITUDE), true)
        gravityManager = GravityManager(world, GameConstants.GRAVITY_MAGNITUDE)
        gravityManager.forceDirection(level.meta.startGravity)
        session.gravityDirection = level.meta.startGravity

        val spawned = WorldFactory.spawnFromLevel(world, level)
        ball = spawned.ball
        entities = spawned.entities

        world.setContactListener(GameplayContactListener(eventBus))

        clearScreenShake()
        applyGameplayViewport(computeLayout().first)
    }

    private fun computeLayout() = GameLayout.compute(
        Gdx.graphics.width,
        Gdx.graphics.height,
        Gdx.graphics.density,
        game.safeInsets,
        level.meta.gridWidth.toFloat(),
        level.meta.gridHeight.toFloat()
    )

    private fun applyGameplayViewport(layout: GameplayLayout) {
        if (layout.viewportWidth < 2 || layout.viewportHeight < 2) return
        viewport.setWorldSize(layout.worldWidth, layout.worldHeight)
        viewport.setScreenBounds(layout.viewportX, layout.viewportY, layout.viewportWidth, layout.viewportHeight)
        viewport.apply(true)
        camera.position.set(
            layout.worldWidth * 0.5f + screenShakeOffsetX,
            layout.worldHeight * 0.5f + screenShakeOffsetY,
            0f
        )
        camera.update()
    }

    private fun triggerHazardScreenShake() {
        val w = level.meta.gridWidth.toFloat()
        val h = level.meta.gridHeight.toFloat()
        screenShakePeakMagWorld = min(w, h) * SCREEN_SHAKE_MAG_FRAC
        screenShakeTimerSec = SCREEN_SHAKE_DURATION_SEC
    }

    private fun clearScreenShake() {
        screenShakeTimerSec = 0f
        screenShakePeakMagWorld = 0f
        screenShakeOffsetX = 0f
        screenShakeOffsetY = 0f
    }

    private fun updateScreenShake(delta: Float) {
        if (screenShakeTimerSec <= 0f) {
            screenShakeOffsetX = 0f
            screenShakeOffsetY = 0f
            return
        }
        screenShakeTimerSec = (screenShakeTimerSec - delta).coerceAtLeast(0f)
        val intensity =
            if (SCREEN_SHAKE_DURATION_SEC > 1e-4f) screenShakeTimerSec / SCREEN_SHAKE_DURATION_SEC else 0f
        val mag = screenShakePeakMagWorld * intensity * intensity
        val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
        screenShakeOffsetX = cos(angle) * mag
        screenShakeOffsetY = sin(angle) * mag
    }

    private fun processInput() {
        swipeManager.consumeSwipeDirection()?.let { dir ->
            if (gravityManager.setDirection(dir)) {
                session.gravityDirection = dir
                session.swipeCount++
                eventBus.post(GameEvent.GravityChanged(gravityManager.currentDirection, dir))
                audioManager.play(SfxType.SWIPE)
                if (saveManager.hapticsEnabled) haptics.lightPulse()
            }
        }
    }

    private fun stepPhysics(delta: Float) {
        accumulator += delta
        while (accumulator >= GameConstants.FIXED_TIMESTEP) {
            world.step(GameConstants.FIXED_TIMESTEP, GameConstants.VELOCITY_ITERATIONS, GameConstants.POSITION_ITERATIONS)
            accumulator -= GameConstants.FIXED_TIMESTEP
            session.timerSec += GameConstants.FIXED_TIMESTEP
        }
    }

    private fun updateEntities(delta: Float) {
        ball.update(delta)
        for (entity in entities) {
            entity.update(delta)
        }
    }

    private fun restartLevel() {
        world.dispose()
        accumulator = 0f
        clearScreenShake()
        session.state = GameState.PLAYING
        session.timerSec = 0f
        session.swipeCount = 0
        session.lifelinesRemaining = GameSession.MAX_LIFELINES
        eventBus.clear()
        subscribeEvents()
        initWorld()
        Gdx.input.inputProcessor = InputMultiplexer(buttonHandler, swipeManager)
    }

    private fun respawnBall() {
        val spawn = level.ballSpawn
        ball.body.setTransform(spawn.x, spawn.y, 0f)
        ball.body.linearVelocity.setZero()
        ball.body.angularVelocity = 0f
        ball.body.isAwake = true
    }

    private fun advanceLevel() {
        val currentNum = levelId.removePrefix("level_").toIntOrNull() ?: 1
        val nextId = "level_%03d".format(currentNum + 1)
        val nextFile = Gdx.files.internal("levels/$nextId.json")
        if (nextFile.exists()) {
            game.startLevel(nextId, session.lifelinesRemaining)
        } else {
            game.showLevelSelect()
        }
    }

    private fun saveResults() {
        saveManager.setBestTime(levelId, session.timerSec)
        saveManager.setBestSwipes(levelId, session.swipeCount)
        val stars = saveManager.calculateStars(
            levelId, session.timerSec, session.swipeCount,
            level.meta.parTimeSec, level.meta.parSwipeCount
        )
        saveManager.setStars(levelId, stars)
        val currentNum = levelId.removePrefix("level_").toIntOrNull() ?: 1
        if (currentNum >= saveManager.highestUnlockedLevel) {
            saveManager.highestUnlockedLevel = currentNum + 1
        }
    }

    private companion object {
        private const val SCREEN_SHAKE_DURATION_SEC = 0.26f
        /** Peak offset in world units as a fraction of the smaller grid dimension (bump if shake feels too subtle). */
        private const val SCREEN_SHAKE_MAG_FRAC = 0.065f
    }
}
