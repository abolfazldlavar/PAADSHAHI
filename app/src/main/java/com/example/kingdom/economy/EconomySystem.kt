package com.example.kingdom.economy

import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.FloatingText
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.ResourceType
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.TileData
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.WorldStats

data class EconomyTickResult(
    val resources: ResourceStock,
    val stats: WorldStats,
    val storageCap: Int,
    val floatingTexts: List<FloatingText>,
)

data class ProductionOutput(
    val warehouseType: BuildingType,
    val labelFa: String,
    val amount: Int,
    val resource: ResourceType? = null,
    val weaponKey: String? = null,
)

object EconomySystem {
    fun calculateStorageCap(buildings: List<BuildingEntity>): Int {
        var cap = 300
        for (b in buildings) {
            if (b.faction == Faction.PLAYER && b.isComplete) {
                cap += BuildingCatalog.of(b.type).storageBonus * b.level
                cap += b.treasuryUpgradeLevel * 220
            }
        }
        return cap
    }

    fun calculateMaxPopulation(buildings: List<BuildingEntity>): Int {
        var cap = 2
        for (b in buildings) {
            if (b.faction == Faction.PLAYER && b.isComplete) {
                cap += BuildingCatalog.of(b.type).popCapacity * b.level
                cap += b.hallUpgradeLevel * 10
            }
        }
        return cap
    }

    fun warehouseTypeFor(type: BuildingType): BuildingType? = when (type) {
        BuildingType.WOODCUTTER, BuildingType.QUARRY, BuildingType.IRON_MINE,
        BuildingType.PITCH_RIG, BuildingType.CHARCOAL, BuildingType.TANNERY,
        BuildingType.OX_TETHER -> BuildingType.STOCKPILE

        BuildingType.FARM, BuildingType.WINDMILL, BuildingType.BAKERY,
        BuildingType.APPLE_ORCHARD, BuildingType.DAIRY_FARM, BuildingType.HUNTER,
        BuildingType.FISHING_DOCK, BuildingType.HOPS_FARM, BuildingType.BREWERY -> BuildingType.GRANARY

        BuildingType.BLACKSMITH, BuildingType.ARMOURER,
        BuildingType.FLETCHER, BuildingType.POLETURNER -> BuildingType.ARMOURY

        else -> null
    }

    fun hasRequiredWarehouse(type: BuildingType, playerBuildings: List<BuildingEntity>): Boolean {
        val target = warehouseTypeFor(type) ?: return true
        return playerBuildings.any { it.isComplete && it.type == target }
    }

