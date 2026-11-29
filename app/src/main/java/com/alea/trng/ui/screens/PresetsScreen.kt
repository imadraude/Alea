package com.alea.trng.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltSurface

@Composable
fun PresetsScreen(
    presets: List<SavedPreset>,
    onOpenPreset: (SavedPreset) -> Unit,
    onSavePreset: (SavedPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(PresetCategory.WHEEL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<SavedPreset?>(null) }
    var pendingDelete by remember { mutableStateOf<SavedPreset?>(null) }

    val filtered = remember(presets, selectedCategory) {
        presets.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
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
                height = 40.dp,
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) }
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetCategory.entries.forEach { cat ->
                TactileChip(
                    text = cat.titleUk,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (filtered.isEmpty()) {
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Поки порожньо",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Натисни «Новий», щоб зберегти власний набір для категорії «${selectedCategory.titleUk}».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryMuted
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { preset ->
                    FeltCard(
                        onClick = { onOpenPreset(preset) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onOpenPreset(preset) }) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Відкрити",
                                    tint = BrassGold
                                )
                            }
                            IconButton(onClick = { editingPreset = preset }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Редагувати",
                                    tint = IvoryInk
                                )
                            }
                            IconButton(onClick = { pendingDelete = preset }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Видалити",
                                    tint = CrimsonSuit.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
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
                selectedCategory = preset.category
                showCreateDialog = false
                editingPreset = null
            }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = TableFeltSurface,
            title = { Text("Видалити пресет?", color = IvoryInk) },
            text = { Text("Пресет «${toDelete.name}» буде видалено.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePreset(toDelete.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Видалити", color = CrimsonSuit)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Скасувати", color = BrassGold)
                }
            }
        )
    }
}

private fun formatPresetSummary(preset: SavedPreset): String {
    return when (preset.category) {
        PresetCategory.DICE -> {
            val parts = preset.items.mapNotNull { token ->
                when {
                    token.startsWith("MOD:") -> {
                        val m = token.removePrefix("MOD:").toIntOrNull() ?: 0
                        if (m > 0) "+$m" else if (m < 0) "$m" else null
                    }
                    token.contains(":") -> {
                        val (d, c) = token.split(":")
                        "${c}${d.lowercase()}"
                    }
                    else -> null
                }
            }
            parts.joinToString(" + ").ifEmpty { "Набір кубиків" }
        }
        else -> "${preset.items.size} позицій: ${preset.items.joinToString(", ")}"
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TableFeltSurface,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PresetCategory.entries.forEach { cat ->
                            TactileChip(
                                text = cat.titleUk,
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    rawItems = if (cat == PresetCategory.DICE) {
                                        "2d6 + 1d20"
                                    } else {
                                        "Варіант 1\nВаріант 2\nВаріант 3"
                                    }
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва") },
                    singleLine = true,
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
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = name.trim().ifEmpty { "Мій пресет" }
                    val items = if (category == PresetCategory.DICE) {
                        parseDiceFormulaTokens(rawItems)
                    } else {
                        rawItems.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    }
                    if (items.isNotEmpty()) {
                        onSave(
                            SavedPreset(
                                id = initialPreset?.id ?: "custom_${System.currentTimeMillis()}",
                                category = category,
                                name = cleanName,
                                items = items
                            )
                        )
                    }
                }
            ) {
                Text("Зберегти", color = BrassGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = IvoryMuted)
            }
        }
    )
}

private fun parseDiceFormulaTokens(input: String): List<String> {
    val tokens = mutableListOf<String>()
    var mod = 0
    val regex = Regex("([+-]?\\s*\\d*)d(\\d+)|([+-]?\\s*\\d+)", RegexOption.IGNORE_CASE)
    val cleaned = input.replace(" ", "")
    for (m in regex.findAll(cleaned)) {
        val sidesStr = m.groups[2]?.value
        if (sidesStr != null) {
            val count = m.groups[1]?.value?.replace("+", "")?.toIntOrNull() ?: 1
            val sides = sidesStr.toIntOrNull() ?: 6
            val dieName = when (sides) {
                4 -> "D4"
                6 -> "D6"
                8 -> "D8"
                10 -> "D10"
                12 -> "D12"
                20 -> "D20"
                100 -> "D100"
                else -> "D6"
            }
            if (count > 0) tokens.add("$dieName:$count")
        } else {
            val num = m.groups[3]?.value?.replace("+", "")?.toIntOrNull() ?: 0
            mod += num
        }
    }
    if (tokens.isEmpty()) tokens.add("D6:2")
    tokens.add("MOD:$mod")
    return tokens
}
