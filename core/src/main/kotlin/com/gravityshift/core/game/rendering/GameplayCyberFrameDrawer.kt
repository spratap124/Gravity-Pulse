package com.gravityshift.core.game.rendering

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Matrix4
import kotlin.math.min

/**
 * Modular cyberpunk frame from [textures/game_frame_tile_2.png] (1024×996).
 * Straight edges use fractional UV tiling (no stretch); corners are fixed regions.
 */
object GameplayCyberFrameDrawer {

    private const val TEX_W = 1024
    private const val TEX_H = 996
    private const val CORNER_PX = 128
    private const val EDGE_PX = 90

    /** Lifts bottom edge strip slightly so it visually meets corner art (screen px ≈ dp). */
    private const val BOTTOM_EDGE_NUDGE_DP = 1.4f

    private val colorEdgeTint = Color(0.7f, 0.9f, 1f, 1f)
    private val colorCornerTint = Color(0.9f, 0.97f, 1f, 1f)

    private var cachedTexture: Texture? = null
    private var topMid: TextureRegion? = null
    private var botMid: TextureRegion? = null
    private var leftMid: TextureRegion? = null
    private var rightMid: TextureRegion? = null
    private var tlC: TextureRegion? = null
    private var trC: TextureRegion? = null
    private var blC: TextureRegion? = null
    private var brC: TextureRegion? = null

    private fun ensureRegions(texture: Texture) {
        if (cachedTexture === texture && topMid != null) return
        cachedTexture = texture
        val yTop = TEX_H - EDGE_PX
        topMid = TextureRegion(texture, CORNER_PX, yTop, TEX_W - 2 * CORNER_PX, EDGE_PX)
        botMid = TextureRegion(texture, CORNER_PX, 0, TEX_W - 2 * CORNER_PX, EDGE_PX)
        val midH = TEX_H - 2 * CORNER_PX
        leftMid = TextureRegion(texture, 0, CORNER_PX, EDGE_PX, midH)
        rightMid = TextureRegion(texture, TEX_W - EDGE_PX, CORNER_PX, EDGE_PX, midH)
        blC = TextureRegion(texture, 0, 0, CORNER_PX, CORNER_PX)
        brC = TextureRegion(texture, TEX_W - CORNER_PX, 0, CORNER_PX, CORNER_PX)
        tlC = TextureRegion(texture, 0, TEX_H - CORNER_PX, CORNER_PX, CORNER_PX)
        trC = TextureRegion(texture, TEX_W - CORNER_PX, TEX_H - CORNER_PX, CORNER_PX, CORNER_PX)
    }

    fun invalidateRegionCache() {
        cachedTexture = null
        topMid = null
        botMid = null
        leftMid = null
        rightMid = null
        tlC = null
        trC = null
        blC = null
        brC = null
    }

    fun render(
        texture: Texture,
        batch: SpriteBatch,
        screenMatrix: Matrix4,
        rectX: Float,
        rectY: Float,
        rectW: Float,
        rectH: Float,
        density: Float
    ) {
        ensureRegions(texture)
        val tm = topMid!!
        val bm = botMid!!
        val lm = leftMid!!
        val rm = rightMid!!
        val tl = tlC!!
        val tr = trC!!
        val bl = blC!!
        val br = brC!!

        val th = (12.5f * density).coerceIn(10f, 18f)
        val cor = CORNER_PX * (th / EDGE_PX)

        val innerW = (rectW - 2f * cor).coerceAtLeast(0f)
        val innerH = (rectH - 2f * cor).coerceAtLeast(0f)
        if (innerW <= 1f || innerH <= 1f) return

        val bottomStripY = rectY + (BOTTOM_EDGE_NUDGE_DP * density).coerceIn(0.9f, 3.5f)
            .coerceAtMost(th * 0.22f)

        batch.projectionMatrix = screenMatrix
        batch.enableBlending()
        batch.begin()

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        batch.setColor(colorEdgeTint)
        // Spec: top and bottom bands both flipped vertically (neon on outer edge, detail inward).
        drawTiledHorizontal(batch, texture, tm, rectX + cor, rectY + rectH - th, innerW, th, flipVertical = true)
        drawTiledHorizontal(batch, texture, bm, rectX + cor, bottomStripY, innerW, th, flipVertical = true)
        drawTiledVertical(batch, texture, lm, rectX, rectY + cor, th, innerH)
        drawTiledVertical(batch, texture, rm, rectX + rectW - th, rectY + cor, th, innerH)

        batch.setColor(colorCornerTint)
        drawCorner(batch, tl, rectX, rectY + rectH - cor, cor, ROT_CW_90)
        drawCorner(batch, tr, rectX + rectW - cor, rectY + rectH - cor, cor, ROT_CCW_90)
        drawCorner(batch, bl, rectX, rectY, cor, ROT_CCW_90)
        drawCorner(batch, br, rectX + rectW - cor, rectY, cor, ROT_CW_90)

        batch.setColor(Color.WHITE)
        batch.end()
    }

    /** LibGDX: positive degrees = counter-clockwise. */
    private const val ROT_CW_90 = -90f
    private const val ROT_CCW_90 = 90f

    private fun drawCorner(batch: SpriteBatch, region: TextureRegion, x: Float, y: Float, size: Float, rotationDeg: Float) {
        val o = size * 0.5f
        batch.draw(region, x, y, o, o, size, size, 1f, 1f, rotationDeg)
    }

    private fun drawTiledHorizontal(
        batch: SpriteBatch,
        texture: Texture,
        region: TextureRegion,
        x0: Float,
        y0: Float,
        totalW: Float,
        dstH: Float,
        flipVertical: Boolean = false
    ) {
        val u = region.u
        val v = region.v
        val u2 = region.u2
        val v2 = region.v2
        val srcW = region.regionWidth.toFloat()
        val srcH = region.regionHeight.toFloat()
        val tileW = srcW * (dstH / srcH)
        if (tileW <= 0.01f) return
        var ox = 0f
        while (ox < totalW - 1e-4f) {
            val remain = totalW - ox
            val piece = min(tileW, remain)
            val uPiece = u + (piece / tileW) * (u2 - u)
            if (flipVertical) {
                batch.draw(texture, x0 + ox, y0, piece, dstH, u, v2, uPiece, v)
            } else {
                batch.draw(texture, x0 + ox, y0, piece, dstH, u, v, uPiece, v2)
            }
            ox += piece
        }
    }

    private fun drawTiledVertical(
        batch: SpriteBatch,
        texture: Texture,
        region: TextureRegion,
        x0: Float,
        y0: Float,
        dstW: Float,
        totalH: Float
    ) {
        val u = region.u
        val v = region.v
        val u2 = region.u2
        val v2 = region.v2
        val srcW = region.regionWidth.toFloat()
        val srcH = region.regionHeight.toFloat()
        val tileH = srcH * (dstW / srcW)
        if (tileH <= 0.01f) return
        var oy = 0f
        while (oy < totalH - 1e-4f) {
            val remain = totalH - oy
            val piece = min(tileH, remain)
            val vPiece = v + (piece / tileH) * (v2 - v)
            batch.draw(texture, x0, y0 + oy, dstW, piece, u, v, u2, vPiece)
            oy += piece
        }
    }
}
