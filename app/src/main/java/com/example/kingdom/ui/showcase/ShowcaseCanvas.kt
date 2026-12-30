package com.example.kingdom.ui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.kingdom.world.CameraState
import com.example.kingdom.world.IsometricMath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ELEV_PX = 14f
private const val DIORAMA_SKIRT_PX = 24f

private sealed interface ShowcaseRenderable {
    val depth: Float

    class PropItem(override val depth: Float, val prop: ShowcaseProp) : ShowcaseRenderable
    class NpcItem(override val depth: Float, val npc: ShowcaseNpc) : ShowcaseRenderable
}

/**
 * Full-screen cinematic HD pixel-art 360° renderer for the Village Square Showcase scene.
 */
@Composable
internal fun ShowcaseCanvas(
    scene: ShowcaseSceneData,
    npcs: List<ShowcaseNpc>,
    atlas: ShowcaseSpriteAtlas,
    camera: CameraState,
    timeOfDay: Float, // 0..1 (0.25 morning, 0.52 noon, 0.78 golden sunset, 0.02/0.96 night)
    weather: ShowcaseWeather,
    lod: ShowcaseLod,
    animTimeSec: Float,
    rainDrops: List<ShowcaseRainDrop>,
    onCameraChange: (CameraState) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reused buffers/lists to avoid heavy per-frame allocations
    val tilePath = remember { Path() }
    val skirtPath = remember { Path() }
    val bannerPath = remember { Path() }
    val sortBuffer = remember { ArrayList<ShowcaseRenderable>(128) }
    val tileOrder = remember {
        ArrayList<Pair<Int, Int>>(scene.gridSize * scene.gridSize).apply {
            for (y in 0 until scene.gridSize) {
                for (x in 0 until scene.gridSize) add(x to y)
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(camera) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var curCam = camera
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.any { it.pressed }
                        if (!pressed) break
                        val pan = event.calculatePan()
                        val zoomChange = event.calculateZoom()
                        val rotChange = event.calculateRotation()
                        val pointerCount = event.changes.count { it.pressed }
                        var updated = curCam
                        if (pointerCount >= 2) {
                            if (abs(zoomChange - 1f) > 0.002f) {
                                updated = updated.copy(
                                    zoom = (updated.zoom * zoomChange).coerceIn(0.58f, 2.55f),
                                )
                            }
                            if (abs(rotChange) > 0.15f) {
                                updated = IsometricMath.rotateCamera(updated, rotChange)
                            }
                            if (pan != Offset.Zero) {
                                updated = IsometricMath.panCamera(updated, pan.x, pan.y, 1.0f)
                            }
                            event.changes.forEach { it.consume() }
                        } else if (pan != Offset.Zero) {
                            updated = IsometricMath.panCamera(updated, pan.x, pan.y, 1.0f)
                            event.changes.forEach { it.consume() }
                        }
                        if (updated != curCam) {
                            // Clamp pan gently around the 16x16 village showcase
                            val (cx, cy) = IsometricMath.worldToGrid(updated.offsetX, updated.offsetY)
                            val clampedWorld = IsometricMath.gridToWorld(
                                cx.coerceIn(2f, 14f),
                                cy.coerceIn(2f, 14f),
                            )
                            updated = updated.copy(offsetX = clampedWorld.x, offsetY = clampedWorld.y)
                            curCam = updated
                            onCameraChange(updated)
                        }
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val zoom = camera.zoom
        val isRain = weather == ShowcaseWeather.RAIN

        // Smooth solar lighting weights from timeOfDay (0..1)
        val nightFactor = computeNightFactor(timeOfDay)
        val sunsetFactor = computeSunsetFactor(timeOfDay)
        val dayFactor = (1f - nightFactor).coerceIn(0f, 1f)
        val warmLightStrength = (0.35f + sunsetFactor * 0.45f + nightFactor * 0.85f).coerceIn(0f, 1.25f)

        // 1. Atmospheric sky & valley horizon gradient
        drawSkyBackdrop(w, h, timeOfDay, nightFactor, sunsetFactor, isRain)

        // Helper for projecting a terrain corner vertex with elevation
        fun projVertex(gx: Float, gy: Float): Offset {
            val ix = gx.roundToInt().coerceIn(0, scene.gridSize)
            val iy = gy.roundToInt().coerceIn(0, scene.gridSize)
            val el = scene.elev[iy][ix]
            val sp = IsometricMath.gridToScreen(gx, gy, camera, w, h)
            return Offset(sp.x, sp.y - el * ELEV_PX * zoom)
        }

        fun projPoint(gx: Float, gy: Float): Offset {
            val fx = gx.coerceIn(0f, scene.gridSize.toFloat())
            val fy = gy.coerceIn(0f, scene.gridSize.toFloat())
            val x0 = floor(fx).toInt().coerceIn(0, scene.gridSize - 1)
            val y0 = floor(fy).toInt().coerceIn(0, scene.gridSize - 1)
            val tx = fx - x0
            val ty = fy - y0
            val e00 = scene.elev[y0][x0]
            val e10 = scene.elev[y0][x0 + 1]
            val e01 = scene.elev[y0 + 1][x0]
            val e11 = scene.elev[y0 + 1][x0 + 1]
            val el = (e00 * (1 - tx) + e10 * tx) * (1 - ty) + (e01 * (1 - tx) + e11 * tx) * ty
            val sp = IsometricMath.gridToScreen(gx, gy, camera, w, h)
            return Offset(sp.x, sp.y - el * ELEV_PX * zoom)
        }

        // 2. Back-to-front sorted 16×16 terrain quads + diorama earth skirts
        tileOrder.sortBy { (tx, ty) ->
            IsometricMath.depthKey(tx + 0.5f, ty + 0.5f, camera.rotationDeg)
        }

        val wetDarken = if (isRain) 0.78f else 1.0f
        val ambientTint = lerp(
            lerp(Color(0xFFFFFFFF), Color(0xFFFFD8A6), sunsetFactor * 0.42f),
            Color(0xFF4C608A),
            nightFactor * 0.72f,
        )

        for (i in 0 until tileOrder.size) {
            val (tx, ty) = tileOrder[i]
            val p00 = projVertex(tx.toFloat(), ty.toFloat())
            val p10 = projVertex(tx + 1f, ty.toFloat())
            val p11 = projVertex(tx + 1f, ty + 1f)
            val p01 = projVertex(tx.toFloat(), ty + 1f)

            // Quick frustum cull
            val minX = minOf(p00.x, p10.x, p11.x, p01.x)
            val maxX = maxOf(p00.x, p10.x, p11.x, p01.x)
            val minY = minOf(p00.y, p10.y, p11.y, p01.y)
            val maxY = maxOf(p00.y, p10.y, p11.y, p01.y)
            if (maxX < -60f || minX > w + 60f || maxY < -80f || minY > h + 80f) continue

            val kind = scene.tiles[ty][tx]
            val hash = HdPixelArtPrimitives.hash(tx, ty, 77)
            val jitter = ((hash % 100) / 100f - 0.5f) * 0.08f

            val baseColor = when (kind) {
                ShowcaseTileKind.GRASS -> {
                    val c = if ((tx + ty) % 3 == 0) Color(0xFF5D6D36) else if (hash % 2 == 0) Color(0xFF51602E) else Color(0xFF66753B)
                    shadeColor(c, (1f + jitter) * wetDarken)
                }
                ShowcaseTileKind.SQUARE_STONE -> {
                    val c = if (hash % 3 == 0) Color(0xFF837D71) else Color(0xFF746E63)
                    shadeColor(c, (1f + jitter * 0.7f) * wetDarken)
                }
                ShowcaseTileKind.MUD_ROAD -> {
                    val c = if (hash % 2 == 0) Color(0xFF644B32) else Color(0xFF59422B)
                    shadeColor(c, (1f + jitter) * (if (isRain) 0.70f else 1f))
                }
                ShowcaseTileKind.SHORE_MUD -> {
                    shadeColor(Color(0xFF473726), (1f + jitter) * (if (isRain) 0.72f else 1f))
                }
                ShowcaseTileKind.RIVER -> {
                    val wave = sin(animTimeSec * 2.1f + tx * 0.7f + ty * 0.5f) * 0.5f + 0.5f
                    val dayWater = lerp(Color(0xFF285566), Color(0xFF3E7789), wave * 0.5f)
                    val sunsetWater = lerp(dayWater, Color(0xFF8B624F), sunsetFactor * 0.45f)
                    lerp(sunsetWater, Color(0xFF14273C), nightFactor * 0.75f)
                }
            }
            val shaded = multiplyColor(baseColor, ambientTint)

            // Draw cutaway diorama side skirt on outer visible edges
            if (tx == 0 || ty == 0 || tx == scene.gridSize - 1 || ty == scene.gridSize - 1) {
                val skirtPx = DIORAMA_SKIRT_PX * zoom
                val skirtColor = multiplyColor(Color(0xFF3A2C1E), ambientTint)
                val edges = arrayOf(p00 to p10, p10 to p11, p11 to p01, p01 to p00)
                val isBorder = booleanArrayOf(ty == 0, tx == scene.gridSize - 1, ty == scene.gridSize - 1, tx == 0)
                for (e in 0..3) {
                    if (!isBorder[e]) continue
                    val (a, b) = edges[e]
                    val midY = (a.y + b.y) * 0.5f
                    val centerTileY = (p00.y + p10.y + p11.y + p01.y) * 0.25f
                    if (midY >= centerTileY - 1f) {
                        skirtPath.reset()
                        skirtPath.moveTo(a.x, a.y)
                        skirtPath.lineTo(b.x, b.y)
                        skirtPath.lineTo(b.x, b.y + skirtPx)
                        skirtPath.lineTo(a.x, a.y + skirtPx)
                        skirtPath.close()
                        drawPath(skirtPath, if (e == 1 || e == 2) shadeColor(skirtColor, 0.82f) else shadeColor(skirtColor, 0.65f))
                    }
                }
            }

            tilePath.reset()
            tilePath.moveTo(p00.x, p00.y)
            tilePath.lineTo(p10.x, p10.y)
            tilePath.lineTo(p11.x, p11.y)
            tilePath.lineTo(p01.x, p01.y)
            tilePath.close()
            drawPath(tilePath, shaded)

            // Fine surface micro-details by tile type
            when (kind) {
                ShowcaseTileKind.SQUARE_STONE -> {
                    val seam = shadeColor(shaded, 0.72f)
                    drawPath(tilePath, seam, style = Stroke(width = (1f * zoom).coerceAtLeast(0.7f)))
                    if (lod != ShowcaseLod.LOW) {
                        val m0 = lerpOffset(p00, p10, 0.5f)
                        val m1 = lerpOffset(p01, p11, 0.5f)
                        drawLine(seam.copy(alpha = 0.55f), m0, m1, strokeWidth = (0.8f * zoom).coerceAtLeast(0.6f))
                        val n0 = lerpOffset(p00, p01, 0.5f)
                        val n1 = lerpOffset(p10, p11, 0.5f)
                        drawLine(seam.copy(alpha = 0.55f), n0, n1, strokeWidth = (0.8f * zoom).coerceAtLeast(0.6f))
                    }
                }
                ShowcaseTileKind.MUD_ROAD -> {
                    // Twin dark cart wheel ruts along the road
                    val rutColor = Color(0xFF2B1E12).copy(alpha = if (isRain) 0.52f else 0.34f)
                    val a1 = lerpOffset(p00, p01, 0.32f)
                    val b1 = lerpOffset(p10, p11, 0.32f)
                    val a2 = lerpOffset(p00, p01, 0.68f)
                    val b2 = lerpOffset(p10, p11, 0.68f)
                    drawLine(rutColor, a1, b1, strokeWidth = (2.2f * zoom).coerceAtLeast(1f))
                    drawLine(rutColor, a2, b2, strokeWidth = (2.2f * zoom).coerceAtLeast(1f))
                    if (isRain && hash % 2 == 0) {
                        val center = Offset((p00.x + p11.x) * 0.5f, (p00.y + p11.y) * 0.5f)
                        drawOval(
                            color = Color(0xFF9FB8CC).copy(alpha = 0.24f),
                            topLeft = Offset(center.x - 10f * zoom, center.y - 4f * zoom),
                            size = Size(20f * zoom, 8f * zoom),
                        )
                    }
                }
                ShowcaseTileKind.GRASS -> {
                    if (lod != ShowcaseLod.LOW && hash % 3 == 0) {
                        val cx = (p00.x + p11.x) * 0.5f + ((hash % 11) - 5) * 1.4f * zoom
                        val cy = (p00.y + p11.y) * 0.5f + ((hash % 7) - 3) * 0.9f * zoom
                        val tuftColor = shadeColor(shaded, 1.18f)
                        drawLine(tuftColor, Offset(cx, cy), Offset(cx - 2f * zoom, cy - 4f * zoom), strokeWidth = (1f * zoom).coerceAtLeast(0.8f))
                        drawLine(tuftColor, Offset(cx, cy), Offset(cx + 2f * zoom, cy - 3.5f * zoom), strokeWidth = (1f * zoom).coerceAtLeast(0.8f))
                    }
                    // Subtle river bank AO border
                    if (tx + 1 < scene.gridSize && scene.tiles[ty][tx + 1] == ShowcaseTileKind.RIVER) {
                        drawLine(Color.Black.copy(alpha = 0.28f), p10, p11, strokeWidth = 2.5f * zoom)
                    }
                }
                ShowcaseTileKind.RIVER -> {
                    // Animated water ripples & shimmering light reflections
                    val center = Offset((p00.x + p11.x) * 0.5f, (p00.y + p11.y) * 0.5f)
                    val ripShift = sin(animTimeSec * 2.6f + tx * 1.3f + ty * 0.9f) * 5f * zoom
                    val highlight = lerp(Color(0xFFBBD7E6), Color(0xFFFFCF86), sunsetFactor * 0.7f)
                        .copy(alpha = if (nightFactor > 0.5f) 0.14f else 0.28f)
                    drawLine(
                        color = highlight,
                        start = Offset(center.x - 8f * zoom + ripShift, center.y - 2f * zoom),
                        end = Offset(center.x + 8f * zoom + ripShift, center.y - 2f * zoom),
                        strokeWidth = (1.5f * zoom).coerceAtLeast(0.8f),
                        cap = StrokeCap.Round,
                    )
                    // Real-time inverted reflection silhouettes for nearby forest & village glow
                    if (tx >= 11 && ty <= 11 && lod != ShowcaseLod.LOW) {
                        val refColor = lerp(Color(0xFF28371C), Color(0xFFFFA952), warmLightStrength * 0.25f)
                            .copy(alpha = 0.26f)
                        drawOval(
                            color = refColor,
                            topLeft = Offset(center.x - 9f * zoom, center.y - 3f * zoom),
                            size = Size(18f * zoom, 10f * zoom),
                        )
                    }
                    // Rain splash rings on river surface
                    if (isRain && (hash + (animTimeSec * 3f).toInt()) % 4 == 0) {
                        val phase = (animTimeSec * 2.2f + (hash % 10) * 0.1f) % 1f
                        val r = (2f + phase * 8f) * zoom
                        drawOval(
                            color = Color(0xFFDCEBF5).copy(alpha = (1f - phase) * 0.45f),
                            topLeft = Offset(center.x - r, center.y - r * 0.45f),
                            size = Size(r * 2f, r * 0.9f),
                            style = Stroke(width = (1f * zoom).coerceAtLeast(0.6f)),
                        )
                    }
                }
                else -> {}
            }

            // Rain puddle specular sheen across cobblestone square
            if (isRain && kind == ShowcaseTileKind.SQUARE_STONE && hash % 2 == 0) {
                val center = Offset((p00.x + p11.x) * 0.5f, (p00.y + p11.y) * 0.5f)
                drawOval(
                    color = lerp(Color(0xFFADC2D4), Color(0xFFFFB866), warmLightStrength * 0.35f).copy(alpha = 0.22f),
                    topLeft = Offset(center.x - 11f * zoom, center.y - 5f * zoom),
                    size = Size(22f * zoom, 10f * zoom),
                )
            }
        }

        // 3. Long soft world-space directional shadows (longest at low-angle sunset!)
        if (nightFactor < 0.85f && !isRain) {
            val shadowAlpha = (0.28f * (1f - nightFactor) * (0.75f + sunsetFactor * 0.45f)).coerceIn(0f, 0.38f)
            val shadowLen = (0.85f + sunsetFactor * 1.15f)
            val sunDirX = 0.78f * shadowLen
            val sunDirY = 0.42f * shadowLen
            for (p in scene.props) {
                if (p.kind == ShowcasePropKind.WILDFLOWERS || p.kind == ShowcasePropKind.CROP_PATCH ||
                    p.kind == ShowcasePropKind.FENCE_H || p.kind == ShowcasePropKind.FENCE_V
                ) continue
                val base = projPoint(p.x, p.y)
                val tip = projPoint(p.x + sunDirX * p.scale, p.y + sunDirY * p.scale)
                val rx = when (p.kind) {
                    ShowcasePropKind.HOUSE_THATCHED, ShowcasePropKind.HOUSE_STONE, ShowcasePropKind.HOUSE_BLACKSMITH -> 26f * zoom * p.scale
                    ShowcasePropKind.TREE_OAK, ShowcasePropKind.TREE_PINE, ShowcasePropKind.TREE_OLIVE -> 15f * zoom * p.scale
                    ShowcasePropKind.VILLAGE_WELL -> 13f * zoom
                    else -> 7f * zoom
                }
                val mid = lerpOffset(base, tip, 0.5f)
                drawOval(
                    color = Color(0xFF14110C).copy(alpha = shadowAlpha),
                    topLeft = Offset(mid.x - rx * 1.1f, mid.y - rx * 0.38f),
                    size = Size(rx * 2.2f, rx * 0.76f),
                )
            }
        }

        // 4. Warm flickering ambient ground light pools from forge & village torches
        for (p in scene.props) {
            if (!p.hasWarmLight) continue
            val pos = projPoint(p.x, p.y)
            val flicker = 0.88f + sin(animTimeSec * 7.5f + p.id * 2.1f) * 0.12f
            val radius = (if (p.hasForge) 72f else 52f) * zoom * flicker
            val glowCol = if (p.hasForge) Color(0xFFFF8824) else Color(0xFFFFAE42)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowCol.copy(alpha = 0.30f * warmLightStrength), Color.Transparent),
                    center = pos,
                    radius = radius,
                ),
                radius = radius,
                center = pos,
            )
        }

        // 5. Depth-sorted 360° painter pass (all props + all 10 NPCs)
        sortBuffer.clear()
        for (p in scene.props) {
            sortBuffer.add(ShowcaseRenderable.PropItem(IsometricMath.depthKey(p.x, p.y, camera.rotationDeg), p))
        }
        for (npc in npcs) {
            sortBuffer.add(ShowcaseRenderable.NpcItem(IsometricMath.depthKey(npc.x, npc.y, camera.rotationDeg), npc))
        }
        sortBuffer.sortBy { it.depth }

        for (i in 0 until sortBuffer.size) {
            when (val item = sortBuffer[i]) {
                is ShowcaseRenderable.PropItem -> {
                    val p = item.prop
                    val pos = projPoint(p.x, p.y)
                    if (pos.x < -140f || pos.x > w + 140f || pos.y < -160f || pos.y > h + 160f) continue
                    val bmp = atlas.getProp(p.kind, p.variant)
                    val sway = when (p.kind) {
                        ShowcasePropKind.TREE_OAK, ShowcasePropKind.TREE_PINE, ShowcasePropKind.TREE_OLIVE ->
                            sin(animTimeSec * 1.4f + p.id * 0.9f) * (if (isRain) 2.6f else 1.1f) * zoom
                        ShowcasePropKind.CROP_PATCH ->
                            sin(animTimeSec * 2.2f + p.id) * 0.9f * zoom
                        else -> 0f
                    }
                    val drawScale = zoom * p.scale * when (p.kind) {
                        ShowcasePropKind.HOUSE_THATCHED, ShowcasePropKind.HOUSE_STONE, ShowcasePropKind.HOUSE_BLACKSMITH -> 1.18f
                        ShowcasePropKind.VILLAGE_WELL -> 1.05f
                        ShowcasePropKind.TREE_OAK, ShowcasePropKind.TREE_PINE, ShowcasePropKind.TREE_OLIVE -> 1.08f
                        else -> 1.0f
                    }
                    val dw = (bmp.width * drawScale).roundToInt().coerceAtLeast(1)
                    val dh = (bmp.height * drawScale).roundToInt().coerceAtLeast(1)
                    val footYOffset = when (p.kind) {
                        ShowcasePropKind.HOUSE_THATCHED, ShowcasePropKind.HOUSE_BLACKSMITH -> 0.85f
                        ShowcasePropKind.HOUSE_STONE -> 0.83f
                        ShowcasePropKind.TREE_OAK, ShowcasePropKind.TREE_PINE, ShowcasePropKind.TREE_OLIVE -> 0.88f
                        ShowcasePropKind.VILLAGE_WELL -> 0.82f
                        else -> 0.82f
                    }
                    val left = (pos.x - dw * 0.5f + sway * 0.35f).roundToInt()
                    val top = (pos.y - dh * footYOffset).roundToInt()
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(dw, dh),
                        alpha = 1f,
                        filterQuality = FilterQuality.None,
                    )

                    // Subtle dynamic overlays: fluttering crimson banners, torch flames, forge sparks & chimney smoke
                    when (p.kind) {
                        ShowcasePropKind.BANNER_POLE -> drawAnimatedBanner(bannerPath, pos, zoom, animTimeSec, p.id, isRain)
                        ShowcasePropKind.TORCH_POST -> drawTorchFlame(pos, zoom, animTimeSec, p.id, warmLightStrength)
                        else -> {}
                    }
                    if (p.hasForge && lod != ShowcaseLod.LOW) {
                        drawForgeSparks(pos, zoom, animTimeSec, p.id)
                    }
                    if (p.castsSmoke && lod != ShowcaseLod.LOW) {
                        val chimneyOffset = when (p.kind) {
                            ShowcasePropKind.HOUSE_THATCHED -> Offset(-14f * drawScale, -dh * 0.78f)
                            ShowcasePropKind.HOUSE_STONE -> Offset(18f * drawScale, -dh * 0.81f)
                            ShowcasePropKind.HOUSE_BLACKSMITH -> Offset(-18f * drawScale, -dh * 0.83f)
                            else -> Offset(0f, -dh * 0.8f)
                        }
                        drawChimneySmoke(pos + chimneyOffset, zoom, animTimeSec, p.id, isRain)
                    }
                }

                is ShowcaseRenderable.NpcItem -> {
                    val npc = item.npc
                    val pos = projPoint(npc.x, npc.y)
                    if (pos.x < -80f || pos.x > w + 80f || pos.y < -90f || pos.y > h + 90f) continue
                    val dir8 = npc.screenDirection8(camera.rotationDeg)
                    val rawFrame = if (npc.waitTimer > 0f) 0 else ((npc.walkPhase).toInt() and 3)
                    val lodFrame = when (lod) {
                        ShowcaseLod.HIGH -> rawFrame
                        ShowcaseLod.MEDIUM -> if (rawFrame == 3) 2 else rawFrame
                        ShowcaseLod.LOW -> rawFrame and 2 // 2-frame simplified walk
                    }
                    val bmp = atlas.getNpc(npc.role, dir8, lodFrame, npc.shieldVariant)
                    val npcScale = zoom * (if (npc.role == ShowcaseNpcRole.CAVALRY) 1.05f else 1.02f)
                    val dw = (bmp.width * npcScale).roundToInt().coerceAtLeast(1)
                    val dh = (bmp.height * npcScale).roundToInt().coerceAtLeast(1)
                    val left = (pos.x - dw * 0.5f).roundToInt()
                    val top = (pos.y - dh * 0.88f).roundToInt()

                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(dw, dh),
                        alpha = 1f,
                        filterQuality = FilterQuality.None,
                    )
                }
            }
        }

        // 6. Volumetric diagonal sunlight god-ray shafts piercing through the forest
        if (dayFactor > 0.25f && !isRain) {
            val rayAlpha = (0.065f + sunsetFactor * 0.085f) * dayFactor
            val rayColor = lerp(Color(0xFFFFF1C7), Color(0xFFFFBE6E), sunsetFactor)
            for (r in 0..3) {
                val baseX = w * (0.14f + r * 0.21f) + sin(animTimeSec * 0.18f + r) * 18f
                val widthRay = w * (0.07f + (r % 2) * 0.035f)
                skirtPath.reset()
                skirtPath.moveTo(baseX - widthRay * 0.4f, 0f)
                skirtPath.lineTo(baseX + widthRay * 0.6f, 0f)
                skirtPath.lineTo(baseX + widthRay * 1.6f, h * 0.88f)
                skirtPath.lineTo(baseX + widthRay * 0.2f, h * 0.88f)
                skirtPath.close()
                drawPath(
                    path = skirtPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(rayColor.copy(alpha = rayAlpha), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.88f,
                    ),
                )
            }
        }

        // 7. Drifting valley mist hugging lower edges of the village diorama
        val mistShift = (animTimeSec * 14f) % (w * 0.6f)
        val mistColor = lerp(
            lerp(Color(0xFFDCE2DF), Color(0xFFFFCCA0), sunsetFactor * 0.55f),
            Color(0xFF4F617A),
            nightFactor * 0.72f,
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, mistColor.copy(alpha = if (isRain) 0.26f else 0.16f)),
                startY = h * 0.66f,
                endY = h,
            ),
            topLeft = Offset(0f, h * 0.66f),
            size = Size(w, h * 0.34f),
        )
        for (m in 0..2) {
            val mx = ((m * w * 0.45f + mistShift) % (w + 260f)) - 130f
            drawOval(
                color = mistColor.copy(alpha = 0.09f),
                topLeft = Offset(mx, h * (0.72f + m * 0.05f)),
                size = Size(280f, 68f),
            )
        }

        // 8. Angled cinematic rain streaks
        if (isRain) {
            val streakColor = Color(0xFFCDE0F0).copy(alpha = 0.38f)
            for (drop in rainDrops) {
                val sx = drop.x * w
                val sy = drop.y * h
                drawLine(
                    color = streakColor,
                    start = Offset(sx, sy),
                    end = Offset(sx - drop.length * 0.28f, sy + drop.length),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 9. Filmic color grading + gentle tilt-shift depth-of-field haze + soft vignette
        if (sunsetFactor > 0.05f) {
            drawRect(color = Color(0xFFFF8F3D).copy(alpha = sunsetFactor * 0.08f))
        }
        if (nightFactor > 0.05f) {
            drawRect(color = Color(0xFF10203F).copy(alpha = nightFactor * 0.28f))
        }
        if (isRain) {
            drawRect(color = Color(0xFF3E5266).copy(alpha = 0.14f))
        }

        // Soft top & bottom depth-of-field tilt-shift haze bands
        val dofColor = lerp(Color(0xFF1D1A15), mistColor, 0.35f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(dofColor.copy(alpha = 0.26f), Color.Transparent),
                startY = 0f,
                endY = h * 0.14f,
            ),
            topLeft = Offset.Zero,
            size = Size(w, h * 0.14f),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, dofColor.copy(alpha = 0.28f)),
                startY = h * 0.85f,
                endY = h,
            ),
            topLeft = Offset(0f, h * 0.85f),
            size = Size(w, h * 0.15f),
        )

        // Filmic radial vignette framing the village square
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.72f,
            ),
        )
    }
}

