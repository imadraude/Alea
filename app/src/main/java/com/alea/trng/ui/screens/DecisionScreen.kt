package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alea.trng.core.DecisionEngine
import com.alea.trng.core.OracleAnswer
import com.alea.trng.core.OracleTone
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltDeep

private enum class DecisionMode(val label: String) {
    YES_NO("Так / Ні"),
    ORACLE("Оракул"),
    CUSTOM("Свій список")
}

@Composable
fun DecisionScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    presets: List<SavedPreset>,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(trng) { DecisionEngine(trng) }
    var mode by remember { mutableStateOf(DecisionMode.YES_NO) }

    var yesNoResult by remember { mutableStateOf<Boolean?>(null) }
    var yesNoStep by remember { mutableStateOf(0) }

    var questionText by remember { mutableStateOf("") }
    var oracleAnswer by remember { mutableStateOf<OracleAnswer?>(null) }
    var oracleStep by remember { mutableStateOf(0) }

    var customOptionsText by remember { mutableStateOf("Випити кави\nПрогулятися\nПочитати книгу\nПодивитися кіно") }
    var customPicked by remember { mutableStateOf<String?>(null) }

    val listPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.LIST || it.category == PresetCategory.WHEEL }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Рішення",
            subtitle = "Випадковий вибір без упередженості",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DecisionMode.entries.forEach { m ->
                    TactileChip(
                        text = m.label,
                        selected = mode == m,
                        onClick = { mode = m },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (mode) {
                DecisionMode.YES_NO -> {
                    Spacer(Modifier.height(8.dp))
                    AnimatedContent(
                        targetState = yesNoStep to yesNoResult,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith fadeOut() },
                        label = "yesNoReveal"
                    ) { (_, ans) ->
                        val border = when (ans) {
                            true -> EmeraldPulse
                            false -> CrimsonSuit
                            null -> BrassGold
                        }
                        Surface(
                            modifier = Modifier.size(204.dp),
                            shape = CircleShape,
                            color = TableFeltDeep,
                            border = BorderStroke(3.dp, border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = when (ans) {
                                        true -> "ТАК"
                                        false -> "НІ"
                                        null -> "?"
                                    },
                                    style = MaterialTheme.typography.displayLarge,
                                    color = when (ans) {
                                        true -> EmeraldPulse
                                        false -> CrimsonSuit
                                        null -> BrassBright
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    BrassButton(
                        text = "Вирішити Так чи Ні",
                        onClick = {
                            val res = engine.flipYesNo()
                            yesNoResult = res
                            yesNoStep++
                            haptics.thud()
                            onRecordHistory(ToolKind.DECISION, if (res) "Так" else "Ні", "Режим Так / Ні")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                DecisionMode.ORACLE -> {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("Твоє питання (необов'язково)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = oracleStep to oracleAnswer,
                                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
                                label = "oracleReveal"
                            ) { (_, ans) ->
                                if (ans == null) {
                                    Text(
                                        text = "Зосередься на питанні й запитай Оракула",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IvoryMuted,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    val color = when (ans.tone) {
                                        OracleTone.POSITIVE -> EmeraldPulse
                                        OracleTone.NEUTRAL -> BrassBright
                                        OracleTone.NEGATIVE -> CrimsonSuit
                                    }
                                    Text(
                                        text = ans.text,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = color,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    BrassButton(
                        text = "Запитати Оракула",
                        onClick = {
                            val ans = engine.askOracle()
                            oracleAnswer = ans
                            oracleStep++
                            haptics.celebrate()
                            val detail = questionText.trim().ifEmpty { "Оракул" }
                            onRecordHistory(ToolKind.DECISION, ans.text, detail)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                DecisionMode.CUSTOM -> {
                    if (listPresets.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(listPresets, key = { it.id }) { p ->
                                TactileChip(
                                    text = p.name,
                                    selected = false,
                                    onClick = { customOptionsText = p.items.joinToString("\n") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customOptionsText,
                        onValueChange = { customOptionsText = it },
                        label = { Text("Варіанти (по одному в рядку)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (customPicked != null) {
                        FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = customPicked.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BrassBright,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    BrassButton(
                        text = "Обрати випадковий варіант",
                        onClick = {
                            val items = customOptionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            val picked = engine.pickFromList(items, 1).firstOrNull()
                            if (picked != null) {
                                customPicked = picked
                                haptics.celebrate()
                                onRecordHistory(ToolKind.DECISION, picked, "Із ${items.size} варіантів")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
