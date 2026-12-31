package com.example.kingdom.ai

import com.example.kingdom.core.AnimalEntity
import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.UnitOrderType
import com.example.kingdom.core.UnitType
import com.example.kingdom.military.Pathfinder
import com.example.kingdom.military.UnitCatalog
import com.example.kingdom.world.WorldMapGenerator
import kotlin.math.hypot
import kotlin.random.Random

data class AiDecision(
    val spawnedUnits: List<UnitEntity> = emptyList(),
    val eventMessageFa: String? = null,
    val waveTriggered: Boolean = false,
)

object KingdomAi {
    fun evaluateEnemyWave(
        mode: GameMode,
        dayNumber: Int,
        waveIndex: Int,
        buildings: List<BuildingEntity>,
        tiles: Array<Array<TileData>>,
        nextUnitId: () -> Int,
    ): AiDecision {
        if (mode == GameMode.SANDBOX || mode == GameMode.ECONOMIC || mode == GameMode.PEACE_STORY) return AiDecision()
        val enemyKeep = buildings.firstOrNull { it.faction == Faction.ENEMY && it.type == BuildingType.KEEP }
            ?: return AiDecision()
        val playerKeep = buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
            ?: return AiDecision()

        val baseSize = when (mode) {
            GameMode.PEACE_DEFENSE -> 1 + (waveIndex / 2)
            GameMode.SURVIVAL -> 3 + waveIndex
            GameMode.SIEGE -> 4 + waveIndex
            else -> 2 + waveIndex
        }
        val waveSize = baseSize.coerceAtMost(10)
        val spawned = mutableListOf<UnitEntity>()
        val target = GridPoint(playerKeep.x, playerKeep.y)
        val maxCoord = GameConstants.MAP_SIZE - 3

        for (i in 0 until waveSize) {
            val type = when {
                i == 0 -> UnitType.CATAPULT
                i == 1 && (waveIndex >= 1 || mode == GameMode.SIEGE) -> UnitType.BATTERING_RAM
                i == 2 && (waveIndex >= 1 || mode == GameMode.SIEGE) -> UnitType.SIEGE_LADDER
                i % 4 == 0 -> UnitType.CROSSBOWMAN
                i % 3 == 0 -> UnitType.ARCHER
                i % 5 == 0 && waveIndex >= 1 -> UnitType.HORSE_ARCHER
                else -> UnitType.SWORDSMAN
            }
            val spec = UnitCatalog.of(type)
            val spawnX = (enemyKeep.x - 2 + (i % 4)).coerceIn(2, maxCoord)
            val spawnY = (enemyKeep.y + 1 + (i / 4)).coerceIn(2, maxCoord)
            val path = Pathfinder.findPath(
                GridPoint(spawnX, spawnY),
                target,
                tiles,
                buildings,
                Faction.ENEMY,
                maxExpansions = 1200,
            )
            spawned.add(
                UnitEntity(
                    id = nextUnitId(),
                    type = type,
                    faction = Faction.ENEMY,
                    x = spawnX + 0.5f,
                    y = spawnY + 0.5f,
                    hp = spec.maxHp,
                    maxHp = spec.maxHp,
                    path = path,
                    order = UnitOrderType.ATTACK_BUILDING,
                    targetBuildingId = playerKeep.id,
                )
            )
        }

        return AiDecision(
            spawnedUnits = spawned,
            eventMessageFa = "هشدار! موج حمله دشمن شماره ${waveIndex + 1} ($waveSize نیرو) به سمت قلعه شما حرکت کرد!",
            waveTriggered = true,
        )
    }

    fun updateAmbientUnits(
        units: List<UnitEntity>,
        buildings: List<BuildingEntity>,
        tiles: Array<Array<TileData>>,
    ): Pair<List<UnitEntity>, Int> {
        val playerMarket = buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.MARKET && it.isComplete }
        val playerKeep = buildings.firstOrNull { it.faction == Faction.PLAYER && it.type == BuildingType.KEEP }
        var caravanGoldEarned = 0

