package com.alea.trng.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumbersScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("100") }
    var count by remember { mutableIntStateOf(1) }
    var uniqueOnly by remember { mutableStateOf(true) }
    var sorted by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Int>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun generate() {
        val min = minText.trim().toIntOrNull()
        val max = maxText.trim().toIntOrNull()
        if (min == null || max == null) {
            errorMsg = "Введи коректні цілі числа для меж"
            return
        }
        val low = minOf(min, max)
        val high = maxOf(min, max)
        val span = high.toLong() - low.toLong() + 1L
        if (uniqueOnly && count.toLong() > span) {
            errorMsg = "У діапазоні $low..$high лише $span унікальних чисел"
            return
        }
        errorMsg = null
        val raw = if (uniqueOnly) {
            trng.sampleUnique(low, high, count)
        } else {
            List(count) { trng.nextIntRange(low, high) }
        }
        val finalList = if (sorted) raw.sorted() else raw
        results = finalList
        haptics.thud()
        val textResult = finalList.joinToString(", ")
        onRecordHistory(
            ToolKind.NUMBERS,
            textResult,
            "Діапазон $low..$high • кількість $count"
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Числа",
            subtitle = "Rejection sampling • без modulo-зміщення",
            onBack = onBack,
            actions = {
                if (results.isNotEmpty()) {
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(results.joinToString(", "))) }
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
            // Quick presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileChip(
                    text = "1–10",
                    selected = minText == "1" && maxText == "10" && count == 1,
                    onClick = { minText = "1"; maxText = "10"; count = 1 }
                )
                TactileChip(
                    text = "1–100",
                    selected = minText == "1" && maxText == "100" && count == 1,
                    onClick = { minText = "1"; maxText = "100"; count = 1 }
                )
                TactileChip(
                    text = "1–1000",
                    selected = minText == "1" && maxText == "1000" && count == 1,
                    onClick = { minText = "1"; maxText = "1000"; count = 1 }
                )
                TactileChip(
                    text = "Лото 6 із 45",
                    selected = minText == "1" && maxText == "45" && count == 6 && uniqueOnly,
                    onClick = {
                        minText = "1"
                        maxText = "45"
                        count = 6
                        uniqueOnly = true
                        sorted = true
                    }
                )
            }

            // Result card
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        results.isEmpty() -> {
                            Text(
                                text = "—",
                                style = MaterialTheme.typography.displayLarge,
                                color = IvoryMuted
                            )
                            Text(
                                text = "Натисни кнопку для генерації",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted
                            )
                        }
                        results.size == 1 -> {
                            Text(
                                text = results.first().toString(),
                                style = MaterialTheme.typography.displayLarge,
                                color = BrassBright
                            )
                        }
                        else -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                results.forEach { n ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TableFeltDeep,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = n.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrassBright,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Range and count controls
            FeltCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it },
                            label = { Text("Від") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { maxText = it },
                            label = { Text("До") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Кількість чисел", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                            Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = BrassGold)
                        }
                        Slider(
                            value = count.toFloat(),
                            onValueChange = { count = it.toInt().coerceIn(1, 50) },
                            valueRange = 1f..50f,
                            colors = SliderDefaults.colors(
                                thumbColor = BrassGold,
                                activeTrackColor = BrassGold,
                                inactiveTrackColor = TableFeltElevated
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Без повторень", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                        Switch(
                            checked = uniqueOnly,
                            onCheckedChange = { uniqueOnly = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TableFeltDeep,
                                checkedTrackColor = BrassGold,
                                uncheckedThumbColor = IvoryMuted,
                                uncheckedTrackColor = TableFeltDeep,
                                uncheckedBorderColor = TableFeltBorder
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Відсортувати за зростанням", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                        Switch(
                            checked = sorted,
                            onCheckedChange = { sorted = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TableFeltDeep,
                                checkedTrackColor = BrassGold,
                                uncheckedThumbColor = IvoryMuted,
                                uncheckedTrackColor = TableFeltDeep,
                                uncheckedBorderColor = TableFeltBorder
                            )
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonSuit
                )
            }

            BrassButton(
                text = if (count == 1) "Згенерувати число" else "Згенерувати ($count)",
                onClick = ::generate,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
