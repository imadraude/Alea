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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted

@Composable
fun TeamsScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    presets: List<SavedPreset>,
    initialPreset: SavedPreset?,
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
    var teamsResult by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var shuffledResult by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.category == PresetCategory.LIST && initialPreset.items.isNotEmpty()) {
            rawParticipants = initialPreset.items.joinToString("\n")
        }
    }

    val listPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.LIST }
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
        val items = rawParticipants.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (items.isEmpty()) return

        if (splitIntoTeamsMode) {
            val actualTeams = minOf(teamCount, items.size).coerceAtLeast(1)
            val groups = splitter.splitIntoTeams(items, actualTeams)
            teamsResult = groups
            shuffledResult = emptyList()
            haptics.celebrate()
            val summary = groups.mapIndexed { i, g -> "К${i + 1}: ${g.joinToString(", ")}" }.joinToString(" | ")
            onRecordHistory(ToolKind.TEAMS, summary, "${items.size} учасників на $actualTeams команд")
        } else {
            val shuffled = splitter.shuffleList(items)
            shuffledResult = shuffled
            teamsResult = emptyList()
            haptics.snap()
            onRecordHistory(ToolKind.TEAMS, shuffled.joinToString(", "), "Перемішано ${items.size} позицій")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Команди і списки",
            subtitle = "Чесне жеребкування за Фішером-Єйтсом",
            onBack = onBack,
            actions = {
                if (teamsResult.isNotEmpty() || shuffledResult.isNotEmpty()) {
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(formatResultText())) }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Копіювати",
                            tint = BrassGold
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

            if (listPresets.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(listPresets, key = { it.id }) { p ->
                        TactileChip(
                            text = p.name,
                            selected = false,
                            onClick = { rawParticipants = p.items.joinToString("\n") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = rawParticipants,
                onValueChange = { rawParticipants = it },
                label = { Text("Учасники або пункти (по одному в рядку)") },
                minLines = 4,
                maxLines = 9,
                modifier = Modifier.fillMaxWidth()
            )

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
                modifier = Modifier.fillMaxWidth()
            )

            if (teamsResult.isNotEmpty()) {
                teamsResult.forEachIndexed { idx, members ->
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

            if (shuffledResult.isNotEmpty()) {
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
                        shuffledResult.forEachIndexed { idx, item ->
                            Text(
                                text = "${idx + 1}. $item",
                                style = MaterialTheme.typography.bodyLarge,
                                color = IvoryInk
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}
