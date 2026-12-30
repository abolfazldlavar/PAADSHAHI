package com.example.kingdom.ui.graphics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.world.CameraState
import com.example.kingdom.world.IsometricMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure 4-bit cardinal neighbor auto-tiling and seamless 360°-aware fortification renderer
 * for stone walls, wooden palisades, corners, T-junctions, 4-way crossings, endpoints,
 * tower links, and animated gatehouses.
 *
 * Bitmask layout:
 * - NORTH (0, -1) = 1
 * - EAST  (1,  0) = 2
 * - SOUTH (0, +1) = 4
 * - WEST  (-1, 0) = 8
 */
object WallAutoTiler {
    const val BIT_NORTH = 1
    const val BIT_EAST = 2
    const val BIT_SOUTH = 4
    const val BIT_WEST = 8

    enum class WallShape {
        ISOLATED,
        END_N, END_E, END_S, END_W,
        STRAIGHT_NS, STRAIGHT_EW,
        CORNER_NE, CORNER_ES, CORNER_SW, CORNER_WN,
        T_NES, T_ESW, T_SWN, T_WNE,
        CROSS,
    }

    data class NeighborLink(
        val bit: Int,
        val dx: Int,
        val dy: Int,
        val nx: Int,
        val ny: Int,
        val neighborType: BuildingType,
    )

    fun isWoodFort(type: BuildingType): Boolean = when (type) {
        BuildingType.WOOD_WALL,
        BuildingType.WOOD_TOWER,
        BuildingType.WOOD_GATE,
        BuildingType.WOOD_STAIRS,
        -> true
        else -> false
    }

    fun isStraightWall(type: BuildingType): Boolean =
        type == BuildingType.WALL || type == BuildingType.WOOD_WALL

    fun isTower(type: BuildingType): Boolean = when (type) {
        BuildingType.WATCHTOWER,
        BuildingType.ROUND_TOWER,
        BuildingType.SQUARE_TOWER,
        BuildingType.WOOD_TOWER,
        -> true
        else -> false
    }

    fun connectsTo(a: BuildingEntity, b: BuildingEntity): Boolean =
        a.faction == b.faction &&
            BuildingCatalog.isFortification(a.type) &&
            BuildingCatalog.isFortification(b.type)

    fun computeMask(
        buildingsByCoord: Map<Int, BuildingEntity>,
        mapSize: Int,
        x: Int,
        y: Int,
        faction: Faction,
    ): Int {
        var mask = 0
        if (y - 1 >= 0) {
            val nb = buildingsByCoord[(y - 1) * mapSize + x]
            if (nb != null && nb.faction == faction && BuildingCatalog.isFortification(nb.type)) mask = mask or BIT_NORTH
        }
        if (x + 1 < mapSize) {
            val nb = buildingsByCoord[y * mapSize + (x + 1)]
            if (nb != null && nb.faction == faction && BuildingCatalog.isFortification(nb.type)) mask = mask or BIT_EAST
        }
        if (y + 1 < mapSize) {
            val nb = buildingsByCoord[(y + 1) * mapSize + x]
            if (nb != null && nb.faction == faction && BuildingCatalog.isFortification(nb.type)) mask = mask or BIT_SOUTH
        }
        if (x - 1 >= 0) {
            val nb = buildingsByCoord[y * mapSize + (x - 1)]
            if (nb != null && nb.faction == faction && BuildingCatalog.isFortification(nb.type)) mask = mask or BIT_WEST
        }
        return mask
    }

    fun computeMaskFromList(
        buildings: List<BuildingEntity>,
        x: Int,
        y: Int,
        faction: Faction,
    ): Int {
        var mask = 0
        for (b in buildings) {
            if (b.faction != faction || !BuildingCatalog.isFortification(b.type)) continue
            when {
                b.x == x && b.y == y - 1 -> mask = mask or BIT_NORTH
                b.x == x + 1 && b.y == y -> mask = mask or BIT_EAST
                b.x == x && b.y == y + 1 -> mask = mask or BIT_SOUTH
                b.x == x - 1 && b.y == y -> mask = mask or BIT_WEST
            }
        }
        return mask
    }

