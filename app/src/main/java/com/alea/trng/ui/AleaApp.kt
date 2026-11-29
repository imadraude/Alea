package com.alea.trng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.AppStorage
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.hardware.EntropyHardwareManager
import com.alea.trng.ui.components.FeltBackdrop
import com.alea.trng.ui.screens.CardsScreen
import com.alea.trng.ui.screens.CoinScreen
import com.alea.trng.ui.screens.CryptoScreen
import com.alea.trng.ui.screens.DecisionScreen
import com.alea.trng.ui.screens.DiceScreen
import com.alea.trng.ui.screens.EntropyLabScreen
import com.alea.trng.ui.screens.HistoryScreen
import com.alea.trng.ui.screens.NumbersScreen
import com.alea.trng.ui.screens.PresetsScreen
import com.alea.trng.ui.screens.TableHubScreen
import com.alea.trng.ui.screens.TeamsScreen
import com.alea.trng.ui.screens.WheelScreen
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface

private enum class MainTab(val title: String, val icon: ImageVector) {
    TABLE("Стіл", Icons.Outlined.Dashboard),
    PRESETS("Пресети", Icons.Outlined.Bookmarks),
    LAB("Лабораторія", Icons.Outlined.Science),
    HISTORY("Історія", Icons.Outlined.History)
}

@Composable
fun AleaApp(
    trng: TrngEngine,
    storage: AppStorage,
    hardwareManager: EntropyHardwareManager,
    haptics: HapticsHelper
) {
    val config by trng.config.collectAsStateWithLifecycle()
    val telemetry by trng.telemetry.collectAsStateWithLifecycle()
    val hwStatus by hardwareManager.status.collectAsStateWithLifecycle()
    val history by storage.history.collectAsStateWithLifecycle()
    val presets by storage.presets.collectAsStateWithLifecycle()
    val hapticsEnabled by storage.hapticsEnabled.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.TABLE) }
    var activeTool by remember { mutableStateOf<ToolKind?>(null) }
    var activePreset by remember { mutableStateOf<SavedPreset?>(null) }

    BackHandler(enabled = activeTool != null) {
        activeTool = null
        activePreset = null
    }

    val recordHistory: (ToolKind, String, String) -> Unit = { tool, result, details ->
        storage.addHistory(
            tool = tool,
            primaryResult = result,
            details = details,
            sourceLabel = trng.activeSourceLabel()
        )
    }

    FeltBackdrop {
        Scaffold(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (activeTool == null) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = TableFeltBorder)
                        NavigationBar(
                            containerColor = TableFeltSurface,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrassGold,
                                        selectedTextColor = BrassGold,
                                        unselectedIconColor = IvoryMuted,
                                        unselectedTextColor = IvoryMuted,
                                        indicatorColor = TableFeltElevated
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val navKey: Any = activeTool ?: currentTab
                AnimatedContent(
                    targetState = navKey,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "rootNav"
                ) { target ->
                    if (target is ToolKind) {
                        val onBack = {
                            activeTool = null
                            activePreset = null
                        }
                        when (target) {
                            ToolKind.COIN -> CoinScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.DICE -> DiceScreen(
                                trng = trng,
                                haptics = haptics,
                                presets = presets,
                                initialPreset = activePreset,
                                onSavePreset = { storage.savePreset(it) },
                                onDeletePreset = { storage.deletePreset(it) },
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.WHEEL -> WheelScreen(
                                trng = trng,
                                haptics = haptics,
                                presets = presets,
                                initialPreset = activePreset,
                                onSavePreset = { storage.savePreset(it) },
                                onDeletePreset = { storage.deletePreset(it) },
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.CARDS -> CardsScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.NUMBERS -> NumbersScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.DECISION -> DecisionScreen(
                                trng = trng,
                                haptics = haptics,
                                presets = presets,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.TEAMS -> TeamsScreen(
                                trng = trng,
                                haptics = haptics,
                                presets = presets,
                                initialPreset = activePreset,
                                onSavePreset = { storage.savePreset(it) },
                                onDeletePreset = { storage.deletePreset(it) },
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.CRYPTO -> CryptoScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                        }
                    } else {
                        when (target as MainTab) {
                            MainTab.TABLE -> TableHubScreen(
                                telemetry = telemetry,
                                hardwareStatus = hwStatus,
                                sourceLabel = trng.activeSourceLabel(),
                                hapticsEnabled = hapticsEnabled,
                                onToggleHaptics = { storage.setHapticsEnabled(!hapticsEnabled) },
                                onOpenLab = { currentTab = MainTab.LAB },
                                onSelectTool = { chosen ->
                                    activePreset = null
                                    activeTool = chosen
                                }
                            )
                            MainTab.PRESETS -> PresetsScreen(
                                presets = presets,
                                onOpenPreset = { preset ->
                                    activePreset = preset
                                    activeTool = when (preset.category) {
                                        PresetCategory.WHEEL -> ToolKind.WHEEL
                                        PresetCategory.DICE -> ToolKind.DICE
                                        PresetCategory.LIST -> ToolKind.TEAMS
                                    }
                                },
                                onSavePreset = { storage.savePreset(it) },
                                onDeletePreset = { storage.deletePreset(it) }
                            )
                            MainTab.LAB -> EntropyLabScreen(
                                trngEngine = trng,
                                config = config,
                                telemetry = telemetry,
                                hardwareStatus = hwStatus,
                                onUpdateConfig = { nextCfg ->
                                    storage.saveEntropyConfig(nextCfg)
                                    hardwareManager.applyConfig(nextCfg)
                                }
                            )
                            MainTab.HISTORY -> HistoryScreen(
                                history = history,
                                onClearHistory = { storage.clearHistory() },
                                onDeleteEntry = { storage.deleteHistoryEntry(it) },
                                onOpenTool = { tool ->
                                    activePreset = null
                                    activeTool = tool
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
