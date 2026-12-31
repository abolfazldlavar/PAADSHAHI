package com.example.kingdom.ui.graphics

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.AnimalEntity
import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.FogState
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameSettings
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.UnitOrderType
import com.example.kingdom.core.UnitType
import com.example.kingdom.core.WorkerTaskState
import com.example.kingdom.military.CombatSystem
import com.example.kingdom.ui.GameUiState
import com.example.kingdom.ui.graphics.OrganicTerrainRenderer.drawFallingTree
import com.example.kingdom.ui.graphics.OrganicTerrainRenderer.drawGroundDecals
import com.example.kingdom.ui.graphics.OrganicTerrainRenderer.drawOrganicEdgeBlends
import com.example.kingdom.ui.graphics.OrganicTerrainRenderer.drawSeamlessTarSwamp
import com.example.kingdom.ui.graphics.OrganicTerrainRenderer.drawShorelineVegetation
import com.example.kingdom.ui.graphics.WallAutoTiler.drawAnimatedGatehouse
import com.example.kingdom.ui.graphics.WallAutoTiler.drawSeamlessWall
import com.example.kingdom.ui.graphics.WallAutoTiler.drawWallPlacementPreview
import com.example.kingdom.world.IsometricMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WorldCanvas(
    state: GameUiState,
    settings: GameSettings,
    atlas: PixelArtAtlas,
    onTapGrid: (Int, Int) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float) -> Unit,
    onRotate: (Float) -> Unit = {},
    canPlaceAt: (BuildingType, Int, Int) -> Boolean,
    canMoveAt: (Int, Int, Int) -> Boolean = { _, _, _ -> false },
    modifier: Modifier = Modifier,
) {
    var hoverTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    val mapSize = GameConstants.MAP_SIZE

    // Smooth curved rolling-hill vertex heightfield (2-pass Gaussian blur; shoreline/marsh pinned to 0)
    val vertexElev = remember(state.tiles) {
        buildSmoothVertexElevation(state.tiles, mapSize)
    }

    // Reusable native Paint/Path/Matrix objects for zero-GC smooth sloped terrain rendering
    val quadPath = remember { android.graphics.Path() }
    val quadPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val seamPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.25f
        }
    }
    val shaderMatrix = remember { Matrix() }
    val grassShader = remember(atlas) { makeRepeatShader(SurfaceTextures.rawGrass()) }
    val sandShader = remember(atlas) { makeRepeatShader(SurfaceTextures.rawSand()) }
    val soilShader = remember(atlas) { makeRepeatShader(SurfaceTextures.rawSoil()) }
    val graniteShader = remember(atlas) { makeRepeatShader(SurfaceTextures.rawGranite()) }
    val waterShader = remember(atlas) { makeRepeatShader(SurfaceTextures.rawWater()) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    if (pan != Offset.Zero) onPan(pan.x, pan.y)
                    if (zoom != 1f) onZoom(zoom)
                    if (rotation != 0f) onRotate(-rotation)
                }
            }
            .pointerInput(state.camera, state.pendingBuildType, state.movingBuildingId, state.isMoveMode, state.isDemolishMode, state.selectedUnitIds) {
                detectTapGestures { offset ->
                    val (gx, gy) = IsometricMath.screenToGrid(
                        sx = offset.x,
                        sy = offset.y,
                        camera = state.camera,
                        viewportW = size.width.toFloat(),
                        viewportH = size.height.toFloat(),
                    )
                    hoverTile = gx to gy
                    onTapGrid(gx, gy)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val cam = state.camera
        val z = cam.zoom
        val tiles = state.tiles
        if (tiles.isEmpty()) return@Canvas

        drawRect(Color(0xFF16120E))

        val buildingsByCoord = HashMap<Int, BuildingEntity>(state.buildings.size)
        val buildingsById = HashMap<Int, BuildingEntity>(state.buildings.size)
        for (b in state.buildings) {
            buildingsByCoord[b.y * GameConstants.MAP_SIZE + b.x] = b
            buildingsById[b.id] = b
        }

        val unitsByTile = HashMap<Int, MutableList<UnitEntity>>()
        for (u in state.units) {
            val ux = u.x.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
            val uy = u.y.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
            unitsByTile.getOrPut(uy * GameConstants.MAP_SIZE + ux) { mutableListOf() }.add(u)
        }

        // Partition wildlife: ground/water animals depth-sorted per tile (hidden inside FOREST!), birds soar overhead
        val animalsByTile = HashMap<Int, MutableList<AnimalEntity>>()
        val soaringBirds = ArrayList<AnimalEntity>()
        if (settings.showWildlife && state.animals.isNotEmpty()) {
            val maxW = settings.graphicsQuality.maxWildlife
            for (animal in state.animals.take(maxW)) {
                if (animal.type == AnimalType.BIRD) {
                    soaringBirds.add(animal)
                } else {
                    val ax = animal.x.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                    val ay = animal.y.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                    animalsByTile.getOrPut(ay * GameConstants.MAP_SIZE + ax) { mutableListOf() }.add(animal)
                }
            }
        }

        val tileDrawW = (GameConstants.TILE_WIDTH * z).roundToInt().coerceAtLeast(1)
        val tileDrawH = (58f * z).roundToInt().coerceAtLeast(1)
        val bldDrawW = (68f * z).roundToInt().coerceAtLeast(1)
        val bldDrawH = (76f * z).roundToInt().coerceAtLeast(1)
        val propDrawW = (64f * z).roundToInt().coerceAtLeast(1)
        val propDrawH = (58f * z).roundToInt().coerceAtLeast(1)
        val treeDrawW = (86f * z).roundToInt().coerceAtLeast(1)
        val treeDrawH = (82f * z).roundToInt().coerceAtLeast(1)
        val stumpDrawW = (44f * z).roundToInt().coerceAtLeast(1)
        val stumpDrawH = (32f * z).roundToInt().coerceAtLeast(1)
        val unitDrawW = (32f * z).roundToInt().coerceAtLeast(1)
        val unitDrawH = (36f * z).roundToInt().coerceAtLeast(1)
        val animalDraw = (24f * z).roundToInt().coerceAtLeast(1)
        val elevUnit = 10.5f * z
        val fallingTreesByCoord = if (state.fallingTrees.isEmpty()) emptyMap() else state.fallingTrees.associateBy { it.y * mapSize + it.x }

        fun sampleElevPx(gx: Float, gy: Float): Float {
            val fx = gx.coerceIn(0f, (mapSize - 0.001f))
            val fy = gy.coerceIn(0f, (mapSize - 0.001f))
            val x0 = fx.toInt().coerceIn(0, mapSize - 1)
            val y0 = fy.toInt().coerceIn(0, mapSize - 1)
            val tx = fx - x0
            val ty = fy - y0
            val h00 = vertexElev[y0][x0]
            val h10 = vertexElev[y0][x0 + 1]
            val h01 = vertexElev[y0 + 1][x0]
            val h11 = vertexElev[y0 + 1][x0 + 1]
            val top = h00 + (h10 - h00) * tx
            val bot = h01 + (h11 - h01) * tx
            return (top + (bot - top) * ty) * elevUnit
        }

        // Keep seamless world-space PBR textures locked to the terrain while panning/zooming
        val worldOrigin = IsometricMath.gridToScreen(0f, 0f, cam, w, h)
        fun updateShaderMatrix(shader: BitmapShader?, texScale: Float, driftX: Float = 0f, driftY: Float = 0f) {
            if (shader == null) return
            val s = (texScale * z).coerceAtLeast(0.05f)
            shaderMatrix.setScale(s, s * 0.68f)
            shaderMatrix.postTranslate(worldOrigin.x + driftX, worldOrigin.y + driftY)
            shader.setLocalMatrix(shaderMatrix)
        }
        val tick = state.renderTick
        updateShaderMatrix(grassShader, 0.28f)
        updateShaderMatrix(sandShader, 0.30f)
        updateShaderMatrix(soilShader, 0.38f)
        updateShaderMatrix(graniteShader, 0.34f)
        updateShaderMatrix(waterShader, 0.42f, driftX = sin(tick * 0.04f) * 14f * z, driftY = tick * 0.35f * z)

        val (tlX, tlY) = IsometricMath.screenToGrid(0f, 0f, cam, w, h)
        val (trX, trY) = IsometricMath.screenToGrid(w, 0f, cam, w, h)
        val (blX, blY) = IsometricMath.screenToGrid(0f, h, cam, w, h)
        val (brX, brY) = IsometricMath.screenToGrid(w, h, cam, w, h)
        val minXBound = (minOf(tlX, trX, blX, brX) - 4).coerceAtLeast(0)
        val maxXBound = (maxOf(tlX, trX, blX, brX) + 4).coerceAtMost(mapSize - 1)
        val minYBound = (minOf(tlY, trY, blY, brY) - 4).coerceAtLeast(0)
        val maxYBound = (maxOf(tlY, trY, blY, brY) + 5).coerceAtMost(mapSize - 1)
        val showParticles = settings.showParticles && settings.graphicsQuality.particleScale > 0.2f
        // Crisp authentic pixel-art scaling close-up; anti-shimmer low filter when zoomed far out
        val spriteFilter = if (z >= 0.85f) FilterQuality.None else FilterQuality.Low
        val lodLowZoom = z < 0.72f
        val pendingType = state.pendingBuildType
        val pendingSpec = pendingType?.let { BuildingCatalog.of(it) }
        val requiredDeposit = pendingSpec?.requiredTerrain
        val highlightShoreline = pendingType == BuildingType.FISHING_DOCK
        val highlightPitchMarsh = pendingType == BuildingType.PITCH_RIG

        // Collect visible tiles and sort strictly back-to-front for ANY 0°–360° camera rotation
        val rad = (cam.rotationDeg * PI / 180.0).toFloat()
        val depthCX = if (cam.rotationDeg == 0f) 1f else (cos(rad) + sin(rad))
        val depthCY = if (cam.rotationDeg == 0f) 1f else (cos(rad) - sin(rad))
        val rotStep = IsometricMath.quarterStep(cam.rotationDeg)
        val sunDirX = cos(rad) * 12f - sin(rad) * 5f
        val sunDirY = sin(rad) * 6f + cos(rad) * 4f
        val sortedTileKeys = ArrayList<Int>((maxXBound - minXBound + 1) * (maxYBound - minYBound + 1))
        for (ry in minYBound..maxYBound) {
            for (rx in minXBound..maxXBound) {
                if (IsometricMath.isTileVisible(rx, ry, cam, w, h, margin = 130f * z)) {
                    sortedTileKeys.add(ry * mapSize + rx)
                }
            }
        }
        sortedTileKeys.sortWith { a, b ->
            val ax = a % mapSize
            val ay = a / mapSize
            val bx = b % mapSize
            val by = b / mapSize
            val da = ax * depthCX + ay * depthCY
            val db = bx * depthCX + by * depthCY
            da.compareTo(db)
        }

        for (sortedKey in sortedTileKeys) {
            val x = sortedKey % mapSize
            val y = sortedKey / mapSize
            val tile = tiles[y][x]
            run {

                val isWaterTile = tile.terrain == TerrainType.WATER || tile.terrain == TerrainType.LAKE || tile.terrain == TerrainType.WATERFALL
                val eT = if (isWaterTile) 0f else vertexElev[y][x]
                val eR = if (isWaterTile) 0f else vertexElev[y][x + 1]
                val eB = if (isWaterTile) 0f else vertexElev[y + 1][x + 1]
                val eL = if (isWaterTile) 0f else vertexElev[y + 1][x]
                val avgElevPx = ((eT + eR + eB + eL) * 0.25f) * elevUnit

                val pTopRaw = IsometricMath.gridToScreen(x.toFloat(), y.toFloat(), cam, w, h)
                val pRightRaw = IsometricMath.gridToScreen(x + 1f, y.toFloat(), cam, w, h)
                val pBotRaw = IsometricMath.gridToScreen(x + 1f, y + 1f, cam, w, h)
                val pLeftRaw = IsometricMath.gridToScreen(x.toFloat(), y + 1f, cam, w, h)

                val pTopY = pTopRaw.y - eT * elevUnit
                val pRightY = pRightRaw.y - eR * elevUnit
                val pBotY = pBotRaw.y - eB * elevUnit
                val pLeftY = pLeftRaw.y - eL * elevUnit

                val cx = (pTopRaw.x + pBotRaw.x) * 0.5f
                val cy = (pTopY + pRightY + pBotY + pLeftY) * 0.25f

                // Build exact continuous quad path connecting smoothly to all 4 neighbor tiles
                quadPath.reset()
                quadPath.moveTo(pTopRaw.x, pTopY)
                quadPath.lineTo(pRightRaw.x, pRightY)
                quadPath.lineTo(pBotRaw.x, pBotY)
                quadPath.lineTo(pLeftRaw.x, pLeftY)
                quadPath.close()

                if (settings.fogOfWarEnabled && tile.fog == FogState.UNEXPLORED) {
                    drawIntoCanvas { canvas ->
                        quadPaint.shader = null
                        quadPaint.color = 0xFF14110E.toInt()
                        quadPaint.alpha = 255
                        canvas.nativeCanvas.drawPath(quadPath, quadPaint)
                        seamPaint.color = 0xFF14110E.toInt()
                        canvas.nativeCanvas.drawPath(quadPath, seamPaint)
                    }
                    return@run
                }

                // Compute smooth NW->SE slope-normal directional lighting (rolling sunlit hills!)
                val slopeLight = ((eL - eR) * 0.42f + (eT - eB) * 0.52f).coerceIn(-0.42f, 0.34f)
                val baseColor = terrainBaseColor(tile.terrain, tile.variant)
                val shadedColor = applySlopeShade(baseColor, slopeLight + (if (!isWaterTile) (eT + eR + eB + eL) * 0.015f else 0f))
                val activeShader = when (tile.terrain) {
                    TerrainType.GRASS, TerrainType.FERTILE, TerrainType.FOREST -> grassShader
                    TerrainType.SAND -> sandShader
                    TerrainType.ROAD, TerrainType.PITCH_MARSH -> soilShader
                    TerrainType.STONE_DEPOSIT, TerrainType.IRON_DEPOSIT, TerrainType.CLIFF, TerrainType.MOUNTAIN -> graniteShader
                    TerrainType.WATER, TerrainType.LAKE, TerrainType.WATERFALL, TerrainType.BRIDGE -> waterShader
                }
                val texAlpha = when (tile.terrain) {
                    TerrainType.GRASS, TerrainType.FERTILE, TerrainType.FOREST -> 108
                    TerrainType.SAND -> 118
                    TerrainType.ROAD -> 126
                    TerrainType.PITCH_MARSH -> 92
                    TerrainType.WATER, TerrainType.LAKE, TerrainType.WATERFALL, TerrainType.BRIDGE -> 112
                    else -> 120
                }

                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    // 1) Solid shaded rolling-hill quad
                    quadPaint.shader = null
                    quadPaint.color = shadedColor
                    quadPaint.alpha = 255
                    nc.drawPath(quadPath, quadPaint)
                    seamPaint.color = shadedColor
                    nc.drawPath(quadPath, seamPaint)
                    // 2) World-locked seamless photorealistic PBR surface overlay
                    if (activeShader != null) {
                        quadPaint.shader = activeShader
                        quadPaint.alpha = texAlpha
                        nc.drawPath(quadPath, quadPaint)
                        quadPaint.shader = null
                        quadPaint.alpha = 255
                    }
                    // 3) Soft warm NW highlight / cool SE slope glaze for cinematic curvature
                    if (slopeLight > 0.04f) {
                        quadPaint.color = 0xFFFFEAB0.toInt()
                        quadPaint.alpha = (slopeLight * 95f).toInt().coerceIn(0, 48)
                        nc.drawPath(quadPath, quadPaint)
                        quadPaint.alpha = 255
                    } else if (slopeLight < -0.04f) {
                        quadPaint.color = 0xFF141826.toInt()
                        quadPaint.alpha = (-slopeLight * 115f).toInt().coerceIn(0, 68)
                        nc.drawPath(quadPath, quadPaint)
                        quadPaint.alpha = 255
                    }
                }

                val key = y * mapSize + x
                val bld = buildingsByCoord[key]
                val pTopOff = Offset(pTopRaw.x, pTopY)
                val pRightOff = Offset(pRightRaw.x, pRightY)
                val pBotOff = Offset(pBotRaw.x, pBotY)
                val pLeftOff = Offset(pLeftRaw.x, pLeftY)

                // Soft curved neighbor terrain blending (wet riverbanks, turquoise shallows, meadow edges) + animated foam
                drawOrganicEdgeBlends(
                    tiles = tiles,
                    mapSize = mapSize,
                    x = x,
                    y = y,
                    tile = tile,
                    pTop = pTopOff,
                    pRight = pRightOff,
                    pBot = pBotOff,
                    pLeft = pLeftOff,
                    z = z,
                    tick = tick,
                    showFoam = showParticles,
                )

                // Seamless connected multi-lobe tar swamps (PITCH_MARSH)
                if (tile.terrain == TerrainType.PITCH_MARSH) {
                    drawSeamlessTarSwamp(
                        tiles = tiles,
                        mapSize = mapSize,
                        x = x,
                        y = y,
                        cx = cx,
                        cy = cy,
                        cam = cam,
                        w = w,
                        h = h,
                        z = z,
                        tick = tick,
                        showParticles = showParticles,
                    )
                }

                // Subtle ground wildflowers, swaying grass tufts, pebbles & sand ripples
                drawGroundDecals(
                    x = x,
                    y = y,
                    tile = tile,
                    cx = cx,
                    cy = cy,
                    z = z,
                    tick = tick,
                    hasBuilding = bld != null,
                )

                // Swaying riverside/lakeside reeds, cattails, wetland flowers & floating water lilies
                drawShorelineVegetation(
                    tiles = tiles,
                    mapSize = mapSize,
                    x = x,
                    y = y,
                    tile = tile,
                    cx = cx,
                    cy = cy,
                    z = z,
                    tick = tick,
                )

                // Persistent mossy cut tree stump left behind after woodcutter felling
                if (key in state.felledStumps && bld == null && tile.terrain == TerrainType.GRASS) {
                    val stumpSprite = atlas.getStump(x + y)
                    drawImage(
                        image = stumpSprite,
                        dstOffset = IntOffset((cx - stumpDrawW * 0.5f).roundToInt(), (cy - stumpDrawH * 0.65f).roundToInt()),
                        dstSize = IntSize(stumpDrawW, stumpDrawH),
                        filterQuality = FilterQuality.High,
                    )
                }

                // Active animated falling tree VFX (rotates around base with wood chips, leaves & dust)
                val fallingAnim = fallingTreesByCoord[key]
                if (fallingAnim != null) {
                    val fallSprite = atlas.getTerrainProp(TerrainType.FOREST, fallingAnim.variant)
                    if (fallSprite != null) {
                        drawFallingTree(
                            anim = fallingAnim,
                            treeSprite = fallSprite,
                            cx = cx,
                            cy = cy,
                            drawW = treeDrawW,
                            drawH = treeDrawH,
                            z = z,
                        )
                    }
                }

                // Draw transparent vertical/surface prop (enlarged lush trees with gentle breeze sway & selected-unit canopy fade!)
                val propSprite = atlas.getTerrainProp(tile.terrain, tile.variant)
                if (propSprite != null) {
                    if (tile.terrain == TerrainType.FOREST) {
                        val hasSelectedBehind = unitsByTile[key]?.any { it.selected && it.faction == Faction.PLAYER } == true
                        val treeAlpha = if (hasSelectedBehind) 0.56f else 1f
                        val drawLeft = (cx - treeDrawW * 0.5f).roundToInt()
                        val drawTop = (cy - 54f * z).roundToInt()
                        if (showParticles) {
                            val sway = sin(tick * 0.058f + x * 0.9f + y * 0.7f) * 2.0f
                            withTransform({
                                rotate(degrees = sway, pivot = Offset(cx, cy + 8f * z))
                            }) {
                                drawImage(
                                    image = propSprite,
                                    dstOffset = IntOffset(drawLeft, drawTop),
                                    dstSize = IntSize(treeDrawW, treeDrawH),
                                    alpha = treeAlpha,
                                    filterQuality = FilterQuality.High,
                                )
                            }
                        } else {
                            drawImage(
                                image = propSprite,
                                dstOffset = IntOffset(drawLeft, drawTop),
                                dstSize = IntSize(treeDrawW, treeDrawH),
                                alpha = treeAlpha,
                                filterQuality = FilterQuality.High,
                            )
                        }
                    } else {
                        drawImage(
                            image = propSprite,
                            dstOffset = IntOffset((cx - propDrawW * 0.5f).roundToInt(), (cy - 34f * z).roundToInt()),
                            dstSize = IntSize(propDrawW, propDrawH),
                            filterQuality = FilterQuality.High,
                        )
                    }
                }

                // Highlight valid deposit / shoreline / pitch marsh tiles when placing restricted buildings
                val highlightColor: Color? = when {
                    requiredDeposit != null && tile.terrain == requiredDeposit ->
                        if (requiredDeposit == TerrainType.STONE_DEPOSIT) Color(0xFFF3C653) else Color(0xFF7AD7F7)
                    highlightShoreline && tile.terrain.buildable && hasNeighborTerrain(tiles, x, y, mapSize, ::isWaterTerrain) ->
                        Color(0xFF4CE3FF)
                    highlightPitchMarsh && tile.terrain.buildable && hasNeighborTerrain(tiles, x, y, mapSize) { it == TerrainType.PITCH_MARSH } ->
                        Color(0xFFFFA93A)
                    else -> null
                }
                if (highlightColor != null) {
                    val pulse = (sin(tick * 0.35f) * 0.25f + 0.75f)
                    drawQuadOverlay(
                        pTopRaw.x, pTopY, pRightRaw.x, pRightY, pBotRaw.x, pBotY, pLeftRaw.x, pLeftY,
                        highlightColor.copy(alpha = 0.26f),
                        highlightColor.copy(alpha = pulse),
                        2.5f,
                    )
                }

                // Animated waterfall spray, lake ripples & bubbling black tar pitch marshes
                if (showParticles && tile.terrain == TerrainType.WATERFALL) {
                    val phase = (tick * 0.22f) % 1f
                    for (i in 0..3) {
                        val fy = cy - 18f * z + ((phase + i * 0.25f) % 1f) * 24f * z
                        drawCircle(Color(0xDDF2FBFF), radius = 2.4f * z, center = Offset(cx + (i - 1.5f) * 7f * z, fy))
                    }
                    drawOval(
                        color = Color(0xAAFFFFFF),
                        topLeft = Offset(cx - 14f * z, cy + (sin(tick * 0.3f) * 1.5f) * z),
                        size = Size(28f * z, 7f * z),
                    )
                } else if (showParticles && (tile.terrain == TerrainType.LAKE || tile.terrain == TerrainType.WATER)) {
                    val wave = sin(tick * 0.14f + x * 0.65f + y * 0.45f)
                    val drift = cos(tick * 0.09f + x * 0.35f) * 5f * z
                    if (wave > 0.35f) {
                        drawLine(
                            color = Color(0x88CCF0FF).copy(alpha = ((wave - 0.35f) / 0.65f) * 0.72f),
                            start = Offset(cx - 7f * z + drift, cy + (wave - 0.5f) * 3f * z),
                            end = Offset(cx + 7f * z + drift, cy + (wave - 0.5f) * 3f * z - 1f * z),
                            strokeWidth = 1.6f * z,
                        )
                    }
                }

                if (settings.showGridOverlay) {
                    drawQuadOverlay(
                        pTopRaw.x, pTopY, pRightRaw.x, pRightY, pBotRaw.x, pBotY, pLeftRaw.x, pLeftY,
                        Color.Transparent, Color(0x33F3C653), 1f,
                    )
                }

                val isVisible = !settings.fogOfWarEnabled || tile.fog == FogState.VISIBLE
                val elevPx = avgElevPx

                // Depth-sorted swimming fish & ground wildlife (completely HIDDEN inside FOREST canopy!)
                val tileAnimals = animalsByTile[key]
                if (tileAnimals != null && isVisible) {
                    for (animal in tileAnimals) {
                        if (animal.type != AnimalType.FISH) {
                            // Never render deer, sheep, or wolves on top of forest trees or solid buildings
                            if (tile.terrain == TerrainType.FOREST) continue
                            if (bld != null && bld.isComplete) continue
                        }
                        val sp = IsometricMath.gridToScreen(animal.x, animal.y, cam, w, h)
                        val aElevPx = if (animal.type == AnimalType.FISH || isWaterTile) 0f else sampleElevPx(animal.x, animal.y)
                        val isMoving = animal.waitTimer <= 0.05f
                        val aWalkFrame = walkFrameFor(if (lodLowZoom) animal.animPhase * 0.5f else animal.animPhase, active = isMoving || animal.type == AnimalType.FISH)
                        val sprite = atlas.getAnimal(animal.type, animal.facingLeft, aWalkFrame, animal.id % 3)
                        if (animal.type == AnimalType.FISH) {
                            val wiggleX = sin(animal.animPhase * 2.1f) * 2.6f * z
                            val bobY = sin(animal.animPhase * 1.1f) * 1.8f * z
                            if (showParticles) {
                                val rp = (tick * 0.07f + animal.id * 0.4f) % 1f
                                drawOval(
                                    color = Color(0x88D9F6FF).copy(alpha = (1f - rp) * 0.65f),
                                    topLeft = Offset(sp.x - (7f + rp * 11f) * z, sp.y - (2.5f + rp * 3.8f) * z),
                                    size = Size((14f + rp * 22f) * z, (5f + rp * 7.6f) * z),
                                    style = Stroke(width = 1.2f * z),
                                )
                            }
                            withTransform({
                                rotate(degrees = sin(animal.animPhase * 2.0f) * 6f, pivot = Offset(sp.x + wiggleX, sp.y - animalDraw * 0.2f + bobY))
                            }) {
                                drawImage(
                                    image = sprite,
                                    dstOffset = IntOffset((sp.x + wiggleX - animalDraw * 0.5f).roundToInt(), (sp.y - animalDraw * 0.55f + bobY).roundToInt()),
                                    dstSize = IntSize(animalDraw, animalDraw),
                                    alpha = 0.86f,
                                    filterQuality = spriteFilter,
                                )
                            }
                        } else {
                            // Natural stride bounce & lean for deer, sheep, and wolves
                            val hop = if (isMoving) abs(sin(animal.animPhase * 1.6f)) * 3.2f * z else 0f
                            val tilt = if (isMoving) sin(animal.animPhase * 1.6f) * 6.5f else sin(tick * 0.07f + animal.id) * 1.2f
                            val scaleY = if (isMoving) 1f + sin(animal.animPhase * 3.2f) * 0.055f else 1f + sin(tick * 0.08f + animal.id) * 0.02f
                            val pivotY = sp.y - aElevPx
                            // Pulsing contact shadow synced to hop height
                            val shadowScale = (1f - hop / (14f * z)).coerceIn(0.65f, 1f)
                            drawOval(
                                color = Color(0x44120D08),
                                topLeft = Offset(sp.x - 8f * z * shadowScale, pivotY - 2.6f * z),
                                size = Size(16f * z * shadowScale, 5.2f * z * shadowScale),
                            )
                            if (showParticles && isMoving && sin(animal.animPhase * 3.2f) > 0.86f) {
                                drawCircle(
                                    color = Color(0x55C9B693),
                                    radius = 2.6f * z,
                                    center = Offset(sp.x + (if (animal.facingLeft) 5f else -5f) * z, pivotY - 1.5f * z),
                                )
                            }
                            withTransform({
                                translate(left = 0f, top = -hop)
                                rotate(degrees = tilt, pivot = Offset(sp.x, pivotY))
                                scale(scaleX = 1f / scaleY, scaleY = scaleY, pivot = Offset(sp.x, pivotY))
                            }) {
                                drawImage(
                                    image = sprite,
                                    dstOffset = IntOffset((sp.x - animalDraw * 0.5f).roundToInt(), (pivotY - animalDraw * 0.82f).roundToInt()),
                                    dstSize = IntSize(animalDraw, animalDraw),
                                    filterQuality = spriteFilter,
                                )
                            }
                        }
                    }
                }

                if (bld != null && (isVisible || bld.faction == Faction.PLAYER)) {
                    val sprite = atlas.getBuilding(bld.type, bld.faction, bld.level, bld.id and 3, rotStep)
                    val isBeingMoved = bld.id == state.movingBuildingId
                    // Soft elongated directional sun-cast shadow orbiting in true world coordinates across 360°
                    if (bld.isComplete && !isBeingMoved) {
                        val sunStretch = if (settings.dayNightEnabled) {
                            (1.0f + kotlin.math.abs(state.stats.timeOfDay - 0.5f) * 0.9f).coerceIn(1.0f, 1.55f)
                        } else 1.15f
                        val sdx = sunDirX * z * sunStretch
                        val sdy = sunDirY * z * sunStretch
                        drawOval(
                            brush = Brush.radialGradient(
                                listOf(Color(0x480D0A06), Color.Transparent),
                                center = Offset(cx + sdx, cy + sdy),
                                radius = 34f * z * sunStretch,
                            ),
                            topLeft = Offset(cx + sdx - 26f * z * sunStretch, cy + sdy - 13f * z),
                            size = Size(52f * z * sunStretch, 26f * z),
                        )
                    }
                    // Seamless auto-tiled walls (4-bit bitmask: straight H/V, corners, T-junctions, 4-way, endpoints, tower/gate links)
                    val isFort = BuildingCatalog.isFortification(bld.type)
                    val isAutoWall = WallAutoTiler.isStraightWall(bld.type)
                    val fortAlpha = when {
                        isBeingMoved -> 0.38f
                        bld.isComplete -> 1f
                        else -> 0.62f
                    }
                    if (isFort) {
                        val mask = WallAutoTiler.computeMask(buildingsByCoord, mapSize, x, y, bld.faction)
                        val links = WallAutoTiler.collectLinks(buildingsByCoord, mapSize, bld)
                        drawSeamlessWall(
                            bld = bld,
                            mask = mask,
                            links = links,
                            cx = cx,
                            cy = cy,
                            cam = cam,
                            w = w,
                            h = h,
                            z = z,
                            sampleElevPx = ::sampleElevPx,
                            alpha = fortAlpha,
                        )
                    }

                    // Skip isolated box sprite for straight walls (rendered seamlessly above); draw sprite for towers, keeps, gates & buildings
                    if (!isAutoWall) {
                        drawImage(
                            image = sprite,
                            dstOffset = IntOffset((cx - bldDrawW * 0.5f).roundToInt(), (cy - 52f * z).roundToInt()),
                            dstSize = IntSize(bldDrawW, bldDrawH),
                            alpha = fortAlpha,
                            filterQuality = spriteFilter,
                        )
                    }

                    // Detailed smoothly animated gatehouse doors & rising iron portcullis
                    if (BuildingCatalog.isGate(bld.type)) {
                        val gateProg = state.gateAnimProgress[bld.id] ?: if (bld.isOpen) 1f else 0f
                        drawAnimatedGatehouse(
                            bld = bld,
                            openProgress = gateProg,
                            cx = cx,
                            cy = cy,
                            z = z,
                            tick = tick,
                            showTorches = showParticles,
                            alpha = fortAlpha,
                        )
                    }

                    // Spinning animated windmill sails
                    if (bld.type == BuildingType.WINDMILL && bld.isComplete) {
                        val angle = tick * 0.14f
                        val sc = Offset(cx, cy - 26f * z)
                        val r = 17f * z
                        drawLine(Color(0xFFF3E2BA), sc - Offset(cos(angle) * r, sin(angle) * r), sc + Offset(cos(angle) * r, sin(angle) * r), 2.5f * z)
                        drawLine(Color(0xFFF3E2BA), sc - Offset(-sin(angle) * r, cos(angle) * r), sc + Offset(-sin(angle) * r, cos(angle) * r), 2.5f * z)
                    }

                    // Fluttering cloth faction banners atop keeps, towers, gates & barracks
                    if (bld.isComplete && bld.type in setOf(
                            BuildingType.KEEP, BuildingType.STONE_KEEP, BuildingType.CITADEL_KEEP,
                            BuildingType.ROYAL_FORTRESS, BuildingType.WATCHTOWER, BuildingType.ROUND_TOWER,
                            BuildingType.GATE, BuildingType.BARRACKS,
                        )
                    ) {
                        val poleTop = Offset(cx + 9f * z, cy - 58f * z)
                        val poleBot = Offset(cx + 9f * z, cy - 39f * z)
                        drawLine(Color(0xFF4B3725), poleBot, poleTop, strokeWidth = 1.8f * z)
                        val wave1 = sin(tick * 0.24f + bld.id * 1.1f) * 3.0f * z
                        val wave2 = cos(tick * 0.29f + bld.id * 0.8f) * 4.2f * z
                        val bannerColor = when (bld.faction) {
                            Faction.PLAYER -> Color(0xFF2869A8)
                            Faction.ENEMY -> Color(0xFFB82B24)
                            Faction.NEUTRAL -> Color(0xFFBFA054)
                        }
                        val bannerPath = Path().apply {
                            moveTo(poleTop.x, poleTop.y)
                            quadraticTo(poleTop.x + 7f * z, poleTop.y + wave1, poleTop.x + 15f * z, poleTop.y + 1.5f * z + wave2)
                            lineTo(poleTop.x + 12f * z, poleTop.y + 5.5f * z + wave2)
                            lineTo(poleTop.x + 15f * z, poleTop.y + 9.5f * z + wave2)
                            quadraticTo(poleTop.x + 7f * z, poleTop.y + 9.5f * z + wave1, poleTop.x, poleTop.y + 9.5f * z)
                            close()
                        }
                        drawPath(bannerPath, color = bannerColor)
                        drawLine(Color(0xFFF3C653), poleTop + Offset(0f, 4.8f * z), poleTop + Offset(12f * z, 5.2f * z + wave2 * 0.7f), strokeWidth = 1.1f * z)
                    }

                    // Rising chimney smoke, glowing fire embers & warm forge/hearth/brazier cinematic glow
                    if (showParticles && bld.isComplete) {
                        if (bld.type in setOf(
                                BuildingType.HOUSE, BuildingType.INN, BuildingType.BAKERY,
                                BuildingType.BLACKSMITH, BuildingType.CHARCOAL, BuildingType.OIL_SMELTER, BuildingType.BREWERY,
                            )
                        ) {
                            val puffs = if (bld.type == BuildingType.HOUSE) 1 else 2
                            for (pIdx in 0 until puffs) {
                                val sp = (tick * 0.068f + bld.id * 0.3f + pIdx * 0.45f) % 1f
                                drawCircle(
                                    color = Color(0xFFE0DDD6).copy(alpha = (1f - sp) * (if (bld.type == BuildingType.HOUSE) 0.34f else 0.56f)),
                                    radius = (2.4f + sp * 6.8f) * z,
                                    center = Offset(cx + 10f * z + sin(sp * 4.5f + pIdx) * 5.2f * z + sp * 5f * z, cy - (34f + sp * 32f) * z),
                                )
                            }
                        }
                        if (bld.type == BuildingType.BRAZIER || bld.type == BuildingType.OIL_SMELTER || bld.type == BuildingType.BLACKSMITH || bld.type == BuildingType.SIEGE_WORKSHOP) {
                            val flick = sin(tick * 0.5f + bld.id) * 2.8f * z
                            val glowR = 26f * z + flick
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0x70FFB84D), Color(0x30FF7A1A), Color.Transparent),
                                    center = Offset(cx, cy - 12f * z),
                                    radius = glowR,
                                ),
                                radius = glowR,
                                center = Offset(cx, cy - 12f * z),
                            )
                            // Rising glowing sparks/embers
                            for (eIdx in 0..3) {
                                val ep = (tick * 0.14f + bld.id * 0.23f + eIdx * 0.25f) % 1f
                                val ex = cx + sin(ep * 8f + eIdx * 2.1f) * 6.5f * z
                                val ey = cy - (14f + ep * 32f) * z
                                drawCircle(
                                    color = Color(0xFFFFD966).copy(alpha = (1f - ep) * 0.92f),
                                    radius = (1.1f + (1f - ep) * 1.2f) * z,
                                    center = Offset(ex, ey),
                                )
                            }
                        }
                        if (settings.dayNightEnabled && bld.type in setOf(
                                BuildingType.KEEP, BuildingType.STONE_KEEP, BuildingType.CITADEL_KEEP,
                                BuildingType.ROYAL_FORTRESS, BuildingType.HOUSE, BuildingType.INN,
                                BuildingType.CHURCH, BuildingType.CATHEDRAL, BuildingType.WATCHTOWER, BuildingType.GATE,
                            )
                        ) {
                            val darkness = ((cos((state.stats.timeOfDay - 0.5f) * 2f * PI) * -0.5f + 0.5f).toFloat()).coerceIn(0f, 1f)
                            if (darkness > 0.10f) {
                                val lr = (28f + sin(tick * 0.21f + bld.id) * 3.2f) * z
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFFFC95C).copy(alpha = darkness * 0.44f), Color(0xFFFF8C26).copy(alpha = darkness * 0.16f), Color.Transparent),
                                        center = Offset(cx, cy - 14f * z),
                                        radius = lr,
                                    ),
                                    radius = lr,
                                    center = Offset(cx, cy - 14f * z),
                                )
                            }
                        }
                    }

                    if (bld.id == state.selectedBuildingId || isBeingMoved) {
                        drawIsoOutline(cx, cy, GameConstants.HALF_TILE_W * z + 2f, GameConstants.HALF_TILE_H * z + 2f, Color(0xFFF3C653), 3f)
                    } else if (state.isDemolishMode && bld.faction == Faction.PLAYER) {
                        drawIsoOutline(cx, cy, GameConstants.HALF_TILE_W * z + 1f, GameConstants.HALF_TILE_H * z + 1f, Color(0xFFE05245), 2.2f)
                    }

                    // Visible structural damage state: scorch cracks, dark smoke & critical fire embers
                    if (bld.isComplete && bld.hp < bld.maxHp * 0.65f) {
                        val dmgRatio = (1f - (bld.hp.toFloat() / bld.maxHp.coerceAtLeast(1))).coerceIn(0f, 1f)
                        val smokeCount = if (bld.hp < bld.maxHp * 0.35f) 4 else 2
                        // Dark crack / scorch streaks across facade
                        drawLine(
                            color = Color(0xFF1A120D).copy(alpha = 0.72f * dmgRatio),
                            start = Offset(cx - 8f * z, cy - 28f * z),
                            end = Offset(cx - 2f * z, cy - 12f * z),
                            strokeWidth = 2.0f * z,
                        )
                        drawLine(
                            color = Color(0xFF1A120D).copy(alpha = 0.65f * dmgRatio),
                            start = Offset(cx + 6f * z, cy - 26f * z),
                            end = Offset(cx + 1f * z, cy - 10f * z),
                            strokeWidth = 1.6f * z,
                        )
                        // Rising charcoal damage smoke puffs
                        for (s in 0 until smokeCount) {
                            val sp = ((tick * 0.045f + s * (1f / smokeCount) + bld.id * 0.13f) % 1f)
                            val sx = cx + sin(sp * 5f + bld.id + s) * 6f * z
                            val sy = cy - 22f * z - sp * 34f * z
                            val sr = (3.5f + sp * 6.5f) * z
                            drawCircle(
                                color = Color(0xFF2B2624).copy(alpha = (1f - sp) * 0.58f * dmgRatio),
                                radius = sr,
                                center = Offset(sx, sy),
                            )
                        }
                        // Critical fire ember flicker below 35% HP
                        if (bld.hp < bld.maxHp * 0.35f) {
                            val flicker = (0.55f + sin(tick * 0.38f + bld.id) * 0.35f).coerceIn(0.2f, 0.9f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFFFFD15C).copy(alpha = flicker), Color(0xFFFF6222).copy(alpha = flicker * 0.65f), Color.Transparent),
                                    center = Offset(cx - 3f * z, cy - 18f * z),
                                    radius = 12f * z,
                                ),
                                radius = 12f * z,
                                center = Offset(cx - 3f * z, cy - 18f * z),
                            )
                        }
                    }

                    if (!bld.isComplete || bld.hp < bld.maxHp || bld.id == state.selectedBuildingId) {
                        val ratio = if (!bld.isComplete) bld.buildProgress else (bld.hp.toFloat() / bld.maxHp.coerceAtLeast(1))
                        val barColor = if (!bld.isComplete) Color(0xFFF3C653) else if (bld.faction == Faction.PLAYER) Color(0xFF5CB85C) else Color(0xFFE05245)
                        drawHealthBar(cx, cy - 50f * z, 36f * z, 4.5f * z, ratio, barColor)
                    }

                    // Prominent "missing worker" warning badge above unstaffed job buildings
                    if (bld.faction == Faction.PLAYER && bld.isComplete &&
                        BuildingCatalog.of(bld.type).workersRequired > 0 && bld.assignedWorkerId == null
                    ) {
                        val bob = sin(tick * 0.28f + bld.id) * 2.5f * z
                        val bx = cx
                        val by = cy - 62f * z + bob
                        drawCircle(Color(0xFFC92E24), radius = 9.5f * z, center = Offset(bx, by))
                        drawCircle(Color(0xFFF5D160), radius = 9.5f * z, center = Offset(bx, by), style = Stroke(width = 1.8f * z))
                        drawIntoCanvas { canvas ->
                            textPaint.textSize = (13f * z).coerceIn(14f, 28f)
                            textPaint.color = android.graphics.Color.WHITE
                            canvas.nativeCanvas.drawText("!", bx, by + 4.5f * z, textPaint)
                        }
                    }
                }

                // Draw units on this tile (ALL NPCs hidden beneath dense FOREST canopy!)
                val tileUnits = unitsByTile[key]
                if (tileUnits != null && isVisible && tile.terrain != TerrainType.FOREST) {
                    val tileBld = buildingsByCoord[key]
                    for (u in tileUnits) {
                        val uScreen = IsometricMath.gridToScreen(u.x, u.y, cam, w, h)
                        val wallElev = if (tileBld != null && CombatSystem.isInfantry(u.type) && tileBld.faction == u.faction) {
                            when {
                                BuildingCatalog.isWallOrTower(tileBld.type) -> -20f * z
                                BuildingCatalog.isGate(tileBld.type) -> -18f * z
                                BuildingCatalog.isStairs(tileBld.type) -> -10f * z
                                else -> 0f
                            }
                        } else 0f
                        // Dashed golden patrol line when a selected unit is actively patrolling
                        if (u.selected && u.order == UnitOrderType.PATROL && u.patrolOrigin != null && u.patrolTarget != null) {
                            val p1 = IsometricMath.gridToScreen(u.patrolOrigin.x + 0.5f, u.patrolOrigin.y + 0.5f, cam, w, h)
                            val p2 = IsometricMath.gridToScreen(u.patrolTarget.x + 0.5f, u.patrolTarget.y + 0.5f, cam, w, h)
                            val o1 = Offset(p1.x, p1.y)
                            val o2 = Offset(p2.x, p2.y)
                            drawLine(
                                color = Color(0xAAF7D55E),
                                start = o1,
                                end = o2,
                                strokeWidth = 2.0f * z,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * z, 6f * z)),
                            )
                            drawCircle(Color(0xFFF7D55E), radius = 3.5f * z, center = o2)
                        }
                        val isMoving = u.path.isNotEmpty()
                        val isMounted = u.type == UnitType.CAVALRY || u.type == UnitType.HORSE_ARCHER
                        val isWheeled = u.type == UnitType.CATAPULT || u.type == UnitType.BATTERING_RAM ||
                            u.type == UnitType.CARAVAN || u.type == UnitType.OX_CART || u.type == UnitType.SIEGE_LADDER
                        val jobType = u.assignedBuildingId?.let { buildingsById[it]?.type }
                        val bob = when {
                            u.workerState == WorkerTaskState.WORKING && (jobType == BuildingType.FARM || jobType == BuildingType.APPLE_ORCHARD) ->
                                sin(u.animPhase * 0.8f) * 2.2f * z
                            u.workerState == WorkerTaskState.WORKING -> abs(sin(u.animPhase)) * -4.2f * z
                            isMoving && isMounted -> -abs(sin(u.animPhase * 1.4f)) * 4.8f * z
                            isMoving && isWheeled -> -abs(sin(u.animPhase * 1.8f)) * 1.3f * z
                            isMoving -> -abs(sin(u.animPhase * 1.3f)) * 3.6f * z
                            else -> 0f
                        }
                        val strideTilt = when {
                            isMoving && isMounted -> sin(u.animPhase * 1.4f) * 6.5f
                            isMoving && isWheeled -> sin(u.animPhase * 2.2f) * 1.8f
                            isMoving -> sin(u.animPhase * 1.3f) * 7.2f * (if (u.facingLeft) -1f else 1f)
                            u.workerState == WorkerTaskState.WORKING -> sin(u.animPhase * 1.1f) * 5.0f * (if (u.facingLeft) -1f else 1f)
                            else -> sin(tick * 0.06f + u.id * 1.1f) * 1.1f
                        }
                        val squashY = when {
                            isMoving && !isWheeled -> 1f + sin(u.animPhase * 2.6f) * 0.048f
                            u.workerState == WorkerTaskState.WORKING -> 1f + sin(u.animPhase * 2f) * 0.04f
                            else -> 1f + sin(tick * 0.08f + u.id * 0.9f) * 0.024f // gentle living idle breathing
                        }
                        val uWalkFrame = walkFrameFor(u.animPhase, active = isMoving || u.workerState == WorkerTaskState.WORKING)
                        val uSprite = atlas.getUnit(u.type, u.faction, u.facingLeft, uWalkFrame, u.id and 3)
                        val uElevPx = if (isWaterTile) 0f else sampleElevPx(u.x, u.y)
                        val drawY = uScreen.y - uElevPx + wallElev

                        // Animated pulsing golden command ring beneath selected units
                        if (u.selected) {
                            val pulse = 1f + sin(tick * 0.24f) * 0.08f
                            drawOval(
                                Color(0x55F3C653),
                                Offset(uScreen.x - 13.5f * z * pulse, drawY - 6.2f * z * pulse),
                                Size(27f * z * pulse, 13.2f * z * pulse),
                            )
                            drawOval(
                                Color(0xFFF7D55E),
                                Offset(uScreen.x - 13.5f * z * pulse, drawY - 6.2f * z * pulse),
                                Size(27f * z * pulse, 13.2f * z * pulse),
                                style = Stroke(width = 2.2f),
                            )
                        }

                        // Trailing footstep/wheel dust puffs behind moving units & cavalry
                        if (showParticles && isMoving && sin(u.animPhase * 2.6f) > 0.72f) {
                            val trailDir = if (u.facingLeft) 1f else -1f
                            drawCircle(
                                color = Color(0x66D6C39E),
                                radius = (if (isMounted || isWheeled) 4.2f else 2.8f) * z,
                                center = Offset(uScreen.x + trailDir * 7f * z, drawY - 2f * z),
                            )
                        }

                        // Dynamic fluttering faction cape ribbon trailing Commanders, Cavalry & Assassins
                        if (u.type in setOf(UnitType.COMMANDER, UnitType.CAVALRY, UnitType.HORSE_ARCHER, UnitType.ASSASSIN)) {
                            val trailDir = if (u.facingLeft) 1f else -1f
                            val flutter = sin(tick * 0.34f + u.id * 1.3f) * (if (isMoving) 4.2f else 2.0f) * z
                            val reach = (if (isMoving) 13.5f else 8.5f) * z
                            val capeColor = when {
                                u.type == UnitType.ASSASSIN -> Color(0xCC1E1C26)
                                u.faction == Faction.PLAYER -> Color(0xD8A82920)
                                u.faction == Faction.ENEMY -> Color(0xD83D224A)
                                else -> Color(0xD8C7952B)
                            }
                            val shoulderY = drawY - (if (isMounted) 22f else 19f) * z + bob
                            val capePath = Path().apply {
                                moveTo(uScreen.x - trailDir * 1.5f * z, shoulderY)
                                quadraticTo(
                                    uScreen.x + trailDir * reach * 0.55f,
                                    shoulderY + 2f * z + flutter * 0.6f,
                                    uScreen.x + trailDir * reach,
                                    shoulderY + 8.5f * z + flutter,
                                )
                                lineTo(uScreen.x + trailDir * reach * 0.65f, shoulderY + 12.2f * z + flutter * 0.7f)
                                quadraticTo(
                                    uScreen.x + trailDir * 2.5f * z,
                                    shoulderY + 10.5f * z,
                                    uScreen.x - trailDir * 1.5f * z,
                                    shoulderY + 4.5f * z,
                                )
                                close()
                            }
                            drawPath(capePath, color = capeColor)
                        }

                        withTransform({
                            translate(left = 0f, top = bob)
                            rotate(degrees = strideTilt, pivot = Offset(uScreen.x, drawY))
                            scale(scaleX = 1f / squashY, scaleY = squashY, pivot = Offset(uScreen.x, drawY))
                        }) {
                            drawImage(
                                image = uSprite,
                                dstOffset = IntOffset((uScreen.x - unitDrawW * 0.5f).roundToInt(), (drawY - 30f * z).roundToInt()),
                                dstSize = IntSize(unitDrawW, unitDrawH),
                                filterQuality = spriteFilter,
                            )
                        }

                        // Physical carried resource bundle visually resting on worker shoulder/arms
                        val carry = u.carryingLabelFa
                        if (carry != null && u.type == UnitType.WORKER) {
                            val dir = if (u.facingLeft) -1f else 1f
                            val bx = uScreen.x + dir * 6.5f * z
                            val by = drawY - 17.5f * z + bob
                            when {
                                carry.contains("چوب") -> {
                                    // Bundled oak timber logs
                                    drawRoundRect(Color(0xFF7D4B26), Offset(bx - 6f * z, by - 3f * z), Size(12f * z, 3.6f * z), androidx.compose.ui.geometry.CornerRadius(1.5f * z))
                                    drawRoundRect(Color(0xFF9E6435), Offset(bx - 5f * z, by - 5.5f * z), Size(11f * z, 3.2f * z), androidx.compose.ui.geometry.CornerRadius(1.5f * z))
                                    drawLine(Color(0xFFD9B87A), Offset(bx, by - 6f * z), Offset(bx, by + 1f * z), strokeWidth = 1.2f * z)
                                }
                                carry.contains("سنگ") -> {
                                    drawRoundRect(Color(0xFFC9C4BA), Offset(bx - 4.5f * z, by - 4.5f * z), Size(9f * z, 7.5f * z), androidx.compose.ui.geometry.CornerRadius(1.5f * z))
                                    drawRect(Color(0xFF8C877E), Offset(bx - 4.5f * z, by - 0.5f * z), Size(9f * z, 3.5f * z))
                                }
                                carry.contains("آهن") -> {
                                    drawCircle(Color(0xFF4F5966), radius = 4.6f * z, center = Offset(bx, by - 1f * z))
                                    drawCircle(Color(0xFFA8B9CC), radius = 1.8f * z, center = Offset(bx - 1.5f * z, by - 2.6f * z))
                                }
                                carry.contains("سیب") -> {
                                    drawCircle(Color(0xFFD93B2F), radius = 3.2f * z, center = Offset(bx - 2f * z, by - 1f * z))
                                    drawCircle(Color(0xFFE8523A), radius = 3.0f * z, center = Offset(bx + 2f * z, by - 1.5f * z))
                                    drawCircle(Color(0xFF7D5029), radius = 1.6f * z, center = Offset(bx, by + 1.5f * z))
                                }
                                carry.contains("گندم") || carry.contains("نان") -> {
                                    drawOval(Color(0xFFF2C94C), Offset(bx - 5.5f * z, by - 3.5f * z), Size(11f * z, 6f * z))
                                }
                                carry.contains("ماهی") -> {
                                    drawOval(Color(0xFF7CC6E8), Offset(bx - 5.5f * z, by - 2.5f * z), Size(11f * z, 4.8f * z))
                                }
                                carry.contains("قیر") -> {
                                    drawCircle(Color(0xFF26222B), radius = 4.2f * z, center = Offset(bx, by - 1f * z))
                                    drawCircle(Color(0x888AA3C4), radius = 1.3f * z, center = Offset(bx - 1.4f * z, by - 2.4f * z))
                                }
                            }
                        }

                        // Subtle metallic glint sheen pulsing on armored knights/soldiers
                        if (showParticles && u.type in setOf(UnitType.COMMANDER, UnitType.SWORDSMAN, UnitType.CAVALRY, UnitType.PIKEMAN)) {
                            val glint = sin(tick * 0.16f + u.id * 2.1f)
                            if (glint > 0.88f) {
                                val ga = ((glint - 0.88f) / 0.12f) * 0.88f
                                val gx = uScreen.x + (if (u.facingLeft) -3f else 3f) * z
                                val gy = drawY - (if (isMounted) 28f else 22f) * z + bob
                                drawLine(Color.White.copy(alpha = ga), Offset(gx - 3.5f * z, gy), Offset(gx + 3.5f * z, gy), strokeWidth = 1.3f * z)
                                drawLine(Color.White.copy(alpha = ga), Offset(gx, gy - 3.5f * z), Offset(gx, gy + 3.5f * z), strokeWidth = 1.3f * z)
                            }
                        }

                        // Animated melee slash arc & sparks while actively attacking
                        if (showParticles && u.attackCooldown > 0.35f && CombatSystem.isInfantry(u.type) && u.type != UnitType.ARCHER && u.type != UnitType.CROSSBOWMAN) {
                            val dir = if (u.facingLeft) -1f else 1f
                            val sa = ((u.attackCooldown - 0.35f) / 0.65f).coerceIn(0f, 1f)
                            val arcTopLeft = Offset(uScreen.x + dir * 2f * z - 12f * z, drawY - 26f * z)
                            drawArc(
                                color = Color(0xFFFFF6D6).copy(alpha = sa * 0.9f),
                                startAngle = if (u.facingLeft) 130f else -50f,
                                sweepAngle = if (u.facingLeft) -110f else 110f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = Size(24f * z, 22f * z),
                                style = Stroke(width = (3.4f * sa).coerceAtLeast(1f) * z),
                            )
                        }

                        // Job-specific worker animations while actively gathering/producing
                        if (u.workerState == WorkerTaskState.WORKING) {
                            val dir = if (u.facingLeft) -1f else 1f
                            when (jobType) {
                                BuildingType.WOODCUTTER -> {
                                    // Swinging axe blade + bursting wood chips
                                    val swing = sin(u.animPhase * 1.4f)
                                    val hand = Offset(uScreen.x + dir * 4f * z, drawY - 17f * z)
                                    val blade = Offset(
                                        hand.x + dir * (10f + swing * 4f) * z,
                                        hand.y - (7f - swing * 12f) * z,
                                    )
                                    drawLine(Color(0xFF6B4423), hand, blade, strokeWidth = 2.4f * z)
                                    drawLine(
                                        Color(0xFFDDE6ED),
                                        blade,
                                        blade + Offset(dir * 3.5f * z, 4f * z),
                                        strokeWidth = 3.2f * z,
                                    )
                                    if (showParticles && swing > 0.3f) {
                                        val burst = (swing - 0.3f) / 0.7f
                                        drawRect(Color(0xFFC79258), Offset(blade.x + dir * burst * 6f * z, blade.y + burst * 8f * z), Size(3.5f * z, 2.2f * z))
                                        drawRect(Color(0xFF9C6434), Offset(blade.x - dir * burst * 4f * z, blade.y + burst * 10f * z), Size(3f * z, 2f * z))
                                    }
                                }
                                BuildingType.QUARRY, BuildingType.IRON_MINE -> {
                                    // Pickaxe strike sparks + stone/dust puffs
                                    val hit = (sin(u.animPhase * 1.5f) * 0.5f + 0.5f)
                                    val sparkCenter = Offset(uScreen.x + dir * 10f * z, drawY - 14f * z)
                                    if (showParticles) {
                                        drawCircle(
                                            Color(0xFFFFD84D).copy(alpha = 0.5f + hit * 0.5f),
                                            radius = (2.2f + hit * 2.5f) * z,
                                            center = sparkCenter,
                                        )
                                        drawCircle(
                                            Color(0xFFBDB6AC).copy(alpha = (1f - hit) * 0.55f),
                                            radius = (3f + (1f - hit) * 4f) * z,
                                            center = sparkCenter + Offset(dir * 2f * z, -(1f - hit) * 8f * z),
                                        )
                                    }
                                }
                                BuildingType.FARM, BuildingType.APPLE_ORCHARD -> {
                                    // Harvest sparkles floating near crops/trees
                                    if (showParticles) {
                                        val sp = (tick * 0.14f + u.id * 0.4f) % 1f
                                        val sparkColor = if (jobType == BuildingType.APPLE_ORCHARD) Color(0xFFFF5C47) else Color(0xFFF6D55C)
                                        drawCircle(sparkColor.copy(alpha = 1f - sp), radius = 2.4f * z, center = Offset(uScreen.x + dir * 7f * z, drawY - (14f + sp * 12f) * z))
                                    }
                                }
                                BuildingType.FISHING_DOCK -> {
                                    // Expanding water ripple ring
                                    if (showParticles) {
                                        val rp = (tick * 0.1f + u.id * 0.3f) % 1f
                                        drawOval(
                                            color = Color(0xFFD6F4FF).copy(alpha = (1f - rp) * 0.75f),
                                            topLeft = Offset(uScreen.x + dir * 10f * z - rp * 10f * z, drawY - 3f * z - rp * 4f * z),
                                            size = Size((6f + rp * 20f) * z, (3f + rp * 8f) * z),
                                            style = Stroke(width = 1.4f * z),
                                        )
                                    }
                                }
                                else -> {
                                    if (showParticles) {
                                        val sp = (sin(tick * 0.4f + u.id) * 0.5f + 0.5f)
                                        drawCircle(
                                            color = Color(0xFFFFD24C).copy(alpha = 0.45f + sp * 0.45f),
                                            radius = (2.5f + sp * 2.2f) * z,
                                            center = Offset(uScreen.x + dir * 8f * z, drawY - 18f * z),
                                        )
                                    }
                                }
                            }
                        }

                        // Carried resource badge above workers & ox carts en route to warehouse
                        u.carryingLabelFa?.let { label ->
                            val py = drawY - 36f * z + bob
                            drawRoundRect(
                                color = Color(0xDD241910),
                                topLeft = Offset(uScreen.x - 21f * z, py - 8f * z),
                                size = Size(42f * z, 12f * z),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * z, 4f * z),
                            )
                            drawIntoCanvas { canvas ->
                                textPaint.textSize = (8.5f * z).coerceIn(11f, 20f)
                                textPaint.color = android.graphics.Color.rgb(248, 216, 108)
                                canvas.nativeCanvas.drawText(label, uScreen.x, py + 1.5f * z, textPaint)
                            }
                        }

                        if (u.hp < u.maxHp || u.selected) {
                            val ratio = u.hp.toFloat() / u.maxHp.coerceAtLeast(1)
                            val c = if (u.faction == Faction.PLAYER) Color(0xFF5CB85C) else Color(0xFFE05245)
                            drawHealthBar(uScreen.x, drawY - 32f * z, 22f * z, 3.5f * z, ratio, c)
                        }
                    }
                }

                if (settings.fogOfWarEnabled && tile.fog == FogState.SHROUDED) {
                    drawQuadOverlay(
                        pTopRaw.x, pTopY, pRightRaw.x, pRightY, pBotRaw.x, pBotY, pLeftRaw.x, pLeftY,
                        Color(0x8816120E), Color.Transparent, 0f,
                    )
                }
            }
        }

        // Render soaring Birds high ABOVE forests and castles with wing-flap scale animation & ground shadows
        if (soaringBirds.isNotEmpty()) {
            for (animal in soaringBirds) {
                val sp = IsometricMath.gridToScreen(animal.x, animal.y, cam, w, h)
                if (sp.x < -50f || sp.x > w + 50f || sp.y < -50f || sp.y > h + 50f) continue
                val lift = 42f * z + sin(animal.animPhase) * 8f * z
                val wingFlap = 0.88f + 0.12f * cos(animal.animPhase * 2.4f)
                val bWalkFrame = walkFrameFor(animal.animPhase * 1.35f, active = true)
                val sprite = atlas.getAnimal(animal.type, animal.facingLeft, bWalkFrame, animal.id % 3)
                val bx = sp.x
                val by = sp.y - animalDraw * 0.7f - lift

                // Ground shadow offset SE beneath soaring bird for realistic altitude depth
                drawOval(
                    color = Color(0x36120D08),
                    topLeft = Offset(sp.x - 6f * z + 10f * z, sp.y - 2f * z + 8f * z),
                    size = Size(12f * z * wingFlap.coerceAtLeast(0.75f), 5f * z),
                )
                withTransform({
                    scale(scaleX = 1f, scaleY = wingFlap, pivot = Offset(bx, by + animalDraw * 0.5f))
                }) {
                    drawImage(
                        image = sprite,
                        dstOffset = IntOffset((bx - animalDraw * 0.5f).roundToInt(), by.roundToInt()),
                        dstSize = IntSize(animalDraw, animalDraw),
                        filterQuality = spriteFilter,
                    )
                }
            }
        }

        // Build placement ghost preview (exact rotated quad on smooth sloped surface)
        val previewPos = state.pendingBuildPos?.let { it.x to it.y } ?: hoverTile
        if (pendingType != null && previewPos != null) {
            val (hx, hy) = previewPos
            if (hx in 0 until mapSize && hy in 0 until mapSize) {
                val pTile = tiles[hy][hx]
                val pFlat = isWaterTerrain(pTile.terrain)
                val valid = canPlaceAt(pendingType, hx, hy)
                val c0 = IsometricMath.gridToScreen(hx.toFloat(), hy.toFloat(), cam, w, h)
                val c1 = IsometricMath.gridToScreen(hx + 1f, hy.toFloat(), cam, w, h)
                val c2 = IsometricMath.gridToScreen(hx + 1f, hy + 1f, cam, w, h)
                val c3 = IsometricMath.gridToScreen(hx.toFloat(), hy + 1f, cam, w, h)
                val e0 = if (pFlat) 0f else vertexElev[hy][hx] * elevUnit
                val e1 = if (pFlat) 0f else vertexElev[hy][hx + 1] * elevUnit
                val e2 = if (pFlat) 0f else vertexElev[hy + 1][hx + 1] * elevUnit
                val e3 = if (pFlat) 0f else vertexElev[hy + 1][hx] * elevUnit
                drawQuadOverlay(
                    c0.x, c0.y - e0, c1.x, c1.y - e1, c2.x, c2.y - e2, c3.x, c3.y - e3,
                    if (valid) Color(0x775CB85C) else Color(0x77E05245),
                    if (valid) Color(0xFFF3C653) else Color(0xFFFF6659),
                    2.5f,
                )
                val pElev = if (pFlat) 0f else sampleElevPx(hx + 0.5f, hy + 0.5f)
                val hp = IsometricMath.gridToScreen(hx + 0.5f, hy + 0.5f, cam, w, h)
                val hyPx = hp.y - pElev
                if (WallAutoTiler.isStraightWall(pendingType) || BuildingCatalog.isGate(pendingType)) {
                    drawWallPlacementPreview(
                        type = pendingType,
                        hx = hx,
                        hy = hy,
                        valid = valid,
                        buildingsByCoord = buildingsByCoord,
                        mapSize = mapSize,
                        cam = cam,
                        w = w,
                        h = h,
                        z = z,
                        sampleElevPx = ::sampleElevPx,
                    )
                    if (BuildingCatalog.isGate(pendingType)) {
                        drawAnimatedGatehouse(
                            bld = BuildingEntity(-1, pendingType, Faction.PLAYER, hx, hy, 100, 100, isOpen = true),
                            openProgress = 1f,
                            cx = hp.x,
                            cy = hyPx,
                            z = z,
                            tick = tick,
                            showTorches = false,
                            alpha = 0.72f,
                        )
                    }
                } else {
                    val ghost = atlas.getBuilding(pendingType, Faction.PLAYER, level = 1, variant = 0, rotStep = rotStep)
                    drawImage(
                        image = ghost,
                        dstOffset = IntOffset((hp.x - bldDrawW * 0.5f).roundToInt(), (hyPx - 52f * z).roundToInt()),
                        dstSize = IntSize(bldDrawW, bldDrawH),
                        alpha = 0.78f,
                        filterQuality = FilterQuality.High,
                    )
                }
            }
        }

        // Move-building ghost preview (exact rotated quad)
        val movingId = state.movingBuildingId
        val movingBld = movingId?.let { buildingsById[it] }
        val movePos = state.pendingMovePos?.let { it.x to it.y } ?: hoverTile
        if (movingId != null && movingBld != null && movePos != null) {
            val (hx, hy) = movePos
            if (hx in 0 until mapSize && hy in 0 until mapSize) {
                val mTile = tiles[hy][hx]
                val mFlat = isWaterTerrain(mTile.terrain)
                val valid = canMoveAt(movingId, hx, hy)
                val c0 = IsometricMath.gridToScreen(hx.toFloat(), hy.toFloat(), cam, w, h)
                val c1 = IsometricMath.gridToScreen(hx + 1f, hy.toFloat(), cam, w, h)
                val c2 = IsometricMath.gridToScreen(hx + 1f, hy + 1f, cam, w, h)
                val c3 = IsometricMath.gridToScreen(hx.toFloat(), hy + 1f, cam, w, h)
                val e0 = if (mFlat) 0f else vertexElev[hy][hx] * elevUnit
                val e1 = if (mFlat) 0f else vertexElev[hy][hx + 1] * elevUnit
                val e2 = if (mFlat) 0f else vertexElev[hy + 1][hx + 1] * elevUnit
                val e3 = if (mFlat) 0f else vertexElev[hy + 1][hx] * elevUnit
                drawQuadOverlay(
                    c0.x, c0.y - e0, c1.x, c1.y - e1, c2.x, c2.y - e2, c3.x, c3.y - e3,
                    if (valid) Color(0x775CB85C) else Color(0x77E05245),
                    if (valid) Color(0xFFF3C653) else Color(0xFFFF6659),
                    2.5f,
                )
                val mElev = if (mFlat) 0f else sampleElevPx(hx + 0.5f, hy + 0.5f)
                val hp = IsometricMath.gridToScreen(hx + 0.5f, hy + 0.5f, cam, w, h)
                val hyPx = hp.y - mElev
                val ghost = atlas.getBuilding(movingBld.type, Faction.PLAYER, movingBld.level, movingBld.id and 3, rotStep)
                drawImage(
                    image = ghost,
                    dstOffset = IntOffset((hp.x - bldDrawW * 0.5f).roundToInt(), (hyPx - 52f * z).roundToInt()),
                    dstSize = IntSize(bldDrawW, bldDrawH),
                    alpha = 0.80f,
                    filterQuality = FilterQuality.High,
                )
            }
        }

        // Projectiles: arrows, catapult boulders & blazing fire pots with motion/smoke trails
        for (p in state.projectiles) {
            val s = IsometricMath.gridToScreen(p.startX, p.startY, cam, w, h)
            val e = IsometricMath.gridToScreen(p.targetX, p.targetY, cam, w, h)
            val t = p.progress
            val arcH = sin(t * PI).toFloat() * (if (p.isBoulder) 75f else 44f) * z
            val px = s.x + (e.x - s.x) * t
            val py = s.y + (e.y - s.y) * t - arcH
            val ptPrev = (t - 0.08f).coerceAtLeast(0f)
            val prevArc = sin(ptPrev * PI).toFloat() * (if (p.isBoulder) 75f else 44f) * z
            val prevX = s.x + (e.x - s.x) * ptPrev
            val prevY = s.y + (e.y - s.y) * ptPrev - prevArc
            when {
                p.isBoulder -> {
                    // Multi-puff trailing stone smoke plume
                    if (showParticles) {
                        for (sm in 1..4) {
                            val ts = (t - sm * 0.045f).coerceAtLeast(0f)
                            val sa = sin(ts * PI).toFloat() * 75f * z
                            val sx = s.x + (e.x - s.x) * ts
                            val sy = s.y + (e.y - s.y) * ts - sa
                            drawCircle(Color(0x55B5ADA1).copy(alpha = (1f - sm * 0.2f) * 0.45f), radius = (2.8f + sm * 1.4f) * z, center = Offset(sx, sy))
                        }
                    }
                    drawLine(Color(0x55B5ADA1), Offset(prevX, prevY), Offset(px, py), strokeWidth = 5f * z)
                    drawCircle(Color(0xFF423E3A), radius = 6.2f * z, center = Offset(px + 0.8f * z, py + 0.8f * z))
                    drawCircle(Color(0xFF8C867E), radius = 5.5f * z, center = Offset(px, py))
                    drawCircle(Color(0xFFCBC4B8), radius = 2.0f * z, center = Offset(px - 1.5f * z, py - 1.8f * z))
                }
                p.isFire -> {
                    // Blazing multi-stage comet trail with embers & dark smoke
                    if (showParticles) {
                        for (sm in 1..5) {
                            val ts = (t - sm * 0.036f).coerceAtLeast(0f)
                            val sa = sin(ts * PI).toFloat() * 44f * z
                            val sx = s.x + (e.x - s.x) * ts
                            val sy = s.y + (e.y - s.y) * ts - sa
                            val c = if (sm <= 2) Color(0xFFFF8C26) else Color(0xFF4B4036)
                            drawCircle(c.copy(alpha = (1f - sm * 0.16f) * 0.55f), radius = (2.2f + sm * 1.6f) * z, center = Offset(sx, sy))
                        }
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x99FF9E2C), Color(0x33FF4D12), Color.Transparent),
                            center = Offset(px, py),
                            radius = 18f * z,
                        ),
                        radius = 18f * z,
                        center = Offset(px, py),
                    )
                    drawLine(Color(0xAAFF6D1F), Offset(prevX, prevY), Offset(px, py), strokeWidth = 4.6f * z)
                    drawCircle(Color(0xFFFF7A1A), radius = 4.8f * z, center = Offset(px, py))
                    drawCircle(Color(0xFFFFEC80), radius = 2.2f * z, center = Offset(px, py))
                }
                else -> {
                    drawLine(Color(0xAA8F6039), Offset(prevX, prevY), Offset(px, py), strokeWidth = 2.1f * z)
                    drawLine(Color(0x99FFFFFF), Offset(prevX, prevY), Offset((prevX + px) * 0.5f, (prevY + py) * 0.5f), strokeWidth = 1.1f * z)
                    drawCircle(Color(0xFFF3E2BA), radius = 2.4f * z, center = Offset(px, py))
                }
            }
            // Cinematic impact burst flash, flying ember sparks & debris shockwave on landing
            if (showParticles && t >= 0.85f) {
                val imp = ((t - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val impR = (if (p.isBoulder) 28f else if (p.isFire) 36f else 13f) * z * imp
                val impColor = when {
                    p.isFire -> Color(0xFFFFA834).copy(alpha = (1f - imp) * 0.88f)
                    p.isBoulder -> Color(0xFFD9CBB4).copy(alpha = (1f - imp) * 0.82f)
                    else -> Color(0xFFFFF7D6).copy(alpha = (1f - imp) * 0.88f)
                }
                drawCircle(color = impColor, radius = impR, center = Offset(e.x, e.y), style = Stroke(width = (3.4f - imp * 2.2f) * z))
                if (p.isFire || p.isBoulder) {
                    val sparks = if (p.isFire) 6 else 4
                    for (sk in 0 until sparks) {
                        val ang = sk * (2.0 * PI / sparks) + p.id
                        val dist = impR * (0.6f + imp * 0.55f)
                        val sx = e.x + cos(ang).toFloat() * dist
                        val sy = e.y + sin(ang).toFloat() * dist * 0.65f - imp * 10f * z
                        val sc = if (p.isFire) Color(0xFFFFD85E) else Color(0xFFB3A99A)
                        drawCircle(sc.copy(alpha = 1f - imp), radius = (2.2f - imp * 1.1f) * z, center = Offset(sx, sy))
                    }
                }
                if (p.isFire) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFE57F).copy(alpha = (1f - imp) * 0.88f), Color(0x99FF6D1F).copy(alpha = (1f - imp) * 0.5f), Color.Transparent),
                            center = Offset(e.x, e.y),
                            radius = impR * 1.35f,
                        ),
                        radius = impR * 1.35f,
                        center = Offset(e.x, e.y),
                    )
                }
            }
        }

        // Floating numbers
        if (settings.showFloatingNumbers && state.floatingTexts.isNotEmpty()) {
            drawIntoCanvas { canvas ->
                textPaint.textSize = (12f * z).coerceIn(18f, 34f)
                for (ft in state.floatingTexts) {
                    val sp = IsometricMath.gridToScreen(ft.x, ft.y, cam, w, h)
                    val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
                    textPaint.color = if (ft.isPositive) {
                        android.graphics.Color.argb(alpha, 245, 214, 96)
                    } else {
                        android.graphics.Color.argb(alpha, 255, 102, 92)
                    }
                    canvas.nativeCanvas.drawText(ft.text, sp.x, sp.y - 34f * z, textPaint)
                }
            }
        }

        // Atmospheric day / night tint
        val t = state.stats.timeOfDay
        val darkness = if (settings.dayNightEnabled) {
            ((cos((t - 0.5f) * 2f * PI) * -0.5f + 0.5f).toFloat()).coerceIn(0f, 1f)
        } else 0f

        // Drifting soft cloud shadows & diagonal golden sunlight shafts during daylight
        if (showParticles) {
            val cloudDrift = (tick * 0.35f) % (w + 480f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x180C1018), Color.Transparent),
                    center = Offset(cloudDrift - 240f, h * 0.34f),
                    radius = 220f,
                ),
                radius = 220f,
                center = Offset(cloudDrift - 240f, h * 0.34f),
            )
            val cloudDrift2 = (tick * 0.22f + w * 0.55f) % (w + 520f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x140C1018), Color.Transparent),
                    center = Offset(cloudDrift2 - 260f, h * 0.68f),
                    radius = 250f,
                ),
                radius = 250f,
                center = Offset(cloudDrift2 - 260f, h * 0.68f),
            )

            // Volumetric diagonal golden god-ray light shafts in morning / daytime / golden hour
            if (darkness < 0.36f) {
                val sunAlpha = (1f - darkness / 0.36f) * 0.14f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFE8AC).copy(alpha = sunAlpha), Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(w * 0.78f, h * 0.78f),
                    ),
                )
                for (ray in 0 until 3) {
                    val rx = w * (0.08f + ray * 0.24f) + sin(tick * 0.02f + ray) * 28f
                    val rayPath = Path().apply {
                        moveTo(rx, 0f)
                        lineTo(rx + w * 0.11f, 0f)
                        lineTo(rx + w * 0.42f, h)
                        lineTo(rx + w * 0.27f, h)
                        close()
                    }
                    drawPath(
                        path = rayPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFEBB8).copy(alpha = sunAlpha * 0.55f), Color.Transparent),
                            start = Offset(rx, 0f),
                            end = Offset(rx + w * 0.34f, h * 0.85f),
                        ),
                    )
                }
            }

            // Soft warm NW atmospheric sun-lens bloom during bright daylight
            if (darkness < 0.25f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x36FFF0C2), Color.Transparent),
                        center = Offset(w * 0.08f, h * 0.06f),
                        radius = minOf(w, h) * 0.52f,
                    ),
                    radius = minOf(w, h) * 0.52f,
                    center = Offset(w * 0.08f, h * 0.06f),
                )
            }

            // Floating sunlit dust motes, drifting golden leaves, and warm firefly embers at dusk & night
            val moteColor = if (darkness > 0.28f) Color(0xFFFFD86B) else Color(0xFFFFF6DC)
            for (i in 0 until 16) {
                val mx = ((i * 137.5f + tick * (0.5f + (i % 3) * 0.2f)) % w)
                val my = ((i * 89.3f + sin(tick * 0.04f + i) * 28f + h) % h)
                val ma = (0.2f + 0.28f * sin(tick * 0.09f + i * 1.7f)).coerceIn(0.06f, 0.58f)
                if (i % 4 == 0 && darkness <= 0.28f) {
                    // Gently tumbling golden leaf drifting on the breeze
                    val leafRot = (tick * 2.2f + i * 47f) % 360f
                    withTransform({ rotate(degrees = leafRot, pivot = Offset(mx, my)) }) {
                        drawOval(Color(0xAAD99B38), Offset(mx - 3.6f, my - 1.6f), Size(7.2f, 3.2f))
                    }
                } else {
                    drawCircle(moteColor.copy(alpha = ma), radius = (1.6f + (i % 2) * 1.2f), center = Offset(mx, my))
                }
            }
        }

        if (settings.dayNightEnabled) {
            if (darkness > 0.08f) {
                drawRect(Color(0xFF0B1226).copy(alpha = darkness * 0.32f))
            } else if (t in 0.2f..0.3f || t in 0.7f..0.8f) {
                drawRect(Color(0xFFE07A2F).copy(alpha = 0.09f))
            }
        }

        // Biome-aware subtle dynamic weather (rain + wet sheen + ripples, valley mist, desert dust, highland snow)
        EnvironmentWeatherRenderer.drawWeather(
            scope = this,
            map = state.selectedMap,
            dayNumber = state.stats.dayNumber,
            timeOfDay = t,
            tick = (tick % 100_000L).toFloat() * 0.06f,
            zoom = z,
            showParticles = showParticles,
        )

        // Subtle cinematic radial vignette framing the sunlit kingdom
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color(0x5A0A0806)),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = maxOf(w, h) * 0.76f,
            ),
        )
    }
}

