package com.example.kingdom.world

import com.example.kingdom.core.AnimalEntity
import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.FogState
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.MapTemplate
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.core.WorldChunk
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates expansive 72x72 chunked medieval maps across 3 distinct biomes:
 * River Valley (with waterfall & fish lake), Desert Oasis, and Highland Cascades.
 */
object WorldMapGenerator {
    val playerStart = GridPoint(13, 56)
    val enemyStart = GridPoint(57, 14)
    val tradePost = GridPoint(36, 36)
    val westVillage = GridPoint(16, 26)
    val southOasis = GridPoint(50, 52)

    fun generate(
        seed: Long = 20261227L,
        template: MapTemplate = MapTemplate.RIVER_VALLEY,
    ): Array<Array<TileData>> {
        val rng = Random(seed)
        val size = GameConstants.MAP_SIZE

        val tiles = Array(size) { y ->
            Array(size) { x ->
                val diag = (x + (size - 1 - y)).toFloat() / ((size - 1) * 2f)
                val riverCenter = when (template) {
                    MapTemplate.RIVER_VALLEY -> (size * 0.5f) + sin(x * 0.14f) * 4.4f + sin(x * 0.31f + 1.2f) * 1.4f + (x - size * 0.5f) * -0.18f
                    MapTemplate.DESERT_OASIS -> (size * 0.52f) + sin(x * 0.11f) * 2.8f + sin(x * 0.27f) * 0.9f
                    MapTemplate.HIGHLAND_CASCADES -> (size * 0.46f) + sin(x * 0.19f) * 5.2f + sin(x * 0.37f + 0.6f) * 1.3f
                    MapTemplate.TWO_RIVERS -> (size * 0.36f) + sin(x * 0.14f) * 3.2f + sin(x * 0.29f) * 0.9f
                    MapTemplate.TWIN_BRIDGES -> (size * 0.50f) + sin(x * 0.08f) * 2.1f + sin(x * 0.24f) * 0.6f
                    MapTemplate.EMERALD_DELTA -> (size * 0.48f) + sin(x * 0.22f) * 6.2f + sin(x * 0.41f) * 1.5f
                    MapTemplate.GOLDEN_STEPPE -> (size * 0.56f) + sin(x * 0.10f) * 2.4f + sin(x * 0.25f) * 0.8f
                    MapTemplate.IRON_FJORD -> (size * 0.45f) + sin(x * 0.18f) * 3.6f + sin(x * 0.34f) * 1.0f
                    MapTemplate.LION_HEART_PASS -> (size * 0.50f) + (x - size * 0.5f) * 0.12f + sin(x * 0.17f) * 1.2f
                    MapTemplate.SAND_CITADEL -> (size * 0.48f) + sin(x * 0.13f) * 2.6f + sin(x * 0.29f) * 0.8f
                    MapTemplate.VOLCANIC_CRATER -> -10f
                    MapTemplate.ROYAL_ISLAND -> -10f
                }
                val river2Center = if (template == MapTemplate.TWO_RIVERS) {
                    (size * 0.66f) - sin(x * 0.15f) * 3.4f + sin(x * 0.33f) * 0.8f
                } else -20f
                val riverWobble = sin(x * 0.23f + y * 0.19f) * 0.42f
                val distToRiver = abs(y - riverCenter) - riverWobble * 0.6f
                val distToRiver2 = abs(y - river2Center) - riverWobble * 0.5f
                val distFromCenter = hypot((x - size * 0.5f), (y - size * 0.5f))

                val terrain = when {
                    x <= 1 || y <= 1 || x >= size - 2 || y >= size - 2 -> TerrainType.MOUNTAIN
                    template == MapTemplate.ROYAL_ISLAND && distFromCenter in 16f..22f -> TerrainType.LAKE
                    template == MapTemplate.VOLCANIC_CRATER && distFromCenter in 24f..28f -> TerrainType.CLIFF
                    template == MapTemplate.LION_HEART_PASS && abs((x + y) - size) < 8 && distFromCenter > 9f -> TerrainType.CLIFF
                    template.isDesert && !template.isHighland && distToRiver < 1.3f && x in 18..54 -> TerrainType.WATER
                    !template.isDesert && (distToRiver < 1.7f || distToRiver2 < 1.5f) -> TerrainType.WATER
                    template == MapTemplate.VOLCANIC_CRATER -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.11f -> TerrainType.PITCH_MARSH
                            r < 0.19f -> pickDepositTerrain(rng)
                            r < 0.28f -> TerrainType.CLIFF
                            r < 0.36f -> TerrainType.FERTILE
                            else -> TerrainType.SAND
                        }
                    }
                    template.isDesert -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.05f -> pickDepositTerrain(rng)
                            r < 0.09f -> TerrainType.PITCH_MARSH
                            r < 0.16f -> TerrainType.FERTILE
                            r < 0.22f -> TerrainType.FOREST
                            else -> TerrainType.SAND
                        }
                    }
                    template.isHighland -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.09f -> TerrainType.CLIFF
                            r < 0.16f -> pickDepositTerrain(rng)
                            r < 0.36f -> TerrainType.FOREST
                            r < 0.48f -> TerrainType.FERTILE
                            else -> TerrainType.GRASS
                        }
                    }
                    template == MapTemplate.EMERALD_DELTA -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.28f -> TerrainType.FERTILE
                            r < 0.50f -> TerrainType.FOREST
                            r < 0.54f -> pickDepositTerrain(rng)
                            else -> TerrainType.GRASS
                        }
                    }
                    diag > 0.62f -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.06f -> pickDepositTerrain(rng)
                            r < 0.11f -> TerrainType.PITCH_MARSH
                            r < 0.17f -> TerrainType.FOREST
                            else -> TerrainType.SAND
                        }
                    }
                    else -> {
                        val r = rng.nextFloat()
                        when {
                            r < 0.20f -> TerrainType.FERTILE
                            r < 0.35f -> TerrainType.FOREST
                            r < 0.38f -> pickDepositTerrain(rng)
                            r < 0.40f -> TerrainType.PITCH_MARSH
                            else -> TerrainType.GRASS
                        }
                    }
                }

                val hillWave = sin(x * 0.22f + seed % 13) * kotlin.math.cos(y * 0.19f + seed % 7)
                val ridgeWave = sin((x + y) * 0.14f) * 0.5f + kotlin.math.cos((x - y) * 0.17f) * 0.5f
                val landElevation = when {
                    terrain == TerrainType.MOUNTAIN -> 3
                    terrain == TerrainType.CLIFF -> 2
                    terrain == TerrainType.WATER || terrain == TerrainType.LAKE || terrain == TerrainType.BRIDGE -> 0
                    terrain == TerrainType.WATERFALL -> 1
                    terrain == TerrainType.STONE_DEPOSIT || terrain == TerrainType.IRON_DEPOSIT -> 1
                    template.isHighland && (hillWave > 0.35f || ridgeWave > 0.45f) -> 2
                    hillWave > 0.48f -> 2
                    hillWave > 0.16f || ridgeWave > 0.35f -> 1
                    else -> 0
                }

                TileData(
                    x = x,
                    y = y,
                    terrain = terrain,
                    variant = rng.nextInt(4),
                    elevation = landElevation,
                    fog = FogState.UNEXPLORED,
                    resourceAmount = when (terrain) {
                        TerrainType.FOREST -> 50
                        TerrainType.STONE_DEPOSIT -> 450
                        TerrainType.IRON_DEPOSIT -> 360
                        TerrainType.PITCH_MARSH -> 300
                        else -> 0
                    },
                )
            }
        }

        // Carve rich sparkling fishing lakes per template
        carveLake(tiles, 21, 52, 4.2f)
        carveLake(tiles, 44, 42, 3.8f)
        when (template) {
            MapTemplate.DESERT_OASIS, MapTemplate.SAND_CITADEL -> {
                carveLake(tiles, 36, 36, 5.2f)
                setCluster(tiles, 36, 36, 7, TerrainType.FERTILE)
            }
            MapTemplate.HIGHLAND_CASCADES, MapTemplate.IRON_FJORD -> {
                carveLake(tiles, 26, 20, 4.4f)
            }
            MapTemplate.EMERALD_DELTA -> {
                carveLake(tiles, 28, 30, 4.0f)
                carveLake(tiles, 50, 26, 3.5f)
            }
            MapTemplate.ROYAL_ISLAND -> {
                clearZone(tiles, 36, 36, 10, TerrainType.FERTILE)
            }
            else -> {}
        }

        // Sculpt dramatic waterfall cliffs feeding lakes & rivers
        placeWaterfall(tiles, 21, 47)
        placeWaterfall(tiles, 22, 47)
        if (template.isHighland || template == MapTemplate.EMERALD_DELTA) {
            placeWaterfall(tiles, 26, 15)
            placeWaterfall(tiles, 27, 15)
            placeWaterfall(tiles, 45, 34)
        }

        // Wide stone bridges across rivers / island moat
        val bridges = if (template == MapTemplate.TWIN_BRIDGES) {
            listOf(GridPoint(22, 36), GridPoint(50, 36))
        } else {
            listOf(
                GridPoint(14, 39),
                GridPoint(25, 37),
                GridPoint(36, 36),
                GridPoint(48, 34),
                GridPoint(59, 31),
                GridPoint(36, 19),
                GridPoint(36, 53),
                GridPoint(19, 36),
                GridPoint(53, 36),
            )
        }
        for (y in 2 until size - 2) {
            for (x in 2 until size - 2) {
                val t = tiles[y][x].terrain
                if (t == TerrainType.WATER || (template == MapTemplate.ROYAL_ISLAND && t == TerrainType.LAKE)) {
                    val nearBridge = bridges.any { abs(it.x - x) <= 1 && abs(it.y - y) <= 3 }
                    if (nearBridge) {
                        tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.BRIDGE, elevation = 0)
                    }
                }
            }
        }

        // Road network connecting settlements
        carveRoad(tiles, playerStart, tradePost)
        carveRoad(tiles, tradePost, enemyStart)
        carveRoad(tiles, playerStart, westVillage)
        carveRoad(tiles, westVillage, tradePost)
        carveRoad(tiles, playerStart, southOasis)
        carveRoad(tiles, southOasis, tradePost)
        carveRoad(tiles, southOasis, enemyStart)

        // Clear generous buildable strongholds
        val pFill = if (template.isDesert) TerrainType.SAND else TerrainType.GRASS
        clearZone(tiles, playerStart.x, playerStart.y, 7, pFill)
        clearZone(tiles, enemyStart.x, enemyStart.y, 7, if (template.isDesert) TerrainType.SAND else TerrainType.GRASS)
        clearZone(tiles, tradePost.x, tradePost.y, 3, pFill)
        clearZone(tiles, westVillage.x, westVillage.y, 3, pFill)
        clearZone(tiles, southOasis.x, southOasis.y, 3, TerrainType.FERTILE)

        // Guaranteed lush resources & clear stone/iron deposit zones near player base
        setCluster(tiles, playerStart.x - 6, playerStart.y + 6, 3, TerrainType.FERTILE)
        setCluster(tiles, playerStart.x + 8, playerStart.y + 4, 4, TerrainType.FOREST)
        setCluster(tiles, playerStart.x - 8, playerStart.y + 1, 3, TerrainType.FOREST)
        for (dy in -1..0) for (dx in -1..1) {
            setDeposit(tiles, playerStart.x - 5 + dx, playerStart.y - 5 + dy, TerrainType.STONE_DEPOSIT, 450)
        }
        for (dy in -1..0) for (dx in 0..1) {
            setDeposit(tiles, playerStart.x + 7 + dx, playerStart.y - 5 + dy, TerrainType.IRON_DEPOSIT, 380)
        }
        setDeposit(tiles, playerStart.x + 4, playerStart.y + 8, TerrainType.PITCH_MARSH, 320)

        // Scenic corner mountain ranges
        for (y in 0 until size) {
            for (x in 0 until size) {
                val distNW = hypot((x - 4).toFloat(), (y - 4).toFloat())
                val distNE = hypot((x - (size - 4)).toFloat(), (y - 4).toFloat())
                val distSE = hypot((x - (size - 4)).toFloat(), (y - (size - 4)).toFloat())
                if (distNW < 6f || distNE < 5.5f || distSE < 5f) {
                    tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.MOUNTAIN, elevation = 2)
                }
            }
        }

        // Prominent multi-tile bubbling pitch marshes (مرداب قیر) for pitch rigs & boiling oil defense
        carvePitchMarsh(tiles, playerStart.x + 4, playerStart.y + 8, 2.7f)
        carvePitchMarsh(tiles, 30, 44, 2.5f)
        carvePitchMarsh(tiles, 48, 28, 2.6f)
        if (template == MapTemplate.VOLCANIC_CRATER) {
            carvePitchMarsh(tiles, 24, 34, 3.0f)
            carvePitchMarsh(tiles, 44, 48, 3.0f)
        } else if (template.isDesert) {
            carvePitchMarsh(tiles, 42, 50, 2.6f)
        }

        // Preserve player fishing lake & waterfall beauty right next to valley
        carveLake(tiles, 21, 52, 3.6f)
        placeWaterfall(tiles, 21, 48)
        placeWaterfall(tiles, 22, 48)

        return tiles
    }

    fun spawnWildlife(
        tiles: Array<Array<TileData>>,
        nextId: () -> Int,
        seed: Long = 9001L,
    ): List<AnimalEntity> {
        val rng = Random(seed)
        val animals = mutableListOf<AnimalEntity>()
        val size = tiles.size

        // Spawn swimming FISH inside lakes & rivers
        for (attempt in 0 until 180) {
            if (animals.count { it.type == AnimalType.FISH } >= 18) break
            val x = rng.nextInt(3, size - 3)
            val y = rng.nextInt(3, size - 3)
            val t = tiles[y][x].terrain
            if (t == TerrainType.LAKE || t == TerrainType.WATER) {
                animals.add(
                    AnimalEntity(
                        id = nextId(),
                        type = AnimalType.FISH,
                        x = x + 0.5f,
                        y = y + 0.5f,
                        targetX = x + 0.5f,
                        targetY = y + 0.5f,
                        speed = 0.55f,
                        animPhase = rng.nextFloat() * 6f,
                    )
                )
            }
        }

        // Spawn grazing DEER & SHEEP near meadows and forests
        for (attempt in 0 until 200) {
            if (animals.count { it.type == AnimalType.DEER || it.type == AnimalType.SHEEP } >= 16) break
            val x = rng.nextInt(4, size - 4)
            val y = rng.nextInt(4, size - 4)
            val t = tiles[y][x].terrain
            if (t == TerrainType.GRASS || t == TerrainType.FERTILE || t == TerrainType.FOREST) {
                val type = if (t == TerrainType.FERTILE || rng.nextFloat() < 0.45f) AnimalType.SHEEP else AnimalType.DEER
                animals.add(
                    AnimalEntity(
                        id = nextId(),
                        type = type,
                        x = x + 0.5f,
                        y = y + 0.5f,
                        targetX = x + 0.5f,
                        targetY = y + 0.5f,
                        speed = 0.45f,
                        animPhase = rng.nextFloat() * 6f,
                    )
                )
            }
        }

        // Spawn prowling WOLVES on wild edges
        for (i in 0 until 4) {
            animals.add(
                AnimalEntity(
                    id = nextId(),
                    type = AnimalType.WOLF,
                    x = (28 + i * 6).toFloat(),
                    y = (18 + i * 5).toFloat(),
                    targetX = (28 + i * 6).toFloat(),
                    targetY = (18 + i * 5).toFloat(),
                    speed = 0.85f,
                )
            )
        }

        // Spawn soaring BIRDS gliding across the valley in lively flocks
        for (i in 0 until 18) {
            val bx = rng.nextInt(6, size - 6).toFloat()
            val by = rng.nextInt(6, size - 6).toFloat()
            animals.add(
                AnimalEntity(
                    id = nextId(),
                    type = AnimalType.BIRD,
                    x = bx,
                    y = by,
                    targetX = (bx + rng.nextInt(-14, 15)).coerceIn(5f, size - 5f),
                    targetY = (by + rng.nextInt(-12, 13)).coerceIn(5f, size - 5f),
                    speed = 1.4f + rng.nextFloat() * 0.7f,
                    animPhase = rng.nextFloat() * 6f,
                )
            )
        }

        return animals
    }

    private fun carveLake(tiles: Array<Array<TileData>>, cx: Int, cy: Int, radius: Float) {
        val size = tiles.size
        val r = radius.toInt() + 2
        for (y in (cy - r).coerceAtLeast(2)..(cy + r).coerceAtMost(size - 3)) {
            for (x in (cx - r).coerceAtLeast(2)..(cx + r).coerceAtMost(size - 3)) {
                val dx = (x - cx).toFloat()
                val dy = (y - cy).toFloat()
                val ang = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()
                val organicEdge = sin(ang * 3f + cx * 0.5f) * 0.55f + kotlin.math.cos(ang * 5f + cy * 0.4f) * 0.32f
                val d = hypot(dx, dy)
                if (d <= radius + organicEdge) {
                    tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.LAKE, elevation = 0, resourceAmount = 500)
                }
            }
        }
    }

    private fun placeWaterfall(tiles: Array<Array<TileData>>, x: Int, y: Int) {
        if (x in 2 until tiles.size - 2 && y in 3 until tiles.size - 2) {
            tiles[y - 1][x] = tiles[y - 1][x].copy(terrain = TerrainType.CLIFF, elevation = 2)
            tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.WATERFALL, elevation = 1)
        }
    }

    private fun pickDepositTerrain(rng: Random): TerrainType =
        if (rng.nextBoolean()) TerrainType.STONE_DEPOSIT else TerrainType.IRON_DEPOSIT

    fun buildChunks(): List<WorldChunk> {
        val list = mutableListOf<WorldChunk>()
        for (cy in 0 until GameConstants.CHUNKS_PER_SIDE) {
            for (cx in 0 until GameConstants.CHUNKS_PER_SIDE) {
                list.add(WorldChunk(cx, cy))
            }
        }
        return list
    }

    private fun clearZone(tiles: Array<Array<TileData>>, cx: Int, cy: Int, radius: Int, fill: TerrainType) {
        val size = tiles.size
        for (y in (cy - radius).coerceAtLeast(2)..(cy + radius).coerceAtMost(size - 3)) {
            for (x in (cx - radius).coerceAtLeast(2)..(cx + radius).coerceAtMost(size - 3)) {
                if (hypot((x - cx).toFloat(), (y - cy).toFloat()) <= radius) {
                    val cur = tiles[y][x].terrain
                    if (cur != TerrainType.WATER && cur != TerrainType.LAKE && cur != TerrainType.WATERFALL && cur != TerrainType.BRIDGE) {
                        tiles[y][x] = tiles[y][x].copy(terrain = fill, elevation = 0, resourceAmount = 0)
                    }
                }
            }
        }
    }

    private fun setCluster(tiles: Array<Array<TileData>>, cx: Int, cy: Int, radius: Int, terrain: TerrainType) {
        val size = tiles.size
        for (y in (cy - radius).coerceAtLeast(2)..(cy + radius).coerceAtMost(size - 3)) {
            for (x in (cx - radius).coerceAtLeast(2)..(cx + radius).coerceAtMost(size - 3)) {
                if (hypot((x - cx).toFloat(), (y - cy).toFloat()) <= radius + 0.25f &&
                    tiles[y][x].terrain != TerrainType.WATER &&
                    tiles[y][x].terrain != TerrainType.LAKE &&
                    tiles[y][x].terrain != TerrainType.WATERFALL &&
                    tiles[y][x].terrain != TerrainType.BRIDGE
                ) {
                    tiles[y][x] = tiles[y][x].copy(
                        terrain = terrain,
                        resourceAmount = if (terrain == TerrainType.FOREST) 50 else 0,
                    )
                }
            }
        }
    }

    private fun setDeposit(tiles: Array<Array<TileData>>, x: Int, y: Int, terrain: TerrainType, amount: Int) {
        if (x in 2 until tiles.size - 2 && y in 2 until tiles.size - 2) {
            tiles[y][x] = tiles[y][x].copy(terrain = terrain, elevation = 1, resourceAmount = amount)
        }
    }

    private fun carvePitchMarsh(tiles: Array<Array<TileData>>, cx: Int, cy: Int, radius: Float) {
        val size = tiles.size
        val r = radius.toInt() + 1
        for (y in (cy - r).coerceAtLeast(3)..(cy + r).coerceAtMost(size - 4)) {
            for (x in (cx - r).coerceAtLeast(3)..(cx + r).coerceAtMost(size - 4)) {
                val dx = (x - cx).toFloat()
                val dy = (y - cy).toFloat()
                val dist = hypot(dx, dy)
                val ang = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()
                // Multi-frequency organic wobble so pitch marshes form curved natural tar bogs
                val wobble = sin(ang * 3f + cx * 0.7f) * 0.62f + kotlin.math.cos(ang * 5f - cy * 0.5f) * 0.35f + sin(x * 1.1f + y * 0.8f) * 0.28f
                if (dist <= radius + wobble) {
                    val t = tiles[y][x].terrain
                    if (t != TerrainType.WATER && t != TerrainType.LAKE && t != TerrainType.WATERFALL &&
                        t != TerrainType.BRIDGE && t != TerrainType.ROAD && t != TerrainType.MOUNTAIN
                    ) {
                        tiles[y][x] = tiles[y][x].copy(
                            terrain = TerrainType.PITCH_MARSH,
                            elevation = 0,
                            resourceAmount = 360,
                        )
                    }
                }
            }
        }
    }

    private fun carveRoad(tiles: Array<Array<TileData>>, from: GridPoint, to: GridPoint) {
        var x = from.x
        var y = from.y
        var steps = 0
        while ((x != to.x || y != to.y) && steps < GameConstants.MAP_SIZE * 4) {
            steps++
            val t = tiles[y][x].terrain
            if (t == TerrainType.WATER || t == TerrainType.LAKE) {
                tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.BRIDGE, elevation = 0)
            } else if (t != TerrainType.BRIDGE && t != TerrainType.WATERFALL) {
                tiles[y][x] = tiles[y][x].copy(terrain = TerrainType.ROAD, elevation = 0)
            }
            val dx = to.x - x
            val dy = to.y - y
            if (abs(dx) >= abs(dy)) {
                x += if (dx > 0) 1 else -1
            } else {
                y += if (dy > 0) 1 else -1
            }
        }
    }

    fun isInBounds(x: Int, y: Int): Boolean =
        x in 0 until GameConstants.MAP_SIZE && y in 0 until GameConstants.MAP_SIZE
}
