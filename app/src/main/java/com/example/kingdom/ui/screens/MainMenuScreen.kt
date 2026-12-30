package com.example.kingdom.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.kingdom.core.GameMode
import com.example.kingdom.core.GamePath
import com.example.kingdom.core.MapTemplate
import com.example.kingdom.core.StoryCampaign
import com.example.kingdom.ui.components.RemovableAdBanner
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeFrame
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentTray
import com.example.ui.theme.ParchmentTrayDark
import com.example.ui.theme.ParchmentTrayMid
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface

private enum class MenuStep { ROOT, PATH, SUBMODE, STAGE_OR_MAP }

/**
 * Stronghold 2 inspired multi-screen entry flow:
 * 1. ROOT — Atmospheric castle hero with vertical crimson velvet banner & ornate bronze buttons
 * 2. PATH — Stone wall background with twin gold-framed portraits (Path of Peace / Path of War)
 * 3. SUBMODE — Aged parchment screen with 4 stacked bronze buttons, preview frame & description box
 * 4. STAGE_OR_MAP — All 12 War / 6 Peace comic chapters OR all 12 maps with biome preview thumbnails
 */
@Composable
fun MainMenuScreen(
    hasContinue: Boolean,
    selectedPath: GamePath,
    selectedMode: GameMode,
    selectedMap: MapTemplate,
    onSelectPath: (GamePath) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (MapTemplate) -> Unit,
    onContinue: () -> Unit,
    onStartGame: (GameMode, MapTemplate) -> Unit,
    onStartStoryChapter: (GameMode, Int) -> Unit,
    onOpenSaves: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenStore: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenShowcase: () -> Unit = {},
    adsRemoved: Boolean = false,
) {
    var step by remember { mutableStateOf(MenuStep.ROOT) }
    var chosenChapter by remember { mutableIntStateOf(0) }

    BackHandler(enabled = step != MenuStep.ROOT) {
        step = when (step) {
            MenuStep.STAGE_OR_MAP -> MenuStep.SUBMODE
            MenuStep.SUBMODE -> MenuStep.PATH
            MenuStep.PATH -> MenuStep.ROOT
            MenuStep.ROOT -> MenuStep.ROOT
        }
    }

    when (step) {
        MenuStep.ROOT -> RootBannerMenu(
            hasContinue = hasContinue,
            adsRemoved = adsRemoved,
            onPlay = { step = MenuStep.PATH },
            onContinue = onContinue,
            onOpenStore = onOpenStore,
            onOpenGallery = onOpenGallery,
            onOpenShowcase = onOpenShowcase,
            onOpenSaves = onOpenSaves,
            onOpenSettings = onOpenSettings,
            onOpenAbout = onOpenAbout,
            onOpenHelp = onOpenHelp,
        )
        MenuStep.PATH -> PathSelectionScreen(
            selectedPath = selectedPath,
            onPickPath = { path ->
                onSelectPath(path)
                chosenChapter = 0
                step = MenuStep.SUBMODE
            },
            onHoverPath = onSelectPath,
            onBack = { step = MenuStep.ROOT },
        )
        MenuStep.SUBMODE -> SubModeSelectionScreen(
            path = selectedPath,
            selectedMode = selectedMode,
            onSelectMode = {
                onSelectMode(it)
                chosenChapter = 0
            },
            onProceed = { step = MenuStep.STAGE_OR_MAP },
            onBack = { step = MenuStep.PATH },
        )
        MenuStep.STAGE_OR_MAP -> StageOrMapScreen(
            mode = selectedMode,
            selectedMap = selectedMap,
            chosenChapter = chosenChapter,
            onSelectMap = onSelectMap,
            onSelectChapter = { chosenChapter = it },
            onLaunch = {
                if (selectedMode == GameMode.STORY || selectedMode == GameMode.PEACE_STORY) {
                    onStartStoryChapter(selectedMode, chosenChapter)
                } else {
                    onStartGame(selectedMode, selectedMap)
                }
            },
            onBack = { step = MenuStep.SUBMODE },
        )
    }
}

