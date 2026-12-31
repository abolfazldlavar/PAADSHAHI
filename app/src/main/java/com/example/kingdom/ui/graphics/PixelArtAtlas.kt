package com.example.kingdom.ui.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.kingdom.core.AnimalType
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.UnitType
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.adjustColor
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawAdobeBox
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawArchedDoor
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawBannerDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawBarrel
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawBattlementsDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawCylinderTower
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawGlowWindow
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawGroundShadow
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawIsoBoxDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawIsoDiamondShaded
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawKahgelRoof
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawPersianWindow
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawPineTreeDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawPitchedRoof
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawRockDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawRoundTreeDetailed
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawStonePlinth
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawUpgradeTrim
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.fillPaint
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.fillPolyGrad
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.strokePaint
import kotlin.math.abs
import kotlin.random.Random

/**
 * Ultra-HD 6×/8× supersampled 2D isometric sprite atlas powered by seamless photorealistic
 * PBR textures ([SurfaceTextures]):
 * - Terrains: 6× supersampled (384×348) with real meadow grass, sand, water caustics, granite & soil
 * - Buildings: 6× supersampled (408×456) with ashlar limestone masonry, dark oak timber,
 *   terracotta clay roof tiles, bevelled corner quoins, arched doorways, glowing windows & AO shadows
 * - Units & NPCs: 8× supersampled (256×288) via [UnitSpriteRenderer]
 * - Wildlife: 8× supersampled (192×192) via [UnitSpriteRenderer]
 */
class PixelArtAtlas(context: Context? = null) {
    init {
        SurfaceTextures.ensureLoaded(context)
    }

    private data class BuildingSpriteKey(
        val type: BuildingType,
        val faction: Faction,
        val level: Int,
        val variant: Int,
        val rotStep: Int,
    )

    private data class UnitSpriteKey(
        val type: UnitType,
        val faction: Faction,
        val facingLeft: Boolean,
        val walkFrame: Int,
        val variant: Int,
    )

    private data class AnimalSpriteKey(
        val type: AnimalType,
        val facingLeft: Boolean,
        val walkFrame: Int,
        val variant: Int,
    )

    private val terrainCache = HashMap<Pair<TerrainType, Int>, ImageBitmap>()
    private val terrainPropCache = HashMap<Pair<TerrainType, Int>, ImageBitmap?>()
    private val buildingCache = HashMap<BuildingSpriteKey, ImageBitmap>()
    private val unitCache = HashMap<UnitSpriteKey, ImageBitmap>()
    private val animalCache = HashMap<AnimalSpriteKey, ImageBitmap>()
    private val stumpCache = HashMap<Int, ImageBitmap>()

    private val terrainScale = 6f
    private val buildingScale = 6f

    fun getTerrain(type: TerrainType, variant: Int): ImageBitmap {
        val key = type to (variant and 3)
        return terrainCache.getOrPut(key) { buildTerrainSprite(type, key.second) }
    }

    /**
     * Transparent vertical/surface prop layer (trees, mountains, boulders, ore veins,
     * waterfalls, bridge decks, tar pools & reeds, flowers, shrubs) without a flat diamond base,
     * used by [WorldCanvas] on top of smooth sloped rolling-hill terrain quads.
     */
    fun getTerrainProp(type: TerrainType, variant: Int): ImageBitmap? {
        val key = type to (variant and 3)
        if (terrainPropCache.containsKey(key)) return terrainPropCache[key]
        val built = buildTerrainPropSprite(type, key.second)
        terrainPropCache[key] = built
        return built
    }

    fun getBuilding(
        type: BuildingType,
        faction: Faction,
        level: Int = 1,
        variant: Int = 0,
        rotStep: Int = 0,
    ): ImageBitmap {
        val rot = rotStep and 3
        val key = BuildingSpriteKey(type, faction, level.coerceIn(1, 3), variant and 3, rot)
        return buildingCache.getOrPut(key) { buildBuildingSprite(type, faction, key.level, key.variant, key.rotStep) }
    }

    fun getUnit(type: UnitType, faction: Faction, facingLeft: Boolean, walkFrame: Int = 0, variant: Int = 0): ImageBitmap {
        val frame = walkFrame.coerceIn(0, 4)
        val key = UnitSpriteKey(type, faction, facingLeft, frame, variant and 3)
        return unitCache.getOrPut(key) { UnitSpriteRenderer.buildUnit(type, faction, facingLeft, frame, key.variant) }
    }

    fun getAnimal(type: AnimalType, facingLeft: Boolean, walkFrame: Int = 0, variant: Int = 0): ImageBitmap {
        val frame = walkFrame.coerceIn(0, 4)
        val v = ((variant % 3) + 3) % 3
        val key = AnimalSpriteKey(type, facingLeft, frame, v)
        return animalCache.getOrPut(key) { UnitSpriteRenderer.buildAnimal(type, facingLeft, frame, v) }
    }

    /**
     * Persistent mossy cut tree stump rendered after a woodcutter fells a FOREST tile.
     */
    fun getStump(variant: Int): ImageBitmap {
        val v = variant and 3
        return stumpCache.getOrPut(v) { buildStumpSprite(v) }
    }

    private fun buildStumpSprite(variant: Int): ImageBitmap {
        val (bmp, c) = newScaledSprite(48, 36, 4f)
        val cx = 24f
        val cy = 24f
        val p = fillPaint()
        drawGroundShadow(c, cx + 1.2f, cy + 2.8f, 12.5f, 5.2f, 92)

        // Root flares anchoring stump into the soil
        val rootPath = Path().apply {
            moveTo(cx - 11.5f, cy + 3.0f)
            cubicTo(cx - 7.5f, cy - 0.5f, cx - 6.8f, cy - 5.2f, cx - 6.4f, cy - 8.2f)
            lineTo(cx + 6.4f, cy - 8.2f)
            cubicTo(cx + 6.8f, cy - 5.2f, cx + 7.5f, cy - 0.5f, cx + 11.8f, cy + 3.2f)
            cubicTo(cx + 6.2f, cy + 4.4f, cx + 3.0f, cy + 2.2f, cx, cy + 4.2f)
            cubicTo(cx - 3.2f, cy + 2.4f, cx - 6.8f, cy + 4.5f, cx - 11.5f, cy + 3.0f)
            close()
        }
        val barkLight = if (variant == 3) 0xFF8E7B68.toInt() else 0xFF7D5230.toInt()
        val barkDark = if (variant == 3) 0xFF4D4238.toInt() else 0xFF3E2412.toInt()
        p.shader = LinearGradient(cx - 9f, cy, cx + 9f, cy, barkLight, barkDark, Shader.TileMode.CLAMP)
        c.drawPath(rootPath, p)
        SpriteRenderPrimitives.overlayTexture(c, rootPath, SurfaceTextures.woodShader(scale = 0.09f, seed = variant * 13), alpha = 115, multiply = true)
        c.drawPath(rootPath, strokePaint(0.6f, 0x8824140A.toInt()))

        // Cut wood top oval with concentric growth rings
        val topRect = RectF(cx - 6.8f, cy - 10.6f, cx + 6.8f, cy - 5.0f)
        p.shader = RadialGradient(cx - 1.2f, cy - 8.2f, 7.2f, intArrayOf(0xFFE8C891.toInt(), 0xFFC79A5E.toInt(), 0xFF8E6334.toInt()), floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP)
        c.drawOval(topRect, p)
        c.drawOval(RectF(cx - 4.4f, cy - 9.4f, cx + 4.4f, cy - 6.2f), strokePaint(0.45f, 0x887A4F26.toInt()))
        c.drawOval(RectF(cx - 2.2f, cy - 8.6f, cx + 2.2f, cy - 7.0f), strokePaint(0.4f, 0x886B431E.toInt()))
        c.drawOval(topRect, strokePaint(0.65f, 0xAA4D3018.toInt()))

        // Subtle moss patch & tiny nearby sawdust flecks
        p.shader = null
        p.color = 0xFF5A943E.toInt()
        c.drawOval(RectF(cx - 7.8f, cy - 1.2f, cx - 3.6f, cy + 2.0f), p)
        c.drawOval(RectF(cx + 4.2f, cy + 0.2f, cx + 8.0f, cy + 2.8f), p)
        p.color = 0xFFD9B277.toInt()
        c.drawCircle(cx + 9.2f, cy + 2.4f, 0.9f, p)
        c.drawCircle(cx - 9.5f, cy + 3.2f, 0.75f, p)
        return bmp.asImageBitmap()
    }

