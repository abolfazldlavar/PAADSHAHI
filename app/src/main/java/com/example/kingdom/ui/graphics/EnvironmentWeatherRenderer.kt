package com.example.kingdom.ui.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.kingdom.core.MapTemplate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Biome-aware dynamic weather states driven gently by day number, time of day, and map biome.
 * Always subtle and readable so gameplay silhouettes, terrain tiles, and units remain crisp.
 */
enum class WeatherCondition {
    CLEAR,
    MIST,
    LIGHT_RAIN,
    DESERT_DUST,
    HIGHLAND_SNOW,
}

/**
 * Renders subtle, atmospheric biome-aware weather overlays (rain streaks + wet sheen +
 * expanding puddle ripples, valley mist bands, desert amber dust drift, highland snowflakes)
 * without obscuring gameplay clarity.
 */
internal object EnvironmentWeatherRenderer {

    /**
     * Pure deterministic weather resolver so both rendering and unit tests agree.
     */
    fun resolveWeather(map: MapTemplate, dayNumber: Int, timeOfDay: Float): WeatherCondition {
        val hourPhase = ((timeOfDay % 1f) + 1f) % 1f
        val cycle = ((dayNumber * 3 + (if (hourPhase > 0.55f) 1 else 0)) % 7 + 7) % 7
        val mapName = map.name.uppercase()
        val isDesert = map.isDesert
        val isHighland = map.isHighland
        val isWet = mapName.contains("RIVER") || mapName.contains("LAKE") || mapName.contains("MARSH") || mapName.contains("VALLEY") || mapName.contains("SWAMP") || mapName.contains("FOREST")

        return when {
            isDesert -> if (cycle == 2 || cycle == 5) WeatherCondition.DESERT_DUST else WeatherCondition.CLEAR
            isHighland -> when (cycle) {
                1, 4 -> WeatherCondition.HIGHLAND_SNOW
                2, 6 -> WeatherCondition.MIST
                else -> WeatherCondition.CLEAR
            }
            isWet -> when (cycle) {
                1, 5 -> WeatherCondition.LIGHT_RAIN
                2, 6 -> WeatherCondition.MIST
                else -> WeatherCondition.CLEAR
            }
            else -> when (cycle) {
                2 -> WeatherCondition.LIGHT_RAIN
                5 -> WeatherCondition.MIST
                else -> WeatherCondition.CLEAR
            }
        }
    }

    /**
     * Intensity scalar in `[0f, 1f]` smoothly easing around dawn/dusk transitions.
     */
    fun weatherIntensity(condition: WeatherCondition, timeOfDay: Float): Float {
        if (condition == WeatherCondition.CLEAR) return 0f
        val t = ((timeOfDay % 1f) + 1f) % 1f
        val wave = (sin(t * PI * 2.0).toFloat() * 0.2f + 0.8f).coerceIn(0.45f, 1f)
        return when (condition) {
            WeatherCondition.MIST -> 0.55f * wave
            WeatherCondition.LIGHT_RAIN -> 0.72f * wave
            WeatherCondition.DESERT_DUST -> 0.62f * wave
            WeatherCondition.HIGHLAND_SNOW -> 0.68f * wave
            WeatherCondition.CLEAR -> 0f
        }
    }

