package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KingdomColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianWood,
    primaryContainer = DeepBronze,
    onPrimaryContainer = ParchmentCream,
    secondary = CrimsonBanner,
    onSecondary = ParchmentCream,
    secondaryContainer = CrimsonDark,
    onSecondaryContainer = ParchmentCream,
    tertiary = CobaltShield,
    onTertiary = ParchmentCream,
    background = ObsidianWood,
    onBackground = ParchmentCream,
    surface = WalnutSurface,
    onSurface = ParchmentCream,
    surfaceVariant = WalnutElevated,
    onSurfaceVariant = ParchmentMuted,
    outline = StoneBorder,
    outlineVariant = IronSlate,
    error = AlertRed,
    onError = ObsidianWood,
)

private val KingdomShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun KingdomTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KingdomColorScheme,
        typography = KingdomTypography,
        shapes = KingdomShapes,
        content = content,
    )
}
