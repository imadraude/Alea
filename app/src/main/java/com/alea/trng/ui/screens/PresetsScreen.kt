package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutSmall
import com.alea.trng.ui.theme.TableFeltElevated
import kotlinx.coroutines.launch

@Composable
fun PresetsScreen(
    presets: List<SavedPreset>,
    haptics: HapticsHelper,
    onOpenPreset: (SavedPreset, ToolKind?) -> Unit,
    onSavePreset: (SavedPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCatName by rememberSaveable { mutableStateOf(PresetCategory.WHEEL.name) }
    val selectedCategory = remember(selectedCatName) {
        PresetCategory.entries.firstOrNull { it.name == selectedCatName } ?: PresetCategory.WHEEL
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<SavedPreset?>(null) }
    var menuExpandedId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(presets, selectedCategory) {
        presets.filter { it.category == selectedCategory }
    }

    fun deleteWithUndo(preset: SavedPreset) {
        onDeletePreset(preset.id)
        haptics.tick()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = "Видалено «${preset.name}»",
                actionLabel = "Скасувати",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                onSavePreset(preset)
                haptics.snap()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Пресети",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryInk
                )
                BrassButton(
                    text = "Новий",
                    onClick = { showCreateDialog = true },
                    height = 42.dp,
                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) }
                )
            }

            Spacer(Modifier.height(12.dp))

            AleaSegmentedBar(
                options = PresetCategory.entries.map { it.titleUk },
                selectedIndex = PresetCategory.entries.indexOf(selectedCategory),
                onSelect = { idx ->
                    haptics.tick()
                    selectedCatName = PresetCategory.entries[idx].name
                }
            )

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedCategory to filtered,
                transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(100)) },
                label = "presetsList"
            ) { (cat, list) ->
                if (list.isEmpty()) {
                    FeltCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Поки порожньо",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Натисни «Новий», щоб додати набір у «${cat.titleUk}».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { preset ->
                            FeltCard(
                                onClick = { onOpenPreset(preset, null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IvoryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = formatPresetSummary(preset),
                                            style = if (preset.category == PresetCategory.DICE) {
                                                MonoReadoutSmall
                                            } else {
                                                MaterialTheme.typography.bodyMedium
                                            },
                                            color = IvoryMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingPreset = preset },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Редагувати",
                                            tint = IvoryInk
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpandedId = preset.id },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.MoreVert,
                                                contentDescription = "Інші дії",
                                                tint = IvoryMuted
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpandedId == preset.id,
                                            onDismissRequest = { menuExpandedId = null },
                                            containerColor = TableFeltElevated
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Відкрити", color = IvoryInk) },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.PlayArrow, null, tint = BrassGold)
                                                },
                                                onClick = {
                                                    menuExpandedId = null
                                                    onOpenPreset(preset, null)
                                                }
                                            )
                                            if (preset.category == PresetCategory.LIST) {
                                                DropdownMenuItem(
                                                    text = { Text("У «Команди»", color = IvoryInk) },
                                                    leadingIcon = {
                                                        Icon(Icons.Outlined.Groups, null, tint = BrassGold)
                                                    },
                                                    onClick = {
                                                        menuExpandedId = null
                                                        onOpenPreset(preset, ToolKind.TEAMS)
                                                    }
                                                )
                                                if (preset.items.size >= 2) {
                                                    DropdownMenuItem(
                                                        text = { Text("У «Колесо»", color = IvoryInk) },
                                                        leadingIcon = {
                                                            Icon(Icons.Outlined.DonutLarge, null, tint = BrassGold)
                                                        },
                                                        onClick = {
                                                            menuExpandedId = null
                                                            onOpenPreset(preset, ToolKind.WHEEL)
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("У «Рішення»", color = IvoryInk) },
                                                    leadingIcon = {
                                                        Icon(Icons.Outlined.Psychology, null, tint = BrassGold)
                                                    },
                                                    onClick = {
                                                        menuExpandedId = null
                                                        onOpenPreset(preset, ToolKind.DECISION)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Дублювати", color = IvoryInk) },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.ContentCopy, null, tint = IvoryMuted)
                                                },
                                                onClick = {
                                                    menuExpandedId = null
                                                    onSavePreset(
                                                        preset.copy(
                                                            id = "copy_${System.currentTimeMillis()}",
                                                            name = "${preset.name} (копія)"
                                                        )
                                                    )
                                                    haptics.snap()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Видалити", color = CrimsonSuit) },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.DeleteOutline, null, tint = CrimsonSuit)
                                                },
                                                onClick = {
                                                    menuExpandedId = null
                                                    deleteWithUndo(preset)
                                                }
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showCreateDialog || editingPreset != null) {
        val target = editingPreset
        PresetEditorDialog(
            initialPreset = target,
            initialCategory = target?.category ?: selectedCategory,
            onDismiss = {
                showCreateDialog = false
                editingPreset = null
            },
            onSave = { preset ->
                onSavePreset(preset)
                selectedCatName = preset.category.name
                showCreateDialog = false
                editingPreset = null
                haptics.snap()
            }
        )
    }
}

private fun formatPresetSummary(preset: SavedPreset): String {
    return when (preset.category) {
        PresetCategory.DICE -> {
            var ruleTag = ""
            val parts = preset.items.mapNotNull { token ->
                when {
                    token.startsWith("RULE:") -> {
                        val r = token.removePrefix("RULE:")
                        ruleTag = when (r) {
                            "ADVANTAGE" -> " (перевага)"
                            "DISADVANTAGE" -> " (завада)"
                            "DROP_LOWEST" -> " (без мін.)"
                            "EXPLODING" -> " (вибух!)"
                            else -> ""
                        }
                        null
                    }
                    token.startsWith("MOD:") -> {
                        val m = token.removePrefix("MOD:").toIntOrNull() ?: 0
                        if (m > 0) "+$m" else if (m < 0) "$m" else null
                    }
                    token.contains(":") -> {
                        val (d, c) = token.split(":")
                        val label = if (d == "DF") "dF" else d.lowercase()
                        "${c}${label}"
                    }
                    else -> null
                }
            }
            (parts.joinToString(" + ") + ruleTag).ifEmpty { "Набір кубиків" }
        }
        PresetCategory.WHEEL -> {
            val formatted = preset.items.mapIndexed { i, item ->
                val w = preset.weights.getOrElse(i) { 1 }
                if (w > 1) "$item ×$w" else item
            }
            "${ukCount(preset.items.size, "позиція", "позиції", "позицій")}: ${formatted.joinToString(", ")}"
        }
        else -> "${ukCount(preset.items.size, "позиція", "позиції", "позицій")}: ${preset.items.joinToString(", ")}"
    }
}

@Composable
private fun PresetEditorDialog(
    initialPreset: SavedPreset?,
    initialCategory: PresetCategory,
    onDismiss: () -> Unit,
    onSave: (SavedPreset) -> Unit
) {
    val isEditing = initialPreset != null
    var category by remember { mutableStateOf(initialCategory) }
    var name by remember { mutableStateOf(initialPreset?.name.orEmpty()) }
    var rawItems by remember {
        mutableStateOf(
            when {
                initialPreset != null && initialPreset.category == PresetCategory.DICE ->
                    formatPresetSummary(initialPreset)
                initialPreset != null ->
                    initialPreset.items.joinToString("\n")
                initialCategory == PresetCategory.DICE -> "2d6 + 1d20"
                else -> "Варіант 1\nВаріант 2\nВаріант 3"
            }
        )
    }

    val diceParse = remember(category, rawItems) {
        if (category == PresetCategory.DICE) parseDiceFormulaStrict(rawItems) else null
    }
    val listItems = remember(category, rawItems) {
        if (category != PresetCategory.DICE) {
            rawItems.lines().map { it.trim() }.filter { it.isNotEmpty() }
        } else emptyList()
    }

    val minRequired = if (category == PresetCategory.WHEEL) 2 else 1
    val validationError: String? = when (category) {
        PresetCategory.DICE -> diceParse?.error
        PresetCategory.WHEEL -> if (listItems.size < 2) "Колесу потрібно щонайменше 2 сектори" else null
        PresetCategory.LIST -> if (listItems.isEmpty()) "Додай хоча б один пункт" else null
    }
    val canSave = validationError == null && (
        (category == PresetCategory.DICE && diceParse?.tokens?.isNotEmpty() == true) ||
            (category != PresetCategory.DICE && listItems.size >= minRequired)
        )

    AleaDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Редагувати пресет" else "Новий пресет",
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryInk
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isEditing) {
                    AleaSegmentedBar(
                        options = PresetCategory.entries.map { it.titleUk },
                        selectedIndex = PresetCategory.entries.indexOf(category),
                        onSelect = { idx ->
                            val cat = PresetCategory.entries[idx]
                            category = cat
                            rawItems = if (cat == PresetCategory.DICE) {
                                "2d6 + 1d20"
                            } else {
                                "Варіант 1\nВаріант 2\nВаріант 3"
                            }
                        }
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва") },
                    singleLine = true,
                    colors = aleaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawItems,
                    onValueChange = { rawItems = it },
                    label = {
                        Text(
                            if (category == PresetCategory.DICE) "Формула (напр. 2d6 + 1d8 + 3)"
                            else "Пункти (по одному в рядку)"
                        )
                    },
                    isError = validationError != null,
                    supportingText = {
                        val helper = validationError ?: when (category) {
                            PresetCategory.DICE -> "Розпізнано: ${diceParse?.preview.orEmpty()}"
                            else -> ukCount(listItems.size, "пункт", "пункти", "пунктів")
                        }
                        Text(
                            text = helper,
                            color = if (validationError != null) CrimsonSuit else IvoryMuted
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    colors = aleaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val cleanName = name.trim().ifEmpty { "Мій пресет" }
                    val items = if (category == PresetCategory.DICE) {
                        diceParse?.tokens.orEmpty()
                    } else {
                        listItems
                    }
                    if (items.isNotEmpty()) {
                        onSave(
                            SavedPreset(
                                id = initialPreset?.id ?: "custom_${System.currentTimeMillis()}",
                                category = category,
                                name = cleanName,
                                items = items,
                                weights = if (category == PresetCategory.WHEEL) initialPreset?.weights.orEmpty().take(items.size) else emptyList()
                            )
                        )
                    }
                }
            ) {
                Text("Зберегти", color = if (canSave) BrassGold else IvoryMuted.copy(alpha = 0.45f))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = IvoryMuted)
            }
        }
    )
}

