package com.example.kingdom.ui.showcase

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class ShowcaseTimePreset(val titleFa: String) {
    MORNING("صبح"),
    SUNSET("غروب"),
    NIGHT("شب"),
    AUTO("خودکار"),
}

enum class ShowcaseWeather(val titleFa: String) {
    CLEAR("آفتابی"),
    RAIN("بارانی"),
}

enum class ShowcaseLod(val titleFa: String) {
    HIGH("نزدیک • HD کامل"),
    MEDIUM("متوسط • بهینه"),
    LOW("دور • سریع"),
}

enum class ShowcaseTileKind {
    GRASS,
    MUD_ROAD,
    SQUARE_STONE,
    RIVER,
    SHORE_MUD,
}

enum class ShowcasePropKind {
    HOUSE_THATCHED,
    HOUSE_STONE,
    HOUSE_BLACKSMITH,
    VILLAGE_WELL,
    WOODEN_CART,
    FENCE_H,
    FENCE_V,
    BANNER_POLE,
    TORCH_POST,
    TREE_OAK,
    TREE_PINE,
    TREE_OLIVE,
    TREE_STUMP,
    MOSSY_ROCK,
    WILDFLOWERS,
    CROP_PATCH,
}

enum class ShowcaseNpcRole(val titleFa: String, val speed: Float) {
    VILLAGER_WOMAN("روستایی زن", 0.72f),
    VILLAGER_MAN("روستایی مرد", 0.78f),
    CHILD("کودک", 1.35f),
    BLACKSMITH("آهنگر", 0.48f),
    SPEARMAN("نیزه‌دار گشت‌زن", 0.92f),
    ARCHER("کماندار دیده‌بان", 0.85f),
    SWORDSMAN("شمشیرزن نگهبان", 0.90f),
    KNIGHT("شوالیه زرهی", 0.88f),
    CAVALRY("سوارکار", 1.45f),
    GUARD_PATROL("سرباز میدان", 0.94f),
}

data class ShowcaseProp(
    val id: Int,
    val kind: ShowcasePropKind,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val variant: Int = 0,
    val castsSmoke: Boolean = false,
    val hasForge: Boolean = false,
    val hasWarmLight: Boolean = false,
)

data class ShowcaseNpc(
    val id: Int,
    val role: ShowcaseNpcRole,
    val x: Float,
    val y: Float,
    val dirX: Float = 0f,
    val dirY: Float = 1f,
    val waypoints: List<Pair<Float, Float>>,
    val targetIndex: Int = 0,
    val waitTimer: Float = 0f,
    val walkPhase: Float = 0f,
    val shieldVariant: Int = 0,
) {
    /**
     * Computes exact 8-directional sprite index (0..7) in screen space accounting for 360° camera rotation:
     * 0=S (front), 1=SW, 2=W, 3=NW, 4=N (back), 5=NE, 6=E, 7=SE.
     */
    fun screenDirection8(cameraRotationDeg: Float): Int {
        val worldAngle = atan2(dirY, dirX) * (180f / PI.toFloat())
        val rotated = worldAngle + cameraRotationDeg - 45f
        val norm = ((rotated % 360f) + 360f) % 360f
        // Map so angle moving toward bottom of screen (90° in screen space) = 0 (Front/S)
        val shifted = ((norm - 90f) + 360f) % 360f
        return ((shifted / 45f).roundToInt()) and 7
    }
}

data class ShowcaseRainDrop(
    var x: Float,
    var y: Float,
    var speed: Float,
    var length: Float,
)

data class ShowcaseSceneData(
    val gridSize: Int,
    val tiles: Array<Array<ShowcaseTileKind>>,
    val elev: Array<FloatArray>,
    val props: List<ShowcaseProp>,
    val initialNpcs: List<ShowcaseNpc>,
)

object VillageShowcaseFactory {
    const val GRID_SIZE = 16

    fun computeLod(zoom: Float): ShowcaseLod = when {
        zoom >= 1.18f -> ShowcaseLod.HIGH
        zoom >= 0.80f -> ShowcaseLod.MEDIUM
        else -> ShowcaseLod.LOW
    }