private fun abs(v: Float): Float = kotlin.math.abs(v)

private fun walkFrameFor(phase: Float, active: Boolean): Int {
    if (!active) return 0
    return when ((phase * 2.1f).toInt() and 7) {
        1 -> 1
        2 -> 2
        3 -> 1
        4 -> 0
        5 -> 3
        6 -> 4
        7 -> 3
        else -> 0
    }
}

private fun isWaterTerrain(t: TerrainType): Boolean =
    t == TerrainType.WATER || t == TerrainType.LAKE || t == TerrainType.WATERFALL

private fun hasNeighborTerrain(
    tiles: Array<Array<com.example.kingdom.core.TileData>>,
    x: Int,
    y: Int,
    mapSize: Int,
    predicate: (TerrainType) -> Boolean,
): Boolean {
    for (dy in -1..1) {
        val ny = y + dy
        if (ny !in 0 until mapSize) continue
        val row = tiles[ny]
        for (dx in -1..1) {
            val nx = x + dx
            if (nx in 0 until mapSize && predicate(row[nx].terrain)) return true
        }
    }
    return false
}

private fun makeRepeatShader(bmp: Bitmap?): BitmapShader? =
    bmp?.let { BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }

private fun buildSmoothVertexElevation(
    tiles: Array<Array<com.example.kingdom.core.TileData>>,
    mapSize: Int,
): Array<FloatArray> {
    val size = mapSize + 1
    var grid = Array(size) { FloatArray(size) }
    if (tiles.isEmpty()) return grid

    val pinned = Array(size) { BooleanArray(size) }
    for (vy in 0 until size) {
        for (vx in 0 until size) {
            var sum = 0f
            var cnt = 0
            var touchFlat = false
            for (dy in -1..0) {
                val ty = vy + dy
                if (ty !in 0 until tiles.size) continue
                val row = tiles[ty]
                for (dx in -1..0) {
                    val tx = vx + dx
                    if (tx !in 0 until row.size) continue
                    val tile = row[tx]
                    val t = tile.terrain
                    if (isWaterTerrain(t) || t == TerrainType.BRIDGE || t == TerrainType.PITCH_MARSH) {
                        touchFlat = true
                    }
                    sum += tile.elevation.toFloat()
                    cnt++
                }
            }
            pinned[vy][vx] = touchFlat
            grid[vy][vx] = if (touchFlat || cnt == 0) 0f else sum / cnt
        }
    }

    // Two gentle Gaussian-weighted smoothing passes turn stepped elevations into rolling curved hills
    repeat(2) {
        val next = Array(size) { FloatArray(size) }
        for (vy in 0 until size) {
            for (vx in 0 until size) {
                if (pinned[vy][vx]) {
                    next[vy][vx] = 0f
                    continue
                }
                var acc = 0f
                var weight = 0f
                for (ky in -1..1) {
                    val ny = (vy + ky).coerceIn(0, size - 1)
                    val wy = if (ky == 0) 2f else 1f
                    for (kx in -1..1) {
                        val nx = (vx + kx).coerceIn(0, size - 1)
                        val wx = if (kx == 0) 2f else 1f
                        val w = wx * wy
                        acc += grid[ny][nx] * w
                        weight += w
                    }
                }
                next[vy][vx] = acc / weight
            }
        }
        grid = next
    }
    return grid
}

