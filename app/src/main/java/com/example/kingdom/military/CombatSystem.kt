package com.example.kingdom.military

import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.FloatingText
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.ProjectileEntity
import com.example.kingdom.core.TileData
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.UnitOrderType
import com.example.kingdom.core.UnitType
import kotlin.math.hypot

data class CombatTickResult(
    val units: List<UnitEntity>,
    val buildings: List<BuildingEntity>,
    val projectiles: List<ProjectileEntity>,
    val floatingTexts: List<FloatingText>,
    val enemiesKilled: Int,
    val playerKeepDestroyed: Boolean,
    val enemyKeepDestroyed: Boolean,
)

object CombatSystem {
    fun isInfantry(type: UnitType): Boolean = type in setOf(
        UnitType.SPEARMAN,
        UnitType.ARCHER,
        UnitType.CROSSBOWMAN,
        UnitType.MACEMAN,
        UnitType.PIKEMAN,
        UnitType.SWORDSMAN,
        UnitType.ASSASSIN,
        UnitType.FIRE_THROWER,
        UnitType.COMMANDER,
    )

    private fun isOnWallOrTower(u: UnitEntity, buildings: Collection<BuildingEntity>): Boolean {
        if (!isInfantry(u.type)) return false
        val ux = u.x.toInt()
        val uy = u.y.toInt()
        return buildings.any { it.faction == u.faction && it.x == ux && it.y == uy && BuildingCatalog.isWallOrTower(it.type) }
    }