    fun classifyShape(mask: Int): WallShape = when (mask and 0xF) {
        0 -> WallShape.ISOLATED
        BIT_NORTH -> WallShape.END_N
        BIT_EAST -> WallShape.END_E
        BIT_SOUTH -> WallShape.END_S
        BIT_WEST -> WallShape.END_W
        BIT_NORTH or BIT_SOUTH -> WallShape.STRAIGHT_NS
        BIT_EAST or BIT_WEST -> WallShape.STRAIGHT_EW
        BIT_NORTH or BIT_EAST -> WallShape.CORNER_NE
        BIT_EAST or BIT_SOUTH -> WallShape.CORNER_ES
        BIT_SOUTH or BIT_WEST -> WallShape.CORNER_SW
        BIT_WEST or BIT_NORTH -> WallShape.CORNER_WN
        BIT_NORTH or BIT_EAST or BIT_SOUTH -> WallShape.T_NES
        BIT_EAST or BIT_SOUTH or BIT_WEST -> WallShape.T_ESW
        BIT_SOUTH or BIT_WEST or BIT_NORTH -> WallShape.T_SWN
        BIT_WEST or BIT_NORTH or BIT_EAST -> WallShape.T_WNE
        else -> WallShape.CROSS
    }

    fun collectLinks(
        buildingsByCoord: Map<Int, BuildingEntity>,
        mapSize: Int,
        bld: BuildingEntity,
    ): List<NeighborLink> {
        val out = ArrayList<NeighborLink>(4)
        val dirs = arrayOf(
            Triple(BIT_NORTH, 0, -1),
            Triple(BIT_EAST, 1, 0),
            Triple(BIT_SOUTH, 0, 1),
            Triple(BIT_WEST, -1, 0),
        )
        for ((bit, dx, dy) in dirs) {
            val nx = bld.x + dx
            val ny = bld.y + dy
            if (nx !in 0 until mapSize || ny !in 0 until mapSize) continue
            val nb = buildingsByCoord[ny * mapSize + nx] ?: continue
            if (connectsTo(bld, nb)) {
                out.add(NeighborLink(bit, dx, dy, nx, ny, nb.type))
            }
        }
        return out
    }

    private data class Palette(
        val bodyLight: Color,
        val bodyMid: Color,
        val bodyDark: Color,
        val topWalk: Color,
        val topTrim: Color,
        val mortar: Color,
        val accent: Color,
    )

    private fun paletteFor(isWood: Boolean, faction: Faction): Palette = when {
        isWood -> Palette(
            bodyLight = Color(0xFF9C6B3D),
            bodyMid = Color(0xFF7D522D),
            bodyDark = Color(0xFF4F321A),
            topWalk = Color(0xFFB58551),
            topTrim = Color(0xFFD1A46E),
            mortar = Color(0x88361E0D),
            accent = if (faction == Faction.ENEMY) Color(0xFF9E2B25) else Color(0xFF2E6B9E),
        )
        faction == Faction.ENEMY -> Palette(
            bodyLight = Color(0xFF787075),
            bodyMid = Color(0xFF5A5258),
            bodyDark = Color(0xFF393338),
            topWalk = Color(0xFF8C8489),
            topTrim = Color(0xFFAFA8AD),
            mortar = Color(0x88211C20),
            accent = Color(0xFFB82B24),
        )
        else -> Palette(
            bodyLight = Color(0xFFD8CCB4),
            bodyMid = Color(0xFFB0A38B),
            bodyDark = Color(0xFF786E5C),
            topWalk = Color(0xFFE5DAC4),
            topTrim = Color(0xFFF3ECDD),
            mortar = Color(0x884A4235),
            accent = Color(0xFF2B679E),
        )
    }

