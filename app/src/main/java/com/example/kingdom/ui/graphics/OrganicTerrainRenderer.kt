package com.example.kingdom.ui.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.kingdom.core.FallingTreeAnim
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.world.CameraState
import com.example.kingdom.world.IsometricMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Natural organic world renderer for PAADSHAHI:
 * - Soft curved neighbor terrain blending (wet riverbanks, sandy shores, meadow edges)
 * - Animated curling shoreline foam along land/water borders (360° camera-aware)
 * - Seamless connected multi-lobe tar swamps (PITCH_MARSH) with iridescent sheen & bubbling rings
 * - Swaying riverside/lakeside reeds, cattails, tall marsh grass, wetland flowers & water lilies
 * - Rich deterministic ground decals (grass tufts, wildflowers, pebbles, ferns & fallen leaves)
 * - Convincing gravity-eased animated tree felling with wood chips, flying leaves & dust cloud
 */
object OrganicTerrainRenderer {

    private fun isWater(t: TerrainType): Boolean =
        t == TerrainType.WATER || t == TerrainType.LAKE || t == TerrainType.WATERFALL

    private fun hash01(x: Int, y: Int, salt: Int = 0): Float {
        var n = x * 374761393 + y * 668265263 + salt * 2147483647
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return (n and 0xFFFF) / 65535f
    }

    /**
     * Softens abrupt tile edges by painting organic curved transition banks around water,
     * sand, roads, and forests — mathematically locked to the rotated 360° quad vertices.
     */
    fun DrawScope.drawOrganicEdgeBlends(
        tiles: Array<Array<TileData>>,
        mapSize: Int,
        x: Int,
        y: Int,
        tile: TileData,
        pTop: Offset,
        pRight: Offset,
        pBot: Offset,
        pLeft: Offset,
        z: Float,
        tick: Long,
        showFoam: Boolean,
    ) {
        val t = tile.terrain
        val edges = arrayOf(
            Triple(0, -1, pTop to pRight),   // North edge
            Triple(1, 0, pRight to pBot),    // East edge
            Triple(0, 1, pBot to pLeft),     // South edge
            Triple(-1, 0, pLeft to pTop),    // West edge
        )

        for ((dx, dy, seg) in edges) {
            val nx = x + dx
            val ny = y + dy
            if (nx !in 0 until mapSize || ny !in 0 until mapSize) continue
            val nt = tiles[ny][nx].terrain
            if (nt == t) continue
            val a = seg.first
            val b = seg.second
            val midX = (a.x + b.x) * 0.5f
            val midY = (a.y + b.y) * 0.5f
            val cx = (pTop.x + pBot.x) * 0.5f
            val cy = (pTop.y + pBot.y) * 0.5f

            when {
                // Land tile touching water -> wet mud/sand riverbank rim curving organically inward
                !isWater(t) && isWater(nt) && t != TerrainType.BRIDGE -> {
                    val rimCol = if (t == TerrainType.SAND) Color(0x88997745) else Color(0xAA4D4432)
                    val bankPath = Path().apply {
                        moveTo(a.x, a.y)
                        quadraticTo(
                            midX + (cx - midX) * 0.42f,
                            midY + (cy - midY) * 0.42f,
                            b.x,
                            b.y,
                        )
                        lineTo(b.x, b.y)
                    }
                    drawPath(bankPath, color = rimCol, style = Stroke(width = (7.2f * z).coerceAtLeast(3f), cap = StrokeCap.Round))
                    drawPath(bankPath, color = Color(0x667B8C52), style = Stroke(width = (3.4f * z).coerceAtLeast(1.5f), cap = StrokeCap.Round))
                }
                // Water tile touching land -> lighter turquoise shallows + animated white shoreline foam
                isWater(t) && !isWater(nt) && nt != TerrainType.BRIDGE -> {
                    val shallowPath = Path().apply {
                        moveTo(a.x, a.y)
                        quadraticTo(
                            midX + (cx - midX) * 0.45f,
                            midY + (cy - midY) * 0.45f,
                            b.x,
                            b.y,
                        )
                    }
                    drawPath(shallowPath, color = Color(0x445CC4E0), style = Stroke(width = (9.5f * z).coerceAtLeast(3.5f), cap = StrokeCap.Round))
                    if (showFoam) {
                        val pulse = sin(tick * 0.14f + x * 0.8f + y * 0.6f) * 0.5f + 0.5f
                        val foamShift = 0.12f + pulse * 0.18f
                        val foamPath = Path().apply {
                            moveTo(a.x + (cx - a.x) * foamShift, a.y + (cy - a.y) * foamShift)
                            quadraticTo(
                                midX + (cx - midX) * (foamShift + 0.18f),
                                midY + (cy - midY) * (foamShift + 0.18f),
                                b.x + (cx - b.x) * foamShift,
                                b.y + (cy - b.y) * foamShift,
                            )
                        }
                        drawPath(
                            foamPath,
                            color = Color(0xFFEAF8FF).copy(alpha = 0.34f + pulse * 0.38f),
                            style = Stroke(width = (2.2f * z).coerceAtLeast(1f), cap = StrokeCap.Round),
                        )
                    }
                }
                // Grass/fertile encroaching softly onto dirt roads or desert sand
                (t == TerrainType.ROAD || t == TerrainType.SAND) && (nt == TerrainType.GRASS || nt == TerrainType.FERTILE || nt == TerrainType.FOREST) -> {
                    val blendCol = if (nt == TerrainType.FERTILE) Color(0x78487E2E) else Color(0x72598C3C)
                    val turfPath = Path().apply {
                        moveTo(a.x, a.y)
                        quadraticTo(
                            midX + (cx - midX) * 0.34f,
                            midY + (cy - midY) * 0.34f,
                            b.x,
                            b.y,
                        )
                    }
                    drawPath(turfPath, color = blendCol, style = Stroke(width = (6.4f * z).coerceAtLeast(2.4f), cap = StrokeCap.Round))
                }
            }
        }
    }

