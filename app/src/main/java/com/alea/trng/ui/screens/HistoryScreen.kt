package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.data.AppStorage
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.HistoryEntry
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.UkLocale
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.copyToClipboard
import com.alea.trng.ui.components.formatUk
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

private data class TallySummary(
    val labelLeft: String,
    val countLeft: Int,
    val colorLeft: Color,
    val labelRight: String,
    val countRight: Int,
    val colorRight: Color,
    val note: String? = null
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    haptics: HapticsHelper,
    onClearHistory: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onRestoreEntry: (HistoryEntry) -> Unit,
    onOpenTool: (ToolKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val searchFocus = remember { FocusRequester() }

    var filterToolName by rememberSaveable { mutableStateOf<String?>(null) }
    val filterTool = remember(filterToolName) {
        filterToolName?.let { n -> ToolKind.entries.firstOrNull { it.name == n } }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var copiedId by remember { mutableStateOf<Long?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val timeOnlyFmt = remember { SimpleDateFormat("HH:mm", UkLocale) }
    val dateHeaderFmt = remember { SimpleDateFormat("d MMMM", UkLocale) }
    val dateYearHeaderFmt = remember { SimpleDateFormat("d MMMM yyyy", UkLocale) }

    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1200)
            copiedId = null
        }
    }

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(80)
            runCatching { searchFocus.requestFocus() }
        }
    }

    val countsByTool = remember(history) {
        history.groupingBy { it.tool }.eachCount()
    }

    val filtered = remember(history, filterTool, query) {
        val q = query.trim().lowercase(UkLocale)
        history.filter { entry ->
            val matchesTool = filterTool == null || entry.tool == filterTool
            val matchesQuery = q.isEmpty() ||
                entry.primaryResult.lowercase(UkLocale).contains(q) ||
                entry.details.lowercase(UkLocale).contains(q) ||
                entry.tool.titleUk.lowercase(UkLocale).contains(q)
            matchesTool && matchesQuery
        }
    }

    val todayKey = remember(history.firstOrNull()?.timestampMs) {
        val cal = Calendar.getInstance()
        Triple(cal.get(Calendar.YEAR), cal.get(Calendar.DAY_OF_YEAR), cal.get(Calendar.HOUR_OF_DAY))
    }

    val groupedByDate = remember(filtered, todayKey) {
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
                y == todayYear -> dateHeaderFmt.format(Date(entry.timestampMs))
                else -> dateYearHeaderFmt.format(Date(entry.timestampMs))
            }
        }
    }

    val tally = remember(filterTool, filtered) {
        when (filterTool) {
            ToolKind.COIN -> {
                var heads = 0
                var tails = 0
                val batchRegex = Regex("Орел:\\s*(\\d+)\\s*•\\s*Решка:\\s*(\\d+)")
                for (entry in filtered) {
                    when (entry.primaryResult) {
                        "Орел" -> heads++
                        "Решка" -> tails++
                        else -> {
                            val m = batchRegex.find(entry.primaryResult)
                            if (m != null) {
                                heads += m.groupValues[1].toIntOrNull() ?: 0
                                tails += m.groupValues[2].toIntOrNull() ?: 0
                            }
                        }
                    }
                }
                if (heads + tails > 0) {
                    TallySummary(
                        labelLeft = "Орел",
                        countLeft = heads,
                        colorLeft = BrassGold,
                        labelRight = "Решка",
                        countRight = tails,
                        colorRight = IvoryMuted,
                        note = "Разом із серіями"
                    )
                } else null
            }
            ToolKind.DECISION -> {
                val yes = filtered.count { it.primaryResult == "Так" }
                val no = filtered.count { it.primaryResult == "Ні" }
                if (yes + no > 0) {
                    TallySummary(
                        labelLeft = "Так",
                        countLeft = yes,
                        colorLeft = EmeraldPulse,
                        labelRight = "Ні",
                        countRight = no,
                        colorRight = CrimsonSuit,
                        note = "Тільки «Так / Ні»"
                    )
                } else null
            }
            else -> null
        }
    }

    fun deleteWithUndo(entry: HistoryEntry) {
        onDeleteEntry(entry.id)
        if (expandedId == entry.id) expandedId = null
        haptics.tick()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = "Запис видалено",
                actionLabel = "Скасувати",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                onRestoreEntry(entry)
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
                                style = MonoReadoutMedium,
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
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Пошук",
                                tint = if (searchOpen) BrassGold else IvoryInk
                            )
                        }
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Очистити історію",
                                tint = CrimsonSuit
                            )
                        }
                    }
                }
            }

            if (history.size >= AppStorage.MAX_HISTORY) {
                Text(
                    text = "Зберігаються останні ${AppStorage.MAX_HISTORY} записів",
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryMuted
                )
                Spacer(Modifier.height(4.dp))
            }

            AnimatedVisibility(visible = searchOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Пошук по результатах або інструменту…") },
                    singleLine = true,
                    colors = aleaTextFieldColors(),
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Очистити пошук",
                                    tint = IvoryMuted
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .focusRequester(searchFocus)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Filter chips with live counts (only non-empty categories)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TactileChip(
                        text = "Усі (${history.size})",
                        selected = filterTool == null,
                        onClick = { filterToolName = null }
                    )
                }
                items(ToolKind.entries.filter { (countsByTool[it] ?: 0) > 0 }) { kind ->
                    TactileChip(
                        text = "${kind.titleUk} (${countsByTool[kind]})",
                        selected = filterTool == kind,
                        onClick = {
                            filterToolName = if (filterTool == kind) null else kind.name
                        }
                    )
                }
            }

            if (tally != null) {
                val total = (tally.countLeft + tally.countRight).coerceAtLeast(1)
                val leftPct = tally.countLeft * 100.0 / total
                val rightPct = 100.0 - leftPct
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TableFeltElevated,
                    border = BorderStroke(1.dp, TableFeltBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${tally.labelLeft}: ${tally.countLeft} (${formatUk("%.0f%%", leftPct)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = tally.colorLeft
                            )
                            Text(
                                text = "${tally.labelRight}: ${tally.countRight} (${formatUk("%.0f%%", rightPct)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = tally.colorRight
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(TableFeltDeep)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(tally.countLeft.toFloat().coerceAtLeast(0.01f))
                                    .background(tally.colorLeft)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(tally.countRight.toFloat().coerceAtLeast(0.01f))
                                    .background(tally.colorRight)
                            )
                        }
                        if (tally.note != null) {
                            Text(
                                text = tally.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryMuted
                            )
                        }
                    }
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
                                "Тут з’являться твої кидки, оберти й рішення."
                            } else {
                                "Спробуй інший фільтр або запит."
                            },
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
                    groupedByDate.forEach { (dateLabel, entries) ->
                        stickyHeader(key = "hdr_$dateLabel") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = TableFeltElevated.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, TableFeltBorder)
                                ) {
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrassGold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        items(entries, key = { it.id }) { entry ->
                            val isExpanded = expandedId == entry.id
                            val isCopied = copiedId == entry.id
                            val dismissState = rememberSwipeToDismissBoxState()

                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = true,
                                onDismiss = { direction ->
                                    if (direction == SwipeToDismissBoxValue.EndToStart) {
                                        deleteWithUndo(entry)
                                    }
                                },
                                backgroundContent = {
                                    val isSwiping = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
                                    val bgColor by animateColorAsState(
                                        targetValue = when {
                                            dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ->
                                                CrimsonSuit.copy(alpha = 0.28f)
                                            isSwiping -> CrimsonSuit.copy(alpha = 0.14f)
                                            else -> Color.Transparent
                                        },
                                        animationSpec = tween(140),
                                        label = "swipeBg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(bgColor)
                                            .padding(end = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        if (isSwiping) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Видалити",
                                                tint = CrimsonSuit
                                            )
                                        }
                                    }
                                }
                            ) {
                                FeltCard(
                                    brassAccent = isExpanded,
                                    onClick = { expandedId = if (isExpanded) null else entry.id },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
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
                                                val displayPrimary = if (isExpanded) {
                                                    entry.primaryResult
                                                } else {
                                                    entry.primaryResult.replace("\n", " • ")
                                                }
                                                Text(
                                                    text = displayPrimary,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = IvoryInk,
                                                    maxLines = if (isExpanded) 12 else 2,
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
                                                    copyToClipboard(
                                                        context = context,
                                                        label = entry.tool.titleUk,
                                                        text = entry.primaryResult,
                                                        sensitive = entry.tool == ToolKind.CRYPTO
                                                    )
                                                    copiedId = entry.id
                                                    haptics.tick()
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                                    contentDescription = "Скопіювати",
                                                    tint = if (isCopied) EmeraldPulse else IvoryMuted,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 10.dp, end = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { deleteWithUndo(entry) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = TableFeltDeep,
                                                    border = BorderStroke(1.dp, CrimsonSuit.copy(alpha = 0.5f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = null,
                                                            tint = CrimsonSuit,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = "Видалити",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = CrimsonSuit
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onOpenTool(entry.tool) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = TableFeltElevated,
                                                    border = BorderStroke(1.dp, BrassMuted)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.OpenInNew,
                                                            contentDescription = null,
                                                            tint = BrassBright,
                                                            modifier = Modifier.size(16.dp)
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
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showClearDialog) {
        AleaDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Очистити всю історію?", color = IvoryInk) },
            text = {
                Text(
                    "Видалити всі ${history.size} записів із пристрою?",
                    color = IvoryMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                        haptics.snap()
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
        ToolKind.FINGERS -> Icons.Outlined.TouchApp
        ToolKind.LOTTERY -> Icons.Outlined.VisibilityOff
        ToolKind.TIMER -> Icons.Outlined.LocalFireDepartment
        ToolKind.LETTERS -> Icons.Outlined.SortByAlpha
        ToolKind.SPINNER -> Icons.Outlined.Explore
    }
}
