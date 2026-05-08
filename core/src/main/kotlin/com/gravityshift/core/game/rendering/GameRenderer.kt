package com.gravityshift.core.game.rendering

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.gravityshift.core.game.entities.BallEntity
import com.gravityshift.core.game.entities.GameEntity
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer(private val camera: OrthographicCamera) {

    private val shapeRenderer = ShapeRenderer().apply { setAutoShapeType(true) }
    private val batch = SpriteBatch()
    private var elapsed = 0f

    private val bgTexture: Texture? = runCatching {
        Texture(Gdx.files.internal("textures/bg_gameplay.png")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
    }.getOrNull()

    private val particles = Array(40) { AmbientParticle() }

    fun begin() {
        val bg = NeonTheme.BG_DARK
        Gdx.gl.glClearColor(bg.r, bg.g, bg.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        camera.update()
    }

    fun renderBackground(worldWidth: Float, worldHeight: Float) {
        elapsed += Gdx.graphics.deltaTime

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // Draw the background texture covering the full arena
        bgTexture?.let { tex ->
            batch.projectionMatrix = camera.combined
            batch.begin()
            batch.draw(tex, 0f, 0f, worldWidth, worldHeight)
            batch.end()
        }

        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        // If no texture loaded, fall back to procedural background
        if (bgTexture == null) {
            renderGradientBackground(worldWidth, worldHeight)
            renderCircuitPattern(worldWidth, worldHeight)
        }

        // Overlay effects on top of the texture
        renderAmbientParticles(worldWidth, worldHeight)
        renderArenaFrame(worldWidth, worldHeight)

        shapeRenderer.end()
    }

    private fun renderGradientBackground(worldWidth: Float, worldHeight: Float) {
        val top = NeonTheme.BG_GRADIENT_TOP
        val bot = NeonTheme.BG_GRADIENT_BOTTOM
        val strips = 20
        val stripH = worldHeight / strips

        for (i in 0 until strips) {
            val t = i.toFloat() / strips
            val r = bot.r + (top.r - bot.r) * t
            val g = bot.g + (top.g - bot.g) * t
            val b = bot.b + (top.b - bot.b) * t
            shapeRenderer.color = Color(r, g, b, 1f)
            shapeRenderer.rect(0f, i * stripH, worldWidth, stripH)
        }
    }

    private fun renderCircuitPattern(worldWidth: Float, worldHeight: Float) {
        val alpha = 0.03f + 0.01f * sin((elapsed * 0.3f).toDouble()).toFloat()
        shapeRenderer.color = Color(0.1f, 0.3f, 0.6f, alpha)

        // Horizontal circuit traces
        val traceSpacing = 8f
        var y = traceSpacing
        while (y < worldHeight) {
            val offset = (sin((y * 0.5f + elapsed * 0.2f).toDouble()).toFloat() * 0.5f + 0.5f)
            val startX = worldWidth * offset * 0.3f
            val endX = startX + worldWidth * 0.4f
            shapeRenderer.rectLine(startX, y, endX.coerceAtMost(worldWidth), y, 0.06f)

            // Node dots along traces
            val nodeX = startX + (endX - startX) * 0.5f
            if (nodeX < worldWidth) {
                shapeRenderer.circle(nodeX, y, 0.12f, 6)
            }
            y += traceSpacing
        }

        // Vertical circuit traces
        var x = traceSpacing
        while (x < worldWidth) {
            val offset = (cos((x * 0.3f + elapsed * 0.15f).toDouble()).toFloat() * 0.5f + 0.5f)
            val startY = worldHeight * offset * 0.2f
            val endY = startY + worldHeight * 0.3f
            shapeRenderer.rectLine(x, startY, x, endY.coerceAtMost(worldHeight), 0.06f)
            x += traceSpacing
        }
    }

    private fun renderNeonGrid(worldWidth: Float, worldHeight: Float) {
        val step = 2f
        val pulse = 0.7f + 0.3f * sin((elapsed * 0.5f).toDouble()).toFloat()

        // Fine grid
        shapeRenderer.color = Color(
            NeonTheme.GRID_PRIMARY.r,
            NeonTheme.GRID_PRIMARY.g,
            NeonTheme.GRID_PRIMARY.b,
            NeonTheme.GRID_PRIMARY.a * pulse * 0.6f
        )

        var x = 0f
        while (x <= worldWidth) {
            shapeRenderer.rectLine(x, 0f, x, worldHeight, 0.03f)
            x += step
        }
        var y = 0f
        while (y <= worldHeight) {
            shapeRenderer.rectLine(0f, y, worldWidth, y, 0.03f)
            y += step
        }

        // Major grid lines (every 8 units)
        shapeRenderer.color = Color(
            NeonTheme.GRID_ACCENT.r,
            NeonTheme.GRID_ACCENT.g,
            NeonTheme.GRID_ACCENT.b,
            NeonTheme.GRID_ACCENT.a * pulse
        )
        x = 0f
        while (x <= worldWidth) {
            shapeRenderer.rectLine(x, 0f, x, worldHeight, 0.07f)
            x += 8f
        }
        y = 0f
        while (y <= worldHeight) {
            shapeRenderer.rectLine(0f, y, worldWidth, y, 0.07f)
            y += 8f
        }
    }

    private fun renderAmbientParticles(worldWidth: Float, worldHeight: Float) {
        val delta = Gdx.graphics.deltaTime
        for (p in particles) {
            p.update(delta, worldWidth, worldHeight)
            val alpha = p.alpha * (0.5f + 0.5f * sin((elapsed * p.flickerSpeed + p.phase).toDouble()).toFloat())
            shapeRenderer.color = Color(p.r, p.g, p.b, alpha)
            shapeRenderer.circle(p.x, p.y, p.size, 6)
        }
    }

    private fun renderArenaFrame(worldWidth: Float, worldHeight: Float) {
        val thickness = 0.35f
        val pulse = 0.6f + 0.4f * sin((elapsed * 1.5f).toDouble()).toFloat()

        // Outer glow
        val glowAlpha = 0.15f * pulse
        shapeRenderer.color = Color(0f, 0.5f, 0.9f, glowAlpha)
        shapeRenderer.rect(-0.8f, -0.8f, worldWidth + 1.6f, 0.8f)
        shapeRenderer.rect(-0.8f, worldHeight, worldWidth + 1.6f, 0.8f)
        shapeRenderer.rect(-0.8f, 0f, 0.8f, worldHeight)
        shapeRenderer.rect(worldWidth, 0f, 0.8f, worldHeight)

        // Neon border frame
        shapeRenderer.color = Color(0f, 0.55f, 0.85f, 0.7f * pulse)
        // Bottom
        shapeRenderer.rect(0f, 0f, worldWidth, thickness)
        // Top
        shapeRenderer.rect(0f, worldHeight - thickness, worldWidth, thickness)
        // Left
        shapeRenderer.rect(0f, 0f, thickness, worldHeight)
        // Right
        shapeRenderer.rect(worldWidth - thickness, 0f, thickness, worldHeight)

        // Corner accents (bright cyan nodes)
        val cornerSize = 1.2f
        shapeRenderer.color = NeonTheme.BALL_CORE
        // Bottom-left
        shapeRenderer.rect(0f, 0f, cornerSize, thickness * 2f)
        shapeRenderer.rect(0f, 0f, thickness * 2f, cornerSize)
        // Bottom-right
        shapeRenderer.rect(worldWidth - cornerSize, 0f, cornerSize, thickness * 2f)
        shapeRenderer.rect(worldWidth - thickness * 2f, 0f, thickness * 2f, cornerSize)
        // Top-left
        shapeRenderer.rect(0f, worldHeight - thickness * 2f, cornerSize, thickness * 2f)
        shapeRenderer.rect(0f, worldHeight - cornerSize, thickness * 2f, cornerSize)
        // Top-right
        shapeRenderer.rect(worldWidth - cornerSize, worldHeight - thickness * 2f, cornerSize, thickness * 2f)
        shapeRenderer.rect(worldWidth - thickness * 2f, worldHeight - cornerSize, thickness * 2f, cornerSize)

        // Animated corner pulse dots
        val dotSize = 0.25f + 0.15f * pulse
        shapeRenderer.color = Color(0.5f, 0.9f, 1f, 0.9f)
        shapeRenderer.circle(0.5f, 0.5f, dotSize, 8)
        shapeRenderer.circle(worldWidth - 0.5f, 0.5f, dotSize, 8)
        shapeRenderer.circle(0.5f, worldHeight - 0.5f, dotSize, 8)
        shapeRenderer.circle(worldWidth - 0.5f, worldHeight - 0.5f, dotSize, 8)
    }

    private fun renderScanlines(worldWidth: Float, worldHeight: Float) {
        val scanAlpha: Float = NeonTheme.SCANLINE_ALPHA
        val spacing: Float = NeonTheme.SCANLINE_SPACING
        shapeRenderer.color = Color(0f, 0f, 0f, scanAlpha)
        val offset = (elapsed * 1.5f) % spacing
        var y = offset
        while (y < worldHeight) {
            shapeRenderer.rect(0f, y, worldWidth, spacing * 0.35f)
            y += spacing
        }
    }

    private fun renderVignette(worldWidth: Float, worldHeight: Float) {
        val vignetteSize = 3f

        // Bottom vignette
        for (i in 0 until 6) {
            val alpha = 0.12f * (1f - i / 6f)
            shapeRenderer.color = Color(0f, 0f, 0f, alpha)
            shapeRenderer.rect(0f, i * vignetteSize / 6f, worldWidth, vignetteSize / 6f)
        }
        // Top vignette
        for (i in 0 until 6) {
            val alpha = 0.12f * (1f - i / 6f)
            shapeRenderer.color = Color(0f, 0f, 0f, alpha)
            shapeRenderer.rect(0f, worldHeight - (i + 1) * vignetteSize / 6f, worldWidth, vignetteSize / 6f)
        }
        // Left vignette
        for (i in 0 until 4) {
            val alpha = 0.08f * (1f - i / 4f)
            shapeRenderer.color = Color(0f, 0f, 0f, alpha)
            shapeRenderer.rect(i * vignetteSize / 4f, 0f, vignetteSize / 4f, worldHeight)
        }
        // Right vignette
        for (i in 0 until 4) {
            val alpha = 0.08f * (1f - i / 4f)
            shapeRenderer.color = Color(0f, 0f, 0f, alpha)
            shapeRenderer.rect(worldWidth - (i + 1) * vignetteSize / 4f, 0f, vignetteSize / 4f, worldHeight)
        }
    }

    fun renderEntities(entities: List<GameEntity>, ball: BallEntity) {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        for (entity in entities) {
            entity.renderShapes(shapeRenderer)
        }
        ball.renderShapes(shapeRenderer)

        shapeRenderer.end()

        batch.projectionMatrix = camera.combined
        batch.enableBlending()
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        batch.begin()
        for (entity in entities) {
            entity.renderSprites(batch)
        }
        batch.end()

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        for (entity in entities) {
            entity.renderShapesForeground(shapeRenderer)
        }
        shapeRenderer.end()

        batch.begin()
        ball.renderSprites(batch)
        batch.end()
    }

    fun dispose() {
        shapeRenderer.dispose()
        batch.dispose()
        bgTexture?.dispose()
    }

    private class AmbientParticle {
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var size = 0f
        var alpha = 0f
        var r = 0f
        var g = 0f
        var b = 0f
        var phase = 0f
        var flickerSpeed = 0f

        init {
            randomize(36f, 64f)
        }

        fun randomize(worldW: Float, worldH: Float) {
            x = Math.random().toFloat() * worldW
            y = Math.random().toFloat() * worldH
            vx = (Math.random().toFloat() - 0.5f) * 0.4f
            vy = (Math.random().toFloat() - 0.5f) * 0.3f + 0.1f
            size = 0.06f + Math.random().toFloat() * 0.12f
            alpha = 0.15f + Math.random().toFloat() * 0.25f
            phase = Math.random().toFloat() * 6.28f
            flickerSpeed = 1.5f + Math.random().toFloat() * 3f

            // Color: mostly cyan/blue with occasional warm
            val colorChoice = Math.random().toFloat()
            if (colorChoice < 0.6f) {
                r = 0.1f + Math.random().toFloat() * 0.2f
                g = 0.5f + Math.random().toFloat() * 0.3f
                b = 0.8f + Math.random().toFloat() * 0.2f
            } else if (colorChoice < 0.85f) {
                r = 0.4f + Math.random().toFloat() * 0.3f
                g = 0.2f + Math.random().toFloat() * 0.2f
                b = 0.8f + Math.random().toFloat() * 0.2f
            } else {
                r = 0.8f + Math.random().toFloat() * 0.2f
                g = 0.4f + Math.random().toFloat() * 0.3f
                b = 0.1f
            }
        }

        fun update(delta: Float, worldW: Float, worldH: Float) {
            x += vx * delta
            y += vy * delta

            if (x < -1f || x > worldW + 1f || y < -1f || y > worldH + 1f) {
                randomize(worldW, worldH)
                if (Math.random() < 0.5) {
                    y = -0.5f
                } else {
                    x = Math.random().toFloat() * worldW
                    y = Math.random().toFloat() * worldH
                }
            }
        }
    }
}
