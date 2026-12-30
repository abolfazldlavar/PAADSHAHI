package com.example.kingdom.ui.showcase

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.abs

/**
 * Crisp HD pixel-art primitives and Crusader-era natural color palette.
 * Uses integer-aligned pixels, 4×4 Bayer ordered dithering, weathered stone/wood ramps,
 * and subtle directional shading tuned for low-angle golden sunset & wet rain sheen.
 */
internal object HdPixelArtPrimitives {
    // Olive greens (natural medieval pasture & forest canopy)
    const val OLIVE_DARK = 0xFF283018.toInt()
    const val OLIVE_DEEP = 0xFF3A4523.toInt()
    const val OLIVE_MID = 0xFF536031.toInt()
    const val OLIVE_LIGHT = 0xFF6E7D41.toInt()
    const val OLIVE_SUN = 0xFF8A9853.toInt()

    // Earthen browns (muddy roads, cart ruts, oak timber, tree bark)
    const val MUD_DARK = 0xFF36281A.toInt()
    const val MUD_MID = 0xFF523C27.toInt()
    const val MUD_LIGHT = 0xFF6E5338.toInt()
    const val EARTH_DRY = 0xFF876B4B.toInt()
    const val WOOD_DARK = 0xFF3B2616.toInt()
    const val WOOD_MID = 0xFF5C3D24.toInt()
    const val WOOD_LIGHT = 0xFF7A5534.toInt()
    const val WOOD_WEATHERED = 0xFF6A5C4D.toInt()

    // Thatched straw shingles
    const val THATCH_DARK = 0xFF6E542B.toInt()
    const val THATCH_MID = 0xFF96753E.toInt()
    const val THATCH_LIGHT = 0xFFB89656.toInt()
    const val THATCH_SUN = 0xFFD4B574.toInt()

    // Weathered limestone & slate roofs
    const val STONE_DARK = 0xFF474640.toInt()
    const val STONE_MID = 0xFF6D6A61.toInt()
    const val STONE_LIGHT = 0xFF918D82.toInt()
    const val STONE_SUN = 0xFFB5B0A3.toInt()
    const val SLATE_DARK = 0xFF2F353C.toInt()
    const val SLATE_MID = 0xFF48515B.toInt()
    const val SLATE_LIGHT = 0xFF67717D.toInt()
    const val MOSS_MID = 0xFF4D6333.toInt()
    const val MOSS_LIGHT = 0xFF6A8245.toInt()

    // Banners, heraldry & warm light
    const val CRIMSON_DARK = 0xFF5E1712.toInt()
    const val CRIMSON_MID = 0xFF96281F.toInt()
    const val CRIMSON_LIGHT = 0xFFC23C2F.toInt()
    const val GOLD_TRIM = 0xFFD6AC4B.toInt()
    const val LINEN_DARK = 0xFF9E947E.toInt()
    const val LINEN_MID = 0xFFC4B99F.toInt()
    const val LINEN_LIGHT = 0xFFDDD4BC.toInt()
    const val STEEL_DARK = 0xFF3E4650.toInt()
    const val STEEL_MID = 0xFF707B88.toInt()
    const val STEEL_LIGHT = 0xFFA5B0BC.toInt()
    const val STEEL_SPEC = 0xFFDCE4EC.toInt()
    const val SKIN_DARK = 0xFFB58360.toInt()
    const val SKIN_MID = 0xFFD9A67E.toInt()
    const val SKIN_LIGHT = 0xFFEBC09C.toInt()

    const val FORGE_CORE = 0xFFFFE18A.toInt()
    const val FORGE_ORANGE = 0xFFFF8C24.toInt()
    const val WINDOW_WARM = 0xFFFFC966.toInt()
    const val OUTLINE = 0xFF1A1410.toInt()

    // Classic 4×4 Bayer threshold matrix normalized to 0..15
    private val BAYER_4X4 = arrayOf(
        intArrayOf(0, 8, 2, 10),
        intArrayOf(12, 4, 14, 6),
        intArrayOf(3, 11, 1, 9),
        intArrayOf(15, 7, 13, 5),
    )

    fun dither(x: Int, y: Int, ratio: Float, cDark: Int, cLight: Int): Int {
        val t = (ratio.coerceIn(0f, 1f) * 16f)
        val threshold = BAYER_4X4[y and 3][x and 3] + 0.5f
        return if (t > threshold) cLight else cDark
    }

    fun hash(x: Int, y: Int, seed: Int = 0): Int {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        return (n xor (n ushr 16)) and 0x7FFFFFFF
    }

