package com.example.kingdom.ui.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Shader
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * High-resolution photorealistic seamless PBR-style surface textures (stone masonry,
 * dark oak timber, meadow grass, terracotta clay roof tiles, desert sand, water caustics,
 * granite cliffs, and rich earth soil) bound as repeatable [BitmapShader]s directly onto
 * isometric terrain, buildings, roofs, cliff skirts, and unit gear.
 */
internal object SurfaceTextures {
    private var initialized = false

    private var stoneBitmap: Bitmap? = null
    private var woodBitmap: Bitmap? = null
    private var grassBitmap: Bitmap? = null
    private var roofBitmap: Bitmap? = null
    private var sandBitmap: Bitmap? = null
    private var waterBitmap: Bitmap? = null
    private var graniteBitmap: Bitmap? = null
    private var soilBitmap: Bitmap? = null

    fun ensureLoaded(context: Context?) {
        if (initialized && (context == null || stoneBitmap != null)) return
        if (context != null) {
            stoneBitmap = stoneBitmap ?: decodeScaled(context, R.drawable.img_tex_stone_masonry_1798447775434, 512)
            woodBitmap = woodBitmap ?: decodeScaled(context, R.drawable.img_tex_wood_timber_1798447775435, 512)
            grassBitmap = grassBitmap ?: decodeScaled(context, R.drawable.img_tex_meadow_grass_1798447776458, 512)
            roofBitmap = roofBitmap ?: decodeScaled(context, R.drawable.img_tex_terracotta_roof_1798447777815, 512)
            sandBitmap = sandBitmap ?: decodeScaled(context, R.drawable.img_tex_desert_sand_1798447778148, 512)
        }
        if (waterBitmap == null) waterBitmap = buildWaterCaustics(256)
        if (graniteBitmap == null) graniteBitmap = buildGraniteNoise(256)
        if (soilBitmap == null) soilBitmap = buildSoilNoise(256)
        initialized = true
    }

