package com.example.kingdom.ui.showcase

import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.CRIMSON_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.CRIMSON_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.CRIMSON_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.EARTH_DRY
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.FORGE_CORE
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.FORGE_ORANGE
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.GOLD_TRIM
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.LINEN_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.LINEN_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.LINEN_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.MOSS_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.MOSS_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.MUD_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.MUD_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.MUD_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OLIVE_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OLIVE_DEEP
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OLIVE_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OLIVE_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OLIVE_SUN
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.OUTLINE
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.PixelBuffer
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SKIN_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SKIN_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SKIN_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SLATE_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SLATE_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.SLATE_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STEEL_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STEEL_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STEEL_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STEEL_SPEC
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STONE_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STONE_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STONE_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.STONE_SUN
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.THATCH_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.THATCH_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.THATCH_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.THATCH_SUN
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.WINDOW_WARM
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.WOOD_DARK
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.WOOD_LIGHT
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.WOOD_MID
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.WOOD_WEATHERED
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.dither
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.drawFlippedCopy
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.hash
import com.example.kingdom.ui.showcase.HdPixelArtPrimitives.shade
import kotlin.math.abs

/**
 * Cached procedural HD pixel-art sprite atlas for the Village Square Showcase scene.
 *
 * - Architecture, trees, props, and details are synthesized at fine pixel density with
 *   Bayer ordered dithering, limestone masonry, thatched roofs, moss, and soft AO.
 * - NPCs have 8 smooth directional facings (5 canonical angles 0=S,1=SW,2=W,3=NW,4=N
 *   plus horizontally mirrored 5=NE,6=E,7=SE) and 4 walk animation frames.
 */
internal class ShowcaseSpriteAtlas {
    private val propCache = HashMap<Long, ImageBitmap>()
    private val npcCache = HashMap<Long, ImageBitmap>()
    private val npcRawBaseCache = HashMap<Long, android.graphics.Bitmap>()

    fun getProp(kind: ShowcasePropKind, variant: Int = 0): ImageBitmap {
        val key = (kind.ordinal.toLong() shl 16) or (variant.toLong() and 0xFFFFL)
        return propCache.getOrPut(key) {
            buildProp(kind, variant).asImageBitmap()
        }
    }

    /**
     * dir8: 0=S (front), 1=SW, 2=W, 3=NW, 4=N (back), 5=NE, 6=E, 7=SE.
     * frame: 0..3 walk cycle frame.
     */
    fun getNpc(role: ShowcaseNpcRole, dir8: Int, frame: Int, shieldVariant: Int = 0): ImageBitmap {
        val d = dir8 and 7
        val f = frame and 3
        val sv = shieldVariant and 3
        val key = (role.ordinal.toLong() shl 20) or (d.toLong() shl 12) or (f.toLong() shl 4) or sv.toLong()
        return npcCache.getOrPut(key) {
            val mirrored = d in 5..7
            val baseDir = when (d) {
                7 -> 1 // SE mirrors SW
                6 -> 2 // E mirrors W
                5 -> 3 // NE mirrors NW
                else -> d
            }
            val rawKey = (role.ordinal.toLong() shl 20) or (baseDir.toLong() shl 12) or (f.toLong() shl 4) or sv.toLong()
            val baseBmp = npcRawBaseCache.getOrPut(rawKey) {
                buildNpcBitmap(role, baseDir, f, sv)
            }
            val out = if (mirrored) drawFlippedCopy(baseBmp) else baseBmp
            out.asImageBitmap()
        }
    }

    // -------------------------------------------------------------------------
    // ARCHITECTURE, PROPS & NATURE
    // -------------------------------------------------------------------------

    private fun buildProp(kind: ShowcasePropKind, variant: Int): android.graphics.Bitmap = when (kind) {
        ShowcasePropKind.HOUSE_THATCHED -> buildThatchedHouse()
        ShowcasePropKind.HOUSE_STONE -> buildStoneHouse()
        ShowcasePropKind.HOUSE_BLACKSMITH -> buildBlacksmithWorkshop()
        ShowcasePropKind.VILLAGE_WELL -> buildVillageWell()
        ShowcasePropKind.WOODEN_CART -> buildWoodenCart()
        ShowcasePropKind.FENCE_H -> buildFenceHorizontal()
        ShowcasePropKind.FENCE_V -> buildFenceVertical()
        ShowcasePropKind.BANNER_POLE -> buildBannerPole()
        ShowcasePropKind.TORCH_POST -> buildTorchPost()
        ShowcasePropKind.TREE_OAK -> buildOakTree(variant)
        ShowcasePropKind.TREE_PINE -> buildPineTree(variant)
        ShowcasePropKind.TREE_OLIVE -> buildOliveTree(variant)
        ShowcasePropKind.TREE_STUMP -> buildTreeStump(variant)
        ShowcasePropKind.MOSSY_ROCK -> buildMossyRock(variant)
        ShowcasePropKind.WILDFLOWERS -> buildWildflowers(variant)
        ShowcasePropKind.CROP_PATCH -> buildCropPatch(variant)
    }