@Composable
private fun RootBannerMenu(
    hasContinue: Boolean,
    adsRemoved: Boolean,
    onPlay: () -> Unit,
    onContinue: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenShowcase: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_kingdom_hero_1798401212213)
    } else null
    val emblemPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_launcher_emblem_1798401211798)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(ObsidianWood)) {
        AsyncImage(
            model = R.drawable.img_kingdom_hero_1798401212213,
            contentDescription = "منظره پادشاهی",
            placeholder = heroPreview,
            error = heroPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Moody medieval atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xD8140E09), Color(0x6616100A), Color(0x3316100A)),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            // Vertical hanging crimson banner (Stronghold 2 root menu)
            Surface(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
                color = Color.Transparent,
                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                border = BorderStroke(2.dp, BronzeHighlight),
                tonalElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(CrimsonDark, CrimsonBanner, Color(0xFF6B1A12), Color(0xFF3E100B)),
                            ),
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_launcher_emblem_1798401211798,
                            contentDescription = "نشان پادشاهی",
                            placeholder = emblemPreview,
                            error = emblemPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, BrightGold, RoundedCornerShape(10.dp)),
                        )
                        Column {
                            Text(
                                text = "پادشاهی",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "نسخه ۲.۰",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream.copy(alpha = 0.85f),
                            )
                        }
                    }

                    HorizontalDivider(color = BronzeHighlight.copy(alpha = 0.6f))

                    OrnateBronzeButton("شروع بازی", "new_game_button", true, onPlay)
                    if (hasContinue) {
                        OrnateBronzeButton("ادامه پادشاهی", "continue_game_button", false, onContinue)
                    }
                    OrnateBronzeButton("فروشگاه", "menu_store_button", false, onOpenStore)
                    OrnateBronzeButton("نگارخانه و موسیقی", "menu_gallery_button", false, onOpenGallery)
                    OrnateBronzeButton("صحنه نمونه HD", "village_showcase_button", false, onOpenShowcase)
                    OrnateBronzeButton("بارگذاری ذخیره", "menu_saves_button", false, onOpenSaves)
                    OrnateBronzeButton("تنظیمات", "menu_settings_button", false, onOpenSettings)
                    OrnateBronzeButton("درباره بازی", "menu_about_button", false, onOpenAbout)
                    OrnateBronzeButton("راهنما", "menu_help_button", false, onOpenHelp)
                }
            }

            if (!adsRemoved) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 16.dp, bottom = 4.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    RemovableAdBanner(onRemoveAdsClick = onOpenStore)
                }
            }
        }
    }
}

