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
    fun isometricRotation360RoundTripMatchesAcrossAllAngles() {
        val angles = listOf(0f, 37f, 90f, 135f, 180f, 225f, 270f, 330f, 360f)
        for (angle in angles) {
            val cam = IsometricMath.centerCameraOn(20.5f, 28.5f, 1.1f, angle)
            val screen = IsometricMath.gridToScreen(24.5f, 22.5f, cam, 1280f, 720f)
            val (gx, gy) = IsometricMath.screenToGrid(screen.x, screen.y, cam, 1280f, 720f)
            assertEquals("Expected exact gx at $angle deg", 24, gx)
            assertEquals("Expected exact gy at $angle deg", 22, gy)
        }
        val rotated = IsometricMath.rotateCamera(IsometricMath.centerCameraOn(20f, 20f, 1f, 350f), 25f)
        assertEquals(15f, rotated.rotationDeg, 0.001f)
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

        val woodcutter = BuildingEntity(3, BuildingType.WOODCUTTER, Faction.PLAYER, 13, 56, 140, 140)
        val prod = EconomySystem.productionFor(woodcutter, tiles, emptySet())
        assertNotNull(prod)
        assertEquals(ResourceType.WOOD, prod!!.resource)
        assertEquals(5, prod.amount)
    }

    @Test
    fun wallAutoTilerComputesAllSixteenBitmaskShapesAndLinks() {
        val tiler = com.example.kingdom.ui.graphics.WallAutoTiler
        assertEquals(tiler.javaClass.declaredClasses.size >= 0, true)
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.ISOLATED, tiler.classifyShape(0))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.END_N, tiler.classifyShape(tiler.BIT_NORTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.END_E, tiler.classifyShape(tiler.BIT_EAST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.END_S, tiler.classifyShape(tiler.BIT_SOUTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.END_W, tiler.classifyShape(tiler.BIT_WEST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.STRAIGHT_NS, tiler.classifyShape(tiler.BIT_NORTH or tiler.BIT_SOUTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.STRAIGHT_EW, tiler.classifyShape(tiler.BIT_EAST or tiler.BIT_WEST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CORNER_NE, tiler.classifyShape(tiler.BIT_NORTH or tiler.BIT_EAST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CORNER_ES, tiler.classifyShape(tiler.BIT_EAST or tiler.BIT_SOUTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CORNER_SW, tiler.classifyShape(tiler.BIT_SOUTH or tiler.BIT_WEST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CORNER_WN, tiler.classifyShape(tiler.BIT_WEST or tiler.BIT_NORTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.T_NES, tiler.classifyShape(tiler.BIT_NORTH or tiler.BIT_EAST or tiler.BIT_SOUTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.T_ESW, tiler.classifyShape(tiler.BIT_EAST or tiler.BIT_SOUTH or tiler.BIT_WEST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.T_SWN, tiler.classifyShape(tiler.BIT_SOUTH or tiler.BIT_WEST or tiler.BIT_NORTH))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.T_WNE, tiler.classifyShape(tiler.BIT_WEST or tiler.BIT_NORTH or tiler.BIT_EAST))
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CROSS, tiler.classifyShape(0xF))

        val fortList = listOf(
            BuildingEntity(1, BuildingType.WALL, Faction.PLAYER, 10, 10, 400, 400),
            BuildingEntity(2, BuildingType.GATE, Faction.PLAYER, 10, 9, 600, 600),
            BuildingEntity(3, BuildingType.WATCHTOWER, Faction.PLAYER, 11, 10, 500, 500),
            BuildingEntity(4, BuildingType.WALL, Faction.ENEMY, 10, 11, 400, 400), // different faction must NOT connect
        )
        val mask = tiler.computeMaskFromList(fortList, 10, 10, Faction.PLAYER)
        assertEquals(tiler.BIT_NORTH or tiler.BIT_EAST, mask)
        assertEquals(com.example.kingdom.ui.graphics.WallAutoTiler.WallShape.CORNER_NE, tiler.classifyShape(mask))
        assertTrue(tiler.isWoodFort(BuildingType.WOOD_WALL))
        org.junit.Assert.assertFalse(tiler.isWoodFort(BuildingType.WALL))
    }

    @Test
    fun saveDtoPreservesGateOpenStateAndFelledStumps() {
        val gateClosed = com.example.kingdom.save.SavedBuildingDto(
            id = 7,
            type = BuildingType.GATE.name,
            faction = Faction.PLAYER.name,
            x = 18,
            y = 50,
            hp = 600,
            maxHp = 600,
            level = 1,
            buildProgress = 1f,
            isOpen = false,
        )
        val legacyDefault = com.example.kingdom.save.SavedBuildingDto(
            id = 8,
            type = BuildingType.WOOD_GATE.name,
            faction = Faction.PLAYER.name,
            x = 19,
            y = 50,
            hp = 350,
            maxHp = 350,
            level = 1,
            buildProgress = 1f,
        )
        val dto = com.example.kingdom.save.KingdomSaveDto(
            mapSeed = 42L,
            resources = ResourceStock(),
            population = 8,
            happiness = 75,
            taxLevel = com.example.kingdom.core.TaxLevel.LOW.name,
            dayNumber = 2,
            timeOfDay = 0.4f,
            enemyWavesDefeated = 0,
            waveIndex = 0,
            nextWaveTimer = 80f,
            buildingsConstructed = 2,
            unitsTrained = 0,
            enemiesDefeated = 0,
            tradesCompleted = 0,
            unlockedTechIds = emptyList(),
            unlockedAchievementIds = emptyList(),
            quests = emptyList(),
            buildings = listOf(gateClosed, legacyDefault),
            units = emptyList(),
            exploredCoords = emptyList(),
            felledStumps = listOf(56 * GameConstants.MAP_SIZE + 18, 55 * GameConstants.MAP_SIZE + 19),
        )
        org.junit.Assert.assertFalse(dto.buildings.first().isOpen)
        assertTrue(dto.buildings.last().isOpen)
        assertEquals(2, dto.felledStumps.size)
    }

    @Test
    fun organicWorldMapsKeepDepositsWaterAndWalkableBases() {
        for (template in listOf(
            com.example.kingdom.core.MapTemplate.RIVER_VALLEY,
            com.example.kingdom.core.MapTemplate.EMERALD_DELTA,
            com.example.kingdom.core.MapTemplate.DESERT_OASIS,
            com.example.kingdom.core.MapTemplate.VOLCANIC_CRATER,
        )) {
            val tiles = WorldMapGenerator.generate(12345L, template)
            assertTrue("Player base walkable on $template", tiles[WorldMapGenerator.playerStart.y][WorldMapGenerator.playerStart.x].terrain.walkable)
            assertTrue("Enemy base walkable on $template", tiles[WorldMapGenerator.enemyStart.y][WorldMapGenerator.enemyStart.x].terrain.walkable)
            assertTrue("Pitch marsh present on $template", tiles.any { row -> row.any { it.terrain == TerrainType.PITCH_MARSH } })
            assertTrue("Lake present on $template", tiles.any { row -> row.any { it.terrain == TerrainType.LAKE } })
            assertTrue("Stone deposit present on $template", tiles.any { row -> row.any { it.terrain == TerrainType.STONE_DEPOSIT } })
            assertTrue("Iron deposit present on $template", tiles.any { row -> row.any { it.terrain == TerrainType.IRON_DEPOSIT } })
        }
    }

    @Test
    fun environmentWeatherMatchesBiomeAndCycles() {
        val desertStates = (1..7).map {
            com.example.kingdom.ui.graphics.EnvironmentWeatherRenderer.resolveWeather(
                com.example.kingdom.core.MapTemplate.DESERT_OASIS, it, 0.35f,
            )
        }.toSet()
        assertTrue("Desert should have desert dust", desertStates.contains(com.example.kingdom.ui.graphics.WeatherCondition.DESERT_DUST))
        org.junit.Assert.assertFalse("Desert should not snow", desertStates.contains(com.example.kingdom.ui.graphics.WeatherCondition.HIGHLAND_SNOW))

        val highlandStates = (1..7).map {
            com.example.kingdom.ui.graphics.EnvironmentWeatherRenderer.resolveWeather(
                com.example.kingdom.core.MapTemplate.HIGHLAND_CASCADES, it, 0.35f,
            )
        }.toSet()
        assertTrue("Highland should experience snow", highlandStates.contains(com.example.kingdom.ui.graphics.WeatherCondition.HIGHLAND_SNOW))

        val riverStates = (1..7).map {
            com.example.kingdom.ui.graphics.EnvironmentWeatherRenderer.resolveWeather(
                com.example.kingdom.core.MapTemplate.RIVER_VALLEY, it, 0.35f,
            )
        }.toSet()
        assertTrue("River valley should have rain", riverStates.contains(com.example.kingdom.ui.graphics.WeatherCondition.LIGHT_RAIN))
        assertTrue("River valley should have mist", riverStates.contains(com.example.kingdom.ui.graphics.WeatherCondition.MIST))
    }

    @Test
    fun assetValidatorCoversAllEnumsAndVariants() {
        val report = com.example.kingdom.ui.graphics.AssetValidator.validateCatalog()
        assertTrue("Asset validator issues: ${report.issues}", report.isValid)
        assertEquals(TerrainType.entries.size * 4, report.terrainEntryCount)
        assertEquals(BuildingType.entries.size * Faction.entries.size * 3 * 4, report.buildingEntryCount)
        assertEquals(UnitType.entries.size * Faction.entries.size * 4, report.unitEntryCount)
        assertEquals(com.example.kingdom.core.AnimalType.entries.size * 3, report.animalEntryCount)
    }

    @Test
    fun buildingAndUnitVariantKeysStayInValidBounds() {
        assertEquals(1, com.example.kingdom.ui.graphics.AssetValidator.clampBuildingLevel(0))
        assertEquals(2, com.example.kingdom.ui.graphics.AssetValidator.clampBuildingLevel(2))
        assertEquals(3, com.example.kingdom.ui.graphics.AssetValidator.clampBuildingLevel(9))
        for (i in -5..12) {
            val bv = com.example.kingdom.ui.graphics.AssetValidator.maskBuildingVariant(i)
            val uv = com.example.kingdom.ui.graphics.AssetValidator.maskUnitVariant(i)
            val av = com.example.kingdom.ui.graphics.AssetValidator.normalizeAnimalVariant(i)
            assertTrue("building variant in 0..3", bv in 0..3)
            assertTrue("unit variant in 0..3", uv in 0..3)
            assertTrue("animal variant in 0..2", av in 0..2)
        }
    }

    @Test
    fun pitchMarshIsUnwalkableAndPathfinderRoutesAroundIt() {
        org.junit.Assert.assertFalse("PITCH_MARSH must not be walkable", TerrainType.PITCH_MARSH.walkable)
        val size = GameConstants.MAP_SIZE
        val tiles = Array(size) { y ->
            Array(size) { x ->
                com.example.kingdom.core.TileData(x = x, y = y, terrain = TerrainType.GRASS)
            }
        }
        // Place a vertical tar marsh barrier from y=8..14 at x=10
        for (y in 8..14) {
            tiles[y][10] = tiles[y][10].copy(terrain = TerrainType.PITCH_MARSH)
        }
        val path = Pathfinder.findPath(
            start = GridPoint(7, 11),
            goal = GridPoint(13, 11),
            tiles = tiles,
            buildings = emptyList(),
            faction = Faction.PLAYER,
            maxExpansions = 1000,
        )
        assertTrue("Pathfinder should find a detour around tar marsh", path.isNotEmpty())
        assertEquals(GridPoint(13, 11), path.last())
        assertTrue(
            "No step in path may enter PITCH_MARSH",
            path.none { pt -> tiles[pt.y][pt.x].terrain == TerrainType.PITCH_MARSH },
        )
    }

    @Test
    fun wildlifeSteersAroundPitchMarshAndRescuesStrandedAnimal() {
        val size = GameConstants.MAP_SIZE
        val tiles = Array(size) { y ->
            Array(size) { x ->
                com.example.kingdom.core.TileData(x = x, y = y, terrain = TerrainType.GRASS)
            }
        }
        tiles[10][10] = tiles[10][10].copy(terrain = TerrainType.PITCH_MARSH)
        val approachingDeer = com.example.kingdom.core.AnimalEntity(
            id = 1,
            type = com.example.kingdom.core.AnimalType.DEER,
            x = 9.8f,
            y = 10.5f,
            targetX = 12.5f,
            targetY = 10.5f,
            speed = 2.0f,
        )
        val strandedSheep = com.example.kingdom.core.AnimalEntity(
            id = 2,
            type = com.example.kingdom.core.AnimalType.SHEEP,
            x = 10.5f,
            y = 10.5f,
            targetX = 10.5f,
            targetY = 10.5f,
            speed = 1.0f,
        )
        val updated = com.example.kingdom.ai.KingdomAi.updateWildlife(0.3f, listOf(approachingDeer, strandedSheep), tiles)
        val deerAfter = updated.first { it.id == 1 }
        val sheepAfter = updated.first { it.id == 2 }
        org.junit.Assert.assertNotEquals(
            "Approaching deer must not step onto PITCH_MARSH",
            TerrainType.PITCH_MARSH,
            tiles[deerAfter.y.toInt()][deerAfter.x.toInt()].terrain,
        )
        org.junit.Assert.assertNotEquals(
            "Stranded sheep must be rescued off PITCH_MARSH",
            TerrainType.PITCH_MARSH,
            tiles[sheepAfter.y.toInt()][sheepAfter.x.toInt()].terrain,
        )
    }

    @Test
    fun quarterStepCoversAllFourCardinalDirectionsAcross360Degrees() {
        assertEquals(0, IsometricMath.quarterStep(0f))
        assertEquals(0, IsometricMath.quarterStep(359f))
        assertEquals(0, IsometricMath.quarterStep(-40f))
        assertEquals(1, IsometricMath.quarterStep(90f))
        assertEquals(1, IsometricMath.quarterStep(46f))
        assertEquals(2, IsometricMath.quarterStep(180f))
        assertEquals(2, IsometricMath.quarterStep(220f))
        assertEquals(3, IsometricMath.quarterStep(270f))
        assertEquals(3, IsometricMath.quarterStep(-90f))
        assertEquals(0, IsometricMath.quarterStep(360f))
    }

    @Test
    fun seasonMultipliersMatchMonths() {
        assertEquals(com.example.kingdom.core.Season.SPRING, com.example.kingdom.core.Season.fromMonth(1))
        assertEquals(com.example.kingdom.core.Season.SPRING, com.example.kingdom.core.Season.fromMonth(3))
        assertEquals(com.example.kingdom.core.Season.SUMMER, com.example.kingdom.core.Season.fromMonth(5))
        assertEquals(com.example.kingdom.core.Season.AUTUMN, com.example.kingdom.core.Season.fromMonth(8))
        assertEquals(com.example.kingdom.core.Season.WINTER, com.example.kingdom.core.Season.fromMonth(12))
        assertTrue(
            "Summer crop multiplier should exceed winter crop multiplier",
            com.example.kingdom.core.Season.SUMMER.cropMultiplier > com.example.kingdom.core.Season.WINTER.cropMultiplier,
        )
        assertTrue(
            "Autumn hunting multiplier should exceed winter hunting multiplier",
            com.example.kingdom.core.Season.AUTUMN.huntMultiplier > com.example.kingdom.core.Season.WINTER.huntMultiplier,
        )
    }

    @Test
    fun diplomacyActionsUpdateRelationsResourcesAndRaidMultiplier() {
        val initial = com.example.kingdom.diplomacy.DiplomacySystem.initialKingdoms()
        val stock = ResourceStock(gold = 250, wood = 20, stone = 20, iron = 5)
        val baseRaidMult = com.example.kingdom.diplomacy.DiplomacySystem.raidIntervalMultiplier(initial)

        // Gift improves Sistan relation and deducts 60 gold
        val gifted = com.example.kingdom.diplomacy.DiplomacySystem.applyAction(
            kingdoms = initial,
            kingdomId = "sistan",
            action = com.example.kingdom.diplomacy.DiplomacyAction.GIFT,
            resources = stock,
            storageCap = 500,
            hasDiplomacyTech = true,
        )
        assertTrue(gifted.success)
        assertEquals(190, gifted.resources.gold)
        val sistanAfterGift = gifted.kingdoms.first { it.id == "sistan" }
        assertTrue("Gift with tech should boost relation by 25", sistanAfterGift.relation >= 60)

        // Alliance with Sistan slows raids and adds trade gold bonus
        val allied = com.example.kingdom.diplomacy.DiplomacySystem.applyAction(
            kingdoms = gifted.kingdoms,
            kingdomId = "sistan",
            action = com.example.kingdom.diplomacy.DiplomacyAction.ALLIANCE,
            resources = gifted.resources,
            storageCap = 500,
        )
        assertTrue(allied.success)
        assertEquals(
            com.example.kingdom.diplomacy.DiplomaticStatus.ALLY,
            allied.kingdoms.first { it.id == "sistan" }.status,
        )
        val alliedRaidMult = com.example.kingdom.diplomacy.DiplomacySystem.raidIntervalMultiplier(allied.kingdoms)
        assertTrue("Alliances must slow down raid frequency", alliedRaidMult > baseRaidMult)
        assertTrue(
            "Allied kingdom should grant positive passive trade bonus",
            com.example.kingdom.diplomacy.DiplomacySystem.tradeGoldBonus(allied.kingdoms) > 0,
        )
    }

    @Test
    fun worldEventsApplyRealResourceAndHappinessChanges() {
        val stock = ResourceStock(gold = 100, wood = 10, stone = 10, iron = 2, wheat = 10)
        val bld = BuildingEntity(
            id = 1,
            type = BuildingType.HOUSE,
            faction = Faction.PLAYER,
            x = 5,
            y = 5,
            hp = 200,
            maxHp = 200,
        )
        val caravan = com.example.kingdom.world.WorldEventSystem.applyEventImmediate(
            type = com.example.kingdom.world.WorldEventType.MERCHANT_CARAVAN,
            resources = stock,
            buildings = listOf(bld),
            storageCap = 500,
            hasRoadsTech = true,
        )
        assertTrue("Caravan should increase gold", caravan.resources.gold > stock.gold)
        assertTrue("Caravan should increase wood", caravan.resources.wood > stock.wood)

        val fire = com.example.kingdom.world.WorldEventSystem.applyEventImmediate(
            type = com.example.kingdom.world.WorldEventType.MINOR_FIRE,
            resources = stock,
            buildings = listOf(bld),
            storageCap = 500,
        )
        assertTrue("Minor fire should damage a player building", fire.buildings.first().hp < bld.hp)

        val sickNoTech = com.example.kingdom.world.WorldEventSystem.applyEventImmediate(
            type = com.example.kingdom.world.WorldEventType.MILD_SICKNESS,
            resources = stock,
            buildings = listOf(bld),
            storageCap = 500,
            hasInfirmaryTech = false,
        )
        val sickWithTech = com.example.kingdom.world.WorldEventSystem.applyEventImmediate(
            type = com.example.kingdom.world.WorldEventType.MILD_SICKNESS,
            resources = stock,
            buildings = listOf(bld),
            storageCap = 500,
            hasInfirmaryTech = true,
        )
        assertTrue(
            "Royal infirmary tech should mitigate sickness happiness loss",
            sickWithTech.happinessDelta > sickNoTech.happinessDelta,
        )
    }

    @Test
    fun wildlifePredatorPreySteeringAvoidsPitchMarsh() {
        val size = GameConstants.MAP_SIZE
        val tiles = Array(size) { y ->
            Array(size) { x ->
                com.example.kingdom.core.TileData(x = x, y = y, terrain = TerrainType.GRASS)
            }
        }
        val wolf = com.example.kingdom.core.AnimalEntity(
            id = 1,
            type = com.example.kingdom.core.AnimalType.WOLF,
            x = 10.5f,
            y = 10.5f,
            targetX = 10.5f,
            targetY = 10.5f,
            speed = 1.2f,
        )
        val sheep = com.example.kingdom.core.AnimalEntity(
            id = 2,
            type = com.example.kingdom.core.AnimalType.SHEEP,
            x = 12.5f,
            y = 10.5f,
            targetX = 12.5f,
            targetY = 10.5f,
            speed = 0.8f,
        )
        // Put pitch marsh further right to ensure fleeing sheep never steps onto it
        tiles[10][14] = tiles[10][14].copy(terrain = TerrainType.PITCH_MARSH)
        val updated = com.example.kingdom.ai.KingdomAi.updateWildlife(0.25f, listOf(wolf, sheep), tiles)
        val wolfAfter = updated.first { it.id == 1 }
        val sheepAfter = updated.first { it.id == 2 }
        assertTrue("Wolf should move closer to nearby sheep", wolfAfter.x > wolf.x)
        org.junit.Assert.assertNotEquals(
            "Sheep must never step into PITCH_MARSH even when fleeing",
            TerrainType.PITCH_MARSH,
            tiles[sheepAfter.y.toInt()][sheepAfter.x.toInt()].terrain,
        )
    }

    @Test
    fun combatAwardsXpAndRanksUpWithMoraleScaling() {
        val rookie = UnitEntity(1, UnitType.SWORDSMAN, Faction.PLAYER, 5f, 5f, 100, 100, morale = 80, xp = 0, rank = 0)
        val afterHit = CombatSystem.awardXp(rookie, 10)
        assertEquals(10, afterHit.xp)
        assertEquals(0, afterHit.rank)

        val veteran = CombatSystem.awardXp(afterHit, 25)
        assertEquals(35, veteran.xp)
        assertEquals(1, veteran.rank)
        assertTrue("Ranking up should boost unit morale", veteran.morale > afterHit.morale)

        val elite = CombatSystem.awardXp(veteran, 120)
        assertEquals(3, elite.rank)
    }

    @Test
    fun repairCostScalesWithMissingHp() {
        val fullKeep = BuildingEntity(1, BuildingType.KEEP, Faction.PLAYER, 5, 5, 1000, 1000)
        val halfKeep = fullKeep.copy(hp = 500)
        val critKeep = fullKeep.copy(hp = 100)

        val costFull = com.example.kingdom.ui.GameViewModel.repairCostFor(fullKeep)
        val costHalf = com.example.kingdom.ui.GameViewModel.repairCostFor(halfKeep)
        val costCrit = com.example.kingdom.ui.GameViewModel.repairCostFor(critKeep)

        assertEquals(Triple(0, 0, 0), costFull)
        assertTrue("Critical damage must cost more gold than half damage", costCrit.first > costHalf.first)
        assertTrue("Critical damage must cost more stone than half damage", costCrit.third > costHalf.third)
    }

    @Test
    fun saveDtoBackwardsCompatibleDefaultsDeserializeCleanly() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(com.example.kingdom.save.KingdomSaveDto::class.java)
        // Legacy JSON missing new optional fields: monthNumber, yearNumber, kingdoms, fortUpgradeLevel, morale, xp, rank
        val legacyJson = """
            {
              "schemaVersion": 2,
              "mapSeed": 12345,
              "resources": {"gold": 150, "wood": 40, "stone": 20},
              "population": 8,
              "happiness": 75,
              "taxLevel": "LOW",
              "dayNumber": 4,
              "timeOfDay": 0.4,
              "enemyWavesDefeated": 1,
              "waveIndex": 1,
              "nextWaveTimer": 60.0,
              "buildingsConstructed": 5,
              "unitsTrained": 3,
              "enemiesDefeated": 2,
              "tradesCompleted": 1,
              "unlockedTechIds": ["crop_rotation"],
              "unlockedAchievementIds": [],
              "quests": [],
              "buildings": [
                {"id": 1, "type": "KEEP", "faction": "PLAYER", "x": 10, "y": 10, "hp": 800, "maxHp": 1000, "level": 1, "buildProgress": 1.0}
              ],
              "units": [
                {"id": 2, "type": "SWORDSMAN", "faction": "PLAYER", "x": 11.5, "y": 10.5, "hp": 100, "maxHp": 100}
              ],
              "exploredCoords": []
            }
        """.trimIndent()
        val dto = adapter.fromJson(legacyJson)
        assertNotNull("Legacy save should deserialize without error", dto)
        assertEquals(1, dto!!.monthNumber)
        assertEquals(1184, dto.yearNumber)
        assertTrue(dto.kingdoms.isEmpty())
        assertEquals(0, dto.buildings.first().fortUpgradeLevel)
        assertEquals(80, dto.units.first().morale)
        assertEquals(0, dto.units.first().xp)
        assertEquals(0, dto.units.first().rank)
    }
}
