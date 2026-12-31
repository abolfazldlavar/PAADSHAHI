package com.example.kingdom.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.GameSettings
import com.example.kingdom.core.GraphicsQuality
import com.example.kingdom.core.KeepUpgradeBranch
import com.example.kingdom.core.MatchOutcome
import com.example.kingdom.core.RationLevel
import com.example.kingdom.core.ResourceType
import com.example.kingdom.core.StoryPanel
import com.example.kingdom.core.TaxLevel
import com.example.kingdom.save.SaveSlotSummary
import com.example.kingdom.store.CheatCode
import com.example.kingdom.store.StoreState
import com.example.kingdom.ui.GameUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeFrame
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.LedgerGreen
import com.example.ui.theme.LedgerLeather
import com.example.ui.theme.LedgerPaper
import com.example.ui.theme.ManaBlue
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface

@Composable
internal fun KingdomDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutSurface,
            border = BorderStroke(1.5.dp, RoyalGold),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = ParchmentCream)
                    }
                }
                HorizontalDivider(color = StoneBorder, modifier = Modifier.padding(vertical = 6.dp))
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun PauseDialog(
    state: GameUiState,
    onResume: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onReturnMenu: () -> Unit,
    onOpenStore: () -> Unit = {},
    onOpenDiplomacy: () -> Unit = {},
    onOpenOnline: () -> Unit = {},
    showAdBanner: Boolean = false,
) {
    KingdomDialogFrame(title = "منوی توقف", onDismiss = onResume) {
        Button(onClick = onResume, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("resume_button")) {
            Text("ادامه بازی")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenLedger, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("دفتر شاهی", maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenDiplomacy,
                border = BorderStroke(1.dp, BrightGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightGold),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pause_diplomacy_button"),
            ) {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("دیپلماسی", maxLines = 1)
            }
            Button(
                onClick = onOpenStore,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pause_store_button"),
            ) {
                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("فروشگاه", maxLines = 1, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenSaves, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("ذخیره / بازیابی", maxLines = 1)
            }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("تنظیمات")
            }
            OutlinedButton(onClick = onOpenHelp, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("راهنما")
            }
        }
        OutlinedButton(
            onClick = onOpenOnline,
            border = BorderStroke(1.dp, BrightGold),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightGold),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pause_online_button"),
        ) {
            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("دنیای آنلاین، ذخیره ابری و اتحاد", maxLines = 1)
        }
        OutlinedButton(
            onClick = onReturnMenu,
            border = BorderStroke(1.dp, CrimsonBanner),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("منوی اصلی", maxLines = 1)
        }
        if (showAdBanner) {
            RemovableAdBanner(onRemoveAdsClick = onOpenStore)
        }
    }
}

