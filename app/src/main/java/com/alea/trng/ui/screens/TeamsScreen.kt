package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TeamSplitter
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.copyToClipboard
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.WheelPalette
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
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
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    var splitIntoTeamsMode by rememberSaveable { mutableStateOf(true) }
    var bulkEditMode by rememberSaveable { mutableStateOf(false) }
    var teamCount by rememberSaveable { mutableIntStateOf(2) }
    var rawParticipants by rememberSaveable {
        mutableStateOf("Олег\nІрина\nМаксим\nСофія\nТарас\nДарина")
    }
    var quickName by remember { mutableStateOf("") }
    var activePresetId by rememberSaveable { mutableStateOf(initialPreset?.id) }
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
    val maxTeams = minOf(10, parsedItems.size.coerceAtLeast(2))
    val effectiveTeamCount = minOf(teamCount, parsedItems.size.coerceAtLeast(1)).coerceAtLeast(1)

    fun addParticipant() {
        val clean = quickName.trim()
        if (clean.isEmpty()) return
        rawParticipants = if (rawParticipants.isBlank()) clean else "$rawParticipants\n$clean"
        activePresetId = null
        quickName = ""
        haptics.tick()
    }

    fun removeParticipantAt(idx: Int) {
        val next = parsedItems.toMutableList()
        if (idx in next.indices) {
            next.removeAt(idx)
            rawParticipants = next.joinToString("\n")
            activePresetId = null
            haptics.tick()
        }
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
            val actualTeams = effectiveTeamCount
            val groups = splitter.splitIntoTeams(parsedItems, actualTeams)
            teamsResult = groups
            shuffledResult = emptyList()
            resultSeq++
            haptics.celebrate()
            val summary = groups.mapIndexed { i, g -> "Команда ${i + 1}: ${g.joinToString(", ")}" }.joinToString("\n")
            onRecordHistory(
                ToolKind.TEAMS,
                summary,
                "${ukCount(parsedItems.size, "учасник", "учасники", "учасників")} • ${ukCount(actualTeams, "команда", "команди", "команд")}"
            )
        } else {
            val shuffled = splitter.shuffleList(parsedItems)
            shuffledResult = shuffled
            teamsResult = emptyList()
            resultSeq++
            haptics.snap()
            onRecordHistory(
                ToolKind.TEAMS,
                shuffled.joinToString(", "),
                "Перемішано ${ukCount(parsedItems.size, "позицію", "позиції", "позицій")}"
            )
        }
    }

    val hasResult = teamsResult.isNotEmpty() || shuffledResult.isNotEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Команди і списки",
            subtitle = "Чесне жеребкування за Фішером-Єйтсом",
            onBack = onBack,
            actions = {
                if (activePresetId != null && listPresets.any { it.id == activePresetId }) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Видалити пресет",
                            tint = CrimsonSuit
                        )
                    }
                }
                if (hasResult) {
                    IconButton(
                        onClick = {
                            copyToClipboard(context, "Команди", formatResultText())
                            copiedBanner = true
                            haptics.tick()
                        },
                        modifier = Modifier.size(48.dp)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AleaSegmentedBar(
                options = listOf("На команди", "Перемішати"),
                selectedIndex = if (splitIntoTeamsMode) 0 else 1,
                onSelect = {
                    splitIntoTeamsMode = (it == 0)
                    haptics.tick()
                }
            )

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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                text = "Зберегти",
                                style = MaterialTheme.typography.labelLarge,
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
                            haptics.tick()
                        }
                    )
                }
            }

            FeltCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (splitIntoTeamsMode) {
                                ukCount(parsedItems.size, "учасник", "учасники", "учасників")
                            } else {
                                ukCount(parsedItems.size, "позиція", "позиції", "позицій")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TactileChip(
                                text = if (bulkEditMode) "Чипами" else "Текстом",
                                selected = bulkEditMode,
                                onClick = { bulkEditMode = !bulkEditMode }
                            )
                            if (parsedItems.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        rawParticipants = ""
                                        activePresetId = null
                                        haptics.tick()
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Очистити список",
                                        tint = IvoryMuted
                                    )
                                }
                            }
                        }
                    }

                    if (bulkEditMode) {
                        OutlinedTextField(
                            value = rawParticipants,
                            onValueChange = {
                                rawParticipants = it
                                activePresetId = null
                            },
                            label = { Text("По одному запису в рядку") },
                            minLines = 4,
                            maxLines = 9,
                            colors = aleaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickName,
                                onValueChange = { quickName = it },
                                label = { Text("Додати учасника або пункт") },
                                singleLine = true,
                                colors = aleaTextFieldColors(),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { addParticipant() }),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = quickName.trim().isNotEmpty()) { addParticipant() },
                                shape = RoundedCornerShape(12.dp),
                                color = if (quickName.trim().isNotEmpty()) BrassGold else BrassMuted.copy(alpha = 0.35f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Додати", tint = TableFeltDeep)
                                }
                            }
                        }

                        if (parsedItems.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                parsedItems.forEachIndexed { idx, name ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TableFeltDeep,
                                        border = BorderStroke(1.dp, TableFeltBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clickable { removeParticipantAt(idx) }
                                                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(WheelPalette[idx % WheelPalette.size])
                                            )
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = IvoryInk
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Видалити $name",
                                                tint = IvoryMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (splitIntoTeamsMode) {
                FeltCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    enabled = teamCount > 2,
                                    onClick = { teamCount--; haptics.tick() }
                                )
                                Text(
                                    text = effectiveTeamCount.toString(),
                                    style = MonoReadoutMedium.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                                    color = BrassBright,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                FeltOutlineButton(
                                    text = "+",
                                    enabled = teamCount < maxTeams,
                                    onClick = { teamCount++; haptics.tick() }
                                )
                            }
                        }
                        if (parsedItems.isNotEmpty()) {
                            val perTeam = (parsedItems.size + effectiveTeamCount - 1) / effectiveTeamCount
                            val note = if (teamCount > parsedItems.size) {
                                "Обмежено до кількості учасників ($effectiveTeamCount)"
                            } else {
                                "Приблизно по $perTeam у команді"
                            }
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryMuted
                            )
                        }
                    }
                }
            }

            BrassButton(
                text = when {
                    splitIntoTeamsMode && teamsResult.isNotEmpty() -> "Перерозподілити команди"
                    splitIntoTeamsMode -> "Розподілити на команди"
                    shuffledResult.isNotEmpty() -> "Перемішати ще раз"
                    else -> "Перемішати список"
                },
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
                    if (reducedMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = AleaMotion.PopSpring))
                            .togetherWith(fadeOut(tween(120)))
                    }
                },
                label = "teamsReveal"
            ) { (_, teams, shuffled) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (teams.isNotEmpty()) {
                        teams.forEachIndexed { idx, members ->
                            val teamColor = WheelPalette[idx % WheelPalette.size]
                            FeltCard(brassAccent = true) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(teamColor)
                                        )
                                        Text(
                                            text = "Команда ${idx + 1} (${members.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrassGold
                                        )
                                    }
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
        val existingPreset = activePresetId?.let { id -> listPresets.firstOrNull { it.id == id } }
        var name by remember { mutableStateOf(existingPreset?.name.orEmpty()) }
        AleaDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Зберегти список", color = IvoryInk) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва списку") },
                    singleLine = true,
                    colors = aleaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (parsedItems.isNotEmpty()) {
                            val id = existingPreset?.id ?: "list_${System.currentTimeMillis()}"
                            val saved = SavedPreset(
                                id = id,
                                category = PresetCategory.LIST,
                                name = name.trim().ifEmpty { "Мій список" },
                                items = parsedItems
                            )
                            onSavePreset(saved)
                            activePresetId = saved.id
                            haptics.snap()
                        }
                        showSaveDialog = false
                    }
                ) {
                    Text(if (existingPreset != null) "Оновити" else "Зберегти", color = BrassGold)
                }
            },
            dismissButton = {
                Row {
                    if (existingPreset != null) {
                        TextButton(
                            onClick = {
                                if (parsedItems.isNotEmpty()) {
                                    val saved = SavedPreset(
                                        id = "list_${System.currentTimeMillis()}",
                                        category = PresetCategory.LIST,
                                        name = name.trim().ifEmpty { "Мій список" },
                                        items = parsedItems
                                    )
                                    onSavePreset(saved)
                                    activePresetId = saved.id
                                    haptics.snap()
                                }
                                showSaveDialog = false
                            }
                        ) {
                            Text("Як новий", color = BrassBright)
                        }
                    }
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text("Скасувати", color = IvoryMuted)
                    }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        val currentName = listPresets.firstOrNull { it.id == activePresetId }?.name ?: "Список"
        AleaDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Видалити список?", color = IvoryInk) },
            text = { Text("Пресет «$currentName» буде видалено.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        activePresetId?.let { onDeletePreset(it) }
                        activePresetId = null
                        showDeleteConfirm = false
                        haptics.tick()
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
