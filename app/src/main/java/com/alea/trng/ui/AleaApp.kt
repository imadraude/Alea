package com.alea.trng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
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
import com.alea.trng.ui.screens.FingerRouletteScreen
import com.alea.trng.ui.screens.HistoryScreen
import com.alea.trng.ui.screens.LettersScreen
import com.alea.trng.ui.screens.LotsScreen
import com.alea.trng.ui.screens.NumbersScreen
import com.alea.trng.ui.screens.PresetsScreen
import com.alea.trng.ui.screens.SpinnerScreen
import com.alea.trng.ui.screens.TableHubScreen
import com.alea.trng.ui.screens.TeamsScreen
import com.alea.trng.ui.screens.TimerBombScreen
import com.alea.trng.ui.screens.WheelScreen
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.NavIndicatorFelt
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.rememberReducedMotion

private enum class MainTab(
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TABLE("Стіл", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
    PRESETS("Пресети", Icons.Outlined.Bookmarks, Icons.Filled.Bookmarks),
    LAB("Ентропія", Icons.Outlined.Science, Icons.Filled.Science),
    HISTORY("Історія", Icons.Outlined.History, Icons.Filled.History)
}

@Composable
fun AleaApp(
    trng: TrngEngine,
    storage: AppStorage,
    hardwareManager: EntropyHardwareManager,
    haptics: HapticsHelper
) {
    // Only lightweight state is collected at the root; high-frequency telemetry
    // is observed locally inside TableHubScreen and EntropyLabScreen.
    val config by trng.config.collectAsStateWithLifecycle()
    val hwStatus by hardwareManager.status.collectAsStateWithLifecycle()
    val history by storage.history.collectAsStateWithLifecycle()
    val presets by storage.presets.collectAsStateWithLifecycle()
    val hapticsEnabled by storage.hapticsEnabled.collectAsStateWithLifecycle()

    val reducedMotion = rememberReducedMotion()
    val stateHolder = rememberSaveableStateHolder()

    var currentTabName by rememberSaveable { mutableStateOf(MainTab.TABLE.name) }
    var activeToolName by rememberSaveable { mutableStateOf<String?>(null) }
    var activePresetId by rememberSaveable { mutableStateOf<String?>(null) }
    var decisionPresetId by rememberSaveable { mutableStateOf<String?>(null) }

    val currentTab = remember(currentTabName) {
        MainTab.entries.firstOrNull { it.name == currentTabName } ?: MainTab.TABLE
    }
    val activeTool = remember(activeToolName) {
        activeToolName?.let { name -> ToolKind.entries.firstOrNull { it.name == name } }
    }
    val activePreset = remember(activePresetId, presets) {
        activePresetId?.let { id -> presets.firstOrNull { it.id == id } }
    }
    val decisionInitialPreset = remember(decisionPresetId, presets) {
        decisionPresetId?.let { id -> presets.firstOrNull { it.id == id } }
    }

    fun closeTool() {
        haptics.tick()
        activeToolName = null
        activePresetId = null
        decisionPresetId = null
    }

    fun openTool(tool: ToolKind, preset: SavedPreset? = null) {
        haptics.tick()
        if (tool == ToolKind.DECISION) {
            decisionPresetId = preset?.id
            activePresetId = null
        } else {
            activePresetId = preset?.id
            decisionPresetId = null
        }
        activeToolName = tool.name
    }

    BackHandler(enabled = activeTool != null) {
        closeTool()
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
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (activeTool == null) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = TableFeltBorder.copy(alpha = 0.7f))
                        NavigationBar(
                            containerColor = TableFeltSurface,
                            tonalElevation = 0.dp,
                            windowInsets = NavigationBarDefaults.windowInsets
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (currentTab != tab) {
                                            haptics.tick()
                                            currentTabName = tab.name
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = null
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrassBright,
                                        selectedTextColor = BrassBright,
                                        unselectedIconColor = IvoryMuted,
                                        unselectedTextColor = IvoryMuted,
                                        indicatorColor = NavIndicatorFelt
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
                    .statusBarsPadding()
                    .padding(innerPadding)
                    .let { if (activeTool != null) it.navigationBarsPadding() else it }
            ) {
                val navKey: Any = activeTool ?: currentTab
                AnimatedContent(
                    targetState = navKey,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                        } else {
                            val enteringTool = targetState is ToolKind
                            val leavingTool = initialState is ToolKind
                            val tgt = targetState
                            val init = initialState
                            when {
                                enteringTool && !leavingTool -> {
                                    (fadeIn(tween(200, delayMillis = 55, easing = AleaMotion.FeltEase)) +
                                        scaleIn(initialScale = 0.955f, animationSpec = tween(220, delayMillis = 45, easing = AleaMotion.FeltEase)))
                                        .togetherWith(fadeOut(tween(90)) + scaleOut(targetScale = 1.02f, animationSpec = tween(100)))
                                }
                                !enteringTool && leavingTool -> {
                                    (fadeIn(tween(190, delayMillis = 55, easing = AleaMotion.FeltEase)) +
                                        scaleIn(initialScale = 1.02f, animationSpec = tween(200, delayMillis = 45, easing = AleaMotion.FeltEase)))
                                        .togetherWith(fadeOut(tween(90)) + scaleOut(targetScale = 0.96f, animationSpec = tween(100)))
                                }
                                tgt is MainTab && init is MainTab -> {
                                    val forward = tgt.ordinal > init.ordinal
                                    val shift = if (forward) 36 else -36
                                    (fadeIn(tween(180, delayMillis = 50, easing = AleaMotion.FeltEase)) +
                                        slideInHorizontally(tween(210, delayMillis = 40, easing = AleaMotion.FeltEase)) { shift })
                                        .togetherWith(
                                            fadeOut(tween(85)) +
                                                slideOutHorizontally(tween(110)) { -shift / 2 }
                                        )
                                }
                                else -> {
                                    fadeIn(tween(180, delayMillis = 50)) togetherWith fadeOut(tween(85))
                                }
                            }
                        }
                    },
                    label = "rootNav"
                ) { target ->
                    if (target is ToolKind) {
                        val onBack = ::closeTool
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
                                initialPreset = decisionInitialPreset,
                                onOpenInWheel = { items ->
                                    val temp = SavedPreset(
                                        id = "temp_wheel_${System.currentTimeMillis()}",
                                        category = PresetCategory.WHEEL,
                                        name = "З рішень",
                                        items = items
                                    )
                                    storage.savePreset(temp)
                                    openTool(ToolKind.WHEEL, temp)
                                },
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
                            ToolKind.FINGERS -> FingerRouletteScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.LOTTERY -> LotsScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.TIMER -> TimerBombScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.LETTERS -> LettersScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                            ToolKind.SPINNER -> SpinnerScreen(
                                trng = trng,
                                haptics = haptics,
                                onRecordHistory = recordHistory,
                                onBack = onBack
                            )
                        }
                    } else {
                        val tab = target as MainTab
                        stateHolder.SaveableStateProvider(key = tab.name) {
                            when (tab) {
                                MainTab.TABLE -> TableHubScreen(
                                    telemetryFlow = trng.telemetry,
                                    config = config,
                                    hardwareStatus = hwStatus,
                                    lastHistory = history.firstOrNull(),
                                    hapticsEnabled = hapticsEnabled,
                                    onToggleHaptics = {
                                        val next = !hapticsEnabled
                                        storage.setHapticsEnabled(next)
                                        if (next) haptics.snap()
                                    },
                                    onOpenLab = {
                                        haptics.tick()
                                        currentTabName = MainTab.LAB.name
                                    },
                                    onOpenHistory = {
                                        haptics.tick()
                                        currentTabName = MainTab.HISTORY.name
                                    },
                                    onSelectTool = { chosen -> openTool(chosen) }
                                )
                                MainTab.PRESETS -> PresetsScreen(
                                    presets = presets,
                                    haptics = haptics,
                                    onOpenPreset = { preset, targetTool ->
                                        val tool = targetTool ?: when (preset.category) {
                                            PresetCategory.WHEEL -> ToolKind.WHEEL
                                            PresetCategory.DICE -> ToolKind.DICE
                                            PresetCategory.LIST -> ToolKind.TEAMS
                                        }
                                        openTool(tool, preset)
                                    },
                                    onSavePreset = { storage.savePreset(it) },
                                    onDeletePreset = { storage.deletePreset(it) }
                                )
                                MainTab.LAB -> EntropyLabScreen(
                                    trngEngine = trng,
                                    config = config,
                                    telemetryFlow = trng.telemetry,
                                    hardwareStatus = hwStatus,
                                    haptics = haptics,
                                    onUpdateConfig = { nextCfg ->
                                        storage.saveEntropyConfig(nextCfg)
                                        hardwareManager.applyConfig(nextCfg)
                                    }
                                )
                                MainTab.HISTORY -> HistoryScreen(
                                    history = history,
                                    haptics = haptics,
                                    onClearHistory = { storage.clearHistory() },
                                    onDeleteEntry = { storage.deleteHistoryEntry(it) },
                                    onRestoreEntry = { storage.restoreHistoryEntry(it) },
                                    onOpenTool = { tool -> openTool(tool) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
