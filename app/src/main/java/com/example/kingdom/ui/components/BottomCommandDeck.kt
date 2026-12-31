package com.example.kingdom.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kingdom.buildings.BuildingCatalog
import com.example.kingdom.core.BuildingCategory
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.FogState
import com.example.kingdom.core.FormationType
import com.example.kingdom.core.GameConstants
import com.example.kingdom.core.TacticalOrderMode
import com.example.kingdom.core.TerrainType
import com.example.kingdom.core.UnitType
import com.example.kingdom.military.UnitCatalog
import com.example.kingdom.ui.ActivePanel
import com.example.kingdom.ui.GameUiState
import com.example.kingdom.ui.graphics.PixelArtAtlas
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeFrame
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.LedgerGreen
import com.example.ui.theme.LedgerLeather
import com.example.ui.theme.LedgerPaper
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentSlotBg
import com.example.ui.theme.ParchmentTray
import com.example.ui.theme.ParchmentTrayDark
import com.example.ui.theme.ParchmentTrayMid
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutSurface

/**
 * Slim, high-clarity Stronghold 2 bottom dock (only ~104dp tall so the map stays huge!):
 * - Compact Royal Ledger Book card
 * - Aged-parchment thumbnail tray (FilterQuality.None pixel-art sprites + subtle cost strip)
 * - Icon-only medieval category tabs (Castle / Hammer / Sickle / House / Sword&Shield / Banner)
 *   + Select All / Deselect All + Market / Tech / Quests / Home
 * - Compact framed 72×72 minimap
 */