    private fun decodeScaled(context: Context, resId: Int, targetSize: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / (sample * 2) >= targetSize) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            if (raw.width > targetSize || raw.height > targetSize) {
                val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
                if (scaled !== raw) raw.recycle()
                scaled
            } else raw
        }.getOrNull()
    }

    private fun makeShader(
        bmp: Bitmap?,
        scaleX: Float,
        scaleY: Float,
        skewX: Float = 0f,
        skewY: Float = 0f,
        tx: Float = 0f,
        ty: Float = 0f,
    ): BitmapShader? {
        val b = bmp ?: return null
        val m = Matrix()
        m.setScale(scaleX, scaleY)
        if (skewX != 0f || skewY != 0f) m.postSkew(skewX, skewY)
        if (tx != 0f || ty != 0f) m.postTranslate(tx, ty)
        return BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            setLocalMatrix(m)
        }
    }

    fun stoneShader(scale: Float = 0.068f, skewY: Float = 0f, seed: Int = 0): BitmapShader? =
        makeShader(stoneBitmap ?: graniteBitmap, scale, scale, skewY = skewY, tx = (seed * 17) % 64f, ty = (seed * 11) % 64f)

    fun woodShader(scale: Float = 0.065f, skewY: Float = 0f, seed: Int = 0): BitmapShader? =
        makeShader(woodBitmap ?: soilBitmap, scale, scale, skewY = skewY, tx = (seed * 13) % 64f, ty = (seed * 7) % 64f)

    fun roofShader(scale: Float = 0.062f, skewX: Float = 0f, skewY: Float = 0f): BitmapShader? =
        makeShader(roofBitmap, scale, scale, skewX = skewX, skewY = skewY)

    fun grassShader(scale: Float = 0.14f, variant: Int = 0): BitmapShader? =
        makeShader(grassBitmap, scale, scale * 0.72f, tx = variant * 29f, ty = variant * 19f)

    fun sandShader(scale: Float = 0.14f, variant: Int = 0): BitmapShader? =
        makeShader(sandBitmap, scale, scale * 0.72f, tx = variant * 31f, ty = variant * 17f)

    fun waterShader(scale: Float = 0.28f, variant: Int = 0): BitmapShader? =
        makeShader(waterBitmap, scale, scale * 0.65f, tx = variant * 23f, ty = variant * 13f)

    fun graniteShader(scale: Float = 0.18f, skewY: Float = 0f, variant: Int = 0): BitmapShader? =
        makeShader(graniteBitmap, scale, scale, skewY = skewY, tx = variant * 19f, ty = variant * 11f)

    fun soilShader(scale: Float = 0.22f, skewY: Float = 0f, variant: Int = 0): BitmapShader? =
        makeShader(soilBitmap, scale, scale, skewY = skewY, tx = variant * 21f, ty = variant * 15f)

    /** Exposed raw bitmaps for smooth sloped terrain quads & animated water overlays in [WorldCanvas]. */
    fun rawGrass(): Bitmap? = grassBitmap
    fun rawSand(): Bitmap? = sandBitmap
    fun rawGranite(): Bitmap? = graniteBitmap
    fun rawSoil(): Bitmap? = soilBitmap
    fun rawWater(): Bitmap? = waterBitmap

    // --- Seamless Periodic Procedural Micro-Textures ---

    private fun hash2(ix: Int, iy: Int, seed: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + seed * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return (n and 0xFFFF) / 65535f
    }

    private fun tileableNoise(x: Float, y: Float, period: Int, seed: Int): Float {
        val fx = x - floor(x)
        val fy = y - floor(y)
        val ix = ((floor(x).toInt() % period) + period) % period
        val iy = ((floor(y).toInt() % period) + period) % period
        val ix1 = (ix + 1) % period
        val iy1 = (iy + 1) % period
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)
        val a = hash2(ix, iy, seed)
        val b = hash2(ix1, iy, seed)
        val c = hash2(ix, iy1, seed)
        val d = hash2(ix1, iy1, seed)
        return (a * (1f - u) + b * u) * (1f - v) + (c * (1f - u) + d * u) * v
    }

    private fun fbm(u: Float, v: Float, baseFreq: Int, octaves: Int, seed: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var freq = baseFreq
        for (o in 0 until octaves) {
            sum += tileableNoise(u * freq, v * freq, freq, seed + o * 31) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2
        }
        return (sum / norm).coerceIn(0f, 1f)
    }

    private fun buildWaterCaustics(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val inv = 1f / size
        for (y in 0 until size) {
            val v = y * inv
            for (x in 0 until size) {
                val u = x * inv
                val n1 = fbm(u, v, 6, 3, 101)
                val n2 = fbm(u + 0.37f, v + 0.61f, 10, 3, 211)
                // Ridged caustic web pattern
                val ridge1 = 1f - abs(n1 * 2f - 1f)
                val ridge2 = 1f - abs(n2 * 2f - 1f)
                val caustic = (ridge1 * ridge1 * ridge2).coerceIn(0f, 1f)
                val shimmer = (sin((u * 8f + n1 * 1.4f) * PI * 2f).toFloat() * 0.5f + 0.5f) * 0.12f
                val r = (36 + caustic * 185 + shimmer * 90).toInt().coerceIn(0, 255)
                val g = (118 + caustic * 130 + shimmer * 65).toInt().coerceIn(0, 255)
                val b = (176 + caustic * 78 + shimmer * 40).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun buildGraniteNoise(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val inv = 1f / size
        for (y in 0 until size) {
            val v = y * inv
            for (x in 0 until size) {
                val u = x * inv
                val strata = sin((v * 9f + fbm(u, v, 4, 2, 307) * 2.2f) * PI * 2f).toFloat() * 0.12f
                val body = fbm(u, v, 8, 4, 409)
                val grit = tileableNoise(u * 48f, v * 48f, 48, 521) * 0.16f - 0.08f
                val crackRaw = 1f - abs(fbm(u * 2f, v * 2f, 5, 2, 613) * 2f - 1f)
                val crack = if (crackRaw > 0.90f) (crackRaw - 0.90f) * 4.5f else 0f
                val lum = (0.46f + (body - 0.5f) * 0.42f + strata + grit - crack * 0.45f).coerceIn(0.14f, 0.95f)
                val r = (lum * 228).toInt().coerceIn(0, 255)
                val g = (lum * 218).toInt().coerceIn(0, 255)
                val b = (lum * 204).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun buildSoilNoise(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val inv = 1f / size
        for (y in 0 until size) {
            val v = y * inv
            for (x in 0 until size) {
                val u = x * inv
                val clump = fbm(u, v, 8, 4, 733)
                val pebble = tileableNoise(u * 36f, v * 36f, 36, 829)
                val pBoost = if (pebble > 0.87f) 0.18f else 0f
                val lum = (0.42f + (clump - 0.5f) * 0.38f + pBoost).coerceIn(0.18f, 0.92f)
                val r = (lum * 224).toInt().coerceIn(0, 255)
                val g = (lum * 182).toInt().coerceIn(0, 255)
                val b = (lum * 134).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }
}
