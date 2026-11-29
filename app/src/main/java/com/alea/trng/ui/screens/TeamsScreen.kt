package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TeamSplitter
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import kotlinx.coroutines.delay

@Composable
fun TeamsScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    presets: List<SavedPreset>,
    initialPreset: SavedPreset?,
    onSavePreset: (SavedPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val splitter = remember(trng) { TeamSplitter(trng) }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var splitIntoTeamsMode by remember { mutableStateOf(true) }
    var teamCount by remember { mutableIntStateOf(2) }
    var rawParticipants by remember { mutableStateOf("Олег\nІрина\nМаксим\nСофія\nТарас\nДарина") }
    var activePresetId by remember { mutableStateOf<String?>(initialPreset?.id) }
    var teamsResult by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var shuffledResult by remember { mutableStateOf<List<String>>(emptyList()) }
    var resultSeq by remember { mutableIntStateOf(0) }
    var copiedBanner by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.category == PresetCategory.LIST && initialPreset.items.isNotEmpty()) {
            rawParticipants = initialPreset.items.joinToString("\n")
            activePresetId = initialPreset.id
        }
    }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(1200)
            copiedBanner = false
        }
    }

    val listPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.LIST }
    }

    val parsedItems = remember(rawParticipants) {
        rawParticipants.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun formatResultText(): String {
        return if (splitIntoTeamsMode) {
            teamsResult.mapIndexed { i, members ->
                "Команда ${i + 1}: ${members.joinToString(", ")}"
            }.joinToString("\n")
        } else {
            shuffledResult.mapIndexed { i, item -> "${i + 1}. $item" }.joinToString("\n")
        }
    }

    fun runAction() {
        if (parsedItems.isEmpty()) return
        copiedBanner = false
        if (splitIntoTeamsMode) {
            val actualTeams = minOf(teamCount, parsedItems.size).coerceAtLeast(1)
            val groups = splitter.splitIntoTeams(parsedItems, actualTeams)
            teamsResult = groups
            shuffledResult = emptyList()
            resultSeq++
            haptics.celebrate()
            val summary = groups.mapIndexed { i, g -> "К${i + 1}: ${g.joinToString(", ")}" }.joinToString(" | ")
            onRecordHistory(ToolKind.TEAMS, summary, "${parsedItems.size} учасників на $actualTeams команд")
        } else {
            val shuffled = splitter.shuffleList(parsedItems)
            shuffledResult = shuffled
            teamsResult = emptyList()
            resultSeq++
            haptics.snap()
            onRecordHistory(ToolKind.TEAMS, shuffled.joinToString(", "), "Перемішано ${parsedItems.size} позицій")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Команди і списки",
            subtitle = "Чесне жеребкування за Фішером-Єйтсом",
            onBack = onBack,
            actions = {
                if (activePresetId != null && listPresets.any { it.id == activePresetId }) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Видалити пресет",
                            tint = CrimsonSuit
                        )
                    }
                }
                if (teamsResult.isNotEmpty() || shuffledResult.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(formatResultText()))
                            copiedBanner = true
                            haptics.tick()
                        }
                    ) {
                        Icon(
                            imageVector = if (copiedBanner) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Копіювати",
                            tint = if (copiedBanner) EmeraldPulse else BrassGold
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileChip(
                    text = "Поділити на команди",
                    selected = splitIntoTeamsMode,
                    onClick = { splitIntoTeamsMode = true },
                    modifier = Modifier.weight(1f)
                )
                TactileChip(
                    text = "Перемішати список",
                    selected = !splitIntoTeamsMode,
                    onClick = { splitIntoTeamsMode = false },
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = parsedItems.isNotEmpty()) { showSaveDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = TableFeltElevated,
                        border = BorderStroke(1.dp, BrassGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = BrassBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Зберегти список",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrassBright
                            )
                        }
                    }
                }
                items(listPresets, key = { it.id }) { p ->
                    TactileChip(
                        text = p.name,
                        selected = activePresetId == p.id,
                        onClick = {
                            rawParticipants = p.items.joinToString("\n")
                            activePresetId = p.id
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = rawParticipants,
                    onValueChange = { rawParticipants = it },
                    label = { Text("Учасники або пункти (по одному в рядку)") },
                    minLines = 4,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                val previewText = if (splitIntoTeamsMode && parsedItems.isNotEmpty()) {
                    val actualTeams = minOf(teamCount, parsedItems.size).coerceAtLeast(1)
                    val perTeam = (parsedItems.size + actualTeams - 1) / actualTeams
                    "${parsedItems.size} учасників • ~$perTeam у команді"
                } else {
                    "${parsedItems.size} позицій у списку"
                }
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryMuted
                )
            }

            if (splitIntoTeamsMode) {
                FeltCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Кількість команд",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FeltOutlineButton(
                                text = "−",
                                onClick = { if (teamCount > 2) teamCount-- }
                            )
                            Text(
                                text = teamCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = BrassBright
                            )
                            FeltOutlineButton(
                                text = "+",
                                onClick = { if (teamCount < 10) teamCount++ }
                            )
                        }
                    }
                }
            }

            BrassButton(
                text = if (splitIntoTeamsMode) "Розподілити на команди" else "Перемішати список",
                onClick = ::runAction,
                enabled = parsedItems.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = copiedBanner) {
                Text(
                    text = "Результат скопійовано в буфер обміну",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPulse
                )
            }

            AnimatedContent(
                targetState = Triple(resultSeq, teamsResult, shuffledResult),
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "teamsReveal"
            ) { (_, teams, shuffled) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (teams.isNotEmpty()) {
                        teams.forEachIndexed { idx, members ->
                            FeltCard(brassAccent = true) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Команда ${idx + 1} (${members.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrassGold
                                    )
                                    Text(
                                        text = members.joinToString(" • "),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IvoryInk
                                    )
                                }
                            }
                        }
                    }

                    if (shuffled.isNotEmpty()) {
                        FeltCard(brassAccent = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Перемішаний порядок",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGold
                                )
                                shuffled.forEachIndexed { idx, item ->
                                    Text(
                                        text = "${idx + 1}. $item",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IvoryInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = TableFeltSurface,
            title = { Text("Зберегти список", color = IvoryInk) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва списку") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (parsedItems.isNotEmpty()) {
                            val newPreset = SavedPreset(
                                id = "list_${System.currentTimeMillis()}",
                                category = PresetCategory.LIST,
                                name = name.trim().ifEmpty { "Мій список" },
                                items = parsedItems
                            )
                            onSavePreset(newPreset)
                            activePresetId = newPreset.id
                        }
                        showSaveDialog = false
                    }
                ) {
                    Text("Зберегти", color = BrassGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Скасувати", color = IvoryMuted)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        val currentName = listPresets.firstOrNull { it.id == activePresetId }?.name ?: "Список"
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = TableFeltSurface,
            title = { Text("Видалити список?", color = IvoryInk) },
            text = { Text("Пресет «$currentName» буде видалено.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        activePresetId?.let { onDeletePreset(it) }
                        activePresetId = null
                        showDeleteConfirm = false
                    }
                ) {
                    Text("Видалити", color = CrimsonSuit)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Скасувати", color = BrassGold)
                }
            }
        )
    }
}