@Composable
fun StrongholdBottomDock(
    state: GameUiState,
    atlas: PixelArtAtlas,
    fogEnabled: Boolean,
    onOpenCategory: (BuildingCategory) -> Unit,
    onOpenPanel: (ActivePanel) -> Unit,
    onPickBuilding: (BuildingType) -> Unit,
    onRecruitUnit: (UnitType) -> Unit,
    onSelectAllArmy: () -> Unit,
    onDeselectAllArmy: () -> Unit,
    onCenterKeep: () -> Unit,
    onCancelBuild: () -> Unit,
    onToggleMoveMode: () -> Unit,
    onToggleRotateBar: () -> Unit = {},
    onToggleDemolishMode: () -> Unit,
    onTapMinimap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        RoyalLedgerBookCard(
            state = state,
            onClick = { onOpenPanel(ActivePanel.LEDGER) },
        )

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(9.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, BronzeFrame),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(ParchmentTray, ParchmentTrayMid, ParchmentTrayDark)))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Compact parchment sprite thumbnail strip
                val showingArmy = state.activePanel == ActivePanel.ARMY
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.pendingBuildType != null) {
                        Surface(
                            onClick = onCancelBuild,
                            shape = RoundedCornerShape(6.dp),
                            color = CrimsonBanner,
                            border = BorderStroke(1.2.dp, BrightGold),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("cancel_build_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "لغو ساخت", tint = ParchmentCream, modifier = Modifier.size(16.dp))
                                Text("لغو", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = ParchmentCream, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (showingArmy) {
                        for (type in UnitCatalog.recruitableOrder) {
                            val spec = UnitCatalog.of(type)
                            val hasTrainer = spec.trainedAt?.let { req ->
                                state.buildings.any { it.faction == Faction.PLAYER && it.type == req && it.isComplete }
                            } ?: true
                            val affordable = spec.canAfford(state.resources, state.stats.honour) && hasTrainer
                            CompactSpriteSlot(
                                title = type.titleFa,
                                bottomLabel = if (!hasTrainer) spec.trainedAt?.titleFa ?: "" else buildCostString(spec.goldCost, spec.woodCost, 0, spec.ironCost, spec.honourCost),
                                sprite = atlas.getUnit(type, Faction.PLAYER, false),
                                enabled = affordable,
                                selected = false,
                                accent = if (affordable) CrimsonBanner else BronzeFrame.copy(alpha = 0.45f),
                                tag = "recruit_${type.name.lowercase()}",
                                onClick = { onRecruitUnit(type) },
                            )
                        }
                    } else {
                        val hasStockpile = state.buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.STOCKPILE }
                        val hasGranary = state.buildings.any { it.faction == Faction.PLAYER && it.type == BuildingType.GRANARY }
                        for (type in BuildingCatalog.byCategory(state.selectedBuildCategory)) {
                            val spec = BuildingCatalog.of(type)
                            val unlockedByOrder = when {
                                !hasStockpile -> type == BuildingType.STOCKPILE
                                !hasGranary -> type == BuildingType.STOCKPILE || type == BuildingType.GRANARY
                                else -> true
                            }
                            val affordable = spec.canAfford(state.resources) && unlockedByOrder
                            val pending = state.pendingBuildType == type
                            CompactSpriteSlot(
                                title = type.titleFa,
                                bottomLabel = type.titleFa,
                                sprite = atlas.getBuilding(type, Faction.PLAYER),
                                enabled = affordable,
                                selected = pending,
                                accent = when {
                                    pending -> BrightGold
                                    affordable -> BronzeFrame
                                    else -> BronzeFrame.copy(alpha = 0.4f)
                                },
                                tag = "build_item_${type.name.lowercase()}",
                                onClick = { onPickBuilding(type) },
                            )
                        }
                    }
                }

                // Slim icon-only category & tool bar (48dp touch targets!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianWood.copy(alpha = 0.90f), RoundedCornerShape(6.dp))
                        .border(1.dp, BronzeHighlight.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isBuilding = state.activePanel != ActivePanel.ARMY

                    // Castle (walls, stairs, gates, bridges, towers)
                    IconTabButton(
                        desc = "قلعه و دفاع",
                        selected = isBuilding && state.selectedBuildCategory == BuildingCategory.DEFENSE,
                        tag = "tab_defense_button",
                        onClick = { onOpenCategory(BuildingCategory.DEFENSE) },
                    ) { tint -> CastleTabIcon(tint, Modifier.size(22.dp)) }

                    // Hammer (resources & industry)
                    IconTabButton(
                        desc = "منابع و صنعت",
                        selected = isBuilding && state.selectedBuildCategory == BuildingCategory.INDUSTRY,
                        tag = "tab_industry_button",
                        onClick = { onOpenCategory(BuildingCategory.INDUSTRY) },
                    ) { tint -> HammerTabIcon(tint, Modifier.size(22.dp)) }

                    // Sickle (food & fishing)
                    IconTabButton(
                        desc = "غذا و ماهیگیری",
                        selected = isBuilding && state.selectedBuildCategory == BuildingCategory.FOOD,
                        tag = "tab_food_button",
                        onClick = { onOpenCategory(BuildingCategory.FOOD) },
                    ) { tint -> SickleTabIcon(tint, Modifier.size(22.dp)) }

                    // House (houses, church, town)
                    IconTabButton(
                        desc = "شهر و خانه‌ها",
                        selected = isBuilding && state.selectedBuildCategory == BuildingCategory.TOWN,
                        tag = "tab_town_button",
                        onClick = { onOpenCategory(BuildingCategory.TOWN) },
                    ) { tint -> HouseTabIcon(tint, Modifier.size(22.dp)) }

                    // Sword & Shield (weaponry & military buildings)
                    IconTabButton(
                        desc = "سلاح و نظامی",
                        selected = isBuilding && state.selectedBuildCategory == BuildingCategory.MILITARY,
                        tag = "tab_military_button",
                        onClick = { onOpenCategory(BuildingCategory.MILITARY) },
                    ) { tint -> SwordShieldTabIcon(tint, Modifier.size(22.dp)) }

                    // Banner (army recruitment)
                    IconTabButton(
                        desc = "آموزش ارتش",
                        selected = state.activePanel == ActivePanel.ARMY,
                        tag = "dock_army_button",
                        onClick = { onOpenPanel(ActivePanel.ARMY) },
                    ) { tint -> BannerTabIcon(tint, Modifier.size(22.dp)) }

                    DockDivider()

                    // Select All / Deselect All icon toggle
                    if (state.selectedUnitIds.isEmpty()) {
                        IconTabButton(
                            desc = "انتخاب همه سربازها",
                            selected = false,
                            tag = "dock_select_all_button",
                            onClick = onSelectAllArmy,
                        ) { tint -> Icon(Icons.Filled.SelectAll, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
                    } else {
                        Surface(
                            onClick = onDeselectAllArmy,
                            shape = RoundedCornerShape(6.dp),
                            color = CrimsonBanner,
                            border = BorderStroke(1.dp, BrightGold),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dock_deselect_all_button")
                                .semantics { contentDescription = "لغو انتخاب سربازها" },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Deselect, contentDescription = null, tint = ParchmentCream, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    DockDivider()

                    // Move Building, Rotate 360° Camera & Demolish Building tool icons
                    val moveActive = state.isMoveMode || state.movingBuildingId != null
                    IconTabButton(
                        desc = "جابه‌جایی ساختمان",
                        selected = moveActive,
                        tag = "dock_move_building_button",
                        onClick = onToggleMoveMode,
                    ) { tint -> Icon(Icons.Filled.OpenWith, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }

                    val rotateActive = state.isRotateBarOpen || state.camera.rotationDeg != 0f
                    IconTabButton(
                        desc = "چرخش ۳۶۰ درجه دوربین",
                        selected = rotateActive,
                        tag = "dock_rotate_camera_button",
                        onClick = onToggleRotateBar,
                    ) { tint -> Icon(Icons.Filled.RotateRight, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }

                    if (state.isDemolishMode) {
                        Surface(
                            onClick = onToggleDemolishMode,
                            shape = RoundedCornerShape(6.dp),
                            color = CrimsonBanner,
                            border = BorderStroke(1.dp, BrightGold),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dock_demolish_button")
                                .semantics { contentDescription = "لغو حذف ساختمان" },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ParchmentCream, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        IconTabButton(
                            desc = "حذف ساختمان",
                            selected = false,
                            tag = "dock_demolish_button",
                            onClick = onToggleDemolishMode,
                        ) { tint -> Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }
                    }

                    DockDivider()

                    IconTabButton("بازار", state.activePanel == ActivePanel.MARKET, "dock_market_button", { onOpenPanel(ActivePanel.MARKET) }) { tint ->
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    IconTabButton("فناوری", state.activePanel == ActivePanel.TECH, "dock_tech_button", { onOpenPanel(ActivePanel.TECH) }) { tint ->
                        Icon(Icons.Filled.Science, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    IconTabButton("مأموریت", state.activePanel == ActivePanel.QUESTS, "dock_quests_button", { onOpenPanel(ActivePanel.QUESTS) }) { tint ->
                        Icon(Icons.Filled.Assignment, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    IconTabButton("مرکز دژ", false, "dock_home_button", onCenterKeep) { tint ->
                        Icon(Icons.Filled.Home, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        MinimapPanel(
            state = state,
            fogEnabled = fogEnabled,
            onTapTile = onTapMinimap,
        )
    }
}

@Composable
private fun CompactSpriteSlot(
    title: String,
    bottomLabel: String,
    sprite: androidx.compose.ui.graphics.ImageBitmap,
    enabled: Boolean,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) Color(0xFFFFF0C2) else Color(0xFFEEE0BF),
        border = BorderStroke(if (selected) 2.dp else 1.dp, accent),
        modifier = Modifier
            .width(72.dp)
            .height(56.dp)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ParchmentSlotBg),
            ) {
                Image(
                    bitmap = sprite,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .size(32.dp)
                        .alpha(if (enabled) 1f else 0.42f),
                )
            }
            Text(
                text = bottomLabel.ifBlank { title },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                color = if (enabled) ParchmentInk else CrimsonBanner,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IconTabButton(
    desc: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    iconContent: @Composable (Color) -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) RoyalGold else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, BrightGold) else null,
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .semantics { contentDescription = desc },
    ) {
        Box(contentAlignment = Alignment.Center) {
            iconContent(if (selected) ObsidianWood else BrightGold)
        }
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(StoneBorder.copy(alpha = 0.75f)),
    )
}

@Composable
fun RoyalLedgerBookCard(
    state: GameUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = state.stats
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = LedgerLeather,
        border = BorderStroke(1.6.dp, BronzeHighlight),
        tonalElevation = 8.dp,
        modifier = modifier
            .width(86.dp)
            .height(106.dp)
            .testTag("royal_ledger_book_button"),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            shape = RoundedCornerShape(5.dp),
            color = LedgerPaper,
            border = BorderStroke(1.dp, BronzeFrame),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Filled.MenuBook, contentDescription = "دفتر پادشاهی", tint = LedgerLeather, modifier = Modifier.size(12.dp))
                    Text("دفتر شاهی", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = LedgerLeather, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${stats.happiness}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 20.sp),
                    color = if (stats.happiness >= 55) LedgerGreen else CrimsonBanner,
                    fontWeight = FontWeight.Bold,
                )
                HorizontalDivider(color = BronzeFrame.copy(alpha = 0.5f))
                LedgerLine("طلا", "${state.resources.gold}", Color(0xFF7D5300))
                LedgerLine("جمع", "${stats.population}/${stats.maxPopulation}", ParchmentInk)
                LedgerLine("افت", "${stats.honour}", LedgerLeather)
            }
        }
    }
}

@Composable
private fun LedgerLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = ParchmentInk.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BuildingInfoCard(
    state: GameUiState,
    atlas: PixelArtAtlas,
    onUpgrade: () -> Unit,
    onMove: () -> Unit,
    onDemolish: () -> Unit,
    onToggleGate: (Int) -> Unit = {},
    onRepair: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val b = state.selectedBuilding ?: return
    val spec = BuildingCatalog.of(b.type)
    val sprite = atlas.getBuilding(b.type, b.faction)

    Surface(
        modifier = modifier.widthIn(min = 250.dp, max = 330.dp),
        color = WalnutSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, RoyalGold),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = sprite,
                        contentDescription = b.type.titleFa,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1A140F))
                            .border(1.dp, StoneBorder, RoundedCornerShape(8.dp)),
                    )
                    Column {
                        Text("${b.type.titleFa} (سطح ${b.level})", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Text(
                            text = if (b.faction == Faction.PLAYER) "متعلق به شما" else if (b.faction == Faction.ENEMY) "دژ دشمن" else "شهر بی‌طرف",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMuted,
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن اطلاعات", tint = ParchmentCream)
                }
            }
            LinearProgressIndicator(
                progress = { (b.hp.toFloat() / b.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = if (b.faction == Faction.PLAYER) HealthyGreen else AlertRed,
                trackColor = Color(0xFF1A140F),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Text(spec.summaryFa, style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
            Text(spec.productionNoteFa, style = MaterialTheme.typography.labelSmall, color = HealthyGreen)
            if (b.faction == Faction.PLAYER && spec.workersRequired > 0) {
                val hasWorker = b.assignedWorkerId != null
                Text(
                    text = if (hasWorker) "وضعیت کارگر: اعزام‌شده و مشغول به کار" else "⚠ بدون کارگر — تولید متوقف است",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasWorker) HealthyGreen else AlertRed,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (spec.fearDelta != 0 || spec.honourBonus != 0 || spec.needsWaterAdjacent) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (spec.fearDelta != 0) {
                        val isFear = spec.fearDelta > 0
                        Text(
                            text = if (isFear) "ترس +${spec.fearDelta}" else "مهر ${spec.fearDelta}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFear) AlertRed else HealthyGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (spec.honourBonus != 0) {
                        Text(
                            text = "افتخار +${spec.honourBonus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (spec.needsWaterAdjacent) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = "نیاز به آب", tint = Color(0xFF5FB7F0), modifier = Modifier.size(13.dp))
                            Text("کنار آب", style = MaterialTheme.typography.labelSmall, color = Color(0xFF5FB7F0))
                        }
                    }
                }
            }

            if (b.faction == Faction.PLAYER && b.isComplete) {
                if (BuildingCatalog.isGate(b.type)) {
                    Button(
                        onClick = { onToggleGate(b.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (b.isOpen) CrimsonBanner else HealthyGreen,
                            contentColor = if (b.isOpen) ParchmentCream else ObsidianWood,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("toggle_gate_button"),
                    ) {
                        Icon(
                            imageVector = if (b.isOpen) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = if (b.isOpen) "بستن دروازه" else "باز کردن دروازه",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (b.isOpen) "بستن دروازه (باز است)" else "باز کردن دروازه (بسته است)",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (b.hp < b.maxHp) {
                    val (rg, rw, rs) = com.example.kingdom.ui.GameViewModel.repairCostFor(b)
                    val costParts = buildList {
                        add("$rg طلا")
                        if (rw > 0) add("$rw چوب")
                        if (rs > 0) add("$rs سنگ")
                    }.joinToString(" / ")
                    Button(
                        onClick = onRepair,
                        colors = ButtonDefaults.buttonColors(containerColor = HealthyGreen, contentColor = ObsidianWood),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("repair_building_button"),
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = "تعمیر ساختمان", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تعمیر ($costParts)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (spec.canUpgrade && b.level < spec.maxLevel) {
                        val ug = BuildingCatalog.upgradeCostGold(b.type, b.level)
                        val us = BuildingCatalog.upgradeCostStone(b.type, b.level)
                        Button(
                            onClick = onUpgrade,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upgrade_building_button"),
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "ارتقا", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ارتقا ($ug/$us)", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    if (b.type != BuildingType.KEEP) {
                        OutlinedButton(
                            onClick = onMove,
                            border = BorderStroke(1.dp, BrightGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightGold),
                            modifier = Modifier.testTag("move_building_button"),
                        ) {
                            Icon(Icons.Filled.OpenWith, contentDescription = "جابه‌جایی", modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = onDemolish,
                            border = BorderStroke(1.dp, AlertRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                            modifier = Modifier.testTag("demolish_building_button"),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "تخریب", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TacticalCommandBar(
    selectedCount: Int,
    selectedFormation: FormationType,
    commandMode: TacticalOrderMode,
    onAttack: () -> Unit,
    onRetreat: () -> Unit,
    onPatrol: () -> Unit,
    onSelectFormation: (FormationType) -> Unit,
    onDeselect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = 580.dp)
            .testTag("tactical_command_bar"),
        shape = RoundedCornerShape(10.dp),
        color = WalnutSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.25.dp, BrightGold.copy(alpha = 0.9f)),
        tonalElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Compact selected unit counter badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = RoyalGold.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = "$selectedCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }

            // Primary troop order pills (compact 32.dp visual height inside 48.dp touch target)
            CompactOrderPill(
                label = "حمله",
                icon = Icons.Filled.GpsFixed,
                containerColor = if (commandMode == TacticalOrderMode.ATTACK) BrightGold else CrimsonBanner,
                contentColor = if (commandMode == TacticalOrderMode.ATTACK) ObsidianWood else ParchmentCream,
                borderColor = if (commandMode == TacticalOrderMode.ATTACK) ParchmentCream else BrightGold.copy(alpha = 0.55f),
                testTag = "tactical_attack_button",
                onClick = onAttack,
            )
            CompactOrderPill(
                label = "عقب‌نشینی",
                icon = Icons.Filled.Shield,
                containerColor = Color(0xFF3A5F80),
                contentColor = ParchmentCream,
                borderColor = Color(0xFF7CA7CC).copy(alpha = 0.6f),
                testTag = "tactical_retreat_button",
                onClick = onRetreat,
            )
            CompactOrderPill(
                label = "گشت‌زنی",
                icon = Icons.Filled.Route,
                containerColor = if (commandMode == TacticalOrderMode.PATROL) BrightGold else Color(0xFF3E6134),
                contentColor = if (commandMode == TacticalOrderMode.PATROL) ObsidianWood else ParchmentCream,
                borderColor = if (commandMode == TacticalOrderMode.PATROL) ParchmentCream else Color(0xFF78B064).copy(alpha = 0.6f),
                testTag = "tactical_patrol_button",
                onClick = onPatrol,
            )

            // Subtle gold divider between orders and formations
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(BrightGold.copy(alpha = 0.35f)),
            )

            for (fmt in FormationType.entries) {
                val active = fmt == selectedFormation
                Surface(
                    onClick = { onSelectFormation(fmt) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (active) RoyalGold else ObsidianWood.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(32.dp)
                        .testTag("formation_${fmt.name.lowercase()}"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 7.dp),
                    ) {
                        Text(
                            text = fmt.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianWood else ParchmentCream,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Compact deselect button
            Surface(
                onClick = onDeselect,
                shape = RoundedCornerShape(6.dp),
                color = ObsidianWood.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.85f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .testTag("tactical_deselect_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "لغو انتخاب",
                        tint = AlertRed,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactOrderPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CameraRotateBar(
    rotationDeg: Float,
    onSetRotation: (Float) -> Unit,
    onRotateBy: (Float) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val angleInt = ((rotationDeg % 360f + 360f) % 360f).toInt()
    Surface(
        modifier = modifier
            .widthIn(min = 270.dp, max = 440.dp)
            .testTag("camera_rotate_bar"),
        shape = RoundedCornerShape(12.dp),
        color = WalnutSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, BrightGold),
        tonalElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.RotateRight, contentDescription = "زاویه دید", tint = BrightGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "چرخش دید: $angleInt°",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onRotateBy(-90f) },
                    modifier = Modifier.testTag("rotate_left_90_button"),
                ) {
                    Icon(Icons.Filled.RotateLeft, contentDescription = "چرخش ۹۰ درجه چپ", tint = ParchmentCream)
                }
                IconButton(
                    onClick = { onRotateBy(90f) },
                    modifier = Modifier.testTag("rotate_right_90_button"),
                ) {
                    Icon(Icons.Filled.RotateRight, contentDescription = "چرخش ۹۰ درجه راست", tint = ParchmentCream)
                }
                OutlinedButton(
                    onClick = onReset,
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightGold),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("rotate_reset_button"),
                ) {
                    Text("۰°", fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("rotate_close_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن چرخش", tint = ParchmentMuted)
                }
            }
            Slider(
                value = rotationDeg.coerceIn(0f, 360f),
                onValueChange = onSetRotation,
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = BrightGold,
                    activeTrackColor = RoyalGold,
                    inactiveTrackColor = ObsidianWood,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rotate_slider"),
            )
        }
    }
}

@Composable
fun MinimapPanel(
    state: GameUiState,
    fogEnabled: Boolean,
    onTapTile: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(106.dp)
            .testTag("minimap_panel"),
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFF14110E),
        border = BorderStroke(1.8.dp, BronzeHighlight),
        tonalElevation = 8.dp,
    ) {
        Canvas(
            modifier = Modifier
                .size(106.dp)
                .padding(3.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val gx = ((offset.x / size.width) * GameConstants.MAP_SIZE).toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                        val gy = ((offset.y / size.height) * GameConstants.MAP_SIZE).toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                        onTapTile(gx, gy)
                    }
                },
        ) {
            val tiles = state.tiles
            if (tiles.isEmpty()) return@Canvas
            val cellW = size.width / GameConstants.MAP_SIZE
            val cellH = size.height / GameConstants.MAP_SIZE

            for (y in 0 until GameConstants.MAP_SIZE) {
                for (x in 0 until GameConstants.MAP_SIZE) {
                    val t = tiles[y][x]
                    val col = if (fogEnabled && t.fog == FogState.UNEXPLORED) {
                        Color(0xFF100D0A)
                    } else {
                        when (t.terrain) {
                            TerrainType.WATER -> Color(0xFF2E79B5)
                            TerrainType.LAKE -> Color(0xFF1F639D)
                            TerrainType.WATERFALL -> Color(0xFF7AD7F7)
                            TerrainType.PITCH_MARSH -> Color(0xFF393228)
                            TerrainType.CLIFF -> Color(0xFF5A4E40)
                            TerrainType.BRIDGE -> Color(0xFFC9BFB0)
                            TerrainType.FOREST -> Color(0xFF2D5B26)
                            TerrainType.FERTILE -> Color(0xFF4F8736)
                            TerrainType.SAND -> Color(0xFFC8A565)
                            TerrainType.ROAD -> Color(0xFF9C7B4F)
                            TerrainType.MOUNTAIN -> Color(0xFF665D51)
                            TerrainType.STONE_DEPOSIT -> Color(0xFF99958E)
                            TerrainType.IRON_DEPOSIT -> Color(0xFF667387)
                            TerrainType.GRASS -> Color(0xFF568339)
                        }
                    }
                    drawRect(col, Offset(x * cellW, y * cellH), Size(cellW + 0.5f, cellH + 0.5f))
                }
            }

            for (a in state.animals) {
                val ax = a.x.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                val ay = a.y.toInt().coerceIn(0, GameConstants.MAP_SIZE - 1)
                if (!fogEnabled || tiles[ay][ax].fog != FogState.UNEXPLORED) {
                    drawCircle(Color(0xFFF6E7B0), radius = 0.7f, center = Offset(a.x * cellW, a.y * cellH))
                }
            }

            for (b in state.buildings) {
                val c = when (b.faction) {
                    Faction.PLAYER -> BrightGold
                    Faction.ENEMY -> CrimsonBanner
                    Faction.NEUTRAL -> Color(0xFFEAE2CE)
                }
                drawRect(c, Offset(b.x * cellW - 0.8f, b.y * cellH - 0.8f), Size(cellW + 2f, cellH + 2f))
            }

            for (u in state.units) {
                val c = when (u.faction) {
                    Faction.PLAYER -> Color(0xFF6CE86C)
                    Faction.ENEMY -> AlertRed
                    Faction.NEUTRAL -> Color.White
                }
                drawCircle(c, radius = 1.3f, center = Offset(u.x * cellW, u.y * cellH))
            }
        }
    }
}

private fun buildCostString(gold: Int, wood: Int, stone: Int, iron: Int, honour: Int): String =
    buildList {
        if (gold > 0) add("${gold}ط")
        if (wood > 0) add("${wood}چ")
        if (stone > 0) add("${stone}س")
        if (iron > 0) add("${iron}آ")
        if (honour > 0) add("${honour}ف")
    }.joinToString(" ").ifBlank { "رایگان" }