    private fun buildThatchedHouse(): android.graphics.Bitmap {
        val pb = PixelBuffer(84, 78)
        pb.aoShadow(42f, 66f, 34f, 9f, 120)

        // Left sunlit wall (half-timber plaster + stone plinth)
        pb.halfTimberWallQuad(12, 36, 42, 50, 22, LINEN_LIGHT, LINEN_MID, seed = 11)
        // Right shaded wall
        pb.halfTimberWallQuad(42, 50, 72, 36, 22, LINEN_MID, LINEN_DARK, seed = 12)

        // Stone plinth bevel shadow
        for (i in 0..30) {
            pb.set(12 + i, 57 + (i * 14) / 30, OUTLINE)
            pb.set(42 + i, 71 - (i * 14) / 30, OUTLINE)
        }

        // Arched oak front door on left-center wall
        pb.rect(24, 46, 8, 12, WOOD_DARK)
        pb.rect(25, 47, 6, 11, WOOD_MID)
        pb.line(25, 46, 30, 46, WOOD_DARK)
        pb.set(27, 48, WOOD_LIGHT)
        pb.set(29, 52, GOLD_TRIM) // iron latch
        // Warm recessed window on right wall
        pb.rect(52, 49, 7, 7, WOOD_DARK)
        pb.rect(53, 50, 5, 5, WINDOW_WARM)
        pb.line(55, 50, 55, 54, WOOD_DARK)
        pb.line(53, 52, 57, 52, WOOD_DARK)
        pb.set(53, 50, FORGE_CORE)
        // Small side shutter window
        pb.rect(16, 42, 5, 5, WOOD_DARK)
        pb.rect(17, 43, 3, 3, WINDOW_WARM)
        pb.set(17, 43, FORGE_CORE)

        // Gable timber triangle filling
        for (y in 20..36) {
            val t = (y - 20) / 16f
            val xL = (42 - t * 14).toInt()
            val xR = (42 + t * 14).toInt()
            for (x in xL..xR) {
                pb.set(x, y, if (x == 42 || y == 36) WOOD_DARK else dither(x, y, t, LINEN_LIGHT, LINEN_MID))
            }
        }

        // Lush layered thatched roof (warm sunlit left slope, shaded right slope)
        pb.thatchRoofSlope(9, 43, 30, 14, eaveDrop = 13, sunlit = true, seed = 21)
        pb.thatchRoofSlope(41, 75, 14, 30, eaveDrop = 13, sunlit = false, seed = 22)
        // Thick overhanging roof ridge cap
        for (i in 0..18) {
            val rx = 31 + i
            val ry = 13 + abs(i - 9) / 2
            pb.rect(rx, ry, 2, 3, if (i < 9) THATCH_SUN else THATCH_MID)
            pb.set(rx, ry, THATCH_LIGHT)
        }
        // Subtle thatched eaves drip
        for (x in 10..42 step 3) {
            pb.set(x, 42 + (x - 10) / 5, THATCH_DARK)
        }

        // Fieldstone chimney on left-back roof
        pb.stoneWallQuad(24, 9, 32, 11, 14, STONE_DARK, STONE_LIGHT, mossy = true, seed = 31)
        pb.rect(23, 8, 10, 2, STONE_SUN)
        pb.rect(25, 8, 6, 1, OUTLINE)

        // Wood pile & barrel next to door
        pb.rect(36, 56, 5, 6, WOOD_MID)
        pb.line(36, 57, 40, 57, STEEL_DARK)
        pb.line(36, 60, 40, 60, STEEL_DARK)
        pb.set(37, 56, WOOD_LIGHT)

        pb.addSoftOutline(OUTLINE, 175)
        return pb.toBitmap()
    }

    private fun buildStoneHouse(): android.graphics.Bitmap {
        val pb = PixelBuffer(86, 84)
        pb.aoShadow(43f, 70f, 36f, 10f, 130)

        // Weathered limestone ashlar walls (two-story manor house feel)
        pb.stoneWallQuad(12, 33, 43, 48, 29, STONE_MID, STONE_SUN, mossy = true, seed = 41)
        pb.stoneWallQuad(43, 48, 74, 33, 29, STONE_DARK, STONE_MID, mossy = true, seed = 42)

        // Corner quoins
        for (y in 34..72 step 5) {
            pb.rect(41, y, 4, 3, if ((y / 5) and 1 == 0) STONE_SUN else STONE_LIGHT)
        }

        // Heavy arched timber door with iron studs
        pb.rect(24, 52, 9, 14, STONE_DARK)
        pb.rect(25, 54, 7, 12, WOOD_DARK)
        pb.rect(26, 55, 5, 11, WOOD_MID)
        pb.set(27, 58, STEEL_LIGHT)
        pb.set(29, 58, STEEL_LIGHT)
        pb.set(29, 61, GOLD_TRIM)
        // Upper mullioned warm windows
        pb.rect(18, 40, 6, 7, STONE_DARK)
        pb.rect(19, 41, 4, 5, WINDOW_WARM)
        pb.line(21, 41, 21, 45, STONE_DARK)
        pb.set(19, 41, FORGE_CORE)

        pb.rect(53, 48, 7, 7, STONE_DARK)
        pb.rect(54, 49, 5, 5, WINDOW_WARM)
        pb.line(56, 49, 56, 53, STONE_DARK)
        pb.line(54, 51, 58, 51, STONE_DARK)

        pb.rect(64, 42, 6, 6, STONE_DARK)
        pb.rect(65, 43, 4, 4, WINDOW_WARM)

        // Crimson heraldic hanging banner on stone facade
        pb.rect(35, 44, 5, 12, CRIMSON_MID)
        pb.rect(35, 44, 5, 1, GOLD_TRIM)
        pb.line(37, 47, 37, 52, GOLD_TRIM)
        pb.line(36, 49, 38, 49, GOLD_TRIM)
        pb.set(35, 56, CRIMSON_DARK)
        pb.set(39, 56, CRIMSON_DARK)
        pb.set(37, 55, STONE_DARK)

        // Steep slate stone shingle roof
        for (col in 0..33) {
            val pxL = 10 + col
            val t = col / 33f
            val topY = (30 - t * 18).toInt()
            for (r in 0..14) {
                val py = topY + r
                val shingle = ((col / 3 + r / 3) and 1) == 0
                val moss = hash(pxL, py, 50) % 14 == 0
                val c = when {
                    r == 0 -> SLATE_LIGHT
                    r >= 13 -> SLATE_DARK
                    moss -> MOSS_MID
                    shingle -> dither(pxL, py, r / 14f, SLATE_LIGHT, SLATE_MID)
                    else -> SLATE_MID
                }
                pb.set(pxL, py, c)
            }
        }
        for (col in 0..33) {
            val pxR = 43 + col
            val t = col / 33f
            val topY = (12 + t * 18).toInt()
            for (r in 0..14) {
                val py = topY + r
                val shingle = ((col / 3 + r / 3) and 1) == 0
                val moss = hash(pxR, py, 51) % 16 == 0
                val c = when {
                    r == 0 -> SLATE_MID
                    r >= 13 -> OUTLINE
                    moss -> MOSS_MID
                    shingle -> SLATE_MID
                    else -> SLATE_DARK
                }
                pb.set(pxR, py, c)
            }
        }
        // Ridge beam tiles
        pb.line(10, 30, 43, 12, STONE_SUN)
        pb.line(43, 12, 76, 30, STONE_LIGHT)
        pb.rect(40, 10, 6, 4, STONE_LIGHT)

        // Tall limestone chimney
        pb.stoneWallQuad(56, 7, 65, 9, 17, STONE_DARK, STONE_LIGHT, mossy = true, seed = 52)
        pb.rect(55, 6, 11, 2, STONE_SUN)
        pb.rect(57, 6, 7, 1, OUTLINE)

        // Climbing ivy accents along left corner
        for (i in 0..18) {
            val ix = 13 + (i % 4)
            val iy = 54 - i
            if (hash(ix, iy, 60) % 2 == 0) pb.set(ix, iy, if (i % 3 == 0) MOSS_LIGHT else OLIVE_MID)
        }

        pb.addSoftOutline(OUTLINE, 180)
        return pb.toBitmap()
    }