private fun terrainBaseColor(type: TerrainType, variant: Int): Int = when (type) {
    TerrainType.GRASS -> when (variant and 3) {
        0 -> 0xFF5F9440.toInt()
        1 -> 0xFF598D3B.toInt()
        2 -> 0xFF548436.toInt()
        else -> 0xFF659A46.toInt()
    }
    TerrainType.FERTILE -> 0xFF4A852F.toInt()
    TerrainType.FOREST -> 0xFF45742D.toInt()
    TerrainType.SAND -> if ((variant and 1) == 0) 0xFFD9B675.toInt() else 0xFFCFAC6A.toInt()
    TerrainType.ROAD -> 0xFFB89461.toInt()
    TerrainType.WATER -> 0xFF2D82C4.toInt()
    TerrainType.LAKE -> 0xFF1D6098.toInt()
    TerrainType.WATERFALL -> 0xFF2E83C2.toInt()
    TerrainType.BRIDGE -> 0xFF2B76B0.toInt()
    TerrainType.PITCH_MARSH -> 0xFF3E352A.toInt()
    TerrainType.CLIFF -> 0xFF7B7161.toInt()
    TerrainType.STONE_DEPOSIT -> 0xFF7F846A.toInt()
    TerrainType.IRON_DEPOSIT -> 0xFF6E6B5D.toInt()
    TerrainType.MOUNTAIN -> 0xFF6E6557.toInt()
}