    /**
     * Draws subtle weather atmosphere above the terrain/units while keeping gameplay readable.
     */
    fun drawWeather(
        scope: DrawScope,
        map: MapTemplate,
        dayNumber: Int,
        timeOfDay: Float,
        tick: Float,
        zoom: Float,
        showParticles: Boolean,
    ) {
        val condition = resolveWeather(map, dayNumber, timeOfDay)
        if (condition == WeatherCondition.CLEAR) return
        val intensity = weatherIntensity(condition, timeOfDay)
        val w = scope.size.width
        val h = scope.size.height
        if (w <= 1f || h <= 1f) return

        // Reduce micro-particle count slightly when zoomed far out for smooth Android frame pacing
        val lodFactor = if (zoom < 0.75f) 0.65f else 1f

        when (condition) {
            WeatherCondition.LIGHT_RAIN -> {
                // Subtle cool damp sheen enhancing wet-ground contrast without dimming gameplay
                scope.drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0xFF425E7A).copy(alpha = 0.08f * intensity),
                        0.5f to Color(0xFF2F475E).copy(alpha = 0.04f * intensity),
                        1f to Color(0xFF1F3242).copy(alpha = 0.11f * intensity),
                    ),
                    size = Size(w, h),
                )
                if (!showParticles) return
                val dropCount = (52 * lodFactor).toInt()
                val dropColor = Color(0xFFD6E9FF).copy(alpha = 0.28f * intensity)
                for (i in 0 until dropCount) {
                    val seed = i * 97.31f
                    val speed = 0.62f + (i % 5) * 0.11f
                    val prog = ((tick * speed + seed * 0.013f) % 1f + 1f) % 1f
                    val startX = (((i * 193.7f + seed * 3.1f) % (w + 180f)) - 90f)
                    val x = startX - prog * 54f
                    val y = -32f + prog * (h + 64f)
                    val len = 14f + (i % 4) * 5f
                    scope.drawLine(
                        color = dropColor,
                        start = Offset(x, y),
                        end = Offset(x - len * 0.26f, y + len),
                        strokeWidth = if (i % 3 == 0) 1.35f else 0.9f,
                        cap = StrokeCap.Round,
                    )
                }
                // Subtle puddle ripple rings near bottom/middle field
                val rippleCount = (9 * lodFactor).toInt()
                for (i in 0 until rippleCount) {
                    val cycle = ((tick * 0.45f + i * 0.31f) % 1f + 1f) % 1f
                    val rx = ((i * 257.3f + 91f) % w)
                    val ry = h * 0.22f + ((i * 149.1f + 37f) % (h * 0.68f))
                    val rad = 3f + cycle * 11f
                    val alpha = (1f - cycle) * 0.22f * intensity
                    scope.drawOval(
                        color = Color(0xFFE3F4FF).copy(alpha = alpha),
                        topLeft = Offset(rx - rad, ry - rad * 0.46f),
                        size = Size(rad * 2f, rad * 0.92f),
                        style = Stroke(width = 1.0f),
                    )
                }
            }
            WeatherCondition.MIST -> {
                // Soft drifting valley fog bands along top & bottom edges leaving center crystal clear
                val driftA = sin(tick * 0.14f) * (w * 0.08f)
                val driftB = cos(tick * 0.11f + 1.2f) * (w * 0.07f)
                scope.drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0xFFE2ECF2).copy(alpha = 0.20f * intensity),
                        0.28f to Color(0xFFD5E2EA).copy(alpha = 0.04f * intensity),
                        0.72f to Color.Transparent,
                        1f to Color(0xFFD0DFE8).copy(alpha = 0.16f * intensity),
                    ),
                    size = Size(w, h),
                )
                if (!showParticles) return
                for (band in 0 until 3) {
                    val bx = (if (band % 2 == 0) driftA else driftB) + w * (0.22f + band * 0.28f)
                    val by = h * (0.16f + (band % 2) * 0.66f)
                    val rx = w * 0.34f
                    val ry = h * 0.11f
                    scope.drawOval(
                        brush = Brush.radialGradient(
                            0f to Color(0xFFEBF4F8).copy(alpha = 0.10f * intensity),
                            1f to Color.Transparent,
                            center = Offset(bx, by),
                            radius = rx,
                        ),
                        topLeft = Offset(bx - rx, by - ry),
                        size = Size(rx * 2f, ry * 2f),
                    )
                }
            }
            WeatherCondition.DESERT_DUST -> {
                // Warm amber desert dust haze drifting across dunes
                scope.drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color(0xFFD9A660).copy(alpha = 0.10f * intensity),
                        0.5f to Color(0xFFC9924A).copy(alpha = 0.04f * intensity),
                        1f to Color(0xFFE0B472).copy(alpha = 0.12f * intensity),
                    ),
                    size = Size(w, h),
                )
                if (!showParticles) return
                val grainCount = (36 * lodFactor).toInt()
                for (i in 0 until grainCount) {
                    val speed = 0.16f + (i % 4) * 0.06f
                    val px = (((tick * speed * w + i * 171.3f) % (w + 100f)) + (w + 100f)) % (w + 100f) - 50f
                    val py = ((i * 97.7f + sin(tick * 0.8f + i) * 18f) % h + h) % h
                    val sz = 1.4f + (i % 3) * 0.9f
                    scope.drawCircle(
                        color = Color(0xFFF5D49B).copy(alpha = (0.18f + (i % 3) * 0.08f) * intensity),
                        radius = sz,
                        center = Offset(px, py),
                    )
                }
            }
            WeatherCondition.HIGHLAND_SNOW -> {
                // Crisp alpine cool tint + soft drifting parallax snowflakes
                scope.drawRect(
                    color = Color(0xFFCADBF0).copy(alpha = 0.06f * intensity),
                    size = Size(w, h),
                )
                if (!showParticles) return
                val flakeCount = (44 * lodFactor).toInt()
                for (i in 0 until flakeCount) {
                    val speed = 0.075f + (i % 5) * 0.025f
                    val progY = ((tick * speed + i * 0.173f) % 1f + 1f) % 1f
                    val sway = sin(tick * (0.7f + (i % 3) * 0.25f) + i * 1.1f) * 18f
                    val px = ((i * 157.9f + sway) % w + w) % w
                    val py = -12f + progY * (h + 24f)
                    val radius = if (i % 4 == 0) 2.5f else 1.5f
                    scope.drawCircle(
                        color = Color(0xFFF7FAFF).copy(alpha = (0.45f + (i % 3) * 0.12f) * intensity),
                        radius = radius,
                        center = Offset(px, py),
                    )
                }
            }
            WeatherCondition.CLEAR -> Unit
        }
    }
}