    private fun buildBlacksmithWorkshop(): android.graphics.Bitmap {
        val pb = PixelBuffer(86, 78)
        pb.aoShadow(43f, 66f, 36f, 10f, 125)

        // Left stone forge furnace wall
        pb.stoneWallQuad(12, 34, 42, 49, 22, STONE_DARK, STONE_LIGHT, mossy = false, seed = 71)
        // Right open timber awning workshop wall
        pb.halfTimberWallQuad(42, 49, 73, 35, 21, WOOD_WEATHERED, WOOD_DARK, seed = 72)

        // Glowing arched forge hearth opening on left wall
        pb.rect(20, 45, 13, 14, OUTLINE)
        pb.rect(21, 46, 11, 13, Color.rgb(65, 26, 14))
        pb.ellipse(26.5f, 54f, 4.5f, 4.2f, FORGE_ORANGE, CRIMSON_DARK)
        pb.ellipse(26.5f, 55f, 2.8f, 2.6f, FORGE_CORE, FORGE_ORANGE)
        // Stone hearth lip catching orange glow
        pb.rect(19, 59, 15, 2, shade(STONE_LIGHT, 1.05f))
        pb.line(21, 59, 31, 59, FORGE_ORANGE)

        // Heavy timber porch posts & open anvil area on right
        pb.rect(50, 48, 3, 17, WOOD_DARK)
        pb.rect(63, 42, 3, 16, WOOD_DARK)
        pb.rect(48, 59, 18, 6, MUD_DARK)
        // Anvil silhouette on oak stump
        pb.rect(56, 56, 4, 5, WOOD_MID)
        pb.rect(54, 53, 8, 3, STEEL_MID)
        pb.line(53, 53, 62, 53, STEEL_SPEC)
        pb.set(62, 54, STEEL_LIGHT)
        // Stacked firewood & iron weapon rack
        pb.rect(44, 57, 4, 6, WOOD_DARK)
        pb.line(45, 58, 45, 62, STEEL_LIGHT)
        pb.line(47, 57, 47, 62, STEEL_MID)
        // Water quenching barrel
        pb.rect(36, 56, 6, 7, WOOD_MID)
        pb.rect(37, 56, 4, 2, SLATE_LIGHT)
        pb.line(36, 58, 41, 58, STEEL_DARK)
        pb.line(36, 61, 41, 61, STEEL_DARK)

        // Sloped dark weathered timber & stone tile roof
        pb.thatchRoofSlope(10, 43, 28, 15, eaveDrop = 11, sunlit = false, seed = 78)
        for (col in 0..33) {
            val px = 42 + col
            val topY = (15 + (col / 33f) * 14).toInt()
            for (r in 0..12) {
                val py = topY + r
                val c = when {
                    r == 0 -> SLATE_LIGHT
                    r >= 11 -> OUTLINE
                    (col / 3 + r / 3) % 2 == 0 -> SLATE_MID
                    else -> SLATE_DARK
                }
                pb.set(px, py, c)
            }
        }
        // Soot-darkened stone chimney stack
        pb.stoneWallQuad(19, 6, 30, 8, 22, STONE_DARK, STONE_MID, mossy = false, seed = 79)
        pb.rect(18, 5, 13, 2, STONE_LIGHT)
        pb.rect(20, 5, 9, 1, OUTLINE)

        // Hanging forged horseshoe signboard
        pb.line(68, 41, 74, 41, STEEL_DARK)
        pb.rect(70, 42, 4, 5, WOOD_MID)
        pb.set(71, 44, STEEL_SPEC)
        pb.set(72, 44, STEEL_SPEC)

        pb.addSoftOutline(OUTLINE, 180)
        return pb.toBitmap()
    }

    private fun buildVillageWell(): android.graphics.Bitmap {
        val pb = PixelBuffer(42, 44)
        pb.aoShadow(21f, 35f, 15f, 5.5f, 115)

        // Stone base ring
        pb.ellipse(21f, 32f, 12.5f, 5.5f, STONE_DARK)
        pb.rect(9, 25, 24, 8, STONE_MID)
        for (py in 25..32) {
            for (px in 9..32) {
                val dx = (px - 21) / 12f
                if (abs(dx) <= 1f) {
                    val mortar = (py % 3 == 0) || (((px + (py / 3) * 3) % 5) == 0)
                    val moss = py >= 30 && hash(px, py, 81) % 4 == 0
                    val lit = if (px < 21) STONE_LIGHT else STONE_DARK
                    val c = when {
                        moss -> MOSS_MID
                        mortar -> STONE_DARK
                        else -> dither(px, py, (px - 9) / 23f, lit, STONE_DARK)
                    }
                    pb.set(px, py, c)
                }
            }
        }
        // Well rim & dark deep water inside
        pb.ellipse(21f, 25f, 12.5f, 5f, STONE_LIGHT, STONE_MID)
        pb.ellipse(21f, 25f, 8.8f, 3.2f, Color.rgb(20, 42, 54), Color.rgb(10, 22, 30))
        pb.line(16, 25, 23, 24, Color.rgb(72, 122, 140))

        // Timber A-frame posts
        pb.rect(11, 10, 3, 16, WOOD_DARK)
        pb.rect(12, 10, 1, 15, WOOD_LIGHT)
        pb.rect(28, 10, 3, 16, WOOD_DARK)
        pb.rect(29, 10, 1, 15, WOOD_MID)

        // Winch axle, rope & dangling wooden bucket
        pb.line(12, 15, 31, 15, WOOD_MID)
        pb.rect(31, 14, 2, 4, STEEL_DARK)
        pb.line(21, 15, 21, 24, LINEN_DARK)
        pb.rect(19, 22, 5, 4, WOOD_MID)
        pb.line(19, 23, 23, 23, STEEL_DARK)

        // Pitched weathered wood shingle canopy roof
        for (r in 0..10) {
            val halfW = 3 + (r * 13) / 10
            val y = 4 + r
            for (x in (21 - halfW)..(21 + halfW)) {
                val leftSide = x < 21
                val isRidge = x in 20..22 && r < 2
                val c = when {
                    isRidge -> THATCH_SUN
                    r == 10 -> OUTLINE
                    leftSide -> dither(x, y, r / 10f, WOOD_LIGHT, WOOD_MID)
                    else -> dither(x, y, r / 10f, WOOD_MID, WOOD_DARK)
                }
                pb.set(x, y, c)
            }
        }
        // Subtle moss patch on roof
        pb.set(16, 11, MOSS_MID); pb.set(17, 11, MOSS_LIGHT); pb.set(25, 10, MOSS_MID)
        pb.addSoftOutline(OUTLINE, 175)
        return pb.toBitmap()
    }

