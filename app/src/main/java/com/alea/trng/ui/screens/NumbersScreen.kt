package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.copyToClipboard
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumbersScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var minText by rememberSaveable { mutableStateOf("1") }
    var maxText by rememberSaveable { mutableStateOf("100") }
    var count by rememberSaveable { mutableIntStateOf(1) }
    var uniqueOnly by rememberSaveable { mutableStateOf(true) }
    var sorted by rememberSaveable { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Int>>(emptyList()) }
    var resultSeq by remember { mutableIntStateOf(0) }
    var isGenerating by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    val popScale = remember { Animatable(1f) }

    val minVal = minText.trim().toIntOrNull()
    val maxVal = maxText.trim().toIntOrNull()
    val boundsValid = minVal != null && maxVal != null
    val low = if (boundsValid) minOf(minVal!!, maxVal!!) else 1
    val high = if (boundsValid) maxOf(minVal!!, maxVal!!) else 100
    val span = if (boundsValid) (high.toLong() - low.toLong() + 1L) else 0L
    val boundsSwapped = boundsValid && minVal!! > maxVal!!
    val maxAllowedCount = if (uniqueOnly && boundsValid) {
        span.coerceIn(1L, 50L).toInt()
    } else 50

    val validationError: String? = when {
        minVal == null || maxVal == null -> "Введи коректні цілі числа для меж"
        uniqueOnly && count.toLong() > span -> "У діапазоні $low..$high лише $span унікальних чисел"
        else -> null
    }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(1200)
            copiedBanner = false
        }
    }

    fun toggleSign(current: String): String {
        val trimmed = current.trim()
        return when {
            trimmed.startsWith("-") -> trimmed.removePrefix("-")
            trimmed.isEmpty() -> "-"
            else -> "-$trimmed"
        }
    }

    fun generate() {
        if (isGenerating || validationError != null) return
        copiedBanner = false

        scope.launch {
            isGenerating = true
            haptics.snap()

            // Light odometer pause without hammering TRNG 300 times per click
            if (!reducedMotion && count == 1) {
                repeat(4) {
                    results = listOf(trng.nextIntRange(low, high))
                    delay(48)
                }
            }

            val raw = if (uniqueOnly) {
                trng.sampleUnique(low, high, count)
            } else {
                List(count) { trng.nextIntRange(low, high) }
            }
            val finalList = if (sorted) raw.sorted() else raw
            results = finalList
            resultSeq++
            haptics.thud()
            if (!reducedMotion) {
                popScale.snapTo(1.1f)
                popScale.animateTo(1f, animationSpec = AleaMotion.PopSpring)
            }

            val textResult = finalList.joinToString(", ")
            onRecordHistory(
                ToolKind.NUMBERS,
                textResult,
                "Діапазон $low..$high • кількість $count"
            )
            isGenerating = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Числа",
            subtitle = "Rejection sampling • без modulo-зміщення",
            onBack = onBack,
            actions = {
                if (results.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            copyToClipboard(context, "Числа", results.joinToString(", "))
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileChip(
                    text = "1–10",
                    selected = minText == "1" && maxText == "10" && count == 1,
                    onClick = { minText = "1"; maxText = "10"; count = 1; haptics.tick() }
                )
                TactileChip(
                    text = "1–100",
                    selected = minText == "1" && maxText == "100" && count == 1,
                    onClick = { minText = "1"; maxText = "100"; count = 1; haptics.tick() }
                )
                TactileChip(
                    text = "−50…50",
                    selected = minText == "-50" && maxText == "50" && count == 1,
                    onClick = { minText = "-50"; maxText = "50"; count = 1; haptics.tick() }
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
                        haptics.tick()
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
                            AnimatedContent(
                                targetState = results.first(),
                                transitionSpec = {
                                    (slideInVertically(tween(150)) { it / 2 } + fadeIn(tween(150)))
                                        .togetherWith(slideOutVertically(tween(90)) { -it / 2 } + fadeOut(tween(90)))
                                },
                                label = "singleNumber"
                            ) { num ->
                                Text(
                                    text = num.toString(),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (isGenerating) IvoryMuted else BrassBright,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = popScale.value
                                        scaleY = popScale.value
                                    }
                                )
                            }
                        }
                        else -> {
                            var visibleBalls by remember(resultSeq) { mutableIntStateOf(0) }
                            LaunchedEffect(resultSeq) {
                                if (reducedMotion || results.size > 16) {
                                    visibleBalls = results.size
                                } else {
                                    visibleBalls = 0
                                    for (i in 1..results.size) {
                                        visibleBalls = i
                                        delay(42)
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = popScale.value
                                    scaleY = popScale.value
                                }
                            ) {
                                results.forEachIndexed { idx, n ->
                                    AnimatedVisibility(
                                        visible = idx < visibleBalls,
                                        enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.65f, animationSpec = AleaMotion.PopSpring)
                                    ) {
                                        Surface(
                                            shape = if (uniqueOnly && results.size <= 12) CircleShape else RoundedCornerShape(10.dp),
                                            color = TableFeltDeep,
                                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = n.toString(),
                                                    style = MonoReadoutMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                                                    color = BrassBright
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = copiedBanner) {
                        Text(
                            text = "Скопійовано в буфер обміну",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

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
                            isError = minVal == null,
                            colors = aleaTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                TextButton(onClick = { minText = toggleSign(minText) }) {
                                    Text("±", color = BrassGold)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { maxText = it },
                            label = { Text("До") },
                            isError = maxVal == null,
                            colors = aleaTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                TextButton(onClick = { maxText = toggleSign(maxText) }) {
                                    Text("±", color = BrassGold)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = boundsSwapped) {
                        Text(
                            text = "Межі буде автоматично впорядковано: $low…$high",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarn
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Кількість чисел", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (count > 1) { count--; haptics.tick() } },
                                    enabled = count > 1,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Remove, "Менше", tint = if (count > 1) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
                                }
                                Text(
                                    text = count.toString(),
                                    style = MonoReadoutMedium,
                                    color = BrassBright,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { if (count < maxAllowedCount) { count++; haptics.tick() } },
                                    enabled = count < maxAllowedCount,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, "Більше", tint = if (count < maxAllowedCount) BrassGold else IvoryMuted.copy(alpha = 0.35f))
                                }
                            }
                        }
                        Slider(
                            value = count.coerceIn(1, maxAllowedCount).toFloat(),
                            onValueChange = { count = it.toInt().coerceIn(1, maxAllowedCount) },
                            valueRange = 1f..maxAllowedCount.toFloat().coerceAtLeast(1f),
                            enabled = maxAllowedCount > 1,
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
                        AleaSwitch(
                            checked = uniqueOnly,
                            onCheckedChange = {
                                uniqueOnly = it
                                if (it && boundsValid && count > maxAllowedCount) {
                                    count = span.coerceIn(1L, 50L).toInt()
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Відсортувати за зростанням", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                        AleaSwitch(
                            checked = sorted,
                            onCheckedChange = { sorted = it }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonSuit
                )
            }

            BrassButton(
                text = if (count == 1) "Згенерувати число" else "Згенерувати ($count)",
                onClick = ::generate,
                enabled = !isGenerating && validationError == null,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