    fun shade(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    fun blend(c1: Int, c2: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.argb(
            (Color.alpha(c1) * (1f - k) + Color.alpha(c2) * k).toInt(),
            (Color.red(c1) * (1f - k) + Color.red(c2) * k).toInt(),
            (Color.green(c1) * (1f - k) + Color.green(c2) * k).toInt(),
            (Color.blue(c1) * (1f - k) + Color.blue(c2) * k).toInt(),
        )
    }

    /** Crisp integer pixel-art canvas helper operating on a true ARGB pixel buffer. */
    class PixelBuffer(val width: Int, val height: Int) {
        val pixels = IntArray(width * height)

        fun set(x: Int, y: Int, color: Int) {
            if (x !in 0 until width || y !in 0 until height) return
            val srcA = Color.alpha(color)
            if (srcA == 0) return
            val idx = y * width + x
            if (srcA == 255 || Color.alpha(pixels[idx]) == 0) {
                pixels[idx] = color
            } else {
                val dst = pixels[idx]
                val a = srcA / 255f
                val r = (Color.red(color) * a + Color.red(dst) * (1f - a)).toInt()
                val g = (Color.green(color) * a + Color.green(dst) * (1f - a)).toInt()
                val b = (Color.blue(color) * a + Color.blue(dst) * (1f - a)).toInt()
                val outA = (srcA + Color.alpha(dst) * (1f - a)).toInt().coerceIn(0, 255)
                pixels[idx] = Color.argb(outA, r, g, b)
            }
        }

        fun rect(x: Int, y: Int, w: Int, h: Int, color: Int) {
            for (py in y until (y + h)) {
                for (px in x until (x + w)) set(px, py, color)
            }
        }

        fun rectDither(x: Int, y: Int, w: Int, h: Int, topColor: Int, botColor: Int) {
            for (py in y until (y + h)) {
                val t = if (h <= 1) 0f else (py - y).toFloat() / (h - 1)
                for (px in x until (x + w)) {
                    set(px, py, dither(px, py, t, topColor, botColor))
                }
            }
        }

        fun line(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
            var cx = x0
            var cy = y0
            val dx = abs(x1 - x0)
            val dy = -abs(y1 - y0)
            val sx = if (x0 < x1) 1 else -1
            val sy = if (y0 < y1) 1 else -1
            var err = dx + dy
            while (true) {
                set(cx, cy, color)
                if (cx == x1 && cy == y1) break
                val e2 = 2 * err
                if (e2 >= dy) { err += dy; cx += sx }
                if (e2 <= dx) { err += dx; cy += sy }
            }
        }

        fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, color: Int, ditherDark: Int? = null) {
            val minX = (cx - rx).toInt()
            val maxX = (cx + rx).toInt()
            val minY = (cy - ry).toInt()
            val maxY = (cy + ry).toInt()
            for (y in minY..maxY) {
                for (x in minX..maxX) {
                    val nx = (x - cx) / rx
                    val ny = (y - cy) / ry
                    val d2 = nx * nx + ny * ny
                    if (d2 <= 1f) {
                        if (ditherDark != null && d2 > 0.58f) {
                            val ratio = ((d2 - 0.58f) / 0.42f)
                            set(x, y, dither(x, y, ratio, color, ditherDark))
                        } else {
                            set(x, y, color)
                        }
                    }
                }
            }
        }

        fun aoShadow(cx: Float, cy: Float, rx: Float, ry: Float, alpha: Int = 110) {
            val minX = (cx - rx).toInt()
            val maxX = (cx + rx).toInt()
            val minY = (cy - ry).toInt()
            val maxY = (cy + ry).toInt()
            for (y in minY..maxY) {
                for (x in minX..maxX) {
                    val nx = (x - cx) / rx
                    val ny = (y - cy) / ry
                    val d2 = nx * nx + ny * ny
                    if (d2 <= 1f) {
                        val a = ((1f - d2) * alpha).toInt().coerceIn(0, 255)
                        set(x, y, Color.argb(a, 14, 12, 8))
                    }
                }
            }
        }

        /** Fill weathered limestone masonry face with staggered mortar joints & occasional moss. */
        fun stoneWallQuad(
            x0: Int, y0: Int, x1: Int, y1: Int, height: Int,
            baseDark: Int, baseLight: Int, mossy: Boolean = true, seed: Int = 1,
        ) {
            val dx = (x1 - x0).coerceAtLeast(1)
            for (col in 0..dx) {
                val px = if (x1 >= x0) x0 + col else x0 - col
                val t = col.toFloat() / dx
                val topY = (y0 + (y1 - y0) * t).toInt()
                for (row in 0 until height) {
                    val py = topY + row
                    val course = row / 4
                    val mortarH = (row % 4 == 0)
                    val offset = if ((course and 1) == 0) 0 else 4
                    val mortarV = ((col + offset) % 7 == 0)
                    val hVal = hash(px, py, seed)
                    val aoBottom = (height - row) <= 3
                    var colOut = when {
                        mortarH || mortarV -> shade(baseDark, 0.72f)
                        aoBottom && (hash(px, py, seed + 9) and 3) == 0 -> shade(baseDark, 0.80f)
                        mossy && aoBottom && (hVal % 5 == 0) -> dither(px, py, 0.65f, MOSS_MID, MOSS_LIGHT)
                        else -> {
                            val blockShade = 0.88f + ((hash(col / 7, course, seed) % 100) / 100f) * 0.24f
                            val lit = if ((row % 4 == 1)) baseLight else baseDark
                            shade(dither(px, py, row.toFloat() / height, lit, baseDark), blockShade)
                        }
                    }
                    // Top bevel edge highlight catching sunset light
                    if (row == 0 && !mortarV) colOut = shade(baseLight, 1.12f)
                    set(px, py, colOut)
                }
            }
        }

        /** Fill weathered oak timber plank & plaster cottage wall with cross beams. */
        fun halfTimberWallQuad(
            x0: Int, y0: Int, x1: Int, y1: Int, height: Int,
            plasterLight: Int, plasterDark: Int, seed: Int = 2,
        ) {
            val dx = abs(x1 - x0).coerceAtLeast(1)
            for (col in 0..dx) {
                val px = if (x1 >= x0) x0 + col else x0 - col
                val t = col.toFloat() / dx
                val topY = (y0 + (y1 - y0) * t).toInt()
                for (row in 0 until height) {
                    val py = topY + row
                    val isBeam = row == 0 || row == 1 || row >= height - 2 ||
                        col <= 1 || col >= dx - 1 ||
                        row == height / 2 || (col == dx / 2 && row < height)
                    val grain = (hash(px, py, seed) % 10) / 40f
                    val color = if (isBeam) {
                        val bBase = if (row % 2 == 0) WOOD_MID else WOOD_DARK
                        shade(bBase, 0.92f + grain)
                    } else if (row > height - 6) {
                        // Weathered stone foundation plinth
                        if ((row % 3 == 0) || ((col + (row / 3) * 3) % 6 == 0)) STONE_DARK else STONE_MID
                    } else {
                        dither(px, py, row.toFloat() / height + grain, plasterLight, plasterDark)
                    }
                    set(px, py, color)
                }
            }
        }

        /** Crisp thatched straw shingle slope with ridges, drip eaves & sunset golden edge. */
        fun thatchRoofSlope(
            leftX: Int, rightX: Int,
            ridgeLeftY: Int, ridgeRightY: Int,
            eaveDrop: Int,
            sunlit: Boolean,
            seed: Int = 3,
        ) {
            val span = (rightX - leftX).coerceAtLeast(1)
            for (col in 0..span) {
                val px = leftX + col
                val t = col.toFloat() / span
                val topY = (ridgeLeftY + (ridgeRightY - ridgeLeftY) * t).toInt()
                for (r in 0..eaveDrop) {
                    val py = topY + r
                    val h = hash(px, r / 2, seed)
                    val strand = (px + (r / 3) * 2) % 3 == 0
                    val edgeDrop = r >= eaveDrop - 1
                    val colOut = when {
                        r == 0 -> if (sunlit) THATCH_SUN else THATCH_LIGHT
                        edgeDrop -> if ((h and 1) == 0) THATCH_DARK else OUTLINE
                        strand -> if (sunlit) dither(px, py, r.toFloat() / eaveDrop, THATCH_LIGHT, THATCH_MID)
                        else dither(px, py, r.toFloat() / eaveDrop, THATCH_MID, THATCH_DARK)
                        (h % 9 == 0) -> MOSS_MID // aged cottage moss on thatch
                        else -> if (sunlit) THATCH_SUN else THATCH_MID
                    }
                    set(px, py, colOut)
                }
            }
        }

        /** Subtle 1-px dark pixel-art outline around opaque silhouette for sharp readability. */
        fun addSoftOutline(outlineColor: Int = OUTLINE, alpha: Int = 185) {
            val copy = pixels.clone()
            val oCol = Color.argb(alpha, Color.red(outlineColor), Color.green(outlineColor), Color.blue(outlineColor))
            for (y in 1 until height - 1) {
                for (x in 1 until width - 1) {
                    val idx = y * width + x
                    if (Color.alpha(copy[idx]) > 20) continue
                    val n = Color.alpha(copy[idx - width]) > 200 ||
                        Color.alpha(copy[idx + width]) > 200 ||
                        Color.alpha(copy[idx - 1]) > 200 ||
                        Color.alpha(copy[idx + 1]) > 200
                    if (n) pixels[idx] = oCol
                }
            }
        }

        fun toBitmap(): Bitmap {
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, width, 0, 0, width, height)
            return bmp
        }
    }

    /** Utility paint for crisp nearest-neighbor pixel-art scaling when blitting bitmaps. */
    fun crispPaint(): Paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }

    fun drawFlippedCopy(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.scale(-1f, 1f, src.width * 0.5f, src.height * 0.5f)
        c.drawBitmap(src, 0f, 0f, crispPaint())
        return out
    }
}