    private fun buildWoodenCart(): android.graphics.Bitmap {
        val pb = PixelBuffer(42, 30)
        pb.aoShadow(21f, 23f, 15f, 4.5f, 105)
        // Shaft handles forward
        pb.line(4, 18, 12, 16, WOOD_MID)
        pb.line(6, 21, 14, 19, WOOD_DARK)
        // Cart bed
        pb.rect(12, 12, 22, 8, WOOD_MID)
        pb.rect(12, 12, 22, 2, WOOD_LIGHT)
        for (x in 13..33 step 4) pb.line(x, 12, x, 19, WOOD_DARK)
        // Loaded grain sacks & timber logs
        pb.ellipse(19f, 10f, 5.5f, 3.8f, LINEN_MID, LINEN_DARK)
        pb.ellipse(26f, 11f, 5f, 3.2f, LINEN_LIGHT, LINEN_MID)
        pb.rect(28, 7, 6, 4, WOOD_MID)
        pb.ellipse(34f, 9f, 1.5f, 2f, EARTH_DRY)
        // Spoked wooden wheels
        for (cx in intArrayOf(17, 29)) {
            pb.ellipse(cx.toFloat(), 20.5f, 4.2f, 4.2f, WOOD_DARK)
            pb.ellipse(cx.toFloat(), 20.5f, 2.9f, 2.9f, Color.rgb(34, 25, 18))
            pb.line(cx - 3, 20, cx + 3, 20, WOOD_MID)
            pb.line(cx, 17, cx, 23, WOOD_MID)
            pb.set(cx, 20, STEEL_MID)
        }
        pb.addSoftOutline(OUTLINE, 165)
        return pb.toBitmap()
    }

    private fun buildFenceHorizontal(): android.graphics.Bitmap {
        val pb = PixelBuffer(30, 18)
        pb.aoShadow(15f, 14f, 12f, 2.5f, 75)
        pb.rect(3, 5, 3, 11, WOOD_DARK)
        pb.rect(14, 5, 3, 11, WOOD_DARK)
        pb.rect(25, 5, 3, 11, WOOD_DARK)
        pb.rect(2, 7, 27, 2, WOOD_LIGHT)
        pb.rect(2, 11, 27, 2, WOOD_MID)
        pb.addSoftOutline(OUTLINE, 140)
        return pb.toBitmap()
    }

    private fun buildFenceVertical(): android.graphics.Bitmap {
        val pb = PixelBuffer(20, 24)
        pb.aoShadow(10f, 19f, 6f, 3f, 75)
        pb.rect(4, 6, 3, 12, WOOD_DARK)
        pb.rect(13, 10, 3, 12, WOOD_DARK)
        pb.line(4, 8, 15, 13, WOOD_LIGHT)
        pb.line(4, 12, 15, 17, WOOD_MID)
        pb.addSoftOutline(OUTLINE, 140)
        return pb.toBitmap()
    }

    private fun buildBannerPole(): android.graphics.Bitmap {
        // Pole only — fluttering crimson cloth is animated dynamically in ShowcaseCanvas!
        val pb = PixelBuffer(14, 40)
        pb.aoShadow(7f, 36f, 4f, 2f, 95)
        pb.rect(6, 5, 2, 32, WOOD_DARK)
        pb.line(6, 6, 6, 35, WOOD_LIGHT)
        pb.rect(5, 3, 4, 3, GOLD_TRIM)
        pb.set(7, 2, GOLD_TRIM)
        pb.addSoftOutline(OUTLINE, 160)
        return pb.toBitmap()
    }

    private fun buildTorchPost(): android.graphics.Bitmap {
        val pb = PixelBuffer(16, 32)
        pb.aoShadow(8f, 28f, 4.5f, 2f, 95)
        pb.rect(7, 10, 2, 19, WOOD_DARK)
        pb.line(7, 11, 7, 27, WOOD_MID)
        // Wrought-iron brazier cup
        pb.rect(5, 8, 6, 3, STEEL_DARK)
        pb.line(5, 8, 10, 8, STEEL_MID)
        pb.rect(6, 6, 4, 2, FORGE_ORANGE)
        pb.set(7, 5, FORGE_CORE)
        pb.addSoftOutline(OUTLINE, 155)
        return pb.toBitmap()
    }

    private fun buildOakTree(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(56, 66)
        val seed = 100 + variant * 17
        pb.aoShadow(28f, 56f, 19f, 6.5f, 120)

        // Gnarled oak trunk & roots
        pb.rect(24, 36, 8, 22, WOOD_DARK)
        pb.rect(25, 36, 3, 21, WOOD_MID)
        pb.line(23, 55, 20, 58, WOOD_DARK)
        pb.line(32, 55, 35, 58, WOOD_DARK)

        // Multi-layered sunlit olive & moss foliage canopy clusters
        val blobs = arrayOf(
            Triple(28f, 28f, 16f),
            Triple(18f, 31f, 12f),
            Triple(38f, 32f, 11.5f),
            Triple(23f, 20f, 12f),
            Triple(33f, 21f, 11f),
            Triple(28f, 14f, 9.5f),
        )
        // Pass 1: deep shadow under-canopy
        blobs.forEach { (cx, cy, r) ->
            pb.ellipse(cx + 1.5f, cy + 3f, r, r * 0.85f, OLIVE_DARK, OLIVE_DEEP)
        }
        // Pass 2: rich mid olive clusters
        blobs.forEach { (cx, cy, r) ->
            pb.ellipse(cx, cy, r * 0.96f, r * 0.80f, OLIVE_MID, OLIVE_DEEP)
        }
        // Pass 3: golden-hour top-left leaf highlights
        blobs.forEachIndexed { idx, (cx, cy, r) ->
            val hlX = cx - r * 0.25f
            val hlY = cy - r * 0.28f
            val c = if (idx >= 3) OLIVE_SUN else OLIVE_LIGHT
            pb.ellipse(hlX, hlY, r * 0.56f, r * 0.45f, c, OLIVE_MID)
        }
        // Crisp leaf pixel breakup
        for (y in 4..44) {
            for (x in 5..50) {
                val idx = y * pb.width + x
                if (Color.alpha(pb.pixels[idx]) > 200) {
                    val h = hash(x, y, seed)
                    if (h % 9 == 0) pb.set(x, y, OLIVE_DARK)
                    else if (h % 13 == 0 && y < 28 && x < 34) pb.set(x, y, OLIVE_SUN)
                }
            }
        }
        pb.addSoftOutline(OUTLINE, 150)
        return pb.toBitmap()
    }