@Composable
private fun PathSelectionScreen(
    selectedPath: GamePath,
    onPickPath: (GamePath) -> Unit,
    onHoverPath: (GamePath) -> Unit,
    onBack: () -> Unit,
) {
    // Stone-wall dark background (inspired by Stronghold 2 Path of Peace / War screen)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF28221D)),
    ) {
        StoneWallBackdrop(Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "مسیر خود را انتخاب کنید",
                style = MaterialTheme.typography.titleLarge,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PathPortraitCard(
                    title = GamePath.PEACE.titleFa,
                    isWar = false,
                    selected = selectedPath == GamePath.PEACE,
                    tag = "path_peace_button",
                    onClick = {
                        onHoverPath(GamePath.PEACE)
                        onPickPath(GamePath.PEACE)
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(0.92f),
                )
                PathPortraitCard(
                    title = GamePath.WAR.titleFa,
                    isWar = true,
                    selected = selectedPath == GamePath.WAR,
                    tag = "path_war_button",
                    onClick = {
                        onHoverPath(GamePath.WAR)
                        onPickPath(GamePath.WAR)
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(0.92f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularGoldBackButton(onBack, "path_back_button")
                BronzeDescriptionBox(
                    title = selectedPath.titleFa,
                    body = selectedPath.descFa,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SubModeSelectionScreen(
    path: GamePath,
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    onProceed: () -> Unit,
    onBack: () -> Unit,
) {
    val modes = GameMode.forPath(path)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ParchmentTrayMid, ParchmentTray, ParchmentTrayDark)),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = path.titleFa,
                style = MaterialTheme.typography.titleLarge,
                color = ParchmentInk,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: 4 ornate stacked bronze buttons (Stronghold 2 style)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (mode in modes) {
                        val active = mode == selectedMode
                        OrnateBronzeButton(
                            label = mode.titleFa,
                            tag = "mode_${mode.name.lowercase()}",
                            highlight = active,
                            onClick = { onSelectMode(mode) },
                        )
                    }
                }

                // Right: Gold-framed artwork preview card
                Surface(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(0.92f),
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianWood,
                    border = BorderStroke(3.dp, BronzeHighlight),
                    tonalElevation = 8.dp,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PathSceneArtwork(isWar = path == GamePath.WAR, accentMode = selectedMode, Modifier.fillMaxSize())
                        Surface(
                            color = ObsidianWood.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        ) {
                            Text(
                                text = selectedMode.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularGoldBackButton(onBack, "submode_back_button")
                BronzeDescriptionBox(
                    title = selectedMode.titleFa,
                    body = selectedMode.descFa,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onProceed,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanner, contentColor = ParchmentCream),
                    border = BorderStroke(1.5.dp, BrightGold),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("submode_next_button"),
                ) {
                    Text(
                        if (selectedMode == GameMode.STORY || selectedMode == GameMode.PEACE_STORY) "انتخاب مرحله" else "انتخاب نقشه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StageOrMapScreen(
    mode: GameMode,
    selectedMap: MapTemplate,
    chosenChapter: Int,
    onSelectMap: (MapTemplate) -> Unit,
    onSelectChapter: (Int) -> Unit,
    onLaunch: () -> Unit,
    onBack: () -> Unit,
) {
    val isStory = mode == GameMode.STORY || mode == GameMode.PEACE_STORY
    val chapters = remember(mode) { StoryCampaign.chaptersFor(mode) }
    val activeChapter = chapters.getOrElse(chosenChapter.coerceIn(0, chapters.lastIndex)) { chapters.first() }
    val previewMap = if (isStory) activeChapter.mapTemplate else selectedMap

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ParchmentTrayMid, ParchmentTray, ParchmentTrayDark)),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isStory) "${mode.titleFa} — انتخاب مرحله (${chapters.size} فصل)" else "${mode.titleFa} — انتخاب نقشه (${MapTemplate.entries.size} نقشه)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentInk,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Scrollable list of chapters or maps
                Surface(
                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    shape = RoundedCornerShape(10.dp),
                    color = WalnutSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, BronzeHighlight),
                ) {
                    if (isStory) {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(chapters) { idx, ch ->
                                val active = idx == chosenChapter
                                Surface(
                                    onClick = { onSelectChapter(idx) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) RoyalGold else WalnutElevated,
                                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("chapter_${idx + 1}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "فصل ${ch.chapter}: ${ch.titleFa}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) ObsidianWood else ParchmentCream,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = ch.mapTemplate.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ObsidianWood.copy(alpha = 0.8f) else ParchmentMuted,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(MapTemplate.entries) { _, map ->
                                val active = map == selectedMap
                                Surface(
                                    onClick = { onSelectMap(map) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) CrimsonBanner else WalnutElevated,
                                    border = BorderStroke(1.dp, if (active) BrightGold else StoneBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("map_${map.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = map.titleFa,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ParchmentCream,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = when {
                                                map.isDesert && map.isHighland -> "آتشفشانی"
                                                map.isDesert -> "بیابانی"
                                                map.isHighland -> "کوهستانی"
                                                else -> "سرسبز"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrightGold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live biome preview frame + launch button
                Column(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianWood,
                        border = BorderStroke(2.5.dp, BronzeHighlight),
                    ) {
                        MapBiomePreview(template = previewMap, modifier = Modifier.fillMaxSize())
                    }
                    BronzeDescriptionBox(
                        title = if (isStory) "فصل ${activeChapter.chapter}: ${activeChapter.titleFa}" else previewMap.titleFa,
                        body = if (isStory) activeChapter.objectiveFa else previewMap.descFa,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularGoldBackButton(onBack, "stage_back_button")
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onLaunch,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                    border = BorderStroke(1.5.dp, BrightGold),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("launch_match_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isStory) "شروع فصل ${activeChapter.chapter}" else "شروع بازی",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrnateBronzeButton(
    label: String,
    tag: String,
    highlight: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(if (highlight) 2.dp else 1.3.dp, if (highlight) BrightGold else BronzeHighlight),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        if (highlight) listOf(Color(0xFF8E631D), Color(0xFF5D3F11))
                        else listOf(Color(0xFF47331D), Color(0xFF281C10)),
                    ),
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = if (highlight) Color(0xFFFFEAB0) else ParchmentCream,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PathPortraitCard(
    title: String,
    isWar: Boolean,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianWood,
        border = BorderStroke(if (selected) 3.5.dp else 2.dp, if (selected) BrightGold else BronzeFrame),
        tonalElevation = 10.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PathSceneArtwork(isWar = isWar, accentMode = null, modifier = Modifier.fillMaxSize())
            Surface(
                color = ObsidianWood.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BronzeDescriptionBox(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF2C2218),
        border = BorderStroke(1.5.dp, BronzeHighlight),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = BrightGold, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = ParchmentCream, maxLines = 2)
        }
    }
}

@Composable
private fun CircularGoldBackButton(onClick: () -> Unit, tag: String) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF3E6828),
        border = BorderStroke(2.5.dp, BrightGold),
        modifier = Modifier
            .size(48.dp)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "برگشت",
                tint = BrightGold,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun StoneWallBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val brickH = 42f
        val brickW = 86f
        val rows = (size.height / brickH).toInt() + 2
        val cols = (size.width / brickW).toInt() + 2
        for (r in 0 until rows) {
            val offsetX = if (r % 2 == 0) 0f else -brickW * 0.5f
            for (c in 0 until cols) {
                val shade = ((r * 31 + c * 17) and 3) * 0.03f
                drawRect(
                    color = Color(0.24f + shade, 0.21f + shade, 0.18f + shade),
                    topLeft = Offset(c * brickW + offsetX + 2f, r * brickH + 2f),
                    size = Size(brickW - 4f, brickH - 4f),
                )
            }
        }
        drawRect(Color(0x55120E0B), Offset.Zero, size)
    }
}

@Composable
private fun PathSceneArtwork(isWar: Boolean, accentMode: GameMode?, modifier: Modifier = Modifier) {
    val drawableRes = if (isWar) {
        R.drawable.img_path_war_1798439682978
    } else {
        R.drawable.img_path_peace_1798439682346
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    val tintColor = when (accentMode) {
        GameMode.SIEGE -> Color(0x286B1A12)
        GameMode.SURVIVAL -> Color(0x28281C2F)
        GameMode.STORY -> Color(0x1E8E631D)
        GameMode.ECONOMIC -> Color(0x1CD9AE3F)
        GameMode.PEACE_DEFENSE -> Color(0x1E2B5C7A)
        GameMode.PEACE_STORY -> Color(0x185F9444)
        else -> Color.Transparent
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = drawableRes,
            contentDescription = if (isWar) "تصویر راه جنگ" else "تصویر راه صلح",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x22000000),
                            tintColor,
                            Color(0x88140E09),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun MapBiomePreview(template: MapTemplate, modifier: Modifier = Modifier) {
    val drawableRes = when (template) {
        MapTemplate.RIVER_VALLEY,
        MapTemplate.TWO_RIVERS,
        MapTemplate.TWIN_BRIDGES,
        MapTemplate.EMERALD_DELTA,
        MapTemplate.ROYAL_ISLAND -> R.drawable.img_map_river_1798439683352

        MapTemplate.DESERT_OASIS,
        MapTemplate.SAND_CITADEL,
        MapTemplate.GOLDEN_STEPPE -> R.drawable.img_map_desert_1798439684553

        MapTemplate.HIGHLAND_CASCADES,
        MapTemplate.LION_HEART_PASS,
        MapTemplate.IRON_FJORD -> R.drawable.img_map_highland_1798439684479

        MapTemplate.VOLCANIC_CRATER -> R.drawable.img_path_war_1798439682978
    }
    val atmosphereTint = when (template) {
        MapTemplate.VOLCANIC_CRATER -> Color(0x454A1C12)
        MapTemplate.IRON_FJORD -> Color(0x28354D66)
        MapTemplate.GOLDEN_STEPPE -> Color(0x24C7962E)
        MapTemplate.EMERALD_DELTA -> Color(0x221E5A3E)
        MapTemplate.SAND_CITADEL -> Color(0x208C4E1F)
        MapTemplate.ROYAL_ISLAND -> Color(0x221E5E8C)
        MapTemplate.LION_HEART_PASS -> Color(0x224A3828)
        MapTemplate.TWO_RIVERS -> Color(0x181F6098)
        MapTemplate.TWIN_BRIDGES -> Color(0x185B4930)
        else -> Color.Transparent
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Box(modifier = modifier) {
        AsyncImage(
            model = drawableRes,
            contentDescription = "پیش‌نمایش نقشه ${template.titleFa}",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x18000000),
                            atmosphereTint,
                            Color(0x78140E09),
                        ),
                    ),
                ),
        )
        // Compact biome badge in top-start corner
        Surface(
            color = ObsidianWood.copy(alpha = 0.78f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            Text(
                text = when {
                    template.isDesert && template.isHighland -> "آتشفشانی و کوهستانی"
                    template.isDesert -> "بیابانی و واحه‌ای"
                    template.isHighland -> "کوهستانی و آبشاری"
                    else -> "سرسبز و پرآب"
                },
                style = MaterialTheme.typography.labelSmall,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