@Composable
fun RemovableAdBanner(
    onRemoveAdsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onRemoveAdsClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianWood.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, BronzeHighlight.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("ad_banner_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Campaign, contentDescription = "تبلیغات", tint = BrightGold, modifier = Modifier.size(18.dp))
            Text(
                text = "تبلیغات نمایشی — با خرید «حذف تبلیغات» در فروشگاه برداشته می‌شود",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "حذف",
                style = MaterialTheme.typography.labelMedium,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun LedgerDialog(
    state: GameUiState,
    onChangeTax: (TaxLevel) -> Unit,
    onChangeRation: (RationLevel) -> Unit,
    onDismiss: () -> Unit,
) {
    val stats = state.stats
    val r = state.resources
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LedgerLeather,
            border = BorderStroke(2.dp, BronzeHighlight),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 370.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LedgerPaper,
                border = BorderStroke(1.dp, BronzeFrame),
                modifier = Modifier.padding(7.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null, tint = LedgerLeather)
                            Text(
                                "دفتر پادشاهی و قوانین حکومت",
                                style = MaterialTheme.typography.titleMedium,
                                color = LedgerLeather,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن دفتر", tint = ParchmentInk)
                        }
                    }
                    HorizontalDivider(color = BronzeFrame.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))

                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Top royal metrics row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LedgerMetricBox(
                                "محبوبیت",
                                "${stats.happiness}%",
                                if (stats.happiness >= 55) LedgerGreen else CrimsonBanner,
                                Modifier.weight(1f),
                            )
                            LedgerMetricBox("افتخار", "${stats.honour}", LedgerLeather, Modifier.weight(1f))
                            val fearText = when {
                                stats.fearFactor > 0 -> "ترس +${stats.fearFactor}"
                                stats.fearFactor < 0 -> "مهر ${stats.fearFactor}"
                                else -> "متعادل (۰)"
                            }
                            LedgerMetricBox(
                                "مهر / ترس",
                                fearText,
                                when {
                                    stats.fearFactor > 0 -> CrimsonBanner
                                    stats.fearFactor < 0 -> LedgerGreen
                                    else -> ParchmentInk
                                },
                                Modifier.weight(1f),
                            )
                            LedgerMetricBox("جمعیت", "${stats.population}/${stats.maxPopulation}", ParchmentInk, Modifier.weight(1f))
                        }

                        // Tax level selector (Bribe..Brutal)
                        Text("نرخ مالیات (تأثیر مستقیم بر طلا و محبوبیت):", style = MaterialTheme.typography.labelLarge, color = LedgerLeather, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (level in TaxLevel.entries) {
                                val active = stats.taxLevel == level
                                Surface(
                                    onClick = { onChangeTax(level) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) LedgerLeather else Color(0xFFE5D2A8),
                                    border = BorderStroke(1.dp, if (active) BrightGold else BronzeFrame),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tax_${level.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            level.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ParchmentCream else ParchmentInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            "${if (level.goldPerPop >= 0) "+" else ""}${level.goldPerPop}ط / ${if (level.happinessDelta >= 0) "+" else ""}${level.happinessDelta}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) BrightGold else BronzeFrame,
                                        )
                                    }
                                }
                            }
                        }

                        // Ration level selector (None..Double)
                        Text("میزان جیره غذایی (۵ نوع غذا):", style = MaterialTheme.typography.labelLarge, color = LedgerLeather, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (ration in RationLevel.entries) {
                                val active = stats.rationLevel == ration
                                Surface(
                                    onClick = { onChangeRation(ration) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) LedgerGreen else Color(0xFFE5D2A8),
                                    border = BorderStroke(1.dp, if (active) BrightGold else BronzeFrame),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ration_${ration.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            ration.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) Color.White else ParchmentInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            "${if (ration.happinessDelta >= 0) "+" else ""}${ration.happinessDelta} محبوبیت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) BrightGold else BronzeFrame,
                                        )
                                    }
                                }
                            }
                        }

                        // 5-Food variety & Stronghold goods breakdown
                        Text("موجودی انبار غله و کالاهای تخصصی:", style = MaterialTheme.typography.labelLarge, color = LedgerLeather, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FoodChip("نان", r.bread)
                            FoodChip("ماهی", r.fish, ManaBlue)
                            FoodChip("گوشت", r.meat, CrimsonBanner)
                            FoodChip("پنیر", r.cheese, Color(0xFFB57C00))
                            FoodChip("سیب", r.apple, LedgerGreen)
                            FoodChip("نوشیدنی", r.ale, BronzeFrame)
                            FoodChip("رازک", r.hops, Color(0xFF4A773C))
                            FoodChip("قیر", r.pitch, ObsidianWood)
                            FoodChip("چرم", r.leather, Color(0xFF6B4226))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFE7D6B0),
        border = BorderStroke(1.dp, BronzeFrame.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentInk.copy(alpha = 0.8f), maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun FoodChip(label: String, count: Int, accent: Color = ParchmentInk) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFFE7D6B0),
        border = BorderStroke(1.dp, BronzeFrame.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentInk)
            Text("$count", style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StoryComicDialog(
    panel: StoryPanel,
    onContinue: () -> Unit,
) {
    val accent = if (panel.isWarningTone) CrimsonBanner else RoyalGold
    Dialog(onDismissRequest = onContinue) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianWood,
            border = BorderStroke(2.5.dp, accent),
            tonalElevation = 14.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Comic banner header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = accent,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = if (panel.isWarningTone) ParchmentCream else ObsidianWood,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "فصل ${panel.chapter}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (panel.isWarningTone) ParchmentCream else ObsidianWood,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = panel.titleFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Cinematic painted battle artwork for story chapters
                val storyArtPreview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_story_siege_banner_1798453977544)
                } else null
                AsyncImage(
                    model = R.drawable.img_story_siege_banner_1798453977544,
                    contentDescription = panel.titleFa,
                    placeholder = storyArtPreview,
                    error = storyArtPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )

                // Comic speech bubble with speaker emblem
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LedgerPaper,
                    border = BorderStroke(2.dp, BronzeFrame),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (panel.isWarningTone) CrimsonBanner else BronzeFrame,
                            border = BorderStroke(1.5.dp, BrightGold),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = panel.speakerFa, tint = BrightGold, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${panel.speakerFa} • ${panel.speakerRoleFa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = LedgerLeather,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = panel.dialogueFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentInk,
                            )
                        }
                    }
                }

                // Objective ribbon
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = WalnutElevated,
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = panel.objectiveFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }

                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("story_continue_button"),
                ) {
                    Text("اجرای فرمان!", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MarketDialog(
    state: GameUiState,
    onTrade: (ResourceType, Int, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    KingdomDialogFrame(title = "بازار و تجارت کاروانی", onDismiss = onDismiss) {
        if (!state.hasMarket) {
            Text(
                "برای خرید و فروش منابع و جذب کاروان‌های تجاری، ابتدا یک ساختمان «بازار» بسازید.",
                style = MaterialTheme.typography.bodyMedium,
                color = AlertRed,
            )
        } else {
            Text("موجودی طلا: ${state.resources.gold}  |  ظرفیت انبار: ${state.storageCap}", style = MaterialTheme.typography.titleSmall, color = BrightGold)
            for (res in ResourceType.entries.filter { it != ResourceType.GOLD }) {
                val owned = state.resources.get(res)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WalnutElevated,
                    border = BorderStroke(1.dp, StoneBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${res.titleFa}: $owned", style = MaterialTheme.typography.titleSmall, color = ParchmentCream)
                            Text("خرید ۱۰: ${res.baseBuyPrice * 10} طلا | فروش ۱۰: ${res.baseSellPrice * 10}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onTrade(res, 10, true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("خرید", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(onClick = { onTrade(res, 10, false) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("فروش", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TechDialog(
    state: GameUiState,
    onUnlock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    KingdomDialogFrame(title = "فناوری‌ها و پیشرفت قلمرو", onDismiss = onDismiss) {
        for (tech in state.techs) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (tech.unlocked) WalnutElevated.copy(alpha = 0.7f) else WalnutElevated,
                border = BorderStroke(1.dp, if (tech.unlocked) HealthyGreen else StoneBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tech.titleFa, style = MaterialTheme.typography.titleSmall, color = if (tech.unlocked) HealthyGreen else BrightGold)
                        Text(tech.descriptionFa, style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (tech.unlocked) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "کشف شده", tint = HealthyGreen)
                    } else {
                        Button(onClick = { onUnlock(tech.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("${tech.goldCost} ط", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestsDialog(
    state: GameUiState,
    onClaim: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    KingdomDialogFrame(title = "مأموریت‌ها و دستاوردها", onDismiss = onDismiss) {
        Text("مأموریت‌های جاری", style = MaterialTheme.typography.titleSmall, color = BrightGold)
        for (q in state.quests) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, if (q.completed) HealthyGreen else StoneBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${q.titleFa} (${q.current}/${q.target})", style = MaterialTheme.typography.titleSmall, color = ParchmentCream)
                        Text(q.descriptionFa, style = MaterialTheme.typography.bodySmall, color = ParchmentMuted)
                        Text("پاداش: ${q.rewardGold} طلا • ${q.rewardStone} سنگ", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                    when {
                        q.claimed -> Icon(Icons.Filled.CheckCircle, contentDescription = "دریافت شده", tint = HealthyGreen)
                        q.completed -> Button(onClick = { onClaim(q.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("دریافت") }
                        else -> Text("${(q.current * 100) / q.target}%", style = MaterialTheme.typography.labelMedium, color = ParchmentMuted)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text("دستاوردها", style = MaterialTheme.typography.titleSmall, color = BrightGold)
        for (a in state.achievements) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                Icon(
                    Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (a.unlocked) BrightGold else StoneBorder,
                )
                Text(
                    a.titleFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (a.unlocked) ParchmentCream else ParchmentMuted,
                )
            }
        }
    }
}

@Composable
fun SaveSlotsDialog(
    summaries: List<SaveSlotSummary>,
    canSaveCurrent: Boolean,
    onSave: (Int) -> Unit,
    onLoad: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val map = summaries.associateBy { it.slotId }
    KingdomDialogFrame(title = "مدیریت اسلات‌های ذخیره", onDismiss = onDismiss) {
        for (slotId in 1..GameConstants.MAX_SAVE_SLOTS) {
            val info = map[slotId]
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, StoneBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (slotId == 1) "اسلات ۱ (ذخیره خودکار)" else "اسلات $slotId",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrightGold,
                        )
                        Text(
                            text = if (info != null) {
                                "${info.title} • طلا ${info.gold} • نسخه ${info.schemaVersion}"
                            } else {
                                "خالی"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (canSaveCurrent) {
                            IconButton(onClick = { onSave(slotId) }, modifier = Modifier.testTag("save_slot_$slotId")) {
                                Icon(Icons.Filled.Save, contentDescription = "ذخیره", tint = BrightGold)
                            }
                        }
                        if (info != null) {
                            Button(onClick = { onLoad(slotId) }, modifier = Modifier.heightIn(min = 48.dp).testTag("load_slot_$slotId")) {
                                Text("بارگذاری", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { onDelete(slotId) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = AlertRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
    onDismiss: () -> Unit,
    storeState: StoreState = StoreState(),
    onApplyCheat: (String) -> Pair<Boolean, String> = { false to "کدهای تقلب قفل است." },
    onOpenStore: () -> Unit = {},
) {
    var cheatInput by remember { mutableStateOf("") }
    var cheatFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    KingdomDialogFrame(title = "تنظیمات گرافیک، صدا و بازی", onDismiss = onDismiss) {
        // Graphics Quality
        Text("کیفیت گرافیکی:", style = MaterialTheme.typography.titleSmall, color = BrightGold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (q in GraphicsQuality.entries) {
                val active = settings.graphicsQuality == q
                Surface(
                    onClick = { onUpdate(settings.copy(graphicsQuality = q)) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) RoyalGold else WalnutElevated,
                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gfx_${q.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            q.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) ObsidianWood else ParchmentCream,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = StoneBorder.copy(alpha = 0.6f))

        // Sound Effects
        SettingToggleRow("جلوه‌های صوتی (SFX)", settings.soundEnabled, Icons.Filled.VolumeUp) {
            onUpdate(settings.copy(soundEnabled = it))
        }
        Text("بلندی صدا: ${(settings.sfxVolume * 100).toInt()}٪", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
        Slider(
            value = settings.sfxVolume,
            enabled = settings.soundEnabled,
            onValueChange = { onUpdate(settings.copy(sfxVolume = it)) },
            valueRange = 0f..1f,
        )

        // Medieval Music
        SettingToggleRow("موسیقی متن قرون‌وسطایی", settings.musicEnabled, Icons.Filled.MusicNote) {
            onUpdate(settings.copy(musicEnabled = it))
        }
        Text("بلندی موسیقی: ${(settings.musicVolume * 100).toInt()}٪", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
        Slider(
            value = settings.musicVolume,
            enabled = settings.musicEnabled,
            onValueChange = { onUpdate(settings.copy(musicVolume = it)) },
            valueRange = 0f..1f,
        )

        HorizontalDivider(color = StoneBorder.copy(alpha = 0.6f))

        // Visual & Gameplay preferences (core world features like fog, wildlife, day/night & fishing are always active!)
        SettingToggleRow("ذرات محیطی و جلوه‌های آب‌و‌دود", settings.showParticles) {
            onUpdate(settings.copy(showParticles = it))
        }
        SettingToggleRow("نمایش شبکه راهنمای ساخت‌وساز", settings.showGridOverlay) { onUpdate(settings.copy(showGridOverlay = it)) }
        SettingToggleRow("اعداد شناور تولید و نبرد", settings.showFloatingNumbers) { onUpdate(settings.copy(showFloatingNumbers = it)) }
        SettingToggleRow("ذخیره خودکار در اسلات ۱", settings.autoSaveEnabled) { onUpdate(settings.copy(autoSaveEnabled = it)) }

        Text("حساسیت حرکت دوربین: ${String.format("%.1f", settings.cameraPanSensitivity)}×", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
        Slider(
            value = settings.cameraPanSensitivity,
            onValueChange = { onUpdate(settings.copy(cameraPanSensitivity = it)) },
            valueRange = 0.5f..2.0f,
        )

        HorizontalDivider(color = StoneBorder.copy(alpha = 0.8f), modifier = Modifier.padding(vertical = 4.dp))

        // Cheat Codes Section (strictly locked until purchased in Store)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (storeState.cheatsUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                contentDescription = if (storeState.cheatsUnlocked) "کدهای تقلب باز" else "کدهای تقلب قفل",
                tint = if (storeState.cheatsUnlocked) HealthyGreen else AlertRed,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = if (storeState.cheatsUnlocked) "کدهای تقلب (فعال)" else "کدهای تقلب (قفل — نیازمند خرید)",
                style = MaterialTheme.typography.titleSmall,
                color = if (storeState.cheatsUnlocked) HealthyGreen else BrightGold,
                fontWeight = FontWeight.Bold,
            )
        }

        if (!storeState.cheatsUnlocked) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CrimsonBanner.copy(alpha = 0.16f),
                border = BorderStroke(1.2.dp, AlertRed.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth().testTag("cheats_locked_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "تا زمانی که بسته «فعال‌سازی کدهای تقلب» از فروشگاه خریداری نشود، هیچ‌کدام از ۸ کد تقلب کار نمی‌کند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentCream,
                    )
                    OutlinedTextField(
                        value = cheatInput,
                        onValueChange = { cheatInput = it },
                        enabled = false,
                        singleLine = true,
                        label = { Text("کد تقلب (قفل است)") },
                        modifier = Modifier.fillMaxWidth().testTag("cheat_code_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { cheatFeedback = onApplyCheat(cheatInput) },
                            enabled = false,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("apply_cheat_button"),
                        ) {
                            Text("اعمال کد")
                        }
                        Button(
                            onClick = onOpenStore,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianWood,
                            ),
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("unlock_cheats_store_button"),
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("باز کردن فروشگاه", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianWood.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, HealthyGreen.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("cheats_unlocked_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = cheatInput,
                            onValueChange = { cheatInput = it },
                            singleLine = true,
                            label = { Text("ورود کد تقلب") },
                            placeholder = { Text("مثلاً GOLD500") },
                            modifier = Modifier.weight(1f).testTag("cheat_code_input"),
                        )
                        Button(
                            onClick = {
                                val res = onApplyCheat(cheatInput)
                                cheatFeedback = res
                                if (res.first) cheatInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HealthyGreen,
                                contentColor = ObsidianWood,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("apply_cheat_button"),
                        ) {
                            Text("اعمال کد", fontWeight = FontWeight.Bold)
                        }
                    }

                    cheatFeedback?.let { (ok, msg) ->
                        Surface(
                            color = if (ok) HealthyGreen.copy(alpha = 0.16f) else AlertRed.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, if (ok) HealthyGreen else AlertRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) HealthyGreen else AlertRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Text(
                        text = "برای انتخاب سریع روی هر کد ضربه بزنید:",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted,
                    )
                    CheatCode.entries.forEach { cheat ->
                        Surface(
                            onClick = { cheatInput = cheat.code },
                            shape = RoundedCornerShape(8.dp),
                            color = WalnutElevated,
                            border = BorderStroke(0.8.dp, StoneBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("cheat_item_${cheat.code.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        cheat.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        cheat.descFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentMuted,
                                    )
                                }
                                Surface(
                                    color = ObsidianWood,
                                    shape = RoundedCornerShape(5.dp),
                                    border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.7f)),
                                ) {
                                    Text(
                                        cheat.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentCream,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AboutGameDialog(onDismiss: () -> Unit) {
    KingdomDialogFrame(title = "درباره پادشاهی", onDismiss = onDismiss) {
        Text(
            text = "«پادشاهی» یک بازی استراتژی هم‌زمان قرون‌وسطایی است که در آن یک سکونتگاه کوچک را به قلعه‌ای استوار و قلمرویی پررونق تبدیل می‌کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = ParchmentCream,
        )
        HorizontalDivider(color = StoneBorder.copy(alpha = 0.6f))
        Text("راه صلح", style = MaterialTheme.typography.titleSmall, color = BrightGold, fontWeight = FontWeight.Bold)
        Text(
            text = "برای علاقه‌مندان به آبادانی، مدیریت زنجیره‌های غذایی، تجارت کاروانی و طراحی قلعه با آرامش خاطر.",
            style = MaterialTheme.typography.bodySmall,
            color = ParchmentMuted,
        )
        Text("راه جنگ", style = MaterialTheme.typography.titleSmall, color = AlertRed, fontWeight = FontWeight.Bold)
        Text(
            text = "برای فرماندهانی که به دنبال نبردهای هم‌زمان، محاصره حصارها، کارزارهای داستانی و کشف سرزمین‌های تازه هستند.",
            style = MaterialTheme.typography.bodySmall,
            color = ParchmentMuted,
        )
        HorizontalDivider(color = StoneBorder.copy(alpha = 0.6f))
        Text(
            text = "بسیاری از شگفتی‌ها، سازه‌ها، زنجیره‌ها و اتفاقات داستانی در جریان بازی کشف می‌شوند.",
            style = MaterialTheme.typography.labelMedium,
            color = HealthyGreen,
        )
    }
}

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    KingdomDialogFrame(title = "راهنمای کنترل بازی", onDismiss = onDismiss) {
        Text("۱. نوار ساخت‌وساز پایین: آیکون قلعه (دیوار، پله دیوار، پل و برج)، چکش (منابع و صنعت)، داس (غذا و ماهیگیری)، خانه (شهر و رفاه)، شمشیر و سپر (سلاح و نظامی) و پرچم (تربیت ارتش).", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
        Text("۲. پله دیوار: پله را کنار دیوارها و برجک‌ها قرار دهید تا تردد و دفاع روی استحکامات سریع‌تر شود.", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
        Text("۳. دفتر پادشاهی: با لمس کتاب «دفتر شاهی» می‌توانید مالیات، جیره غذایی، محبوبیت و عامل مهر/ترس را مدیریت کنید.", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
        Text("۴. کنترل نیروها و دوربین: با کشیدن یک انگشت نقشه را جابه‌جا کنید و از دکمه‌های «انتخاب همه / لغو انتخاب» برای فرماندهی سریع ارتش استفاده نمایید.", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
    }
}

@Composable
fun OutcomeDialog(
    outcome: MatchOutcome,
    state: GameUiState,
    onNewGame: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    val victory = outcome == MatchOutcome.VICTORY
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = WalnutSurface,
            border = BorderStroke(2.dp, if (victory) BrightGold else CrimsonBanner),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val muralRes = if (victory) R.drawable.img_victory_mural_1798453979011 else R.drawable.img_defeat_mural_1798453978966
                val muralPreview = if (LocalInspectionMode.current) painterResource(muralRes) else null
                AsyncImage(
                    model = muralRes,
                    contentDescription = if (victory) "پیروزی" else "سقوط قلعه",
                    placeholder = muralPreview,
                    error = muralPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .heightIn(max = 155.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Text(
                    text = if (victory) "پیروزی بزرگ!" else "سقوط قلعه...",
                    style = MaterialTheme.typography.displaySmall,
                    color = if (victory) BrightGold else AlertRed,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (victory) "دژ تاریک دشمن فتح شد و صلح به دره بازگشت." else "دژ اصلی شما تخریب شد. دوباره برخیزید و استراتژی بهتری بسازید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentCream,
                )
                Text(
                    text = "روزها: ${state.stats.dayNumber} • ساختمان‌ها: ${state.stats.buildingsConstructed} • دشمنان: ${state.stats.enemiesDefeated} • ماهی صیدشده: ${state.stats.fishCaught}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ParchmentMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onNewGame, modifier = Modifier.heightIn(min = 48.dp)) { Text("بازی جدید") }
                    OutlinedButton(onClick = onReturnMenu, modifier = Modifier.heightIn(min = 48.dp)) { Text("منوی اصلی") }
                }
            }
        }
    }
}

@Composable
private fun WarehouseStatTile(
    label: String,
    value: Int,
    accent: Color = BrightGold,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = WalnutElevated,
        border = BorderStroke(1.dp, StoneBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted, maxLines = 1)
            Text(
                "$value",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StockpileDialog(
    state: GameUiState,
    onDismiss: () -> Unit,
) {
    val r = state.resources
    KingdomDialogFrame(title = "انبار منابع و مواد اولیه", onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ObsidianWood,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("مجموع مواد خام ذخیره‌شده", style = MaterialTheme.typography.labelLarge, color = ParchmentCream)
                Text(
                    "${r.totalRawMaterials} / ${state.storageCap}",
                    style = MaterialTheme.typography.titleSmall,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WarehouseStatTile("چوب", r.wood, Color(0xFFD7A86E), Modifier.weight(1f))
            WarehouseStatTile("سنگ", r.stone, Color(0xFFBFC5CC), Modifier.weight(1f))
            WarehouseStatTile("آهن", r.iron, Color(0xFF9EB4CC), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WarehouseStatTile("قیر", r.pitch, Color(0xFF8C7D72), Modifier.weight(1f))
            WarehouseStatTile("چرم", r.leather, Color(0xFFCE925A), Modifier.weight(1f))
            WarehouseStatTile("گندم", r.wheat, Color(0xFFE6C35C), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WarehouseStatTile("آرد", r.flour, ParchmentCream, Modifier.weight(1f))
            WarehouseStatTile("رازک", r.hops, HealthyGreen, Modifier.weight(1f))
            WarehouseStatTile("نوشیدنی", r.ale, BronzeHighlight, Modifier.weight(1f))
        }
    }
}

@Composable
fun GranaryDialog(
    state: GameUiState,
    onChangeRation: (RationLevel) -> Unit,
    onDismiss: () -> Unit,
) {
    val r = state.resources
    val stats = state.stats
    val popColor = if (stats.happiness >= 55) HealthyGreen else AlertRed
    KingdomDialogFrame(title = "انبار آذوقه و جیره‌بندی", onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ObsidianWood,
            border = BorderStroke(1.dp, popColor.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("رضایت مردم", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    Text(
                        "${stats.happiness}٪",
                        style = MaterialTheme.typography.titleLarge,
                        color = popColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("مجموع آذوقه", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    Text(
                        "${r.totalFood} واحد",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WarehouseStatTile("نان", r.bread, Color(0xFFE6BE6A), Modifier.weight(1f))
            WarehouseStatTile("ماهی", r.fish, ManaBlue, Modifier.weight(1f))
            WarehouseStatTile("گوشت", r.meat, AlertRed, Modifier.weight(1f))
            WarehouseStatTile("پنیر", r.cheese, Color(0xFFF0C64D), Modifier.weight(1f))
            WarehouseStatTile("سیب", r.apple, HealthyGreen, Modifier.weight(1f))
        }
        Text(
            "میزان جیره غذایی:",
            style = MaterialTheme.typography.titleSmall,
            color = BrightGold,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (ration in RationLevel.entries) {
                val active = stats.rationLevel == ration
                Surface(
                    onClick = { onChangeRation(ration) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) LedgerGreen else WalnutElevated,
                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("granary_ration_${ration.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            ration.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else ParchmentCream,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${if (ration.happinessDelta >= 0) "+" else ""}${ration.happinessDelta} رضایت",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) BrightGold else ParchmentMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArmouryDialog(
    state: GameUiState,
    onDismiss: () -> Unit,
) {
    val r = state.resources
    KingdomDialogFrame(title = "انبار اسلحه و زره", onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ObsidianWood,
            border = BorderStroke(1.dp, BronzeHighlight),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("مجموع سلاح و تجهیزات", style = MaterialTheme.typography.labelLarge, color = ParchmentCream)
                Text(
                    "${r.totalWeapons} قبضه",
                    style = MaterialTheme.typography.titleSmall,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WarehouseStatTile("نیزه", r.spears, ParchmentCream, Modifier.weight(1f))
            WarehouseStatTile("کمان", r.bows, Color(0xFFD7A86E), Modifier.weight(1f))
            WarehouseStatTile("زوبین", r.crossbows, Color(0xFFE0B878), Modifier.weight(1f))
            WarehouseStatTile("گرز", r.maces, Color(0xFFBFC5CC), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WarehouseStatTile("نیزه‌بلند", r.pikes, ParchmentCream, Modifier.weight(1f))
            WarehouseStatTile("شمشیر", r.swords, Color(0xFFD6E0EA), Modifier.weight(1f))
            WarehouseStatTile("زره فولادی", r.armor, Color(0xFF9EB4CC), Modifier.weight(1f))
        }
        Text(
            "تولیدات آهنگری، زره‌سازی، کمان‌سازی و نیزه‌سازی به‌صورت خودکار در انبار اسلحه ذخیره می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = ParchmentMuted,
        )
    }
}

@Composable
fun KeepDialog(
    state: GameUiState,
    onChangeTax: (TaxLevel) -> Unit,
    onUpgradeBranch: (KeepUpgradeBranch) -> Unit,
    onDismiss: () -> Unit,
) {
    val stats = state.stats
    val r = state.resources
    val keep = state.selectedBuilding?.takeIf { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
        ?: state.buildings.firstOrNull { it.faction == Faction.PLAYER && BuildingCatalog.isKeep(it.type) }
    val popColor = if (stats.happiness >= 55) HealthyGreen else AlertRed
    val fearText = when {
        stats.fearFactor > 0 -> "ترس +${stats.fearFactor}"
        stats.fearFactor < 0 -> "مهر ${stats.fearFactor}"
        else -> "متعادل (۰)"
    }
    val keepTitle = keep?.type?.titleFa ?: "دژ اصلی"
    KingdomDialogFrame(title = "$keepTitle — ارتقا و مالیات", onDismiss = onDismiss) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WarehouseStatTile("طلا", state.resources.gold, BrightGold, Modifier.weight(1f))
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, popColor.copy(alpha = 0.8f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("رضایت مردم", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted, maxLines = 1)
                    Text("${stats.happiness}٪", style = MaterialTheme.typography.titleMedium, color = popColor, fontWeight = FontWeight.Bold)
                }
            }
            WarehouseStatTile("افتخار", stats.honour, ParchmentCream, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, StoneBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("مهر / ترس", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    Text(
                        fearText,
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            stats.fearFactor > 0 -> AlertRed
                            stats.fearFactor < 0 -> HealthyGreen
                            else -> ParchmentCream
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, StoneBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("جمعیت", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    Text(
                        "${stats.population} / ${stats.maxPopulation}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Text(
            "تنظیم نرخ مالیات:",
            style = MaterialTheme.typography.titleSmall,
            color = BrightGold,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (level in TaxLevel.entries) {
                val active = stats.taxLevel == level
                Surface(
                    onClick = { onChangeTax(level) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) RoyalGold else WalnutElevated,
                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("keep_tax_${level.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            level.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianWood else ParchmentCream,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${if (level.goldPerPop >= 0) "+" else ""}${level.goldPerPop}ط / ${if (level.happinessDelta >= 0) "+" else ""}${level.happinessDelta}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianWood else ParchmentMuted,
                        )
                    }
                }
            }
        }
        if (keep != null) {
            HorizontalDivider(color = StoneBorder.copy(alpha = 0.7f), modifier = Modifier.padding(vertical = 4.dp))
            Text(
                "گزینه‌های ارتقای $keepTitle:",
                style = MaterialTheme.typography.titleSmall,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
            )
            for (branch in KeepUpgradeBranch.entries) {
                val curLevel = when (branch) {
                    KeepUpgradeBranch.FORTIFICATION -> keep.fortUpgradeLevel
                    KeepUpgradeBranch.TREASURY -> keep.treasuryUpgradeLevel
                    KeepUpgradeBranch.GRAND_HALL -> keep.hallUpgradeLevel
                }
                val maxed = curLevel >= 3
                val affordable = r.gold >= branch.goldCost && r.stone >= branch.stoneCost && r.wood >= branch.woodCost
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WalnutElevated,
                    border = BorderStroke(1.dp, if (maxed) HealthyGreen else if (affordable) RoyalGold else StoneBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${branch.titleFa} (سطح $curLevel/3)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (maxed) HealthyGreen else BrightGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(branch.descFa, style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
                            if (!maxed) {
                                Text(
                                    "هزینه: ${branch.goldCost} طلا • ${branch.stoneCost} سنگ • ${branch.woodCost} چوب",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (affordable) ParchmentMuted else AlertRed,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (maxed) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "تکمیل‌شده", tint = HealthyGreen)
                        } else {
                            Button(
                                onClick = { onUpgradeBranch(branch) },
                                enabled = affordable,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("keep_upgrade_${branch.name.lowercase()}"),
                            ) {
                                Text("ارتقا", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdvisorDialog(
    state: GameUiState,
    onDismiss: () -> Unit,
) {
    val r = state.resources
    val stats = state.stats
    val playerBuildings = state.buildings.filter { it.faction == Faction.PLAYER }
    val hasStockpile = playerBuildings.any { it.type == BuildingType.STOCKPILE && it.isComplete }
    val hasGranary = playerBuildings.any { it.type == BuildingType.GRANARY && it.isComplete }
    val hasArmoury = playerBuildings.any { it.type == BuildingType.ARMOURY && it.isComplete }
    val unstaffedCount = playerBuildings.count {
        it.isComplete && BuildingCatalog.of(it.type).workersRequired > 0 && it.assignedWorkerId == null
    }

    val tips = mutableListOf<Pair<String, String>>()
    if (!hasStockpile) {
        tips.add("گام اول: انبار منابع بسازید" to "برای ذخیره چوب، سنگ، آهن و قیر ابتدا «انبار منابع» (۲۰ چوب) را از بخش صنعت بسازید.")
    } else if (!hasGranary) {
        tips.add("گام دوم: انبار آذوقه بسازید" to "برای ذخیره نان، ماهی، گوشت، پنیر و سیب «انبار غله» (۵۵ طلا، ۲۲ چوب، ۱۲ سنگ) را بسازید.")
    }
    if (unstaffedCount > 0) {
        tips.add("کمبود کارگر ($unstaffedCount ساختمان)" to "برخی کارگاه‌ها کارگر ندارند (علامت ! قرمز). خانه رعیت بیشتری بسازید تا جمعیت و کارگر آزاد افزایش یابد.")
    }
    if (r.wood < 30) {
        tips.add("کمبود چوب (${r.wood})" to "کلبه چوب‌بر را نزدیک جنگل بسازید تا کارگر پس از قطع درخت، چوب را به انبار منابع حمل کند.")
    }
    if (r.stone < 45) {
        tips.add("کمبود سنگ (${r.stone})" to "برای ساخت قلعه و دیوار سنگی به سنگ نیاز دارید. معدن سنگ بسازید تا «ارابه گاو سنگ» سنگ‌ها را به انبار بیاورد.")
    }
    if (r.gold < 120) {
        tips.add("کمبود طلا (${r.gold})" to "برای جمع‌آوری طلا، روی دژ اصلی ضربه بزنید و مالیات را تنظیم کنید یا بازار بسازید تا کاروان‌ها تجارت کنند.")
    }
    if (!hasArmoury) {
        tips.add("تجهیز ارتش" to "برای تولید شمشیر، نیزه، کمان و زره، ابتدا «انبار اسلحه» را از بخش نظامی بسازید.")
    }
    if (stats.happiness < 55) {
        tips.add("افت رضایت مردم (${stats.happiness}٪)" to "مالیات را کاهش دهید یا جیره غذایی را در انبار غله افزایش دهید تا مردم از شهر نروند.")
    }
    if (state.selectedMode != GameMode.SANDBOX && state.nextWaveSecondsLeft <= 35) {
        tips.add("هشدار حمله نزدیک (${state.nextWaveSecondsLeft}ث)" to "سربازان پیاده را از طریق پله چوبی یا سنگی روی دیوار و برجک‌ها بفرستید تا برد تیر و زره بیشتری بگیرند!")
    }
    tips.add("ماهیگیری و صعود از دیوار" to "اسکله ماهیگیری را کنار دریاچه بسازید. برای قرار دادن کماندار روی دیوار، حتماً یک «پله دیوار» یا «پله چوبی» کنار دیوار بگذارید.")

    val keyCosts = listOf(
        BuildingType.WOODCUTTER,
        BuildingType.QUARRY,
        BuildingType.HOUSE,
        BuildingType.STOCKPILE,
        BuildingType.GRANARY,
        BuildingType.WOOD_WALL,
        BuildingType.WOOD_STAIRS,
        BuildingType.STONE_KEEP,
        BuildingType.ROYAL_FORTRESS,
    )

    KingdomDialogFrame(title = "مشاور و راهنمای هوشمند پادشاهی", onDismiss = onDismiss) {
        for ((title, body) in tips) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WalnutElevated,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = BrightGold, fontWeight = FontWeight.Bold)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
                }
            }
        }
        HorizontalDivider(color = StoneBorder.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))
        Text("منابع مورد نیاز برای ساخت‌وسازهای کلیدی:", style = MaterialTheme.typography.titleSmall, color = BrightGold, fontWeight = FontWeight.Bold)
        for (bt in keyCosts) {
            val s = BuildingCatalog.of(bt)
            val parts = buildList {
                if (s.goldCost > 0) add("${s.goldCost} طلا")
                if (s.woodCost > 0) add("${s.woodCost} چوب")
                if (s.stoneCost > 0) add("${s.stoneCost} سنگ")
                if (s.ironCost > 0) add("${s.ironCost} آهن")
            }.joinToString(" • ").ifEmpty { "رایگان" }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(bt.titleFa, style = MaterialTheme.typography.bodySmall, color = ParchmentCream, fontWeight = FontWeight.SemiBold)
                Text(parts, style = MaterialTheme.typography.labelSmall, color = if (s.canAfford(r)) HealthyGreen else ParchmentMuted)
            }
        }
    }
}