    private fun buildPineTree(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(48, 68)
        val seed = 200 + variant * 23
        pb.aoShadow(24f, 60f, 14f, 5f, 115)
        pb.rect(22, 46, 5, 16, WOOD_DARK)
        pb.line(23, 46, 23, 61, WOOD_MID)

        // Stacked conical evergreen boughs
        val tiers = listOf(
            Triple(49, 20, 14),
            Triple(40, 17, 13),
            Triple(31, 14, 12),
            Triple(22, 11, 11),
            Triple(14, 8, 10),
        )
        tiers.forEach { (baseY, halfW, h) ->
            for (row in 0..h) {
                val t = row.toFloat() / h
                val curW = (halfW * t).toInt().coerceAtLeast(1)
                val y = baseY - h + row
                for (x in (24 - curW)..(24 + curW)) {
                    val leftLit = x < 24
                    val jagged = (row == h && hash(x, y, seed) % 3 == 0)
                    if (jagged) continue
                    val col = when {
                        leftLit && row < h / 2 -> OLIVE_LIGHT
                        leftLit -> dither(x, y, t, OLIVE_MID, OLIVE_DEEP)
                        row > h - 3 -> OLIVE_DARK
                        else -> dither(x, y, t, OLIVE_DEEP, OLIVE_DARK)
                    }
                    pb.set(x, y, col)
                }
            }
        }
        pb.addSoftOutline(OUTLINE, 150)
        return pb.toBitmap()
    }

    private fun buildOliveTree(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(50, 58)
        val seed = 300 + variant * 13
        pb.aoShadow(25f, 49f, 16f, 5.5f, 105)
        // Twisted pale olive trunk
        pb.line(25, 50, 23, 35, WOOD_WEATHERED)
        pb.line(26, 50, 24, 34, WOOD_DARK)
        pb.line(24, 37, 18, 29, WOOD_WEATHERED)
        pb.line(24, 36, 31, 28, WOOD_WEATHERED)
        // Airy silver-olive crown
        val clusters = listOf(
            Triple(25f, 22f, 12f),
            Triple(16f, 25f, 9f),
            Triple(34f, 24f, 9.5f),
            Triple(22f, 15f, 8.5f),
            Triple(30f, 16f, 8f),
        )
        clusters.forEach { (cx, cy, r) ->
            pb.ellipse(cx + 1f, cy + 2f, r, r * 0.72f, Color.rgb(66, 78, 52), OLIVE_DEEP)
        }
        clusters.forEach { (cx, cy, r) ->
            pb.ellipse(cx, cy, r * 0.92f, r * 0.68f, Color.rgb(108, 120, 82), Color.rgb(78, 90, 58))
        }
        clusters.forEach { (cx, cy, r) ->
            pb.ellipse(cx - 2f, cy - 2f, r * 0.52f, r * 0.36f, Color.rgb(144, 156, 112), Color.rgb(108, 120, 82))
        }
        for (y in 8..34) for (x in 7..43) {
            if (Color.alpha(pb.pixels[y * pb.width + x]) > 200 && hash(x, y, seed) % 7 == 0) {
                pb.set(x, y, OLIVE_DEEP)
            }
        }
        pb.addSoftOutline(OUTLINE, 145)
        return pb.toBitmap()
    }

    private fun buildTreeStump(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(22, 18)
        pb.aoShadow(11f, 14f, 8f, 3f, 95)
        pb.rect(6, 8, 10, 6, WOOD_DARK)
        pb.rect(7, 8, 4, 6, WOOD_MID)
        pb.line(5, 13, 3, 15, WOOD_DARK)
        pb.line(16, 13, 18, 15, WOOD_DARK)
        pb.ellipse(11f, 8f, 5.2f, 2.5f, EARTH_DRY, WOOD_MID)
        pb.ellipse(11f, 8f, 2.4f, 1.1f, THATCH_LIGHT)
        if ((variant and 1) == 0) {
            pb.set(14, 12, MOSS_LIGHT)
            pb.set(15, 12, MOSS_MID)
        }
        pb.addSoftOutline(OUTLINE, 155)
        return pb.toBitmap()
    }

    private fun buildMossyRock(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(28, 22)
        pb.aoShadow(14f, 16f, 10f, 3.8f, 100)
        pb.ellipse(14f, 13f, 9.5f, 5.5f, STONE_MID, STONE_DARK)
        pb.ellipse(12f, 10.5f, 6.2f, 3.8f, STONE_LIGHT, STONE_MID)
        pb.ellipse(10.5f, 9.2f, 3f, 1.8f, STONE_SUN)
        // Moss cap along wet north-west face
        for (x in 7..18) {
            for (y in 6..12) {
                if (Color.alpha(pb.pixels[y * pb.width + x]) > 200 && hash(x, y, 400 + variant) % 3 != 0) {
                    pb.set(x, y, if (y < 9) MOSS_LIGHT else MOSS_MID)
                }
            }
        }
        pb.addSoftOutline(OUTLINE, 150)
        return pb.toBitmap()
    }

    private fun buildWildflowers(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(24, 16)
        val palette = arrayOf(
            Color.rgb(225, 208, 128),
            Color.rgb(220, 220, 212),
            Color.rgb(192, 92, 82),
            Color.rgb(154, 168, 212),
        )
        for (i in 0..9) {
            val fx = 3 + hash(i, 1, variant) % 18
            val fy = 6 + hash(i, 2, variant) % 8
            pb.line(fx, fy + 2, fx, fy, OLIVE_MID)
            pb.line(fx, fy + 2, fx + 1, fy + 1, OLIVE_LIGHT)
            pb.set(fx, fy - 1, palette[(i + variant) % palette.size])
        }
        return pb.toBitmap()
    }

