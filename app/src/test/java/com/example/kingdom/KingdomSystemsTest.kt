package com.example.kingdom

import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.ResourceType
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.UnitOrderType
import com.example.kingdom.core.UnitType
import com.example.kingdom.core.WorldStats
import com.example.kingdom.economy.EconomySystem
import com.example.kingdom.military.CombatSystem
import com.example.kingdom.military.Pathfinder
import com.example.kingdom.world.IsometricMath
import com.example.kingdom.world.EcologySystem
import com.example.kingdom.world.WorldMapGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KingdomSystemsTest {

    @Test
    fun isometricProjectionRoundTripMatchesTile() {
        val cam = IsometricMath.centerCameraOn(12.5f, 22.5f, 1.25f)
        val screen = IsometricMath.gridToScreen(15.5f, 18.5f, cam, 1280f, 720f)
        val (gx, gy) = IsometricMath.screenToGrid(screen.x, screen.y, cam, 1280f, 720f)
        assertEquals(15, gx)
        assertEquals(18, gy)
    }

    @Test
    fun worldGeneratorBuildsValidChunkedMapWithRoadAndBridges() {
        val tiles = WorldMapGenerator.generate(12345L)
        assertEquals(GameConstants.MAP_SIZE, tiles.size)
        assertEquals(GameConstants.MAP_SIZE, tiles[0].size)
        assertEquals(GameConstants.CHUNKS_PER_SIDE * GameConstants.CHUNKS_PER_SIDE, WorldMapGenerator.buildChunks().size)
        assertTrue(tiles[WorldMapGenerator.playerStart.y][WorldMapGenerator.playerStart.x].terrain.walkable)
        assertTrue(tiles[WorldMapGenerator.enemyStart.y][WorldMapGenerator.enemyStart.x].terrain.walkable)
        val hasBridge = tiles.any { row -> row.any { it.terrain == TerrainType.BRIDGE } }
        assertTrue("Expected at least one stone bridge across the river", hasBridge)
    }

    @Test
    fun pathfinderFindsPathAroundWall() {
        val tiles = WorldMapGenerator.generate(99L)
        val start = GridPoint(12, 56)
        val goal = GridPoint(16, 56)
        val wall = BuildingEntity(1, BuildingType.WALL, Faction.PLAYER, 14, 56, 400, 400)
        val path = Pathfinder.findPath(start, goal, tiles, listOf(wall), Faction.PLAYER)
        assertTrue("Path should be non-empty", path.isNotEmpty())
        assertEquals(goal, path.last())
        assertTrue("Path must not cross wall tile", path.none { it.x == 14 && it.y == 56 })
    }

    @Test
    fun quarryRequiresStoneDepositAndProducesStoneForCartBuffer() {
        val tiles = Array(GameConstants.MAP_SIZE) { y ->
            Array(GameConstants.MAP_SIZE) { x ->
                com.example.kingdom.core.TileData(x, y, TerrainType.GRASS)
            }
        }
        tiles[20][21] = tiles[20][21].copy(terrain = TerrainType.STONE_DEPOSIT, resourceAmount = 100)
        val quarry = BuildingEntity(81, BuildingType.QUARRY, Faction.PLAYER, 20, 20, 220, 220)
        val output = EconomySystem.productionFor(quarry, tiles, emptySet())
        assertEquals(ResourceType.STONE, output?.resource)
        assertTrue("A staffed quarry should generate a transportable stone load", (output?.amount ?: 0) > 0)

        val emptyQuarry = quarry.copy(x = 40, y = 40)
        assertEquals("Quarry without a nearby stone deposit must not mine", null, EconomySystem.productionFor(emptyQuarry, tiles, emptySet()))
    }

    @Test
    fun closedGateBlocksPathAndOpenGateAllowsPassage() {
        val tiles = WorldMapGenerator.generate(199L)
        val start = GridPoint(12, 56)
        val goal = GridPoint(16, 56)
        val closedGate = BuildingEntity(80, BuildingType.GATE, Faction.PLAYER, 14, 56, 580, 580, isOpen = false)
        val closedPath = Pathfinder.findPath(start, goal, tiles, listOf(closedGate), Faction.PLAYER)
        assertTrue("Closed gate must not be crossed", closedPath.none { it.x == 14 && it.y == 56 })

        val openGate = closedGate.copy(isOpen = true)
        val openPath = Pathfinder.findPath(start, goal, tiles, listOf(openGate), Faction.PLAYER)
        assertTrue("Open gate should be a valid route tile", openPath.any { it.x == 14 && it.y == 56 })
    }

    @Test
    fun felledTreeRegrowsOnANearbyDifferentTile() {
        val tiles = Array(GameConstants.MAP_SIZE) { y ->
            Array(GameConstants.MAP_SIZE) { x ->
                com.example.kingdom.core.TileData(x, y, TerrainType.GRASS)
            }
        }
        tiles[30][30] = tiles[30][30].copy(regrowthTimerSeconds = 1f)
        val regrown = EcologySystem.advanceForestRegrowth(tiles, emptyList(), 1.1f)
        assertEquals("The original clearing must remain open", TerrainType.GRASS, regrown[30][30].terrain)
        assertTrue(
            "A new tree must appear on a nearby different tile",
            regrown.any { row -> row.any { it.terrain == TerrainType.FOREST && (it.x != 30 || it.y != 30) } },
        )
    }

    @Test
    fun wildlifePopulationCanRecoverGraduallyAfterHunting() {
        val tiles = WorldMapGenerator.generate(210L)
        var id = 1000
        val replenished = EcologySystem.replenishWildlife(emptyList(), tiles, { ++id }, 210L, maxAdded = 2)
        assertTrue("Wildlife should repopulate gradually", replenished.isNotEmpty())
        assertTrue("One ecology cycle must not instantly restore the whole ecosystem", replenished.size <= 2)
    }

    @Test
    fun economyProducesWheatFlourBreadAndSupportsTrade() {
        val tiles = WorldMapGenerator.generate(77L)
        val w1 = UnitEntity(10, UnitType.WORKER, Faction.PLAYER, 12.5f, 56.5f, 45, 45, assignedBuildingId = 2)
        val w2 = UnitEntity(11, UnitType.WORKER, Faction.PLAYER, 12.5f, 57.5f, 45, 45, assignedBuildingId = 3)
        val w3 = UnitEntity(12, UnitType.WORKER, Faction.PLAYER, 13.5f, 57.5f, 45, 45, assignedBuildingId = 4)
        val buildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(5, BuildingType.GRANARY, Faction.PLAYER, 14, 56, 300, 300),
            BuildingEntity(2, BuildingType.FARM, Faction.PLAYER, 12, 56, 150, 150, assignedWorkerId = 10),
            BuildingEntity(3, BuildingType.WINDMILL, Faction.PLAYER, 12, 57, 200, 200, assignedWorkerId = 11),
            BuildingEntity(4, BuildingType.BAKERY, Faction.PLAYER, 13, 57, 190, 190, assignedWorkerId = 12),
        )
        var floatId = 0
        val res = EconomySystem.tick(
            resources = ResourceStock(gold = 200, wheat = 10, flour = 10, bread = 10, meat = 10),
            stats = WorldStats(population = 9, maxPopulation = 16),
            buildings = buildings,
            units = listOf(w1, w2, w3),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++floatId },
        )
        assertTrue("Expected wheat production", res.resources.wheat >= 16)
        assertTrue("Expected flour production", res.resources.flour >= 13)
        assertTrue("Expected bread production", res.resources.bread >= 14)

        val afterBuy = EconomySystem.buyResource(res.resources, ResourceType.WOOD, 10, 500)
        assertNotNull(afterBuy)
        assertEquals(res.resources.wood + 10, afterBuy!!.wood)
    }

    @Test
    fun combatDamagesEnemyBuildingAndDetectsVictory() {
        val tiles = WorldMapGenerator.generate(42L)
        val enemyKeep = BuildingEntity(10, BuildingType.KEEP, Faction.ENEMY, 20, 20, 30, 1200)
        val playerKeep = BuildingEntity(11, BuildingType.KEEP, Faction.PLAYER, 9, 29, 1200, 1200)
        val ram = UnitEntity(
            id = 20,
            type = UnitType.BATTERING_RAM,
            faction = Faction.PLAYER,
            x = 20.5f,
            y = 21.0f,
            hp = 320,
            maxHp = 320,
            order = UnitOrderType.ATTACK_BUILDING,
            targetBuildingId = enemyKeep.id,
        )
        var pid = 0
        var fid = 0
        val result = CombatSystem.tick(
            dt = 0.05f,
            units = listOf(ram),
            buildings = listOf(enemyKeep, playerKeep),
            projectiles = emptyList(),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextProjectileId = { ++pid },
            nextFloatingId = { ++fid },
        )
        assertTrue("Battering ram should destroy weak enemy keep", result.enemyKeepDestroyed)
    }

    @Test
    fun fishingDockProducesFishNearLakeAndTracksCount() {
        val tiles = WorldMapGenerator.generate(1234L, com.example.kingdom.core.MapTemplate.RIVER_VALLEY)
        // Find a buildable tile near a lake or water
        var dockX = 19
        var dockY = 52
        outer@ for (y in 2 until GameConstants.MAP_SIZE - 2) {
            for (x in 2 until GameConstants.MAP_SIZE - 2) {
                if (tiles[y][x].terrain.buildable) {
                    val nearLake = (-2..2).any { dy ->
                        (-2..2).any { dx ->
                            val t = tiles.getOrNull(y + dy)?.getOrNull(x + dx)?.terrain
                            t == TerrainType.LAKE || t == TerrainType.WATER
                        }
                    }
                    if (nearLake) {
                        dockX = x
                        dockY = y
                        break@outer
                    }
                }
            }
        }
        val worker = UnitEntity(20, UnitType.WORKER, Faction.PLAYER, dockX + 0.5f, dockY + 0.5f, 45, 45, assignedBuildingId = 2)
        val buildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(3, BuildingType.GRANARY, Faction.PLAYER, 14, 56, 300, 300),
            BuildingEntity(2, BuildingType.FISHING_DOCK, Faction.PLAYER, dockX, dockY, 180, 180, assignedWorkerId = 20),
        )
        var fid = 0
        val eco = EconomySystem.tick(
            resources = ResourceStock(fish = 5, bread = 20),
            stats = WorldStats(population = 8, maxPopulation = 20, fishCaught = 0),
            buildings = buildings,
            units = listOf(worker),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++fid },
        )
        assertTrue("Expected fishing dock to catch fish", eco.resources.fish > 5)
        assertTrue("Expected fishCaught stat to increase", eco.stats.fishCaught > 0)
    }

    @Test
    fun fearFactorAndRationLevelFollowStrongholdRules() {
        val tiles = WorldMapGenerator.generate(55L)
        val fearBuildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(2, BuildingType.GALLOWS, Faction.PLAYER, 14, 56, 150, 150),
            BuildingEntity(3, BuildingType.STOCKS, Faction.PLAYER, 15, 56, 150, 150),
        )
        val goodBuildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(2, BuildingType.GARDEN, Faction.PLAYER, 14, 56, 150, 150),
            BuildingEntity(3, BuildingType.CHAPEL, Faction.PLAYER, 15, 56, 200, 200),
        )
        var fid = 0
        val fearRes = EconomySystem.tick(
            resources = ResourceStock(bread = 80, fish = 50),
            stats = WorldStats(population = 10, maxPopulation = 20, rationLevel = com.example.kingdom.core.RationLevel.HALF, happiness = 60),
            buildings = fearBuildings,
            units = emptyList(),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++fid },
        )
        val goodRes = EconomySystem.tick(
            resources = ResourceStock(bread = 80, fish = 50),
            stats = WorldStats(population = 10, maxPopulation = 20, rationLevel = com.example.kingdom.core.RationLevel.DOUBLE, happiness = 60),
            buildings = goodBuildings,
            units = emptyList(),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++fid },
        )
        assertTrue("Gallows + stocks should create positive fearFactor", fearRes.stats.fearFactor > 0)
        assertTrue("Garden + chapel should create negative (good) fearFactor", goodRes.stats.fearFactor < 0)
        assertTrue("Double rations + good factor should yield higher happiness", goodRes.stats.happiness > fearRes.stats.happiness)
    }

    @Test
    fun highlandCascadesMapHasWaterfallsLakesAndWildlife() {
        val tiles = WorldMapGenerator.generate(2026L, com.example.kingdom.core.MapTemplate.HIGHLAND_CASCADES)
        val hasWaterfall = tiles.any { row -> row.any { it.terrain == TerrainType.WATERFALL } }
        val hasLake = tiles.any { row -> row.any { it.terrain == TerrainType.LAKE } }
        assertTrue("Expected waterfalls on highland cascades map", hasWaterfall)
        assertTrue("Expected lakes on highland cascades map", hasLake)
        var id = 0
        val animals = WorldMapGenerator.spawnWildlife(tiles, { ++id }, 2026L)
        assertTrue("Expected animated wildlife to spawn", animals.isNotEmpty())
        assertTrue("Expected fish to spawn in lakes/rivers", animals.any { it.type == com.example.kingdom.core.AnimalType.FISH })
    }

    @Test
    fun catalogsAndStoryCampaignMatchStrongholdUpgrade() {
        assertEquals(61, BuildingType.entries.size)
        assertEquals(19, UnitType.entries.size)
        assertEquals(12, com.example.kingdom.core.MapTemplate.entries.size)
        assertEquals(12, com.example.kingdom.core.StoryCampaign.warChapters.size)
        assertEquals(6, com.example.kingdom.core.StoryCampaign.peaceChapters.size)
        assertTrue(com.example.kingdom.buildings.BuildingCatalog.of(BuildingType.STAIRS).walkable)
        assertTrue(com.example.kingdom.buildings.BuildingCatalog.of(BuildingType.WOOD_STAIRS).walkable)
        assertTrue(com.example.kingdom.core.GameMode.forPath(com.example.kingdom.core.GamePath.PEACE).size == 4)
        assertTrue(com.example.kingdom.core.GameMode.forPath(com.example.kingdom.core.GamePath.WAR).size == 4)
    }

    @Test
    fun noAutomaticProductionWithoutAssignedWorkerOrWarehouse() {
        val tiles = WorldMapGenerator.generate(102L)
        val worker = UnitEntity(30, UnitType.WORKER, Faction.PLAYER, 16.5f, 56.5f, 45, 45, assignedBuildingId = 2)
        // Unstaffed woodcutter even WITH stockpile must produce nothing
        val unstaffedBuildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(2, BuildingType.STOCKPILE, Faction.PLAYER, 15, 56, 300, 300),
            BuildingEntity(3, BuildingType.WOODCUTTER, Faction.PLAYER, 16, 56, 140, 140, assignedWorkerId = null),
        )
        var fid = 0
        val ecoUnstaffed = EconomySystem.tick(
            resources = ResourceStock(wood = 20, bread = 40),
            stats = WorldStats(population = 8, maxPopulation = 20),
            buildings = unstaffedBuildings,
            units = listOf(worker),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++fid },
        )
        assertEquals("Unstaffed woodcutter must not produce wood", 20, ecoUnstaffed.resources.wood)

        // Staffed woodcutter WITHOUT stockpile must produce nothing
        val noWarehouseBuildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(3, BuildingType.WOODCUTTER, Faction.PLAYER, 16, 56, 140, 140, assignedWorkerId = 30),
        )
        val ecoNoWarehouse = EconomySystem.tick(
            resources = ResourceStock(wood = 20, bread = 40),
            stats = WorldStats(population = 8, maxPopulation = 20),
            buildings = noWarehouseBuildings,
            units = listOf(worker),
            tiles = tiles,
            unlockedTechIds = emptySet(),
            nextFloatingId = { ++fid },
        )
        assertEquals("Woodcutter without stockpile must not produce wood", 20, ecoNoWarehouse.resources.wood)
    }

    @Test
    fun armouryProductionAndEnemySiegeEnginesWork() {
        val tiles = WorldMapGenerator.generate(101L)
        val workers = listOf(
            UnitEntity(40, UnitType.WORKER, Faction.PLAYER, 16.5f, 54.5f, 45, 45, assignedBuildingId = 4),
            UnitEntity(41, UnitType.WORKER, Faction.PLAYER, 16.5f, 55.5f, 45, 45, assignedBuildingId = 5),
            UnitEntity(42, UnitType.WORKER, Faction.PLAYER, 16.5f, 56.5f, 45, 45, assignedBuildingId = 6),
            UnitEntity(43, UnitType.WORKER, Faction.PLAYER, 17.5f, 54.5f, 45, 45, assignedBuildingId = 7),
        )
        val buildings = listOf(
            BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200),
            BuildingEntity(2, BuildingType.STOCKPILE, Faction.PLAYER, 15, 56, 300, 300),
            BuildingEntity(3, BuildingType.ARMOURY, Faction.PLAYER, 15, 54, 300, 300),
            BuildingEntity(4, BuildingType.BLACKSMITH, Faction.PLAYER, 16, 54, 180, 180, assignedWorkerId = 40),
            BuildingEntity(5, BuildingType.FLETCHER, Faction.PLAYER, 16, 55, 180, 180, assignedWorkerId = 41),
            BuildingEntity(6, BuildingType.POLETURNER, Faction.PLAYER, 16, 56, 180, 180, assignedWorkerId = 42),
            BuildingEntity(7, BuildingType.ARMOURER, Faction.PLAYER, 17, 54, 180, 180, assignedWorkerId = 43),
            BuildingEntity(8, BuildingType.KEEP, Faction.ENEMY, 55, 14, 1200, 1200),
        )
        var fid = 0
        val start = ResourceStock(wood = 40, iron = 40, leather = 20, spears = 0, bows = 0, crossbows = 0, maces = 0, pikes = 0, swords = 0, armor = 0)
        val eco = EconomySystem.tick(start, WorldStats(population = 10, maxPopulation = 20), buildings, workers, tiles, emptySet(), nextFloatingId = { ++fid })
        assertTrue("Expected blacksmith to route swords/maces into armoury", eco.resources.swords > 0 && eco.resources.maces > 0)
        assertTrue("Expected fletcher to route bows/crossbows into armoury", eco.resources.bows > 0 && eco.resources.crossbows > 0)
        assertTrue("Expected poleturner to route spears/pikes into armoury", eco.resources.spears > 0 && eco.resources.pikes > 0)
        assertTrue("Expected armourer to route armor into armoury", eco.resources.armor > 0)

        var uid = 100
        val wave = com.example.kingdom.ai.KingdomAi.evaluateEnemyWave(
            mode = com.example.kingdom.core.GameMode.SIEGE,
            dayNumber = 3,
            waveIndex = 1,
            buildings = buildings,
            tiles = tiles,
            nextUnitId = { ++uid },
        )
        assertTrue("Expected siege wave to trigger", wave.waveTriggered)
        val spawnedTypes = wave.spawnedUnits.map { it.type }.toSet()
        assertTrue("Expected catapult in siege wave", UnitType.CATAPULT in spawnedTypes)
        assertTrue("Expected battering ram in siege wave", UnitType.BATTERING_RAM in spawnedTypes)
        assertTrue("Expected siege ladder in siege wave", UnitType.SIEGE_LADDER in spawnedTypes)
    }

    @Test
    fun allTwelveMapTemplatesGenerateValidMaps() {
        for (template in com.example.kingdom.core.MapTemplate.entries) {
            val tiles = WorldMapGenerator.generate(777L, template)
            assertEquals(GameConstants.MAP_SIZE, tiles.size)
            assertTrue("Player start must be walkable on $template", tiles[WorldMapGenerator.playerStart.y][WorldMapGenerator.playerStart.x].terrain.walkable)
            assertTrue("Enemy start must be walkable on $template", tiles[WorldMapGenerator.enemyStart.y][WorldMapGenerator.enemyStart.x].terrain.walkable)
        }
    }

    @Test
    fun keepsWoodenFortsStairClimbingAndWarehouseRoutingWork() {
        val allKeeps = BuildingType.entries.filter { com.example.kingdom.buildings.BuildingCatalog.isKeep(it) }
        assertEquals("Expected 6 keep variants (1 starter + 5 buildable)", 6, allKeeps.size)

        val woodenForts = listOf(BuildingType.WOOD_WALL, BuildingType.WOOD_STAIRS, BuildingType.WOOD_GATE, BuildingType.WOOD_TOWER)
        assertTrue(woodenForts.all { it in BuildingType.entries })

        val tiles = WorldMapGenerator.generate(333L)
        val wall1 = BuildingEntity(1, BuildingType.WOOD_WALL, Faction.PLAYER, 14, 56, 260, 260)
        val wall2 = BuildingEntity(2, BuildingType.WOOD_WALL, Faction.PLAYER, 15, 56, 260, 260)
        val stairs = BuildingEntity(3, BuildingType.WOOD_STAIRS, Faction.PLAYER, 13, 56, 190, 190)

        val infantryPath = Pathfinder.findPath(
            start = GridPoint(12, 56),
            goal = GridPoint(15, 56),
            tiles = tiles,
            buildings = listOf(wall1, wall2, stairs),
            faction = Faction.PLAYER,
            allowWallClimb = CombatSystem.isInfantry(UnitType.ARCHER),
        )
        assertTrue("Infantry must climb stairs onto connected wooden wall", infantryPath.contains(GridPoint(15, 56)))

        val ramPath = Pathfinder.findPath(
            start = GridPoint(12, 56),
            goal = GridPoint(15, 56),
            tiles = tiles,
            buildings = listOf(wall1, wall2, stairs),
            faction = Faction.PLAYER,
            allowWallClimb = CombatSystem.isInfantry(UnitType.BATTERING_RAM),
        )
        assertTrue("Non-infantry must not stand on wall tile", ramPath.none { it == GridPoint(15, 56) })

        assertEquals(BuildingType.STOCKPILE, EconomySystem.warehouseTypeFor(BuildingType.QUARRY))
        assertEquals(BuildingType.STOCKPILE, EconomySystem.warehouseTypeFor(BuildingType.WOODCUTTER))
        assertEquals(BuildingType.GRANARY, EconomySystem.warehouseTypeFor(BuildingType.APPLE_ORCHARD))
        assertEquals(BuildingType.GRANARY, EconomySystem.warehouseTypeFor(BuildingType.FARM))
        assertEquals(BuildingType.ARMOURY, EconomySystem.warehouseTypeFor(BuildingType.BLACKSMITH))
    }

    @Test
    fun starterEconomyMinesWoodcutterAndElevationRules() {
        val defaults = ResourceStock()
        assertEquals(180, defaults.gold)
        assertEquals(65, defaults.wood)
        assertEquals(25, defaults.stone)
        assertEquals(10, defaults.iron)

        val keep = BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 13, 56, 1200, 1200)
        assertEquals(6, EconomySystem.calculateMaxPopulation(listOf(keep)))
        val house = BuildingEntity(2, BuildingType.HOUSE, Faction.PLAYER, 14, 56, 160, 160)
        assertEquals(14, EconomySystem.calculateMaxPopulation(listOf(keep, house)))

        assertEquals(TerrainType.STONE_DEPOSIT, com.example.kingdom.buildings.BuildingCatalog.of(BuildingType.QUARRY).requiredTerrain)
        assertEquals(TerrainType.IRON_DEPOSIT, com.example.kingdom.buildings.BuildingCatalog.of(BuildingType.IRON_MINE).requiredTerrain)

        val tiles = WorldMapGenerator.generate(2027L, com.example.kingdom.core.MapTemplate.RIVER_VALLEY)
        val hasElevation = tiles.any { row -> row.any { it.elevation > 0 } }
        assertTrue("Expected varied elevated terrain tiles", hasElevation)

        var id = 0
        val animals = WorldMapGenerator.spawnWildlife(tiles, { ++id }, 2027L)
        val birds = animals.count { it.type == com.example.kingdom.core.AnimalType.BIRD }
        assertEquals(18, birds)

        // A woodcutter must have an actual forest resource in range.
        tiles[56][14] = tiles[56][14].copy(terrain = TerrainType.FOREST, resourceAmount = 50)
        val woodcutter = BuildingEntity(3, BuildingType.WOODCUTTER, Faction.PLAYER, 13, 56, 140, 140)
        val prod = EconomySystem.productionFor(woodcutter, tiles, emptySet())
        assertNotNull(prod)
        assertEquals(ResourceType.WOOD, prod!!.resource)
        assertEquals(5, prod.amount)
        val emptyWoodcutter = woodcutter.copy(x = 40, y = 40)
        for (dy in -3..3) for (dx in -3..3) {
            tiles[40 + dy][40 + dx] = tiles[40 + dy][40 + dx].copy(terrain = TerrainType.GRASS, resourceAmount = 0)
        }
        assertEquals(null, EconomySystem.productionFor(emptyWoodcutter, tiles, emptySet()))
    }
}

