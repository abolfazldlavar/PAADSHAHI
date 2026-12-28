package com.example.kingdom.world

import com.example.kingdom.core.AnimalEntity
import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.core.UnitEntity
import kotlin.random.Random
import kotlin.math.hypot

/**
 * Slow, deterministic world ecology. A felled tree leaves a timed clearing; a new
 * sapling colony is planted in a nearby suitable tile rather than on the stump.
 */
object EcologySystem {
    fun advanceForestRegrowth(
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
        deltaSeconds: Float,
        units: List<UnitEntity> = emptyList(),
    ): Array<Array<TileData>> {
        if (deltaSeconds <= 0f) return tiles
        var next = tiles
        var copied = false
        val occupied = buildings.asSequence().map { it.y * GameConstants.MAP_SIZE + it.x }.toHashSet()
        units.forEach { occupied.add(it.y.toInt() * GameConstants.MAP_SIZE + it.x.toInt()) }

        for (y in tiles.indices) for (x in tiles[y].indices) {
            val tile = next[y][x]
            if (tile.regrowthTimerSeconds <= 0f) continue
            val remaining = tile.regrowthTimerSeconds - deltaSeconds
            if (remaining > 0f) {
                if (!copied) { next = Array(tiles.size) { row -> tiles[row].copyOf() }; copied = true }
                next[y][x] = tile.copy(regrowthTimerSeconds = remaining)
                continue
            }

            val candidates = ArrayList<Pair<Int, Int>>()
            for (radius in 1..4) {
                for (dy in -radius..radius) for (dx in -radius..radius) {
                    if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != radius) continue
                    val nx = x + dx
                    val ny = y + dy
                    val candidate = next.getOrNull(ny)?.getOrNull(nx) ?: continue
                    val key = ny * GameConstants.MAP_SIZE + nx
                    if (key in occupied) continue
                    if (candidate.terrain != TerrainType.GRASS && candidate.terrain != TerrainType.FERTILE) continue
                    if (candidate.regrowthTimerSeconds > 0f) continue
                    candidates.add(nx to ny)
                }
                if (candidates.isNotEmpty()) break
            }

            if (!copied) { next = Array(tiles.size) { row -> tiles[row].copyOf() }; copied = true }
            // The original clearing stays open. If no suitable tile exists, retry later.
            next[y][x] = tile.copy(regrowthTimerSeconds = if (candidates.isEmpty()) 30f else 0f)
            if (candidates.isNotEmpty()) {
                val index = ((x * 73856093L) xor (y * 19349663L) xor (tile.variant * 83492791L)).toInt().ushr(1) % candidates.size
                val (nx, ny) = candidates[index]
                val target = next[ny][nx]
                next[ny][nx] = target.copy(
                    terrain = TerrainType.FOREST,
                    variant = ((x + y + target.variant + 1) and 3),
                    resourceAmount = 50,
                    regrowthTimerSeconds = 0f,
                )
            }
        }
        return next
    }

    /** Replaces a small number of hunted animals over time; avoids instant population resets. */
    fun replenishWildlife(
        current: List<AnimalEntity>,
        tiles: Array<Array<TileData>>,
        nextId: () -> Int,
        seed: Long,
        maxAdded: Int = 2,
    ): List<AnimalEntity> {
        if (tiles.isEmpty() || maxAdded <= 0) return current
        val result = current.toMutableList()
        val rng = Random(seed)
        val targets = listOf(
            AnimalType.DEER to 8,
            AnimalType.SHEEP to 8,
            AnimalType.WOLF to 4,
            AnimalType.BIRD to 18,
            AnimalType.FISH to 18,
        )
        var added = 0
        for ((type, targetCount) in targets) {
            if (added >= maxAdded) break
            val count = result.count { it.type == type }
            if (count >= targetCount) continue
            var spawned = false
            repeat(80) {
                if (spawned) return@repeat
                val x = rng.nextInt(3, tiles[0].size - 3)
                val y = rng.nextInt(3, tiles.size - 3)
                val terrain = tiles[y][x].terrain
                val habitat = when (type) {
                    AnimalType.FISH -> terrain == TerrainType.WATER || terrain == TerrainType.LAKE
                    AnimalType.WOLF -> terrain == TerrainType.GRASS || terrain == TerrainType.FOREST
                    AnimalType.BIRD -> terrain.walkable
                    AnimalType.DEER, AnimalType.SHEEP -> terrain == TerrainType.GRASS || terrain == TerrainType.FERTILE || terrain == TerrainType.FOREST
                }
                if (!habitat) return@repeat
                if (result.any { hypot(it.x - (x + 0.5f), it.y - (y + 0.5f)) < 1.6f }) return@repeat
                val px = x + 0.5f
                val py = y + 0.5f
                result.add(
                    AnimalEntity(
                        id = nextId(),
                        type = type,
                        x = px,
                        y = py,
                        targetX = px,
                        targetY = py,
                        speed = when (type) {
                            AnimalType.WOLF -> 0.85f
                            AnimalType.BIRD -> 1.6f
                            AnimalType.FISH -> 0.55f
                            else -> 0.45f
                        },
                        animPhase = rng.nextFloat() * 6f,
                    )
                )
                spawned = true
                added++
            }
        }
        return result
    }
}