    private fun buildCropPatch(variant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(34, 20)
        // Tilted plowed earth rows + golden-olive wheat stalks
        for (r in 0..3) {
            val y0 = 6 + r * 3
            pb.line(3, y0, 30, y0 + 2, MUD_DARK)
            pb.line(3, y0 + 1, 30, y0 + 3, MUD_MID)
            for (x in 4..29 step 3) {
                val sway = (hash(x, r, variant) % 2)
                pb.line(x, y0, x + sway, y0 - 4, OLIVE_MID)
                pb.set(x + sway, y0 - 5, THATCH_LIGHT)
                pb.set(x + sway, y0 - 4, THATCH_SUN)
            }
        }
        return pb.toBitmap()
    }

    // -------------------------------------------------------------------------
    // 8-DIRECTIONAL HD PIXEL-ART NPCs
    // -------------------------------------------------------------------------

    private fun buildNpcBitmap(
        role: ShowcaseNpcRole,
        dir: Int, // 0=S (front), 1=SW, 2=W, 3=NW, 4=N (back)
        frame: Int, // 0..3 walk cycle
        shieldVariant: Int,
    ): android.graphics.Bitmap {
        if (role == ShowcaseNpcRole.CAVALRY) return buildCavalryBitmap(dir, frame, shieldVariant)

        val pb = PixelBuffer(28, 36)
        val isChild = role == ShowcaseNpcRole.CHILD
        val scaleOffsetY = if (isChild) 7 else 0
        val bob = if (frame == 1 || frame == 3) -1 else 0
        val stride = when (frame) {
            1 -> 2
            3 -> -2
            else -> 0
        }
        val sideView = dir == 2
        val backView = dir == 4 || dir == 3
        val angled = dir == 1 || dir == 3

        val cx = 14
        val feetY = 31

        // Ground AO ellipse
        pb.aoShadow(cx.toFloat(), 32.5f, if (isChild) 4.5f else 6f, 2.2f, 110)

        // Colors per role
        val (tunicLight, tunicDark, cloakColor, helmColor) = when (role) {
            ShowcaseNpcRole.VILLAGER_WOMAN -> NpcPalette(LINEN_LIGHT, Color.rgb(122, 92, 68), Color.rgb(138, 68, 56), LINEN_LIGHT)
            ShowcaseNpcRole.VILLAGER_MAN -> NpcPalette(OLIVE_LIGHT, OLIVE_DEEP, WOOD_MID, THATCH_MID)
            ShowcaseNpcRole.CHILD -> NpcPalette(Color.rgb(196, 152, 86), Color.rgb(138, 92, 52), OLIVE_MID, WOOD_DARK)
            ShowcaseNpcRole.BLACKSMITH -> NpcPalette(LINEN_MID, WOOD_DARK, Color.rgb(66, 46, 32), WOOD_DARK)
            ShowcaseNpcRole.SPEARMAN -> NpcPalette(STEEL_LIGHT, STEEL_DARK, CRIMSON_DARK, STEEL_MID)
            ShowcaseNpcRole.ARCHER -> NpcPalette(OLIVE_LIGHT, OLIVE_DARK, OLIVE_DEEP, OLIVE_DARK)
            ShowcaseNpcRole.SWORDSMAN -> NpcPalette(STEEL_MID, STEEL_DARK, CRIMSON_MID, STEEL_LIGHT)
            ShowcaseNpcRole.KNIGHT -> NpcPalette(STEEL_SPEC, STEEL_MID, CRIMSON_LIGHT, STEEL_SPEC)
            ShowcaseNpcRole.GUARD_PATROL -> NpcPalette(STEEL_LIGHT, STEEL_DARK, CRIMSON_MID, STEEL_MID)
            ShowcaseNpcRole.CAVALRY -> NpcPalette(STEEL_SPEC, STEEL_MID, CRIMSON_LIGHT, STEEL_SPEC)
        }

        // Flowing cape behind armored units & archer
        val hasCape = role in setOf(
            ShowcaseNpcRole.KNIGHT, ShowcaseNpcRole.ARCHER,
            ShowcaseNpcRole.SWORDSMAN, ShowcaseNpcRole.GUARD_PATROL,
        )
        if (hasCape && !backView) {
            val capeShift = if (sideView) 2 else 0
            pb.rect(cx - 4 + capeShift, 13 + scaleOffsetY + bob, 9, 13 - scaleOffsetY / 2, shade(cloakColor, 0.85f))
            pb.line(cx - 4 + capeShift, 25 + bob, cx + 4 + capeShift, 26 + bob, shade(cloakColor, 0.72f))
        }

        // Legs & boots with animated stride
        val legTop = 22 + scaleOffsetY / 2 + bob
        if (role == ShowcaseNpcRole.VILLAGER_WOMAN) {
            // Long woven linen skirt
            pb.rect(cx - 4, legTop - 2, 8, feetY - legTop + 1, tunicDark)
            pb.rect(cx - 3, legTop - 2, 4, feetY - legTop + 1, shade(tunicDark, 1.15f))
            pb.rect(cx - 3 + stride / 2, feetY, 3, 2, WOOD_DARK)
            pb.rect(cx + 1 - stride / 2, feetY, 3, 2, WOOD_DARK)
        } else {
            val bootCol = if (role in setOf(ShowcaseNpcRole.KNIGHT, ShowcaseNpcRole.SWORDSMAN)) STEEL_DARK else WOOD_DARK
            val legCol = if (role == ShowcaseNpcRole.KNIGHT) STEEL_MID else MUD_DARK
            val lx = if (sideView) cx - 1 + stride else cx - 3
            val rx = if (sideView) cx - 1 - stride else cx + 1
            pb.rect(lx, legTop, 3, feetY - legTop + 1, legCol)
            pb.rect(rx, legTop, 3, feetY - legTop + 1, shade(legCol, 0.86f))
            pb.rect(lx, feetY - 1 + (stride / 2).coerceAtMost(0), 3, 2, bootCol)
            pb.rect(rx, feetY - 1 - (stride / 2).coerceAtLeast(0), 3, 2, bootCol)
        }

        // Torso (linen tunic / leather apron / shimmering chainmail / polished plate)
        val torsoTop = 12 + scaleOffsetY + bob
        val torsoW = if (sideView) 6 else if (isChild) 7 else 9
        val torsoH = if (isChild) 8 else 11
        val tx = cx - torsoW / 2
        pb.rect(tx, torsoTop, torsoW, torsoH, tunicLight)
        pb.rect(tx + torsoW / 2, torsoTop, torsoW - torsoW / 2, torsoH, tunicDark)
        // Chainmail pixel sparkle texture
        if (role in setOf(ShowcaseNpcRole.SPEARMAN, ShowcaseNpcRole.SWORDSMAN, ShowcaseNpcRole.GUARD_PATROL)) {
            for (y in torsoTop until torsoTop + torsoH) {
                for (x in tx until tx + torsoW) {
                    if (((x + y) and 1) == 0) pb.set(x, y, if (x < cx) STEEL_LIGHT else STEEL_DARK)
                }
            }
        }
        // Leather apron for Blacksmith, crimson tabard for Knight/Guard
        when (role) {
            ShowcaseNpcRole.BLACKSMITH -> {
                pb.rect(tx + 1, torsoTop + 3, torsoW - 2, torsoH - 1, WOOD_DARK)
                pb.line(tx + 2, torsoTop + 3, tx + 2, torsoTop + torsoH, WOOD_MID)
            }
            ShowcaseNpcRole.KNIGHT, ShowcaseNpcRole.GUARD_PATROL -> {
                pb.rect(cx - 2, torsoTop + 1, 4, torsoH - 1, CRIMSON_MID)
                pb.line(cx, torsoTop + 2, cx, torsoTop + torsoH - 2, GOLD_TRIM)
                pb.line(cx - 1, torsoTop + 4, cx + 1, torsoTop + 4, GOLD_TRIM)
            }
            ShowcaseNpcRole.VILLAGER_MAN -> {
                pb.rect(tx, torsoTop + 2, torsoW, 6, MUD_MID)
                pb.line(cx, torsoTop + 2, cx, torsoTop + 8, LINEN_LIGHT)
            }
            else -> {}
        }
        // Leather belt
        pb.rect(tx, torsoTop + torsoH - 2, torsoW, 2, WOOD_DARK)
        pb.set(cx, torsoTop + torsoH - 2, GOLD_TRIM)

        // Cape drawn on top when facing away
        if (hasCape && backView) {
            pb.rect(tx - 1, torsoTop + 1, torsoW + 2, torsoH + 4, cloakColor)
            pb.line(tx, torsoTop + 2, tx, torsoTop + torsoH + 3, shade(cloakColor, 1.18f))
            pb.line(tx + torsoW, torsoTop + 2, tx + torsoW, torsoTop + torsoH + 3, shade(cloakColor, 0.72f))
        }

        // Head & face
        val headY = torsoTop - 6
        val headR = if (isChild) 3f else 3.4f
        pb.ellipse(cx.toFloat(), (headY + 3).toFloat(), headR, 3.2f, if (backView) WOOD_DARK else SKIN_MID, SKIN_DARK)
        if (!backView && !sideView) {
            pb.set(cx - 1, headY + 3, OUTLINE)
            pb.set(cx + 1, headY + 3, OUTLINE)
            pb.set(cx, headY + 2, SKIN_LIGHT)
        } else if (sideView) {
            pb.set(cx - 2, headY + 3, OUTLINE)
        }

        // Role headgear / hair / plumed knight helmet
        when (role) {
            ShowcaseNpcRole.VILLAGER_WOMAN -> {
                pb.rect(cx - 3, headY - 1, 7, 3, LINEN_LIGHT)
                pb.rect(cx - 4, headY + 1, 2, 4, LINEN_MID)
                pb.rect(cx + 2, headY + 1, 2, 4, LINEN_MID)
            }
            ShowcaseNpcRole.VILLAGER_MAN -> {
                // Straw sun hat
                pb.rect(cx - 5, headY + 1, 10, 2, THATCH_LIGHT)
                pb.rect(cx - 3, headY - 1, 6, 2, THATCH_MID)
            }
            ShowcaseNpcRole.BLACKSMITH -> {
                pb.rect(cx - 3, headY - 1, 6, 3, WOOD_DARK)
                if (!backView) pb.rect(cx - 2, headY + 4, 4, 3, WOOD_DARK) // beard
            }
            ShowcaseNpcRole.ARCHER -> {
                pb.rect(cx - 4, headY - 1, 8, 4, OLIVE_DEEP)
                pb.set(cx + 2, headY - 2, OLIVE_LIGHT)
            }
            ShowcaseNpcRole.SPEARMAN, ShowcaseNpcRole.SWORDSMAN, ShowcaseNpcRole.GUARD_PATROL -> {
                pb.rect(cx - 4, headY - 1, 8, 3, helmColor)
                pb.line(cx - 3, headY - 1, cx + 2, headY - 1, STEEL_SPEC)
                if (!backView) pb.line(cx, headY + 1, cx, headY + 3, STEEL_DARK)
            }
            ShowcaseNpcRole.KNIGHT -> {
                pb.rect(cx - 4, headY - 1, 8, 6, STEEL_LIGHT)
                pb.line(cx - 3, headY - 1, cx + 2, headY - 1, STEEL_SPEC)
                if (!backView) pb.line(cx - 2, headY + 2, cx + 2, headY + 2, OUTLINE) // visor slit
                // Crimson plume crest
                pb.rect(cx - 1, headY - 4, 3, 3, CRIMSON_LIGHT)
                pb.set(cx + 2, headY - 3, CRIMSON_MID)
            }
            ShowcaseNpcRole.CHILD -> {
                pb.rect(cx - 3, headY - 1, 6, 2, WOOD_MID)
            }
            ShowcaseNpcRole.CAVALRY -> {}
        }

        // Equipment: buckets, hammers, spears, bows, swords & varied heraldic shields
        val sideSign = if (angled || sideView) -1 else 1
        val shieldColors = arrayOf(CRIMSON_MID, Color.rgb(42, 74, 114), OLIVE_MID, Color.rgb(122, 86, 40))
        val shieldTrim = arrayOf(GOLD_TRIM, LINEN_LIGHT, GOLD_TRIM, STEEL_LIGHT)
        val sc = shieldColors[shieldVariant and 3]
        val st = shieldTrim[shieldVariant and 3]

        when (role) {
            ShowcaseNpcRole.VILLAGER_WOMAN -> {
                // Wooden water bucket in right hand
                pb.rect(cx + 4 * sideSign - 1, torsoTop + 6, 4, 5, WOOD_MID)
                pb.line(cx + 4 * sideSign - 1, torsoTop + 7, cx + 4 * sideSign + 2, torsoTop + 7, STEEL_DARK)
            }
            ShowcaseNpcRole.BLACKSMITH -> {
                // Forging hammer
                pb.line(cx + 5, torsoTop + 6, cx + 8, torsoTop - 1, WOOD_MID)
                pb.rect(cx + 6, torsoTop - 3, 5, 3, STEEL_LIGHT)
            }
            ShowcaseNpcRole.SPEARMAN, ShowcaseNpcRole.GUARD_PATROL -> {
                // Tall iron-tipped spear / halberd
                val sx = cx + 5
                pb.line(sx, 2, sx, 30, WOOD_MID)
                pb.rect(sx - 1, 1, 2, 4, STEEL_SPEC)
                if (role == ShowcaseNpcRole.GUARD_PATROL) {
                    pb.rect(sx, 3, 3, 3, STEEL_LIGHT) // halberd blade
                }
                // Kite shield on opposite arm
                pb.rect(cx - 7, torsoTop + 1, 5, 8, sc)
                pb.line(cx - 5, torsoTop + 2, cx - 5, torsoTop + 7, st)
                pb.set(cx - 5, torsoTop + 9, sc)
            }
            ShowcaseNpcRole.ARCHER -> {
                // Curved hunting bow & arrow quiver on back
                pb.line(cx - 5, torsoTop + 1, cx - 7, torsoTop + 6, WOOD_MID)
                pb.line(cx - 7, torsoTop + 6, cx - 5, torsoTop + 11, WOOD_MID)
                pb.line(cx - 4, torsoTop + 1, cx - 4, torsoTop + 11, LINEN_LIGHT)
                pb.rect(cx + 3, torsoTop - 1, 2, 7, WOOD_DARK)
                pb.set(cx + 3, torsoTop - 2, LINEN_LIGHT)
            }
            ShowcaseNpcRole.SWORDSMAN, ShowcaseNpcRole.KNIGHT -> {
                // Broadsword raised slightly
                pb.line(cx + 5, torsoTop + 6, cx + 9, torsoTop - 3, STEEL_SPEC)
                pb.line(cx + 4, torsoTop + 5, cx + 7, torsoTop + 5, GOLD_TRIM)
                // Heraldic shield
                val shX = if (sideView) cx - 4 else cx - 7
                pb.rect(shX, torsoTop + 1, 5, 8, sc)
                pb.line(shX + 2, torsoTop + 2, shX + 2, torsoTop + 7, st)
                pb.line(shX + 1, torsoTop + 4, shX + 3, torsoTop + 4, st)
                pb.set(shX + 2, torsoTop + 9, sc)
            }
            else -> {}
        }

        pb.addSoftOutline(OUTLINE, 180)
        return pb.toBitmap()
    }