    fun buildScene(): ShowcaseSceneData {
        val size = GRID_SIZE
        val tiles = Array(size) { Array(size) { ShowcaseTileKind.GRASS } }
        val elev = Array(size + 1) { FloatArray(size + 1) }

        // Gentle rolling terrain elevation (riverbed stays flat at 0)
        for (vy in 0..size) {
            for (vx in 0..size) {
                val hillNW = ((16 - vx) * 0.045f + (16 - vy) * 0.04f).coerceAtLeast(0f)
                val mound = kotlin.math.sin(vx * 0.55) * kotlin.math.cos(vy * 0.5) * 0.22
                elev[vy][vx] = (hillNW * 0.55f + mound.toFloat()).coerceIn(0f, 1.35f)
            }
        }

        // Winding river flowing across the south-east corner with shoreline mud
        for (y in 0 until size) {
            for (x in 0 until size) {
                val riverCenter = 12.2f + kotlin.math.sin(y * 0.42f) * 1.15f - (y - 8) * 0.14f
                val dist = kotlin.math.abs(x - riverCenter)
                val southRiver = y >= 12 && x >= 5 && kotlin.math.abs(y - (12.6f + kotlin.math.sin(x * 0.48f) * 0.65f)) < 1.25f
                if (dist < 1.15f || southRiver) {
                    tiles[y][x] = ShowcaseTileKind.RIVER
                    elev[y][x] = 0f; elev[y][x + 1] = 0f; elev[y + 1][x] = 0f; elev[y + 1][x + 1] = 0f
                } else if (dist < 1.9f || (y >= 11 && x >= 4 && y <= 14 && tiles[y][x] != ShowcaseTileKind.RIVER)) {
                    if (y >= 11 || dist < 1.85f) {
                        tiles[y][x] = ShowcaseTileKind.SHORE_MUD
                    }
                }
            }
        }

        // Central Village Square cobblestone plaza around the well at (7, 7)
        for (y in 5..9) {
            for (x in 5..9) {
                if (tiles[y][x] != ShowcaseTileKind.RIVER) {
                    val d = hypot((x - 7).toFloat(), (y - 7).toFloat())
                    if (d <= 2.75f) tiles[y][x] = ShowcaseTileKind.SQUARE_STONE
                }
            }
        }

        // Muddy cart road curving from SW through the village square to NE
        for (t in 0..80) {
            val f = t / 80f
            val rx = (1.5f + f * 10.5f).roundToInt().coerceIn(0, size - 1)
            val ry = (10.5f - f * 8.2f + kotlin.math.sin(f * PI.toFloat() * 1.4f) * 1.1f).roundToInt().coerceIn(0, size - 1)
            if (tiles[ry][rx] == ShowcaseTileKind.GRASS || tiles[ry][rx] == ShowcaseTileKind.SHORE_MUD) {
                tiles[ry][rx] = ShowcaseTileKind.MUD_ROAD
            }
            val ry2 = (ry + 1).coerceIn(0, size - 1)
            if (tiles[ry2][rx] == ShowcaseTileKind.GRASS) tiles[ry2][rx] = ShowcaseTileKind.MUD_ROAD
        }
        // Branch road down to the riverside
        for (x in 7..11) {
            if (tiles[8][x] == ShowcaseTileKind.GRASS) tiles[8][x] = ShowcaseTileKind.MUD_ROAD
            if (tiles[9][x] == ShowcaseTileKind.GRASS) tiles[9][x] = ShowcaseTileKind.MUD_ROAD
        }

        var id = 1
        val props = mutableListOf<ShowcaseProp>()

        // 1) Central Village Well
        props.add(ShowcaseProp(id++, ShowcasePropKind.VILLAGE_WELL, 7.5f, 7.5f, 1.0f, hasWarmLight = false))

        // 2) Three original medieval houses framing the village square
        props.add(
            ShowcaseProp(
                id++, ShowcasePropKind.HOUSE_THATCHED, 4.6f, 5.4f, 1.08f,
                castsSmoke = true, hasWarmLight = true,
            )
        )
        props.add(
            ShowcaseProp(
                id++, ShowcasePropKind.HOUSE_STONE, 8.6f, 4.3f, 1.12f,
                castsSmoke = true, hasWarmLight = true,
            )
        )
        props.add(
            ShowcaseProp(
                id++, ShowcasePropKind.HOUSE_BLACKSMITH, 10.2f, 6.8f, 1.10f,
                castsSmoke = true, hasForge = true, hasWarmLight = true,
            )
        )

        // 3) Wooden cart, fences, animated crimson banners & warm village torch posts
        props.add(ShowcaseProp(id++, ShowcasePropKind.WOODEN_CART, 5.8f, 9.2f, 1.0f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.FENCE_H, 4.2f, 6.8f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.FENCE_H, 5.1f, 6.8f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.FENCE_V, 3.3f, 5.9f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.FENCE_H, 9.2f, 5.4f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.CROP_PATCH, 3.5f, 7.4f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.CROP_PATCH, 4.3f, 7.6f))

        props.add(ShowcaseProp(id++, ShowcasePropKind.BANNER_POLE, 6.2f, 5.8f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.BANNER_POLE, 9.3f, 7.8f))
        props.add(ShowcaseProp(id++, ShowcasePropKind.TORCH_POST, 6.4f, 7.1f, hasWarmLight = true))
        props.add(ShowcaseProp(id++, ShowcasePropKind.TORCH_POST, 8.7f, 6.4f, hasWarmLight = true))
        props.add(ShowcaseProp(id++, ShowcasePropKind.TORCH_POST, 7.1f, 9.1f, hasWarmLight = true))

        // 4) Dense multi-layered forest along north, west, and outer borders
        val forestCoords = listOf(
            Triple(1.3f, 1.4f, ShowcasePropKind.TREE_PINE),
            Triple(2.4f, 1.2f, ShowcasePropKind.TREE_OAK),
            Triple(3.6f, 1.5f, ShowcasePropKind.TREE_PINE),
            Triple(4.8f, 1.3f, ShowcasePropKind.TREE_OLIVE),
            Triple(6.0f, 1.2f, ShowcasePropKind.TREE_OAK),
            Triple(7.4f, 1.4f, ShowcasePropKind.TREE_PINE),
            Triple(8.8f, 1.6f, ShowcasePropKind.TREE_OAK),
            Triple(10.2f, 1.4f, ShowcasePropKind.TREE_OLIVE),
            Triple(1.2f, 2.8f, ShowcasePropKind.TREE_OAK),
            Triple(2.5f, 2.7f, ShowcasePropKind.TREE_PINE),
            Triple(3.8f, 2.8f, ShowcasePropKind.TREE_OAK),
            Triple(5.4f, 2.6f, ShowcasePropKind.TREE_OLIVE),
            Triple(6.9f, 2.5f, ShowcasePropKind.TREE_OAK),
            Triple(9.8f, 2.7f, ShowcasePropKind.TREE_PINE),
            Triple(1.3f, 4.3f, ShowcasePropKind.TREE_PINE),
            Triple(2.3f, 4.6f, ShowcasePropKind.TREE_OAK),
            Triple(1.2f, 6.1f, ShowcasePropKind.TREE_OLIVE),
            Triple(2.1f, 6.8f, ShowcasePropKind.TREE_PINE),
            Triple(1.4f, 8.4f, ShowcasePropKind.TREE_OAK),
            Triple(2.2f, 9.2f, ShowcasePropKind.TREE_OLIVE),
            Triple(1.5f, 11.4f, ShowcasePropKind.TREE_PINE),
            Triple(2.8f, 12.1f, ShowcasePropKind.TREE_OAK),
            Triple(14.3f, 2.2f, ShowcasePropKind.TREE_OAK),
            Triple(14.6f, 4.1f, ShowcasePropKind.TREE_PINE),
            Triple(14.5f, 6.4f, ShowcasePropKind.TREE_OLIVE),
            Triple(14.2f, 8.8f, ShowcasePropKind.TREE_OAK),
            Triple(14.6f, 10.6f, ShowcasePropKind.TREE_PINE),
            Triple(13.8f, 13.6f, ShowcasePropKind.TREE_OLIVE),
        )
        forestCoords.forEachIndexed { idx, (fx, fy, kind) ->
            props.add(ShowcaseProp(id++, kind, fx, fy, scale = 0.94f + (idx % 3) * 0.12f, variant = idx % 3))
        }

        // 5) Tree stumps, mossy boulders & meadow wildflower clusters
        listOf(3.1f to 3.7f, 6.2f to 3.2f, 10.8f to 4.1f, 3.3f to 9.9f).forEachIndexed { i, (sx, sy) ->
            props.add(ShowcaseProp(id++, ShowcasePropKind.TREE_STUMP, sx, sy, variant = i))
        }
        listOf(2.8f to 5.4f, 11.2f to 9.5f, 11.6f to 5.6f, 4.6f to 11.1f, 13.3f to 7.1f, 8.3f to 11.3f).forEachIndexed { i, (rx, ry) ->
            props.add(ShowcaseProp(id++, ShowcasePropKind.MOSSY_ROCK, rx, ry, scale = 0.88f + (i % 2) * 0.25f, variant = i))
        }
        listOf(
            3.2f to 8.4f, 5.2f to 4.1f, 6.7f to 4.6f, 9.5f to 9.2f,
            10.4f to 8.6f, 7.6f to 10.6f, 4.0f to 10.2f, 9.8f to 3.5f,
        ).forEachIndexed { i, (wx, wy) ->
            props.add(ShowcaseProp(id++, ShowcasePropKind.WILDFLOWERS, wx, wy, variant = i))
        }

        // 6) Exactly 10 lively NPCs with daily routines & disciplined patrol paths
        val npcs = listOf(
            // 1. Villager woman fetching water from the well to thatched cottage
            ShowcaseNpc(1, ShowcaseNpcRole.VILLAGER_WOMAN, 6.8f, 7.2f, waypoints = listOf(6.8f to 7.2f, 5.3f to 6.4f, 6.5f to 8.2f)),
            // 2. Villager man tending cart & crops
            ShowcaseNpc(2, ShowcaseNpcRole.VILLAGER_MAN, 5.4f, 8.6f, waypoints = listOf(5.4f to 8.6f, 4.0f to 7.8f, 6.9f to 8.8f)),
            // 3. Child joyfully running around the village square
            ShowcaseNpc(3, ShowcaseNpcRole.CHILD, 7.9f, 8.3f, waypoints = listOf(8.2f to 8.2f, 6.7f to 8.6f, 6.4f to 6.8f, 8.3f to 6.8f)),
            // 4. Blacksmith working between forge and yard
            ShowcaseNpc(4, ShowcaseNpcRole.BLACKSMITH, 9.5f, 7.1f, waypoints = listOf(9.7f to 7.0f, 9.2f to 7.4f, 9.6f to 6.6f)),
            // 5. Patrol spearman guarding the stone house approach
            ShowcaseNpc(5, ShowcaseNpcRole.SPEARMAN, 7.6f, 5.7f, waypoints = listOf(7.2f to 5.7f, 9.2f to 5.9f), shieldVariant = 0),
            // 6. Watchful archer overlooking the forest edge
            ShowcaseNpc(6, ShowcaseNpcRole.ARCHER, 4.9f, 3.8f, waypoints = listOf(4.9f to 3.8f, 6.5f to 3.9f)),
            // 7. Armored swordsman patrolling the well plaza
            ShowcaseNpc(7, ShowcaseNpcRole.SWORDSMAN, 8.4f, 8.4f, waypoints = listOf(8.4f to 8.4f, 8.6f to 6.2f, 6.5f to 6.1f, 6.3f to 8.4f), shieldVariant = 1),
            // 8. Crimson-caped knight marching ceremonially by the manor
            ShowcaseNpc(8, ShowcaseNpcRole.KNIGHT, 7.8f, 6.2f, waypoints = listOf(7.8f to 6.2f, 7.8f to 9.3f), shieldVariant = 2),
            // 9. Mounted cavalry rider patrolling the muddy road
            ShowcaseNpc(9, ShowcaseNpcRole.CAVALRY, 3.2f, 9.6f, waypoints = listOf(3.2f to 9.6f, 6.4f to 7.8f, 9.7f to 4.9f, 6.4f to 7.8f)),
            // 10. Village square guard facing the river crossing
            ShowcaseNpc(10, ShowcaseNpcRole.GUARD_PATROL, 9.8f, 8.8f, waypoints = listOf(9.8f to 8.8f, 7.4f to 9.4f, 9.8f to 8.8f), shieldVariant = 3),
        )

        return ShowcaseSceneData(
            gridSize = size,
            tiles = tiles,
            elev = elev,
            props = props,
            initialNpcs = npcs,
        )
    }

