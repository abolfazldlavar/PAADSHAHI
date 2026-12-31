package com.example.kingdom.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kingdom.core.GameSettings
import com.example.kingdom.core.GameSpeed
import com.example.kingdom.core.MatchOutcome
import com.example.kingdom.save.SaveSlotSummary
import com.example.kingdom.store.StoreState
import com.example.kingdom.ui.ActivePanel
import com.example.kingdom.ui.GameUiState
import com.example.kingdom.ui.GameViewModel
import com.example.kingdom.ui.components.AdvisorDialog
import com.example.kingdom.ui.components.ArmouryDialog
import com.example.kingdom.ui.components.BuildingInfoCard
import com.example.kingdom.ui.components.CameraRotateBar
import com.example.kingdom.ui.components.DiplomacyDialog
import com.example.kingdom.ui.components.GranaryDialog
import com.example.kingdom.ui.components.HelpDialog
import com.example.kingdom.ui.components.KeepDialog
import com.example.kingdom.ui.components.LedgerDialog
import com.example.kingdom.ui.components.MarketDialog
import com.example.kingdom.ui.components.OutcomeDialog
import com.example.kingdom.online.OnlineHubDialog
import com.example.kingdom.ui.components.PauseDialog
import com.example.kingdom.ui.components.QuestsDialog
import com.example.kingdom.ui.components.ResourceBar
import com.example.kingdom.ui.components.SaveSlotsDialog
import com.example.kingdom.ui.components.SettingsDialog
import com.example.kingdom.ui.components.StockpileDialog
import com.example.kingdom.ui.components.StoreDialog
import com.example.kingdom.ui.components.StoryComicDialog
import com.example.kingdom.ui.components.StrongholdBottomDock
import com.example.kingdom.ui.components.TacticalCommandBar
import com.example.kingdom.ui.components.TechDialog
import com.example.kingdom.ui.graphics.PixelArtAtlas
import com.example.kingdom.ui.graphics.WorldCanvas
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.WalnutSurface

