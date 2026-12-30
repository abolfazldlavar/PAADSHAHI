package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kingdom.store.StoreBillingManager
import com.example.kingdom.ui.ActivePanel
import com.example.kingdom.ui.AppScreen
import com.example.kingdom.ui.GameViewModel
import com.example.kingdom.ui.components.AboutGameDialog
import com.example.kingdom.ui.components.HelpDialog
import com.example.kingdom.ui.components.RoyalGalleryDialog
import com.example.kingdom.ui.components.SaveSlotsDialog
import com.example.kingdom.ui.components.SettingsDialog
import com.example.kingdom.ui.components.StoreDialog
import com.example.kingdom.ui.screens.GameScreen
import com.example.kingdom.ui.screens.MainMenuScreen
import com.example.kingdom.ui.showcase.VillageShowcaseScreen
import com.example.ui.theme.KingdomTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                KingdomTheme {
                    val state by gameViewModel.uiState.collectAsStateWithLifecycle()
                    val settings by gameViewModel.settings.collectAsStateWithLifecycle()
                    val storeState by gameViewModel.storeState.collectAsStateWithLifecycle()
                    val saves by gameViewModel.saveSummaries.collectAsStateWithLifecycle()
                    val selectedMusicTrack by gameViewModel.selectedMusicTrack.collectAsStateWithLifecycle()
                    var showShowcase by remember { mutableStateOf(false) }

                    if (showShowcase) {
                        VillageShowcaseScreen(onExit = { showShowcase = false })
                    } else when (state.screen) {
                        AppScreen.MENU -> {
                            MainMenuScreen(
                                hasContinue = state.hasActiveMatch || saves.isNotEmpty(),
                                selectedPath = state.selectedPath,
                                selectedMode = state.selectedMode,
                                selectedMap = state.selectedMap,
                                onSelectPath = gameViewModel::selectPath,
                                onSelectMode = gameViewModel::selectMode,
                                onSelectMap = gameViewModel::selectMap,
                                onContinue = gameViewModel::continueMatch,
                                onStartGame = { mode, map -> gameViewModel.startNewGame(mode, map) },
                                onStartStoryChapter = gameViewModel::startStoryChapter,
                                onOpenSaves = { gameViewModel.setPanel(ActivePanel.SAVES) },
                                onOpenSettings = { gameViewModel.setPanel(ActivePanel.SETTINGS) },
                                onOpenAbout = { gameViewModel.setPanel(ActivePanel.ABOUT) },
                                onOpenHelp = { gameViewModel.setPanel(ActivePanel.HELP) },
                                onOpenStore = { gameViewModel.setPanel(ActivePanel.STORE) },
                                onOpenGallery = { gameViewModel.setPanel(ActivePanel.GALLERY) },
                                onOpenShowcase = { showShowcase = true },
                                adsRemoved = storeState.adsRemoved,
                            )
                            when (state.activePanel) {
                                ActivePanel.SAVES -> SaveSlotsDialog(
                                    summaries = saves,
                                    canSaveCurrent = false,
                                    onSave = {},
                                    onLoad = gameViewModel::loadFromSlot,
                                    onDelete = gameViewModel::deleteSlot,
                                    onDismiss = gameViewModel::closePanel,
                                )
                                ActivePanel.SETTINGS -> SettingsDialog(
                                    settings = settings,
                                    onUpdate = gameViewModel::updateSettings,
                                    onDismiss = gameViewModel::closePanel,
                                    storeState = storeState,
                                    onApplyCheat = gameViewModel::applyCheatCode,
                                    onOpenStore = { gameViewModel.setPanel(ActivePanel.STORE) },
                                )
                                ActivePanel.STORE -> StoreDialog(
                                    storeState = storeState,
                                    hasActiveMatch = state.hasActiveMatch,
                                    onSelectGateway = gameViewModel::selectPaymentGateway,
                                    onStartNativeBilling = gameViewModel::rememberPendingBillingIntent,
                                    onCompletePurchase = gameViewModel::completeStorePurchase,
                                    onClaimVault = gameViewModel::claimVaultRewards,
                                    onDismiss = gameViewModel::closePanel,
                                )
                                ActivePanel.GALLERY -> RoyalGalleryDialog(
                                    selectedMusicTrack = selectedMusicTrack,
                                    activeMusicTrack = gameViewModel.activeMusicTrack(),
                                    onSelectMusicTrack = gameViewModel::selectMusicTrack,
                                    onDismiss = gameViewModel::closePanel,
                                )
                                ActivePanel.ABOUT -> AboutGameDialog(onDismiss = gameViewModel::closePanel)
                                ActivePanel.HELP -> HelpDialog(onDismiss = gameViewModel::closePanel)
                                else -> {}
                            }
                        }
                        AppScreen.GAME -> {
                            GameScreen(
                                state = state,
                                settings = settings,
                                storeState = storeState,
                                saveSummaries = saves,
                                viewModel = gameViewModel,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        gameViewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        if (isFinishing) {
            gameViewModel.stopAllAudio()
        } else {
            gameViewModel.onAppBackground()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            gameViewModel.stopAllAudio()
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != StoreBillingManager.REQUEST_CODE_BILLING) return
        val pendingSku = gameViewModel.pendingBillingSku.value ?: return
        val gateway = gameViewModel.pendingBillingGateway.value
        if (resultCode != Activity.RESULT_OK || data == null) {
            gameViewModel.clearPendingBillingIntent()
            return
        }
        val responseCode = data.getIntExtra("RESPONSE_CODE", -1)
        val purchaseData = data.getStringExtra("INAPP_PURCHASE_DATA")
        val dataSignature = data.getStringExtra("INAPP_DATA_SIGNATURE")
        if (responseCode == 0 && !purchaseData.isNullOrBlank() && !dataSignature.isNullOrBlank()) {
            gameViewModel.verifyAndFinishNativeBilling(
                sku = pendingSku,
                signedData = purchaseData,
                signature = dataSignature,
                gateway = gateway,
            )
        } else {
            gameViewModel.clearPendingBillingIntent()
        }
    }
}
