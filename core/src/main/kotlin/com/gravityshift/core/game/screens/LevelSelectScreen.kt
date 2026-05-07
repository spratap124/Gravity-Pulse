package com.gravityshift.core.game.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.gravityshift.core.GravityShiftGame
import com.gravityshift.core.game.persistence.SaveManager

class LevelSelectScreen(
    private val game: GravityShiftGame,
    private val saveManager: SaveManager,
    private val totalLevels: Int
) : ScreenAdapter() {

    private val batch = SpriteBatch()
    private val shapeRenderer = ShapeRenderer().apply { setAutoShapeType(true) }
    private val titleFont = BitmapFont().apply { data.setScale(3f) }
    private val numFont = BitmapFont().apply { data.setScale(2.5f) }
    private val starFont = BitmapFont().apply { data.setScale(1.5f) }
    private val layout = GlyphLayout()

    private val cellBounds = mutableListOf<Pair<Rectangle, Int>>()
    private val backBounds = Rectangle()

    private var scrollY = 0f
    private var scrollVelocity = 0f
    private var maxScroll = 0f
    private var lastTouchY = 0f
    private var touchStartY = 0f
    private var isDragging = false

    private val inputHandler = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            lastTouchY = screenY.toFloat()
            touchStartY = screenY.toFloat()
            scrollVelocity = 0f
            isDragging = false
            return true
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            val dy = screenY.toFloat() - lastTouchY
            if (!isDragging && kotlin.math.abs(screenY.toFloat() - touchStartY) > 20f) {
                isDragging = true
            }
            if (isDragging) {
                scrollY = (scrollY + dy).coerceIn(0f, maxScroll)
                scrollVelocity = dy
            }
            lastTouchY = screenY.toFloat()
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (!isDragging) {
                handleTap(screenX.toFloat(), screenY.toFloat())
            }
            return true
        }
    }

    private fun handleTap(screenX: Float, screenY: Float) {
        val y = Gdx.graphics.height - screenY
        if (backBounds.contains(screenX, y)) {
            game.showMainMenu()
            return
        }
        val effectiveUnlocked = if (game.debugMode) totalLevels else saveManager.highestUnlockedLevel
        for ((rect, levelNum) in cellBounds) {
            if (rect.contains(screenX, y) && levelNum <= effectiveUnlocked) {
                game.startLevel("level_%03d".format(levelNum))
                return
            }
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = inputHandler
    }

    override fun render(delta: Float) {
        if (!isDragging) {
            scrollVelocity *= 0.92f
            scrollY = (scrollY + scrollVelocity).coerceIn(0f, maxScroll)
            if (kotlin.math.abs(scrollVelocity) < 0.5f) scrollVelocity = 0f
        }

        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        val insets = game.safeInsets
        val safeTop = insets.top
        val safeBottom = insets.bottom
        val safeLeft = insets.left
        val safeRight = insets.right

        val matrix = Matrix4().setToOrtho2D(0f, 0f, w, h)

        Gdx.gl.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        cellBounds.clear()

        val cols = 3
        val margin = 40f
        val contentLeft = margin + safeLeft
        val contentRight = w - margin - safeRight
        val contentWidth = contentRight - contentLeft
        val gap = 16f
        val cellSize = (contentWidth - gap * (cols - 1)) / cols
        val headerHeight = 120f + safeTop
        val gridTop = h - headerHeight - 20f

        val rows = (totalLevels + cols - 1) / cols
        val totalGridHeight = rows * (cellSize + gap)
        val visibleHeight = h - headerHeight - safeBottom - 20f
        maxScroll = (totalGridHeight - visibleHeight).coerceAtLeast(0f)
        scrollY = scrollY.coerceIn(0f, maxScroll)

        val unlocked = if (game.debugMode) totalLevels else saveManager.highestUnlockedLevel

        // Back button
        val backX = contentLeft
        val backY = h - safeTop - 60f
        backBounds.set(backX, backY, 120f, 50f)

        shapeRenderer.projectionMatrix = matrix
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        shapeRenderer.color = Color(0.25f, 0.25f, 0.35f, 0.85f)
        shapeRenderer.rect(backX, backY, 120f, 50f)

        for (i in 1..totalLevels) {
            val col = (i - 1) % cols
            val row = (i - 1) / cols
            val x = contentLeft + col * (cellSize + gap)
            val y = gridTop - row * (cellSize + gap) + scrollY

            if (y + cellSize < safeBottom || y > h - safeTop) continue

            val rect = Rectangle(x, y, cellSize, cellSize)
            cellBounds.add(rect to i)

            val isUnlocked = i <= unlocked
            if (isUnlocked) {
                shapeRenderer.color = Color(0.15f, 0.3f, 0.5f, 1f)
                shapeRenderer.rect(x, y, cellSize, cellSize)
                shapeRenderer.color = Color(0.2f, 0.4f, 0.6f, 1f)
                shapeRenderer.rect(x + 3f, y + 3f, cellSize - 6f, cellSize - 6f)
            } else {
                shapeRenderer.color = Color(0.12f, 0.12f, 0.18f, 0.6f)
                shapeRenderer.rect(x, y, cellSize, cellSize)
            }
        }

        shapeRenderer.end()

        batch.projectionMatrix = matrix
        batch.begin()

        titleFont.color = Color(0.2f, 0.8f, 1f, 1f)
        val title = "Select Level"
        layout.setText(titleFont, title)
        titleFont.draw(batch, title, (w - layout.width) / 2f, h - safeTop - 20f)

        numFont.color = Color.WHITE
        layout.setText(numFont, "< Back")
        numFont.draw(batch, "< Back", backX + 10f, backY + 38f)

        for ((rect, levelNum) in cellBounds) {
            if (rect.y + rect.height < safeBottom || rect.y > h - safeTop) continue

            val isUnlocked = levelNum <= unlocked
            numFont.color = if (isUnlocked) Color.WHITE else Color(0.35f, 0.35f, 0.45f, 0.5f)
            val num = "$levelNum"
            layout.setText(numFont, num)
            numFont.draw(batch, num,
                rect.x + (rect.width - layout.width) / 2f,
                rect.y + rect.height / 2f + layout.height / 2f + 10f)

            if (isUnlocked) {
                val levelId = "level_%03d".format(levelNum)
                val stars = saveManager.getStars(levelId)
                if (stars > 0) {
                    val starText = "\u2605".repeat(stars) + "\u2606".repeat(3 - stars)
                    starFont.color = Color(1f, 0.85f, 0.2f, 1f)
                    layout.setText(starFont, starText)
                    starFont.draw(batch, starText,
                        rect.x + (rect.width - layout.width) / 2f,
                        rect.y + rect.height * 0.25f)
                }
            }
        }

        if (game.debugMode) {
            starFont.color = Color(1f, 0.3f, 0.3f, 0.9f)
            starFont.draw(batch, "DEBUG MODE - All levels unlocked",
                contentLeft, h - safeTop - 80f)
        }

        batch.end()
    }

    override fun hide() {
        Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        titleFont.dispose()
        numFont.dispose()
        starFont.dispose()
    }
}
