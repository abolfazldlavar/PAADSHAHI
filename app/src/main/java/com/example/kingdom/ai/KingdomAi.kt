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
                        caravanGoldEarned += 18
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
        return animals.map { a ->
            val dx = a.targetX - a.x
            val dy = a.targetY - a.y
            val dist = hypot(dx, dy)
            val newPhase = a.animPhase + dt * (if (a.type == AnimalType.BIRD) 9f else 5f)
            if (dist < 0.25f) {
                if (a.waitTimer > 0f && a.type != AnimalType.BIRD) {
                    return@map a.copy(waitTimer = a.waitTimer - dt, animPhase = newPhase)
                }
                // Pick next valid wandering destination matching animal habitat
                val nx = (a.x + rng.nextInt(-4, 5)).toInt().coerceIn(3, size - 4)
                val ny = (a.y + rng.nextInt(-4, 5)).toInt().coerceIn(3, size - 4)
                val valid = when (a.type) {
                    AnimalType.FISH -> tiles[ny][nx].terrain == TerrainType.LAKE || tiles[ny][nx].terrain == TerrainType.WATER
                    AnimalType.BIRD -> true
                    else -> tiles[ny][nx].terrain.walkable
                }
                if (valid) {
                    a.copy(
                        targetX = nx + 0.5f,
                        targetY = ny + 0.5f,
                        waitTimer = if (a.type == AnimalType.BIRD) 0f else rng.nextFloat() * 2.5f,
                        animPhase = newPhase,
                    )
                } else {
                    a.copy(animPhase = newPhase, waitTimer = 0.8f)
                }
            } else {
                val step = a.speed * dt
                a.copy(
                    x = a.x + (dx / dist) * step,
                    y = a.y + (dy / dist) * step,
                    facingLeft = dx < 0f,
                    animPhase = newPhase,
                )
            }
        }
    }
}
