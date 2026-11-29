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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.data.HistoryEntry
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterTool by remember { mutableStateOf<ToolKind?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val timeFormatter = remember { SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()) }

    val filtered = remember(history, filterTool) {
        if (filterTool == null) history else history.filter { it.tool == filterTool }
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
                text = "Історія",
                style = MaterialTheme.typography.headlineLarge,
                color = IvoryInk
            )
            if (history.isNotEmpty()) {
                IconButton(onClick = { showClearDialog = true }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = "Очистити історію",
                        tint = CrimsonSuit
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TactileChip(
                    text = "Усі",
                    selected = filterTool == null,
                    onClick = { filterTool = null }
                )
            }
            items(ToolKind.entries) { kind ->
                TactileChip(
                    text = kind.titleUk,
                    selected = filterTool == kind,
                    onClick = { filterTool = kind }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (filtered.isEmpty()) {
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Поки немає записів",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Усі кидки кубиків, оберти колеса, числа та рішення автоматично з'являтимуться тут.",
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
                items(filtered, key = { it.id }) { entry ->
                    FeltCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.tool.titleUk,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassGold
                                    )
                                    Text(
                                        text = timeFormatter.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryMuted
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = entry.primaryResult,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.details.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = entry.details,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "Джерело: ${entry.sourceLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryMuted.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(entry.primaryResult))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Скопіювати",
                                    tint = IvoryMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = TableFeltSurface,
            title = {
                Text("Очистити історію?", color = IvoryInk)
            },
            text = {
                Text(
                    "Усі збережені результати буде видалено з пристрою.",
                    color = IvoryMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    }
                ) {
                    Text("Очистити", color = CrimsonSuit)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Скасувати", color = BrassGold)
                }
            }
        )
    }
}
