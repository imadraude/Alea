package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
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
    val density = LocalDensity.current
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
    var recentYesNo by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var isFlippingYesNo by remember { mutableStateOf(false) }

    val flipProgress = remember { Animatable(0f) }
    val settleProgress = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(1f) }
    var spinStart by remember { mutableFloatStateOf(0f) }
    var spinEnd by remember { mutableFloatStateOf(0f) }
    var inFlight by remember { mutableStateOf(false) }
    var currentDeg by remember { mutableFloatStateOf(0f) }
    var tiltZPeak by remember { mutableFloatStateOf(0f) }

    var questionText by rememberSaveable { mutableStateOf("") }
    var oracleAnswer by remember { mutableStateOf<OracleAnswer?>(null) }
    var oracleStep by remember { mutableIntStateOf(0) }
    var isConsultingOracle by remember { mutableStateOf(false) }
    val oracleWave = remember { Animatable(0f) }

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

    fun flipYesNo(extraPower: Int = 0) {
        if (isFlippingYesNo) return
        scope.launch {
            isFlippingYesNo = true
            haptics.snap()
            val res = engine.flipYesNo()
            val targetMod = if (res) 0f else 180f

            if (reducedMotion) {
                currentDeg = targetMod
                yesNoResult = res
                inFlight = false
                flipProgress.snapTo(0f)
                settleProgress.snapTo(1f)
                haptics.thud()
            } else {
                val startMod = ((currentDeg % 360f) + 360f) % 360f
                val delta = (targetMod - startMod + 360f) % 360f
                spinStart = startMod
                spinEnd = startMod + (5 + extraPower.coerceIn(0, 2)) * 360f + delta
                tiltZPeak = (trng.nextDouble().toFloat() * 2f - 1f) * 11f
                inFlight = true
                settleProgress.snapTo(1f)
                rippleProgress.snapTo(1f)
                flipProgress.snapTo(0f)
                flipProgress.animateTo(1f, tween(700 + extraPower * 90, easing = LinearEasing))
                // Commit result right at impact so the medallion & shockwave never flash '?' during settle
                currentDeg = targetMod
                yesNoResult = res
                inFlight = false
                haptics.thud()
                launch {
                    rippleProgress.snapTo(0f)
                    rippleProgress.animateTo(1f, tween(480, easing = LinearEasing))
                }
                settleProgress.snapTo(0f)
                settleProgress.animateTo(1f, tween(340, easing = LinearEasing))
            }

            if (res) yesCount++ else noCount++
            recentYesNo = (listOf(res) + recentYesNo).take(10)
            onRecordHistory(ToolKind.DECISION, if (res) "Так" else "Ні", "Так / Ні")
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
        onShake = { flipYesNo(1) }
    )

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Рішення",
            subtitle = "Так/Ні, Оракул або твій список",
            onBack = onBack,
            actions = {
                if (mode == DecisionMode.YES_NO && (yesCount + noCount > 0)) {
                    IconButton(
                        onClick = {
                            yesCount = 0
                            noCount = 0
                            yesNoResult = null
                            recentYesNo = emptyList()
                            haptics.tick()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Скинути лічильник",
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Так", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                                    Text(yesCount.toString(), style = MaterialTheme.typography.headlineMedium, color = EmeraldPulse)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Усього", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                                    Text((yesCount + noCount).toString(), style = MaterialTheme.typography.headlineMedium, color = IvoryInk)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Ні", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                                    Text(noCount.toString(), style = MaterialTheme.typography.headlineMedium, color = CrimsonSuit)
                                }
                            }
                            if (recentYesNo.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    recentYesNo.forEach { v ->
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (v) EmeraldPulse else CrimsonSuit)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3D Medallion Toss Stage
                    val t = flipProgress.value
                    val b = settleProgress.value
                    val decay = (1f - b).pow(2)
                    val angle = if (inFlight) {
                        val ease = 1f - (1f - t).toDouble().pow(1.65).toFloat()
                        spinStart + (spinEnd - spinStart) * ease
                    } else {
                        currentDeg + (if (b < 1f) sin(b * PI * 3.0).toFloat() * decay * 22f else 0f)
                    }
                    val heightDp = when {
                        inFlight -> 4f * t * (1f - t) * 92f
                        b < 1f -> abs(sin(b * PI * 2.0)).toFloat() * decay * 14f
                        else -> 0f
                    }
                    val hNorm = (heightDp / 96f).coerceIn(0f, 1f)
                    val tiltZ = when {
                        inFlight -> sin(t * PI).toFloat() * tiltZPeak
                        b < 1f -> sin(b * PI * 2.0).toFloat() * decay * 5f
                        else -> 0f
                    }
                    val rad = angle * (PI / 180.0)
                    val cosT = cos(rad).toFloat()
                    val sinT = sin(rad).toFloat()
                    val absCos = abs(cosT)
                    val showYesFace = when {
                        yesNoResult == null && !inFlight -> null
                        else -> cosT >= 0f
                    }
                    val accentColor = when (showYesFace) {
                        true -> EmeraldPulse
                        false -> CrimsonSuit
                        null -> BrassGold
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(292.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val rip = rippleProgress.value
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .align(Alignment.BottomCenter)
                        ) {
                            val cx = size.width / 2f
                            val baseY = size.height - 28.dp.toPx()
                            val sw = 150.dp.toPx() * (1f + hNorm * 0.3f)
                            val sh = 24.dp.toPx() * (0.45f + 0.55f * absCos) * (1f + hNorm * 0.45f)
                            val sa = (0.5f - hNorm * 0.28f).coerceIn(0.14f, 0.5f)
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Black.copy(alpha = sa), Color.Transparent),
                                    center = Offset(cx, baseY),
                                    radius = sw * 0.58f
                                ),
                                topLeft = Offset(cx - sw / 2f, baseY - sh / 2f),
                                size = Size(sw, sh)
                            )
                            if (rip < 1f) {
                                val alpha = (1f - rip).pow(1.6f)
                                val rx = 64.dp.toPx() + rip * 88.dp.toPx()
                                val ry = 13.dp.toPx() + rip * 20.dp.toPx()
                                drawOval(
                                    color = accentColor.copy(alpha = 0.65f * alpha),
                                    topLeft = Offset(cx - rx, baseY - ry),
                                    size = Size(rx * 2f, ry * 2f),
                                    style = Stroke(width = 2.4.dp.toPx() * (1f - rip * 0.45f))
                                )
                            }
                        }

                        val ty = with(density) { -heightDp.dp.toPx() }
                        val edgeHalf = with(density) { 6.dp.toPx() }
                        val scalePersp = 1f + hNorm * 0.25f

                        Box(
                            modifier = Modifier
                                .padding(bottom = 22.dp)
                                .size(176.dp)
                                .zIndex(2f)
                                .graphicsLayer {
                                    translationY = ty
                                    scaleX = scalePersp
                                    scaleY = scalePersp
                                    rotationZ = tiltZ
                                }
                                .semantics {
                                    contentDescription = "Медальйон Так або Ні. Натисни або свайпни вгору."
                                    stateDescription = when {
                                        isFlippingYesNo -> "Обертається"
                                        yesNoResult == true -> "Так"
                                        yesNoResult == false -> "Ні"
                                        else -> "Не підкидалось"
                                    }
                                }
                                .clickable(
                                    enabled = !isFlippingYesNo,
                                    role = Role.Button,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { flipYesNo(0) }
                                )
                                .pointerInput(isFlippingYesNo) {
                                    var dragSum = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { dragSum = 0f },
                                        onVerticalDrag = { _, d -> dragSum += d },
                                        onDragEnd = {
                                            if (!isFlippingYesNo && dragSum < -40f) {
                                                flipYesNo(((-dragSum) / 150f).toInt().coerceIn(0, 2))
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DecisionMedallion3D(
                                faceYes = showYesFace,
                                absCos = absCos,
                                sinT = sinT,
                                edgeHalf = edgeHalf,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Text(
                        text = when {
                            isFlippingYesNo -> "Підкидаю…"
                            yesNoResult == true -> "ТАК"
                            yesNoResult == false -> "НІ"
                            else -> "Натисни або свайпни вгору"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = when {
                            isFlippingYesNo || yesNoResult == null -> IvoryMuted
                            yesNoResult == true -> EmeraldPulse
                            else -> CrimsonSuit
                        }
                    )

                    BrassButton(
                        text = if (yesNoResult == null) "Підкинути" else "Ще раз",
                        enabled = !isFlippingYesNo,
                        onClick = { flipYesNo(0) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                DecisionMode.ORACLE -> {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("Твоє питання (необов’язково)") },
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
                                    val p = oracleWave.value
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
                                        text = "Думаю…",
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
                                                text = "Загадай питання і натисни кнопку",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = IvoryMuted,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "По 7 відповідей кожного типу",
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
                        text = if (oracleAnswer == null) "Запитати" else "Спитати ще раз",
                        enabled = !isConsultingOracle,
                        onClick = {
                            scope.launch {
                                isConsultingOracle = true
                                haptics.tick()
                                if (!reducedMotion) {
                                    oracleWave.snapTo(0f)
                                    oracleWave.animateTo(1f, tween(860))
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
                            label = { Text("Додати варіант") },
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
                                    Icon(Icons.Outlined.DeleteOutline, "Очистити список", tint = IvoryMuted)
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
                            text = "Обрати",
                            enabled = !isCyclingCustom && parsedCustomItems.isNotEmpty(),
                            onClick = {
                                val items = parsedCustomItems
                                if (items.isEmpty()) return@BrassButton
                                scope.launch {
                                    isCyclingCustom = true
                                    if (!reducedMotion && items.size > 1) {
                                        repeat(6) {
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

@Composable
private fun DecisionMedallion3D(
    faceYes: Boolean?,
    absCos: Float,
    sinT: Float,
    edgeHalf: Float,
    modifier: Modifier = Modifier
) {
    val edgeShift = sinT * edgeHalf
    val faceY = edgeShift * 0.65f
    val backY = -edgeShift * 0.85f
    val accent = when (faceYes) {
        true -> EmeraldPulse
        false -> CrimsonSuit
        null -> BrassGold
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (abs(sinT) > 0.04f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val ry = (r * absCos).coerceAtLeast(1f)
                val edgeBrush = Brush.horizontalGradient(
                    listOf(BrassMuted, BrassGold, BrassBright, BrassGold, Color(0xFF5D4B28))
                )
                val slices = 14
                for (i in 0..slices) {
                    val f = i.toFloat() / slices
                    val sliceY = backY + (faceY - backY) * f
                    drawOval(
                        brush = edgeBrush,
                        topLeft = Offset(cx - r, cy + sliceY - ry),
                        size = Size(r * 2f, ry * 2f)
                    )
                }
            }
        }

        if (absCos > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = faceY
                        scaleY = absCos.coerceAtLeast(0.02f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val innerFill = when (faceYes) {
                        true -> Brush.radialGradient(listOf(Color(0xFF174534), Color(0xFF0A1D16)), center, r)
                        false -> Brush.radialGradient(listOf(Color(0xFF4B1E21), Color(0xFF1D0D0F)), center, r)
                        null -> Brush.radialGradient(listOf(Color(0xFF282419), Color(0xFF11100B)), center, r)
                    }
                    drawCircle(
                        brush = Brush.linearGradient(listOf(BrassBright, accent, BrassMuted, accent)),
                        radius = r,
                        center = center
                    )
                    drawCircle(brush = innerFill, radius = r * 0.87f, center = center)

                    // Subtle engraved ticks around the medallion rim
                    for (deg in 0 until 360 step 15) {
                        val a = Math.toRadians(deg.toDouble())
                        val len = if (deg % 45 == 0) 0.77f else 0.82f
                        drawLine(
                            color = accent.copy(alpha = 0.55f),
                            start = Offset(center.x + (r * len * cos(a)).toFloat(), center.y + (r * len * sin(a)).toFloat()),
                            end = Offset(center.x + (r * 0.855f * cos(a)).toFloat(), center.y + (r * 0.855f * sin(a)).toFloat()),
                            strokeWidth = if (deg % 45 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Crisp geometric emblem above the word
                    when (faceYes) {
                        true -> {
                            val check = Path().apply {
                                moveTo(center.x - r * 0.24f, center.y - r * 0.14f)
                                lineTo(center.x - r * 0.06f, center.y + r * 0.04f)
                                lineTo(center.x + r * 0.26f, center.y - r * 0.28f)
                            }
                            drawPath(check, color = EmeraldPulse, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))
                        }
                        false -> {
                            val d = r * 0.18f
                            val cyShift = center.y - r * 0.12f
                            drawLine(CrimsonSuit, Offset(center.x - d, cyShift - d), Offset(center.x + d, cyShift + d), 4.5.dp.toPx(), StrokeCap.Round)
                            drawLine(CrimsonSuit, Offset(center.x + d, cyShift - d), Offset(center.x - d, cyShift + d), 4.5.dp.toPx(), StrokeCap.Round)
                        }
                        null -> {
                            drawCircle(
                                color = BrassGold.copy(alpha = 0.45f),
                                radius = r * 0.42f,
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }

                    // Sweeping specular light
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.15f + abs(sinT) * 0.2f), Color.Transparent),
                            start = Offset(0f, center.y - r * 0.5f + r * sinT * 0.6f),
                            end = Offset(size.width, center.y + r * 0.4f + r * sinT * 0.6f)
                        ),
                        radius = r * 0.87f,
                        center = center
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (faceYes == null) 0.dp else 30.dp),
                    contentAlignment = if (faceYes == null) Alignment.Center else Alignment.BottomCenter
                ) {
                    Text(
                        text = when (faceYes) {
                            true -> "ТАК"
                            false -> "НІ"
                            null -> "?"
                        },
                        style = if (faceYes == null) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge,
                        color = if (faceYes == null) BrassBright else accent
                    )
                }
            }
        }
    }
}