        val updated = units.map { u ->
            when {
                u.type == UnitType.CARAVAN && u.path.isEmpty() && playerMarket != null -> {
                    val distToMarket = hypot(u.x - playerMarket.x, u.y - playerMarket.y)
                    val dest = if (distToMarket < 2.2f) {
                        caravanGoldEarned += 55
                        WorldMapGenerator.tradePost
                    } else {
                        GridPoint(playerMarket.x, playerMarket.y)
                    }
                    val path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        dest,
                        tiles,
                        buildings,
                        Faction.NEUTRAL,
                        maxExpansions = 1000,
                    )
                    u.copy(path = path, order = UnitOrderType.MOVE)
                }
                (u.type == UnitType.WORKER || u.type == UnitType.OX_CART) && u.assignedBuildingId != null -> u
                (u.type == UnitType.WORKER && u.assignedBuildingId == null || u.type == UnitType.WOMAN || u.type == UnitType.CHILD) && u.path.isEmpty() && playerKeep != null -> {
                    val anchors = if (u.type == UnitType.WOMAN || u.type == UnitType.CHILD) {
                        buildings.filter { it.faction == Faction.PLAYER && it.isComplete && (it.type == BuildingType.HOUSE || it.type == BuildingType.KEEP || it.type == BuildingType.GARDEN) }
                    } else {
                        buildings.filter { it.faction == Faction.PLAYER && it.isComplete }
                    }
                    val pick = anchors.getOrNull((u.id + System.currentTimeMillis().toInt() / 4000).mod(anchors.size.coerceAtLeast(1)))
                        ?: playerKeep
                    val offset = if (u.type == UnitType.CHILD) ((u.id + System.currentTimeMillis().toInt() / 1500) % 3) - 1 else 1
                    val path = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        GridPoint((pick.x + offset).coerceIn(2, GameConstants.MAP_SIZE - 3), (pick.y + (offset and 1)).coerceIn(2, GameConstants.MAP_SIZE - 3)),
                        tiles,
                        buildings,
                        Faction.PLAYER,
                        maxExpansions = 350,
                    )
                    u.copy(path = path, order = UnitOrderType.MOVE)
                }
                else -> u
            }
        }
        return updated to caravanGoldEarned
    }

    fun updateWildlife(
        dt: Float,
        animals: List<AnimalEntity>,
        tiles: Array<Array<TileData>>,
    ): List<AnimalEntity> {
        val rng = Random(System.nanoTime())
        val size = GameConstants.MAP_SIZE
        val wolves = animals.filter { it.type == AnimalType.WOLF }
        val prey = animals.filter { it.type == AnimalType.SHEEP || it.type == AnimalType.DEER }

        return animals.map { a ->
            val newPhase = a.animPhase + dt * (if (a.type == AnimalType.BIRD) 9f else 5f)
            val curX = a.x.toInt().coerceIn(0, size - 1)
            val curY = a.y.toInt().coerceIn(0, size - 1)
            // Rescue land animals accidentally stranded on a tar marsh or unwalkable tile (e.g. old saves)
            if (a.type != AnimalType.FISH && a.type != AnimalType.BIRD && !tiles[curY][curX].terrain.walkable) {
                var rescue: Pair<Int, Int>? = null
                outer@ for (r in 1..4) {
                    for (oy in -r..r) for (ox in -r..r) {
                        val rx = curX + ox
                        val ry = curY + oy
                        if (rx in 1 until size - 1 && ry in 1 until size - 1 && tiles[ry][rx].terrain.walkable) {
                            rescue = rx to ry
                            break@outer
                        }
                    }
                }
                if (rescue != null) {
                    return@map a.copy(
                        x = rescue.first + 0.5f,
                        y = rescue.second + 0.5f,
                        targetX = rescue.first + 0.5f,
                        targetY = rescue.second + 0.5f,
                        waitTimer = 0.6f,
                        animPhase = newPhase,
                    )
                }
            }

            // Ecology: predator-prey steering (wolves chase nearby prey; deer/sheep flee nearby wolves)
            var steerTargetX = a.targetX
            var steerTargetY = a.targetY
            var speedMult = 1.0f
            if (a.type == AnimalType.WOLF) {
                val nearestPrey = prey
                    .minByOrNull { hypot(it.x - a.x, it.y - a.y) }
                    ?.takeIf { hypot(it.x - a.x, it.y - a.y) in 0.4f..5.0f }
                if (nearestPrey != null && !lineCrossesBlockedTerrain(a.x, a.y, nearestPrey.x, nearestPrey.y, tiles)) {
                    steerTargetX = nearestPrey.x
                    steerTargetY = nearestPrey.y
                    speedMult = 1.25f
                }
            } else if (a.type == AnimalType.SHEEP || a.type == AnimalType.DEER) {
                val nearestWolf = wolves
                    .minByOrNull { hypot(it.x - a.x, it.y - a.y) }
                    ?.takeIf { hypot(it.x - a.x, it.y - a.y) < 4.0f }
                if (nearestWolf != null) {
                    val awayX = a.x - nearestWolf.x
                    val awayY = a.y - nearestWolf.y
                    val awayLen = hypot(awayX, awayY).coerceAtLeast(0.05f)
                    val fx = (a.x + (awayX / awayLen) * 3.0f).coerceIn(2.5f, size - 2.5f)
                    val fy = (a.y + (awayY / awayLen) * 3.0f).coerceIn(2.5f, size - 2.5f)
                    val ftx = fx.toInt().coerceIn(0, size - 1)
                    val fty = fy.toInt().coerceIn(0, size - 1)
                    if (tiles[fty][ftx].terrain.walkable && !lineCrossesBlockedTerrain(a.x, a.y, fx, fy, tiles)) {
                        steerTargetX = fx
                        steerTargetY = fy
                        speedMult = 1.45f
                    }
                }
            }

            val dx = steerTargetX - a.x
            val dy = steerTargetY - a.y
            val dist = hypot(dx, dy)
            if (dist < 0.25f) {
                if (a.waitTimer > 0f && a.type != AnimalType.BIRD) {
                    return@map a.copy(waitTimer = a.waitTimer - dt, animPhase = newPhase)
                }
                // Pick next valid wandering destination matching animal habitat with clear line-of-walk
                var chosen: Pair<Int, Int>? = null
                for (attempt in 0 until 6) {
                    val nx = (a.x + rng.nextInt(-4, 5)).toInt().coerceIn(3, size - 4)
                    val ny = (a.y + rng.nextInt(-4, 5)).toInt().coerceIn(3, size - 4)
                    val valid = when (a.type) {
                        AnimalType.FISH -> tiles[ny][nx].terrain == TerrainType.LAKE || tiles[ny][nx].terrain == TerrainType.WATER
                        AnimalType.BIRD -> true
                        else -> tiles[ny][nx].terrain.walkable && !lineCrossesBlockedTerrain(a.x, a.y, nx + 0.5f, ny + 0.5f, tiles)
                    }
                    if (valid) {
                        chosen = nx to ny
                        break
                    }
                }
                if (chosen != null) {
                    a.copy(
                        targetX = chosen.first + 0.5f,
                        targetY = chosen.second + 0.5f,
                        waitTimer = if (a.type == AnimalType.BIRD) 0f else rng.nextFloat() * 2.5f,
                        animPhase = newPhase,
                    )
                } else {
                    a.copy(animPhase = newPhase, waitTimer = 0.8f)
                }
            } else {
                val step = a.speed * speedMult * dt
                val nextX = a.x + (dx / dist) * step
                val nextY = a.y + (dy / dist) * step
                val ntx = nextX.toInt().coerceIn(0, size - 1)
                val nty = nextY.toInt().coerceIn(0, size - 1)
                val stepOk = when (a.type) {
                    AnimalType.FISH -> tiles[nty][ntx].terrain == TerrainType.LAKE || tiles[nty][ntx].terrain == TerrainType.WATER
                    AnimalType.BIRD -> true
                    else -> tiles[nty][ntx].terrain.walkable
                }
                if (!stepOk) {
                    a.copy(
                        targetX = a.x,
                        targetY = a.y,
                        waitTimer = 0.35f,
                        animPhase = newPhase,
                    )
                } else {
                    a.copy(
                        x = nextX,
                        y = nextY,
                        targetX = steerTargetX,
                        targetY = steerTargetY,
                        facingLeft = dx < 0f,
                        animPhase = newPhase,
                    )
                }
            }
        }
    }

    private fun lineCrossesBlockedTerrain(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        tiles: Array<Array<TileData>>,
    ): Boolean {
        val steps = (hypot(x1 - x0, y1 - y0) * 3f).toInt().coerceAtLeast(1)
        val size = tiles.size
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val tx = (x0 + (x1 - x0) * t).toInt().coerceIn(0, size - 1)
            val ty = (y0 + (y1 - y0) * t).toInt().coerceIn(0, size - 1)
            if (!tiles[ty][tx].terrain.walkable) return true
        }
        return false
    }

    /**
     * Naturally regrows wildlife (deer, sheep, wolves, fish, birds) inside their matching habitats
     * whenever the ecosystem drops below its target cap (e.g., after hunting).
     */
    fun respawnEcosystemWildlife(
        animals: List<AnimalEntity>,
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
        targetCap: Int,
        nextId: () -> Int,
    ): List<AnimalEntity> {
        if (animals.size >= targetCap || tiles.isEmpty()) return animals
        val rng = Random(System.nanoTime())
        val size = GameConstants.MAP_SIZE
        val blocked = buildings.map { (it.y * size) + it.x }.toHashSet()

        val desiredType = when {
            animals.count { it.type == AnimalType.DEER } < (targetCap * 0.28f).toInt().coerceAtLeast(3) -> AnimalType.DEER
            animals.count { it.type == AnimalType.SHEEP } < (targetCap * 0.22f).toInt().coerceAtLeast(3) -> AnimalType.SHEEP
            animals.count { it.type == AnimalType.FISH } < (targetCap * 0.22f).toInt().coerceAtLeast(3) -> AnimalType.FISH
            animals.count { it.type == AnimalType.BIRD } < (targetCap * 0.16f).toInt().coerceAtLeast(2) -> AnimalType.BIRD
            animals.count { it.type == AnimalType.WOLF } < (targetCap * 0.12f).toInt().coerceAtLeast(2) -> AnimalType.WOLF
            else -> AnimalType.entries[rng.nextInt(AnimalType.entries.size)]
        }

        for (attempt in 0 until 45) {
            val gx = rng.nextInt(4, size - 4)
            val gy = rng.nextInt(4, size - 4)
            val tile = tiles[gy][gx]
            val ok = when (desiredType) {
                AnimalType.FISH -> tile.terrain == TerrainType.LAKE || tile.terrain == TerrainType.WATER
                AnimalType.BIRD -> true
                AnimalType.WOLF -> (tile.terrain == TerrainType.GRASS || tile.terrain == TerrainType.FOREST) && !blocked.contains(gy * size + gx)
                else -> (tile.terrain == TerrainType.GRASS || tile.terrain == TerrainType.FERTILE) && !blocked.contains(gy * size + gx)
            }
            if (!ok) continue
            val speed = when (desiredType) {
                AnimalType.BIRD -> 1.9f
                AnimalType.WOLF -> 1.25f
                AnimalType.DEER -> 1.15f
                AnimalType.FISH -> 0.55f
                AnimalType.SHEEP -> 0.7f
            }
            val spawned = AnimalEntity(
                id = nextId(),
                type = desiredType,
                x = gx + 0.5f,
                y = gy + 0.5f,
                targetX = gx + 0.5f,
                targetY = gy + 0.5f,
                speed = speed,
                waitTimer = if (desiredType == AnimalType.BIRD) 0f else rng.nextFloat() * 1.5f,
            )
            return animals + spawned
        }
        return animals
    }
}