private fun DrawScope.drawSkyBackdrop(
    w: Float,
    h: Float,
    timeOfDay: Float,
    nightFactor: Float,
    sunsetFactor: Float,
    isRain: Boolean,
) {
    val dayTop = Color(0xFF4C687A)
    val dayBot = Color(0xFFBAC4B2)
    val sunsetTop = Color(0xFF2D3047)
    val sunsetMid = Color(0xFF8C4E42)
    val sunsetBot = Color(0xFFE0A465)
    val nightTop = Color(0xFF0A101D)
    val nightBot = Color(0xFF1D2940)

    var top = lerp(dayTop, sunsetTop, sunsetFactor)
    var mid = lerp(lerp(dayTop, dayBot, 0.5f), sunsetMid, sunsetFactor)
    var bot = lerp(dayBot, sunsetBot, sunsetFactor)
    top = lerp(top, nightTop, nightFactor)
    mid = lerp(mid, lerp(nightTop, nightBot, 0.5f), nightFactor)
    bot = lerp(bot, nightBot, nightFactor)
    if (isRain) {
        top = lerp(top, Color(0xFF2B353F), 0.55f)
        mid = lerp(mid, Color(0xFF485560), 0.55f)
        bot = lerp(bot, Color(0xFF6B7780), 0.45f)
    }

    drawRect(
        brush = Brush.verticalGradient(listOf(top, mid, bot), startY = 0f, endY = h),
        size = Size(w, h),
    )

    // Subtle stars at night
    if (nightFactor > 0.45f && !isRain) {
        val alpha = ((nightFactor - 0.45f) / 0.55f) * 0.75f
        for (i in 0..28) {
            val sx = ((HdPixelArtPrimitives.hash(i, 1, 99) % 1000) / 1000f) * w
            val sy = ((HdPixelArtPrimitives.hash(i, 2, 99) % 450) / 1000f) * h
            drawCircle(Color(0xFFFFF4DC).copy(alpha = alpha), radius = if (i % 4 == 0) 1.9f else 1.1f, center = Offset(sx, sy))
        }
    }
}

