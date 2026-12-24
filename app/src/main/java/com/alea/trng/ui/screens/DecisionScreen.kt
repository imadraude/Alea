package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.ShakeToActEffect
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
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
    initialPreset: SavedPreset? = null,
    onOpenInWheel: (List<String>) -> Unit = {},
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(trng) { DecisionEngine(trng) }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var modeName by rememberSaveable {
        mutableStateOf(if (initialPreset != null) DecisionMode.CUSTOM.name else DecisionMode.YES_NO.name)
    }
    val mode = remember(modeName) {
        DecisionMode.entries.firstOrNull { it.name == modeName } ?: DecisionMode.YES_NO
    }

    var yesNoResult by remember { mutableStateOf<Boolean?>(null) }
    var yesCount by rememberSaveable { mutableIntStateOf(0) }
    var noCount by rememberSaveable { mutableIntStateOf(0) }
    var isFlippingYesNo by remember { mutableStateOf(false) }
    val medallionRotY = remember { Animatable(0f) }

    var questionText by rememberSaveable { mutableStateOf("") }
    var oracleAnswer by remember { mutableStateOf<OracleAnswer?>(null) }
    var oracleStep by remember { mutableIntStateOf(0) }
    var isConsultingOracle by remember { mutableStateOf(false) }
    val rippleProgress = remember { Animatable(0f) }

    var quickAddOption by remember { mutableStateOf("") }
    var customOptionsText by rememberSaveable {
        mutableStateOf(
            initialPreset?.items?.joinToString("\n")
                ?: "Випити кави\nПрогулятися\nПочитати книгу\nПодивитися кіно"
        )
    }
    var selectedPresetId by rememberSaveable { mutableStateOf(initialPreset?.id) }
    var customPicked by remember { mutableStateOf<String?>(null) }
    var isCyclingCustom by remember { mutableStateOf(false) }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.items.isNotEmpty()) {
            modeName = DecisionMode.CUSTOM.name
            customOptionsText = initialPreset.items.joinToString("\n")
            selectedPresetId = initialPreset.id
            customPicked = null
        }
    }

    val listPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.LIST || it.category == PresetCategory.WHEEL }
    }

    val parsedCustomItems = remember(customOptionsText) {
        customOptionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun flipYesNo() {
        if (isFlippingYesNo) return
        scope.launch {
            isFlippingYesNo = true
            haptics.snap()
            val res = engine.flipYesNo()
            if (!reducedMotion) {
                val start = medallionRotY.value
                medallionRotY.animateTo(
                    targetValue = start + 720f,
                    animationSpec = tween(560, easing = FastOutSlowInEasing)
                )
            }
            yesNoResult = res
            if (res) yesCount++ else noCount++
            haptics.thud()
            onRecordHistory(ToolKind.DECISION, if (res) "Так" else "Ні", "Режим Так / Ні")
            isFlippingYesNo = false
        }
    }

    fun addQuickOption() {
        val clean = quickAddOption.trim()
        if (clean.isEmpty()) return
        customOptionsText = if (customOptionsText.isBlank()) clean else "$customOptionsText\n$clean"
        selectedPresetId = null
        quickAddOption = ""
        haptics.tick()
    }

    ShakeToActEffect(
        enabled = mode == DecisionMode.YES_NO && !isFlippingYesNo,
        onShake = ::flipYesNo
    )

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
            AleaSegmentedBar(
                options = DecisionMode.entries.map { it.label },
                selectedIndex = DecisionMode.entries.indexOf(mode),
                onSelect = { idx ->
                    haptics.tick()
                    modeName = DecisionMode.entries[idx].name
                }
            )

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
                    val lift = 1f + sin(spinProgress * PI).toFloat() * 0.14f

                    val targetAccent = when {
                        isFlippingYesNo -> BrassGold
                        yesNoResult == true -> EmeraldPulse
                        yesNoResult == false -> CrimsonSuit
                        else -> BrassGold
                    }
                    val accentColor by animateColorAsState(
                        targetValue = targetAccent,
                        animationSpec = tween(260),
                        label = "yesNoAccent"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                .semantics {
                                    contentDescription = "Медальйон Так або Ні"
                                    stateDescription = when {
                                        isFlippingYesNo -> "Обертається"
                                        yesNoResult == true -> "Так"
                                        yesNoResult == false -> "Ні"
                                        else -> "Не обрано"
                                    }
                                }
                                .clickable(
                                    enabled = !isFlippingYesNo,
                                    role = Role.Button,
                                    onClick = ::flipYesNo
                                ),
                            shape = CircleShape,
                            color = TableFeltDeep,
                            border = BorderStroke(3.dp, accentColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brush.radialGradient(
                                            listOf(accentColor.copy(alpha = 0.12f), Color.Transparent)
                                        )
                                    )
                                    .graphicsLayer {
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
                                    color = if (isFlippingYesNo || yesNoResult == null) BrassBright else accentColor
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 126.dp, height = 10.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    BrassButton(
                        text = "Вирішити Так чи Ні",
                        enabled = !isFlippingYesNo,
                        onClick = ::flipYesNo,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                DecisionMode.ORACLE -> {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("Твоє питання (необов'язково)") },
                        singleLine = true,
                        colors = aleaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isConsultingOracle) {
                                Canvas(modifier = Modifier.size(168.dp)) {
                                    val p = rippleProgress.value
                                    val maxR = size.minDimension / 2f
                                    listOf(0f, 0.33f, 0.66f).forEach { offset ->
                                        val wave = (p + offset) % 1f
                                        drawCircle(
                                            color = BrassGold.copy(alpha = (1f - wave) * 0.65f),
                                            radius = maxR * wave,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TableFeltDeep.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = "Оракул міркує…",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrassBright,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                AnimatedContent(
                                    targetState = oracleStep to oracleAnswer,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = tween(240)))
                                            .togetherWith(fadeOut(tween(120)))
                                    },
                                    label = "oracleReveal"
                                ) { (_, ans) ->
                                    if (ans == null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Зосередься на питанні й запитай Оракула",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = IvoryMuted,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "Чесний баланс 1:1:1 — 7 позитивних, 7 нейтральних, 7 негативних",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IvoryMuted.copy(alpha = 0.72f),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        val color = when (ans.tone) {
                                            OracleTone.POSITIVE -> EmeraldPulse
                                            OracleTone.NEUTRAL -> BrassBright
                                            OracleTone.NEGATIVE -> CrimsonSuit
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (questionText.isNotBlank()) {
                                                Text(
                                                    text = "«${questionText.trim()}»",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = IvoryMuted,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2
                                                )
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
                    }

                    BrassButton(
                        text = if (oracleAnswer == null) "Запитати Оракула" else "Запитати ще раз",
                        enabled = !isConsultingOracle,
                        onClick = {
                            scope.launch {
                                isConsultingOracle = true
                                haptics.tick()
                                if (!reducedMotion) {
                                    rippleProgress.snapTo(0f)
                                    rippleProgress.animateTo(1f, tween(920))
                                }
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
                                    selected = selectedPresetId == p.id,
                                    onClick = {
                                        customOptionsText = p.items.joinToString("\n")
                                        selectedPresetId = p.id
                                        customPicked = null
                                        haptics.tick()
                                    }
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
                            colors = aleaTextFieldColors(),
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
                            color = if (quickAddOption.trim().isNotEmpty()) BrassGold else BrassMuted.copy(alpha = 0.35f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Додати", tint = TableFeltDeep)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = customOptionsText,
                            onValueChange = {
                                customOptionsText = it
                                selectedPresetId = null
                            },
                            label = { Text("Варіанти (по одному в рядку)") },
                            minLines = 4,
                            maxLines = 8,
                            colors = aleaTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ukCount(parsedCustomItems.size, "варіант", "варіанти", "варіантів"),
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryMuted
                            )
                            if (customOptionsText.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        customOptionsText = ""
                                        selectedPresetId = null
                                        customPicked = null
                                        haptics.tick()
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Очистити список",
                                        tint = IvoryMuted
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = customPicked != null) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (parsedCustomItems.size >= 2) {
                            FeltOutlineButton(
                                text = "У колесо",
                                onClick = { onOpenInWheel(parsedCustomItems) },
                                brassBorder = true,
                                leadingIcon = {
                                    Icon(Icons.Outlined.DonutLarge, null, modifier = Modifier.size(18.dp))
                                }
                            )
                        }
                        BrassButton(
                            text = "Обрати випадково",
                            enabled = !isCyclingCustom && parsedCustomItems.isNotEmpty(),
                            onClick = {
                                val items = parsedCustomItems
                                if (items.isEmpty()) return@BrassButton
                                scope.launch {
                                    isCyclingCustom = true
                                    if (!reducedMotion && items.size > 1) {
                                        // Shuffle across the full list rather than just the first 7 entries
                                        repeat(7) {
                                            customPicked = items[trng.nextInt(items.size)]
                                            haptics.tick()
                                            delay(65)
                                        }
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
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