private data class DiceParseResult(
    val tokens: List<String>,
    val preview: String,
    val error: String?
)

private fun parseDiceFormulaStrict(input: String): DiceParseResult {
    val cleaned = input.replace(" ", "")
    if (cleaned.isEmpty()) {
        return DiceParseResult(emptyList(), "", "Введи формулу, напр. 2d6 + 3")
    }
    val tokenRegex = Regex("([+-]?)(\\d*)d(f|\\d+)|([+-]?)(\\d+)", RegexOption.IGNORE_CASE)
    val allowedSides = setOf(4, 6, 8, 10, 12, 20, 100)
    val tokens = mutableListOf<String>()
    val previewParts = mutableListOf<String>()
    var mod = 0
    var cursor = 0
    var totalDice = 0

    for (m in tokenRegex.findAll(cleaned)) {
        if (m.range.first != cursor) {
            return DiceParseResult(emptyList(), "", "Не зрозумів частину «${cleaned.substring(cursor, m.range.first)}»")
        }
        val sidesStr = m.groups[3]?.value
        if (sidesStr != null) {
            val sign = m.groups[1]?.value.orEmpty()
            if (sign == "-") {
                return DiceParseResult(emptyList(), "", "Кількість кубиків не може бути від'ємною")
            }
            val countStr = m.groups[2]?.value.orEmpty()
            val count = if (countStr.isEmpty()) 1 else countStr.toIntOrNull() ?: 0
            if (sidesStr.equals("f", ignoreCase = true)) {
                if (count <= 0) {
                    return DiceParseResult(emptyList(), "", "Кількість кубиків має бути ≥ 1")
                }
                totalDice += count
                if (totalDice > 24) {
                    return DiceParseResult(emptyList(), "", "Максимум 24 кубики в одному наборі")
                }
                tokens.add("DF:$count")
                previewParts.add("${count}dF")
            } else {
                val sides = sidesStr.toIntOrNull() ?: 0
                if (sides !in allowedSides) {
                    return DiceParseResult(emptyList(), "", "Підтримуються грані: d4, d6, d8, d10, d12, d20, d100, dF")
                }
                if (count <= 0) {
                    return DiceParseResult(emptyList(), "", "Кількість кубиків має бути ≥ 1")
                }
                totalDice += count
                if (totalDice > 24) {
                    return DiceParseResult(emptyList(), "", "Максимум 24 кубики в одному наборі")
                }
                tokens.add("D$sides:$count")
                previewParts.add("${count}d$sides")
            }
        } else {
            val sign = m.groups[4]?.value.orEmpty()
            val num = m.groups[5]?.value?.toIntOrNull() ?: 0
            mod += if (sign == "-") -num else num
        }
        cursor = m.range.last + 1
    }
    if (cursor != cleaned.length) {
        return DiceParseResult(emptyList(), "", "Не зрозумів частину «${cleaned.substring(cursor)}»")
    }
    if (tokens.isEmpty()) {
        return DiceParseResult(emptyList(), "", "Додай хоча б один кубик (напр. 2d6)")
    }
    tokens.add("MOD:$mod")
    val preview = buildString {
        append(previewParts.joinToString(" + "))
        if (mod > 0) append(" + $mod")
        else if (mod < 0) append(" - ${-mod}")
    }
    return DiceParseResult(tokens, preview, null)
}