    fun tick(
        dt: Float,
        units: List<UnitEntity>,
        buildings: List<BuildingEntity>,
        projectiles: List<ProjectileEntity>,
        tiles: Array<Array<TileData>>,
        unlockedTechIds: Set<String>,
        nextProjectileId: () -> Int,
        nextFloatingId: () -> Int,
    ): CombatTickResult {
        val unitMap = units.associateBy { it.id }.toMutableMap()
        val buildingMap = buildings.associateBy { it.id }.toMutableMap()
        val nextProjectiles = mutableListOf<ProjectileEntity>()
        val floats = mutableListOf<FloatingText>()
        var enemiesKilled = 0

        val hasBlacksmith = buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.BLACKSMITH && it.isComplete }
        val hasArmourer = buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.ARMOURER && it.isComplete }
        val hasFletcher = buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.FLETCHER && it.isComplete }
        val hasPoleturner = buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.POLETURNER && it.isComplete }
        val hasSteelTech = "steel_forging" in unlockedTechIds
        val hasFletching = "longbow_fletching" in unlockedTechIds
        val hasFortMasonry = "fort_masonry" in unlockedTechIds

        val playerDmgMult = 1f + (if (hasBlacksmith) 0.15f else 0f) + (if (hasSteelTech) 0.25f else 0f)
        val playerArmorBonus = (if (hasArmourer) 2 else 0) + (if (hasSteelTech) 2 else 0)

        for (raw in unitMap.values.toList()) {
            var u = unitMap[raw.id] ?: continue
            val spec = UnitCatalog.of(u.type)
            u = u.copy(attackCooldown = (u.attackCooldown - dt).coerceAtLeast(0f))

            if (u.path.isNotEmpty()) {
                val target = u.path.first()
                val tx = target.x + 0.5f
                val ty = target.y + 0.5f
                val dx = tx - u.x
                val dy = ty - u.y
                val dist = hypot(dx, dy)
                val step = spec.moveSpeed * dt
                val nextX = if (dist <= step + 0.05f) tx else u.x + (dx / dist) * step
                val nextY = if (dist <= step + 0.05f) ty else u.y + (dy / dist) * step
                val ntx = nextX.toInt().coerceIn(0, tiles.size - 1)
                val nty = nextY.toInt().coerceIn(0, tiles.size - 1)
                u = if (tiles[nty][ntx].terrain == com.example.kingdom.core.TerrainType.PITCH_MARSH) {
                    u.copy(path = emptyList(), animPhase = u.animPhase + dt * 1.8f)
                } else if (dist <= step + 0.05f) {
                    u.copy(x = tx, y = ty, path = u.path.drop(1), facingLeft = dx < 0f, animPhase = u.animPhase + dt * 7f)
                } else {
                    u.copy(x = nextX, y = nextY, facingLeft = dx < 0f, animPhase = u.animPhase + dt * 7f)
                }
            } else {
                u = u.copy(animPhase = u.animPhase + dt * 1.8f)
                if (u.order == UnitOrderType.MOVE) {
                    u = u.copy(order = UnitOrderType.IDLE)
                } else if (u.order == UnitOrderType.PATROL && u.patrolOrigin != null && u.patrolTarget != null) {
                    val newOrigin = u.patrolTarget
                    val newTarget = u.patrolOrigin
                    val nextPath = Pathfinder.findPath(
                        GridPoint(u.x.toInt(), u.y.toInt()),
                        newTarget,
                        tiles,
                        buildingMap.values.toList(),
                        u.faction,
                        maxExpansions = 350,
                        allowWallClimb = isInfantry(u.type),
                    )
                    u = u.copy(
                        patrolOrigin = newOrigin,
                        patrolTarget = newTarget,
                        path = nextPath,
                    )
                }
            }

            if (u.type.isCombat) {
                val isRanged = u.type in setOf(UnitType.ARCHER, UnitType.CROSSBOWMAN, UnitType.HORSE_ARCHER, UnitType.FIRE_THROWER, UnitType.CATAPULT)
                val onWall = isOnWallOrTower(u, buildingMap.values)
                val effectiveRange = spec.range +
                    (if (u.faction == Faction.PLAYER && isRanged && hasFletching) 1.2f else 0f) +
                    (if (isRanged && onWall) 1.8f else 0f)
                val cdMult = if (u.faction == Faction.PLAYER && isRanged && hasFletcher) 0.85f else 1f
                val poleBonus = if (u.faction == Faction.PLAYER && hasPoleturner && (u.type == UnitType.SPEARMAN || u.type == UnitType.PIKEMAN)) 1.18f else 1f
                val moraleMult = (0.85f + (u.morale.coerceIn(0, 100) / 100f) * 0.30f)
                val rankMult = 1f + (u.rank.coerceIn(0, 3) * 0.10f)
                val dmgMult = (if (u.faction == Faction.PLAYER) playerDmgMult else 1f) * poleBonus * moraleMult * rankMult
                val finalDmg = (spec.damage * dmgMult).toInt().coerceAtLeast(2)

                var targetUnit = u.targetUnitId?.let { unitMap[it] }?.takeIf { it.faction != u.faction && it.faction != Faction.NEUTRAL }
                if (targetUnit == null && u.order != UnitOrderType.MOVE) {
                    targetUnit = unitMap.values
                        .filter { it.faction != u.faction && it.faction != Faction.NEUTRAL && it.type != UnitType.CARAVAN }
                        .minByOrNull { hypot(it.x - u.x, it.y - u.y) }
                        ?.takeIf { hypot(it.x - u.x, it.y - u.y) <= (effectiveRange + 3.8f) }
                }

                if (targetUnit != null) {
                    val dist = hypot(targetUnit.x - u.x, targetUnit.y - u.y)
                    if (dist <= effectiveRange) {
                        u = u.copy(facingLeft = targetUnit.x < u.x, path = emptyList())
                        if (u.attackCooldown <= 0f) {
                            u = u.copy(attackCooldown = spec.attackCooldown * cdMult)
                            if (isRanged) {
                                nextProjectiles.add(
                                    ProjectileEntity(
                                        id = nextProjectileId(),
                                        faction = u.faction,
                                        startX = u.x,
                                        startY = u.y,
                                        targetX = targetUnit.x,
                                        targetY = targetUnit.y,
                                        progress = 0f,
                                        damage = finalDmg,
                                        targetUnitId = targetUnit.id,
                                        isBoulder = u.type == UnitType.CATAPULT,
                                        isFire = u.type == UnitType.FIRE_THROWER,
                                    )
                                )
                            } else {
                                val tSpec = UnitCatalog.of(targetUnit.type)
                                val targetOnWall = isOnWallOrTower(targetUnit, buildingMap.values)
                                val tArmor = tSpec.armor +
                                    (if (targetUnit.faction == Faction.PLAYER) playerArmorBonus else 0) +
                                    (if (targetOnWall) 2 else 0)
                                val rawDealt = (finalDmg - tArmor).coerceAtLeast(3)
                                val dealt = if (targetOnWall) (rawDealt * 0.8f).toInt().coerceAtLeast(2) else rawDealt
                                val newHp = targetUnit.hp - dealt
                                floats.add(FloatingText(nextFloatingId(), "-$dealt", targetUnit.x, targetUnit.y, 0.7f, 0.7f, false))
                                if (newHp <= 0) {
                                    unitMap.remove(targetUnit.id)
                                    if (targetUnit.faction == Faction.ENEMY) enemiesKilled++
                                    u = awardXp(u, 25)
                                    if (u.rank > (unitMap[u.id]?.rank ?: u.rank)) {
                                        floats.add(FloatingText(nextFloatingId(), "ارتقا رتبه!", u.x, u.y, 1.0f, 1.0f, true))
                                    }
                                } else {
                                    unitMap[targetUnit.id] = targetUnit.copy(hp = newHp)
                                    u = awardXp(u, 6)
                                }
                            }
                        }
                    } else if (u.path.isEmpty() && u.order != UnitOrderType.IDLE) {
                        val p = Pathfinder.findPath(
                            GridPoint(u.x.toInt(), u.y.toInt()),
                            GridPoint(targetUnit.x.toInt(), targetUnit.y.toInt()),
                            tiles,
                            buildingMap.values.toList(),
                            u.faction,
                            maxExpansions = 350,
                            allowWallClimb = isInfantry(u.type),
                        )
                        if (p.isNotEmpty()) u = u.copy(path = p)
                    }
                } else {
                    var targetBld = u.targetBuildingId?.let { buildingMap[it] }?.takeIf { it.faction != u.faction && it.faction != Faction.NEUTRAL }
                    if (targetBld == null && u.order != UnitOrderType.MOVE) {
                        targetBld = buildingMap.values
                            .filter { it.faction != u.faction && it.faction != Faction.NEUTRAL }
                            .minByOrNull { hypot((it.x + 0.5f) - u.x, (it.y + 0.5f) - u.y) }
                            ?.takeIf { hypot((it.x + 0.5f) - u.x, (it.y + 0.5f) - u.y) <= (effectiveRange + 3.0f) }
                    }
                    if (targetBld != null) {
                        val bx = targetBld.x + 0.5f
                        val by = targetBld.y + 0.5f
                        val dist = hypot(bx - u.x, by - u.y)
                        if (dist <= effectiveRange + 0.35f) {
                            u = u.copy(facingLeft = bx < u.x, path = emptyList())
                            if (u.attackCooldown <= 0f) {
                                u = u.copy(attackCooldown = spec.attackCooldown * cdMult)
                                val dealt = (finalDmg * spec.buildingBonusMultiplier).toInt().coerceAtLeast(4)
                                if (u.type == UnitType.CATAPULT || u.type == UnitType.FIRE_THROWER) {
                                    nextProjectiles.add(
                                        ProjectileEntity(
                                            id = nextProjectileId(),
                                            faction = u.faction,
                                            startX = u.x,
                                            startY = u.y,
                                            targetX = bx,
                                            targetY = by,
                                            progress = 0f,
                                            damage = dealt,
                                            targetBuildingId = targetBld.id,
                                            isBoulder = u.type == UnitType.CATAPULT,
                                            isFire = u.type == UnitType.FIRE_THROWER,
                                        )
                                    )
                                } else {
                                    val masonryMult = if (hasFortMasonry && targetBld.faction == Faction.PLAYER &&
                                        (BuildingCatalog.isWallOrTower(targetBld.type) || BuildingCatalog.isKeep(targetBld.type))
                                    ) 0.80f else 1.0f
                                    val mitigated = (dealt * masonryMult).toInt().coerceAtLeast(2)
                                    val newHp = targetBld.hp - mitigated
                                    floats.add(FloatingText(nextFloatingId(), "-$mitigated", bx, by, 0.8f, 0.8f, false))
                                    if (newHp <= 0) buildingMap.remove(targetBld.id)
                                    else buildingMap[targetBld.id] = targetBld.copy(hp = newHp)
                                }
                            }
                        } else if (u.path.isEmpty() && u.order == UnitOrderType.ATTACK_BUILDING) {
                            val p = Pathfinder.findPath(
                                GridPoint(u.x.toInt(), u.y.toInt()),
                                GridPoint(targetBld.x, targetBld.y),
                                tiles,
                                buildingMap.values.toList(),
                                u.faction,
                                maxExpansions = 350,
                                allowWallClimb = isInfantry(u.type),
                            )
                            if (p.isNotEmpty()) u = u.copy(path = p)
                        }
                    }
                }
            }

            if (unitMap.containsKey(u.id)) unitMap[u.id] = u
        }

        // Defensive towers, Keep, Brazier, Killing Pit & Oil Smelter auto-fire
        for (b in buildingMap.values.toList()) {
            if (!b.isComplete) continue
            val spec = BuildingCatalog.of(b.type)
            if (spec.attackDamage <= 0) continue
            val cd = (b.attackCooldown - dt).coerceAtLeast(0f)
            if (cd <= 0f) {
                val target = unitMap.values
                    .filter { it.faction != b.faction && it.faction != Faction.NEUTRAL && it.type.isCombat }
                    .minByOrNull { hypot(it.x - (b.x + 0.5f), it.y - (b.y + 0.5f)) }
                    ?.takeIf { hypot(it.x - (b.x + 0.5f), it.y - (b.y + 0.5f)) <= spec.attackRange }
                if (target != null) {
                    val dmg = ((spec.attackDamage + b.fortUpgradeLevel * 8) * (1f + (b.level - 1) * 0.35f)).toInt()
                    nextProjectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId(),
                            faction = b.faction,
                            startX = b.x + 0.5f,
                            startY = b.y + 0.5f,
                            targetX = target.x,
                            targetY = target.y,
                            progress = 0f,
                            damage = dmg,
                            targetUnitId = target.id,
                            isFire = b.type == BuildingType.BRAZIER || b.type == BuildingType.OIL_SMELTER,
                        )
                    )
                    buildingMap[b.id] = b.copy(attackCooldown = spec.attackCooldown)
                } else {
                    buildingMap[b.id] = b.copy(attackCooldown = cd)
                }
            } else {
                buildingMap[b.id] = b.copy(attackCooldown = cd)
            }
        }

        // Advance arrows, boulders & fire projectiles
        for (proj in projectiles) {
            val speed = if (proj.isBoulder) 1.6f else 2.8f
            val np = proj.progress + dt * speed
            if (np >= 1f) {
                proj.targetUnitId?.let { tid ->
                    unitMap[tid]?.let { target ->
                        val targetOnWall = isOnWallOrTower(target, buildingMap.values)
                        val tArmor = UnitCatalog.of(target.type).armor / 2 + (if (targetOnWall) 2 else 0)
                        val rawDealt = (proj.damage - tArmor).coerceAtLeast(3)
                        val dealt = if (targetOnWall) (rawDealt * 0.8f).toInt().coerceAtLeast(2) else rawDealt
                        val newHp = target.hp - dealt
                        floats.add(FloatingText(nextFloatingId(), "-$dealt", target.x, target.y, 0.7f, 0.7f, false))
                        if (newHp <= 0) {
                            unitMap.remove(target.id)
                            if (target.faction == Faction.ENEMY) enemiesKilled++
                        } else {
                            unitMap[target.id] = target.copy(hp = newHp)
                        }
                    }
                }
                proj.targetBuildingId?.let { bid ->
                    buildingMap[bid]?.let { targetBld ->
                        val masonryMult = if (hasFortMasonry && targetBld.faction == Faction.PLAYER &&
                            (BuildingCatalog.isWallOrTower(targetBld.type) || BuildingCatalog.isKeep(targetBld.type))
                        ) 0.80f else 1.0f
                        val mitigated = (proj.damage * masonryMult).toInt().coerceAtLeast(2)
                        val newHp = targetBld.hp - mitigated
                        floats.add(FloatingText(nextFloatingId(), "-$mitigated", targetBld.x + 0.5f, targetBld.y + 0.5f, 0.8f, 0.8f, false))
                        if (newHp <= 0) buildingMap.remove(targetBld.id)
                        else buildingMap[targetBld.id] = targetBld.copy(hp = newHp)
                    }
                }
            } else {
                nextProjectiles.add(proj.copy(progress = np))
            }
        }

        val playerKeepAlive = buildingMap.values.any { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
        val enemyKeepAlive = buildingMap.values.any { it.faction == Faction.ENEMY && BuildingCatalog.isKeep(it.type) }

        return CombatTickResult(
            units = unitMap.values.toList(),
            buildings = buildingMap.values.toList(),
            projectiles = nextProjectiles,
            floatingTexts = floats,
            enemiesKilled = enemiesKilled,
            playerKeepDestroyed = !playerKeepAlive,
            enemyKeepDestroyed = !enemyKeepAlive,
        )
    }

    fun rankForXp(xp: Int): Int = when {
        xp >= 140 -> 3
        xp >= 75 -> 2
        xp >= 30 -> 1
        else -> 0
    }

    fun awardXp(unit: UnitEntity, amount: Int): UnitEntity {
        val nextXp = (unit.xp + amount).coerceAtMost(999)
        val nextRank = rankForXp(nextXp)
        val moraleBoost = if (nextRank > unit.rank) 10 else if (amount >= 20) 3 else 0
        return unit.copy(
            xp = nextXp,
            rank = nextRank,
            morale = (unit.morale + moraleBoost).coerceIn(20, 100),
        )
    }
}
