package com.example.kingdom.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Custom crisp medieval tool & emblem icons for compact Stronghold-style category tabs:
 * - Castle turret (DEFENSE: walls, stairs, gates, bridges, towers)
 * - Builder hammer (INDUSTRY: mines, woodcutters, pitch, market)
 * - Curved harvest sickle (FOOD: farms, bakery, orchard, fishing dock, brewery)
 * - Village house (TOWN: houses, churches, inn, gardens, gallows)
 * - Sword & shield (MILITARY: barracks, siege workshop, armourer, smithy)
 * - War banner (ARMY: troop recruitment)
 */
@Composable
fun CastleTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Base keep body
        drawRect(tint, Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.56f))
        // Three battlements
        drawRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.18f, h * 0.22f))
        drawRect(tint, Offset(w * 0.41f, h * 0.14f), Size(w * 0.18f, h * 0.26f))
        drawRect(tint, Offset(w * 0.68f, h * 0.18f), Size(w * 0.18f, h * 0.22f))
        // Dark arched doorway cutout
        drawRoundRect(
            color = Color(0xFF1F160E),
            topLeft = Offset(w * 0.38f, h * 0.58f),
            size = Size(w * 0.24f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        )
    }
}

@Composable
fun HammerTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Wooden handle diagonal
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.84f),
            end = Offset(w * 0.68f, h * 0.30f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round,
        )
        // Hammer head block
        val head = Path().apply {
            moveTo(w * 0.46f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.44f)
            lineTo(w * 0.74f, h * 0.60f)
            lineTo(w * 0.34f, h * 0.32f)
            close()
        }
        drawPath(head, tint)
    }
}

@Composable
fun SickleTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Curved crescent sickle blade
        val blade = Path().apply {
            moveTo(w * 0.78f, h * 0.20f)
            cubicTo(w * 0.34f, h * 0.04f, w * 0.08f, h * 0.40f, w * 0.36f, h * 0.66f)
            lineTo(w * 0.44f, h * 0.54f)
            cubicTo(w * 0.28f, h * 0.40f, w * 0.42f, h * 0.22f, w * 0.78f, h * 0.20f)
            close()
        }
        drawPath(blade, tint)
        // Handle
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.60f),
            end = Offset(w * 0.62f, h * 0.88f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round,
        )
        // Small grip collar
        drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.40f, h * 0.62f))
    }
}

@Composable
fun HouseTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Gable roof
        val roof = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.48f)
            lineTo(w * 0.10f, h * 0.48f)
            close()
        }
        drawPath(roof, tint)
        // Chimney
        drawRect(tint, Offset(w * 0.66f, h * 0.18f), Size(w * 0.12f, h * 0.22f))
        // Walls
        drawRect(tint, Offset(w * 0.20f, h * 0.46f), Size(w * 0.60f, h * 0.42f))
        // Door cutout
        drawRect(Color(0xFF1F160E), Offset(w * 0.42f, h * 0.60f), Size(w * 0.16f, h * 0.28f))
    }
}

@Composable
fun SwordShieldTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Crossed sword behind shield
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.82f),
            end = Offset(w * 0.86f, h * 0.14f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.22f, h * 0.56f),
            end = Offset(w * 0.44f, h * 0.78f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round,
        )
        // Heraldic shield centered-right
        val shield = Path().apply {
            moveTo(w * 0.30f, h * 0.24f)
            lineTo(w * 0.76f, h * 0.24f)
            lineTo(w * 0.76f, h * 0.56f)
            cubicTo(w * 0.76f, h * 0.74f, w * 0.53f, h * 0.88f, w * 0.53f, h * 0.88f)
            cubicTo(w * 0.53f, h * 0.88f, w * 0.30f, h * 0.74f, w * 0.30f, h * 0.56f)
            close()
        }
        drawPath(shield, tint)
        drawPath(shield, Color(0xFF1F160E), style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
    }
}

@Composable
fun BannerTabIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Flagpole
        drawLine(tint, Offset(w * 0.24f, h * 0.12f), Offset(w * 0.24f, h * 0.90f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
        // Swallowtail medieval war banner
        val flag = Path().apply {
            moveTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.24f)
            lineTo(w * 0.68f, h * 0.40f)
            lineTo(w * 0.86f, h * 0.56f)
            lineTo(w * 0.28f, h * 0.56f)
            close()
        }
        drawPath(flag, tint)
    }
}
