package com.example.kingdom.ui.showcase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kingdom.world.IsometricMath
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.ParchmentCream
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Standalone HD Pixel-Art 360° Village Square Showcase scene («صحنه نمونه: میدان روستا»).
 * Allows reviewing art direction, lighting, reflections, rain, 8-direction NPCs, and 60 FPS LOD
 * before rolling the visual overhaul out to the full gameplay map.
 */
@Composable
fun VillageShowcaseScreen(
    onExit: () -> Unit,
) {
    BackHandler { onExit() }

    val scene = remember { VillageShowcaseFactory.buildScene() }
    val atlas = remember { ShowcaseSpriteAtlas() }

    var camera by remember {
        mutableStateOf(
            IsometricMath.centerCameraOn(gx = 7.6f, gy = 7.4f, zoom = 1.18f, rotationDeg = 0f),
        )
    }
    var npcs by remember { mutableStateOf(scene.initialNpcs) }
    var timePreset by remember { mutableStateOf(ShowcaseTimePreset.SUNSET) }
    var timeOfDay by remember { mutableFloatStateOf(0.76f) } // Default golden sunset
    var weather by remember { mutableStateOf(ShowcaseWeather.CLEAR) }
    var hudVisible by remember { mutableStateOf(true) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var fpsDisplay by remember { mutableIntStateOf(60) }

    val rainDrops = remember {
        List(78) { i ->
            ShowcaseRainDrop(
                x = Random(i * 31 + 7).nextFloat(),
                y = Random(i * 19 + 3).nextFloat(),
                speed = 0.72f + Random(i * 11).nextFloat() * 0.45f,
                length = 16f + Random(i * 17).nextFloat() * 14f,
            )
        }
    }

    val lod = remember(camera.zoom) { VillageShowcaseFactory.computeLod(camera.zoom) }

    // Fixed-overhead 60 FPS animation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var fpsAccum = 0f
        var frameCount = 0
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                animTimeSec += dt
                fpsAccum += dt
                frameCount++
                if (fpsAccum >= 0.5f) {
                    fpsDisplay = (frameCount / fpsAccum).roundToInt().coerceIn(1, 120)
                    fpsAccum = 0f
                    frameCount = 0
                }

                // Update time of day smoothly
                val targetTime = when (timePreset) {
                    ShowcaseTimePreset.MORNING -> 0.25f
                    ShowcaseTimePreset.SUNSET -> 0.76f
                    ShowcaseTimePreset.NIGHT -> 0.02f
                    ShowcaseTimePreset.AUTO -> (timeOfDay + dt * 0.045f) % 1f
                }
                timeOfDay = if (timePreset == ShowcaseTimePreset.AUTO) {
                    targetTime
                } else {
                    val diff = shortestCircularDelta(timeOfDay, targetTime)
                    (timeOfDay + diff * (dt * 4.5f).coerceAtMost(1f) + 1f) % 1f
                }

                // Advance all 10 NPCs
                npcs = VillageShowcaseFactory.stepNpcs(npcs, dt)

                // Update falling rain streaks when active
                if (weather == ShowcaseWeather.RAIN) {
                    for (drop in rainDrops) {
                        drop.y += drop.speed * dt
                        drop.x -= drop.speed * 0.22f * dt
                        if (drop.y > 1.05f) {
                            drop.y = -0.05f
                            drop.x = ((drop.x + 1.37f) % 1f)
                        }
                        if (drop.x < -0.05f) drop.x += 1.1f
                    }
                }
            }
        }
    }

    val panelBg = Color(0xCC1E1712)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14110E)),
    ) {
        ShowcaseCanvas(
            scene = scene,
            npcs = npcs,
            atlas = atlas,
            camera = camera,
            timeOfDay = timeOfDay,
            weather = weather,
            lod = lod,
            animTimeSec = animTimeSec,
            rainDrops = rainDrops,
            onCameraChange = { camera = it },
            modifier = Modifier
                .fillMaxSize()
                .testTag("showcase_canvas"),
        )

        // Overlay HUD
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: always keep Show/Hide HUD accessible
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (hudVisible) {
                    Surface(
                        color = panelBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            IconButton(
                                onClick = onExit,
                                modifier = Modifier.testTag("showcase_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "بازگشت",
                                    tint = BrightGold,
                                )
                            }
                            Column {
                                Text(
                                    text = "صحنه نمونه: میدان روستا",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrightGold,
                                )
                                Text(
                                    text = "۱۰ شخصیت • ۸ جهت • پیکسل‌آرت HD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentCream.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.size(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hudVisible) {
                        Surface(
                            color = panelBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = "$fpsDisplay FPS  •  ${lod.titleFa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Surface(
                        color = panelBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.7f)),
                    ) {
                        IconButton(
                            onClick = { hudVisible = !hudVisible },
                            modifier = Modifier.testTag("showcase_hud_toggle"),
                        ) {
                            Icon(
                                imageVector = if (hudVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (hudVisible) "مخفی کردن منو" else "نمایش منو",
                                tint = BrightGold,
                            )
                        }
                    }
                }
            }

            if (hudVisible) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Lighting time-of-day presets + Weather toggle
                    Surface(
                        color = panelBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ShowcaseTimePreset.entries.forEach { preset ->
                                val selected = timePreset == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = { timePreset = preset },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("showcase_time_${preset.name.lowercase()}"),
                                    label = { Text(preset.titleFa, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = {
                                        val icon = when (preset) {
                                            ShowcaseTimePreset.MORNING -> Icons.Filled.WbSunny
                                            ShowcaseTimePreset.SUNSET -> Icons.Filled.WbSunny
                                            ShowcaseTimePreset.NIGHT -> Icons.Filled.NightlightRound
                                            ShowcaseTimePreset.AUTO -> Icons.Filled.Schedule
                                        }
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonBanner,
                                        selectedLabelColor = BrightGold,
                                        selectedLeadingIconColor = BrightGold,
                                        labelColor = ParchmentCream,
                                        iconColor = ParchmentCream.copy(alpha = 0.8f),
                                    ),
                                )
                            }

                            FilterChip(
                                selected = weather == ShowcaseWeather.RAIN,
                                onClick = {
                                    weather = if (weather == ShowcaseWeather.RAIN) ShowcaseWeather.CLEAR else ShowcaseWeather.RAIN
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("showcase_weather_toggle"),
                                label = { Text(weather.titleFa, style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(Icons.Filled.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF28485E),
                                    selectedLabelColor = Color(0xFFD6EEFF),
                                    selectedLeadingIconColor = Color(0xFFD6EEFF),
                                    labelColor = ParchmentCream,
                                    iconColor = ParchmentCream.copy(alpha = 0.8f),
                                ),
                            )
                        }
                    }

                    // Bottom 360° orbit & zoom strip
                    Surface(
                        color = panelBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.72f)),
                        modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = { camera = IsometricMath.rotateCamera(camera, -90f) },
                                modifier = Modifier.testTag("showcase_rotate_left"),
                            ) {
                                Icon(Icons.Filled.RotateLeft, contentDescription = "چرخش -۹۰ درجه", tint = BrightGold)
                            }
                            IconButton(
                                onClick = { camera = IsometricMath.setRotation(camera, 0f) },
                                modifier = Modifier.testTag("showcase_rotate_reset"),
                            ) {
                                Icon(Icons.Filled.Explore, contentDescription = "بازنشانی زاویه", tint = ParchmentCream)
                            }
                            IconButton(
                                onClick = { camera = IsometricMath.rotateCamera(camera, 90f) },
                                modifier = Modifier.testTag("showcase_rotate_right"),
                            ) {
                                Icon(Icons.Filled.RotateRight, contentDescription = "چرخش +۹۰ درجه", tint = BrightGold)
                            }

                            Slider(
                                value = camera.rotationDeg,
                                onValueChange = { camera = IsometricMath.setRotation(camera, it) },
                                valueRange = 0f..360f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("showcase_rotate_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = BrightGold,
                                    activeTrackColor = CrimsonBanner,
                                    inactiveTrackColor = BronzeHighlight.copy(alpha = 0.35f),
                                ),
                            )

                            Text(
                                text = "${camera.rotationDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrightGold,
                                modifier = Modifier.widthIn(min = 38.dp),
                            )

                            IconButton(
                                onClick = {
                                    camera = camera.copy(zoom = (camera.zoom - 0.22f).coerceIn(0.58f, 2.55f))
                                },
                                modifier = Modifier.testTag("showcase_zoom_out"),
                            ) {
                                Icon(Icons.Filled.ZoomOut, contentDescription = "دور کردن", tint = ParchmentCream)
                            }
                            IconButton(
                                onClick = {
                                    camera = camera.copy(zoom = (camera.zoom + 0.22f).coerceIn(0.58f, 2.55f))
                                },
                                modifier = Modifier.testTag("showcase_zoom_in"),
                            ) {
                                Icon(Icons.Filled.ZoomIn, contentDescription = "نزدیک کردن", tint = BrightGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shortestCircularDelta(from: Float, to: Float): Float {
    var d = to - from
    while (d > 0.5f) d -= 1f
    while (d < -0.5f) d += 1f
    return d
}