private fun applySlopeShade(argb: Int, delta: Float): Int {
    val factor = (1f + delta).coerceIn(0.60f, 1.32f)
    val r = (android.graphics.Color.red(argb) * factor).toInt().coerceIn(0, 255)
    val g = (android.graphics.Color.green(argb) * factor).toInt().coerceIn(0, 255)
    val b = (android.graphics.Color.blue(argb) * factor).toInt().coerceIn(0, 255)
    return android.graphics.Color.rgb(r, g, b)
}

private fun DrawScope.drawIsoDiamond(cx: Float, cy: Float, hw: Float, hh: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx, cy - hh)
        lineTo(cx + hw, cy)
        lineTo(cx, cy + hh)
        lineTo(cx - hw, cy)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawQuadOverlay(
    tx: Float, ty: Float, rx: Float, ry: Float,
    bx: Float, by: Float, lx: Float, ly: Float,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float,
) {
    val path = Path().apply {
        moveTo(tx, ty)
        lineTo(rx, ry)
        lineTo(bx, by)
        lineTo(lx, ly)
        close()
    }
    if (fillColor.alpha > 0f) drawPath(path, color = fillColor)
    if (strokeWidth > 0f && strokeColor.alpha > 0f) drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawIsoOutline(cx: Float, cy: Float, hw: Float, hh: Float, color: Color, strokeWidth: Float) {
    val path = Path().apply {
        moveTo(cx, cy - hh)
        lineTo(cx + hw, cy)
        lineTo(cx, cy + hh)
        lineTo(cx - hw, cy)
        close()
    }
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawHealthBar(cx: Float, cy: Float, w: Float, h: Float, ratio: Float, color: Color) {
    drawRect(color = Color(0xCC18120D), topLeft = Offset(cx - w * 0.5f, cy), size = Size(w, h))
    drawRect(
        color = color,
        topLeft = Offset(cx - w * 0.5f + 1f, cy + 1f),
        size = Size((w - 2f) * ratio.coerceIn(0f, 1f), (h - 2f).coerceAtLeast(1f)),
    )
}