    private fun newScaledSprite(logicalW: Int, logicalH: Int, scale: Float): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap((logicalW * scale).toInt(), (logicalH * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        return bmp to c
    }

    private fun drawFlower(c: Canvas, x: Float, y: Float, petalColor: Int) {
        val p = fillPaint()
        c.drawLine(x, y, x, y + 2.4f, strokePaint(0.45f, 0xFF2E5C25.toInt()))
        p.color = petalColor
        c.drawCircle(x - 0.8f, y, 0.8f, p)
        c.drawCircle(x + 0.8f, y, 0.8f, p)
        c.drawCircle(x, y - 0.8f, 0.8f, p)
        c.drawCircle(x, y + 0.8f, 0.8f, p)
        p.color = 0xFFFFE066.toInt()
        c.drawCircle(x, y, 0.55f, p)
    }

    private fun drawShrub(c: Canvas, x: Float, y: Float, r: Float, mid: Int, light: Int, berry: Int? = null) {
        drawGroundShadow(c, x + 0.8f, y + r * 0.45f, r * 1.4f, r * 0.55f, 65)
        val p = fillPaint()
        p.shader = RadialGradient(x - r * 0.3f, y - r * 0.3f, r * 1.4f, intArrayOf(light, mid, adjustColor(mid, 0.65f)), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x - r * 0.45f, y, r * 0.85f, p)
        c.drawCircle(x + r * 0.45f, y + 0.3f, r * 0.8f, p)
        c.drawCircle(x, y - r * 0.42f, r * 0.9f, p)
        if (berry != null) {
            p.shader = null
            p.color = berry
            c.drawCircle(x - r * 0.35f, y - 0.2f, 0.65f, p)
            c.drawCircle(x + r * 0.35f, y - 0.6f, 0.6f, p)
            c.drawCircle(x + 0.2f, y + 0.4f, 0.58f, p)
        }
    }

    private fun buildTerrainSprite(type: TerrainType, variant: Int): ImageBitmap {
        val (bmp, c) = newScaledSprite(64, 58, terrainScale)
        val cx = 32f
        val cy = 34f
        val rng = Random(type.ordinal * 31 + variant * 17)
        val p = fillPaint()

        when (type) {
            TerrainType.GRASS -> {
                val base = when (variant) {
                    0 -> 0xFF5E913F.toInt()
                    1 -> 0xFF598B3B.toInt()
                    2 -> 0xFF548337.toInt()
                    else -> 0xFF649645.toInt()
                }
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, base, 0xFF435D2B.toInt(), 0xFF31471F.toInt(), 8f,
                    topTexture = SurfaceTextures.grassShader(scale = 0.145f, variant = variant),
                    sideTexture = SurfaceTextures.soilShader(scale = 0.22f, variant = variant),
                    topTexAlpha = 188,
                )
                repeat(28) {
                    val tx = cx + rng.nextInt(-22, 23)
                    val ty = cy + rng.nextInt(-9, 10)
                    val col = if (it % 3 == 0) 0xAA8EC966.toInt() else 0x88325420.toInt()
                    c.drawLine(tx, ty, tx + rng.nextInt(-1, 2), ty - 2.0f, strokePaint(0.45f, col))
                }
                when (variant) {
                    0 -> {
                        drawShrub(c, cx - 10f, cy + 1f, 2.2f, 0xFF437A31.toInt(), 0xFF72B54E.toInt())
                        drawFlower(c, cx + 8f, cy - 2f, 0xFFF5F3E6.toInt())
                    }
                    1 -> {
                        drawFlower(c, cx - 11f, cy + 1f, 0xFFE64A3E.toInt())
                        drawFlower(c, cx - 3f, cy - 4f, 0xFFF7D54A.toInt())
                        drawFlower(c, cx + 9f, cy + 2f, 0xFFF7F5EB.toInt())
                        drawFlower(c, cx + 2f, cy + 4.5f, 0xFFEB7363.toInt())
                    }
                    2 -> {
                        drawShrub(c, cx - 7f, cy - 1.5f, 3.6f, 0xFF2D6326.toInt(), 0xFF569E41.toInt(), 0xFFD93B3B.toInt())
                        drawFlower(c, cx + 10f, cy - 1.5f, 0xFFF2D25B.toInt())
                    }
                    else -> {
                        drawShrub(c, cx + 6f, cy - 3f, 3.2f, 0xFF336E29.toInt(), 0xFF5DA847.toInt(), 0xFFA276E3.toInt())
                        drawFlower(c, cx - 10f, cy + 2.5f, 0xFFAA7AE0.toInt())
                        drawRockDetailed(c, cx - 1.5f, cy + 4.5f, 0xFF9C988F.toInt(), 0xFF66625B.toInt(), 0xFFC7C3BA.toInt(), 3.8f)
                    }
                }
            }
            TerrainType.FERTILE -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF4B8230.toInt(), 0xFF385A25.toInt(), 0xFF28421B.toInt(), 8f,
                    topTexture = SurfaceTextures.grassShader(scale = 0.125f, variant = variant + 5),
                    sideTexture = SurfaceTextures.soilShader(scale = 0.22f, variant = variant),
                    topTexAlpha = 162,
                )
                for (i in -3..3) {
                    val col = if (i % 2 == 0) 0xBB6EA84A.toInt() else 0xAA346120.toInt()
                    c.drawLine(cx - 12f + i * 3.5f, cy + i * 1.4f - 3f, cx + 8f + i * 2.5f, cy + i * 1.4f + 2f, strokePaint(1.05f, col))
                }
                if (variant >= 2) {
                    drawFlower(c, cx - 8f, cy + 2.5f, 0xFFF5D85B.toInt())
                    drawShrub(c, cx + 9f, cy - 2f, 2.6f, 0xFF2E6E26.toInt(), 0xFF5CA843.toInt())
                }
            }
            TerrainType.SAND -> {
                val base = if (variant % 2 == 0) 0xFFD9B675.toInt() else 0xFFCFAC6A.toInt()
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, base, 0xFFA4844C.toInt(), 0xFF876937.toInt(), 8f,
                    topTexture = SurfaceTextures.sandShader(scale = 0.14f, variant = variant),
                    sideTexture = SurfaceTextures.sandShader(scale = 0.18f, variant = variant + 2),
                    topTexAlpha = 195,
                )
                for (i in -2..2) {
                    val wy = cy + i * 3.2f
                    val sp = strokePaint(0.6f, if (i % 2 == 0) 0x55FFF0C7 else 0x338A6C38)
                    c.drawLine(cx - 16f + abs(i) * 3f, wy, cx + 16f - abs(i) * 3f, wy + 1.5f, sp)
                }
                if (variant == 1) {
                    drawShrub(c, cx - 5f, cy - 1.5f, 2.5f, 0xFF738041.toInt(), 0xFF9EA860.toInt())
                } else if (variant == 3) {
                    drawGroundShadow(c, cx + 7.5f, cy + 1f, 4.5f, 2f, 70)
                    p.shader = LinearGradient(cx + 4f, cy - 9f, cx + 9f, cy, 0xFF5E9448.toInt(), 0xFF335E28.toInt(), Shader.TileMode.CLAMP)
                    c.drawRoundRect(RectF(cx + 5.6f, cy - 9.5f, cx + 8.6f, cy + 1.2f), 1.4f, 1.4f, p)
                    c.drawRoundRect(RectF(cx + 2.8f, cy - 6.2f, cx + 6.2f, cy - 4.0f), 1.0f, 1.0f, p)
                    c.drawRoundRect(RectF(cx + 8.0f, cy - 7.4f, cx + 11.4f, cy - 5.2f), 1.0f, 1.0f, p)
                }
            }
            TerrainType.ROAD -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFFB89461.toInt(), 0xFF876942.toInt(), 0xFF6B5232.toInt(), 8f,
                    topTexture = SurfaceTextures.soilShader(scale = 0.24f, variant = variant),
                    sideTexture = SurfaceTextures.soilShader(scale = 0.24f, variant = variant + 1),
                    topTexAlpha = 185,
                )
                repeat(22) {
                    val tx = cx + rng.nextInt(-20, 21)
                    val ty = cy + rng.nextInt(-8, 9)
                    p.shader = null
                    p.color = if (it % 2 == 0) 0xCCD4B281.toInt() else 0xBB7A5E3A.toInt()
                    c.drawOval(RectF(tx, ty, tx + 2.4f, ty + 1.4f), p)
                }
            }
            TerrainType.WATER -> {
                drawIsoDiamondShaded(
                    c, cx, cy + 3f, 32f, 16f, 0xFF2D82C4.toInt(), 0xFF1F5480.toInt(), 0xFF153A59.toInt(), 5f,
                    topTexture = SurfaceTextures.waterShader(scale = 0.28f, variant = variant),
                    topTexAlpha = 175,
                )
                val wp = strokePaint(0.65f, 0x88C8EEFF.toInt())
                c.drawLine(cx - 14f, cy + 1f, cx - 2f, cy + 0.5f, wp)
                c.drawLine(cx + 1f, cy + 6f, cx + 14f, cy + 5.2f, wp)
                c.drawLine(cx - 4f, cy - 3.5f, cx + 5f, cy - 4f, strokePaint(0.55f, 0x77FFFFFF))
            }
            TerrainType.LAKE -> {
                drawIsoDiamondShaded(
                    c, cx, cy + 3f, 32f, 16f, 0xFF1C5F96.toInt(), 0xFF144066.toInt(), 0xFF0C2A45.toInt(), 5f,
                    topTexture = SurfaceTextures.waterShader(scale = 0.24f, variant = variant + 3),
                    topTexAlpha = 162,
                )
                p.shader = RadialGradient(cx, cy + 3f, 22f, intArrayOf(0x882A8AC9.toInt(), 0x44103B61.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 22f, cy - 8f, cx + 22f, cy + 14f), p)
                c.drawLine(cx - 12f, cy + 1f, cx - 1f, cy + 0.5f, strokePaint(0.65f, 0x99BEEAFF.toInt()))
                c.drawLine(cx + 2f, cy + 6f, cx + 13f, cy + 5.5f, strokePaint(0.55f, 0x88FFFFFF.toInt()))
            }
            TerrainType.WATERFALL -> {
                drawIsoDiamondShaded(
                    c, cx, cy + 2f, 32f, 16f, 0xFF2F84C4.toInt(), 0xFF1C5685.toInt(), 0xFF133E61.toInt(), 7f,
                    topTexture = SurfaceTextures.waterShader(scale = 0.26f, variant = variant),
                    topTexAlpha = 175,
                )
                val rockPts = floatArrayOf(cx - 28f, cy - 18f, cx, cy - 30f, cx + 28f, cy - 18f, cx, cy - 6f)
                fillPolyGrad(c, rockPts, 0xFF8C8272.toInt(), 0xFF595146.toInt(), cx - 22f, cy - 28f, cx + 22f, cy - 8f, 0x662B241C, 0.5f)
                SpriteRenderPrimitives.overlayTexture(c, SpriteRenderPrimitives.makePath(rockPts), SurfaceTextures.graniteShader(scale = 0.2f), 155, multiply = true)
                p.shader = LinearGradient(cx, cy - 18f, cx, cy + 6f, 0xFF75C6F5.toInt(), 0xFFD9F3FF.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(cx - 14f, cy - 18f, cx + 14f, cy + 5.5f, p)
                for (i in 0..8) {
                    val fx = cx - 12.5f + i * 3.1f
                    c.drawLine(fx, cy - 18f, fx + 0.4f, cy + 5f, strokePaint(if (i % 2 == 0) 1.05f else 0.55f, 0xCCFFFFFF.toInt()))
                }
                p.shader = RadialGradient(cx, cy + 5.5f, 18f, intArrayOf(0xEEFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 18f, cy + 1f, cx + 18f, cy + 10f), p)
            }
            TerrainType.CLIFF -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF7A7060.toInt(), 0xFF524A3E.toInt(), 0xFF3A342B.toInt(), 12f,
                    topTexture = SurfaceTextures.graniteShader(scale = 0.18f, variant = variant),
                    sideTexture = SurfaceTextures.graniteShader(scale = 0.2f, variant = variant + 2),
                    topTexAlpha = 180,
                )
                drawRockDetailed(c, cx - 6f, cy - 4f, 0xFF8E8372.toInt(), 0xFF574F44.toInt(), 0xFFBFB5A1.toInt(), 17f)
                drawRockDetailed(c, cx + 10f, cy - 1f, 0xFF7E7565.toInt(), 0xFF4B443A.toInt(), 0xFFAFA591.toInt(), 13f)
            }
            TerrainType.PITCH_MARSH -> {
                drawIsoDiamondShaded(
                    c, cx, cy + 2f, 32f, 16f, 0xFF3E352A.toInt(), 0xFF28221A.toInt(), 0xFF1A1611.toInt(), 6f,
                    topTexture = SurfaceTextures.soilShader(scale = 0.22f, variant = variant),
                    topTexAlpha = 145,
                )
                drawPitchMarshOverlay(c, cx, cy, variant)
            }
            TerrainType.BRIDGE -> {
                drawIsoDiamondShaded(
                    c, cx, cy + 3f, 32f, 16f, 0xFF2D76B0.toInt(), 0xFF1F5480.toInt(), 0xFF153A59.toInt(), 5f,
                    topTexture = SurfaceTextures.waterShader(scale = 0.28f),
                    topTexAlpha = 165,
                )
                drawIsoDiamondShaded(
                    c, cx, cy - 1f, 30f, 14f, 0xFFC2B9A8.toInt(), 0xFF8A8173.toInt(), 0xFF696256.toInt(), 6f,
                    topTexture = SurfaceTextures.stoneShader(scale = 0.065f),
                    sideTexture = SurfaceTextures.stoneShader(scale = 0.065f, skewY = 0.35f),
                    topTexAlpha = 165,
                )
                for (i in -3..3) {
                    c.drawLine(cx - 14f + i * 3.5f, cy - 4f, cx - 10f + i * 3.5f, cy + 4f, strokePaint(0.45f, 0x664D463C))
                }
            }
            TerrainType.FOREST -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF47752F.toInt(), 0xFF395224.toInt(), 0xFF293D19.toInt(), 8f,
                    topTexture = SurfaceTextures.grassShader(scale = 0.145f, variant = variant + 2),
                    sideTexture = SurfaceTextures.soilShader(scale = 0.22f, variant = variant),
                    topTexAlpha = 175,
                )
                when (variant) {
                    0 -> {
                        drawPineTreeDetailed(c, cx - 11f, cy - 1f, 0.98f)
                        drawPineTreeDetailed(c, cx + 9f, cy + 2.5f, 0.90f)
                        drawPineTreeDetailed(c, cx, cy - 5f, 1.12f)
                    }
                    1 -> {
                        drawRoundTreeDetailed(c, cx - 10f, cy - 1f, 0xFF367A2C.toInt(), 0xFF60B046.toInt(), 0xFF5E3B22.toInt(), 0.98f)
                        drawRoundTreeDetailed(c, cx + 9f, cy + 2f, 0xFF2D6B24.toInt(), 0xFF4F9B3B.toInt(), 0xFF52331E.toInt(), 0.88f)
                        drawRoundTreeDetailed(c, cx + 1f, cy - 5f, 0xFF3F8A31.toInt(), 0xFF72C253.toInt(), 0xFF5E3B22.toInt(), 1.08f)
                    }
                    2 -> {
                        drawRoundTreeDetailed(c, cx - 10f, cy, 0xFFC77328.toInt(), 0xFFF0B143.toInt(), 0xFF593822.toInt(), 0.95f)
                        drawPineTreeDetailed(c, cx + 10f, cy + 1f, 0.95f)
                        drawRoundTreeDetailed(c, cx + 1f, cy - 5f, 0xFFB85422.toInt(), 0xFFEB8E34.toInt(), 0xFF593822.toInt(), 1.04f)
                    }
                    else -> {
                        drawRoundTreeDetailed(c, cx - 9f, cy - 1f, 0xFF4B8E35.toInt(), 0xFF83CE5D.toInt(), 0xFFEAE4D8.toInt(), 0.98f)
                        drawPineTreeDetailed(c, cx + 10f, cy + 1f, 0.88f)
                        drawShrub(c, cx - 1f, cy + 3f, 3.0f, 0xFF2F6627.toInt(), 0xFF58A646.toInt(), 0xFFF2C94C.toInt())
                    }
                }
            }
            TerrainType.STONE_DEPOSIT -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF7D8266.toInt(), 0xFF555943.toInt(), 0xFF404434.toInt(), 8f,
                    topTexture = SurfaceTextures.graniteShader(scale = 0.2f, variant = variant),
                    topTexAlpha = 148,
                )
                drawRockDetailed(c, cx - 6f, cy - 2f, 0xFFA8A6A0.toInt(), 0xFF6B6965.toInt(), 0xFFD9D5CC.toInt(), 16f)
                drawRockDetailed(c, cx + 9f, cy + 3f, 0xFF999791.toInt(), 0xFF615F5B.toInt(), 0xFFC7C4BC.toInt(), 12f)
            }
            TerrainType.IRON_DEPOSIT -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF6F6C5D.toInt(), 0xFF4D4A40.toInt(), 0xFF393730.toInt(), 8f,
                    topTexture = SurfaceTextures.graniteShader(scale = 0.22f, variant = variant + 4),
                    topTexAlpha = 152,
                )
                drawRockDetailed(c, cx - 5f, cy - 2f, 0xFF5F6878.toInt(), 0xFF39404D.toInt(), 0xFFA3B3CC.toInt(), 17f)
                p.shader = null
                p.color = 0xFFE3BA68.toInt()
                c.drawCircle(cx - 7.5f, cy - 7.5f, 1.8f, p)
                p.color = 0xFFD4E4F5.toInt()
                c.drawCircle(cx + 3f, cy - 2f, 1.6f, p)
            }
            TerrainType.MOUNTAIN -> {
                drawIsoDiamondShaded(
                    c, cx, cy, 32f, 16f, 0xFF6E6557.toInt(), 0xFF4F483E.toInt(), 0xFF38332C.toInt(), 8f,
                    topTexture = SurfaceTextures.graniteShader(scale = 0.18f, variant = variant),
                    sideTexture = SurfaceTextures.graniteShader(scale = 0.2f, variant = variant + 3),
                    topTexAlpha = 175,
                )
                val mlPts = floatArrayOf(cx - 27f, cy + 4f, cx - 2f, cy - 31f, cx + 1f, cy + 12f)
                val mrPts = floatArrayOf(cx + 27f, cy + 4f, cx - 2f, cy - 31f, cx + 1f, cy + 12f)
                fillPolyGrad(c, mlPts, 0xFF968C7D.toInt(), 0xFF6B6357.toInt(), cx - 20f, cy - 28f, cx, cy + 12f, 0x662B241E, 0.5f)
                SpriteRenderPrimitives.overlayTexture(c, SpriteRenderPrimitives.makePath(mlPts), SurfaceTextures.graniteShader(scale = 0.16f, variant = variant), 165, multiply = true)
                fillPolyGrad(c, mrPts, 0xFF635B50.toInt(), 0xFF3E3831.toInt(), cx, cy - 28f, cx + 22f, cy + 12f, 0x66211C17, 0.5f)
                SpriteRenderPrimitives.overlayTexture(c, SpriteRenderPrimitives.makePath(mrPts), SurfaceTextures.graniteShader(scale = 0.16f, variant = variant + 7), 175, multiply = true)
                // Sunlit ridge highlight & snow-capped peak
                c.drawLine(cx - 2f, cy - 31f, cx + 1f, cy + 12f, strokePaint(0.75f, 0x88E8E2D8.toInt()))
                fillPolyGrad(c, floatArrayOf(cx - 12f, cy - 16f, cx - 2f, cy - 31f, cx + 8f, cy - 14f, cx - 1f, cy - 10f), 0xFFFFFFFF.toInt(), 0xFFD6DCE8.toInt(), cx - 8f, cy - 31f, cx + 6f, cy - 10f)
            }
        }
        return bmp.asImageBitmap()
    }

    private fun drawPitchMarshOverlay(c: Canvas, cx: Float, cy: Float, variant: Int) {
        val p = fillPaint()
        // Dark mud bank halo
        p.shader = RadialGradient(cx, cy + 1f, 22f, intArrayOf(0xDD29221A.toInt(), 0xAA3B3124.toInt(), Color.TRANSPARENT), floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP)
        c.drawOval(RectF(cx - 23f, cy - 9f, cx + 23f, cy + 11f), p)

        // Glossy deep obsidian tar pool
        p.shader = RadialGradient(cx - 2f, cy, 17f, intArrayOf(0xFF0A0B0F.toInt(), 0xFF181A22.toInt(), 0xFF2F2D2C.toInt()), floatArrayOf(0f, 0.68f, 1f), Shader.TileMode.CLAMP)
        c.drawOval(RectF(cx - 18f, cy - 6.5f, cx + 17f, cy + 8.5f), p)

        // Secondary smaller satellite tar pool
        val ox = if (variant % 2 == 0) 11f else -12f
        val oy = if (variant < 2) -3f else 3f
        p.shader = RadialGradient(cx + ox, cy + oy, 7f, intArrayOf(0xFF090A0D.toInt(), 0xFF26262C.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawOval(RectF(cx + ox - 7f, cy + oy - 3.2f, cx + ox + 7f, cy + oy + 3.2f), p)

        // Iridescent oil-slick sheen arcs (blue-violet-amber rainbow shimmer)
        c.drawArc(RectF(cx - 12f, cy - 4.2f, cx + 6f, cy + 5.2f), 195f, 115f, false, strokePaint(1.1f, 0x995B7EA6.toInt()))
        c.drawArc(RectF(cx - 8f, cy - 2.6f, cx + 10f, cy + 6.4f), 25f, 95f, false, strokePaint(0.9f, 0x887B5A94.toInt()))
        c.drawArc(RectF(cx - 5f, cy - 3.2f, cx + 3f, cy + 1.8f), 210f, 80f, false, strokePaint(0.75f, 0xAA88B8C9.toInt()))

        // Glossy tar bubbles
        p.shader = RadialGradient(cx - 5.6f, cy - 0.8f, 2.8f, intArrayOf(0xFF8C9BB8.toInt(), 0xFF1F2129.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx - 5f, cy - 0.2f, 2.4f, p)
        p.shader = RadialGradient(cx + 5.4f, cy + 2.2f, 2.0f, intArrayOf(0xFF7B8CA8.toInt(), 0xFF1B1D24.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx + 5.8f, cy + 2.6f, 1.7f, p)
        p.shader = null

        // Swamp reeds & cattails framing the tar bog bank
        val reedColor = 0xFF4A542A.toInt()
        val tipColor = 0xFF593822.toInt()
        val reedCoords = listOf(-17f to -1f, -15f to 2f, 14f to -4f, 16f to 1f, 11f to 6f, -10f to 6f)
        for ((idx, pt) in reedCoords.withIndex()) {
            val rx = cx + pt.first
            val ry = cy + pt.second
            val lean = if (idx % 2 == 0) -1.6f else 1.8f
            val h = 6.5f + (idx % 3) * 2.2f
            c.drawLine(rx, ry, rx + lean, ry - h, strokePaint(0.75f, reedColor))
            if (idx % 2 == 0) {
                p.color = tipColor
                c.drawOval(RectF(rx + lean - 1.1f, ry - h - 1.8f, rx + lean + 1.1f, ry - h + 1.2f), p)
            }
        }
    }

    private fun buildTerrainPropSprite(type: TerrainType, variant: Int): ImageBitmap? {
        val hasProp = when (type) {
            TerrainType.WATER, TerrainType.LAKE, TerrainType.ROAD, TerrainType.PITCH_MARSH -> false
            TerrainType.FERTILE -> variant >= 2
            TerrainType.SAND -> variant == 1 || variant == 3
            else -> true
        }
        if (!hasProp) return null

        val (bmp, c) = newScaledSprite(64, 58, terrainScale)
        val cx = 32f
        val cy = 34f
        val p = fillPaint()

        when (type) {
            TerrainType.GRASS -> {
                when (variant) {
                    0 -> {
                        drawShrub(c, cx - 10f, cy + 1f, 2.5f, 0xFF28551E.toInt(), 0xFF4B8434.toInt())
                        drawFlower(c, cx + 8f, cy - 2f, 0xFFF2EFE0.toInt())
                    }
                    1 -> {
                        drawFlower(c, cx - 11f, cy + 1f, 0xFFD94436.toInt())
                        drawFlower(c, cx - 3f, cy - 4f, 0xFFEEC842.toInt())
                        drawFlower(c, cx + 9f, cy + 2f, 0xFFF2EFE0.toInt())
                        drawFlower(c, cx + 2f, cy + 4.5f, 0xFFDE6657.toInt())
                        drawShrub(c, cx - 14f, cy - 2f, 2.0f, 0xFF26501D.toInt(), 0xFF487D31.toInt())
                    }
                    2 -> {
                        drawShrub(c, cx - 7f, cy - 1.5f, 3.8f, 0xFF1F4B1A.toInt(), 0xFF3E782D.toInt(), 0xFFC93232.toInt())
                        drawFlower(c, cx + 10f, cy - 1.5f, 0xFFE8C44D.toInt())
                    }
                    else -> {
                        drawShrub(c, cx + 6f, cy - 3f, 3.4f, 0xFF22521D.toInt(), 0xFF438232.toInt(), 0xFF9468D4.toInt())
                        drawFlower(c, cx - 10f, cy + 2.5f, 0xFF9A6BD1.toInt())
                        drawRockDetailed(c, cx - 1.5f, cy + 4.5f, 0xFF8C877E.toInt(), 0xFF56524B.toInt(), 0xFFB8B3A8.toInt(), 4.2f)
                    }
                }
            }
            TerrainType.FERTILE -> {
                for (i in -2..2) {
                    val col = if (i % 2 == 0) 0xAA568A38.toInt() else 0x88284E17.toInt()
                    c.drawLine(cx - 10f + i * 3.5f, cy + i * 1.2f - 2f, cx + 8f + i * 2.4f, cy + i * 1.2f + 1.5f, strokePaint(0.95f, col))
                }
                drawFlower(c, cx - 8f, cy + 2.5f, 0xFFEAC84C.toInt())
                drawShrub(c, cx + 9f, cy - 2f, 2.7f, 0xFF21521B.toInt(), 0xFF448231.toInt())
            }
            TerrainType.SAND -> {
                if (variant == 1) {
                    drawShrub(c, cx - 5f, cy - 1.5f, 2.5f, 0xFF738041.toInt(), 0xFF9EA860.toInt())
                } else {
                    drawGroundShadow(c, cx + 7.5f, cy + 1f, 4.5f, 2f, 70)
                    p.shader = LinearGradient(cx + 4f, cy - 9f, cx + 9f, cy, 0xFF5E9448.toInt(), 0xFF335E28.toInt(), Shader.TileMode.CLAMP)
                    c.drawRoundRect(RectF(cx + 5.6f, cy - 9.5f, cx + 8.6f, cy + 1.2f), 1.4f, 1.4f, p)
                    c.drawRoundRect(RectF(cx + 2.8f, cy - 6.2f, cx + 6.2f, cy - 4.0f), 1.0f, 1.0f, p)
                    c.drawRoundRect(RectF(cx + 8.0f, cy - 7.4f, cx + 11.4f, cy - 5.2f), 1.0f, 1.0f, p)
                }
            }
            TerrainType.WATERFALL -> {
                val rockPts = floatArrayOf(cx - 28f, cy - 18f, cx, cy - 30f, cx + 28f, cy - 18f, cx, cy - 6f)
                fillPolyGrad(c, rockPts, 0xFF8C8272.toInt(), 0xFF595146.toInt(), cx - 22f, cy - 28f, cx + 22f, cy - 8f, 0x662B241C, 0.5f)
                SpriteRenderPrimitives.overlayTexture(c, SpriteRenderPrimitives.makePath(rockPts), SurfaceTextures.graniteShader(scale = 0.2f), 155, multiply = true)
                p.shader = LinearGradient(cx, cy - 18f, cx, cy + 6f, 0xFF75C6F5.toInt(), 0xFFD9F3FF.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(cx - 14f, cy - 18f, cx + 14f, cy + 5.5f, p)
                for (i in 0..8) {
                    val fx = cx - 12.5f + i * 3.1f
                    c.drawLine(fx, cy - 18f, fx + 0.4f, cy + 5f, strokePaint(if (i % 2 == 0) 1.05f else 0.55f, 0xCCFFFFFF.toInt()))
                }
                p.shader = RadialGradient(cx, cy + 5.5f, 18f, intArrayOf(0xEEFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 18f, cy + 1f, cx + 18f, cy + 10f), p)
            }
            TerrainType.CLIFF -> {
                drawRockDetailed(c, cx - 6f, cy - 4f, 0xFF8E8372.toInt(), 0xFF574F44.toInt(), 0xFFBFB5A1.toInt(), 17f)
                drawRockDetailed(c, cx + 10f, cy - 1f, 0xFF7E7565.toInt(), 0xFF4B443A.toInt(), 0xFFAFA591.toInt(), 13f)
            }
            TerrainType.PITCH_MARSH -> {
                drawPitchMarshOverlay(c, cx, cy, variant)
            }
            TerrainType.BRIDGE -> {
                drawIsoDiamondShaded(
                    c, cx, cy - 1f, 30f, 14f, 0xFFC2B9A8.toInt(), 0xFF8A8173.toInt(), 0xFF696256.toInt(), 5f,
                    topTexture = SurfaceTextures.stoneShader(scale = 0.065f),
                    sideTexture = SurfaceTextures.stoneShader(scale = 0.065f, skewY = 0.35f),
                    topTexAlpha = 165,
                )
                for (i in -3..3) {
                    c.drawLine(cx - 14f + i * 3.5f, cy - 4f, cx - 10f + i * 3.5f, cy + 4f, strokePaint(0.45f, 0x664D463C))
                }
            }
            TerrainType.FOREST -> {
                when (variant) {
                    0 -> {
                        drawPineTreeDetailed(c, cx - 11.5f, cy - 1.5f, 1.02f)
                        drawPineTreeDetailed(c, cx + 9.5f, cy + 2.5f, 0.94f)
                        drawPineTreeDetailed(c, cx, cy - 5.5f, 1.15f)
                        drawShrub(c, cx - 3f, cy + 4.5f, 3.1f, 0xFF1A3F16.toInt(), 0xFF336628.toInt())
                    }
                    1 -> {
                        drawRoundTreeDetailed(c, cx - 10.5f, cy - 1f, 0xFF23591E.toInt(), 0xFF43872E.toInt(), 0xFF4A2E1A.toInt(), 1.02f)
                        drawRoundTreeDetailed(c, cx + 9.5f, cy + 2f, 0xFF1C4B18.toInt(), 0xFF377325.toInt(), 0xFF3F2616.toInt(), 0.92f)
                        drawRoundTreeDetailed(c, cx + 1f, cy - 5.5f, 0xFF2C6622.toInt(), 0xFF52993A.toInt(), 0xFF4A2E1A.toInt(), 1.12f)
                        drawFlower(c, cx - 2f, cy + 4.5f, 0xFFEBC84B.toInt())
                    }
                    2 -> {
                        drawRoundTreeDetailed(c, cx - 10f, cy, 0xFF9E521B.toInt(), 0xFFD4892C.toInt(), 0xFF472B19.toInt(), 0.98f)
                        drawPineTreeDetailed(c, cx + 10.5f, cy + 1f, 0.98f)
                        drawRoundTreeDetailed(c, cx + 1f, cy - 5.5f, 0xFF8C3B17.toInt(), 0xFFC76822.toInt(), 0xFF472B19.toInt(), 1.08f)
                        drawShrub(c, cx + 2f, cy + 4f, 2.8f, 0xFF284718.toInt(), 0xFF4B7028.toInt())
                    }
                    else -> {
                        drawRoundTreeDetailed(c, cx - 9.5f, cy - 1f, 0xFF2F6422.toInt(), 0xFF5C9E3B.toInt(), 0xFFD9D1C2.toInt(), 1.02f)
                        drawPineTreeDetailed(c, cx + 10f, cy + 1f, 0.94f)
                        drawShrub(c, cx - 1f, cy + 3.2f, 3.4f, 0xFF1D4518.toInt(), 0xFF3A732B.toInt(), 0xFFE6BE44.toInt())
                        drawRockDetailed(c, cx - 8f, cy + 4.5f, 0xFF7D786F.toInt(), 0xFF4E4A44.toInt(), 0xFFA8A296.toInt(), 4.0f)
                    }
                }
            }
            TerrainType.STONE_DEPOSIT -> {
                drawRockDetailed(c, cx - 6f, cy - 2f, 0xFFA8A6A0.toInt(), 0xFF6B6965.toInt(), 0xFFD9D5CC.toInt(), 16f)
                drawRockDetailed(c, cx + 9f, cy + 3f, 0xFF999791.toInt(), 0xFF615F5B.toInt(), 0xFFC7C4BC.toInt(), 12f)
            }
            TerrainType.IRON_DEPOSIT -> {
                drawRockDetailed(c, cx - 5f, cy - 2f, 0xFF5F6878.toInt(), 0xFF39404D.toInt(), 0xFFA3B3CC.toInt(), 17f)
                p.shader = null
                p.color = 0xFFE3BA68.toInt()
                c.drawCircle(cx - 7.5f, cy - 7.5f, 1.8f, p)
                p.color = 0xFFD4E4F5.toInt()
                c.drawCircle(cx + 3f, cy - 2f, 1.6f, p)
            }
            TerrainType.MOUNTAIN -> {
                drawGroundShadow(c, cx + 2f, cy + 7f, 29f, 11f, 88)
                // Organic curved secondary flank ridge behind main peak
                val backPeak = Path().apply {
                    moveTo(cx - 30f, cy + 8f)
                    cubicTo(cx - 24f, cy - 8f, cx - 18f, cy - 22f, cx - 12f, cy - 21f)
                    cubicTo(cx - 6f, cy - 19f, cx + 2f, cy - 4f, cx + 8f, cy + 10f)
                    close()
                }
                p.shader = LinearGradient(cx - 26f, cy - 20f, cx + 6f, cy + 10f, 0xFF8C8272.toInt(), 0xFF564F45.toInt(), Shader.TileMode.CLAMP)
                c.drawPath(backPeak, p)
                SpriteRenderPrimitives.overlayTexture(c, backPeak, SurfaceTextures.graniteShader(scale = 0.16f, variant = variant + 3), 155, multiply = true)

                // Organic multi-ridged central peak with curved scree slopes (no flat pyramid triangles!)
                val mainLeft = Path().apply {
                    moveTo(cx - 28f, cy + 10f)
                    cubicTo(cx - 20f, cy - 2f, cx - 11f, cy - 24f, cx + 1f, cy - 30f)
                    cubicTo(cx + 3f, cy - 18f, cx - 2f, cy - 4f, cx + 3f, cy + 13f)
                    quadTo(cx - 12f, cy + 16f, cx - 28f, cy + 10f)
                    close()
                }
                val mainRight = Path().apply {
                    moveTo(cx + 1f, cy - 30f)
                    cubicTo(cx + 11f, cy - 22f, cx + 22f, cy - 6f, cx + 29f, cy + 9f)
                    quadTo(cx + 16f, cy + 16f, cx + 3f, cy + 13f)
                    cubicTo(cx - 2f, cy - 4f, cx + 3f, cy - 18f, cx + 1f, cy - 30f)
                    close()
                }
                p.shader = LinearGradient(cx - 22f, cy - 28f, cx + 2f, cy + 12f, 0xFFA39886.toInt(), 0xFF6B6256.toInt(), Shader.TileMode.CLAMP)
                c.drawPath(mainLeft, p)
                SpriteRenderPrimitives.overlayTexture(c, mainLeft, SurfaceTextures.graniteShader(scale = 0.16f, variant = variant), 162, multiply = true)
                p.shader = LinearGradient(cx + 2f, cy - 28f, cx + 24f, cy + 12f, 0xFF6B6256.toInt(), 0xFF3A352E.toInt(), Shader.TileMode.CLAMP)
                c.drawPath(mainRight, p)
                SpriteRenderPrimitives.overlayTexture(c, mainRight, SurfaceTextures.graniteShader(scale = 0.16f, variant = variant + 7), 174, multiply = true)

                // Curved alpine snow cap softly following ridge contour
                val snowCap = Path().apply {
                    moveTo(cx - 11f, cy - 16f)
                    cubicTo(cx - 7f, cy - 22f, cx - 2f, cy - 29f, cx + 1f, cy - 30f)
                    cubicTo(cx + 6f, cy - 26f, cx + 10f, cy - 19f, cx + 12f, cy - 14f)
                    cubicTo(cx + 7f, cy - 12f, cx + 4f, cy - 16f, cx + 1f, cy - 11f)
                    cubicTo(cx - 3f, cy - 16f, cx - 7f, cy - 12f, cx - 11f, cy - 16f)
                    close()
                }
                p.shader = LinearGradient(cx - 8f, cy - 30f, cx + 10f, cy - 11f, 0xFFFFFFFF.toInt(), 0xFFC8D4E6.toInt(), Shader.TileMode.CLAMP)
                c.drawPath(snowCap, p)
                p.shader = null

                // Tiny mossy rocky shoulder foothills blending into surrounding ground
                drawRockDetailed(c, cx - 17f, cy + 9f, 0xFF7D7466.toInt(), 0xFF4D463C.toInt(), 0xFFABA18F.toInt(), 9.5f)
                drawRockDetailed(c, cx + 15f, cy + 10f, 0xFF6E6559.toInt(), 0xFF423C34.toInt(), 0xFF9E9484.toInt(), 8.5f)
            }
            else -> return null
        }
        return bmp.asImageBitmap()
    }

    /**
     * Rotates a 2D isometric ground offset (dx, dy) in exact 90° camera-orbit steps matching IsometricMath.gridToScreen.
     */
    private fun rotIso(dx: Float, dy: Float, rotStep: Int): Pair<Float, Float> {
        val r = rotStep and 3
        if (r == 0) return dx to dy
        val gx = (dx + dy * 2f) * 0.5f
        val gy = (dy * 2f - dx) * 0.5f
        val (rx, ry) = when (r) {
            1 -> -gy to gx
            2 -> -gx to -gy
            else -> gy to -gx
        }
        return (rx - ry) to ((rx + ry) * 0.5f)
    }

    /**
     * Draws authentic back-side architectural details (service door, stone buttress, woodpile, shuttered slit)
     * so buildings viewed from the rear (rotStep == 2) are richly detailed rather than blank or cloned.
     */
    private fun drawRearServiceDetails(
        c: Canvas,
        cx: Float,
        by: Float,
        halfW: Float,
        wallH: Float,
        stone: Boolean,
        seed: Int,
    ) {
        val p = fillPaint()
        // Stone/timber corner buttress pilasters reinforcing rear wall
        val pilCol = if (stone) 0xFF6B6255.toInt() else 0xFF593A22.toInt()
        for (side in listOf(-1f, 1f)) {
            val px = cx + side * halfW * 0.52f
            val py = by + halfW * 0.24f
            c.drawLine(px, py + 1.5f, px, py - wallH * 0.88f, strokePaint(2.4f, pilCol))
        }
        // Small recessed wooden rear service door or narrow ventilation slit
        if (wallH >= 14f) {
            val dx = cx + ((seed and 1) * 2 - 1) * halfW * 0.30f
            drawArchedDoor(c, dx, by + 4.8f, 4.4f, 6.8f)
            // Shuttered narrow rear window opposite the service door
            val wx = cx - ((seed and 1) * 2 - 1) * halfW * 0.34f
            p.shader = null
            p.color = 0xFF2B2118.toInt()
            c.drawRect(wx - 1.8f, by - wallH * 0.55f, wx + 1.8f, by - wallH * 0.28f, p)
            c.drawLine(wx, by - wallH * 0.55f, wx, by - wallH * 0.28f, strokePaint(0.55f, 0xFF7D5836.toInt()))
        } else {
            // Slatted timber brace on smaller rear walls
            c.drawLine(cx - halfW * 0.55f, by - wallH * 0.2f, cx, by - wallH * 0.72f, strokePaint(1.1f, 0xAA422A18.toInt()))
            c.drawLine(cx + halfW * 0.55f, by - wallH * 0.2f, cx, by - wallH * 0.72f, strokePaint(1.1f, 0xAA422A18.toInt()))
        }
        // Stacked firewood logs resting against the rear foundation
        val logX = cx - halfW * 0.25f
        val logY = by + 5.0f
        p.shader = LinearGradient(logX - 4f, logY - 2f, logX + 4f, logY + 2f, 0xFF8C5B32.toInt(), 0xFF422814.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(logX - 4.2f, logY - 1.8f, logX + 4.2f, logY + 1.6f), 1.0f, 1.0f, p)
        c.drawRoundRect(RectF(logX - 3.2f, logY - 3.8f, logX + 3.2f, logY - 0.8f), 1.0f, 1.0f, p)
        p.shader = null
    }

    /**
     * Draws authentic side-elevation masonry/timber bracing, shuttered casement & drainage spout for rotStep 1 & 3.
     */
    private fun drawSideElevationDetails(
        c: Canvas,
        cx: Float,
        by: Float,
        halfW: Float,
        wallH: Float,
        rotStep: Int,
        stone: Boolean,
    ) {
        val dir = if ((rotStep and 3) == 1) 1f else -1f
        val p = fillPaint()
        // Side gable timber beam / stone stringcourse
        val courseCol = if (stone) 0x885A5247.toInt() else 0xAA4A301B.toInt()
        c.drawLine(cx - halfW * 0.72f, by - wallH * 0.45f, cx, by - wallH * 0.45f + halfW * 0.34f, strokePaint(1.0f, courseCol))
        c.drawLine(cx, by - wallH * 0.45f + halfW * 0.34f, cx + halfW * 0.72f, by - wallH * 0.45f, strokePaint(1.0f, courseCol))
        // Side rainwater gargoyle / wooden spout on taller walls
        if (wallH >= 15f) {
            val sx = cx + dir * halfW * 0.56f
            val sy = by - wallH * 0.84f
            c.drawLine(sx, sy, sx + dir * 3.6f, sy + 1.5f, strokePaint(1.2f, 0xFF3E3A35.toInt()))
        }
        // Small iron-bound crate beside side wall
        val bx = cx - dir * halfW * 0.56f
        val byOff = by + 4.4f
        p.shader = null
        p.color = 0xFF7A5230.toInt()
        c.drawRect(bx - 2.6f, byOff - 3.6f, bx + 2.6f, byOff + 0.8f, p)
        c.drawRect(bx - 2.6f, byOff - 3.6f, bx + 2.6f, byOff + 0.8f, strokePaint(0.55f, 0xFF382210.toInt()))
    }

    private fun buildBuildingSprite(
        type: BuildingType,
        faction: Faction,
        level: Int = 1,
        variant: Int = 0,
        rotStep: Int = 0,
    ): ImageBitmap {
        val (bmp, c) = newScaledSprite(68, 76, buildingScale)
        val cx = 34f
        val by = 52f
        val rot = rotStep and 3
        val isBack = rot == 2
        val isSide = rot == 1 || rot == 3
        // Subtle directional sun shading synced to world NW light across all 4 rotated quadrants
        val shade = when (rot) {
            0 -> 1.00f
            1 -> 0.94f
            2 -> 0.88f
            else -> 0.97f
        }
        val stoneL = adjustColor(if (faction == Faction.ENEMY) 0xFF706A6E.toInt() else 0xFFE3D2AF.toInt(), shade)
        val stoneM = adjustColor(if (faction == Faction.ENEMY) 0xFF524C52.toInt() else 0xFFBFA982.toInt(), shade)
        val stoneD = adjustColor(if (faction == Faction.ENEMY) 0xFF363136.toInt() else 0xFF8C7756.toInt(), shade)
        val adobeL = adjustColor(if (faction == Faction.ENEMY) 0xFFB8A39A.toInt() else 0xFFE6CFA5.toInt(), shade)
        val adobeM = adjustColor(if (faction == Faction.ENEMY) 0xFF8F7D76.toInt() else 0xFFCDB080.toInt(), shade)
        val adobeD = adjustColor(if (faction == Faction.ENEMY) 0xFF6B5B55.toInt() else 0xFF9C8157.toInt(), shade)
        val roof = adjustColor(if (faction == Faction.ENEMY) 0xFF6B242B.toInt() else 0xFFA64129.toInt(), shade)
        val wood = adjustColor(0xFF855835.toInt(), shade)
        val woodL = adjustColor(0xFFB0804F.toInt(), shade)
        val woodD = adjustColor(0xFF52351F.toInt(), shade)
        val s = type.ordinal * 7 + variant * 13 + level * 5 + rot * 19
        val sideSign = if (rot == 1 || rot == 2) -1f else 1f
        val (shX, shY) = rotIso(1.5f, 3f, rot)

        // Cinematic soft contact ambient-occlusion ground shadow subtly shifting with camera orbit
        drawGroundShadow(c, cx + shX * 0.45f, by + 3f + shY * 0.25f, 29f, 13.5f, 112)

        when (type) {
            BuildingType.KEEP -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 28f, 14f, 24f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawIsoBoxDetailed(c, cx, by - 14f, 16f, 8f, 28f, stoneL, stoneM, stoneD, texturedStone = true, seed = s + 3)
                drawBattlementsDetailed(c, cx, by - 42f, 16f, 8f, stoneL, stoneM, stoneD)
                drawBattlementsDetailed(c, cx, by - 22f, 28f, 14f, stoneL, stoneM, stoneD)
                when (rot) {
                    0 -> {
                        drawArchedDoor(c, cx + 10f, by + 5f, 9f, 12f, portcullis = true)
                        drawGlowWindow(c, cx - 12f, by - 9f, 4f, 6f)
                        drawGlowWindow(c, cx - 5f, by - 29f, 4f, 6f)
                        drawGlowWindow(c, cx + 5f, by - 29f, 4f, 6f)
                    }
                    1 -> {
                        drawArchedDoor(c, cx - 10f, by + 5f, 8.5f, 11.5f, portcullis = true)
                        drawGlowWindow(c, cx + 12f, by - 9f, 4f, 6f)
                        drawGlowWindow(c, cx + 6f, by - 29f, 3.8f, 6f)
                        drawSideElevationDetails(c, cx, by, 26f, 24f, rot, stone = true)
                    }
                    2 -> {
                        drawRearServiceDetails(c, cx, by, 26f, 24f, stone = true, seed = s)
                        drawGlowWindow(c, cx - 6f, by - 30f, 3.4f, 5.5f, warm = false)
                        drawGlowWindow(c, cx + 6f, by - 30f, 3.4f, 5.5f, warm = false)
                    }
                    else -> {
                        drawGlowWindow(c, cx - 12f, by - 10f, 4f, 6f)
                        drawGlowWindow(c, cx + 11f, by - 9f, 3.6f, 5.5f, warm = false)
                        drawGlowWindow(c, cx - 6f, by - 29f, 3.8f, 6f)
                        drawSideElevationDetails(c, cx, by, 26f, 24f, rot, stone = true)
                    }
                }
                val (b1x, _) = rotIso(4f, 2f, rot)
                val (b2x, _) = rotIso(-22f, 2f, rot)
                drawBannerDetailed(c, cx + b1x.coerceIn(-12f, 12f), by - 44f, faction)
                drawBannerDetailed(c, cx + b2x.coerceIn(-22f, 22f), by - 22f, faction)
            }
            BuildingType.WOOD_WALL -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 26f, 13f, 20f, woodL, wood, woodD, texturedWood = true, seed = s)
                for (i in -3..3) {
                    val sx = cx + i * 7f
                    drawIsoBoxDetailed(c, sx, by + 1f, 2.2f, 1.2f, 24f, woodL, wood, woodD)
                    fillPolyGrad(c, floatArrayOf(sx - 2.2f, by - 23f, sx, by - 29f, sx + 2.2f, by - 23f), 0xFFC99A68.toInt(), wood, sx - 2f, by - 29f, sx + 2f, by - 23f)
                }
            }
            BuildingType.WOOD_STAIRS -> {
                for (step in 0 until 5) {
                    val (rx, ry) = rotIso(-16f + step * 6.5f, 4f - step * 3.2f, rot)
                    val sx = cx + rx * 0.9f
                    val sy = by + 4f + ry * 0.55f - step * 2.2f
                    drawIsoBoxDetailed(c, sx, sy, 6f, 3.2f, 7f + step * 4.2f, woodL, wood, woodD, texturedWood = true, seed = s + step)
                }
                val (h0x, h0y) = rotIso(-18f, 3f, rot)
                val (h1x, h1y) = rotIso(14f, -3f, rot)
                c.drawLine(cx + h0x * 0.9f, by - 2f + h0y * 0.4f, cx + h1x * 0.9f, by - 21f + h1y * 0.4f, strokePaint(1.5f, woodL))
            }
            BuildingType.WOOD_GATE -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 28f, 14f, 23f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawIsoBoxDetailed(c, cx - 21f, by - 2f, 5f, 3f, 26f, woodL, wood, woodD, texturedWood = true)
                drawIsoBoxDetailed(c, cx + 21f, by - 2f, 5f, 3f, 26f, woodL, wood, woodD, texturedWood = true)
                drawArchedDoor(c, cx, by + 7f, 14f, 16f, portcullis = true)
            }
            BuildingType.WOOD_TOWER -> {
                for (dx in listOf(-12f, 12f)) {
                    c.drawLine(cx + dx, by + 3f, cx + dx, by - 22f, strokePaint(3.2f, woodD))
                }
                c.drawLine(cx - 12f, by, cx + 12f, by - 18f, strokePaint(1.5f, wood))
                c.drawLine(cx + 12f, by, cx - 12f, by - 18f, strokePaint(1.5f, wood))
                drawIsoBoxDetailed(c, cx, by - 20f, 17f, 9f, 13f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 33f, 20f, 10f, 14f, roof, shingleLines = 4)
                drawGlowWindow(c, cx - 6f, by - 26f, 3.2f, 4.5f)
                drawBannerDetailed(c, cx + 7f, by - 38f, faction)
            }
            BuildingType.TIMBER_KEEP -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 27f, 13f, 20f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawIsoBoxDetailed(c, cx, by - 14f, 15f, 8f, 22f, woodL, 0xFF966439.toInt(), woodD, texturedWood = true, seed = s + 2)
                drawPitchedRoof(c, cx, by - 36f, 18f, 9f, 15f, roof, shingleLines = 5)
                drawArchedDoor(c, cx, by + 6f, 10f, 12f)
                drawGlowWindow(c, cx - 10f, by - 8f, 3.5f, 5f)
                drawBannerDetailed(c, cx + 4f, by - 45f, faction)
            }
            BuildingType.STONE_KEEP -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 29f, 14f, 24f, 0xFFD9D2C5.toInt(), 0xFFA6A095.toInt(), 0xFF706B63.toInt(), texturedStone = true, seed = s)
                drawIsoBoxDetailed(c, cx, by - 16f, 17f, 9f, 28f, 0xFFE3DDD0.toInt(), 0xFFB0AAA0.toInt(), 0xFF7A756C.toInt(), texturedStone = true, seed = s + 5)
                drawBattlementsDetailed(c, cx, by - 44f, 17f, 9f, 0xFFE8E2D5.toInt(), 0xFFB0AAA0.toInt(), 0xFF7A756C.toInt())
                drawBattlementsDetailed(c, cx, by - 22f, 29f, 14f, 0xFFD9D2C5.toInt(), 0xFFA6A095.toInt(), 0xFF706B63.toInt())
                drawArchedDoor(c, cx, by + 6f, 10f, 13f, portcullis = true)
                drawGlowWindow(c, cx - 6f, by - 29f, 4f, 6f)
                drawBannerDetailed(c, cx + 6f, by - 46f, faction)
                drawBannerDetailed(c, cx - 20f, by - 24f, faction)
            }
            BuildingType.CITADEL_KEEP -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 30f, 15f, 28f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawCylinderTower(c, cx - 19f, by - 2f, 8.5f, 44f, stoneL, stoneM, stoneD)
                drawCylinderTower(c, cx + 19f, by - 2f, 8.5f, 44f, stoneL, stoneM, stoneD)
                drawIsoBoxDetailed(c, cx, by - 20f, 14f, 7f, 32f, stoneL, stoneM, stoneD, texturedStone = true, seed = s + 4)
                drawBattlementsDetailed(c, cx, by - 52f, 14f, 7f, 0xFFF2ECE0.toInt(), stoneM, stoneD)
                drawArchedDoor(c, cx, by + 7f, 11f, 13f, portcullis = true)
                drawGlowWindow(c, cx - 5f, by - 36f, 4f, 6f)
                drawBannerDetailed(c, cx - 20f, by - 46f, faction)
                drawBannerDetailed(c, cx + 16f, by - 46f, faction)
            }
            BuildingType.DESERT_PALACE_KEEP -> {
                val sandL = 0xFFF5DBAA.toInt()
                val sandM = 0xFFD9B677.toInt()
                val sandD = 0xFFAB8B52.toInt()
                drawIsoBoxDetailed(c, cx, by + 2f, 30f, 15f, 22f, sandL, sandM, sandD, texturedStone = true, seed = s)
                drawIsoBoxDetailed(c, cx, by - 16f, 17f, 9f, 18f, sandL, sandM, sandD, texturedStone = true, seed = s + 3)
                // Shimmering golden onion dome
                val p = fillPaint()
                p.shader = RadialGradient(cx - 4f, by - 44f, 15f, intArrayOf(0xFFFFF0A8.toInt(), 0xFFF2C94C.toInt(), 0xFFB8841D.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 14f, by - 52f, cx + 14f, by - 28f), p)
                c.drawLine(cx, by - 52f, cx, by - 59f, strokePaint(1.1f, 0xFFFFE58F.toInt()))
                drawCylinderTower(c, cx - 20f, by - 8f, 4.5f, 30f, sandL, sandM, sandD)
                drawCylinderTower(c, cx + 20f, by - 8f, 4.5f, 30f, sandL, sandM, sandD)
                drawArchedDoor(c, cx, by + 7f, 11f, 12f)
                drawGlowWindow(c, cx - 6f, by - 26f, 4.5f, 7f)
                drawGlowWindow(c, cx + 6f, by - 26f, 4.5f, 7f)
                drawBannerDetailed(c, cx + 18f, by - 38f, faction)
            }
            BuildingType.ROYAL_FORTRESS -> {
                drawIsoBoxDetailed(c, cx, by + 3f, 32f, 16f, 26f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawCylinderTower(c, cx - 20f, by, 9.5f, 42f, stoneL, stoneM, stoneD)
                drawCylinderTower(c, cx + 20f, by, 9.5f, 42f, stoneL, stoneM, stoneD)
                drawIsoBoxDetailed(c, cx, by - 18f, 16f, 8f, 32f, 0xFFF2E8CE.toInt(), stoneM, stoneD, texturedStone = true, seed = s + 6)
                drawPitchedRoof(c, cx - 20f, by - 42f, 10.5f, 5f, 15f, 0xFF285282.toInt(), 3)
                drawPitchedRoof(c, cx + 20f, by - 42f, 10.5f, 5f, 15f, 0xFF285282.toInt(), 3)
                drawPitchedRoof(c, cx, by - 50f, 13f, 6.5f, 18f, 0xFFE6BA38.toInt(), 4)
                drawArchedDoor(c, cx, by + 7f, 12f, 14f, portcullis = true)
                drawGlowWindow(c, cx - 6f, by - 34f, 4f, 6f)
                drawGlowWindow(c, cx + 6f, by - 34f, 4f, 6f)
                drawBannerDetailed(c, cx + 2f, by - 58f, faction)
            }
            BuildingType.WALL -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 26f, 13f, 22f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawBattlementsDetailed(c, cx, by - 20f, 26f, 13f, stoneL, stoneM, stoneD)
            }
            BuildingType.STAIRS -> {
                for (step in 0 until 5) {
                    val (rx, ry) = rotIso(-16f + step * 6.5f, 4f - step * 3.2f, rot)
                    val sx = cx + rx * 0.9f
                    val sy = by + 4f + ry * 0.55f - step * 2.2f
                    drawIsoBoxDetailed(c, sx, sy, 6f, 3.2f, 7f + step * 4.2f, stoneL, stoneM, stoneD, texturedStone = true, seed = s + step)
                }
                val (h0x, h0y) = rotIso(-18f, 3f, rot)
                val (h1x, h1y) = rotIso(14f, -3f, rot)
                c.drawLine(cx + h0x * 0.9f, by - 2f + h0y * 0.4f, cx + h1x * 0.9f, by - 21f + h1y * 0.4f, strokePaint(1.5f, woodL))
            }
            BuildingType.GATE, BuildingType.DRAWBRIDGE -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 28f, 14f, 26f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawBattlementsDetailed(c, cx, by - 24f, 28f, 14f, stoneL, stoneM, stoneD)
                drawArchedDoor(c, cx, by + 7f, 14f, 17f, portcullis = type == BuildingType.GATE)
                if (type == BuildingType.DRAWBRIDGE) {
                    fillPolyGrad(c, floatArrayOf(cx - 7f, by + 7f, cx + 7f, by + 7f, cx + 11f, by + 16f, cx - 3f, by + 16f), woodL, woodD, cx - 6f, by + 7f, cx + 8f, by + 16f, 0x8824160E.toInt(), 0.5f)
                }
                drawGlowWindow(c, cx - 14f, by - 11f, 3.2f, 5f)
                drawGlowWindow(c, cx + 14f, by - 11f, 3.2f, 5f)
            }
            BuildingType.WATCHTOWER -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 15f, 8f, 38f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawBattlementsDetailed(c, cx, by - 36f, 15f, 8f, stoneL, stoneM, stoneD)
                drawGlowWindow(c, cx - 5f, by - 22f, 3f, 6f, warm = false)
                drawGlowWindow(c, cx + 5f, by - 15f, 3f, 5f)
                drawBannerDetailed(c, cx + 2f, by - 40f, faction)
            }
            BuildingType.SQUARE_TOWER -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 22f, 11f, 42f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawBattlementsDetailed(c, cx, by - 40f, 22f, 11f, stoneL, stoneM, stoneD)
                drawGlowWindow(c, cx - 9f, by - 22f, 3.8f, 7f)
                drawGlowWindow(c, cx + 8f, by - 22f, 3.8f, 7f)
                drawBannerDetailed(c, cx + 6f, by - 44f, faction)
            }
            BuildingType.ROUND_TOWER -> {
                drawCylinderTower(c, cx, by + 2f, 20f, 46f, stoneL, stoneM, stoneD)
                drawGlowWindow(c, cx - 6f, by - 24f, 4f, 8f)
                drawGlowWindow(c, cx + 7f, by - 18f, 3.5f, 7f)
                drawBannerDetailed(c, cx + 1f, by - 51f, faction)
            }
            BuildingType.KILLING_PIT -> {
                drawIsoDiamondShaded(c, cx, by, 24f, 12f, 0xFF4F3E28.toInt(), 0xFF3A2D1D.toInt(), 0xFF281E13.toInt(), 3f)
                for (i in -2..2) {
                    val sx = cx + i * 7f
                    val sy = by + abs(i) * 2f
                    c.drawLine(sx, sy + 2f, sx, sy - 8f, strokePaint(1.4f, 0xFFD4DDE8.toInt()))
                }
            }
            BuildingType.BRAZIER -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 10f, 5f, 10f, 0xFF6B675F.toInt(), 0xFF4E4A44.toInt(), 0xFF36332E.toInt(), texturedStone = true)
                val p = fillPaint()
                p.shader = RadialGradient(cx, by - 12f, 16f, intArrayOf(0xCCFFE066.toInt(), 0x66FF771A, Color.TRANSPARENT), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
                c.drawCircle(cx, by - 12f, 16f, p)
                p.shader = null
                p.color = 0xFFEB6A1A.toInt()
                c.drawOval(RectF(cx - 5f, by - 17f, cx + 5f, by - 7f), p)
                p.color = 0xFFFFE57F.toInt()
                c.drawOval(RectF(cx - 2.6f, by - 15f, cx + 2.6f, by - 9f), p)
            }
            BuildingType.FISHING_DOCK -> {
                drawIsoDiamondShaded(c, cx, by + 2f, 26f, 13f, 0xFF2D82C4.toInt(), 0xFF1F5480.toInt(), 0xFF153A59.toInt(), 4f)
                drawIsoBoxDetailed(c, cx - 8f, by - 2f, 14f, 7f, 11f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx - 8f, by - 12f, 16f, 8f, 11f, 0xFF42627A.toInt(), 4)
                drawIsoBoxDetailed(c, cx + 13f, by - 1f, 9f, 4f, 3f, woodL, wood, woodD, texturedWood = true)
                drawBarrel(c, cx + 10f, by - 4f, 4.5f, 5.5f)
            }
            BuildingType.APPLE_ORCHARD -> {
                drawIsoDiamondShaded(c, cx, by, 28f, 14f, 0xFF5D913B.toInt(), 0xFF426629.toInt(), 0xFF304A1D.toInt(), 4f)
                drawRoundTreeDetailed(c, cx - 12f, by - 1f, 0xFF3A7D30.toInt(), 0xFF66B54C.toInt(), wood, 0.85f, fruitsColor = 0xFFE33629.toInt())
                drawRoundTreeDetailed(c, cx + 11f, by - 1f, 0xFF337029.toInt(), 0xFF58A340.toInt(), wood, 0.85f, fruitsColor = 0xFFE33629.toInt())
                drawRoundTreeDetailed(c, cx, by - 8f, 0xFF418733.toInt(), 0xFF72C253.toInt(), wood, 0.92f, fruitsColor = 0xFFE33629.toInt())
            }
            BuildingType.DAIRY_FARM -> {
                drawIsoBoxDetailed(c, cx - 4f, by, 18f, 9f, 13f, 0xFFE8D5B8.toInt(), 0xFFC7B08C.toInt(), 0xFF998364.toInt(), texturedWood = true, seed = s)
                drawPitchedRoof(c, cx - 4f, by - 12f, 20f, 10f, 13f, 0xFF96562E.toInt(), 4)
                val p = fillPaint()
                p.shader = LinearGradient(cx + 10f, by - 5f, cx + 21f, by + 3f, 0xFFFFDE66.toInt(), 0xFFC99322.toInt(), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx + 11f, by - 2f, cx + 20f, by + 4f), p)
                c.drawOval(RectF(cx + 12f, by - 6f, cx + 20f, by - 1f), p)
            }
            BuildingType.HOPS_FARM -> {
                drawIsoDiamondShaded(c, cx, by, 28f, 14f, 0xFF4B7030.toInt(), 0xFF395524.toInt(), 0xFF283D18.toInt(), 4f)
                for (i in -2..2) {
                    val hx = cx + i * 8f
                    c.drawLine(hx, by + 2f, hx, by - 19f, strokePaint(1.5f, woodD))
                    drawShrub(c, hx, by - 11f, 3.6f, 0xFF4B8A35.toInt(), 0xFF84C957.toInt())
                }
            }
            BuildingType.BREWERY -> {
                drawIsoBoxDetailed(c, cx, by, 21f, 10f, 16f, woodL, 0xFF9C6E3D.toInt(), woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 15f, 23f, 11f, 14f, 0xFF853822.toInt(), 5)
                drawBarrel(c, cx + 14f, by + 4f, 6f, 8f)
                drawGlowWindow(c, cx - 8f, by - 7f, 4f, 5f)
            }
            BuildingType.PITCH_RIG -> {
                drawIsoDiamondShaded(c, cx, by + 2f, 26f, 13f, 0xFF2B2826.toInt(), 0xFF1F1C1B.toInt(), 0xFF141211.toInt(), 4f)
                c.drawLine(cx - 11f, by + 2f, cx - 4f, by - 22f, strokePaint(1.8f, wood))
                c.drawLine(cx + 11f, by + 2f, cx + 4f, by - 22f, strokePaint(1.8f, wood))
                c.drawLine(cx - 8f, by - 18f, cx + 8f, by - 18f, strokePaint(1.8f, woodL))
                drawBarrel(c, cx, by + 3f, 8f, 9f)
            }
            BuildingType.CHARCOAL -> {
                drawIsoBoxDetailed(c, cx, by, 18f, 9f, 12f, 0xFF4F4B45.toInt(), 0xFF393530.toInt(), 0xFF262320.toInt(), texturedStone = true, seed = s)
                drawGlowWindow(c, cx - 5f, by - 1f, 5.5f, 4.5f)
                drawIsoBoxDetailed(c, cx, by - 12f, 5f, 3f, 7f, 0xFF8C8882.toInt(), 0xFF66625C.toInt(), 0xFF474440.toInt())
            }
            BuildingType.TANNERY -> {
                drawIsoBoxDetailed(c, cx, by, 20f, 10f, 12f, woodL, 0xFF704B2A.toInt(), woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 12f, 21f, 10f, 10f, 0xFF704529.toInt(), 4)
                fillPolyGrad(c, floatArrayOf(cx - 15f, by - 14f, cx - 3f, by - 14f, cx - 5f, by - 5f, cx - 13f, by - 5f), 0xFFD9985A.toInt(), 0xFF9C602B.toInt(), cx - 15f, by - 14f, cx - 5f, by - 5f, 0x88382010.toInt(), 0.4f)
            }
            BuildingType.OX_TETHER -> {
                drawIsoDiamondShaded(c, cx, by, 22f, 11f, 0xFF9E865A.toInt(), 0xFF73603E.toInt(), 0xFF57472C.toInt(), 4f)
                drawIsoBoxDetailed(c, cx - 4f, by - 1f, 8f, 4f, 6f, woodL, wood, woodD, texturedWood = true)
                c.drawCircle(cx + 12f, by - 2f, 4.2f, fillPaint().apply { color = 0xFFEAE0CC.toInt() })
            }
            BuildingType.INN -> {
                drawIsoBoxDetailed(c, cx, by, 24f, 12f, 18f, 0xFFE8D3AE.toInt(), 0xFFCDB288.toInt(), 0xFF9C845E.toInt(), texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 17f, 26f, 13f, 16f, 0xFF993926.toInt(), 5)
                drawArchedDoor(c, cx - 4f, by + 6f, 8f, 10f)
                drawGlowWindow(c, cx + 10f, by - 7f, 5f, 5f)
                drawBannerDetailed(c, cx + 16f, by - 22f, faction)
            }
            BuildingType.WELL -> {
                drawIsoDiamondShaded(c, cx, by, 18f, 9f, 0xFFB8B2A8.toInt(), 0xFF827D75.toInt(), 0xFF635F58.toInt(), 4f)
                drawCylinderTower(c, cx, by - 1f, 8.5f, 7f, 0xFFB0AAA0.toInt(), 0xFF8C867C.toInt(), 0xFF66625B.toInt())
                c.drawOval(RectF(cx - 6f, by - 10f, cx + 6f, by - 5f), fillPaint().apply { color = 0xFF287DB8.toInt() })
                c.drawLine(cx - 7f, by - 6f, cx - 7f, by - 20f, strokePaint(1.5f, woodD))
                c.drawLine(cx + 7f, by - 6f, cx + 7f, by - 20f, strokePaint(1.5f, woodD))
                drawPitchedRoof(c, cx, by - 19f, 11f, 6f, 7f, roof, 3)
            }
            BuildingType.APOTHECARY -> {
                drawIsoBoxDetailed(c, cx, by, 19f, 10f, 16f, 0xFFEDE4D2.toInt(), 0xFFD4C8B3.toInt(), 0xFFA69A86.toInt(), texturedStone = true, seed = s)
                drawPitchedRoof(c, cx, by - 15f, 21f, 10f, 13f, 0xFF2B7A6C.toInt(), 5)
                drawGlowWindow(c, cx - 6f, by - 7f, 3.8f, 5f)
                c.drawLine(cx, by - 24f, cx, by - 18f, strokePaint(1.6f, 0xFFEBF7F2.toInt()))
                c.drawLine(cx - 3f, by - 21f, cx + 3f, by - 21f, strokePaint(1.6f, 0xFFEBF7F2.toInt()))
            }
            BuildingType.CHAPEL, BuildingType.CHURCH, BuildingType.CATHEDRAL -> {
                val sc = when (type) {
                    BuildingType.CHAPEL -> 0.82f
                    BuildingType.CHURCH -> 1.0f
                    else -> 1.18f
                }
                drawIsoBoxDetailed(c, cx, by + 2f, 22f * sc, 11f * sc, 21f * sc, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawIsoBoxDetailed(c, cx - 6f * sc, by - 10f * sc, 8.5f * sc, 4.5f * sc, 26f * sc, stoneL, stoneM, stoneD, texturedStone = true, seed = s + 2)
                drawPitchedRoof(c, cx - 6f * sc, by - 36f * sc, 9.5f * sc, 5f * sc, 16f * sc, 0xFF2A5E91.toInt(), 4)
                drawArchedDoor(c, cx + 5f * sc, by + 6f, 7.5f * sc, 11f * sc)
                drawGlowWindow(c, cx - 10f * sc, by - 7f * sc, 4.5f * sc, 7.5f * sc)
                drawGlowWindow(c, cx + 10f * sc, by - 7f * sc, 4.5f * sc, 7.5f * sc)
            }
            BuildingType.GARDEN -> {
                drawIsoDiamondShaded(c, cx, by, 26f, 13f, 0xFF52A346.toInt(), 0xFF397031.toInt(), 0xFF274D21.toInt(), 3f)
                val p = fillPaint()
                p.shader = RadialGradient(cx, by, 9f, intArrayOf(0xFF7AD4FF.toInt(), 0xFF2473B5.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 9f, by - 4.5f, cx + 9f, by + 4.5f), p)
                drawFlower(c, cx - 15f, by - 1f, 0xFFE85A71.toInt())
                drawFlower(c, cx + 15f, by - 1f, 0xFFF7D54A.toInt())
                drawFlower(c, cx - 10f, by + 5f, 0xFFAA7AE0.toInt())
                drawFlower(c, cx + 10f, by + 5f, 0xFFE85A71.toInt())
            }
            BuildingType.STATUE -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 13f, 7f, 10f, stoneL, stoneM, stoneD, texturedStone = true)
                val p = fillPaint()
                p.shader = LinearGradient(cx - 4f, by - 32f, cx + 4f, by - 8f, 0xFFFFEB94.toInt(), 0xFFB8841D.toInt(), Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(cx - 4f, by - 26f, cx + 4f, by - 8f), 2f, 2f, p)
                c.drawCircle(cx, by - 29.5f, 3.6f, p)
            }
            BuildingType.MAYPOLE -> {
                drawIsoDiamondShaded(c, cx, by, 20f, 10f, 0xFF5D913F.toInt(), 0xFF44692E.toInt(), 0xFF304A20.toInt(), 3f)
                c.drawLine(cx, by + 2f, cx, by - 38f, strokePaint(2.6f, 0xFFF2DFB6.toInt()))
                c.drawLine(cx, by - 35f, cx - 13f, by - 18f, strokePaint(1.1f, 0xFFD93829.toInt()))
                c.drawLine(cx, by - 35f, cx + 13f, by - 18f, strokePaint(1.1f, 0xFF2D6296.toInt()))
                c.drawLine(cx, by - 35f, cx - 8f, by - 12f, strokePaint(1.1f, 0xFFF2C94C.toInt()))
            }
            BuildingType.STOCKS -> {
                drawIsoDiamondShaded(c, cx, by, 18f, 9f, 0xFF7D6B52.toInt(), 0xFF5E4F3C.toInt(), 0xFF423629.toInt(), 3f)
                drawIsoBoxDetailed(c, cx, by - 9f, 10f, 3f, 6f, woodL, wood, woodD, texturedWood = true)
                c.drawLine(cx - 7f, by + 2f, cx - 7f, by - 9f, strokePaint(2.2f, woodD))
                c.drawLine(cx + 7f, by + 2f, cx + 7f, by - 9f, strokePaint(2.2f, woodD))
            }
            BuildingType.GALLOWS -> {
                drawIsoDiamondShaded(c, cx, by, 20f, 10f, 0xFF594C3E.toInt(), 0xFF40362C.toInt(), 0xFF2C241D.toInt(), 4f)
                c.drawLine(cx - 9f, by + 2f, cx - 9f, by - 34f, strokePaint(2.8f, woodD))
                c.drawLine(cx - 9f, by - 34f, cx + 11f, by - 34f, strokePaint(2.8f, woodD))
                c.drawLine(cx + 6f, by - 34f, cx + 6f, by - 15f, strokePaint(1.0f, 0xFFC9BA9B.toInt()))
            }
            BuildingType.MERCENARY_POST -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 24f, 12f, 9f, 0xFFB8965E.toInt(), 0xFF8C6E42.toInt(), 0xFF634D2D.toInt(), texturedWood = true)
                drawPitchedRoof(c, cx, by - 6f, 23f, 11f, 20f, 0xFF962A24.toInt(), 4)
                drawBannerDetailed(c, cx + 10f, by - 22f, faction)
            }
            BuildingType.ARMOURER -> {
                drawIsoBoxDetailed(c, cx, by, 21f, 11f, 16f, 0xFF828A94.toInt(), 0xFF5E646E.toInt(), 0xFF3F444D.toInt(), texturedStone = true, seed = s)
                drawPitchedRoof(c, cx, by - 15f, 22f, 11f, 12f, 0xFF4B525C.toInt(), 4)
                drawIsoBoxDetailed(c, cx + 9f, by - 18f, 4f, 2.5f, 14f, 0xFF6B6762.toInt(), 0xFF4D4A47.toInt(), 0xFF33312F.toInt(), texturedStone = true)
                drawGlowWindow(c, cx - 8f, by - 6f, 4.5f, 5f)
            }
            BuildingType.FLETCHER -> {
                drawIsoBoxDetailed(c, cx, by, 19f, 10f, 13f, woodL, 0xFF7D5834.toInt(), woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 12f, 21f, 10f, 11f, 0xFF634224.toInt(), 4)
                val p = fillPaint()
                p.color = 0xFFF2ECE1.toInt(); c.drawCircle(cx + 12f, by - 9f, 4.6f, p)
                p.color = 0xFFC7382B.toInt(); c.drawCircle(cx + 12f, by - 9f, 2.8f, p)
                p.color = 0xFFF2C94C.toInt(); c.drawCircle(cx + 12f, by - 9f, 1.1f, p)
            }
            BuildingType.POLETURNER -> {
                drawIsoBoxDetailed(c, cx, by, 19f, 10f, 13f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 12f, 21f, 10f, 11f, 0xFF5A3B22.toInt(), 4)
                c.drawLine(cx - 14f, by + 2f, cx - 14f, by - 25f, strokePaint(1.2f, 0xFFC4CCD6.toInt()))
                c.drawLine(cx - 10f, by + 2f, cx - 10f, by - 25f, strokePaint(1.2f, 0xFFC4CCD6.toInt()))
            }
            BuildingType.OIL_SMELTER -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 20f, 10f, 14f, 0xFF5E5854.toInt(), 0xFF423E3B.toInt(), 0xFF282523.toInt(), texturedStone = true, seed = s)
                drawGlowWindow(c, cx - 7f, by - 4f, 6f, 4f)
                c.drawOval(RectF(cx - 10f, by - 21f, cx + 10f, by - 12f), fillPaint().apply { color = 0xFF1A191C.toInt() })
                c.drawOval(RectF(cx - 7f, by - 19.5f, cx + 7f, by - 14f), fillPaint().apply { color = 0xFFFF6D1F.toInt() })
            }
            BuildingType.HOUSE -> {
                // Distinct Persian rural & merchant dwellings by variant + true 4-sided 360° architecture + L1-L3 upgrades
                val effVariant = if (level >= 3 && variant < 2) variant + 2 else variant
                if (level >= 2) {
                    drawStonePlinth(c, cx, by + 1f, 19.5f, 9.8f, 3.0f, seed = s)
                }
                when (effVariant and 3) {
                    0 -> {
                        // Variant 0: Rural mud-brick / kahgel cottage with earthen straw-and-clay thatch roof & amphora
                        drawAdobeBox(c, cx, by, 18f, 9f, 12.5f, adobeL, adobeM, adobeD, timberBeams = true, seed = s)
                        drawKahgelRoof(c, cx, by - 12f, 21f, 10.8f, 12.5f, 0xFFCBA254.toInt(), seed = s)
                        if (isBack) {
                            drawRearServiceDetails(c, cx, by, 17f, 12.5f, stone = false, seed = s)
                        } else if (isSide) {
                            drawPersianWindow(c, cx + 7f * sideSign, by - 5.5f, 3.8f, 4.0f, warm = true)
                            drawSideElevationDetails(c, cx, by, 17f, 12.5f, rot, stone = false)
                        } else {
                            drawArchedDoor(c, cx - 8f, by + 4f, 5.5f, 7.6f)
                            drawPersianWindow(c, cx + 8f, by - 5.5f, 4.0f, 4.2f, warm = true)
                        }
                        // Clay water amphora orbits truly around the house
                        val (ax, ay) = rotIso(-13.2f, 1.5f, rot)
                        val p = fillPaint()
                        p.shader = LinearGradient(cx + ax - 2f, by + ay - 3f, cx + ax + 2f, by + ay + 3f, 0xFFD98F54.toInt(), 0xFF8A4E27.toInt(), Shader.TileMode.CLAMP)
                        c.drawOval(RectF(cx + ax - 2.0f, by + ay - 2.5f, cx + ax + 2.0f, by + ay + 2.5f), p)
                        p.shader = null
                    }
                    1 -> {
                        // Variant 1: Timber-beamed adobe farmer house with orbiting side thatch porch & chimney
                        val (px, py) = rotIso(14f, 2f, rot)
                        val (chx, chy) = rotIso(-10f, -3f, rot)
                        val drawPorchBehind = py < -1f
                        if (drawPorchBehind) {
                            drawIsoBoxDetailed(c, cx + px * 0.85f, by + py * 0.45f, 6.2f, 3.2f, 2.2f, woodL, wood, woodD, texturedWood = true)
                            drawKahgelRoof(c, cx + px * 0.85f, by - 8f + py * 0.45f, 7.2f, 3.8f, 4.2f, 0xFFB08442.toInt(), seed = s + 4)
                        }
                        drawAdobeBox(c, cx, by, 18.5f, 9.2f, 13.5f, 0xFFEAD7B6.toInt(), 0xFFCDB48C.toInt(), 0xFF9F8762.toInt(), timberBeams = true, seed = s)
                        drawKahgelRoof(c, cx, by - 13f, 21.5f, 11f, 13f, 0xFFBE924A.toInt(), seed = s + 2)
                        if (!drawPorchBehind) {
                            drawIsoBoxDetailed(c, cx + px * 0.85f, by + py * 0.45f, 6.2f, 3.2f, 2.2f, woodL, wood, woodD, texturedWood = true)
                            c.drawLine(cx + px * 0.85f + 4f, by + py * 0.45f, cx + px * 0.85f + 4f, by - 8f + py * 0.45f, strokePaint(1.1f, woodD))
                            drawKahgelRoof(c, cx + px * 0.85f, by - 8f + py * 0.45f, 7.2f, 3.8f, 4.2f, 0xFFB08442.toInt(), seed = s + 4)
                        }
                        // Orbiting mud chimney
                        drawIsoBoxDetailed(c, cx + chx * 0.8f, by - 15f + chy * 0.35f, 3.2f, 1.8f, 10f, adobeL, adobeM, adobeD, seed = s + 6)
                        if (isBack) {
                            drawRearServiceDetails(c, cx, by, 18f, 13.5f, stone = false, seed = s + 1)
                        } else if (isSide) {
                            drawArchedDoor(c, cx - 7f * sideSign, by + 4f, 5.2f, 7.5f)
                            drawSideElevationDetails(c, cx, by, 18f, 13.5f, rot, stone = false)
                        } else {
                            drawArchedDoor(c, cx - 9f, by + 4f, 5.5f, 7.8f)
                            drawPersianWindow(c, cx + 6.5f, by - 6f, 4.2f, 4.5f, warm = true)
                        }
                    }
                    2 -> {
                        // Variant 2: Traditional Persian flat-roof adobe courtyard home with orbiting alcove & woven rug
                        drawAdobeBox(c, cx, by + 1f, 20f, 10f, 15.5f, adobeL, adobeM, adobeD, timberBeams = true, seed = s)
                        drawAdobeBox(c, cx, by - 14.5f, 20.5f, 10.2f, 3.0f, 0xFFEED9B3.toInt(), 0xFFD4B788.toInt(), 0xFFA3885E.toInt(), timberBeams = false, seed = s + 3)
                        val (ax, ay) = rotIso(-8f, -1f, rot)
                        drawAdobeBox(c, cx + ax * 0.85f, by - 16f + ay * 0.3f, 6.5f, 3.5f, 7.5f, adobeL, adobeM, adobeD, timberBeams = true, seed = s + 5)
                        if (isBack) {
                            drawRearServiceDetails(c, cx, by, 19f, 15.5f, stone = false, seed = s + 2)
                        } else {
                            val rugX = cx + 2f * sideSign
                            fillPolyGrad(
                                c,
                                floatArrayOf(rugX, by - 11.5f, rugX + 7f * sideSign, by - 15f, rugX + 7f * sideSign, by - 8.5f, rugX, by - 5f),
                                0xFFB83227.toInt(), 0xFF7D1F18.toInt(),
                                rugX, by - 15f, rugX + 7f * sideSign, by - 5f,
                                0x8838140E.toInt(), 0.4f,
                            )
                            drawArchedDoor(c, cx - 7f * sideSign, by + 5f, 6.0f, 8.8f)
                            drawPersianWindow(c, cx + 8f * sideSign, by - 5f, 4.5f, 5.0f, warm = true, glazedTrim = level >= 2)
                            if (isSide) drawSideElevationDetails(c, cx, by, 19f, 15.5f, rot, stone = false)
                        }
                        val (bx, byOff) = rotIso(13f, 2f, rot)
                        drawBarrel(c, cx + bx * 0.85f, by + 3.5f + byOff * 0.3f, 4.2f, 5.2f)
                    }
                    else -> {
                        // Variant 3: Wealthier 2-tier merchant townhome with orbiting upper tier & glazed lattice windows
                        drawAdobeBox(c, cx, by + 1f, 21f, 10.5f, 16f, 0xFFEDDDC0.toInt(), 0xFFD8BF96.toInt(), 0xFFA88F69.toInt(), timberBeams = true, seed = s)
                        val (ux, uy) = rotIso(-2f, -1f, rot)
                        drawAdobeBox(c, cx + ux * 0.9f, by - 13f + uy * 0.35f, 14f, 7f, 10.5f, 0xFFF2E3C9.toInt(), 0xFFE0C89F.toInt(), 0xFFB09870.toInt(), timberBeams = true, seed = s + 4)
                        drawPitchedRoof(c, cx + ux * 0.9f, by - 23f + uy * 0.35f, 16.5f, 8.4f, 11.5f, 0xFFA8422B.toInt(), shingleLines = 5)
                        if (isBack) {
                            drawRearServiceDetails(c, cx, by, 20f, 16f, stone = true, seed = s + 3)
                            drawPersianWindow(c, cx + ux * 0.9f, by - 17.5f + uy * 0.35f, 3.8f, 4.2f, warm = false, glazedTrim = true)
                        } else {
                            drawArchedDoor(c, cx - 9f * sideSign, by + 5f, 6.5f, 9.5f)
                            drawPersianWindow(c, cx + 9f * sideSign, by - 6f, 4.8f, 5.2f, warm = true, glazedTrim = true)
                            drawPersianWindow(c, cx + ux * 0.9f, by - 17.5f + uy * 0.35f, 4.4f, 4.8f, warm = true, glazedTrim = true)
                            if (isSide) drawSideElevationDetails(c, cx, by, 20f, 16f, rot, stone = true)
                        }
                    }
                }
                drawUpgradeTrim(c, cx, by, 19f, 9.5f, by - 26f, level, faction)
            }
            BuildingType.MARKET -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 24.5f, 12.2f, 2.8f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 24f, 12f, 6f, 0xFFC2A373.toInt(), 0xFF8D724B.toInt(), 0xFF6B5334.toInt(), texturedWood = true)
                drawIsoBoxDetailed(c, cx - 10f, by - 4f, 10.5f, 5.5f, 9f, 0xFFCC4030.toInt(), 0xFFE3C58D.toInt(), 0xFF9E7F4B.toInt())
                drawIsoBoxDetailed(c, cx + 10f, by - 6f, 10f, 5f, 9f, 0xFF2F6BA3.toInt(), 0xFFEBD29B.toInt(), 0xFFA68953.toInt())
                if (level >= 2) {
                    drawIsoBoxDetailed(c, cx, by - 10f, 8f, 4f, 8f, 0xFF2E8E8B.toInt(), 0xFFEBD29B.toInt(), 0xFFA68953.toInt())
                }
                drawBarrel(c, cx - 2f, by + 5f, 4.5f, 5.5f)
                drawBannerDetailed(c, cx + 12f, by - 18f, faction)
                drawUpgradeTrim(c, cx, by, 22f, 11f, by - 20f, level, faction)
            }
            BuildingType.GRANARY -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 1f, 22.5f, 11.2f, 3.0f, seed = s)
                drawAdobeBox(c, cx, by, 22f, 11f, 16f, adobeL, adobeM, adobeD, timberBeams = true, seed = s)
                if (level >= 2) {
                    drawPitchedRoof(c, cx, by - 15f, 24.5f, 12.2f, 16.5f, 0xFFB87834.toInt(), 6)
                } else {
                    drawKahgelRoof(c, cx, by - 15f, 24.5f, 12.2f, 15.5f, 0xFFD9AA52.toInt(), seed = s)
                }
                drawArchedDoor(c, cx + 8f, by + 5f, 7f, 10f)
                drawPersianWindow(c, cx - 9f, by - 6f, 4.2f, 4.6f, warm = level >= 2)
                drawBarrel(c, cx - 14f, by + 5f, 5f, 6.5f)
                drawUpgradeTrim(c, cx, by, 22f, 11f, by - 31f, level, faction)
            }
            BuildingType.WOODCUTTER -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 1f, 18f, 9.2f, 2.6f, seed = s)
                drawIsoBoxDetailed(c, cx, by, 17f, 9f, 12f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawKahgelRoof(c, cx, by - 11f, 19.5f, 9.8f, 12f, if (level >= 2) 0xFF8C5A30.toInt() else 0xFFA6783F.toInt(), seed = s)
                val p = fillPaint()
                p.shader = LinearGradient(cx - 22f, by, cx - 8f, by + 5f, 0xFF9C6938.toInt(), woodD, Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(cx - 22f, by + 1f, cx - 9f, by + 5.2f), 1.5f, 1.5f, p)
                c.drawRoundRect(RectF(cx - 20f, by - 3f, cx - 10f, by + 1.2f), 1.5f, 1.5f, p)
                drawUpgradeTrim(c, cx, by, 17f, 9f, by - 22f, level, faction)
            }
            BuildingType.QUARRY -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 22.5f, 11.4f, 3.0f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 22f, 11f, 10f, 0xFFBAB6AC.toInt(), 0xFF8C887E.toInt(), 0xFF66625A.toInt(), texturedStone = true, seed = s)
                // Timber stone-lifting crane
                c.drawLine(cx - 3f, by - 2f, cx - 3f, by - 28f, strokePaint(2.4f, woodD))
                c.drawLine(cx - 3f, by - 28f, cx + 15f, by - 24f, strokePaint(2.0f, wood))
                c.drawLine(cx + 12f, by - 24f, cx + 12f, by - 10f, strokePaint(0.9f, 0xFFE8DCC2.toInt()))
                drawIsoBoxDetailed(c, cx + 12f, by - 5f, 5f, 2.5f, 5f, 0xFFD9D5CC.toInt(), 0xFFA6A299.toInt(), 0xFF7D7971.toInt())
                drawUpgradeTrim(c, cx, by, 21f, 10.5f, by - 29f, level, faction)
            }
            BuildingType.IRON_MINE -> {
                drawIsoBoxDetailed(c, cx, by + 2f, 22f, 11f, 15f, 0xFF6E7782.toInt(), 0xFF4B525C.toInt(), 0xFF333840.toInt(), texturedStone = true, seed = s)
                drawArchedDoor(c, cx - 2f, by + 6f, 11f, 12f)
                // Gleaming iron ore veins & lantern
                drawGlowWindow(c, cx + 9f, by - 7f, 3.5f, 4.5f)
                c.drawCircle(cx - 12f, by - 9f, 2.2f, fillPaint().apply { color = 0xFFE3BA68.toInt() })
                drawUpgradeTrim(c, cx, by, 21f, 10.5f, by - 16f, level, faction)
            }
            BuildingType.FARM -> {
                drawIsoDiamondShaded(c, cx, by, 30f, 15f, 0xFF705030.toInt(), 0xFF563B20.toInt(), 0xFF3E2915.toInt(), 4f)
                for (i in -3..3) {
                    val wy = by + i * 2.5f - 2f
                    val col = if (i % 2 == 0) 0xFFEDC247.toInt() else 0xFFC9982E.toInt()
                    c.drawLine(cx - 18f + abs(i) * 3f, wy, cx + 14f - abs(i) * 2.5f, wy + 1.4f, strokePaint(2.4f, col))
                }
                if (level >= 2) {
                    // Small earthen granary shed / hayrick anchoring upgraded farm plots
                    drawAdobeBox(c, cx - 14f, by - 4f, 6.5f, 3.4f, 6.5f, adobeL, adobeM, adobeD, timberBeams = false, seed = s)
                    drawKahgelRoof(c, cx - 14f, by - 10.5f, 7.6f, 4.0f, 5.2f, 0xFFD9AE55.toInt(), seed = s)
                }
            }
            BuildingType.WINDMILL -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 1f, 15f, 7.8f, 3.0f, seed = s)
                drawIsoBoxDetailed(c, cx, by, 14f, 7f, 28f, 0xFFE3CCA3.toInt(), 0xFFC7AD82.toInt(), 0xFF947B56.toInt(), texturedStone = true, seed = s)
                drawPitchedRoof(c, cx, by - 27f, 16f, 8f, 13f, roof, 4)
                drawArchedDoor(c, cx, by + 4f, 6f, 9f)
                drawPersianWindow(c, cx - 5f, by - 14f, 3.2f, 4.5f, glazedTrim = level >= 3)
                drawUpgradeTrim(c, cx, by, 14f, 7f, by - 40f, level, faction)
            }
            BuildingType.BAKERY -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 1f, 20.5f, 10.4f, 2.8f, seed = s)
                drawAdobeBox(c, cx, by, 20f, 10f, 15f, adobeL, adobeM, adobeD, timberBeams = true, seed = s)
                drawPitchedRoof(c, cx, by - 14f, 22f, 11f, 13f, 0xFFB84C2F.toInt(), 5)
                drawIsoBoxDetailed(c, cx + 10f, by - 18f, 4f, 2.5f, 16f, 0xFF9E5A49.toInt(), 0xFF854738.toInt(), 0xFF633328.toInt(), texturedStone = true)
                drawGlowWindow(c, cx - 6f, by - 5f, 4.2f, 5f)
                drawUpgradeTrim(c, cx, by, 20f, 10f, by - 27f, level, faction)
            }
            BuildingType.HUNTER -> {
                drawIsoBoxDetailed(c, cx, by, 15f, 8f, 11f, woodL, wood, woodD, texturedWood = true, seed = s)
                drawKahgelRoof(c, cx, by - 10f, 17.5f, 8.8f, 11f, 0xFF6E7A3B.toInt(), seed = s)
                drawPersianWindow(c, cx + 6f, by - 5f, 3.4f, 4.0f)
                drawUpgradeTrim(c, cx, by, 15f, 8f, by - 21f, level, faction)
            }
            BuildingType.BLACKSMITH -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 1f, 22.5f, 11.2f, 3.0f, seed = s)
                drawIsoBoxDetailed(c, cx, by, 22f, 11f, 16f, 0xFF827B73.toInt(), 0xFF615B54.toInt(), 0xFF423E38.toInt(), texturedStone = true, seed = s)
                drawPitchedRoof(c, cx, by - 15f, 23f, 11f, 12f, 0xFF4A443E.toInt(), 4)
                drawGlowWindow(c, cx - 10f, by - 1f, 6.5f, 6f)
                drawIsoBoxDetailed(c, cx + 9f, by - 18f, 4.2f, 2.6f, 16f, 0xFF635D56.toInt(), 0xFF4B4640.toInt(), 0xFF332F2B.toInt(), texturedStone = true)
                drawUpgradeTrim(c, cx, by, 22f, 11f, by - 28f, level, faction)
            }
            BuildingType.BARRACKS -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 26.5f, 13.4f, 3.2f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 26f, 13f, 20f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawBattlementsDetailed(c, cx, by - 18f, 26f, 13f, stoneL, stoneM, stoneD)
                drawArchedDoor(c, cx, by + 6f, 11f, 12f, portcullis = true)
                drawPersianWindow(c, cx - 12f, by - 8f, 3.8f, 5f, glazedTrim = level >= 3)
                drawPersianWindow(c, cx + 12f, by - 8f, 3.8f, 5f, glazedTrim = level >= 3)
                drawBannerDetailed(c, cx - 18f, by - 20f, faction)
                drawUpgradeTrim(c, cx, by, 25f, 12.5f, by - 24f, level, faction)
            }
            BuildingType.ARCHERY_RANGE -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 24.5f, 12.2f, 2.8f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 24f, 12f, 11f, woodL, 0xFF7D5530.toInt(), woodD, texturedWood = true, seed = s)
                drawKahgelRoof(c, cx - 6f, by - 9f, 16f, 8f, 11f, if (level >= 2) 0xFF8C532C.toInt() else 0xFFA6783C.toInt(), seed = s)
                val p = fillPaint()
                p.color = 0xFFF2ECE1.toInt(); c.drawCircle(cx + 12f, by - 9f, 4.8f, p)
                p.color = 0xFFC7382B.toInt(); c.drawCircle(cx + 12f, by - 9f, 2.9f, p)
                p.color = 0xFFF2C94C.toInt(); c.drawCircle(cx + 12f, by - 9f, 1.1f, p)
                drawUpgradeTrim(c, cx, by, 22f, 11f, by - 20f, level, faction)
            }
            BuildingType.STABLE -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 26.5f, 13.4f, 2.8f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 26f, 13f, 15f, woodL, 0xFF704523.toInt(), woodD, texturedWood = true, seed = s)
                drawKahgelRoof(c, cx, by - 13f, 27f, 13.5f, 14f, 0xFFC29547.toInt(), seed = s)
                drawArchedDoor(c, cx - 8f, by + 6f, 9f, 10f)
                drawArchedDoor(c, cx + 8f, by + 6f, 9f, 10f)
                drawUpgradeTrim(c, cx, by, 25f, 12.5f, by - 27f, level, faction)
            }
            BuildingType.STOCKPILE -> {
                drawIsoBoxDetailed(c, cx, by + 6f, 28f, 14f, 6f, woodL, 0xFF78532F.toInt(), woodD, texturedWood = true)
                drawIsoBoxDetailed(c, cx - 12f, by - 2f, 7f, 4f, 6f, 0xFF9C6938.toInt(), 0xFF6B4220.toInt(), 0xFF4F2F17.toInt(), texturedWood = true)
                drawIsoBoxDetailed(c, cx + 8f, by, 7f, 4f, 9f, stoneL, stoneM, stoneD, texturedStone = true)
                drawIsoBoxDetailed(c, cx - 1f, by + 2f, 5f, 3f, 5f, 0xFF94A3B5.toInt(), 0xFF6C7A8A.toInt(), 0xFF48525E.toInt())
                drawBarrel(c, cx + 2f, by - 4f, 5.5f, 7.5f)
            }
            BuildingType.ARMOURY -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 24.5f, 12.2f, 3.0f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 24f, 12f, 18f, stoneL, stoneM, stoneD, texturedStone = true, seed = s)
                drawPitchedRoof(c, cx, by - 16f, 25f, 12f, 13f, 0xFF704325.toInt(), 5)
                drawArchedDoor(c, cx, by + 6f, 10f, 11f, portcullis = true)
                val p = fillPaint()
                p.shader = LinearGradient(cx - 4f, by - 14f, cx + 4f, by - 5f, 0xFFE6EEF7.toInt(), 0xFF6E7A8A.toInt(), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - 4.2f, by - 13f, cx + 4.2f, by - 5f), p)
                c.drawLine(cx, by - 16f, cx, by - 3f, strokePaint(1.1f, 0xFF4A5461.toInt()))
                drawBannerDetailed(c, cx + 14f, by - 20f, faction)
                drawUpgradeTrim(c, cx, by, 23f, 11.5f, by - 28f, level, faction)
            }
            BuildingType.SIEGE_WORKSHOP -> {
                if (level >= 2) drawStonePlinth(c, cx, by + 3f, 26.5f, 13.4f, 3.0f, seed = s)
                drawIsoBoxDetailed(c, cx, by + 2f, 26f, 13f, 18f, 0xFF705B4A.toInt(), 0xFF524236.toInt(), 0xFF382C23.toInt(), texturedWood = true, seed = s)
                drawPitchedRoof(c, cx, by - 16f, 26f, 13f, 12f, 0xFF47362A.toInt(), 4)
                if (isBack) {
                    drawRearServiceDetails(c, cx, by, 24f, 18f, stone = false, seed = s)
                } else {
                    drawArchedDoor(c, cx - 5f * sideSign, by + 6f, 12f, 12f)
                    drawGlowWindow(c, cx + 12f * sideSign, by - 6f, 4f, 4.5f)
                    if (isSide) drawSideElevationDetails(c, cx, by, 24f, 18f, rot, stone = false)
                }
                val (bx, _) = rotIso(14f, 1f, rot)
                drawBannerDetailed(c, cx + bx.coerceIn(-16f, 16f), by - 20f, faction)
                drawUpgradeTrim(c, cx, by, 25f, 12.5f, by - 28f, level, faction)
            }
        }
        // Universal authentic rear/side facade polish for all remaining structures rotated past Front (rotStep != 0)
        if (rot != 0 && type !in setOf(
                BuildingType.KEEP, BuildingType.HOUSE, BuildingType.SIEGE_WORKSHOP,
                BuildingType.WALL, BuildingType.WOOD_WALL, BuildingType.STAIRS, BuildingType.WOOD_STAIRS,
                BuildingType.FARM, BuildingType.GARDEN, BuildingType.APPLE_ORCHARD,
                BuildingType.HOPS_FARM, BuildingType.KILLING_PIT, BuildingType.BRAZIER,
                BuildingType.STOCKPILE, BuildingType.WELL, BuildingType.MAYPOLE,
                BuildingType.STATUE, BuildingType.OX_TETHER, BuildingType.PITCH_RIG,
            )
        ) {
            if (isBack) {
                drawRearServiceDetails(
                    c = c,
                    cx = cx,
                    by = by,
                    halfW = 18f,
                    wallH = 14f,
                    stone = type in setOf(
                        BuildingType.STONE_KEEP, BuildingType.CITADEL_KEEP, BuildingType.DESERT_PALACE_KEEP,
                        BuildingType.ROYAL_FORTRESS, BuildingType.WATCHTOWER, BuildingType.SQUARE_TOWER,
                        BuildingType.ROUND_TOWER, BuildingType.BARRACKS, BuildingType.ARMOURY,
                        BuildingType.BLACKSMITH, BuildingType.ARMOURER, BuildingType.CHAPEL,
                        BuildingType.CHURCH, BuildingType.CATHEDRAL, BuildingType.QUARRY, BuildingType.IRON_MINE,
                    ),
                    seed = s,
                )
            } else if (isSide) {
                drawSideElevationDetails(
                    c = c,
                    cx = cx,
                    by = by,
                    halfW = 18f,
                    wallH = 15f,
                    rotStep = rot,
                    stone = type in setOf(
                        BuildingType.STONE_KEEP, BuildingType.CITADEL_KEEP, BuildingType.DESERT_PALACE_KEEP,
                        BuildingType.ROYAL_FORTRESS, BuildingType.WATCHTOWER, BuildingType.SQUARE_TOWER,
                        BuildingType.ROUND_TOWER, BuildingType.BARRACKS, BuildingType.ARMOURY,
                        BuildingType.BLACKSMITH, BuildingType.ARMOURER, BuildingType.CHAPEL,
                        BuildingType.CHURCH, BuildingType.CATHEDRAL,
                    ),
                )
            }
        }
        return bmp.asImageBitmap()
    }
}