    private fun buildCavalryBitmap(dir: Int, frame: Int, shieldVariant: Int): android.graphics.Bitmap {
        val pb = PixelBuffer(40, 42)
        val backView = dir == 4 || dir == 3
        val sideView = dir == 2 || dir == 1
        val bob = if (frame == 1 || frame == 3) -1 else 0
        val legSwing = when (frame) {
            1 -> 3
            3 -> -3
            else -> 0
        }

        pb.aoShadow(20f, 36.5f, 12f, 4f, 125)

        // Warhorse legs
        val hoofY = 35
        val frontX = if (sideView) 12 else 16
        val backX = if (sideView) 25 else 23
        pb.rect(frontX + legSwing / 2, 26, 3, hoofY - 25, Color.rgb(74, 50, 34))
        pb.rect(frontX + 2 - legSwing / 2, 26, 3, hoofY - 25, Color.rgb(54, 36, 24))
        pb.rect(backX - legSwing / 2, 26, 3, hoofY - 25, Color.rgb(74, 50, 34))
        pb.rect(backX - 2 + legSwing / 2, 26, 3, hoofY - 25, Color.rgb(54, 36, 24))
        // Hooves
        pb.rect(frontX + legSwing / 2, hoofY, 3, 2, OUTLINE)
        pb.rect(backX - legSwing / 2, hoofY, 3, 2, OUTLINE)

        // Horse body & crimson barding saddlecloth
        pb.ellipse(20f, 23f + bob, if (sideView) 10.5f else 7.2f, 5.2f, Color.rgb(104, 68, 44), Color.rgb(68, 44, 28))
        pb.rect(14, 20 + bob, 12, 6, CRIMSON_MID)
        pb.line(14, 25 + bob, 25, 25 + bob, GOLD_TRIM)

        // Horse neck, head & tail
        val headSide = if (sideView) -1 else 0
        pb.rect(if (sideView) 8 else 18, 13 + bob, 5, 10, Color.rgb(98, 64, 42))
        pb.ellipse(if (sideView) 8f else 20f, 13f + bob, 3.8f, 2.8f, Color.rgb(112, 74, 48), Color.rgb(68, 44, 28))
        pb.line(if (sideView) 12 else 22, 12 + bob, if (sideView) 12 else 22, 18 + bob, OUTLINE) // mane
        pb.rect(if (sideView) 29 else 19, 20 + bob, 3, 9, Color.rgb(42, 28, 18)) // tail

        // Mounted knight rider
        pb.rect(17, 11 + bob, 7, 10, STEEL_LIGHT)
        pb.rect(20, 11 + bob, 4, 10, STEEL_MID)
        pb.rect(18, 12 + bob, 4, 8, CRIMSON_MID)
        pb.line(20, 13 + bob, 20, 18 + bob, GOLD_TRIM)
        // Flowing crimson cape
        pb.rect(if (backView) 16 else 22, 12 + bob, 5, 11, CRIMSON_LIGHT)
        // Plumed knight helm
        pb.rect(17, 5 + bob, 7, 6, STEEL_SPEC)
        pb.line(18, 8 + bob, 23, 8 + bob, OUTLINE)
        pb.rect(19, 2 + bob, 3, 3, CRIMSON_LIGHT)

        // Long pennant lance & heraldic shield
        pb.line(25, 2, 11, 24 + bob, WOOD_MID)
        pb.rect(24, 1, 3, 3, STEEL_SPEC)
        pb.rect(25, 4, 4, 2, CRIMSON_LIGHT)
        val sc = if ((shieldVariant and 1) == 0) CRIMSON_MID else Color.rgb(42, 74, 114)
        pb.rect(14, 14 + bob, 5, 7, sc)
        pb.line(16, 15 + bob, 16, 19 + bob, GOLD_TRIM)

        pb.addSoftOutline(OUTLINE, 180)
        return pb.toBitmap()
    }

    private data class NpcPalette(
        val tunicLight: Int,
        val tunicDark: Int,
        val cloak: Int,
        val helm: Int,
    )
}