    fun productionFor(
        b: BuildingEntity,
        tiles: Array<Array<TileData>>,
        unlockedTechIds: Set<String> = emptySet(),
    ): ProductionOutput? {
        val ecoBonus = if ("guild_charter" in unlockedTechIds) 1.25f else 1.0f
        val farmBonus = if ("crop_rotation" in unlockedTechIds) 1.35f else 1.0f
        val lvlMult = 1f + (b.level - 1) * 0.45f
        return when (b.type) {
            BuildingType.WOODCUTTER -> {
                ProductionOutput(BuildingType.STOCKPILE, "چوب", 5, resource = ResourceType.WOOD)
            }
            BuildingType.QUARRY -> {
                val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.STONE_DEPOSIT)
                val amt = ((if (adj) 12 else 7) * lvlMult * ecoBonus).toInt()
                ProductionOutput(BuildingType.STOCKPILE, "سنگ", amt, resource = ResourceType.STONE)
            }
            BuildingType.IRON_MINE -> {
                val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.IRON_DEPOSIT)
                val amt = ((if (adj) 9 else 5) * lvlMult * ecoBonus).toInt()
                ProductionOutput(BuildingType.STOCKPILE, "آهن", amt, resource = ResourceType.IRON)
            }
            BuildingType.PITCH_RIG -> {
                val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.PITCH_MARSH)
                val amt = ((if (adj) 10 else 5) * lvlMult * ecoBonus).toInt()
                ProductionOutput(BuildingType.STOCKPILE, "قیر", amt, resource = ResourceType.PITCH)
            }
            BuildingType.CHARCOAL -> ProductionOutput(BuildingType.STOCKPILE, "طلا", (3 * lvlMult).toInt().coerceAtLeast(1), resource = ResourceType.GOLD)
            BuildingType.TANNERY -> ProductionOutput(BuildingType.STOCKPILE, "چرم", (5 * lvlMult).toInt(), resource = ResourceType.LEATHER)
            BuildingType.FARM -> {
                val onFertile = tiles.getOrNull(b.y)?.getOrNull(b.x)?.terrain == TerrainType.FERTILE
                val amt = ((if (onFertile) 16 else 11) * lvlMult * farmBonus).toInt()
                ProductionOutput(BuildingType.GRANARY, "گندم", amt, resource = ResourceType.WHEAT)
            }
            BuildingType.WINDMILL -> ProductionOutput(BuildingType.GRANARY, "آرد", (6 * lvlMult * ecoBonus).toInt(), resource = ResourceType.FLOUR)
            BuildingType.BAKERY -> ProductionOutput(BuildingType.GRANARY, "نان", (8 * lvlMult * farmBonus).toInt(), resource = ResourceType.BREAD)
            BuildingType.APPLE_ORCHARD -> ProductionOutput(BuildingType.GRANARY, "سیب", (7 * lvlMult * farmBonus).toInt(), resource = ResourceType.APPLE)
            BuildingType.DAIRY_FARM -> ProductionOutput(BuildingType.GRANARY, "پنیر", (6 * lvlMult * farmBonus).toInt(), resource = ResourceType.CHEESE)
            BuildingType.HUNTER -> ProductionOutput(BuildingType.GRANARY, "گوشت", (6 * lvlMult * farmBonus).toInt(), resource = ResourceType.MEAT)
            BuildingType.FISHING_DOCK -> {
                val nearWater = hasAdjacent(tiles, b.x, b.y, TerrainType.LAKE) ||
                    hasAdjacent(tiles, b.x, b.y, TerrainType.WATER) ||
                    hasAdjacent(tiles, b.x, b.y, TerrainType.WATERFALL)
                val amt = ((if (nearWater) 10 else 4) * lvlMult * farmBonus).toInt()
                ProductionOutput(BuildingType.GRANARY, "ماهی", amt, resource = ResourceType.FISH)
            }
            BuildingType.HOPS_FARM -> ProductionOutput(BuildingType.GRANARY, "رازک", (7 * lvlMult * farmBonus).toInt(), resource = ResourceType.HOPS)
            BuildingType.BREWERY -> ProductionOutput(BuildingType.GRANARY, "نوشیدنی", (5 * lvlMult * ecoBonus).toInt(), resource = ResourceType.ALE)
            BuildingType.BLACKSMITH -> ProductionOutput(BuildingType.ARMOURY, "شمشیر", 1, weaponKey = "swords")
            BuildingType.ARMOURER -> ProductionOutput(BuildingType.ARMOURY, "زره", 1, weaponKey = "armor")
            BuildingType.FLETCHER -> ProductionOutput(BuildingType.ARMOURY, "کمان", 1, weaponKey = "bows")
            BuildingType.POLETURNER -> ProductionOutput(BuildingType.ARMOURY, "نیزه", 1, weaponKey = "spears")
            else -> null
        }
    }

    fun tick(
        resources: ResourceStock,
        stats: WorldStats,
        buildings: List<BuildingEntity>,
        units: List<UnitEntity>,
        tiles: Array<Array<TileData>>,
        unlockedTechIds: Set<String>,
        nextFloatingId: () -> Int,
        skipJobProduction: Boolean = false,
        eventCropModifier: Float = 1.0f,
        diplomacyTradeBonus: Int = 0,
    ): EconomyTickResult {
        val playerBuildings = buildings.filter { it.faction == Faction.PLAYER && it.isComplete }
        val storageCap = calculateStorageCap(buildings)
        val maxPop = calculateMaxPopulation(buildings)
        val season = stats.season
        val ecoBonus = if ("guild_charter" in unlockedTechIds) 1.25f else 1.0f
        val farmBonus = (if ("crop_rotation" in unlockedTechIds) 1.35f else 1.0f) * season.cropMultiplier * eventCropModifier
        val woodBonus = season.woodMultiplier
        val huntBonus = season.huntMultiplier
        val roadsBonus = if ("royal_roads" in unlockedTechIds) 1.20f else 1.0f

        // Compute Stronghold 2 Fear/Good factor (-5 good .. +5 fear)
        var fearFactor = 0
        var honourTick = 0
        var keepTreasuryGold = 0
        for (b in playerBuildings) {
            val spec = BuildingCatalog.of(b.type)
            fearFactor += spec.fearDelta
            honourTick += spec.honourBonus + b.hallUpgradeLevel * 3
            keepTreasuryGold += b.treasuryUpgradeLevel * 25
        }
        fearFactor = fearFactor.coerceIn(-5, 5)
        // Fear boosts worker productivity up to +25%; Kindness boosts popularity strongly
        val fearWorkMult = (1f + fearFactor * 0.05f).coerceIn(0.8f, 1.25f)

        var stock = resources.add(ResourceType.GOLD, keepTreasuryGold, Int.MAX_VALUE)
        val floats = mutableListOf<FloatingText>()
        var workersNeeded = 0
        var farmersCount = 0
        var artisansCount = 0
        var fishCaughtDelta = 0
        var aleServed = false

        val aliveUnitIds = units.filter { it.faction == Faction.PLAYER }.map { it.id }.toSet()

        for (b in playerBuildings) {
            val spec = BuildingCatalog.of(b.type)
            workersNeeded += spec.workersRequired
            // Strictly no automatic production: job buildings require BOTH an assigned alive worker AND their target warehouse
            if (spec.workersRequired > 0) {
                val workerAlive = b.assignedWorkerId != null && b.assignedWorkerId in aliveUnitIds
                if (!workerAlive || !hasRequiredWarehouse(b.type, playerBuildings)) continue
                if (skipJobProduction && b.type != BuildingType.INN && b.type != BuildingType.MARKET) continue
            }
            val lvlMult = (1f + (b.level - 1) * 0.45f) * fearWorkMult
            when (b.type) {
                BuildingType.WOODCUTTER -> {
                    val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.FOREST)
                    val amt = ((if (adj) 14 else 9) * lvlMult * ecoBonus * woodBonus).toInt().coerceAtLeast(1)
                    stock = stock.add(ResourceType.WOOD, amt, storageCap)
                    floats.add(FloatingText(nextFloatingId(), "+$amt چوب", b.x.toFloat(), b.y.toFloat(), 1.3f, 1.3f, true))
                }
                BuildingType.QUARRY -> {
                    val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.STONE_DEPOSIT)
                    val amt = ((if (adj) 12 else 7) * lvlMult * ecoBonus).toInt()
                    stock = stock.add(ResourceType.STONE, amt, storageCap)
                    floats.add(FloatingText(nextFloatingId(), "+$amt سنگ", b.x.toFloat(), b.y.toFloat(), 1.3f, 1.3f, true))
                }
                BuildingType.IRON_MINE -> {
                    val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.IRON_DEPOSIT)
                    val amt = ((if (adj) 9 else 5) * lvlMult * ecoBonus).toInt()
                    stock = stock.add(ResourceType.IRON, amt, storageCap)
                    floats.add(FloatingText(nextFloatingId(), "+$amt آهن", b.x.toFloat(), b.y.toFloat(), 1.3f, 1.3f, true))
                }
                BuildingType.PITCH_RIG -> {
                    val adj = hasAdjacent(tiles, b.x, b.y, TerrainType.PITCH_MARSH)
                    val amt = ((if (adj) 10 else 5) * lvlMult * ecoBonus).toInt()
                    stock = stock.add(ResourceType.PITCH, amt, storageCap)
                }
                BuildingType.CHARCOAL -> {
                    stock = stock.add(ResourceType.GOLD, (3 * lvlMult).toInt().coerceAtLeast(1), Int.MAX_VALUE)
                }
                BuildingType.TANNERY -> {
                    stock = stock.add(ResourceType.LEATHER, (5 * lvlMult).toInt(), storageCap)
                }
                BuildingType.FARM -> {
                    farmersCount += spec.workersRequired
                    val onFertile = tiles.getOrNull(b.y)?.getOrNull(b.x)?.terrain == TerrainType.FERTILE
                    val amt = ((if (onFertile) 16 else 11) * lvlMult * farmBonus).toInt()
                    stock = stock.add(ResourceType.WHEAT, amt, storageCap)
                }
                BuildingType.WINDMILL -> {
                    artisansCount += spec.workersRequired
                    if (stock.wheat >= 4) {
                        stock = stock.add(ResourceType.WHEAT, -4, storageCap)
                        val amt = (6 * lvlMult * ecoBonus).toInt()
                        stock = stock.add(ResourceType.FLOUR, amt, storageCap)
                    }
                }
                BuildingType.BAKERY -> {
                    artisansCount += spec.workersRequired
                    if (stock.flour >= 3) {
                        stock = stock.add(ResourceType.FLOUR, -3, storageCap)
                        val amt = (8 * lvlMult * farmBonus).toInt()
                        stock = stock.add(ResourceType.BREAD, amt, storageCap)
                        floats.add(FloatingText(nextFloatingId(), "+$amt نان", b.x.toFloat(), b.y.toFloat(), 1.3f, 1.3f, true))
                    }
                }
                BuildingType.APPLE_ORCHARD -> {
                    farmersCount += spec.workersRequired
                    stock = stock.add(ResourceType.APPLE, (7 * lvlMult * farmBonus).toInt(), storageCap)
                }
                BuildingType.DAIRY_FARM -> {
                    farmersCount += spec.workersRequired
                    stock = stock.add(ResourceType.CHEESE, (6 * lvlMult * farmBonus).toInt(), storageCap)
                    stock = stock.add(ResourceType.LEATHER, 2, storageCap)
                }
                BuildingType.HUNTER -> {
                    farmersCount += spec.workersRequired
                    stock = stock.add(ResourceType.MEAT, (6 * lvlMult * farmBonus * huntBonus).toInt().coerceAtLeast(1), storageCap)
                }
                BuildingType.FISHING_DOCK -> {
                    farmersCount += spec.workersRequired
                    val nearWater = hasAdjacent(tiles, b.x, b.y, TerrainType.LAKE) ||
                        hasAdjacent(tiles, b.x, b.y, TerrainType.WATER) ||
                        hasAdjacent(tiles, b.x, b.y, TerrainType.WATERFALL)
                    val amt = ((if (nearWater) 10 else 4) * lvlMult * farmBonus).toInt()
                    stock = stock.add(ResourceType.FISH, amt, storageCap)
                    fishCaughtDelta += amt
                    floats.add(FloatingText(nextFloatingId(), "+$amt ماهی", b.x.toFloat(), b.y.toFloat(), 1.3f, 1.3f, true))
                }
                BuildingType.HOPS_FARM -> {
                    farmersCount += spec.workersRequired
                    stock = stock.add(ResourceType.HOPS, (7 * lvlMult * farmBonus).toInt(), storageCap)
                }
                BuildingType.BREWERY -> {
                    artisansCount += spec.workersRequired
                    if (stock.hops >= 3) {
                        stock = stock.add(ResourceType.HOPS, -3, storageCap)
                        stock = stock.add(ResourceType.ALE, (5 * lvlMult * ecoBonus).toInt(), storageCap)
                    }
                }
                BuildingType.INN -> {
                    if (stock.ale >= 2) {
                        stock = stock.add(ResourceType.ALE, -2, storageCap)
                        aleServed = true
                    }
                }
                BuildingType.MARKET -> {
                    artisansCount += spec.workersRequired
                    val tradeGold = (5 * lvlMult * ecoBonus * roadsBonus).toInt().coerceAtLeast(2)
                    stock = stock.add(ResourceType.GOLD, tradeGold, Int.MAX_VALUE)
                }
                BuildingType.BLACKSMITH -> {
                    artisansCount += spec.workersRequired
                    stock = stock.copy(
                        swords = (stock.swords + 1).coerceAtMost(storageCap),
                        maces = (stock.maces + (if (b.level >= 2) 2 else 1)).coerceAtMost(storageCap),
                    )
                }
                BuildingType.ARMOURER -> {
                    artisansCount += spec.workersRequired
                    stock = stock.copy(armor = (stock.armor + 1).coerceAtMost(storageCap))
                }
                BuildingType.FLETCHER -> {
                    artisansCount += spec.workersRequired
                    stock = stock.copy(
                        bows = (stock.bows + 1).coerceAtMost(storageCap),
                        crossbows = (stock.crossbows + (if (stock.wood >= 5) 1 else 0)).coerceAtMost(storageCap),
                    )
                }
                BuildingType.POLETURNER -> {
                    artisansCount += spec.workersRequired
                    stock = stock.copy(
                        spears = (stock.spears + 1).coerceAtMost(storageCap),
                        pikes = (stock.pikes + (if (b.level >= 2) 2 else 1)).coerceAtMost(storageCap),
                    )
                }
                else -> {}
            }
        }

        // Stronghold 2 Ration consumption across all 5 food types (Bread, Fish, Meat, Cheese, Apple)
        val baseFoodNeed = (stats.population / 3).coerceAtLeast(2)
        var remaining = (baseFoodNeed * stats.rationLevel.foodMultiplier).toInt()
        var foodTypesFed = 0
        val foodOrder = listOf(ResourceType.BREAD, ResourceType.FISH, ResourceType.MEAT, ResourceType.CHEESE, ResourceType.APPLE)
        for (ft in foodOrder) {
            if (remaining <= 0) break
            val avail = stock.get(ft)
            if (avail > 0) {
                val take = minOf(avail, remaining)
                stock = stock.add(ft, -take, storageCap)
                remaining -= take
                foodTypesFed++
            }
        }
        val foodFed = remaining == 0

        // Tax or Bribe gold change (harder economy: tighter royal treasury income)
        val taxIncome = (stats.population * stats.taxLevel.goldPerPop * 0.38f).toInt()
        stock = stock.add(ResourceType.GOLD, taxIncome, Int.MAX_VALUE)

        // Diplomacy passive trade bonus
        if (diplomacyTradeBonus > 0) {
            stock = stock.add(ResourceType.GOLD, (diplomacyTradeBonus * roadsBonus).toInt(), Int.MAX_VALUE)
        }

        // Popularity (Stronghold 2 formula)
        val varietyBonus = (foodTypesFed - 1).coerceAtLeast(0) * 3
        val fearHappinessDelta = -fearFactor * 3
        var targetHappiness = 55 +
            stats.taxLevel.happinessDelta +
            stats.rationLevel.happinessDelta +
            varietyBonus +
            fearHappinessDelta +
            (if (aleServed) 10 else 0) +
            (if (foodFed) 8 else -16)
        if ("royal_festivals" in unlockedTechIds) targetHappiness += 8
        if ("royal_infirmary" in unlockedTechIds) targetHappiness += 6
        targetHappiness = targetHappiness.coerceIn(5, 100)

        val newHappiness = stats.happiness + ((targetHappiness - stats.happiness) * 0.35f).toInt().let {
            if (it == 0 && targetHappiness != stats.happiness) {
                if (targetHappiness > stats.happiness) 1 else -1
            } else it
        }

        // Growth or emigration based on Popularity
        var newPop = stats.population
        if (newHappiness >= 58 && newPop < maxPop && foodFed) {
            newPop = (newPop + 1).coerceAtMost(maxPop)
        } else if (newHappiness < 28 && newPop > 4) {
            newPop -= 1
        }

        // Honour grows from churches, feasts & food variety
        val newHonour = (stats.honour + honourTick / 2 + if (foodTypesFed >= 3) 1 else 0).coerceAtMost(9999)

        // Advance medieval calendar (Month / Year)
        var month = stats.monthNumber
        var year = stats.yearNumber
        if (stats.dayNumber % 3 == 0 && month < 12) month++ else if (month >= 12) { month = 1; year++ }

        val soldierCount = units.count { it.faction == Faction.PLAYER && it.type.isCombat }
        val totalWorkers = (newPop - soldierCount).coerceAtLeast(0)
        val unemployed = (totalWorkers - workersNeeded).coerceAtLeast(0)

        return EconomyTickResult(
            resources = stock,
            stats = stats.copy(
                population = newPop,
                maxPopulation = maxPop,
                workers = (workersNeeded - farmersCount - artisansCount).coerceAtLeast(0),
                farmers = farmersCount,
                artisans = artisansCount,
                soldiers = soldierCount,
                unemployed = unemployed,
                happiness = newHappiness.coerceIn(0, 100),
                fearFactor = fearFactor,
                honour = newHonour,
                fishCaught = stats.fishCaught + fishCaughtDelta,
                monthNumber = month,
                yearNumber = year,
            ),
            storageCap = storageCap,
            floatingTexts = floats,
        )
    }

    fun buyResource(stock: ResourceStock, type: ResourceType, amount: Int, storageCap: Int): ResourceStock? {
        if (type == ResourceType.GOLD) return null
        val cost = type.baseBuyPrice * amount
        if (stock.gold < cost) return null
        return stock.copy(gold = stock.gold - cost).add(type, amount, storageCap)
    }

    fun sellResource(stock: ResourceStock, type: ResourceType, amount: Int): ResourceStock? {
        if (type == ResourceType.GOLD) return null
        if (stock.get(type) < amount) return null
        val earned = (type.baseSellPrice * amount * 0.72f).toInt().coerceAtLeast(1)
        return stock.add(type, -amount, Int.MAX_VALUE).add(ResourceType.GOLD, earned, Int.MAX_VALUE)
    }

    private fun hasAdjacent(tiles: Array<Array<TileData>>, x: Int, y: Int, target: TerrainType): Boolean {
        for (dy in -3..3) {
            for (dx in -3..3) {
                val tile = tiles.getOrNull(y + dy)?.getOrNull(x + dx)
                if (tile?.terrain == target) return true
            }
        }
        return false
    }
}