private fun DrawScope.drawAnimatedBanner(
    path: Path,
    basePos: Offset,
    zoom: Float,
    timeSec: Float,
    seed: Int,
    isRain: Boolean,
) {
    val speed = if (isRain) 6.5f else 3.8f
    val wave1 = sin(timeSec * speed + seed) * 3.2f * zoom
    val wave2 = sin(timeSec * speed * 1.4f + seed + 1.2f) * 4.5f * zoom
    val topY = basePos.y - 31f * zoom
    path.reset()
    path.moveTo(basePos.x + 1f * zoom, topY)
    path.lineTo(basePos.x + 15f * zoom + wave1, topY + 2f * zoom + wave1 * 0.25f)
    path.lineTo(basePos.x + 12f * zoom + wave2, topY + 6f * zoom)
    path.lineTo(basePos.x + 16f * zoom + wave2, topY + 10f * zoom)
    path.lineTo(basePos.x + 1f * zoom, topY + 10f * zoom)
    path.close()
    drawPath(path, Color(0xFFB52B22))
    drawLine(Color(0xFFE0B85A), Offset(basePos.x + 5f * zoom, topY + 2.5f * zoom), Offset(basePos.x + 5f * zoom, topY + 8f * zoom), strokeWidth = (1.3f * zoom).coerceAtLeast(0.8f))
    drawLine(Color(0xFFE0B85A), Offset(basePos.x + 3f * zoom, topY + 5f * zoom), Offset(basePos.x + 7.5f * zoom, topY + 5f * zoom), strokeWidth = (1.2f * zoom).coerceAtLeast(0.8f))
}

