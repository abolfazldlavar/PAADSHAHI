package com.example.kingdom.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.GameSpeed
import com.example.kingdom.ui.GameUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.ManaBlue
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutElevated

private val persianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

@Composable
fun ResourceBar(
    state: GameUiState,
    onToggleSpeed: () -> Unit,
    onOpenPause: () -> Unit,
    onOpenAdvisor: () -> Unit = {},
    onOpenStore: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val r = state.resources
    val stats = state.stats
    val isNight = stats.timeOfDay < 0.22f || stats.timeOfDay > 0.78f
    val monthName = persianMonths.getOrElse((stats.monthNumber - 1).coerceIn(0, 11)) { "فروردین" }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, BronzeHighlight.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            CrimsonDark.copy(alpha = 0.94f),
                            ObsidianWood.copy(alpha = 0.96f),
                            ObsidianWood.copy(alpha = 0.96f),
                            CrimsonDark.copy(alpha = 0.92f),
                        ),
                    ),
                )
                .padding(horizontal = 6.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Pause / Menu button (48dp touch target)
            IconButton(
                onClick = onOpenPause,
                modifier = Modifier.testTag("pause_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = "منوی توقف",
                    tint = BrightGold,
                    modifier = Modifier.size(22.dp),
                )
            }

            // Contextual Advisor / Help button (48dp touch target)
            IconButton(
                onClick = onOpenAdvisor,
                modifier = Modifier.testTag("advisor_hint_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = "راهنما و کمک",
                    tint = Color(0xFFFFDE6A),
                    modifier = Modifier.size(21.dp),
                )
            }

            // In-app Store button (48dp touch target)
            IconButton(
                onClick = onOpenStore,
                modifier = Modifier.testTag("store_top_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = "فروشگاه",
                    tint = BrightGold,
                    modifier = Modifier.size(21.dp),
                )
            }

            SectionDivider()

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Calendar & Mode
                ResourceChip(
                    icon = Icons.Filled.CalendarMonth,
                    value = "$monthName ${stats.yearNumber}",
                    tint = BrightGold,
                    contentDesc = "تقویم پادشاهی",
                )
                Surface(
                    color = CrimsonBanner.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(5.dp),
                    border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = state.selectedMode.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentCream,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                SectionDivider()

                // Treasury & Honour
                ResourceChip(Icons.Filled.MonetizationOn, "${r.gold}", BrightGold, "طلا")
                ResourceChip(Icons.Filled.EmojiEvents, "${stats.honour}", Color(0xFFFFD885), "افتخار")

                SectionDivider()

                // Raw materials
                ResourceChip(Icons.Filled.Forest, "${r.wood}", Color(0xFF9CCB65), "چوب")
                ResourceChip(Icons.Filled.Landscape, "${r.stone}", Color(0xFFC9C4BA), "سنگ")
                ResourceChip(Icons.Filled.Hardware, "${r.iron}", Color(0xFF9FB8D4), "آهن")
                ResourceChip(Icons.Filled.LocalFireDepartment, "${r.pitch}", Color(0xFFDE9A52), "قیر")

                SectionDivider()

                // Food & Fishing
                ResourceChip(Icons.Filled.BakeryDining, "${r.totalFood}", Color(0xFFF2C166), "مجموع غذا")
                ResourceChip(Icons.Filled.SetMeal, "${r.fish}", ManaBlue, "ماهی")

                SectionDivider()

                // Population, Popularity & Fear/Good
                ResourceChip(Icons.Filled.Groups, "${stats.population}/${stats.maxPopulation}", ParchmentCream, "جمعیت")
                ResourceChip(
                    icon = if (stats.happiness >= 55) Icons.Filled.SentimentSatisfied else Icons.Filled.SentimentVeryDissatisfied,
                    value = "${stats.happiness}%",
                    tint = if (stats.happiness >= 55) HealthyGreen else AlertRed,
                    contentDesc = "محبوبیت",
                )
                val fearLabel = when {
                    stats.fearFactor > 0 -> "ترس +${stats.fearFactor}"
                    stats.fearFactor < 0 -> "مهر ${stats.fearFactor}"
                    else -> "متعادل"
                }
                val fearColor = when {
                    stats.fearFactor > 0 -> AlertRed
                    stats.fearFactor < 0 -> HealthyGreen
                    else -> ParchmentCream
                }
                Text(
                    text = fearLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = fearColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )

                SectionDivider()

                // Day/Night & Wave Timer
                ResourceChip(
                    icon = if (isNight) Icons.Filled.NightsStay else Icons.Filled.WbSunny,
                    value = "${stats.season.titleFa} • روز ${stats.dayNumber}",
                    tint = if (isNight) Color(0xFF8FB8F0) else BrightGold,
                    contentDesc = "فصل و روز",
                )
                if (state.selectedMode != GameMode.SANDBOX) {
                    ResourceChip(
                        icon = Icons.Filled.Shield,
                        value = "حمله ${state.nextWaveSecondsLeft}ث",
                        tint = if (state.nextWaveSecondsLeft <= 20) AlertRed else Color(0xFFE09165),
                        contentDesc = "زمان تا حمله بعدی",
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            Surface(
                onClick = onToggleSpeed,
                color = WalnutElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.7f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("speed_toggle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (state.speed == GameSpeed.FAST) Icons.Filled.FastForward else Icons.Filled.PlayArrow,
                        contentDescription = "سرعت بازی",
                        tint = BrightGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = state.speed.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(StoneBorder.copy(alpha = 0.9f)),
    )
}

@Composable
private fun ResourceChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    contentDesc: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = ParchmentCream,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