@Composable
fun GameScreen(
    state: GameUiState,
    settings: GameSettings,
    storeState: StoreState,
    saveSummaries: List<SaveSlotSummary>,
    viewModel: GameViewModel,
) {
    val context = LocalContext.current
    val atlas = remember(context) { PixelArtAtlas(context.applicationContext) }

    BackHandler {
        when {
            state.storyPanel != null -> viewModel.dismissStoryPanel()
            state.pendingBuildType != null -> viewModel.cancelBuildPlacement()
            state.movingBuildingId != null || state.isMoveMode -> viewModel.cancelMoveMode()
            state.isDemolishMode -> viewModel.toggleDemolishMode()
            state.activePanel != ActivePanel.NONE && state.activePanel != ActivePanel.BUILD -> viewModel.closePanel()
            else -> viewModel.togglePause()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen live 72×72 2D isometric pixel-art world
        WorldCanvas(
            state = state,
            settings = settings,
            atlas = atlas,
            onTapGrid = viewModel::handleMapTap,
            onPan = viewModel::panCamera,
            onZoom = viewModel::zoomCamera,
            onRotate = viewModel::rotateCameraBy,
            canPlaceAt = viewModel::canPlaceBuildingAt,
            canMoveAt = viewModel::canMoveBuildingTo,
        )

        // Safe-area HUD overlays
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ResourceBar(
                    state = state,
                    onToggleSpeed = {
                        val next = when (state.speed) {
                            GameSpeed.NORMAL -> GameSpeed.FAST
                            GameSpeed.FAST -> GameSpeed.PAUSED
                            GameSpeed.PAUSED -> GameSpeed.NORMAL
                        }
                        viewModel.setSpeed(next)
                    },
                    onOpenPause = viewModel::togglePause,
                    onOpenAdvisor = { viewModel.setPanel(ActivePanel.ADVISOR) },
                    onOpenStore = { viewModel.setPanel(ActivePanel.STORE) },
                )

                AnimatedVisibility(
                    visible = state.statusBannerFa != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    state.statusBannerFa?.let { msg ->
                        Surface(
                            color = WalnutSurface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.85f)),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = ParchmentCream,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Selected building info portrait card & Confirm/Cancel placement bar
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.activePanel == ActivePanel.INFO && state.selectedBuilding != null) {
                    BuildingInfoCard(
                        state = state,
                        atlas = atlas,
                        onUpgrade = viewModel::upgradeSelectedBuilding,
                        onMove = { state.selectedBuilding?.id?.let(viewModel::startMovingBuilding) },
                        onDemolish = viewModel::demolishSelectedBuilding,
                        onToggleGate = viewModel::toggleGateById,
                        onRepair = viewModel::repairSelectedBuilding,
                        onClose = viewModel::closePanel,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 6.dp),
                    )
                }

                if (state.isRotateBarOpen && state.pendingBuildType == null && state.movingBuildingId == null) {
                    CameraRotateBar(
                        rotationDeg = state.camera.rotationDeg,
                        onSetRotation = viewModel::setCameraRotation,
                        onRotateBy = viewModel::rotateCameraBy,
                        onReset = viewModel::resetCameraRotation,
                        onClose = viewModel::toggleRotateBar,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = if (state.selectedUnitIds.isNotEmpty()) 66.dp else 6.dp),
                    )
                }

                if (state.selectedUnitIds.isNotEmpty() && state.pendingBuildType == null && state.movingBuildingId == null) {
                    TacticalCommandBar(
                        selectedCount = state.selectedUnitIds.size,
                        selectedFormation = state.selectedFormation,
                        commandMode = state.tacticalCommandMode,
                        onAttack = viewModel::commandAttackNearestEnemy,
                        onRetreat = viewModel::commandRetreatSelectedUnits,
                        onPatrol = viewModel::commandPatrolToggle,
                        onSelectFormation = viewModel::setFormation,
                        onDeselect = viewModel::deselectAllUnits,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    )
                }

                val pendingType = state.pendingBuildType
                if (pendingType != null) {
                    val pos = state.pendingBuildPos
                    val isValid = pos != null && viewModel.canPlaceBuildingAt(pendingType, pos.x, pos.y)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WalnutSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, BrightGold),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column {
                                Text(
                                    text = "ساخت: ${pendingType.titleFa}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        pos == null -> "یک خانه روی نقشه لمس کنید"
                                        isValid -> "آماده تأیید ساخت"
                                        else -> "این محل مجاز نیست"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentCream,
                                )
                            }
                            Button(
                                onClick = viewModel::confirmBuildPlacement,
                                enabled = isValid,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = com.example.ui.theme.HealthyGreen,
                                    contentColor = com.example.ui.theme.ObsidianWood,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_build_button"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "تایید ساخت")
                                Spacer(Modifier.width(4.dp))
                                Text("تایید", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = viewModel::cancelBuildPlacement,
                                border = BorderStroke(1.2.dp, com.example.ui.theme.AlertRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.AlertRed),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_build_confirm_button"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "لغو ساخت")
                                Spacer(Modifier.width(4.dp))
                                Text("لغو", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                val movingId = state.movingBuildingId
                if (movingId != null) {
                    val movingBld = state.buildings.firstOrNull { it.id == movingId }
                    val pos = state.pendingMovePos
                    val isValid = pos != null && viewModel.canMoveBuildingTo(movingId, pos.x, pos.y)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WalnutSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, BrightGold),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column {
                                Text(
                                    text = "جابه‌جایی: ${movingBld?.type?.titleFa ?: ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        pos == null -> "مقصد جدید را روی نقشه لمس کنید"
                                        isValid -> "آماده تأیید جابه‌جایی"
                                        else -> "این مقصد مجاز نیست"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentCream,
                                )
                            }
                            Button(
                                onClick = viewModel::confirmMoveBuilding,
                                enabled = isValid,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = com.example.ui.theme.HealthyGreen,
                                    contentColor = com.example.ui.theme.ObsidianWood,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_move_button"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "تایید جابه‌جایی")
                                Spacer(Modifier.width(4.dp))
                                Text("تایید", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = viewModel::cancelMoveMode,
                                border = BorderStroke(1.2.dp, com.example.ui.theme.AlertRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.AlertRed),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_move_button"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "لغو جابه‌جایی")
                                Spacer(Modifier.width(4.dp))
                                Text("لغو", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (state.isMoveMode || state.isDemolishMode) {
                    val isDel = state.isDemolishMode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WalnutSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, if (isDel) com.example.ui.theme.AlertRed else BrightGold),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isDel) "حالت حذف: ساختمان مورد نظر را لمس کنید" else "حالت جابه‌جایی: ساختمان مورد نظر را لمس کنید",
                                style = MaterialTheme.typography.labelLarge,
                                color = ParchmentCream,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedButton(
                                onClick = if (isDel) viewModel::toggleDemolishMode else viewModel::cancelMoveMode,
                                border = BorderStroke(1.2.dp, com.example.ui.theme.AlertRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.AlertRed),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_tool_mode_button"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "انصراف")
                                Spacer(Modifier.width(4.dp))
                                Text("انصراف", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Permanent Stronghold 2 parchment bottom control dock
            StrongholdBottomDock(
                state = state,
                atlas = atlas,
                fogEnabled = true,
                onOpenCategory = viewModel::openBuildCategory,
                onOpenPanel = viewModel::setPanel,
                onPickBuilding = viewModel::startBuildPlacement,
                onRecruitUnit = viewModel::recruitUnit,
                onSelectAllArmy = viewModel::selectAllCombatUnits,
                onDeselectAllArmy = viewModel::deselectAllUnits,
                onCenterKeep = viewModel::centerOnPlayerKeep,
                onCancelBuild = viewModel::cancelBuildPlacement,
                onToggleMoveMode = viewModel::toggleMoveMode,
                onToggleRotateBar = viewModel::toggleRotateBar,
                onToggleDemolishMode = viewModel::toggleDemolishMode,
                onTapMinimap = viewModel::centerOnTile,
            )
        }

        // Modal dialog overlays
        when (state.activePanel) {
            ActivePanel.PAUSE -> PauseDialog(
                state = state,
                onResume = viewModel::closePanel,
                onOpenLedger = { viewModel.setPanel(ActivePanel.LEDGER) },
                onOpenSaves = { viewModel.setPanel(ActivePanel.SAVES) },
                onOpenSettings = { viewModel.setPanel(ActivePanel.SETTINGS) },
                onOpenHelp = { viewModel.setPanel(ActivePanel.HELP) },
                onReturnMenu = viewModel::returnToMenu,
                onOpenStore = { viewModel.setPanel(ActivePanel.STORE) },
                onOpenDiplomacy = { viewModel.setPanel(ActivePanel.DIPLOMACY) },
                onOpenOnline = { viewModel.setPanel(ActivePanel.ONLINE) },
                showAdBanner = !storeState.adsRemoved,
            )
            ActivePanel.LEDGER -> LedgerDialog(
                state = state,
                onChangeTax = viewModel::setTaxLevel,
                onChangeRation = viewModel::setRationLevel,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.MARKET -> MarketDialog(
                state = state,
                onTrade = viewModel::tradeResource,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.TECH -> TechDialog(
                state = state,
                onUnlock = viewModel::unlockTech,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.QUESTS -> QuestsDialog(
                state = state,
                onClaim = viewModel::claimQuestReward,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.SAVES -> SaveSlotsDialog(
                summaries = saveSummaries,
                canSaveCurrent = state.hasActiveMatch,
                onSave = viewModel::saveToSlot,
                onLoad = viewModel::loadFromSlot,
                onDelete = viewModel::deleteSlot,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.SETTINGS -> SettingsDialog(
                settings = settings,
                onUpdate = viewModel::updateSettings,
                onDismiss = viewModel::closePanel,
                storeState = storeState,
                onApplyCheat = viewModel::applyCheatCode,
                onOpenStore = { viewModel.setPanel(ActivePanel.STORE) },
            )
            ActivePanel.STORE -> StoreDialog(
                storeState = storeState,
                hasActiveMatch = state.hasActiveMatch,
                onStartNativeBilling = viewModel::rememberPendingBillingIntent,
                onRecoverPurchase = { sku, signedData, signature ->
                    viewModel.verifyAndFinishNativeBilling(sku, signedData, signature)
                },
                onClaimVault = viewModel::claimVaultRewards,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.HELP -> HelpDialog(onDismiss = viewModel::closePanel)
            ActivePanel.ADVISOR -> AdvisorDialog(
                state = state,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.STOCKPILE -> StockpileDialog(
                state = state,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.GRANARY -> GranaryDialog(
                state = state,
                onChangeRation = viewModel::setRationLevel,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.ARMOURY -> ArmouryDialog(
                state = state,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.KEEP -> KeepDialog(
                state = state,
                onChangeTax = viewModel::setTaxLevel,
                onUpgradeBranch = viewModel::upgradeKeepBranch,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.DIPLOMACY -> DiplomacyDialog(
                state = state,
                onAction = viewModel::performDiplomacyAction,
                onDismiss = viewModel::closePanel,
            )
            ActivePanel.ONLINE -> OnlineHubDialog(
                gameState = state,
                buildCurrentSaveDto = viewModel::buildCurrentSaveDto,
                onImportCloudSave = viewModel::importCloudSaveDto,
                onDismiss = viewModel::closePanel,
            )
            else -> {}
        }

        // Comic-style story campaign panel overlay
        state.storyPanel?.let { panel ->
            StoryComicDialog(
                panel = panel,
                onContinue = viewModel::dismissStoryPanel,
            )
        }

        if (state.outcome != MatchOutcome.ONGOING) {
            OutcomeDialog(
                outcome = state.outcome,
                state = state,
                onNewGame = { viewModel.startNewGame() },
                onReturnMenu = viewModel::returnToMenu,
            )
        }
    }
}
