package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kingdom.ui.ActivePanel
import com.example.kingdom.ui.AppScreen
import com.example.kingdom.ui.GameViewModel
import com.example.kingdom.ui.components.AboutGameDialog
import com.example.kingdom.ui.components.HelpDialog
import com.example.kingdom.ui.components.SaveSlotsDialog
import com.example.kingdom.ui.components.SettingsDialog
import com.example.kingdom.ui.screens.GameScreen
import com.example.kingdom.ui.screens.MainMenuScreen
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
                    val saves by gameViewModel.saveSummaries.collectAsStateWithLifecycle()

                    when (state.screen) {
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
                                saveSummaries = saves,
                                viewModel = gameViewModel,
                            )
                        }
                    }
                }
            }
        }
    }
}
