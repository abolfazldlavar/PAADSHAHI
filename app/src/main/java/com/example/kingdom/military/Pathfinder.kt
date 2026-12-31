package com.example.kingdom.military

import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.Faction
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GridPoint
import com.example.kingdom.core.TileData
import java.util.PriorityQueue
import kotlin.math.abs

/**
 * Lightweight A* pathfinder tailored for mobile 40x40 isometric grids.
 * Supports faction-aware gates and optional nearby fallback if target tile is blocked.
 */
object Pathfinder {
    private data class Node(
        val point: GridPoint,
        val g: Int,
        val f: Int,
    )

    private val dirs = arrayOf(
        GridPoint(1, 0), GridPoint(-1, 0),
        GridPoint(0, 1), GridPoint(0, -1),
        GridPoint(1, 1), GridPoint(1, -1),
        GridPoint(-1, 1), GridPoint(-1, -1),
    )

    fun findPath(
        start: GridPoint,
        goal: GridPoint,
        tiles: Array<Array<TileData>>,
        buildings: List<BuildingEntity>,
        faction: Faction,
        maxExpansions: Int = 1400,
        allowWallClimb: Boolean = false,
    ): List<GridPoint> {
        val climbableWalls = if (allowWallClimb) {
            computeClimbableWalls(buildings, faction)
        } else {
            emptySet()
        }

        val blocked = HashSet<Long>(buildings.size)
        for (b in buildings) {
            val spec = BuildingCatalog.of(b.type)
            val key = pack(b.x, b.y)
            val gateOpen = !BuildingCatalog.isGate(b.type) || b.isOpen
            val groundPassable = spec.walkable && b.faction == faction && gateOpen
            val passable = groundPassable || (allowWallClimb && key in climbableWalls)
            if (!passable) {
                blocked.add(key)
            }
        }

        val resolvedGoal = if (isWalkable(goal.x, goal.y, tiles, blocked)) {
            goal
        } else {
            findNearestWalkable(goal, tiles, blocked) ?: return emptyList()
        }

        if (start == resolvedGoal) return emptyList()

        val open = PriorityQueue<Node>(compareBy { it.f })
        val cameFrom = HashMap<Long, GridPoint>()
        val gScore = HashMap<Long, Int>()
        val startKey = pack(start.x, start.y)
        gScore[startKey] = 0
        open.add(Node(start, 0, heuristic(start, resolvedGoal)))

        var expanded = 0
        var bestFallback = start
        var bestFallbackH = heuristic(start, resolvedGoal)

        while (open.isNotEmpty() && expanded < maxExpansions) {
            val current = open.poll() ?: break
            expanded++
            val curKey = pack(current.point.x, current.point.y)
            val h = heuristic(current.point, resolvedGoal)
            if (h < bestFallbackH) {
                bestFallbackH = h
                bestFallback = current.point
            }
            if (current.point == resolvedGoal) {
                return reconstruct(cameFrom, current.point)
            }
            val knownG = gScore[curKey] ?: Int.MAX_VALUE
            if (current.g > knownG) continue

            val curIsWall = curKey in climbableWalls
            for (d in dirs) {
                val nx = current.point.x + d.x
                val ny = current.point.y + d.y
                if (!isWalkable(nx, ny, tiles, blocked)) continue
                val nKey = pack(nx, ny)
                val nextIsWall = nKey in climbableWalls
                // Prevent diagonal corner-cutting across tar marshes
                if (d.x != 0 && d.y != 0) {
                    val adjX = tiles[current.point.y][nx].terrain
                    val adjY = tiles[ny][current.point.x].terrain
                    if (adjX == com.example.kingdom.core.TerrainType.PITCH_MARSH ||
                        adjY == com.example.kingdom.core.TerrainType.PITCH_MARSH
                    ) continue
                }
                // Prevent stepping directly from ground onto wall/tower unless crossing a staircase
                if (allowWallClimb && curIsWall != nextIsWall) {
                    val curIsStairs = isStairsAt(buildings, faction, current.point.x, current.point.y)
                    val nextIsStairs = isStairsAt(buildings, faction, nx, ny)
                    if (!curIsStairs && !nextIsStairs) continue
                }
                val stepCost = if (d.x != 0 && d.y != 0) 14 else 10
                val tentativeG = current.g + stepCost
                if (tentativeG < (gScore[nKey] ?: Int.MAX_VALUE)) {
                    val np = GridPoint(nx, ny)
                    cameFrom[nKey] = current.point
                    gScore[nKey] = tentativeG
                    open.add(Node(np, tentativeG, tentativeG + heuristic(np, resolvedGoal)))
                }
            }
        }
        return if (bestFallback != start) reconstruct(cameFrom, bestFallback) else emptyList()
    }

