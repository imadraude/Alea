package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.data.HistoryEntry
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    onClearHistory: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onOpenTool: (ToolKind) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterTool by remember { mutableStateOf<ToolKind?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var copiedId by remember { mutableStateOf<Long?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val timeOnlyFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateHeaderFmt = remember { SimpleDateFormat("d MMMM", Locale.forLanguageTag("uk-UA")) }

    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1200)
            copiedId = null
        }
    }

    val countsByTool = remember(history) {
        history.groupingBy { it.tool }.eachCount()
    }

    val filtered = remember(history, filterTool, query) {
        val q = query.trim().lowercase()
        history.filter { entry ->
            val matchesTool = filterTool == null || entry.tool == filterTool
            val matchesQuery = q.isEmpty() ||
                entry.primaryResult.lowercase().contains(q) ||
                entry.details.lowercase().contains(q) ||
                entry.tool.titleUk.lowercase().contains(q)
            matchesTool && matchesQuery
        }
    }

    val groupedByDate = remember(filtered) {
        val calNow = Calendar.getInstance()
        val todayDay = calNow.get(Calendar.DAY_OF_YEAR)
        val todayYear = calNow.get(Calendar.YEAR)

        val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yestDay = calYesterday.get(Calendar.DAY_OF_YEAR)
        val yestYear = calYesterday.get(Calendar.YEAR)

        filtered.groupBy { entry ->
            val cal = Calendar.getInstance().apply { timeInMillis = entry.timestampMs }
            val d = cal.get(Calendar.DAY_OF_YEAR)
            val y = cal.get(Calendar.YEAR)
            when {
                y == todayYear && d == todayDay -> "Сьогодні"
                y == yestYear && d == yestDay -> "Вчора"
                else -> dateHeaderFmt.format(Date(entry.timestampMs))
            }
        }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Історія",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryInk
                )
                if (history.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TableFeltElevated)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${history.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGold
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (history.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Пошук",
                            tint = if (searchOpen) BrassGold else IvoryInk
                        )
                    }
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Очистити історію",
                            tint = CrimsonSuit
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Пошук по результатах або інструменту…") },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Очистити пошук")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Filter chips with live counts (only non-empty categories)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TactileChip(
                    text = "Усі (${history.size})",
                    selected = filterTool == null,
                    onClick = { filterTool = null }
                )
            }
            items(ToolKind.entries.filter { (countsByTool[it] ?: 0) > 0 }) { kind ->
                TactileChip(
                    text = "${kind.titleUk} (${countsByTool[kind]})",
                    selected = filterTool == kind,
                    onClick = { filterTool = if (filterTool == kind) null else kind }
                )
            }
        }

        // Quick tally summary when filtered to Coin or Decision
        val summaryBanner = remember(filterTool, filtered) {
            when (filterTool) {
                ToolKind.COIN -> {
                    val heads = filtered.count { it.primaryResult == "Орел" }
                    val tails = filtered.count { it.primaryResult == "Решка" }
                    if (heads + tails > 0) "Поодинокі кидки: Орел $heads • Решка $tails" else null
                }
                ToolKind.DECISION -> {
                    val yes = filtered.count { it.primaryResult == "Так" }
                    val no = filtered.count { it.primaryResult == "Ні" }
                    if (yes + no > 0) "Так / Ні: Так $yes • Ні $no" else null
                }
                else -> null
            }
        }
        if (summaryBanner != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = TableFeltElevated,
                border = BorderStroke(1.dp, TableFeltBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (history.isEmpty()) "Поки немає записів" else "Нічого не знайдено",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (history.isEmpty()) {
                            "Усі кидки кубиків, оберти колеса, числа та рішення автоматично з'являтимуться тут."
                        } else {
                            "Спробуй змінити фільтр або пошуковий запит."
                        },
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
                groupedByDate.forEach { (dateLabel, entries) ->
                    item(key = "hdr_$dateLabel") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(entries, key = { it.id }) { entry ->
                        val isExpanded = expandedId == entry.id
                        val isCopied = copiedId == entry.id

                        FeltCard(
                            brassAccent = isExpanded,
                            onClick = { expandedId = if (isExpanded) null else entry.id },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Tool icon badge
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(TableFeltDeep),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconForTool(entry.tool),
                                            contentDescription = null,
                                            tint = BrassGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.primaryResult,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IvoryInk,
                                            maxLines = if (isExpanded) 10 else 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.details.isNotBlank()) {
                                            Text(
                                                text = entry.details,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = IvoryMuted,
                                                maxLines = if (isExpanded) 10 else 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${entry.tool.titleUk} • ${timeOnlyFmt.format(Date(entry.timestampMs))} • ${entry.sourceLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IvoryMuted.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(entry.primaryResult))
                                            copiedId = entry.id
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                            contentDescription = "Скопіювати",
                                            tint = if (isCopied) EmeraldPulse else IvoryMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeleteEntry(entry.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Видалити запис",
                                            tint = IvoryMuted.copy(alpha = 0.75f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onOpenTool(entry.tool) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = TableFeltElevated,
                                            border = BorderStroke(1.dp, BrassMuted)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.OpenInNew,
                                                    contentDescription = null,
                                                    tint = BrassBright,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Відкрити ${entry.tool.titleUk}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = BrassBright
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
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = TableFeltSurface,
            title = { Text("Очистити всю історію?", color = IvoryInk) },
            text = {
                Text(
                    "Усі ${history.size} збережених результатів буде видалено з пристрою.",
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

private fun iconForTool(tool: ToolKind): ImageVector {
    return when (tool) {
        ToolKind.COIN -> Icons.Outlined.MonetizationOn
        ToolKind.DICE -> Icons.Outlined.Casino
        ToolKind.WHEEL -> Icons.Outlined.DonutLarge
        ToolKind.CARDS -> Icons.Outlined.Style
        ToolKind.NUMBERS -> Icons.Outlined.Pin
        ToolKind.DECISION -> Icons.Outlined.Psychology
        ToolKind.TEAMS -> Icons.Outlined.Groups
        ToolKind.CRYPTO -> Icons.Outlined.Key
    }
}
