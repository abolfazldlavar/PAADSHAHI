package com.example.kingdom.ui.graphics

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
import com.example.kingdom.core.Faction
import com.example.kingdom.core.UnitType
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.adjustColor
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.drawGroundShadow
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.fillPaint
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.makePath
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.overlayTexture
import com.example.kingdom.ui.graphics.SpriteRenderPrimitives.strokePaint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 8× ultra-HD supersampled realistic medieval units, NPCs, siege engines & wildlife renderer.
 * Logical coordinate space matches legacy 32×36 (units → 256×288) and 24×24 (animals → 192×192)
 * with specular metallic rim-lighting, sculpted armor plates, heraldic shields,
 * expressive faces, oak wood grain siege frames, spoked wheels, and feathered wings.
 */
internal object UnitSpriteRenderer {
    private const val UNIT_SCALE = 8f
    private const val ANIMAL_SCALE = 8f

    fun buildUnit(
        type: UnitType,
        faction: Faction,
        facingLeft: Boolean,
        walkFrame: Int = 0,
        variant: Int = 0,
    ): ImageBitmap {
        val v = variant and 3
        val frame = walkFrame.coerceIn(0, 4)
        val phase = when (frame) {
            1 -> 0.55f
            2 -> 1.0f
            3 -> -0.55f
            4 -> -1.0f
            else -> 0f
        }
        val stride = phase
        val bobY = -kotlin.math.abs(phase) * 0.85f
        val wheelRot = frame * 22.5f

        val bmp = Bitmap.createBitmap((32 * UNIT_SCALE).toInt(), (36 * UNIT_SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(UNIT_SCALE, UNIT_SCALE)

        val tunic = when (faction) {
            Faction.PLAYER -> when (v) {
                1 -> 0xFFA63626.toInt()
                2 -> 0xFFC23E29.toInt()
                3 -> 0xFF9E2B22.toInt()
                else -> 0xFFB83024.toInt()
            }
            Faction.ENEMY -> when (v) {
                1 -> 0xFF47274F.toInt()
                2 -> 0xFF2F203B.toInt()
                else -> 0xFF392342.toInt()
            }
            Faction.NEUTRAL -> 0xFFC7952B.toInt()
        }
        val tunicLight = adjustColor(tunic, 1.28f)
        val metal = 0xFFC8D2DE.toInt()
        val metalMid = 0xFF8C97A8.toInt()
        val metalDark = 0xFF4F5866.toInt()
        // 4 natural warm Persian/historical skin tones
        val skin = when (v) {
            0 -> 0xFFF0C79E.toInt() // light olive-cream
            1 -> 0xFFE2B180.toInt() // warm wheat
            2 -> 0xFFC98F60.toInt() // sun-bronzed
            else -> 0xFF9F6A43.toInt() // deep umber
        }
        val hairPalette = when (v) {
            0 -> 0xFF281A12.toInt() // raven dark
            1 -> 0xFF4A2E1A.toInt() // chestnut
            2 -> 0xFF1F1612.toInt() // jet black
            else -> 0xFF6B6258.toInt() // seasoned silver-brown
        }
        // Subtle individual body-proportion variance
        val buildScaleX = when (v) {
            1 -> 1.05f
            2 -> 0.94f
            3 -> 1.02f
            else -> 1.0f
        }
        val wood = 0xFF7D502C.toInt()
        val woodDark = 0xFF4A2E17.toInt()
        val leather = 0xFF5A3B23.toInt()
        val beardStyle = v // 0 = clean/light, 1 = trimmed beard, 2 = curved mustache, 3 = full sage beard

        c.save()
        if (facingLeft) c.scale(-1f, 1f, 16f, 18f)
        drawGroundShadow(c, 16f, 30.8f, 10.5f, 3.8f, 110)

        when (type) {
            UnitType.CATAPULT -> drawCatapult(c, wood, woodDark, metalMid, tunic, wheelRot)
            UnitType.BATTERING_RAM -> drawBatteringRam(c, wood, woodDark, metal, metalDark, tunic, wheelRot, stride)
            UnitType.SIEGE_LADDER -> drawSiegeLadder(c, wood, woodDark, metalMid, wheelRot)
            UnitType.CARAVAN -> drawCaravan(c, wood, woodDark, tunic, wheelRot)
            UnitType.OX_CART -> drawOxCart(c, wood, woodDark, wheelRot, stride)
            UnitType.CAVALRY, UnitType.HORSE_ARCHER -> drawMountedUnit(
                c, type == UnitType.HORSE_ARCHER, tunic, tunicLight, metal, metalDark, skin, wood, stride, v, hairPalette,
            )
            UnitType.COMMANDER -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                drawHumanoid(
                    c, bodyColor = metal, cloakColor = tunic, helmColor = 0xFFF2C94C.toInt(),
                    skin = skin, bootColor = metalDark, cape = true, plumeColor = 0xFFD93026.toInt(),
                    stride = stride, hairColor = hairPalette, beardStyle = if (v == 0) 2 else beardStyle,
                    armoredLamellar = true,
                )
                drawKiteShield(c, 8.8f - stride * 0.8f, 18.5f + stride * 0.3f, tunic, 0xFFF7D45E.toInt())
                drawSword(c, 22.8f + stride * 0.9f, 18.5f - stride * 0.4f, -35f + stride * 6f, 12.5f, 0xFFF7E294.toInt(), 0xFFD6A42C.toInt())
                c.restore()
            }
            UnitType.SWORDSMAN -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                drawHumanoid(
                    c, bodyColor = metal, tabardColor = tunic, helmColor = metal, skin = skin,
                    bootColor = metalDark, stride = stride, hairColor = hairPalette, beardStyle = beardStyle,
                    armoredLamellar = true,
                )
                drawKiteShield(c, 9.0f - stride * 0.8f, 19.0f, tunic, 0xFFF2C94C.toInt())
                drawSword(c, 22.5f + stride * 0.9f, 18.5f, -28f + stride * 6f, 11.5f, metal, metalDark)
                c.restore()
            }
            UnitType.MACEMAN -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                drawHumanoid(
                    c, bodyColor = metalMid, tabardColor = tunic, helmColor = metalMid, skin = skin,
                    bootColor = metalDark, stride = stride, hairColor = hairPalette, beardStyle = if (v == 0) 1 else beardStyle,
                    armoredLamellar = true,
                )
                drawKiteShield(c, 9.2f - stride * 0.8f, 19.0f, leather, metal)
                c.drawLine(21.5f + stride * 0.7f, 20.5f, 24.5f + stride * 1.1f, 8.5f, strokePaint(1.5f, woodDark))
                val head = fillPaint()
                head.shader = RadialGradient(24f + stride * 1.1f, 7.5f, 3.2f, intArrayOf(0xFFE6EEF7.toInt(), metalDark), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                c.drawCircle(24.8f + stride * 1.1f, 7.6f, 2.7f, head)
                c.drawCircle(24.8f + stride * 1.1f, 7.6f, 2.7f, strokePaint(0.45f, 0xAA181820.toInt()))
                c.restore()
            }
            UnitType.SPEARMAN, UnitType.PIKEMAN -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                val isPike = type == UnitType.PIKEMAN
                drawHumanoid(
                    c, bodyColor = if (isPike) metal else tunic,
                    tabardColor = if (isPike) tunic else null,
                    helmColor = metalMid, skin = skin, bootColor = leather,
                    stride = stride, hairColor = hairPalette, beardStyle = beardStyle,
                    armoredLamellar = isPike || v % 2 == 1,
                )
                if (!isPike) drawKiteShield(c, 9.4f - stride * 0.7f, 19.2f, wood, metal)
                val sx = stride * 0.7f
                c.drawLine(22.2f + sx, 28.5f, 23.2f + sx * 1.4f, if (isPike) 1.5f else 4.5f, strokePaint(1.3f, woodDark))
                val tipY = if (isPike) 1.5f else 4.5f
                val tip = makePath(floatArrayOf(21.7f + sx * 1.4f, tipY + 2.2f, 23.2f + sx * 1.4f, tipY - 2.6f, 24.8f + sx * 1.4f, tipY + 2.2f, 23.2f + sx * 1.4f, tipY + 3.2f))
                val tp = fillPaint()
                tp.shader = LinearGradient(21.5f, tipY, 24.8f, tipY, 0xFFF2F7FC.toInt(), metalDark, Shader.TileMode.CLAMP)
                c.drawPath(tip, tp)
                c.drawPath(tip, strokePaint(0.38f, 0xAA1D222B.toInt()))
                c.restore()
            }
            UnitType.ARCHER -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                val archerTunic = if (v % 2 == 0) tunic else 0xFF3E6334.toInt()
                drawHumanoid(
                    c, bodyColor = archerTunic, hoodColor = if (v == 2) null else 0xFF39612C.toInt(),
                    turbanColor = if (v == 2) 0xFFE6D6B3.toInt() else null,
                    skin = skin, bootColor = leather, stride = stride, hairColor = hairPalette, beardStyle = beardStyle,
                )
                c.drawLine(10.5f - stride * 0.4f, 12f, 12.5f - stride * 0.4f, 19f, strokePaint(2.6f, leather))
                c.drawLine(10f - stride * 0.4f, 10.2f, 10.8f - stride * 0.4f, 12.2f, strokePaint(0.7f, 0xFFF2ECE1.toInt()))
                val bow = Path().apply {
                    moveTo(20.5f + stride * 0.6f, 7.5f)
                    quadTo(26.5f + stride * 0.6f, 16.5f, 20.5f + stride * 0.6f, 25.5f)
                }
                c.drawPath(bow, strokePaint(1.4f, woodDark))
                c.drawLine(20.5f + stride * 0.6f, 7.5f, 20.5f + stride * 0.6f, 25.5f, strokePaint(0.42f, 0xFFEFE6D4.toInt()))
                c.drawLine(18f + stride * 0.6f, 16.5f, 25.5f + stride * 0.6f, 16.5f, strokePaint(0.65f, 0xFFD9C7A3.toInt()))
                c.restore()
            }
            UnitType.CROSSBOWMAN -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                drawHumanoid(
                    c, bodyColor = metalDark, tabardColor = tunic, helmColor = metal, skin = skin,
                    bootColor = metalDark, stride = stride, hairColor = hairPalette, beardStyle = beardStyle,
                    armoredLamellar = true,
                )
                c.drawLine(16.5f, 16.5f, 25.8f + stride * 0.5f, 15.0f, strokePaint(2.0f, woodDark))
                c.drawLine(23.5f + stride * 0.5f, 10.5f, 25.2f + stride * 0.5f, 19.5f, strokePaint(1.3f, metal))
                c.drawLine(23.5f + stride * 0.5f, 10.5f, 18.8f + stride * 0.3f, 16.0f, strokePaint(0.4f, 0xFFF2E6CE.toInt()))
                c.restore()
            }
            UnitType.ASSASSIN -> {
                c.save()
                c.translate(0f, bobY)
                drawHumanoid(c, bodyColor = 0xFF23222A.toInt(), cloakColor = 0xFF17161C.toInt(), hoodColor = 0xFF1C1B22.toInt(), skin = skin, bootColor = 0xFF18171C.toInt(), masked = true, stride = stride)
                drawSword(c, 22.0f + stride * 0.9f, 18.2f, -15f + stride * 7f, 8.5f, metal, metalDark)
                c.restore()
            }
            UnitType.FIRE_THROWER -> {
                c.save()
                c.translate(0f, bobY)
                drawHumanoid(
                    c, bodyColor = 0xFF9C3922.toInt(), hoodColor = 0xFFBD4F26.toInt(), skin = skin,
                    bootColor = woodDark, stride = stride, hairColor = hairPalette, beardStyle = beardStyle,
                )
                val fx = stride * 0.7f
                val fp = fillPaint()
                fp.shader = RadialGradient(23.5f + fx, 13.5f, 5.2f, intArrayOf(0xAAFFE066.toInt(), 0x66FF6D1F, Color.TRANSPARENT), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
                c.drawCircle(23.5f + fx, 13.5f, 5.2f, fp)
                fp.shader = null
                fp.color = 0xFF4F3424.toInt()
                c.drawCircle(23f + fx, 15.5f, 2.3f, fp)
                fp.color = 0xFFFFB22E.toInt()
                c.drawOval(RectF(21.2f + fx, 9.5f, 25f + fx, 14.5f), fp)
                fp.color = 0xFFFFF2A6.toInt()
                c.drawCircle(23f + fx, 12.6f, 1.1f, fp)
                c.restore()
            }
            UnitType.WORKER -> {
                c.save()
                c.translate(0f, bobY)
                c.scale(buildScaleX, 1f, 16f, 28f)
                // Varied Persian peasant tunics (linen cream, ochre, olive-earth, russet)
                val workerBody = when (v) {
                    1 -> 0xFF8C7D54.toInt()
                    2 -> 0xFFC7A87B.toInt()
                    3 -> 0xFF7D5838.toInt()
                    else -> 0xFF9C7A52.toInt()
                }
                val workerTurban = when (v) {
                    1 -> 0xFFEAE0C8.toInt()
                    2 -> 0xFFC98B42.toInt()
                    else -> null
                }
                drawHumanoid(
                    c, bodyColor = workerBody,
                    hatColor = if (workerTurban == null) (if (v == 0) 0xFF5D432B.toInt() else 0xFF7A5633.toInt()) else null,
                    turbanColor = workerTurban,
                    skin = skin, bootColor = 0xFF423020.toInt(), stride = stride,
                    hairColor = hairPalette, beardStyle = beardStyle,
                )
                val ap = fillPaint()
                ap.color = 0xFF6B4E31.toInt()
                c.drawRoundRect(RectF(13f, 17f, 19f, 24.5f), 1.2f, 1.2f, ap)
                val tx = stride * 0.7f
                c.drawLine(19.5f + tx, 20f, 23.2f + tx, 9.5f, strokePaint(1.1f, woodDark))
                val tool = makePath(floatArrayOf(21.6f + tx, 8.8f, 25.0f + tx, 9.8f, 24.4f + tx, 12.4f, 21.6f + tx, 10.6f))
                val tp = fillPaint()
                tp.color = metal
                c.drawPath(tool, tp)
                c.drawPath(tool, strokePaint(0.38f, 0xAA1F2229.toInt()))
                c.restore()
            }
            UnitType.WOMAN -> {
                val p = fillPaint()
                val sway = stride * 1.4f
                // 4 authentic Persian village woman palettes (indigo, saffron, turquoise, burgundy)
                val skirtTop = when (v) {
                    1 -> 0xFF2E8E8B.toInt()
                    2 -> 0xFF8C364A.toInt()
                    3 -> 0xFF6F8A3E.toInt()
                    else -> 0xFF4E85B8.toInt()
                }
                val bodiceTop = when (v) {
                    1 -> 0xFFD99A3B.toInt()
                    2 -> 0xFFE6C88C.toInt()
                    3 -> 0xFFC2523C.toInt()
                    else -> 0xFFC96045.toInt()
                }
                val shawl = when (v) {
                    1 -> 0xFFF2E2BE.toInt()
                    2 -> 0xFF3A758C.toInt()
                    3 -> 0xFFE0B45A.toInt()
                    else -> 0xFFC95A42.toInt()
                }
                p.color = 0xFF3E2918.toInt()
                c.drawOval(RectF(12.2f + stride * 2.0f, 28.0f - (if (stride > 0f) 0.8f else 0f), 15.2f + stride * 2.0f, 30.2f), p)
                c.drawOval(RectF(16.8f - stride * 2.0f, 28.0f - (if (stride < 0f) 0.8f else 0f), 19.8f - stride * 2.0f, 30.2f), p)
                c.save()
                c.translate(0f, bobY * 0.6f)
                val skirt = makePath(floatArrayOf(11.5f, 16.5f, 20.5f, 16.5f, 22.8f + sway, 28.5f, 9.2f + sway, 28.5f))
                p.shader = LinearGradient(10f, 16f, 22f, 28f, skirtTop, adjustColor(skirtTop, 0.54f), Shader.TileMode.CLAMP)
                c.drawPath(skirt, p)
                overlayTexture(c, skirt, SurfaceTextures.fabricShader(scale = 0.28f, seed = v), alpha = 85, multiply = true)
                c.drawPath(skirt, strokePaint(0.5f, 0x8818120C.toInt()))
                val apron = makePath(floatArrayOf(13.2f, 17f, 18.8f, 17f, 19.6f + sway * 0.6f, 27.5f, 12.4f + sway * 0.6f, 27.5f))
                p.shader = LinearGradient(13f, 17f, 19f, 27f, 0xFFF7EED9.toInt(), 0xFFD9C9A8.toInt(), Shader.TileMode.CLAMP)
                c.drawPath(apron, p)
                p.shader = LinearGradient(11f, 12.5f, 21f, 18f, bodiceTop, adjustColor(bodiceTop, 0.65f), Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(11.6f, 12.8f, 20.4f, 18f), 2f, 2f, p)
                drawHeadAndFace(c, 16f, 9.6f, 3.6f, skin, hairColor = hairPalette, scarfColor = shawl, beardStyle = 0)
                p.shader = null
                p.color = 0xFFAB7C43.toInt()
                c.drawOval(RectF(18.5f - stride * 0.4f, 18.2f + bobY * 0.5f, 23f - stride * 0.4f, 21.8f + bobY * 0.5f), p)
                c.drawOval(RectF(18.5f - stride * 0.4f, 18.2f + bobY * 0.5f, 23f - stride * 0.4f, 21.8f + bobY * 0.5f), strokePaint(0.42f, woodDark))
                c.restore()
            }
            UnitType.CHILD -> {
                val p = fillPaint()
                val childTunic = when (v) {
                    1 -> 0xFF4F96A8.toInt()
                    2 -> 0xFF7CA646.toInt()
                    3 -> 0xFFD96F4E.toInt()
                    else -> 0xFFF0A64A.toInt()
                }
                c.drawLine(14.5f, 25.5f, 14.5f + stride * 3.0f, 30.0f - (if (stride > 0f) 1.0f else 0f), strokePaint(2.1f, 0xFF423020.toInt()))
                c.drawLine(17.5f, 25.5f, 17.5f - stride * 3.0f, 30.0f - (if (stride < 0f) 1.0f else 0f), strokePaint(2.1f, 0xFF423020.toInt()))
                c.save()
                c.translate(0f, bobY)
                val body = makePath(floatArrayOf(12.8f, 18f, 19.2f, 18f, 20.4f + stride * 0.8f, 26.8f, 11.6f + stride * 0.8f, 26.8f))
                p.shader = LinearGradient(12f, 18f, 20f, 27f, childTunic, adjustColor(childTunic, 0.68f), Shader.TileMode.CLAMP)
                c.drawPath(body, p)
                c.drawPath(body, strokePaint(0.48f, 0x881F150D.toInt()))
                drawHeadAndFace(c, 16f, 14.4f, 3.3f, skin, hairColor = if (v == 3) 0xFF3A2416.toInt() else hairPalette, beardStyle = 0)
                c.restore()
            }
        }
        c.restore()
        return bmp.asImageBitmap()
    }

    private fun drawHumanoid(
        c: Canvas,
        bodyColor: Int,
        tabardColor: Int? = null,
        cloakColor: Int? = null,
        helmColor: Int? = null,
        hoodColor: Int? = null,
        hatColor: Int? = null,
        turbanColor: Int? = null,
        hairColor: Int? = null,
        skin: Int,
        bootColor: Int,
        cape: Boolean = false,
        plumeColor: Int? = null,
        masked: Boolean = false,
        beardStyle: Int = 0,
        armoredLamellar: Boolean = false,
        stride: Float = 0f,
    ) {
        val p = fillPaint()
        if (cape && cloakColor != null) {
            val billow = kotlin.math.abs(stride) * 1.8f
            val cp = makePath(floatArrayOf(11.5f, 12.8f, 17f, 12.8f, 15f - billow * 0.5f, 28.5f, 7.5f - billow, 26.5f))
            p.shader = LinearGradient(8f, 13f, 17f, 28f, adjustColor(cloakColor, 1.2f), adjustColor(cloakColor, 0.58f), Shader.TileMode.CLAMP)
            c.drawPath(cp, p)
            c.drawPath(cp, strokePaint(0.48f, 0x8818100C.toInt()))
        }

        // Articulated swinging armored greaves / boots
        val leftSwing = stride * 2.8f
        val rightSwing = -stride * 2.8f
        val leftLift = if (stride > 0f) 1.0f else 0f
        val rightLift = if (stride < 0f) 1.0f else 0f
        val legDark = adjustColor(bootColor, 0.78f)
        val legLight = adjustColor(bootColor, 1.18f)

        // Back leg (drawn slightly darker behind torso line)
        p.shader = null
        c.drawLine(14.0f, 23.2f, 13.8f + leftSwing, 29.8f - leftLift, strokePaint(3.0f, legDark))
        c.drawLine(13.8f + leftSwing, 29.8f - leftLift, 15.6f + leftSwing, 29.8f - leftLift, strokePaint(1.7f, legDark))
        // Front leg (lit)
        c.drawLine(18.0f, 23.2f, 18.2f + rightSwing, 29.8f - rightLift, strokePaint(3.0f, legLight))
        c.drawLine(18.2f + rightSwing, 29.8f - rightLift, 20.0f + rightSwing, 29.8f - rightLift, strokePaint(1.7f, legLight))
        // Crisp boot outlines
        c.drawLine(14.0f, 23.5f, 13.8f + leftSwing, 29.6f - leftLift, strokePaint(0.6f, 0x8818120C.toInt()))
        c.drawLine(18.0f, 23.5f, 18.2f + rightSwing, 29.6f - rightLift, strokePaint(0.6f, 0x8818120C.toInt()))

        // Articulated swinging back arm (behind torso)
        val armSwingBack = -stride * 2.4f
        val armSwingFront = stride * 2.4f
        c.drawLine(11.6f, 14.5f, 9.6f + armSwingBack, 21.8f, strokePaint(2.4f, adjustColor(bodyColor, 0.72f)))
        c.drawCircle(9.6f + armSwingBack, 22.0f, 1.3f, fillPaint().apply { color = adjustColor(skin, 0.88f) })

        // Torso & shoulders with sunlit NW specular gradient + forged metal / woven fabric texture
        val torso = RectF(10.8f, 12.6f, 21.2f, 24.4f)
        p.shader = LinearGradient(torso.left, torso.top, torso.right, torso.bottom, adjustColor(bodyColor, 1.28f), adjustColor(bodyColor, 0.65f), Shader.TileMode.CLAMP)
        c.drawRoundRect(torso, 2.8f, 2.8f, p)
        val torsoPath = Path().apply { addRoundRect(torso, 2.8f, 2.8f, Path.Direction.CW) }
        if (armoredLamellar) {
            overlayTexture(c, torsoPath, SurfaceTextures.metalShader(scale = 0.25f), alpha = 95, multiply = true)
            // Horizontal Persian lamellar scale band lines
            val lamLine = strokePaint(0.38f, 0x771E242E)
            for (ly in listOf(15.2f, 17.6f, 19.8f)) {
                c.drawLine(11.4f, ly, 20.6f, ly, lamLine)
            }
        } else {
            overlayTexture(c, torsoPath, SurfaceTextures.fabricShader(scale = 0.28f), alpha = 70, multiply = true)
        }
        c.drawRoundRect(torso, 2.8f, 2.8f, strokePaint(0.52f, 0x991C140E.toInt()))
        // Subtle quilted / plate chest chevron highlight
        c.drawLine(12.2f, 15.2f, 16.0f, 17.8f, strokePaint(0.65f, 0x55FFFFFF))
        c.drawLine(19.8f, 15.2f, 16.0f, 17.8f, strokePaint(0.45f, 0x4418100C))

        // Pauldron shoulder armor with crisp specular rim highlight & steel rivets
        p.shader = RadialGradient(11.6f, 13.4f, 2.6f, intArrayOf(adjustColor(bodyColor, 1.52f), bodyColor, adjustColor(bodyColor, 0.7f)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(12.2f, 14.0f, 2.3f, p)
        c.drawCircle(19.8f, 14.0f, 2.3f, p)
        p.shader = null
        p.color = 0x99FFFFFF.toInt()
        c.drawCircle(11.4f, 13.2f, 0.65f, p)
        c.drawCircle(19.0f, 13.2f, 0.58f, p)
        // Brass shoulder rivets
        p.color = 0xFFF2C94C.toInt()
        c.drawCircle(12.6f, 15.1f, 0.36f, p)
        c.drawCircle(19.4f, 15.1f, 0.36f, p)

        // Heraldic surcoat / tabard with woven bottom border
        if (tabardColor != null) {
            p.shader = LinearGradient(13f, 14f, 19f, 24.5f, adjustColor(tabardColor, 1.24f), adjustColor(tabardColor, 0.68f), Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(13.1f, 14.2f, 18.9f, 24.8f), 1.0f, 1.0f, p)
            c.drawLine(13.4f, 23.6f, 18.6f, 23.6f, strokePaint(0.7f, 0xFFF2C94C.toInt()))
            c.drawRoundRect(RectF(13.1f, 14.2f, 18.9f, 24.8f), 1.0f, 1.0f, strokePaint(0.35f, 0x661C140E))
        }

        // Leather belt, satchel pouch & brass buckle
        p.shader = null
        p.color = 0xFF3E2918.toInt()
        c.drawRect(11.1f, 20.6f, 20.9f, 22.1f, p)
        p.color = 0xFFF2C94C.toInt()
        c.drawRect(15.0f, 20.4f, 17.0f, 22.3f, p)
        p.color = 0xFF5A3B23.toInt()
        c.drawRoundRect(RectF(11.4f, 21.8f, 13.4f, 24.0f), 0.6f, 0.6f, p)

        // Articulated swinging front arm & leather bracer
        c.drawLine(20.4f, 14.5f, 22.0f + armSwingFront, 21.2f, strokePaint(2.5f, adjustColor(bodyColor, 1.12f)))
        c.drawLine(21.2f + armSwingFront * 0.55f, 18.2f, 22.0f + armSwingFront, 21.2f, strokePaint(1.8f, 0xFF5A3B23.toInt()))
        c.drawCircle(22.0f + armSwingFront, 21.4f, 1.35f, fillPaint().apply { color = skin })

        // Head, face, eyes, beard/mustache & headgear
        drawHeadAndFace(
            c, 16f, 8.8f, 3.8f, skin,
            helmColor = helmColor, hoodColor = hoodColor, hatColor = hatColor,
            turbanColor = turbanColor, hairColor = hairColor, masked = masked, beardStyle = beardStyle,
        )

        if (plumeColor != null) {
            val pl = makePath(floatArrayOf(15.5f, 4.6f, 11.2f, 2.2f, 9.2f, 6.2f, 13.5f, 5.8f))
            p.shader = LinearGradient(9f, 2f, 16f, 6f, adjustColor(plumeColor, 1.25f), adjustColor(plumeColor, 0.7f), Shader.TileMode.CLAMP)
            c.drawPath(pl, p)
        }
    }

    private fun drawHeadAndFace(
        c: Canvas, cx: Float, cy: Float, r: Float, skin: Int,
        helmColor: Int? = null, hoodColor: Int? = null, hatColor: Int? = null,
        turbanColor: Int? = null, hairColor: Int? = null, scarfColor: Int? = null,
        masked: Boolean = false, beardStyle: Int = 0,
    ) {
        val p = fillPaint()
        p.shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.2f, intArrayOf(adjustColor(skin, 1.12f), adjustColor(skin, 0.8f)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        c.drawCircle(cx, cy, r, strokePaint(0.42f, 0x88241810.toInt()))

        val facialHair = hairColor ?: 0xFF3A2416.toInt()
        if (masked) {
            p.shader = null
            p.color = 0xFF18171C.toInt()
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 15f, 150f, false, p)
        } else {
            // Subtle nose bridge & mouth expression shadow
            c.drawLine(cx + 0.1f, cy + 0.2f, cx + 0.3f, cy + 1.2f, strokePaint(0.35f, 0x664A2D19))
            // Facial hair diversity: 1 = trimmed beard, 2 = Persian curved mustache, 3 = full sage beard
            p.shader = null
            p.color = facialHair
            when (beardStyle) {
                1 -> c.drawArc(RectF(cx - r * 0.72f, cy + 0.5f, cx + r * 0.72f, cy + r + 0.3f), 10f, 160f, true, p)
                2 -> {
                    c.drawLine(cx - 1.4f, cy + 1.55f, cx + 0.1f, cy + 1.15f, strokePaint(0.65f, facialHair))
                    c.drawLine(cx + 0.1f, cy + 1.15f, cx + 1.5f, cy + 1.55f, strokePaint(0.65f, facialHair))
                }
                3 -> {
                    val beard = makePath(floatArrayOf(cx - r * 0.78f, cy + 0.6f, cx + r * 0.78f, cy + 0.6f, cx + r * 0.48f, cy + r + 1.3f, cx, cy + r + 1.8f, cx - r * 0.48f, cy + r + 1.3f))
                    c.drawPath(beard, p)
                }
            }
        }
        // Subtle crisp eyes + expressive brows
        p.shader = null
        p.color = 0xFF1E1712.toInt()
        c.drawCircle(cx + 0.9f, cy + 0.05f, 0.48f, p)
        c.drawCircle(cx - 1.1f, cy + 0.05f, 0.42f, p)
        c.drawLine(cx - 1.6f, cy - 0.75f, cx - 0.5f, cy - 0.65f, strokePaint(0.32f, facialHair))
        c.drawLine(cx + 0.4f, cy - 0.65f, cx + 1.5f, cy - 0.75f, strokePaint(0.32f, facialHair))

        when {
            helmColor != null -> {
                val hp = Path().apply {
                    arcTo(RectF(cx - r - 0.5f, cy - r - 1.1f, cx + r + 0.5f, cy + r * 0.5f), 180f, 180f, false)
                    lineTo(cx + r + 0.7f, cy - 0.4f)
                    lineTo(cx - r - 0.7f, cy - 0.4f)
                    close()
                }
                p.shader = LinearGradient(cx - r, cy - r, cx + r, cy, adjustColor(helmColor, 1.38f), adjustColor(helmColor, 0.58f), Shader.TileMode.CLAMP)
                c.drawPath(hp, p)
                overlayTexture(c, hp, SurfaceTextures.metalShader(scale = 0.28f), alpha = 90, multiply = true)
                c.drawPath(hp, strokePaint(0.45f, 0x991E1610.toInt()))
                // Metallic helmet brow sheen arc & gold rivet trim
                c.drawArc(RectF(cx - r + 0.6f, cy - r - 0.1f, cx + r - 0.6f, cy + 0.6f), 205f, 85f, false, strokePaint(0.8f, 0xDDFFFFFF.toInt()))
                c.drawLine(cx - r - 0.4f, cy - 0.6f, cx + r + 0.4f, cy - 0.6f, strokePaint(0.55f, 0xFFF2C94C.toInt()))
                // Nose guard bar
                c.drawLine(cx + 0.1f, cy - 1.2f, cx + 0.1f, cy + 1.6f, strokePaint(0.72f, adjustColor(helmColor, 0.82f)))
            }
            turbanColor != null -> {
                // Wrapped Persian cloth turban with gentle layered folds
                p.shader = LinearGradient(cx - r - 1f, cy - r - 1.8f, cx + r + 1f, cy - 0.4f, adjustColor(turbanColor, 1.18f), adjustColor(turbanColor, 0.68f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - r - 1.2f, cy - r - 1.8f, cx + r + 1.2f, cy - 0.4f), p)
                c.drawArc(RectF(cx - r - 0.8f, cy - r - 1.2f, cx + r + 0.8f, cy - 0.2f), 195f, 150f, false, strokePaint(0.42f, adjustColor(turbanColor, 0.55f)))
                c.drawOval(RectF(cx - r - 1.2f, cy - r - 1.8f, cx + r + 1.2f, cy - 0.4f), strokePaint(0.42f, 0x77241A10))
            }
            hoodColor != null -> {
                val hood = Path().apply {
                    moveTo(cx - r - 0.8f, cy + 2.2f)
                    quadTo(cx - r - 1.2f, cy - r - 1.4f, cx, cy - r - 1.2f)
                    quadTo(cx + r + 0.8f, cy - r - 0.8f, cx + r + 0.5f, cy - 0.8f)
                    quadTo(cx, cy - 2.2f, cx - r - 0.4f, cy + 1.5f)
                    close()
                }
                p.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, adjustColor(hoodColor, 1.18f), adjustColor(hoodColor, 0.65f), Shader.TileMode.CLAMP)
                c.drawPath(hood, p)
                c.drawPath(hood, strokePaint(0.42f, 0x881A1410.toInt()))
            }
            hatColor != null -> {
                p.shader = LinearGradient(cx - r, cy - r, cx + r, cy, adjustColor(hatColor, 1.2f), adjustColor(hatColor, 0.65f), Shader.TileMode.CLAMP)
                c.drawOval(RectF(cx - r - 1.4f, cy - r - 0.4f, cx + r + 1.4f, cy - r * 0.1f), p)
                c.drawRoundRect(RectF(cx - r + 0.4f, cy - r - 1.4f, cx + r - 0.4f, cy - r * 0.35f), 1.4f, 1.4f, p)
            }
            scarfColor != null -> {
                p.shader = LinearGradient(cx - r, cy - r, cx + r, cy + 2f, adjustColor(scarfColor, 1.22f), adjustColor(scarfColor, 0.68f), Shader.TileMode.CLAMP)
                val sc = makePath(floatArrayOf(cx - r - 0.6f, cy + 2.5f, cx - r - 0.4f, cy - r - 0.6f, cx + r + 0.4f, cy - r - 0.6f, cx + r + 0.2f, cy - 1.2f, cx, cy - 2.2f, cx - r + 0.5f, cy + 2.2f))
                c.drawPath(sc, p)
                c.drawPath(sc, strokePaint(0.4f, 0x881A120E.toInt()))
            }
            hairColor != null -> {
                p.shader = null
                p.color = hairColor
                c.drawArc(RectF(cx - r - 0.3f, cy - r - 0.5f, cx + r + 0.3f, cy + 0.6f), 180f, 180f, true, p)
            }
        }
    }

    private fun drawKiteShield(c: Canvas, cx: Float, cy: Float, color: Int, trim: Int) {
        val sp = Path().apply {
            moveTo(cx - 2.8f, cy - 4.0f)
            lineTo(cx + 2.8f, cy - 4.0f)
            lineTo(cx + 2.6f, cy + 0.8f)
            quadTo(cx, cy + 5.2f, cx, cy + 5.4f)
            quadTo(cx, cy + 5.2f, cx - 2.6f, cy + 0.8f)
            close()
        }
        val p = fillPaint()
        p.shader = LinearGradient(cx - 3f, cy - 4f, cx + 3f, cy + 5f, adjustColor(color, 1.25f), adjustColor(color, 0.65f), Shader.TileMode.CLAMP)
        c.drawPath(sp, p)
        // Subtle metallic specular sheen across shield boss
        c.drawLine(cx - 2.0f, cy - 3.0f, cx + 0.4f, cy - 0.2f, strokePaint(0.85f, 0x66FFFFFF))
        c.drawPath(sp, strokePaint(0.68f, trim))
        // Cross / heraldic bar & center boss rivet
        c.drawLine(cx, cy - 3.0f, cx, cy + 3.4f, strokePaint(0.55f, trim))
        c.drawLine(cx - 1.8f, cy - 0.8f, cx + 1.8f, cy - 0.8f, strokePaint(0.55f, trim))
        p.shader = null
        p.color = 0xFFE8F0FA.toInt()
        c.drawCircle(cx, cy - 0.8f, 0.65f, p)
    }

    private fun drawSword(c: Canvas, handX: Float, handY: Float, angleDeg: Float, len: Float, bladeColor: Int, hiltColor: Int) {
        c.save()
        c.rotate(angleDeg, handX, handY)
        val blade = makePath(floatArrayOf(handX - 0.8f, handY, handX, handY - len, handX + 0.9f, handY))
        val p = fillPaint()
        p.shader = LinearGradient(handX - 1f, handY, handX + 1f, handY, 0xFFFFFFFF.toInt(), bladeColor, Shader.TileMode.CLAMP)
        c.drawPath(blade, p)
        c.drawPath(blade, strokePaint(0.32f, 0x88242C36.toInt()))
        c.drawLine(handX - 2.4f, handY, handX + 2.4f, handY, strokePaint(1.0f, hiltColor))
        c.drawLine(handX, handY, handX, handY + 2.6f, strokePaint(0.95f, 0xFF4F341D.toInt()))
        c.restore()
    }

    private fun drawWheel(c: Canvas, cx: Float, cy: Float, r: Float, rimColor: Int, rotDeg: Float = 0f) {
        val sp = strokePaint(0.7f, adjustColor(rimColor, 0.85f))
        for (deg in 0 until 180 step 45) {
            val rad = (deg + rotDeg) * PI / 180.0
            c.drawLine(
                cx + cos(rad).toFloat() * r, cy + sin(rad).toFloat() * r,
                cx - cos(rad).toFloat() * r, cy - sin(rad).toFloat() * r, sp,
            )
        }
        c.drawCircle(cx, cy, r, strokePaint(1.1f, rimColor))
        c.drawCircle(cx, cy, r * 0.25f, fillPaint().apply { color = 0xFF8C97A8.toInt() })
    }

    private fun drawCatapult(c: Canvas, wood: Int, woodDark: Int, metal: Int, tunic: Int, wheelRot: Float) {
        val p = fillPaint()
        val frameRect = RectF(5f, 18.5f, 27f, 25.5f)
        p.shader = LinearGradient(5f, 18f, 27f, 26f, adjustColor(wood, 1.15f), woodDark, Shader.TileMode.CLAMP)
        c.drawRoundRect(frameRect, 1.4f, 1.4f, p)
        val framePath = Path().apply { addRoundRect(frameRect, 1.4f, 1.4f, Path.Direction.CW) }
        overlayTexture(c, framePath, SurfaceTextures.woodShader(scale = 0.08f, seed = 11), alpha = 155, multiply = true)
        c.drawRoundRect(frameRect, 1.4f, 1.4f, strokePaint(0.5f, 0xAA1F130A.toInt()))
        c.drawLine(10f, 19f, 16f, 12f, strokePaint(1.8f, woodDark))
        c.drawLine(22f, 19f, 16f, 12f, strokePaint(1.8f, woodDark))
        c.drawLine(16f, 20f, 10.5f, 6.2f, strokePaint(2.1f, adjustColor(wood, 1.1f)))
        p.shader = RadialGradient(9.2f, 5.2f, 3.6f, intArrayOf(0xFFD6D0C5.toInt(), 0xFF6B655D.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(9.8f, 5.8f, 3.0f, p)
        c.drawCircle(9.8f, 5.8f, 3.0f, strokePaint(0.4f, 0x9926221C.toInt()))
        drawKiteShield(c, 16f, 22f, tunic, 0xFFF2C94C.toInt())
        drawWheel(c, 9f, 27f, 3.6f, woodDark, wheelRot)
        drawWheel(c, 23f, 27f, 3.6f, woodDark, wheelRot)
        p.shader = null
        p.color = metal
        c.drawCircle(9f, 27f, 0.8f, p)
        c.drawCircle(23f, 27f, 0.8f, p)
    }

    private fun drawBatteringRam(c: Canvas, wood: Int, woodDark: Int, metal: Int, metalDark: Int, tunic: Int, wheelRot: Float, stride: Float) {
        val p = fillPaint()
        val sway = stride * 1.1f
        p.shader = LinearGradient(4f, 18f, 28f, 23f, wood, woodDark, Shader.TileMode.CLAMP)
        c.drawRect(3.5f + sway, 19.2f, 26f + sway, 22.8f, p)
        val ramHead = makePath(floatArrayOf(24.5f + sway, 17.5f, 29.5f + sway, 20.8f, 24.5f + sway, 24f))
        p.shader = LinearGradient(24f, 18f, 29f, 24f, 0xFFEBF2F7.toInt(), metalDark, Shader.TileMode.CLAMP)
        c.drawPath(ramHead, p)
        c.drawPath(ramHead, strokePaint(0.48f, 0xAA1F222A.toInt()))
        val roof = makePath(floatArrayOf(3f, 18.5f, 16f, 9f, 28f, 18.5f))
        p.shader = LinearGradient(4f, 9f, 28f, 19f, adjustColor(wood, 1.18f), woodDark, Shader.TileMode.CLAMP)
        c.drawPath(roof, p)
        overlayTexture(c, roof, SurfaceTextures.woodShader(scale = 0.075f, seed = 23), alpha = 165, multiply = true)
        c.drawPath(roof, strokePaint(0.55f, 0xAA1F130A.toInt()))
        c.drawRect(5f, 18f, 25f, 26f, fillPaint().apply { color = adjustColor(wood, 0.82f) })
        c.drawRect(5f, 19.5f, 25f, 21.5f, fillPaint().apply { color = tunic })
        drawWheel(c, 9.5f, 27.6f, 3.6f, woodDark, wheelRot)
        drawWheel(c, 21.5f, 27.6f, 3.6f, woodDark, wheelRot)
        c.drawCircle(26.5f + sway, 20.2f, 0.6f, fillPaint().apply { color = metal })
    }

    private fun drawSiegeLadder(c: Canvas, wood: Int, woodDark: Int, metal: Int, wheelRot: Float) {
        c.drawRect(5f, 24f, 27f, 27.5f, fillPaint().apply { color = woodDark })
        drawWheel(c, 8.5f, 28f, 3.0f, woodDark, wheelRot)
        drawWheel(c, 23.5f, 28f, 3.0f, woodDark, wheelRot)
        c.drawLine(10.5f, 26f, 14.5f, 3.5f, strokePaint(1.7f, wood))
        c.drawLine(19.5f, 26f, 23.5f, 3.5f, strokePaint(1.7f, wood))
        for (i in 0..5) {
            val t = i / 5f
            val y = 23f - t * 18f
            val sx = 10.5f + t * 4f
            c.drawLine(sx, y, sx + 9f, y, strokePaint(1.1f, adjustColor(wood, 1.3f)))
        }
        c.drawLine(14.5f, 3.5f, 16.5f, 1.8f, strokePaint(0.9f, metal))
        c.drawLine(23.5f, 3.5f, 25.5f, 1.8f, strokePaint(0.9f, metal))
    }

    private fun drawCaravan(c: Canvas, wood: Int, woodDark: Int, tunic: Int, wheelRot: Float) {
        val p = fillPaint()
        val canopy = Path().apply {
            moveTo(4f, 22f)
            lineTo(4f, 14f)
            quadTo(14f, 6.5f, 24f, 14f)
            lineTo(24f, 22f)
            close()
        }
        p.shader = LinearGradient(4f, 8f, 24f, 22f, 0xFFFBF3E2.toInt(), 0xFFD4C19B.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(canopy, p)
        c.drawPath(canopy, strokePaint(0.55f, 0xAA6B5636.toInt()))
        c.drawLine(10f, 10.5f, 10f, 22f, strokePaint(0.55f, 0x999C845E.toInt()))
        c.drawLine(18f, 10.5f, 18f, 22f, strokePaint(0.55f, 0x999C845E.toInt()))
        c.drawRect(4f, 19.8f, 24f, 21.8f, fillPaint().apply { color = tunic })
        p.shader = LinearGradient(3f, 21f, 26f, 26f, wood, woodDark, Shader.TileMode.CLAMP)
        c.drawRect(3.2f, 21.6f, 26f, 25.8f, p)
        drawWheel(c, 8.2f, 27.2f, 3.8f, woodDark, wheelRot)
        drawWheel(c, 20.5f, 27.2f, 3.8f, woodDark, wheelRot)
    }

    private fun drawOxCart(c: Canvas, wood: Int, woodDark: Int, wheelRot: Float, stride: Float) {
        val p = fillPaint()
        p.shader = LinearGradient(2.5f, 19f, 18f, 25f, wood, woodDark, Shader.TileMode.CLAMP)
        c.drawRect(2.5f, 19.5f, 17.5f, 24.8f, p)
        p.shader = LinearGradient(3f, 12.5f, 10f, 19.5f, 0xFFE3DDD2.toInt(), 0xFF9C968B.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(3.5f, 13.0f, 10.2f, 19.6f), 0.9f, 0.9f, p)
        c.drawRoundRect(RectF(3.5f, 13.0f, 10.2f, 19.6f), 0.9f, 0.9f, strokePaint(0.45f, 0x883D3830.toInt()))
        p.shader = LinearGradient(9.8f, 14f, 16.5f, 19.5f, 0xFFD4CEC2.toInt(), 0xFF8C867B.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(10.0f, 14.2f, 16.4f, 19.6f), 0.9f, 0.9f, p)
        c.drawRoundRect(RectF(10.0f, 14.2f, 16.4f, 19.6f), 0.9f, 0.9f, strokePaint(0.45f, 0x883D3830.toInt()))
        // Hemp rope bindings holding quarried stone blocks securely
        val rope = strokePaint(0.58f, 0xFFD4B57E.toInt())
        c.drawLine(4.5f, 19.5f, 6.8f, 12.8f, rope)
        c.drawLine(15.2f, 19.5f, 13.0f, 14.0f, rope)
        c.drawLine(5.5f, 15.2f, 15.0f, 15.6f, rope)
        drawWheel(c, 6.8f, 26.2f, 3.6f, woodDark, wheelRot)
        drawWheel(c, 13.8f, 26.2f, 3.6f, woodDark, wheelRot)
        c.drawLine(17f, 21f, 23f, 19.2f, strokePaint(1.5f, woodDark))
        // Wooden ox yoke harness
        c.drawLine(23.2f, 14.4f, 25.0f, 19.2f, strokePaint(1.3f, 0xFF8C5B2D.toInt()))
        c.drawLine(24.0f, 17.5f, 27.6f, 18.2f, strokePaint(0.7f, 0xFFD4B57E.toInt()))
        // Articulated 4-leg ox gait
        val legDark = 0xFF3E2412.toInt()
        val legLit = 0xFF59351C.toInt()
        c.drawLine(20.0f, 22.5f, 20.0f - stride * 2.0f, 29.0f, strokePaint(1.4f, legDark))
        c.drawLine(25.5f, 22.5f, 25.5f + stride * 2.0f, 29.0f, strokePaint(1.4f, legDark))
        p.shader = LinearGradient(18.5f, 15f, 29f, 24f, 0xFFA66F47.toInt(), 0xFF6B4226.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(18.5f, 15.8f, 28.8f, 23.6f), 3.4f, 3.4f, p)
        c.drawLine(21.2f, 22.5f, 21.2f + stride * 2.2f, 29.2f, strokePaint(1.6f, legLit))
        c.drawLine(26.8f, 22.5f, 27.0f - stride * 2.2f, 29.2f, strokePaint(1.6f, legLit))
        val headBob = kotlin.math.abs(stride) * 0.6f
        c.drawRoundRect(RectF(25.8f, 12.6f + headBob, 31.2f, 18.2f + headBob), 2.2f, 2.2f, p)
        val horns = strokePaint(1.0f, 0xFFF7EFE0.toInt())
        c.drawLine(27.2f, 13.0f + headBob, 26.2f, 10.0f + headBob, horns)
        c.drawLine(29.2f, 13.0f + headBob, 30.8f, 10.2f + headBob, horns)
        c.drawCircle(29.2f, 15.2f + headBob, 0.55f, fillPaint().apply { color = 0xFF1A120C.toInt() })
    }

    private fun drawMountedUnit(
        c: Canvas, isHorseArcher: Boolean,
        tunic: Int, tunicLight: Int, metal: Int, metalDark: Int, skin: Int, wood: Int,
        stride: Float = 0f, variant: Int = 0, hairColor: Int = 0xFF3A2416.toInt(),
    ) {
        val p = fillPaint()
        val horseBody = when {
            isHorseArcher && variant % 2 == 0 -> 0xFFB88856.toInt()
            isHorseArcher -> 0xFFD8D0C2.toInt() // pale steppe horse
            variant == 1 -> 0xFF47372B.toInt() // dark bay charger
            variant == 2 -> 0xFF2E2926.toInt() // charcoal warhorse
            else -> 0xFF7D4B2B.toInt() // chestnut
        }
        val horseDark = adjustColor(horseBody, 0.65f)
        val tailFlick = stride * 2.2f
        val tail = makePath(floatArrayOf(6.8f, 18.5f, 3.2f - kotlin.math.abs(tailFlick), 23.5f - tailFlick * 0.4f, 5.2f - kotlin.math.abs(tailFlick) * 0.6f, 26.2f, 8.2f, 20.8f))
        p.shader = null
        p.color = 0xFF332014.toInt()
        c.drawPath(tail, p)
        // Dynamic 4-leg horse gallop (back pair darker, front pair lit)
        val swingRear = stride * 3.8f
        val swingFront = -stride * 3.8f
        val liftA = if (stride > 0f) 1.4f else 0f
        val liftB = if (stride < 0f) 1.4f else 0f
        c.drawLine(9.5f, 23f, 8.8f + swingRear, 30.2f - liftA, strokePaint(1.7f, adjustColor(horseDark, 0.82f)))
        c.drawLine(12.2f, 23f, 12.8f - swingRear, 30.0f - liftB, strokePaint(1.5f, horseDark))
        c.drawLine(19.5f, 23f, 20.8f + swingFront, 30.2f - liftB, strokePaint(1.7f, horseDark))
        c.drawLine(21.5f, 23f, 23.2f - swingFront, 29.8f - liftA, strokePaint(1.5f, adjustColor(horseDark, 0.9f)))

        val bodyLift = if (stride != 0f) -0.7f else 0f
        c.save()
        c.translate(0f, bodyLift)
        p.shader = LinearGradient(7f, 16.5f, 24f, 25f, adjustColor(horseBody, 1.2f), horseDark, Shader.TileMode.CLAMP)
        c.drawOval(RectF(6.8f, 16.8f, 23.8f, 25.0f), p)
        c.drawOval(RectF(6.8f, 16.8f, 23.8f, 25.0f), strokePaint(0.45f, 0x8824160E.toInt()))
        val neck = makePath(floatArrayOf(19.2f, 19.8f, 23.2f, 10.6f + stride * 0.5f, 28.8f, 13.8f + stride * 0.8f, 27.6f, 16.4f + stride * 0.6f, 23.8f, 15.2f, 22.8f, 21.8f))
        c.drawPath(neck, p)
        c.drawPath(neck, strokePaint(0.45f, 0x8824160E.toInt()))
        p.shader = null
        // Heraldic quilted barding caparison with gold fringe trim
        p.color = tunic
        c.drawRoundRect(RectF(10.0f, 17.0f, 19.8f, 22.8f), 1.6f, 1.6f, p)
        c.drawLine(10.4f, 22.1f, 19.4f, 22.1f, strokePaint(0.65f, 0xFFF2C94C.toInt()))
        // Braided flowing horse mane & leather bridle reins
        val mane = makePath(floatArrayOf(22.4f, 11.4f, 19.5f - kotlin.math.abs(stride), 14.2f, 20.6f, 17.4f, 22.6f, 14.0f))
        p.color = 0xFF2B1B11.toInt()
        c.drawPath(mane, p)
        c.drawLine(26.4f, 15.6f + stride * 0.6f, 18.4f, 16.5f, strokePaint(0.48f, 0xFF3A2416.toInt()))
        val rBody = if (isHorseArcher) tunicLight else metal
        p.shader = LinearGradient(11f, 8.5f, 19f, 18f, adjustColor(rBody, 1.25f), adjustColor(rBody, 0.7f), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(11.8f, 8.8f, 18.8f, 18.0f), 2.2f, 2.2f, p)
        drawHeadAndFace(
            c, 15.3f, 6.0f, 3.0f, skin,
            helmColor = if (isHorseArcher) null else metal,
            turbanColor = if (isHorseArcher) 0xFFEAD9B4.toInt() else null,
            hairColor = hairColor, beardStyle = if (variant % 2 == 0) 2 else 1,
        )
        if (isHorseArcher) {
            val bow = Path().apply { moveTo(20f, 5f); quadTo(25f, 11.5f, 20f, 18f) }
            c.drawPath(bow, strokePaint(1.1f, wood))
        } else {
            c.drawLine(18.5f, 15.8f, 28.5f, 2.5f + stride * 0.7f, strokePaint(1.3f, metal))
            val pen = makePath(floatArrayOf(26.5f, 5.2f, 21.5f, 6.5f - stride * 0.8f, 24.8f, 8.5f))
            p.shader = null
            p.color = tunic
            c.drawPath(pen, p)
            drawKiteShield(c, 13.8f, 14.5f, tunic, 0xFFF2C94C.toInt())
        }
        c.drawCircle(25.2f, 13.8f + stride * 0.6f, 0.5f, fillPaint().apply { color = metalDark })
        c.restore()
    }

    fun buildAnimal(type: AnimalType, facingLeft: Boolean, walkFrame: Int = 0, variant: Int = 0): ImageBitmap {
        val v = ((variant % 3) + 3) % 3
        val frame = walkFrame.coerceIn(0, 4)
        val stride = when (frame) {
            1 -> 0.55f
            2 -> 1.0f
            3 -> -0.55f
            4 -> -1.0f
            else -> 0f
        }
        val bmp = Bitmap.createBitmap((24 * ANIMAL_SCALE).toInt(), (24 * ANIMAL_SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(ANIMAL_SCALE, ANIMAL_SCALE)
        c.save()
        if (facingLeft) c.scale(-1f, 1f, 12f, 12f)
        val p = fillPaint()

        when (type) {
            AnimalType.FISH -> {
                val wag = stride * 2.4f
                val bodyTop = when (v) {
                    1 -> 0xFFFFB854.toInt() // golden koi/trout
                    2 -> 0xFF6BB5A8.toInt() // emerald trout
                    else -> 0xFFBCEFFF.toInt() // silver river carp
                }
                val bodyBot = when (v) {
                    1 -> 0xFFD96426.toInt()
                    2 -> 0xFF285E63.toInt()
                    else -> 0xFF3E8FBF.toInt()
                }
                val tail = makePath(floatArrayOf(7.2f, 12f, 2.8f, 8.5f + wag, 4.2f, 12f + wag * 0.35f, 2.8f, 15.5f + wag))
                p.color = bodyBot
                c.drawPath(tail, p)
                p.shader = LinearGradient(6f, 9f, 18f, 15f, bodyTop, bodyBot, Shader.TileMode.CLAMP)
                c.drawOval(RectF(6.2f, 9.2f - wag * 0.1f, 18.2f, 15.0f - wag * 0.1f), p)
                c.drawOval(RectF(6.2f, 9.2f - wag * 0.1f, 18.2f, 15.0f - wag * 0.1f), strokePaint(0.45f, 0xAA194563.toInt()))
                p.shader = null
                p.color = adjustColor(bodyTop, 1.15f)
                c.drawOval(RectF(9.5f, 10.6f, 14.5f, 12.2f), p)
                p.color = 0xFF0E2233.toInt()
                c.drawCircle(15.6f, 11.4f, 0.7f, p)
            }
            AnimalType.DEER -> {
                drawGroundShadow(c, 12f, 20.5f, 7f, 2.4f, 70)
                val sw = stride * 2.3f
                val coatLight = when (v) {
                    1 -> 0xFFD6A46E.toInt() // lighter spotted doe
                    2 -> 0xFF8C623D.toInt() // dark highland stag
                    else -> 0xFFC2854E.toInt() // tawny stag
                }
                val coatDark = adjustColor(coatLight, 0.58f)
                // Far legs
                c.drawLine(8.2f, 15f, 7.6f - sw, 20.5f - (if (stride < 0f) 0.9f else 0f), strokePaint(0.95f, adjustColor(coatDark, 0.85f)))
                c.drawLine(13.8f, 15f, 14.6f + sw, 20.5f - (if (stride > 0f) 0.9f else 0f), strokePaint(0.95f, adjustColor(coatDark, 0.85f)))
                // Near legs
                c.drawLine(9.2f, 15f, 8.6f + sw, 20.6f - (if (stride > 0f) 0.9f else 0f), strokePaint(1.1f, coatDark))
                c.drawLine(14.8f, 15f, 15.4f - sw, 20.6f - (if (stride < 0f) 0.9f else 0f), strokePaint(1.1f, coatDark))
                c.save()
                c.translate(0f, if (stride != 0f) -0.5f else 0f)
                p.shader = LinearGradient(6f, 10f, 17f, 16f, coatLight, coatDark, Shader.TileMode.CLAMP)
                c.drawOval(RectF(6.2f, 10.4f, 16.5f, 16.0f), p)
                // Small white rump tail tuft
                p.shader = null
                p.color = 0xFFF2EADF.toInt()
                c.drawCircle(6.2f, 12.2f, 1.0f, p)
                p.shader = LinearGradient(13f, 6f, 19f, 13f, coatLight, coatDark, Shader.TileMode.CLAMP)
                val neck = makePath(floatArrayOf(13.5f, 11.5f, 15.5f, 6.2f, 19.2f, 7.5f, 18.2f, 9.5f, 16f, 9.5f, 15.5f, 13.5f))
                c.drawPath(neck, p)
                if (v == 1) {
                    // Dappled doe spots & attentive upright ears
                    p.shader = null
                    p.color = 0xFFF7E5C8.toInt()
                    c.drawCircle(9.2f, 12.2f, 0.55f, p)
                    c.drawCircle(11.6f, 11.8f, 0.52f, p)
                    c.drawCircle(13.4f, 12.6f, 0.48f, p)
                    p.color = coatDark
                    c.drawLine(15.8f, 6.6f, 14.8f, 4.4f, strokePaint(0.8f, coatDark))
                } else {
                    // Branched antlers on stags (wider rack on highland stag variant 2)
                    val ant = strokePaint(0.7f, 0xFF4F341D.toInt())
                    c.drawLine(16.2f, 6.6f, 14.0f, 2.2f, ant)
                    c.drawLine(15.1f, 4.4f, 17.5f, 2.6f, ant)
                    if (v == 2) {
                        c.drawLine(14.5f, 3.2f, 12.6f, 2.0f, ant)
                        c.drawLine(16.5f, 3.5f, 18.4f, 1.8f, ant)
                    }
                }
                c.drawCircle(17.2f, 7.8f, 0.45f, fillPaint().apply { color = 0xFF1E140C.toInt() })
                c.restore()
            }
            AnimalType.SHEEP -> {
                drawGroundShadow(c, 11.5f, 20.5f, 6.5f, 2.2f, 68)
                val sw = stride * 1.9f
                val woolTop = when (v) {
                    1 -> 0xFFF2EAD9.toInt() // warm cream
                    2 -> 0xFF7D746A.toInt() // dark mountain ram fleece
                    else -> 0xFFFFFFFF.toInt() // classic white
                }
                val woolBot = adjustColor(woolTop, 0.80f)
                val faceColor = if (v == 1) 0xFF6B4E38.toInt() else 0xFF3A3530.toInt()
                c.drawLine(8.0f, 16f, 8.0f - sw, 20.5f, strokePaint(1.1f, 0xFF282420.toInt()))
                c.drawLine(13.6f, 16f, 13.6f + sw, 20.5f, strokePaint(1.1f, 0xFF282420.toInt()))
                c.drawLine(9.2f, 16f, 9.2f + sw, 20.5f, strokePaint(1.2f, faceColor))
                c.drawLine(14.8f, 16f, 14.8f - sw, 20.5f, strokePaint(1.2f, faceColor))
                c.save()
                c.translate(0f, if (stride != 0f) -0.4f else 0f)
                p.shader = RadialGradient(10f, 12f, 6.5f, intArrayOf(woolTop, woolBot), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                for (pt in listOf(8.2f to 14.2f, 11.5f to 12.6f, 13.6f to 14.6f, 10.2f to 15.2f)) {
                    c.drawCircle(pt.first, pt.second, 3.6f, p)
                }
                p.shader = null
                p.color = faceColor
                c.drawOval(RectF(14.5f, 11.2f, 19.2f, 14.8f), p)
                if (v == 2) {
                    // Curled ram horn
                    c.drawArc(RectF(14.6f, 9.8f, 17.8f, 13.0f), 170f, 220f, false, strokePaint(0.95f, 0xFFC9B68E.toInt()))
                }
                c.drawCircle(17.5f, 12.6f, 0.45f, fillPaint().apply { color = 0xFFF2ECE1.toInt() })
                c.restore()
            }
            AnimalType.WOLF -> {
                drawGroundShadow(c, 12f, 20.5f, 7.5f, 2.3f, 72)
                val sw = stride * 2.6f
                val furLight = when (v) {
                    1 -> 0xFF525661.toInt() // dark charcoal alpha
                    2 -> 0xFF9C8463.toInt() // tawny steppe wolf
                    else -> 0xFF7D808A.toInt() // timber grey
                }
                val furDark = adjustColor(furLight, 0.48f)
                c.drawLine(7.4f, 15.5f, 6.8f - sw, 20.5f - (if (stride < 0f) 1.0f else 0f), strokePaint(1.05f, adjustColor(furDark, 0.85f)))
                c.drawLine(14.0f, 15.5f, 14.8f + sw, 20.5f - (if (stride > 0f) 1.0f else 0f), strokePaint(1.05f, adjustColor(furDark, 0.85f)))
                c.drawLine(8.6f, 15.5f, 8.2f + sw, 20.6f - (if (stride > 0f) 1.0f else 0f), strokePaint(1.2f, furDark))
                c.drawLine(15.2f, 15.5f, 16.0f - sw, 20.6f - (if (stride < 0f) 1.0f else 0f), strokePaint(1.2f, furDark))
                val tail = makePath(floatArrayOf(6f, 13f, 1.5f, 15.5f + stride * 1.6f, 4.2f, 16.5f + stride * 1.2f, 7.5f, 14.5f))
                p.color = furDark
                c.drawPath(tail, p)
                c.save()
                c.translate(0f, if (stride != 0f) -0.5f else 0f)
                p.shader = LinearGradient(5f, 10f, 18f, 16f, furLight, furDark, Shader.TileMode.CLAMP)
                c.drawOval(RectF(5.2f, 11.2f, 16.8f, 16.4f), p)
                val head = makePath(floatArrayOf(14.5f, 11.8f, 16.2f, 8.2f, 18.2f, 10.2f, 21.2f, 11.8f, 19.8f, 14.2f, 15.5f, 14.2f))
                c.drawPath(head, p)
                c.drawCircle(17.8f, 11.4f, 0.52f, fillPaint().apply { color = 0xFFFFCC4D.toInt() })
                c.restore()
            }
            AnimalType.BIRD -> {
                val wingTop = when (v) {
                    1 -> 0xFF9C724A.toInt() // falcon / hawk
                    2 -> 0xFF424652.toInt() // raven
                    else -> 0xFFF7F2E6.toInt() // white dove
                }
                val wingBot = adjustColor(wingTop, 0.68f)
                val wingTipY = when (frame) {
                    1 -> 6.4f
                    2 -> 3.6f
                    3 -> 14.2f
                    4 -> 18.2f
                    else -> 9.4f
                }
                val wingArchY = when (frame) {
                    1 -> 5.2f
                    2 -> 3.2f
                    3 -> 12.6f
                    4 -> 15.8f
                    else -> 7.0f
                }
                val leftWing = Path().apply {
                    moveTo(11.8f, 12.6f)
                    quadTo(6.2f, wingArchY, 1.6f, wingTipY)
                    quadTo(5.8f, 12.8f, 10.2f, 14.0f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(12.2f, 12.6f)
                    quadTo(17.8f, wingArchY, 22.4f, wingTipY)
                    quadTo(18.2f, 12.8f, 13.8f, 14.0f)
                    close()
                }
                p.shader = LinearGradient(2f, 5f, 22f, 17f, wingTop, wingBot, Shader.TileMode.CLAMP)
                c.drawPath(leftWing, p)
                c.drawPath(rightWing, p)
                c.drawLine(3.2f, wingTipY + 0.5f, 7.2f, 12.2f, strokePaint(0.42f, 0x776E6458))
                c.drawLine(20.8f, wingTipY + 0.5f, 16.8f, 12.2f, strokePaint(0.42f, 0x776E6458))
                c.drawPath(leftWing, strokePaint(0.45f, 0x8838332E.toInt()))
                c.drawPath(rightWing, strokePaint(0.45f, 0x8838332E.toInt()))
                p.shader = null
                p.color = adjustColor(wingBot, 0.72f)
                c.drawOval(RectF(10.0f, 11.2f, 14.0f, 14.6f), p)
            }
        }
        c.restore()
        return bmp.asImageBitmap()
    }
}
