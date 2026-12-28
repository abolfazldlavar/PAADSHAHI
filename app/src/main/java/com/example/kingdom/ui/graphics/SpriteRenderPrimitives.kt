package com.example.kingdom.ui.graphics

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.kingdom.core.Faction
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-resolution anti-aliased rendering primitives for realistic, cinematic
 * isometric terrain, masonry castles, timber workshops, tiled roofs, and glowing windows.
 * Uses directional northwest sunlight (bright left faces, cool shadowed right faces).
 */
internal object SpriteRenderPrimitives {

    fun fillPaint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun strokePaint(width: Float = 0.7f, color: Int = 0x9920160E.toInt()): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            this.color = color
        }

    fun adjustColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val a = (Color.alpha(c1) * (1f - t) + Color.alpha(c2) * t).toInt()
        val r = (Color.red(c1) * (1f - t) + Color.red(c2) * t).toInt()
        val g = (Color.green(c1) * (1f - t) + Color.green(c2) * t).toInt()
        val b = (Color.blue(c1) * (1f - t) + Color.blue(c2) * t).toInt()
        return Color.argb(a, r, g, b)
    }

    fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun makePath(pts: FloatArray): Path = Path().apply {
        moveTo(pts[0], pts[1])
        var i = 2
        while (i < pts.size) {
            lineTo(pts[i], pts[i + 1])
            i += 2
        }
        close()
    }

    fun fillPolyGrad(
        c: Canvas,
        pts: FloatArray,
        topColor: Int,
        bottomColor: Int,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        outlineColor: Int? = null,
        outlineWidth: Float = 0.55f,
    ) {
        val path = makePath(pts)
        val p = fillPaint()
        p.shader = LinearGradient(x0, y0, x1, y1, topColor, bottomColor, Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        if (outlineColor != null) {
            c.drawPath(path, strokePaint(outlineWidth, outlineColor))
        }
    }

    fun drawGroundShadow(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Int = 92) {
        val p = fillPaint()
        // Slightly offset southeast to match northwest sunlight
        val scx = cx + rx * 0.14f
        val scy = cy + ry * 0.12f
        p.shader = RadialGradient(
            scx, scy, rx.coerceAtLeast(1f),
            intArrayOf(Color.argb(alpha, 12, 10, 6), Color.argb((alpha * 0.55f).toInt(), 12, 10, 6), Color.TRANSPARENT),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.save()
        c.translate(scx, scy)
        c.scale(1f, (ry / rx).coerceAtLeast(0.25f))
        c.drawCircle(0f, 0f, rx, p)
        c.restore()
    }

    /**
     * Composites a seamless photorealistic [BitmapShader] over a clipped polygon using
     * translucent multiply/normal blending so directional lighting and base tint are preserved.
     */
    fun overlayTexture(c: Canvas, path: Path, shader: BitmapShader?, alpha: Int = 118, multiply: Boolean = false) {
        if (shader == null) return
        c.save()
        c.clipPath(path)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
            this.alpha = alpha.coerceIn(0, 255)
            if (multiply) xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        }
        c.drawPath(path, p)
        c.restore()
    }

    fun drawIsoDiamondShaded(
        c: Canvas, cx: Float, cy: Float, hw: Float, hh: Float,
        topColor: Int, leftSide: Int, rightSide: Int, depth: Float = 8f,
        topTexture: BitmapShader? = null,
        sideTexture: BitmapShader? = null,
        topTexAlpha: Int = 128,
    ) {
        val leftPts = floatArrayOf(cx - hw, cy, cx, cy + hh, cx, cy + hh + depth, cx - hw, cy + depth)
        val rightPts = floatArrayOf(cx + hw, cy, cx, cy + hh, cx, cy + hh + depth, cx + hw, cy + depth)
        val topPts = floatArrayOf(cx, cy - hh, cx + hw, cy, cx, cy + hh, cx - hw, cy)
        val lPath = makePath(leftPts)
        val rPath = makePath(rightPts)
        val tPath = makePath(topPts)

        // Left face
        fillPolyGrad(
            c, leftPts,
            adjustColor(leftSide, 1.08f), adjustColor(leftSide, 0.78f),
            cx - hw, cy, cx, cy + hh + depth,
        )
        overlayTexture(c, lPath, sideTexture ?: SurfaceTextures.soilShader(skewY = 0.45f), 115, multiply = true)
        // Right face (cooler shadow)
        fillPolyGrad(
            c, rightPts,
            adjustColor(rightSide, 1.04f), adjustColor(rightSide, 0.72f),
            cx, cy + hh, cx + hw, cy + depth,
        )
        overlayTexture(c, rPath, sideTexture ?: SurfaceTextures.soilShader(skewY = -0.45f), 125, multiply = true)
        // Top diamond with sunlit NW -> SE gradient
        fillPolyGrad(
            c, topPts,
            adjustColor(topColor, 1.13f), adjustColor(topColor, 0.90f),
            cx - hw * 0.7f, cy - hh * 0.7f, cx + hw * 0.7f, cy + hh * 0.7f,
        )
        if (topTexture != null) {
            overlayTexture(c, tPath, topTexture, topTexAlpha, multiply = false)
            // Soft directional sun glaze to keep consistent NW illumination over photo texture
            val sun = fillPaint()
            sun.shader = LinearGradient(
                cx - hw * 0.75f, cy - hh * 0.75f, cx + hw * 0.75f, cy + hh * 0.75f,
                intArrayOf(Color.argb(46, 255, 245, 210), Color.TRANSPARENT, Color.argb(42, 18, 22, 32)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
            )
            c.drawPath(tPath, sun)
        }
        // Subtle sunlit NW ridge highlight + delicate edge bevel
        c.drawLine(cx - hw, cy, cx, cy - hh, strokePaint(0.55f, withAlpha(adjustColor(topColor, 1.32f), 96)))
        c.drawLine(cx - hw, cy, cx, cy + hh, strokePaint(0.45f, Color.argb(58, 24, 18, 12)))
    }

    /**
     * Realistic shaded isometric box with masonry or timber texture overlay,
     * ambient occlusion along base, and crisp architectural edge outlines.
     */
    fun drawIsoBoxDetailed(
        c: Canvas, cx: Float, baseY: Float, hw: Float, hh: Float, height: Float,
        topColor: Int, leftColor: Int, rightColor: Int,
        texturedStone: Boolean = false,
        texturedWood: Boolean = false,
        seed: Int = 1,
    ) {
        val leftPts = floatArrayOf(
            cx - hw, baseY, cx, baseY + hh, cx, baseY + hh - height, cx - hw, baseY - height,
        )
        val rightPts = floatArrayOf(
            cx + hw, baseY, cx, baseY + hh, cx, baseY + hh - height, cx + hw, baseY - height,
        )
        val topPts = floatArrayOf(
            cx, baseY - hh - height, cx + hw, baseY - height, cx, baseY + hh - height, cx - hw, baseY - height,
        )

        val lPath = makePath(leftPts)
        val rPath = makePath(rightPts)
        val tPath = makePath(topPts)

        val p = fillPaint()
        // Left sunlit wall gradient
        p.shader = LinearGradient(
            cx - hw, baseY - height, cx, baseY + hh,
            adjustColor(leftColor, 1.14f), adjustColor(leftColor, 0.78f), Shader.TileMode.CLAMP,
        )
        c.drawPath(lPath, p)

        // Right shadowed wall gradient (subtle cool blue-brown ambient shadow)
        val coolRightTop = blendColors(rightColor, 0xFF3E4859.toInt(), 0.14f)
        val coolRightBot = blendColors(adjustColor(rightColor, 0.72f), 0xFF232833.toInt(), 0.22f)
        p.shader = LinearGradient(
            cx, baseY + hh - height, cx + hw, baseY,
            coolRightTop, coolRightBot, Shader.TileMode.CLAMP,
        )
        c.drawPath(rPath, p)

        // Texture details clipped inside each wall face (photorealistic BitmapShader + subtle mortar/timber seams)
        if (texturedStone || texturedWood) {
            val rng = Random(seed * 97 + height.toInt())
            // Left face texture
            if (texturedStone) {
                overlayTexture(c, lPath, SurfaceTextures.stoneShader(scale = 0.056f, skewY = 0.5f, seed = seed), alpha = 152, multiply = true)
            }
            if (texturedWood) {
                overlayTexture(c, lPath, SurfaceTextures.woodShader(scale = 0.058f, skewY = 0.5f, seed = seed), alpha = 165, multiply = true)
            }
            c.save()
            c.clipPath(lPath)
            if (texturedStone) drawMasonryOverlay(c, cx - hw, baseY - height, hw, hh + height, true, leftColor, rng)
            if (texturedWood) drawTimberOverlay(c, cx - hw, baseY - height, hw, hh + height, true, leftColor)
            // Base ambient occlusion + subtle eave shadow strip
            p.shader = LinearGradient(
                cx - hw, baseY - 2.5f, cx - hw, baseY + hh,
                Color.TRANSPARENT, Color.argb(102, 16, 12, 8), Shader.TileMode.CLAMP,
            )
            c.drawPath(lPath, p)
            p.shader = LinearGradient(
                cx - hw, baseY - height, cx - hw, baseY - height + 4.5f,
                Color.argb(72, 18, 12, 8), Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
            c.drawPath(lPath, p)
            c.restore()

            // Right face texture
            if (texturedStone) {
                overlayTexture(c, rPath, SurfaceTextures.stoneShader(scale = 0.056f, skewY = -0.5f, seed = seed + 3), alpha = 165, multiply = true)
            }
            if (texturedWood) {
                overlayTexture(c, rPath, SurfaceTextures.woodShader(scale = 0.058f, skewY = -0.5f, seed = seed + 3), alpha = 175, multiply = true)
            }
            c.save()
            c.clipPath(rPath)
            if (texturedStone) drawMasonryOverlay(c, cx, baseY - height, hw, hh + height, false, rightColor, rng)
            if (texturedWood) drawTimberOverlay(c, cx, baseY - height, hw, hh + height, false, rightColor)
            p.shader = LinearGradient(
                cx, baseY - 2.5f, cx, baseY + hh,
                Color.TRANSPARENT, Color.argb(115, 10, 10, 16), Shader.TileMode.CLAMP,
            )
            c.drawPath(rPath, p)
            p.shader = LinearGradient(
                cx, baseY - height, cx, baseY - height + 4.8f,
                Color.argb(85, 12, 10, 14), Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
            c.drawPath(rPath, p)
            c.restore()

            // Carved stone corner quoins along center front vertical edge on tall masonry buildings
            if (texturedStone && height >= 14f) {
                val qCount = (height / 5.2f).toInt().coerceIn(2, 9)
                val qPaint = fillPaint()
                for (q in 0 until qCount) {
                    val qy = baseY + hh - (q + 1) * 4.8f
                    val qw = if (q % 2 == 0) 2.4f else 1.4f
                    qPaint.color = withAlpha(adjustColor(leftColor, 1.24f), 110)
                    c.drawRect(cx - qw, qy, cx, qy + 3.8f, qPaint)
                    qPaint.color = withAlpha(adjustColor(rightColor, 0.72f), 90)
                    c.drawRect(cx, qy, cx + (if (q % 2 == 0) 1.3f else 2.2f), qy + 3.8f, qPaint)
                }
            }
        }

        // Top face sunlit gradient + subtle real surface grain
        p.shader = LinearGradient(
            cx - hw * 0.6f, baseY - hh - height, cx + hw * 0.6f, baseY + hh - height,
            adjustColor(topColor, 1.15f), adjustColor(topColor, 0.88f), Shader.TileMode.CLAMP,
        )
        c.drawPath(tPath, p)
        if (texturedStone) {
            overlayTexture(c, tPath, SurfaceTextures.stoneShader(scale = 0.07f, seed = seed + 7), alpha = 105, multiply = true)
        } else if (texturedWood) {
            overlayTexture(c, tPath, SurfaceTextures.woodShader(scale = 0.07f, seed = seed + 7), alpha = 115, multiply = true)
        }

        // Fine ink edge outlines + crisp ridge highlight
        val edgeStroke = strokePaint(0.48f, 0x88241911.toInt())
        c.drawPath(lPath, edgeStroke)
        c.drawPath(rPath, edgeStroke)
        c.drawPath(tPath, edgeStroke)
        c.drawLine(cx - hw, baseY - height, cx, baseY + hh - height, strokePaint(0.72f, 0x88FFF4DC.toInt()))
        c.drawLine(cx - hw, baseY - height, cx, baseY - hh - height, strokePaint(0.58f, 0x77FFF4DC))
    }

    private fun drawMasonryOverlay(
        c: Canvas, leftX: Float, topY: Float, w: Float, h: Float,
        slopeDownRight: Boolean, baseColor: Int, rng: Random,
    ) {
        val mortar = strokePaint(0.42f, withAlpha(adjustColor(baseColor, 0.48f), 115))
        val blockP = fillPaint()
        val slope = if (slopeDownRight) 0.5f else -0.5f
        val rowStep = 4.2f
        val rows = (h / rowStep).toInt().coerceIn(2, 16)
        for (r in 0..rows) {
            val ry = topY + r * rowStep
            val dx = w
            val yStart = if (slopeDownRight) ry else ry + w * 0.5f
            val yEnd = yStart + dx * slope
            c.drawLine(leftX, yStart, leftX + dx, yEnd, mortar)
            val cols = (w / 5.5f).toInt().coerceAtLeast(2)
            val offset = if (r % 2 == 0) 0f else 2.6f
            for (k in 0..cols) {
                val bx = leftX + k * 5.5f + offset
                val by = yStart + (bx - leftX) * slope
                c.drawLine(bx, by, bx, by + rowStep, mortar)
                if (rng.nextInt(4) == 0) {
                    val tone = if (rng.nextBoolean()) 1.12f else 0.86f
                    blockP.color = withAlpha(adjustColor(baseColor, tone), 75)
                    val bp = makePath(floatArrayOf(bx, by, bx + 5.2f, by + 5.2f * slope, bx + 5.2f, by + 5.2f * slope + rowStep, bx, by + rowStep))
                    c.drawPath(bp, blockP)
                }
            }
        }
    }

    private fun drawTimberOverlay(
        c: Canvas, leftX: Float, topY: Float, w: Float, h: Float,
        slopeDownRight: Boolean, baseColor: Int,
    ) {
        val seam = strokePaint(0.45f, withAlpha(adjustColor(baseColor, 0.45f), 125))
        val slope = if (slopeDownRight) 0.5f else -0.5f
        var x = leftX + 3.2f
        while (x < leftX + w) {
            c.drawLine(x, topY - 4f, x, topY + h + 8f, seam)
            x += 3.2f
        }
        // Horizontal structural timber cross-beams
        for (frac in floatArrayOf(0.28f, 0.72f)) {
            val y0 = (if (slopeDownRight) topY else topY + w * 0.5f) + h * frac * 0.65f
            c.drawLine(leftX, y0, leftX + w, y0 + w * slope, strokePaint(1.1f, adjustColor(baseColor, 0.58f)))
        }
    }

    /**
     * Pitched isometric tiled/shingled roof with ridge beam, eaves shadow & sunlit slope.
     */
    fun drawPitchedRoof(
        c: Canvas, cx: Float, eaveY: Float, hw: Float, hh: Float,
        peakHeight: Float, roofColor: Int, shingleLines: Int = 5,
    ) {
        val peakX = cx
        val peakY = eaveY - peakHeight
        val leftSlope = floatArrayOf(cx - hw, eaveY, cx, eaveY + hh, peakX, peakY)
        val rightSlope = floatArrayOf(cx + hw, eaveY, cx, eaveY + hh, peakX, peakY)
        val backLeft = floatArrayOf(cx - hw, eaveY, cx, eaveY - hh, peakX, peakY)
        val backRight = floatArrayOf(cx + hw, eaveY, cx, eaveY - hh, peakX, peakY)

        // Back slopes (subtle edge depth)
        fillPolyGrad(c, backLeft, adjustColor(roofColor, 0.88f), adjustColor(roofColor, 0.70f), cx - hw, peakY, cx, eaveY)
        fillPolyGrad(c, backRight, adjustColor(roofColor, 0.72f), adjustColor(roofColor, 0.54f), cx, peakY, cx + hw, eaveY)

        // Front left sunlit slope
        val lp = makePath(leftSlope)
        fillPolyGrad(
            c, leftSlope,
            adjustColor(roofColor, 1.24f), adjustColor(roofColor, 0.90f),
            peakX - 4f, peakY, cx - hw * 0.4f, eaveY + hh * 0.5f,
            0x88241810.toInt(), 0.55f,
        )
        // Front right shadowed slope
        val rp = makePath(rightSlope)
        fillPolyGrad(
            c, rightSlope,
            adjustColor(roofColor, 0.82f), blendColors(adjustColor(roofColor, 0.54f), 0xFF282838.toInt(), 0.2f),
            peakX, peakY, cx + hw * 0.6f, eaveY + hh * 0.5f,
            0x88241810.toInt(), 0.55f,
        )

        // Real photorealistic terracotta roof shingle texture composited on slopes
        overlayTexture(c, lp, SurfaceTextures.roofShader(scale = 0.055f, skewY = 0.35f), alpha = 148, multiply = true)
        overlayTexture(c, rp, SurfaceTextures.roofShader(scale = 0.055f, skewY = -0.35f), alpha = 165, multiply = true)

        // Shingle course lines + dark eave lip shadow
        val sp = strokePaint(0.36f, withAlpha(adjustColor(roofColor, 0.42f), 96))
        c.save(); c.clipPath(lp)
        for (i in 1..shingleLines) {
            val t = i / (shingleLines + 1f)
            val y1 = peakY + (eaveY - peakY) * t
            val y2 = peakY + (eaveY + hh - peakY) * t
            c.drawLine(peakX - hw * t, y1, peakX, y2, sp)
        }
        c.restore()
        c.save(); c.clipPath(rp)
        for (i in 1..shingleLines) {
            val t = i / (shingleLines + 1f)
            val y1 = peakY + (eaveY + hh - peakY) * t
            val y2 = peakY + (eaveY - peakY) * t
            c.drawLine(peakX, y1, peakX + hw * t, y2, sp)
        }
        c.restore()

        // Cast shadow under eave rim
        c.drawLine(cx - hw, eaveY + 0.5f, cx, eaveY + hh + 0.5f, strokePaint(1.1f, 0x661C120C))
        c.drawLine(cx, eaveY + hh + 0.5f, cx + hw, eaveY + 0.5f, strokePaint(1.2f, 0x7716100C))

        // Crisp highlighted ridge cap beam
        c.drawLine(peakX, peakY, cx, eaveY + hh, strokePaint(1.25f, adjustColor(roofColor, 1.42f)))
        c.drawLine(peakX - hw * 0.96f, eaveY - 0.2f, peakX, peakY, strokePaint(0.65f, 0x66FFF4DC))
    }

    /**
     * Realistic arched wooden/iron doorway recessed into masonry.
     */
    fun drawArchedDoor(
        c: Canvas, cx: Float, bottomY: Float, w: Float, h: Float,
        portcullis: Boolean = false,
    ) {
        val hw = w * 0.5f
        // Stone arch trim
        val archOuter = RectF(cx - hw - 1.2f, bottomY - h - 1.2f, cx + hw + 1.2f, bottomY)
        val p = fillPaint()
        p.color = 0xFF5A5248.toInt()
        c.drawRoundRect(archOuter, hw + 1f, hw + 1f, p)
        c.drawRect(cx - hw - 1.2f, bottomY - h * 0.55f, cx + hw + 1.2f, bottomY, p)

        // Deep dark recessed doorway
        val doorPath = Path().apply {
            moveTo(cx - hw, bottomY)
            lineTo(cx - hw, bottomY - h * 0.55f)
            arcTo(RectF(cx - hw, bottomY - h, cx + hw, bottomY - h + w), 180f, 180f, false)
            lineTo(cx + hw, bottomY)
            close()
        }
        p.shader = LinearGradient(cx, bottomY - h, cx, bottomY, 0xFF140E0A.toInt(), 0xFF2B1C13.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(doorPath, p)
        if (portcullis) {
            val iron = strokePaint(0.65f, 0xFF7B828C.toInt())
            for (fx in listOf(-0.55f, -0.18f, 0.18f, 0.55f)) {
                c.drawLine(cx + hw * fx, bottomY - h * 0.9f, cx + hw * fx, bottomY - 1f, iron)
            }
            for (fy in listOf(0.28f, 0.55f, 0.8f)) {
                c.drawLine(cx - hw, bottomY - h * fy, cx + hw, bottomY - h * fy, iron)
            }
        }
    }

    /**
     * Warm amber glowing medieval leaded window or arrow slit.
     */
    fun drawGlowWindow(c: Canvas, cx: Float, cy: Float, w: Float, h: Float, warm: Boolean = true) {
        val p = fillPaint()
        val rect = RectF(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
        if (warm) {
            p.shader = RadialGradient(
                cx, cy, w.coerceAtLeast(h) * 1.4f,
                intArrayOf(0x66FFBE42, Color.TRANSPARENT),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
            )
            c.drawCircle(cx, cy, w.coerceAtLeast(h) * 1.4f, p)
            p.shader = LinearGradient(cx, rect.top, cx, rect.bottom, 0xFFFFE58F.toInt(), 0xFFD9872A.toInt(), Shader.TileMode.CLAMP)
        } else {
            p.shader = null
            p.color = 0xFF1F1814.toInt()
        }
        c.drawRoundRect(rect, 0.9f, 0.9f, p)
        c.drawRoundRect(rect, 0.9f, 0.9f, strokePaint(0.45f, 0xAA241A12.toInt()))
        if (warm) {
            c.drawLine(cx, rect.top, cx, rect.bottom, strokePaint(0.35f, 0x99382414.toInt()))
            c.drawLine(rect.left, cy, rect.right, cy, strokePaint(0.35f, 0x99382414.toInt()))
        }
    }

    fun drawCylinderTower(
        c: Canvas, cx: Float, baseY: Float, radius: Float, height: Float,
        stoneLight: Int, stoneMid: Int, stoneDark: Int,
    ) {
        val ry = radius * 0.48f
        val body = Path().apply {
            moveTo(cx - radius, baseY)
            arcTo(RectF(cx - radius, baseY - ry, cx + radius, baseY + ry), 180f, -180f, false)
            lineTo(cx + radius, baseY - height)
            arcTo(RectF(cx - radius, baseY - height - ry, cx + radius, baseY - height + ry), 0f, -180f, false)
            close()
        }
        val p = fillPaint()
        p.shader = LinearGradient(
            cx - radius, baseY - height * 0.5f, cx + radius, baseY - height * 0.5f,
            intArrayOf(adjustColor(stoneMid, 0.92f), stoneLight, stoneMid, adjustColor(stoneDark, 0.85f)),
            floatArrayOf(0f, 0.28f, 0.65f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawPath(body, p)
        // Real weathered ashlar masonry texture wrapped around cylinder tower
        overlayTexture(c, body, SurfaceTextures.stoneShader(scale = 0.056f, seed = (cx + height).toInt()), alpha = 158, multiply = true)
        c.save()
        c.clipPath(body)
        val mortar = strokePaint(0.36f, withAlpha(stoneDark, 88))
        var y = baseY - height + 4.5f
        while (y < baseY) {
            c.drawArc(RectF(cx - radius, y - ry * 0.85f, cx + radius, y + ry * 0.85f), 0f, 180f, false, mortar)
            y += 5f
        }
        // Subtle base AO shadow
        p.shader = LinearGradient(cx, baseY - 4f, cx, baseY + ry, Color.TRANSPARENT, Color.argb(105, 14, 10, 8), Shader.TileMode.CLAMP)
        c.drawPath(body, p)
        c.restore()
        c.drawPath(body, strokePaint(0.52f, 0x88241911.toInt()))

        // Top deck
        val topRect = RectF(cx - radius, baseY - height - ry, cx + radius, baseY - height + ry)
        p.shader = LinearGradient(cx - radius, topRect.top, cx + radius, topRect.bottom, adjustColor(stoneLight, 1.12f), stoneMid, Shader.TileMode.CLAMP)
        c.drawOval(topRect, p)
        val topPath = Path().apply { addOval(topRect, Path.Direction.CW) }
        overlayTexture(c, topPath, SurfaceTextures.stoneShader(scale = 0.068f, seed = cx.toInt() + 19), alpha = 110, multiply = true)
        c.drawOval(topRect, strokePaint(0.55f, 0x88241911.toInt()))

        // Crenellations around rim
        for (deg in listOf(20, 65, 115, 160, 210, 270, 330)) {
            val rad = deg * PI / 180.0
            val mx = cx + cos(rad).toFloat() * (radius - 1.5f)
            val my = baseY - height + sin(rad).toFloat() * (ry - 0.6f)
            drawIsoBoxDetailed(c, mx, my, 2.3f, 1.2f, 3.6f, stoneLight, stoneMid, stoneDark)
        }
    }

    fun drawBattlementsDetailed(c: Canvas, cx: Float, topY: Float, hw: Float, hh: Float, light: Int, mid: Int, dark: Int) {
        val count = 3
        for (i in 0..count) {
            val t = i / count.toFloat()
            val x1 = cx - hw + hw * t
            val y1 = topY + hh * t
            drawIsoBoxDetailed(c, x1, y1, 2.3f, 1.2f, 3.4f, light, mid, dark)
            val x2 = cx + hw * t
            val y2 = topY + hh - hh * t
            drawIsoBoxDetailed(c, x2, y2, 2.3f, 1.2f, 3.4f, light, mid, dark)
        }
        drawIsoBoxDetailed(c, cx, topY - hh, 2.4f, 1.2f, 3.4f, light, mid, dark)
    }

    /**
     * Flowing heraldic cloth banner with wooden pole, gold finial, and shaded folds.
     */
    fun drawBannerDetailed(c: Canvas, x: Float, y: Float, faction: Faction) {
        val cloth = when (faction) {
            Faction.PLAYER -> 0xFFC23026.toInt()
            Faction.ENEMY -> 0xFF332138.toInt()
            Faction.NEUTRAL -> 0xFFD9A629.toInt()
        }
        val trim = when (faction) {
            Faction.PLAYER -> 0xFFF7D45E.toInt()
            Faction.ENEMY -> 0xFFCC2F3F.toInt()
            Faction.NEUTRAL -> 0xFFFFF2CC.toInt()
        }
        val pole = strokePaint(1.1f, 0xFF47311E.toInt())
        c.drawLine(x, y, x, y - 16f, pole)
        val p = fillPaint()
        p.color = 0xFFF2C94C.toInt()
        c.drawCircle(x, y - 16.5f, 1.25f, p)

        // Wavy pennant path
        val flag = Path().apply {
            moveTo(x + 0.4f, y - 16f)
            cubicTo(x + 4.5f, y - 17.4f, x + 7.5f, y - 14.4f, x + 12.2f, y - 15.2f)
            lineTo(x + 9.4f, y - 12.4f)
            lineTo(x + 12.2f, y - 9.8f)
            cubicTo(x + 7.5f, y - 9.2f, x + 4.5f, y - 11.4f, x + 0.4f, y - 10.2f)
            close()
        }
        p.shader = LinearGradient(x, y - 16f, x + 12f, y - 10f, adjustColor(cloth, 1.25f), adjustColor(cloth, 0.72f), Shader.TileMode.CLAMP)
        c.drawPath(flag, p)
        c.drawPath(flag, strokePaint(0.45f, 0xAA1F130D.toInt()))
        p.shader = null
        p.color = trim
        c.drawCircle(x + 4.2f, y - 13f, 1.4f, p)
    }

    /**
     * Multi-layered painterly pine tree with dappled shadows and sunlit tips.
     */
    fun drawPineTreeDetailed(c: Canvas, cx: Float, baseY: Float, s: Float) {
        drawGroundShadow(c, cx + 1.5f * s, baseY + 1f * s, 9.5f * s, 4.2f * s, 85)
        val p = fillPaint()
        p.shader = LinearGradient(cx - 2f * s, baseY, cx + 2f * s, baseY, 0xFF704728.toInt(), 0xFF3E2614.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(cx - 1.8f * s, baseY - 6.5f * s, cx + 1.8f * s, baseY + 1.5f * s, p)

        for (tier in 0..3) {
            val ty = baseY - (6.5f + tier * 5.2f) * s
            val tw = (11.5f - tier * 2.1f) * s
            val th = (8.8f - tier * 0.7f) * s
            val lPts = floatArrayOf(cx - tw, ty + 3.8f * s, cx, ty - th, cx, ty + 5.8f * s)
            val rPts = floatArrayOf(cx + tw, ty + 3.8f * s, cx, ty - th, cx, ty + 5.8f * s)
            // Left sunlit bough
            fillPolyGrad(
                c, lPts,
                0xFF3D7F38.toInt(), 0xFF235224.toInt(),
                cx - tw * 0.6f, ty - th * 0.6f, cx, ty + 5f * s,
            )
            overlayTexture(c, makePath(lPts), SurfaceTextures.grassShader(scale = 0.2f, variant = tier), alpha = 105, multiply = true)
            // Right shadowed bough
            fillPolyGrad(
                c, rPts,
                0xFF245724.toInt(), 0xFF133016.toInt(),
                cx, ty - th * 0.6f, cx + tw, ty + 4f * s,
            )
            overlayTexture(c, makePath(rPts), SurfaceTextures.grassShader(scale = 0.2f, variant = tier + 3), alpha = 115, multiply = true)
            // Delicate sunlit needle rim
            c.drawLine(cx - tw * 0.9f, ty + 3.2f * s, cx, ty - th + 0.5f * s, strokePaint(0.65f * s, 0x6684C96E))
        }
    }

    /**
     * Multi-cluster broadleaf tree (oak, autumn amber, birch, apple) with organic shaded canopy.
     */
    fun drawRoundTreeDetailed(
        c: Canvas, cx: Float, baseY: Float,
        canopyMid: Int, canopyLight: Int, trunk: Int, s: Float,
        fruitsColor: Int? = null,
    ) {
        drawGroundShadow(c, cx + 1.8f * s, baseY + 1.2f * s, 10.5f * s, 4.8f * s, 88)
        val p = fillPaint()
        // Sculpted trunk with root flare & subtle bark texture
        val trunkPath = Path().apply {
            moveTo(cx - 2.6f * s, baseY + 1.5f * s)
            cubicTo(cx - 1.6f * s, baseY - 4f * s, cx - 1.8f * s, baseY - 9f * s, cx - 1.5f * s, baseY - 12f * s)
            lineTo(cx + 1.5f * s, baseY - 12f * s)
            cubicTo(cx + 1.8f * s, baseY - 9f * s, cx + 1.6f * s, baseY - 4f * s, cx + 2.6f * s, baseY + 1.5f * s)
            close()
        }
        p.shader = LinearGradient(cx - 2.5f * s, baseY, cx + 2.5f * s, baseY, adjustColor(trunk, 1.15f), adjustColor(trunk, 0.65f), Shader.TileMode.CLAMP)
        c.drawPath(trunkPath, p)
        overlayTexture(c, trunkPath, SurfaceTextures.woodShader(scale = 0.08f, seed = cx.toInt()), alpha = 100, multiply = true)

        // Layered organic foliage puffs (dark back -> mid -> sunlit top-left) with leaf micro-texture
        val darkLeaf = adjustColor(canopyMid, 0.62f)
        val puffs = listOf(
            Triple(3.5f, -15f, 7.6f) to darkLeaf,
            Triple(-4.8f, -14.5f, 6.8f) to adjustColor(canopyMid, 0.85f),
            Triple(0f, -17.5f, 8.2f) to canopyMid,
            Triple(-3.4f, -20.5f, 5.8f) to canopyLight,
            Triple(2.2f, -21.2f, 4.6f) to adjustColor(canopyLight, 0.92f),
        )
        for ((idx, pair) in puffs.withIndex()) {
            val (geom, col) = pair
            val px = cx + geom.first * s
            val py = baseY + geom.second * s
            val pr = geom.third * s
            p.shader = RadialGradient(
                px - pr * 0.3f, py - pr * 0.35f, pr * 1.1f,
                intArrayOf(adjustColor(col, 1.18f), col, adjustColor(col, 0.72f)),
                floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
            )
            c.drawCircle(px, py, pr, p)
            val puffPath = Path().apply { addCircle(px, py, pr, Path.Direction.CW) }
            overlayTexture(c, puffPath, SurfaceTextures.grassShader(scale = 0.24f, variant = idx + cx.toInt()), alpha = 95, multiply = true)
        }
        if (fruitsColor != null) {
            p.shader = null
            for (pt in listOf(-4.5f to -16f, 2.5f to -18f, -0.5f to -13f, 5f to -14f)) {
                p.color = fruitsColor
                c.drawCircle(cx + pt.first * s, baseY + pt.second * s, 1.45f * s, p)
                p.color = 0xAAFFFFFF.toInt()
                c.drawCircle(cx + pt.first * s - 0.4f * s, baseY + pt.second * s - 0.4f * s, 0.45f * s, p)
            }
        }
    }

    /**
     * Sculpted faceted boulder with granite texture grain, highlight planes & crevices.
     */
    fun drawRockDetailed(c: Canvas, cx: Float, cy: Float, mid: Int, dark: Int, light: Int, size: Float) {
        drawGroundShadow(c, cx + 1.5f, cy + 3.5f, size * 0.88f, size * 0.38f, 84)
        val lPts = floatArrayOf(cx - size * 0.78f, cy + 3f, cx - size * 0.38f, cy - size * 0.72f, cx + 0.5f, cy + 5.5f)
        val rPts = floatArrayOf(cx + size * 0.78f, cy + 2.5f, cx - size * 0.38f, cy - size * 0.72f, cx + 0.5f, cy + 5.5f)
        val tPts = floatArrayOf(cx - size * 0.38f, cy - size * 0.72f, cx + size * 0.16f, cy - size * 0.44f, cx - size * 0.2f, cy - 1.5f)
        fillPolyGrad(c, lPts, light, mid, cx - size * 0.6f, cy - size * 0.6f, cx, cy + 5f, 0x66221C16, 0.45f)
        overlayTexture(c, makePath(lPts), SurfaceTextures.graniteShader(scale = 0.18f, variant = cx.toInt()), alpha = 140, multiply = true)
        fillPolyGrad(c, rPts, mid, dark, cx - size * 0.2f, cy - size * 0.6f, cx + size * 0.7f, cy + 4f, 0x66221C16, 0.45f)
        overlayTexture(c, makePath(rPts), SurfaceTextures.graniteShader(scale = 0.18f, variant = cy.toInt() + 5), alpha = 152, multiply = true)
        fillPolyGrad(c, tPts, adjustColor(light, 1.15f), mid, cx - size * 0.35f, cy - size * 0.7f, cx, cy - 1f)
    }

    fun drawBarrel(c: Canvas, cx: Float, bottomY: Float, w: Float = 6f, h: Float = 7.5f) {
        val p = fillPaint()
        val rect = RectF(cx - w * 0.5f, bottomY - h, cx + w * 0.5f, bottomY)
        p.shader = LinearGradient(rect.left, bottomY, rect.right, bottomY, 0xFF9E6B3B.toInt(), 0xFF472A14.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, w * 0.35f, h * 0.2f, p)
        val bPath = Path().apply { addRoundRect(rect, w * 0.35f, h * 0.2f, Path.Direction.CW) }
        overlayTexture(c, bPath, SurfaceTextures.woodShader(scale = 0.08f), alpha = 135, multiply = true)
        c.drawRoundRect(rect, w * 0.35f, h * 0.2f, strokePaint(0.45f, 0xAA1F130B.toInt()))
        val hoop = strokePaint(0.75f, 0xFF6B7480.toInt())
        c.drawLine(rect.left + 0.4f, bottomY - h * 0.28f, rect.right - 0.4f, bottomY - h * 0.28f, hoop)
        c.drawLine(rect.left + 0.4f, bottomY - h * 0.72f, rect.right - 0.4f, bottomY - h * 0.72f, hoop)
    }
}