    /**
     * Renders a fully seamless, thick, extruded 3D isometric wall tile with auto-tiled wings,
     * battlement crenellations, ashlar masonry courses (or timber palisade stakes), ground AO,
     * and unified corner/T/4-way/endpoint bastion caps — correct across all 360° camera angles.
     */
    fun DrawScope.drawSeamlessWall(
        bld: BuildingEntity,
        mask: Int,
        links: List<NeighborLink>,
        cx: Float,
        cy: Float,
        cam: CameraState,
        w: Float,
        h: Float,
        z: Float,
        sampleElevPx: (Float, Float) -> Float,
        alpha: Float = 1f,
        isPreview: Boolean = false,
        previewValid: Boolean = true,
    ) {
        val isWood = isWoodFort(bld.type)
        val pal = paletteFor(isWood, bld.faction)
        val shape = classifyShape(mask)
        val wallH = (if (isWood) 20.5f else 25.0f) * z
        val halfThick = (if (isWood) 6.2f else 7.6f) * z
        val bodyAlpha = if (isPreview) 0.72f else alpha

        // Ground contact AO shadow ring around the center junction
        if (!isPreview) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55120D08), Color.Transparent),
                    center = Offset(cx + 3f * z, cy + 2f * z),
                    radius = 22f * z,
                ),
                topLeft = Offset(cx - 19f * z, cy - 8f * z),
                size = Size(44f * z, 20f * z),
            )
        }

        // Compute screen-space midpoints for each connected cardinal neighbor and sort back-to-front
        data class Wing(
            val link: NeighborLink,
            val midX: Float,
            val midY: Float,
            val dirX: Float,
            val dirY: Float,
            val perpX: Float,
            val perpY: Float,
            val segLen: Float,
        )

        val wings = links.mapNotNull { link ->
            val nScreen = IsometricMath.gridToScreen(link.nx + 0.5f, link.ny + 0.5f, cam, w, h)
            val nElev = sampleElevPx(link.nx + 0.5f, link.ny + 0.5f)
            val mx = (cx + nScreen.x) * 0.5f
            val my = (cy + (nScreen.y - nElev)) * 0.5f
            val vx = mx - cx
            val vy = my - cy
            val len = hypot(vx, vy)
            if (len < 0.5f) return@mapNotNull null
            // Isometric perpendicular slightly flattened vertically for authentic 2:1 ground thickness
            val ux = vx / len
            val uy = vy / len
            var px = -uy
            var py = ux * 0.55f
            val plen = hypot(px, py).coerceAtLeast(0.01f)
            px /= plen
            py /= plen
            Wing(link, mx, my, ux, uy, px, py, len)
        }.sortedBy { it.midY }

        // Draw back wings first, then core pillar, then front wings so joins never tear
        val backWings = wings.filter { it.midY <= cy }
        val frontWings = wings.filter { it.midY > cy }

        fun drawWing(wing: Wing) {
            val ht = halfThick
            val b0 = Offset(cx - wing.perpX * ht, cy - wing.perpY * ht)
            val b1 = Offset(cx + wing.perpX * ht, cy + wing.perpY * ht)
            val b2 = Offset(wing.midX + wing.perpX * ht, wing.midY + wing.perpY * ht)
            val b3 = Offset(wing.midX - wing.perpX * ht, wing.midY - wing.perpY * ht)

            val t0 = Offset(b0.x, b0.y - wallH)
            val t1 = Offset(b1.x, b1.y - wallH)
            val t2 = Offset(b2.x, b2.y - wallH)
            val t3 = Offset(b3.x, b3.y - wallH)

            // Soft base AO shadow along ground footprint
            if (!isPreview) {
                val aoPath = Path().apply {
                    moveTo(b0.x, b0.y + 2.2f * z)
                    lineTo(b1.x, b1.y + 2.2f * z)
                    lineTo(b2.x, b2.y + 2.2f * z)
                    lineTo(b3.x, b3.y + 2.2f * z)
                    close()
                }
                drawPath(aoPath, color = Color(0x3D120D08))
            }

            // Pick front-most side face(s) deterministically using screen Y
            val faceAColor = if (wing.perpY >= 0f) pal.bodyLight else pal.bodyDark
            val faceBColor = if (wing.perpY >= 0f) pal.bodyDark else pal.bodyLight
            val sideA = Path().apply {
                moveTo(b0.x, b0.y); lineTo(b3.x, b3.y); lineTo(t3.x, t3.y); lineTo(t0.x, t0.y); close()
            }
            val sideB = Path().apply {
                moveTo(b1.x, b1.y); lineTo(b2.x, b2.y); lineTo(t2.x, t2.y); lineTo(t1.x, t1.y); close()
            }

            // Paint rear face first, front face second for clean occlusion
            if (b0.y + b3.y < b1.y + b2.y) {
                drawWallFace(sideA, faceAColor, isWood, b0, b3, wallH, z, pal, bodyAlpha)
                drawWallFace(sideB, faceBColor, isWood, b1, b2, wallH, z, pal, bodyAlpha)
            } else {
                drawWallFace(sideB, faceBColor, isWood, b1, b2, wallH, z, pal, bodyAlpha)
                drawWallFace(sideA, faceAColor, isWood, b0, b3, wallH, z, pal, bodyAlpha)
            }

            // Outer cap face if neighbor is a gate/tower/missing seam
            val endFace = Path().apply {
                moveTo(b3.x, b3.y); lineTo(b2.x, b2.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
            }
            drawPath(endFace, color = pal.bodyMid.copy(alpha = bodyAlpha))

            // Parapet walkway top deck
            val topPath = Path().apply {
                moveTo(t0.x, t0.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
            }
            val topColor = if (isPreview) {
                if (previewValid) Color(0xFF7BE082) else Color(0xFFFF7A6E)
            } else pal.topWalk
            drawPath(topPath, color = topColor.copy(alpha = bodyAlpha))
            drawPath(topPath, color = pal.mortar.copy(alpha = bodyAlpha * 0.7f), style = Stroke(width = (0.9f * z).coerceAtLeast(0.7f)))

            // Battlement merlons (stone) or sharpened palisade tips (wood) along both parapet rims
            if (isWood) {
                val stakeCount = 3
                for (i in 1..stakeCount) {
                    val f = i / (stakeCount + 1f)
                    val sx = t0.x + (t3.x - t0.x) * f
                    val sy = t0.y + (t3.y - t0.y) * f
                    drawPalisadeTip(sx, sy, z, pal.topTrim, pal.bodyDark, bodyAlpha)
                    val sx2 = t1.x + (t2.x - t1.x) * f
                    val sy2 = t1.y + (t2.y - t1.y) * f
                    drawPalisadeTip(sx2, sy2, z, pal.topTrim, pal.bodyDark, bodyAlpha)
                }
            } else {
                // Stone crenels at 0.5 along both rims
                val m1x = (t0.x + t3.x) * 0.5f
                val m1y = (t0.y + t3.y) * 0.5f
                drawMerlon(m1x, m1y, 3.6f * z, 4.4f * z, pal.bodyLight, pal.bodyDark, pal.topTrim, bodyAlpha)
                val m2x = (t1.x + t2.x) * 0.5f
                val m2y = (t1.y + t2.y) * 0.5f
                drawMerlon(m2x, m2y, 3.6f * z, 4.4f * z, pal.bodyLight, pal.bodyDark, pal.topTrim, bodyAlpha)
            }
        }

        for (wng in backWings) drawWing(wng)

        // Central seamless junction bastion / buttress pillar so corners, T-junctions & 4-way crosses lock solidly
        val coreScale = when (shape) {
            WallShape.ISOLATED -> 1.15f
            WallShape.END_N, WallShape.END_E, WallShape.END_S, WallShape.END_W -> 1.18f
            WallShape.CORNER_NE, WallShape.CORNER_ES, WallShape.CORNER_SW, WallShape.CORNER_WN -> 1.24f
            WallShape.T_NES, WallShape.T_ESW, WallShape.T_SWN, WallShape.T_WNE -> 1.26f
            WallShape.CROSS -> 1.32f
            WallShape.STRAIGHT_NS, WallShape.STRAIGHT_EW -> 1.02f
        }
        drawJunctionPillar(
            cx = cx,
            cy = cy,
            halfW = halfThick * coreScale * 1.18f,
            halfH = halfThick * coreScale * 0.68f,
            wallH = wallH,
            isWood = isWood,
            shape = shape,
            pal = pal,
            z = z,
            alpha = bodyAlpha,
            isPreview = isPreview,
            previewValid = previewValid,
        )

        for (wng in frontWings) drawWing(wng)
    }

    private fun DrawScope.drawWallFace(
        facePath: Path,
        baseColor: Color,
        isWood: Boolean,
        bStart: Offset,
        bEnd: Offset,
        wallH: Float,
        z: Float,
        pal: Palette,
        alpha: Float,
    ) {
        drawPath(facePath, color = baseColor.copy(alpha = alpha))
        if (isWood) {
            // Vertical sharpened log planks + dark iron-nailed crossbeam
            val logs = 3
            for (i in 1 until logs) {
                val f = i / logs.toFloat()
                val lx = bStart.x + (bEnd.x - bStart.x) * f
                val ly = bStart.y + (bEnd.y - bStart.y) * f
                drawLine(
                    color = pal.mortar.copy(alpha = alpha),
                    start = Offset(lx, ly),
                    end = Offset(lx, ly - wallH),
                    strokeWidth = (1.1f * z).coerceAtLeast(0.8f),
                )
            }
            // Horizontal binding timber beam
            val beamFrac = 0.58f
            drawLine(
                color = pal.bodyDark.copy(alpha = alpha * 0.9f),
                start = Offset(bStart.x, bStart.y - wallH * beamFrac),
                end = Offset(bEnd.x, bEnd.y - wallH * beamFrac),
                strokeWidth = (2.1f * z).coerceAtLeast(1.2f),
            )
        } else {
            // Horizontal ashlar limestone mortar courses + alternating vertical brick joints
            val courses = 3
            for (row in 1..courses) {
                val f = row / (courses + 1f)
                val yOff = wallH * f
                drawLine(
                    color = pal.mortar.copy(alpha = alpha * 0.72f),
                    start = Offset(bStart.x, bStart.y - yOff),
                    end = Offset(bEnd.x, bEnd.y - yOff),
                    strokeWidth = (0.9f * z).coerceAtLeast(0.6f),
                )
                val jointF = if (row % 2 == 0) 0.35f else 0.65f
                val jx = bStart.x + (bEnd.x - bStart.x) * jointF
                val jy = bStart.y + (bEnd.y - bStart.y) * jointF
                drawLine(
                    color = pal.mortar.copy(alpha = alpha * 0.55f),
                    start = Offset(jx, jy - yOff),
                    end = Offset(jx, jy - yOff + wallH / (courses + 1f)),
                    strokeWidth = (0.8f * z).coerceAtLeast(0.55f),
                )
            }
        }
        // Subtle base ground dirt shadow gradient strip
        drawLine(
            color = Color(0x48140F0A).copy(alpha = alpha * 0.45f),
            start = bStart,
            end = bEnd,
            strokeWidth = (2.6f * z).coerceAtLeast(1.2f),
        )
    }

    private fun DrawScope.drawJunctionPillar(
        cx: Float,
        cy: Float,
        halfW: Float,
        halfH: Float,
        wallH: Float,
        isWood: Boolean,
        shape: WallShape,
        pal: Palette,
        z: Float,
        alpha: Float,
        isPreview: Boolean,
        previewValid: Boolean,
    ) {
        val left = Path().apply {
            moveTo(cx - halfW, cy)
            lineTo(cx, cy + halfH)
            lineTo(cx, cy + halfH - wallH)
            lineTo(cx - halfW, cy - wallH)
            close()
        }
        val right = Path().apply {
            moveTo(cx + halfW, cy)
            lineTo(cx, cy + halfH)
            lineTo(cx, cy + halfH - wallH)
            lineTo(cx + halfW, cy - wallH)
            close()
        }
        val top = Path().apply {
            moveTo(cx, cy - halfH - wallH)
            lineTo(cx + halfW, cy - wallH)
            lineTo(cx, cy + halfH - wallH)
            lineTo(cx - halfW, cy - wallH)
            close()
        }
        drawPath(left, color = pal.bodyLight.copy(alpha = alpha))
        drawPath(right, color = pal.bodyDark.copy(alpha = alpha))
        // Subtle mortar lines on junction stone face
        if (!isWood) {
            for (r in 1..2) {
                val yo = wallH * (r / 3f)
                drawLine(pal.mortar.copy(alpha = alpha * 0.65f), Offset(cx - halfW, cy - yo), Offset(cx, cy + halfH - yo), strokeWidth = 0.85f * z)
                drawLine(pal.mortar.copy(alpha = alpha * 0.65f), Offset(cx, cy + halfH - yo), Offset(cx + halfW, cy - yo), strokeWidth = 0.85f * z)
            }
        }
        val topCol = if (isPreview) (if (previewValid) Color(0xFF7BE082) else Color(0xFFFF7A6E)) else pal.topWalk
        drawPath(top, color = topCol.copy(alpha = alpha))
        drawPath(top, color = pal.mortar.copy(alpha = alpha * 0.6f), style = Stroke(width = 0.9f * z))

        // Corner/endpoint/cross architectural cap (battlement merlons or timber corner post)
        val isNode = shape !in setOf(WallShape.STRAIGHT_NS, WallShape.STRAIGHT_EW)
        if (isNode && !isPreview) {
            if (isWood) {
                drawPalisadeTip(cx, cy - wallH - halfH * 0.25f, z * 1.2f, pal.topTrim, pal.bodyDark, alpha)
            } else {
                drawMerlon(cx - halfW * 0.48f, cy - wallH - halfH * 0.1f, 3.8f * z, 4.8f * z, pal.bodyLight, pal.bodyDark, pal.topTrim, alpha)
                drawMerlon(cx + halfW * 0.48f, cy - wallH - halfH * 0.1f, 3.8f * z, 4.8f * z, pal.bodyLight, pal.bodyDark, pal.topTrim, alpha)
                if (shape == WallShape.CROSS || shape == WallShape.ISOLATED) {
                    drawMerlon(cx, cy - wallH - halfH * 0.55f, 4.0f * z, 5.2f * z, pal.bodyLight, pal.bodyDark, pal.topTrim, alpha)
                }
            }
        }
    }

    private fun DrawScope.drawMerlon(
        cx: Float,
        baseY: Float,
        size: Float,
        height: Float,
        light: Color,
        dark: Color,
        cap: Color,
        alpha: Float,
    ) {
        val hw = size * 0.62f
        val hh = size * 0.32f
        val left = Path().apply {
            moveTo(cx - hw, baseY)
            lineTo(cx, baseY + hh)
            lineTo(cx, baseY + hh - height)
            lineTo(cx - hw, baseY - height)
            close()
        }
        val right = Path().apply {
            moveTo(cx + hw, baseY)
            lineTo(cx, baseY + hh)
            lineTo(cx, baseY + hh - height)
            lineTo(cx + hw, baseY - height)
            close()
        }
        val top = Path().apply {
            moveTo(cx, baseY - hh - height)
            lineTo(cx + hw, baseY - height)
            lineTo(cx, baseY + hh - height)
            lineTo(cx - hw, baseY - height)
            close()
        }
        drawPath(left, light.copy(alpha = alpha))
        drawPath(right, dark.copy(alpha = alpha))
        drawPath(top, cap.copy(alpha = alpha))
    }

    private fun DrawScope.drawPalisadeTip(
        cx: Float,
        baseY: Float,
        z: Float,
        tipLight: Color,
        shadow: Color,
        alpha: Float,
    ) {
        val p = Path().apply {
            moveTo(cx - 2.4f * z, baseY + 1.0f * z)
            lineTo(cx, baseY - 6.8f * z)
            lineTo(cx + 2.4f * z, baseY + 1.0f * z)
            close()
        }
        drawPath(p, color = tipLight.copy(alpha = alpha))
        drawPath(p, color = shadow.copy(alpha = alpha * 0.6f), style = Stroke(width = 0.7f * z))
    }

    /**
     * Detailed, smoothly animated architectural gatehouse with flanking buttresses,
     * stone voussoir arch, double swinging wooden doors with iron hinges, rising/lowering
     * iron portcullis with chains, flickering torches, and subtle heraldic status banner.
     *
     * @param openProgress 0f = fully closed & barred, 1f = fully open & portcullis raised.
     */
    fun DrawScope.drawAnimatedGatehouse(
        bld: BuildingEntity,
        openProgress: Float,
        cx: Float,
        cy: Float,
        z: Float,
        tick: Long,
        showTorches: Boolean,
        alpha: Float = 1f,
    ) {
        val isWood = isWoodFort(bld.type)
        val pal = paletteFor(isWood, bld.faction)
        val t = openProgress.coerceIn(0f, 1f)
        // Smooth ease-in-out curve for heavy mechanical door/portcullis weight
        val ease = t * t * (3f - 2f * t)

        val archW = 19.5f * z
        val archH = 22.0f * z
        val archTopY = cy - 23.5f * z
        val archBotY = archTopY + archH

        // Flanking sturdy buttress pilasters matching wall height
        val pilW = 6.2f * z
        val pilH = 27f * z
        for (side in -1..1 step 2) {
            val px = cx + side * (archW * 0.5f + pilW * 0.42f)
            val pilColor = if (side < 0) pal.bodyLight else pal.bodyDark
            drawRoundRect(
                color = pilColor.copy(alpha = alpha),
                topLeft = Offset(px - pilW * 0.5f, archBotY - pilH),
                size = Size(pilW, pilH + 1.5f * z),
                cornerRadius = CornerRadius(2.0f * z, 2.0f * z),
            )
            // Stone cap crown on each gate pilaster
            drawRoundRect(
                color = pal.topTrim.copy(alpha = alpha),
                topLeft = Offset(px - pilW * 0.62f, archBotY - pilH - 2.6f * z),
                size = Size(pilW * 1.24f, 3.6f * z),
                cornerRadius = CornerRadius(1.2f * z, 1.2f * z),
            )
            // Decorative iron torch bracket + flickering warm flame on completed gatehouses
            if (showTorches && bld.isComplete) {
                val tx = px
                val ty = archTopY + 5.5f * z
                drawLine(Color(0xFF2B2622), Offset(tx, ty + 2f * z), Offset(tx, ty - 2f * z), strokeWidth = 1.6f * z)
                val flick = sin(tick * 0.45f + bld.id + side * 1.7f) * 1.1f * z
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x88FFBE4A), Color.Transparent),
                        center = Offset(tx, ty - 3.5f * z),
                        radius = 8.5f * z,
                    ),
                    radius = 8.5f * z,
                    center = Offset(tx, ty - 3.5f * z),
                )
                drawCircle(Color(0xFFFF8C24), radius = 2.0f * z, center = Offset(tx + flick * 0.35f, ty - 3.2f * z))
                drawCircle(Color(0xFFFFEC85), radius = 1.1f * z, center = Offset(tx + flick * 0.2f, ty - 3.8f * z))
            }
        }

        // Deep arched passage opening (recessed shadow interior)
        val archPath = Path().apply {
            moveTo(cx - archW * 0.5f, archBotY)
            lineTo(cx - archW * 0.5f, archTopY + archW * 0.38f)
            quadraticTo(cx, archTopY - 4.2f * z, cx + archW * 0.5f, archTopY + archW * 0.38f)
            lineTo(cx + archW * 0.5f, archBotY)
            close()
        }
        drawPath(
            path = archPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0A0806), Color(0xFF1F1711)),
                startY = archTopY,
                endY = archBotY,
            ),
            alpha = alpha,
        )

        // Subtle warm cobblestone floor peeking inside when open
        if (ease > 0.15f) {
            drawOval(
                color = Color(0xFF6B5D4B).copy(alpha = ease * 0.65f * alpha),
                topLeft = Offset(cx - archW * 0.38f, archBotY - 3.5f * z),
                size = Size(archW * 0.76f, 4.5f * z),
            )
        }

        // Heavy double swinging oak doors with iron straps & brass studs
        // Each leaf narrows in width and pivots outward toward the arch jamb as ease goes 0 -> 1
        val doorFullW = archW * 0.49f
        val doorVisibleW = doorFullW * (1f - ease * 0.80f)
        val doorH = archH - 4.2f * z
        val doorTopY = archBotY - doorH
        val doorBaseCol = if (isWood) Color(0xFF704521) else Color(0xFF5A371E)
        val doorHiCol = if (isWood) Color(0xFF946134) else Color(0xFF7D4E2A)
        val ironCol = Color(0xFF3E4652)
        val rivetCol = Color(0xFFD8B979)

        // Left door leaf
        val leftX = cx - archW * 0.5f
        val leftSkew = ease * 3.8f * z
        val leftLeaf = Path().apply {
            moveTo(leftX, doorTopY + 1.5f * z)
            lineTo(leftX + doorVisibleW, doorTopY + 1.5f * z - leftSkew)
            lineTo(leftX + doorVisibleW, archBotY - leftSkew * 0.6f)
            lineTo(leftX, archBotY)
            close()
        }
        drawPath(leftLeaf, color = doorBaseCol.copy(alpha = alpha))
        // Right door leaf
        val rightEdge = cx + archW * 0.5f
        val rightLeaf = Path().apply {
            moveTo(rightEdge, doorTopY + 1.5f * z)
            lineTo(rightEdge - doorVisibleW, doorTopY + 1.5f * z - leftSkew)
            lineTo(rightEdge - doorVisibleW, archBotY - leftSkew * 0.6f)
            lineTo(rightEdge, archBotY)
            close()
        }
        drawPath(rightLeaf, color = doorHiCol.copy(alpha = alpha))

        // Iron strap hinges & rivets on both door leaves
        if (doorVisibleW > 1.8f * z) {
            for (hf in listOf(0.26f, 0.70f)) {
                val ly = doorTopY + doorH * hf
                drawLine(ironCol, Offset(leftX, ly), Offset(leftX + doorVisibleW * 0.92f, ly - leftSkew * 0.5f), strokeWidth = 1.6f * z)
                drawLine(ironCol, Offset(rightEdge, ly), Offset(rightEdge - doorVisibleW * 0.92f, ly - leftSkew * 0.5f), strokeWidth = 1.6f * z)
                drawCircle(rivetCol, radius = 0.85f * z, center = Offset(leftX + doorVisibleW * 0.35f, ly))
                drawCircle(rivetCol, radius = 0.85f * z, center = Offset(rightEdge - doorVisibleW * 0.35f, ly))
            }
        }

        // Animated sliding iron portcullis rising into the arch header
        val portcullisDrop = (1f - ease) * (archH * 0.74f) + archH * 0.22f
        val portBotY = archTopY + portcullisDrop
        val barColor = Color(0xFF9EA6B0)
        val crossColor = Color(0xFF6B737E)
        // Vertical iron spears + spiked bottom teeth
        for (bar in -2..2) {
            val bx = cx + bar * (archW * 0.175f)
            drawLine(
                color = barColor.copy(alpha = alpha),
                start = Offset(bx, archTopY + 1.5f * z),
                end = Offset(bx, portBotY),
                strokeWidth = 1.65f * z,
                cap = StrokeCap.Round,
            )
            // Forged spike tip
            drawLine(
                color = Color(0xFFD5DCE6).copy(alpha = alpha),
                start = Offset(bx, portBotY - 0.5f * z),
                end = Offset(bx, portBotY + 2.2f * z),
                strokeWidth = 1.0f * z,
            )
        }
        // Horizontal iron crossbars sliding upward with the grate
        if (portcullisDrop > 7f * z) {
            drawLine(crossColor.copy(alpha = alpha), Offset(cx - archW * 0.44f, portBotY - 4f * z), Offset(cx + archW * 0.44f, portBotY - 4f * z), strokeWidth = 1.7f * z)
        }
        if (portcullisDrop > 13f * z) {
            drawLine(crossColor.copy(alpha = alpha), Offset(cx - archW * 0.44f, portBotY - 10f * z), Offset(cx + archW * 0.44f, portBotY - 10f * z), strokeWidth = 1.6f * z)
        }

        // Carved stone voussoir arch stones (or chamfered timber beam) framing the passage
        val archOutlineColor = if (isWood) Color(0xFF8C5A2E) else Color(0xFFE0D5BF)
        drawPath(
            path = archPath,
            color = archOutlineColor.copy(alpha = alpha),
            style = Stroke(width = (2.6f * z).coerceAtLeast(1.4f)),
        )
        // Keystone at apex of arch
        drawRoundRect(
            color = if (isWood) Color(0xFFB38049) else Color(0xFFF2ECE0),
            topLeft = Offset(cx - 2.6f * z, archTopY - 4.4f * z),
            size = Size(5.2f * z, 4.8f * z),
            cornerRadius = CornerRadius(1.0f * z, 1.0f * z),
        )

        // Subtle heraldic status seal (emerald = open passage, crimson = sealed)
        val badgeColor = Color(
            red = 0.90f * (1f - ease) + 0.25f * ease,
            green = 0.26f * (1f - ease) + 0.82f * ease,
            blue = 0.22f * (1f - ease) + 0.36f * ease,
            alpha = alpha,
        )
        drawCircle(color = Color(0xFF2B2118).copy(alpha = alpha), radius = 3.8f * z, center = Offset(cx, archTopY - 8.2f * z))
        drawCircle(color = badgeColor, radius = 2.6f * z, center = Offset(cx, archTopY - 8.2f * z))
    }

    /**
     * Subtle preview showing how a placed wall/gate will automatically link into nearby player fortifications.
     */
    fun DrawScope.drawWallPlacementPreview(
        type: BuildingType,
        hx: Int,
        hy: Int,
        valid: Boolean,
        buildingsByCoord: Map<Int, BuildingEntity>,
        mapSize: Int,
        cam: CameraState,
        w: Float,
        h: Float,
        z: Float,
        sampleElevPx: (Float, Float) -> Float,
    ) {
        val dummy = BuildingEntity(
            id = -1, type = type, faction = Faction.PLAYER,
            x = hx, y = hy, hp = 100, maxHp = 100,
        )
        val links = collectLinks(buildingsByCoord, mapSize, dummy)
        val mask = computeMask(buildingsByCoord, mapSize, hx, hy, Faction.PLAYER)
        val hp = IsometricMath.gridToScreen(hx + 0.5f, hy + 0.5f, cam, w, h)
        val cy = hp.y - sampleElevPx(hx + 0.5f, hy + 0.5f)
        drawSeamlessWall(
            bld = dummy,
            mask = mask,
            links = links,
            cx = hp.x,
            cy = cy,
            cam = cam,
            w = w,
            h = h,
            z = z,
            sampleElevPx = sampleElevPx,
            alpha = 0.72f,
            isPreview = true,
            previewValid = valid,
        )
    }
}