private fun DrawScope.drawTorchFlame(
    basePos: Offset,
    zoom: Float,
    timeSec: Float,
    seed: Int,
    warmStrength: Float,
) {
    val f = sin(timeSec * 12f + seed * 3.1f) * 0.5f + 0.5f
    val flameCenter = Offset(basePos.x, basePos.y - 21f * zoom)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFAE42).copy(alpha = (0.45f + f * 0.2f) * warmStrength), Color.Transparent),
            center = flameCenter,
            radius = 18f * zoom,
        ),
        radius = 18f * zoom,
        center = flameCenter,
    )
    drawCircle(Color(0xFFFF8824), radius = (2.6f + f * 0.9f) * zoom, center = flameCenter)
    drawCircle(Color(0xFFFFEE96), radius = (1.4f + f * 0.4f) * zoom, center = Offset(flameCenter.x, flameCenter.y - 0.6f * zoom))
}

private fun DrawScope.drawForgeSparks(
    basePos: Offset,
    zoom: Float,
    timeSec: Float,
    seed: Int,
) {
    for (i in 0..4) {
        val phase = (timeSec * 1.4f + i * 0.2f + seed * 0.1f) % 1f
        val sx = basePos.x - 16f * zoom + sin(phase * 6f + i) * 7f * zoom
        val sy = basePos.y - 16f * zoom - phase * 26f * zoom
        drawCircle(
            color = Color(0xFFFFD56B).copy(alpha = (1f - phase) * 0.9f),
            radius = (1.5f * zoom).coerceAtLeast(0.8f),
            center = Offset(sx, sy),
        )
    }
}