    /**
     * Renders seamless flowing dark bitumen tar pools across adjacent PITCH_MARSH tiles,
     * with wet mud banks, iridescent oil-slick sheen, popping bubble rings, sulfurous wisps,
     * and dark swamp reeds.
     */
    fun DrawScope.drawSeamlessTarSwamp(
        tiles: Array<Array<TileData>>,
        mapSize: Int,
        x: Int,
        y: Int,
        cx: Float,
        cy: Float,
        cam: CameraState,
        w: Float,
        h: Float,
        z: Float,
        tick: Long,
        showParticles: Boolean,
    ) {
        // Organic outer wet mud bank halo
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xDD221C16), Color(0x88382E22), Color.Transparent),
                center = Offset(cx, cy + 1f * z),
                radius = 30f * z,
            ),
            topLeft = Offset(cx - 32f * z, cy - 16f * z),
            size = Size(64f * z, 34f * z),
        )

        // Bridge lobes seamlessly toward every adjacent PITCH_MARSH tile (360° aware!)
        val cardDirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((dx, dy) in cardDirs) {
            val nx = x + dx
            val ny = y + dy
            if (nx !in 0 until mapSize || ny !in 0 until mapSize) continue
            if (tiles[ny][nx].terrain != TerrainType.PITCH_MARSH) continue
            val nPt = IsometricMath.gridToScreen(nx + 0.5f, ny + 0.5f, cam, w, h)
            val mx = (cx + nPt.x) * 0.5f
            val my = (cy + nPt.y) * 0.5f
            drawLine(
                color = Color(0xFF14151C),
                start = Offset(cx, cy),
                end = Offset(mx, my),
                strokeWidth = 24f * z,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0x6640536E),
                start = Offset(cx, cy - 1.5f * z),
                end = Offset(mx, my - 1.5f * z),
                strokeWidth = 6f * z,
                cap = StrokeCap.Round,
            )
        }

        // Core irregular curved multi-lobe obsidian bitumen pool
        val wobA = (hash01(x, y, 1) - 0.5f) * 6f * z
        val wobB = (hash01(x, y, 2) - 0.5f) * 4f * z
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFF07080B), Color(0xFF151821), Color(0xFF282628)),
                center = Offset(cx - 3f * z, cy - 1f * z),
                radius = 22f * z,
            ),
            topLeft = Offset(cx - 21f * z + wobA * 0.4f, cy - 10f * z + wobB * 0.4f),
            size = Size(42f * z, 21f * z),
        )
        // Secondary connected satellite lobe
        val satX = cx + (if ((x + y) % 2 == 0) 13f else -14f) * z + wobA * 0.5f
        val satY = cy + (if (x % 2 == 0) -4f else 4.5f) * z
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFF090A0E), Color(0xFF22232B)),
                center = Offset(satX, satY),
                radius = 9f * z,
            ),
            topLeft = Offset(satX - 10f * z, satY - 5.2f * z),
            size = Size(20f * z, 10.4f * z),
        )

        // Glossy iridescent oil-slick sheen shimmer (blue-violet-amber arc shift)
        val sheenShift = sin(tick * 0.08f + x * 0.9f + y * 0.7f) * 2.5f * z
        drawArc(
            color = Color(0x995B82B0),
            startAngle = 190f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(cx - 14f * z + sheenShift * 0.4f, cy - 6.5f * z),
            size = Size(24f * z, 11f * z),
            style = Stroke(width = 1.6f * z, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0x888463A6),
            startAngle = 20f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(cx - 9f * z - sheenShift * 0.3f, cy - 4.2f * z),
            size = Size(22f * z, 10f * z),
            style = Stroke(width = 1.3f * z, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0x998FC4D4),
            startAngle = 215f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx - 7f * z, cy - 5.0f * z),
            size = Size(12f * z, 6f * z),
            style = Stroke(width = 1.1f * z, cap = StrokeCap.Round),
        )

        // Expanding animated tar bubbles + subtle sulfurous wisp
        if (showParticles) {
            for (bIdx in 0..1) {
                val bp = (tick * (0.075f + bIdx * 0.025f) + x * 0.43f + y * 0.61f + bIdx * 0.5f) % 1f
                val bx = cx + sin(x * 2.1f + y + bIdx * 2.7f) * 9f * z
                val by = cy + cos(x + y * 1.7f + bIdx * 1.9f) * 3.8f * z
                if (bp < 0.65f) {
                    val r = (1.5f + bp * 4.2f) * z
                    drawCircle(color = Color(0xFF1A1D26), radius = r, center = Offset(bx, by - bp * 1.4f * z))
                    drawCircle(color = Color(0xAA9CB4D4), radius = r * 0.36f, center = Offset(bx - r * 0.28f, by - r * 0.32f - bp * 1.4f * z))
                } else {
                    val rp = (bp - 0.65f) / 0.35f
                    drawOval(
                        color = Color(0xFF8AA5C7).copy(alpha = (1f - rp) * 0.78f),
                        topLeft = Offset(bx - (3f + rp * 7.5f) * z, by - (1.5f + rp * 3.6f) * z),
                        size = Size((6f + rp * 15f) * z, (3f + rp * 7.2f) * z),
                        style = Stroke(width = 1.3f * z),
                    )
                }
                if (bIdx == 0 && bp < 0.55f) {
                    drawCircle(
                        color = Color(0xFF3E444F).copy(alpha = (0.55f - bp) * 0.45f),
                        radius = (3.2f + bp * 6.5f) * z,
                        center = Offset(bx + sin(bp * 7f) * 4f * z, by - (5f + bp * 20f) * z),
                    )
                }
            }
        }

        // Swamp edge reeds framing non-tar outer perimeter
        if (z > 0.52f) {
            val sway = sin(tick * 0.08f + x * 1.1f + y * 0.9f) * 2.2f * z
            val reedPts = listOf(-19f to -2f, 17f to -3f, -13f to 7f, 13f to 6f)
            for ((idx, pt) in reedPts.withIndex()) {
                val rx = cx + pt.first * z
                val ry = cy + pt.second * z
                val rh = (9.5f + (idx % 2) * 3.2f) * z
                drawLine(Color(0xFF475029), Offset(rx, ry), Offset(rx + sway, ry - rh), strokeWidth = 1.3f * z, cap = StrokeCap.Round)
                if (idx % 2 == 0) {
                    drawOval(
                        color = Color(0xFF5A371E),
                        topLeft = Offset(rx + sway - 1.6f * z, ry - rh - 2.6f * z),
                        size = Size(3.2f * z, 4.4f * z),
                    )
                }
            }
        }
    }

    /**
     * Swaying riverside/lakeside reeds, cattails, tall marsh grass & wetland flowers along land tiles
     * bordering water, plus gentle floating water lilies on shallow water tiles adjacent to land.
     */
    fun DrawScope.drawShorelineVegetation(
        tiles: Array<Array<TileData>>,
        mapSize: Int,
        x: Int,
        y: Int,
        tile: TileData,
        cx: Float,
        cy: Float,
        z: Float,
        tick: Long,
    ) {
        if (z < 0.50f) return
        val t = tile.terrain
        val touchesWater = hasCardinalNeighbor(tiles, mapSize, x, y) { isWater(it) }
        val touchesLand = hasCardinalNeighbor(tiles, mapSize, x, y) { !isWater(it) && it != TerrainType.BRIDGE }

        if (isWater(t) && touchesLand) {
            // Floating water lily pads with occasional pale pink/ivory lotus blossoms
            if (hash01(x, y, 11) > 0.42f) {
                val bob = sin(tick * 0.09f + x * 1.3f + y * 0.9f) * 1.1f * z
                val lx = cx + (hash01(x, y, 12) - 0.5f) * 18f * z
                val ly = cy + (hash01(x, y, 13) - 0.5f) * 8f * z + bob
                drawOval(Color(0xFF2D6E32), Offset(lx - 5.2f * z, ly - 2.8f * z), Size(10.4f * z, 5.6f * z))
                drawOval(Color(0xFF4E9E47), Offset(lx - 4.4f * z, ly - 2.4f * z), Size(7.8f * z, 4.2f * z))
                // Small notch wedge on lily pad
                drawLine(Color(0xFF225C8C), Offset(lx, ly), Offset(lx + 4.8f * z, ly - 1.2f * z), strokeWidth = 1.4f * z)
                if (hash01(x, y, 14) > 0.48f) {
                    drawCircle(Color(0xFFFFDCE5), radius = 2.0f * z, center = Offset(lx - 0.8f * z, ly - 1.4f * z))
                    drawCircle(Color(0xFFFFE57F), radius = 0.9f * z, center = Offset(lx - 0.8f * z, ly - 1.4f * z))
                }
            }
            return
        }

        if (!touchesWater || t == TerrainType.BRIDGE || t == TerrainType.ROAD || t == TerrainType.MOUNTAIN) return

        val sway = sin(tick * 0.09f + x * 0.8f + y * 0.7f) * 2.8f * z
        val clusterCount = if (t == TerrainType.SAND) 2 else 3
        for (i in 0 until clusterCount) {
            val h1 = hash01(x, y, 20 + i * 3)
            val h2 = hash01(x, y, 21 + i * 3)
            val bx = cx + (h1 - 0.5f) * 30f * z
            val by = cy + (h2 - 0.5f) * 14f * z
            val reedH = (11f + (i % 2) * 4.5f) * z
            val bladeCol = if (i % 2 == 0) Color(0xFF4A7831) else Color(0xFF6B9943)

            // 3 curved blades per clump
            for (blade in -1..1) {
                val tipX = bx + blade * 3.8f * z + sway * (0.75f + blade * 0.15f)
                val tipY = by - reedH + kotlin.math.abs(blade) * 2.0f * z
                drawLine(bladeCol, Offset(bx, by), Offset(tipX, tipY), strokeWidth = 1.4f * z, cap = StrokeCap.Round)
            }
            // Cattail brown velvety head on center blade
            if (i != 1 && t != TerrainType.SAND) {
                val cxTip = bx + sway * 0.75f
                val cyTip = by - reedH
                drawOval(
                    color = Color(0xFF5E391F),
                    topLeft = Offset(cxTip - 1.6f * z, cyTip - 2.6f * z),
                    size = Size(3.2f * z, 4.8f * z),
                )
            }
            // Occasional tiny blue/white wetland wildflower
            if (i == 2 && hash01(x, y, 33) > 0.45f) {
                val fx = bx + 4.5f * z + sway * 0.4f
                val fy = by - 5.2f * z
                drawCircle(Color(0xFF8ECAF0), radius = 1.7f * z, center = Offset(fx, fy))
                drawCircle(Color(0xFFFFF2B2), radius = 0.7f * z, center = Offset(fx, fy))
            }
        }
    }

    /**
     * Subtle deterministic meadow wildflowers, swaying grass tufts, pebbles, ferns & fallen leaves
     * enhancing ground texture richness without cluttering tactical readability.
     */
    fun DrawScope.drawGroundDecals(
        x: Int,
        y: Int,
        tile: TileData,
        cx: Float,
        cy: Float,
        z: Float,
        tick: Long,
        hasBuilding: Boolean,
    ) {
        if (hasBuilding || z < 0.56f) return
        val t = tile.terrain
        if (t != TerrainType.GRASS && t != TerrainType.FERTILE && t != TerrainType.ROAD && t != TerrainType.SAND) return

        val roll = hash01(x, y, 50)
        if (roll < 0.42f) return
        val ox = (hash01(x, y, 51) - 0.5f) * 26f * z
        val oy = (hash01(x, y, 52) - 0.5f) * 11f * z
        val gx = cx + ox
        val gy = cy + oy
        val sway = sin(tick * 0.08f + x * 0.6f + y * 0.9f) * 1.4f * z

        when (t) {
            TerrainType.GRASS, TerrainType.FERTILE -> {
                if (roll > 0.76f) {
                    // Wildflower clump (poppy / daisy / buttercup / cornflower)
                    val petal = when ((x * 7 + y * 13) and 3) {
                        0 -> Color(0xFFF5F3E8)
                        1 -> Color(0xFFF2C94C)
                        2 -> Color(0xFFE05245)
                        else -> Color(0xFF8EB8ED)
                    }
                    for (fi in 0..2) {
                        val fx = gx + (fi - 1) * 4.4f * z + sway * 0.35f
                        val fy = gy + (if (fi == 1) -2.2f else 1.1f) * z
                        drawLine(Color(0xFF346326), Offset(fx, fy + 2.5f * z), Offset(fx, fy), strokeWidth = 0.9f * z)
                        drawCircle(petal, radius = 1.6f * z, center = Offset(fx, fy))
                        drawCircle(Color(0xFFFFE57F), radius = 0.6f * z, center = Offset(fx, fy))
                    }
                } else {
                    // Swaying grass blade tuft
                    val col = if (t == TerrainType.FERTILE) Color(0xFF3F7D28) else Color(0xFF568D37)
                    drawLine(col, Offset(gx, gy), Offset(gx - 2.6f * z + sway, gy - 5.2f * z), strokeWidth = 1.15f * z, cap = StrokeCap.Round)
                    drawLine(col, Offset(gx, gy), Offset(gx + sway, gy - 6.6f * z), strokeWidth = 1.15f * z, cap = StrokeCap.Round)
                    drawLine(col, Offset(gx, gy), Offset(gx + 2.8f * z + sway, gy - 4.8f * z), strokeWidth = 1.15f * z, cap = StrokeCap.Round)
                }
            }
            TerrainType.ROAD -> {
                // Small worn cobblestone / pebbles along dirt trade road
                drawOval(Color(0x886E5E48), Offset(gx - 2.8f * z, gy - 1.2f * z), Size(5.6f * z, 2.8f * z))
                drawOval(Color(0x88B8A78D), Offset(gx + 4.2f * z, gy + 0.5f * z), Size(3.6f * z, 1.9f * z))
            }
            TerrainType.SAND -> {
                // Subtle wind-swept sand ripple crest + tiny desert pebble
                drawArc(
                    color = Color(0x44FFF0C2),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(gx - 8f * z, gy - 3f * z),
                    size = Size(16f * z, 6f * z),
                    style = Stroke(width = 1.2f * z, cap = StrokeCap.Round),
                )
            }
            else -> {}
        }
    }

    /**
     * Renders a convincing felled tree animation: trunk pivots around its root base with
     * gravity-eased acceleration (`t²`), subtle ground bounce, flying wood chips, tumbling
     * foliage leaves, and expanding landing dust cloud.
     */
    fun DrawScope.drawFallingTree(
        anim: FallingTreeAnim,
        treeSprite: ImageBitmap,
        cx: Float,
        cy: Float,
        drawW: Int,
        drawH: Int,
        z: Float,
    ) {
        val t = anim.progress.coerceIn(0f, 1f)
        val dir = if (anim.fallRight) 1f else -1f

        // Gravity acceleration -> impact at 0.84 -> subtle rebound bounce
        val angleDeg = when {
            t < 0.84f -> {
                val u = t / 0.84f
                dir * (u * u) * 89f
            }
            else -> {
                val u = (t - 0.84f) / 0.16f
                dir * (89f - sin(u * PI).toFloat() * 9.5f)
            }
        }
        val fadeOut = if (t > 0.72f) (1f - (t - 0.72f) / 0.28f).coerceIn(0f, 1f) else 1f
        val pivotX = cx
        val pivotY = cy + 6f * z

        // Expanding soft contact shadow swinging toward the fall side
        drawOval(
            color = Color(0x44120D08).copy(alpha = fadeOut * 0.6f),
            topLeft = Offset(cx - 12f * z + dir * t * 24f * z, cy - 3f * z),
            size = Size((24f + t * 34f) * z, 11f * z),
        )

        withTransform({
            rotate(degrees = angleDeg, pivot = Offset(pivotX, pivotY))
        }) {
            drawImage(
                image = treeSprite,
                dstOffset = IntOffset((cx - drawW * 0.5f).roundToInt(), (pivotY - drawH * 0.76f).roundToInt()),
                dstSize = IntSize(drawW, drawH),
                alpha = fadeOut,
                filterQuality = FilterQuality.High,
            )
        }

        // Flying wood chips bursting from axe notch near start of fall
        if (t < 0.55f) {
            val ct = t / 0.55f
            for (i in 0..4) {
                val ang = -0.3f - i * 0.55f + (if (anim.fallRight) 3.1f else 0f)
                val dist = (8f + ct * 24f) * z
                val wx = pivotX + cos(ang) * dist
                val wy = pivotY - 10f * z + sin(ang) * dist + ct * ct * 18f * z
                drawOval(
                    color = Color(0xFFD9A668).copy(alpha = 1f - ct),
                    topLeft = Offset(wx - 2.0f * z, wy - 1.1f * z),
                    size = Size(4.0f * z, 2.2f * z),
                )
            }
        }

        // Tumbling canopy leaves released mid-fall
        val leafCol = if (anim.variant == 2) Color(0xFFEBA238) else Color(0xFF5CA844)
        for (i in 0..5) {
            val lx = pivotX + dir * (12f + i * 7.5f) * z * t + sin(t * 9f + i * 1.4f) * 6f * z
            val ly = pivotY - (34f - t * 30f + i * 3.5f) * z + sin(t * 6f + i) * 4f * z
            drawOval(
                color = leafCol.copy(alpha = (1f - t * 0.85f).coerceIn(0f, 0.9f)),
                topLeft = Offset(lx - 2.4f * z, ly - 1.3f * z),
                size = Size(4.8f * z, 2.6f * z),
            )
        }

        // Impact dust cloud puff as trunk hits the earth
        if (t > 0.72f) {
            val dt = ((t - 0.72f) / 0.28f).coerceIn(0f, 1f)
            val ix = pivotX + dir * 32f * z
            val iy = pivotY + 2f * z
            for (k in -2..2) {
                val r = (5f + dt * 12f - kotlin.math.abs(k) * 1.5f) * z
                drawCircle(
                    color = Color(0xFFCBBBA1).copy(alpha = (1f - dt) * 0.58f),
                    radius = r.coerceAtLeast(1f),
                    center = Offset(ix + k * 9f * z * dt, iy - dt * 8f * z),
                )
            }
        }
    }

    private fun hasCardinalNeighbor(
        tiles: Array<Array<TileData>>,
        mapSize: Int,
        x: Int,
        y: Int,
        predicate: (TerrainType) -> Boolean,
    ): Boolean {
        if (y - 1 >= 0 && predicate(tiles[y - 1][x].terrain)) return true
        if (y + 1 < mapSize && predicate(tiles[y + 1][x].terrain)) return true
        if (x - 1 >= 0 && predicate(tiles[y][x - 1].terrain)) return true
        if (x + 1 < mapSize && predicate(tiles[y][x + 1].terrain)) return true
        return false
    }
}