    /** Advances all 10 NPCs smoothly along their daily routines and patrol routes. */
    fun stepNpcs(npcs: List<ShowcaseNpc>, dt: Float): List<ShowcaseNpc> {
        return npcs.map { npc ->
            val phaseStep = dt * (if (npc.waitTimer > 0f) 1.8f else npc.role.speed * 6.5f)
            if (npc.waitTimer > 0f) {
                return@map npc.copy(waitTimer = (npc.waitTimer - dt).coerceAtLeast(0f), walkPhase = npc.walkPhase + phaseStep)
            }
            val target = npc.waypoints.getOrNull(npc.targetIndex) ?: return@map npc
            val dx = target.first - npc.x
            val dy = target.second - npc.y
            val dist = hypot(dx, dy)
            if (dist < 0.08f) {
                val nextIdx = (npc.targetIndex + 1) % npc.waypoints.size.coerceAtLeast(1)
                npc.copy(
                    x = target.first,
                    y = target.second,
                    targetIndex = nextIdx,
                    waitTimer = when (npc.role) {
                        ShowcaseNpcRole.CHILD -> 0.15f
                        ShowcaseNpcRole.BLACKSMITH -> 2.2f
                        ShowcaseNpcRole.CAVALRY -> 0.6f
                        else -> 1.1f
                    },
                    walkPhase = npc.walkPhase + phaseStep,
                )
            } else {
                val step = npc.role.speed * dt
                val nx = dx / dist
                val ny = dy / dist
                npc.copy(
                    x = npc.x + nx * step,
                    y = npc.y + ny * step,
                    dirX = nx,
                    dirY = ny,
                    walkPhase = npc.walkPhase + phaseStep,
                )
            }
        }
    }
}
