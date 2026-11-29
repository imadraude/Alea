package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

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
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(DecisionMode.YES_NO) }

    var yesNoResult by remember { mutableStateOf<Boolean?>(null) }
    var yesCount by remember { mutableIntStateOf(0) }
    var noCount by remember { mutableIntStateOf(0) }
    var isFlippingYesNo by remember { mutableStateOf(false) }
    val medallionRotY = remember { Animatable(0f) }

    var questionText by remember { mutableStateOf("") }
    var oracleAnswer by remember { mutableStateOf<OracleAnswer?>(null) }
    var oracleStep by remember { mutableIntStateOf(0) }
    var isConsultingOracle by remember { mutableStateOf(false) }
    val rippleProgress = remember { Animatable(0f) }

    var quickAddOption by remember { mutableStateOf("") }
    var customOptionsText by remember { mutableStateOf("Випити кави\nПрогулятися\nПочитати книгу\nПодивитися кіно") }
    var customPicked by remember { mutableStateOf<String?>(null) }
    var isCyclingCustom by remember { mutableStateOf(false) }

    val listPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.LIST || it.category == PresetCategory.WHEEL }
    }

    fun addQuickOption() {
        val clean = quickAddOption.trim()
        if (clean.isEmpty()) return
        customOptionsText = if (customOptionsText.isBlank()) clean else "$customOptionsText\n$clean"
        quickAddOption = ""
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
                    FeltCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Так", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                                Text(yesCount.toString(), style = MaterialTheme.typography.headlineMedium, color = EmeraldPulse)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Усього", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                                Text((yesCount + noCount).toString(), style = MaterialTheme.typography.headlineMedium, color = IvoryInk)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Ні", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                                Text(noCount.toString(), style = MaterialTheme.typography.headlineMedium, color = CrimsonSuit)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    val rot = medallionRotY.value
                    val norm = ((rot % 360f) + 360f) % 360f
                    val showingFront = norm < 90f || norm > 270f
                    val spinProgress = (rot % 720f) / 720f
                    val lift = 1f + sin(spinProgress * Math.PI).toFloat() * 0.12f

                    val border = when {
                        isFlippingYesNo -> BrassGold
                        yesNoResult == true -> EmeraldPulse
                        yesNoResult == false -> CrimsonSuit
                        else -> BrassGold
                    }
                    Surface(
                        modifier = Modifier
                            .size(204.dp)
                            .graphicsLayer {
                                rotationY = rot
                                scaleX = lift
                                scaleY = lift
                                cameraDistance = 12f * density
                            }
                            .clip(CircleShape)
                            .clickable(enabled = !isFlippingYesNo) {
                                scope.launch {
                                    isFlippingYesNo = true
                                    haptics.snap()
                                    val res = engine.flipYesNo()
                                    val start = medallionRotY.value
                                    medallionRotY.animateTo(
                                        targetValue = start + 720f,
                                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                                    )
                                    yesNoResult = res
                                    if (res) yesCount++ else noCount++
                                    haptics.thud()
                                    onRecordHistory(ToolKind.DECISION, if (res) "Так" else "Ні", "Режим Так / Ні")
                                    isFlippingYesNo = false
                                }
                            },
                        shape = CircleShape,
                        color = TableFeltDeep,
                        border = BorderStroke(3.dp, border)
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                rotationY = if (showingFront) 0f else 180f
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isFlippingYesNo -> "•••"
                                    yesNoResult == true -> "ТАК"
                                    yesNoResult == false -> "НІ"
                                    else -> "?"
                                },
                                style = MaterialTheme.typography.displayLarge,
                                color = when {
                                    isFlippingYesNo -> BrassBright
                                    yesNoResult == true -> EmeraldPulse
                                    yesNoResult == false -> CrimsonSuit
                                    else -> BrassBright
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    BrassButton(
                        text = "Вирішити Так чи Ні",
                        enabled = !isFlippingYesNo,
                        onClick = {
                            scope.launch {
                                isFlippingYesNo = true
                                haptics.snap()
                                val res = engine.flipYesNo()
                                val start = medallionRotY.value
                                medallionRotY.animateTo(
                                    targetValue = start + 720f,
                                    animationSpec = tween(560, easing = FastOutSlowInEasing)
                                )
                                yesNoResult = res
                                if (res) yesCount++ else noCount++
                                haptics.thud()
                                onRecordHistory(ToolKind.DECISION, if (res) "Так" else "Ні", "Режим Так / Ні")
                                isFlippingYesNo = false
                            }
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
                                .height(196.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isConsultingOracle) {
                                Canvas(modifier = Modifier.size(160.dp)) {
                                    val p = rippleProgress.value
                                    val maxR = size.minDimension / 2f
                                    listOf(0f, 0.33f, 0.66f).forEach { offset ->
                                        val wave = (p + offset) % 1f
                                        drawCircle(
                                            color = BrassGold.copy(alpha = (1f - wave) * 0.7f),
                                            radius = maxR * wave,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                                Text(
                                    text = "Оракул міркує…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassBright
                                )
                            } else {
                                AnimatedContent(
                                    targetState = oracleStep to oracleAnswer,
                                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.88f)) togetherWith fadeOut() },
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
                    }

                    BrassButton(
                        text = "Запитати Оракула",
                        enabled = !isConsultingOracle,
                        onClick = {
                            scope.launch {
                                isConsultingOracle = true
                                haptics.tick()
                                rippleProgress.snapTo(0f)
                                rippleProgress.animateTo(1f, tween(420))
                                val ans = engine.askOracle()
                                oracleAnswer = ans
                                oracleStep++
                                isConsultingOracle = false
                                haptics.celebrate()
                                val detail = questionText.trim().ifEmpty { "Оракул" }
                                onRecordHistory(ToolKind.DECISION, ans.text, detail)
                            }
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickAddOption,
                            onValueChange = { quickAddOption = it },
                            label = { Text("Швидко додати варіант") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addQuickOption() }),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = quickAddOption.trim().isNotEmpty()) { addQuickOption() },
                            shape = RoundedCornerShape(12.dp),
                            color = BrassGold
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Додати", tint = TableFeltDeep)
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
                        FeltCard(brassAccent = !isCyclingCustom, elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = customPicked.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (isCyclingCustom) IvoryMuted else BrassBright,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    BrassButton(
                        text = "Обрати випадковий варіант",
                        enabled = !isCyclingCustom,
                        onClick = {
                            val items = customOptionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            if (items.isEmpty()) return@BrassButton
                            scope.launch {
                                isCyclingCustom = true
                                repeat(7) { idx ->
                                    customPicked = items[idx % items.size]
                                    haptics.tick()
                                    delay(65)
                                }
                                val picked = engine.pickFromList(items, 1).firstOrNull()
                                if (picked != null) {
                                    customPicked = picked
                                    haptics.celebrate()
                                    onRecordHistory(ToolKind.DECISION, picked, "Із ${items.size} варіантів")
                                }
                                isCyclingCustom = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