    private fun isStairsAt(buildings: List<BuildingEntity>, faction: Faction, x: Int, y: Int): Boolean =
        buildings.any { it.faction == faction && it.x == x && it.y == y && BuildingCatalog.isStairs(it.type) }

    private fun computeClimbableWalls(buildings: List<BuildingEntity>, faction: Faction): Set<Long> {
        val wallCoords = HashSet<Long>()
        val queue = ArrayDeque<GridPoint>()
        val stairs = buildings.filter { it.faction == faction && BuildingCatalog.isStairs(it.type) }
        for (b in buildings) {
            if (b.faction == faction && BuildingCatalog.isFortification(b.type)) {
                wallCoords.add(pack(b.x, b.y))
            }
        }
        if (stairs.isEmpty() || wallCoords.isEmpty()) return emptySet()

        val reachable = HashSet<Long>()
        val cardDirs = arrayOf(GridPoint(1, 0), GridPoint(-1, 0), GridPoint(0, 1), GridPoint(0, -1))
        for (s in stairs) {
            for (d in cardDirs) {
                val nk = pack(s.x + d.x, s.y + d.y)
                if (nk in wallCoords && reachable.add(nk)) {
                    queue.add(GridPoint(s.x + d.x, s.y + d.y))
                }
            }
        }
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (d in cardDirs) {
                val nk = pack(cur.x + d.x, cur.y + d.y)
                if (nk in wallCoords && reachable.add(nk)) {
                    queue.add(GridPoint(cur.x + d.x, cur.y + d.y))
                }
            }
        }
        return reachable
    }

    fun isWalkable(
        x: Int,
        y: Int,
        tiles: Array<Array<TileData>>,
        blockedBuildings: Set<Long>,
    ): Boolean {
        if (x !in 0 until GameConstants.MAP_SIZE || y !in 0 until GameConstants.MAP_SIZE) return false
        if (!tiles[y][x].terrain.walkable) return false
        return !blockedBuildings.contains(pack(x, y))
    }

    private fun findNearestWalkable(
        goal: GridPoint,
        tiles: Array<Array<TileData>>,
        blocked: Set<Long>,
    ): GridPoint? {
        for (radius in 1..4) {
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    val nx = goal.x + dx
                    val ny = goal.y + dy
                    if (isWalkable(nx, ny, tiles, blocked)) return GridPoint(nx, ny)
                }
            }
        }
        return null
    }

    private fun reconstruct(cameFrom: Map<Long, GridPoint>, end: GridPoint): List<GridPoint> {
        val path = mutableListOf<GridPoint>()
        var cur: GridPoint? = end
        var guard = 0
        while (cur != null && guard < 200) {
            guard++
            path.add(cur)
            cur = cameFrom[pack(cur.x, cur.y)]
        }
        path.reverse()
        return if (path.size > 1) path.drop(1) else emptyList()
    }

    private fun heuristic(a: GridPoint, b: GridPoint): Int =
        (abs(a.x - b.x) + abs(a.y - b.y)) * 10

    private fun pack(x: Int, y: Int): Long = (y.toLong() shl 16) or (x.toLong() and 0xFFFF)
}