private fun DrawScope.drawChimneySmoke(
    origin: Offset,
    zoom: Float,
    timeSec: Float,
    seed: Int,
    isRain: Boolean,
) {
    val count = if (isRain) 3 else 4
    for (i in 0 until count) {
        val phase = (timeSec * 0.34f + i * 0.25f + seed * 0.13f) % 1f
        val driftX = (phase * 18f + sin(phase * 5f + seed) * 4f) * zoom
        val riseY = phase * 38f * zoom
        val radius = (3.5f + phase * 8.5f) * zoom
        drawCircle(
            color = Color(0xFFCBC4B8).copy(alpha = (1f - phase) * 0.34f),
            radius = radius,
            center = Offset(origin.x + driftX, origin.y - riseY),
        )
    }
}

private fun computeNightFactor(t: Float): Float {
    // 0.0 / 1.0 = midnight, 0.22..0.78 = sunlit / golden sunset
    val distFromNoon = abs(t - 0.48f)
    return ((distFromNoon - 0.26f) / 0.18f).coerceIn(0f, 1f)
}

private fun computeSunsetFactor(t: Float): Float {
    val evening = (1f - abs(t - 0.76f) / 0.14f).coerceIn(0f, 1f)
    val morning = (1f - abs(t - 0.24f) / 0.10f).coerceIn(0f, 1f) * 0.55f
    return maxOf(evening, morning)
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun shadeColor(c: Color, factor: Float): Color = Color(
    red = (c.red * factor).coerceIn(0f, 1f),
    green = (c.green * factor).coerceIn(0f, 1f),
    blue = (c.blue * factor).coerceIn(0f, 1f),
    alpha = c.alpha,
)

private fun multiplyColor(a: Color, b: Color): Color = Color(
    red = (a.red * b.red).coerceIn(0f, 1f),
    green = (a.green * b.green).coerceIn(0f, 1f),
    blue = (a.blue * b.blue).coerceIn(0f, 1f),
    alpha = a.alpha,
)
