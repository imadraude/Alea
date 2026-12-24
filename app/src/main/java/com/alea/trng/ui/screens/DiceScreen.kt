package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alea.trng.core.DiceEngine
import com.alea.trng.core.DiceRollResult
import com.alea.trng.core.DiceSpec
import com.alea.trng.core.DieRoll
import com.alea.trng.core.DieType
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.ShakeToActEffect
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private const val MAX_TOTAL_DICE = 24

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiceScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    presets: List<SavedPreset>,
    initialPreset: SavedPreset?,
    onSavePreset: (SavedPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(trng) { DiceEngine(trng) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    val counts = remember {
        mutableStateMapOf<DieType, Int>().apply {
            DieType.entries.forEach { put(it, 0) }
            put(DieType.D6, 2)
        }
    }
    var modifierVal by rememberSaveable { mutableIntStateOf(0) }
    var activePresetId by rememberSaveable { mutableStateOf(initialPreset?.id) }
    var lastResult by remember { mutableStateOf<DiceRollResult?>(null) }
    var isRolling by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tumbleAnim = remember { Animatable(0f) }
    val settleScale = remember { Animatable(1f) }

    fun loadPreset(preset: SavedPreset) {
        DieType.entries.forEach { counts[it] = 0 }
        var mod = 0
        var total = 0
        for (token in preset.items) {
            if (token.startsWith("MOD:")) {
                mod = token.removePrefix("MOD:").toIntOrNull() ?: 0
            } else if (token.contains(":")) {
                val (dStr, cStr) = token.split(":")
                val type = DieType.entries.firstOrNull { it.name == dStr }
                val cnt = (cStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                if (type != null && cnt > 0 && total < MAX_TOTAL_DICE) {
                    val clamped = minOf(cnt, MAX_TOTAL_DICE - total)
                    counts[type] = clamped
                    total += clamped
                }
            }
        }
        if (counts.values.sum() == 0) counts[DieType.D6] = 2
        modifierVal = mod
        activePresetId = preset.id
    }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.category == PresetCategory.DICE) {
            loadPreset(initialPreset)
        }
    }

    val dicePresets = remember(presets) {
        presets.filter { it.category == PresetCategory.DICE }
    }

    val totalDiceCount = counts.values.sum()
    val activeSpecs = DieType.entries.filter { (counts[it] ?: 0) > 0 }

    fun rollDice() {
        if (isRolling) return
        val specs = DieType.entries.mapNotNull { t ->
            val c = counts[t] ?: 0
            if (c > 0) DiceSpec(t, c) else null
        }
        if (specs.isEmpty()) return

        scope.launch {
            isRolling = true
            haptics.snap()

            if (!reducedMotion) {
                launch {
                    tumbleAnim.snapTo(0f)
                    tumbleAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                }
                repeat(6) {
                    lastResult = engine.roll(specs, modifierVal)
                    delay(70)
                }
            }

            val res = engine.roll(specs, modifierVal)
            lastResult = res
            haptics.thud()
            if (!reducedMotion) {
                settleScale.snapTo(1.16f)
                settleScale.animateTo(1f, animationSpec = AleaMotion.PopSpring)
            }
            val breakdown = res.rolls.joinToString(", ") { "${it.type.label}:${it.value}" }
            onRecordHistory(
                ToolKind.DICE,
                "Сума: ${res.total}",
                "${res.formulaText()} ($breakdown)"
            )
            isRolling = false
        }
    }

    ShakeToActEffect(enabled = !isRolling && totalDiceCount > 0, onShake = ::rollDice)

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Кубики",
            subtitle = "d4–d100 • струсни телефон, щоб кинути",
            onBack = onBack,
            actions = {
                if (activePresetId != null && dicePresets.any { it.id == activePresetId }) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Видалити пресет",
                            tint = CrimsonSuit
                        )
                    }
                }
                IconButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdd,
                        contentDescription = "Зберегти пресет",
                        tint = BrassGold
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSaveDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = TableFeltElevated,
                        border = BorderStroke(1.dp, BrassGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = BrassBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Зберегти",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrassBright
                            )
                        }
                    }
                }
                items(dicePresets, key = { it.id }) { preset ->
                    TactileChip(
                        text = preset.name,
                        selected = activePresetId == preset.id,
                        onClick = {
                            haptics.tick()
                            loadPreset(preset)
                        }
                    )
                }
            }

            // Tray result display
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val res = lastResult
                    if (res == null) {
                        Text(
                            text = buildFormulaPreview(counts, modifierVal),
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrassBright
                        )
                        Text(
                            text = "Налаштуй грані нижче або струсни телефон",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    } else {
                        AnimatedContent(
                            targetState = if (isRolling) "…" else res.total.toString(),
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                                    .togetherWith(fadeOut(tween(90)))
                            },
                            label = "diceTotal"
                        ) { textTotal ->
                            Text(
                                text = textTotal,
                                style = MaterialTheme.typography.displayLarge,
                                color = if (isRolling) IvoryMuted else BrassBright
                            )
                        }

                        // Group breakdown (e.g. "2d6: 3+5  •  1d20: 14  •  +3")
                        val groupedSummary = buildGroupBreakdown(res)
                        Text(
                            text = groupedSummary,
                            style = MonoReadoutMedium,
                            color = IvoryMuted
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            res.rolls.forEachIndexed { idx, dieRoll ->
                                val phase = ((tumbleAnim.value * 1.35f) - idx * 0.06f).coerceIn(0f, 1f)
                                val hopPx = if (isRolling) {
                                    -sin(phase * Math.PI).toFloat() * with(density) { 18.dp.toPx() }
                                } else 0f
                                val shadowScale = if (isRolling) {
                                    (1f - sin(phase * Math.PI).toFloat() * 0.35f).coerceIn(0.55f, 1f)
                                } else 1f
                                val rot = if (isRolling) {
                                    (phase * 360f) * if (idx % 2 == 0) 1f else -1f
                                } else 0f

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    DieVisualCard(
                                        roll = dieRoll,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .graphicsLayer {
                                                rotationZ = rot
                                                translationY = hopPx
                                                scaleX = settleScale.value
                                                scaleY = settleScale.value
                                            }
                                            .semantics {
                                                contentDescription = "${dieRoll.type.label}: ${dieRoll.value}"
                                            }
                                    )
                                    // Contact shadow on felt table
                                    Box(
                                        modifier = Modifier
                                            .size(width = (36f * shadowScale).dp, height = 4.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.28f * shadowScale))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Die picker chips (tap to add 1)
            FeltCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Додати грані",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Text(
                            text = "$totalDiceCount / $MAX_TOTAL_DICE",
                            style = MonoReadoutMedium,
                            color = if (totalDiceCount >= MAX_TOTAL_DICE) BrassBright else IvoryMuted
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DieType.entries.forEach { type ->
                            val c = counts[type] ?: 0
                            TactileChip(
                                text = if (c > 0) "${c}${type.label}" else "+ ${type.label}",
                                selected = c > 0,
                                enabled = totalDiceCount < MAX_TOTAL_DICE || c > 0,
                                onClick = {
                                    if (totalDiceCount < MAX_TOTAL_DICE) {
                                        counts[type] = c + 1
                                        activePresetId = null
                                        haptics.tick()
                                    }
                                }
                            )
                        }
                    }

                    // Full-size 48dp steppers for active dice types — eliminates accidental + taps
                    AnimatedVisibility(visible = activeSpecs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeSpecs.forEach { type ->
                                val c = counts[type] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TableFeltDeep.copy(alpha = 0.6f))
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${type.label} (${type.sides} граней)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IvoryInk
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                counts[type] = maxOf(0, c - 1)
                                                activePresetId = null
                                                haptics.tick()
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Remove,
                                                contentDescription = "Прибрати ${type.label}",
                                                tint = IvoryInk
                                            )
                                        }
                                        Text(
                                            text = c.toString(),
                                            style = MonoReadoutMedium,
                                            color = BrassBright,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (totalDiceCount < MAX_TOTAL_DICE) {
                                                    counts[type] = c + 1
                                                    activePresetId = null
                                                    haptics.tick()
                                                }
                                            },
                                            enabled = totalDiceCount < MAX_TOTAL_DICE,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = "Додати ${type.label}",
                                                tint = if (totalDiceCount < MAX_TOTAL_DICE) BrassGold else IvoryMuted.copy(alpha = 0.35f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Modifier stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Модифікатор",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IvoryInk
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FeltOutlineButton(
                                text = "−",
                                enabled = modifierVal > -20,
                                onClick = {
                                    modifierVal--
                                    activePresetId = null
                                    haptics.tick()
                                }
                            )
                            Text(
                                text = if (modifierVal >= 0) "+$modifierVal" else "$modifierVal",
                                style = MonoReadoutMedium,
                                color = BrassGold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            FeltOutlineButton(
                                text = "+",
                                enabled = modifierVal < 50,
                                onClick = {
                                    modifierVal++
                                    activePresetId = null
                                    haptics.tick()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeltOutlineButton(
                    text = "Скинути",
                    onClick = {
                        DieType.entries.forEach { counts[it] = 0 }
                        counts[DieType.D6] = 2
                        modifierVal = 0
                        activePresetId = null
                        lastResult = null
                        haptics.tick()
                    }
                )
                BrassButton(
                    text = "Кинути ${buildFormulaPreview(counts, modifierVal)}",
                    onClick = ::rollDice,
                    enabled = totalDiceCount > 0 && !isRolling,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf(buildFormulaPreview(counts, modifierVal)) }
        AleaDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Зберегти набір кубиків", color = IvoryInk) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва пресета") },
                    singleLine = true,
                    colors = aleaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = totalDiceCount > 0,
                    onClick = {
                        val tokens = mutableListOf<String>()
                        DieType.entries.forEach { t ->
                            val c = counts[t] ?: 0
                            if (c > 0) tokens.add("${t.name}:$c")
                        }
                        tokens.add("MOD:$modifierVal")
                        val newPreset = SavedPreset(
                            id = "dice_${System.currentTimeMillis()}",
                            category = PresetCategory.DICE,
                            name = name.trim().ifEmpty { "Мій набір" },
                            items = tokens
                        )
                        onSavePreset(newPreset)
                        activePresetId = newPreset.id
                        showSaveDialog = false
                        haptics.snap()
                    }
                ) {
                    Text("Зберегти", color = BrassGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Скасувати", color = IvoryMuted)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        val currentName = dicePresets.firstOrNull { it.id == activePresetId }?.name ?: "Набір"
        AleaDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Видалити пресет?", color = IvoryInk) },
            text = { Text("Пресет «$currentName» буде видалено.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        activePresetId?.let { onDeletePreset(it) }
                        activePresetId = null
                        showDeleteConfirm = false
                        haptics.tick()
                    }
                ) {
                    Text("Видалити", color = CrimsonSuit)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Скасувати", color = BrassGold)
                }
            }
        )
    }
}

private fun buildGroupBreakdown(res: DiceRollResult): String {
    val grouped = res.rolls.groupBy { it.type }
    val parts = grouped.entries.map { (type, rolls) ->
        if (rolls.size == 1) {
            "${type.label}: ${rolls.first().value}"
        } else {
            val sum = rolls.sumOf { it.value }
            "${rolls.size}${type.label}: $sum (${rolls.joinToString("+") { it.value.toString() }})"
        }
    }.toMutableList()
    if (res.modifier > 0) parts.add("+${res.modifier}")
    else if (res.modifier < 0) parts.add("${res.modifier}")
    return parts.joinToString(" • ")
}

@Composable
private fun DieVisualCard(
    roll: DieRoll,
    modifier: Modifier = Modifier
) {
    // Classic crit highlights reserved for d20 and d100 so d6 stays visually calm
    val isCritMax = (roll.type == DieType.D20 || roll.type == DieType.D100) && roll.value == roll.type.sides
    val isCritMin = roll.type == DieType.D20 && roll.value == 1
    val strokeColor = when {
        isCritMax -> BrassBright
        isCritMin -> CrimsonSuit
        else -> BrassGold
    }
    val facetColor = strokeColor.copy(alpha = 0.24f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val pad = 4.dp.toPx()

            when (roll.type) {
                DieType.D6 -> {
                    drawRoundRect(
                        color = TableFeltElevated,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                    drawD6Pips(roll.value, w, h, strokeColor)
                }
                DieType.D4 -> {
                    val top = Offset(cx, pad)
                    val br = Offset(w - pad, h - pad)
                    val bl = Offset(pad, h - pad)
                    val p = Path().apply {
                        moveTo(top.x, top.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                    }
                    drawPath(p, color = TableFeltElevated)
                    drawLine(facetColor, top, Offset(cx, h - pad), 1.dp.toPx())
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D8 -> {
                    val top = Offset(cx, pad)
                    val right = Offset(w - pad * 1.4f, cy)
                    val bottom = Offset(cx, h - pad)
                    val left = Offset(pad * 1.4f, cy)
                    val p = Path().apply {
                        moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close()
                    }
                    drawPath(p, color = TableFeltElevated)
                    drawLine(facetColor, left, right, 1.dp.toPx())
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D10 -> {
                    val top = Offset(cx, pad)
                    val right = Offset(w - pad, h * 0.42f)
                    val bottom = Offset(cx, h - pad)
                    val left = Offset(pad, h * 0.42f)
                    val p = Path().apply {
                        moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close()
                    }
                    drawPath(p, color = TableFeltElevated)
                    drawLine(facetColor, top, Offset(cx, h * 0.64f), 1.dp.toPx())
                    drawLine(facetColor, left, Offset(cx, h * 0.64f), 1.dp.toPx())
                    drawLine(facetColor, right, Offset(cx, h * 0.64f), 1.dp.toPx())
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D12 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    val outer = polygonPath(cx, cy, r, 5)
                    val inner = polygonPath(cx, cy, r * 0.56f, 5)
                    drawPath(outer, color = TableFeltElevated)
                    drawPath(inner, color = facetColor, style = Stroke(width = 1.dp.toPx()))
                    drawPath(outer, color = strokeColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D20 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    val outer = Array(6) { i ->
                        val a = Math.toRadians((i * 60 - 90).toDouble())
                        Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
                    }
                    val inner = Array(3) { i ->
                        val a = Math.toRadians((i * 120 - 90).toDouble())
                        Offset(cx + (r * 0.6f * cos(a)).toFloat(), cy + (r * 0.6f * sin(a)).toFloat())
                    }
                    val outerPath = Path().apply {
                        moveTo(outer[0].x, outer[0].y)
                        for (i in 1..5) lineTo(outer[i].x, outer[i].y)
                        close()
                    }
                    val innerPath = Path().apply {
                        moveTo(inner[0].x, inner[0].y)
                        lineTo(inner[1].x, inner[1].y)
                        lineTo(inner[2].x, inner[2].y)
                        close()
                    }
                    drawPath(outerPath, color = if (isCritMax) BrassGold.copy(alpha = 0.22f) else TableFeltElevated)
                    drawPath(innerPath, color = facetColor, style = Stroke(width = 1.1.dp.toPx()))
                    drawLine(facetColor, outer[0], inner[0], 1.dp.toPx())
                    drawLine(facetColor, outer[1], inner[0], 1.dp.toPx())
                    drawLine(facetColor, outer[5], inner[0], 1.dp.toPx())
                    drawLine(facetColor, outer[2], inner[1], 1.dp.toPx())
                    drawLine(facetColor, outer[4], inner[2], 1.dp.toPx())
                    drawPath(outerPath, color = strokeColor, style = Stroke(width = 2.dp.toPx()))
                }
                DieType.D100 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    drawCircle(color = if (isCritMax) BrassGold.copy(alpha = 0.22f) else TableFeltElevated, radius = r, center = Offset(cx, cy))
                    drawCircle(color = facetColor, radius = r * 0.78f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = strokeColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.9.dp.toPx()))
                }
            }
        }
        if (roll.type != DieType.D6) {
            Text(
                text = roll.value.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    isCritMax -> BrassBright
                    isCritMin -> CrimsonSuit
                    else -> IvoryInk
                },
                modifier = Modifier.padding(top = if (roll.type == DieType.D4) 10.dp else 0.dp)
            )
        }
    }
}

private fun DrawScope.drawD6Pips(
    value: Int,
    w: Float,
    h: Float,
    color: Color
) {
    val l = w * 0.29f
    val c = w * 0.50f
    val r = w * 0.71f
    val t = h * 0.29f
    val m = h * 0.50f
    val b = h * 0.71f
    val pipR = 3.2.dp.toPx()
    val pts = when (value) {
        1 -> listOf(Offset(c, m))
        2 -> listOf(Offset(l, t), Offset(r, b))
        3 -> listOf(Offset(l, t), Offset(c, m), Offset(r, b))
        4 -> listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
        5 -> listOf(Offset(l, t), Offset(r, t), Offset(c, m), Offset(l, b), Offset(r, b))
        else -> listOf(Offset(l, t), Offset(r, t), Offset(l, m), Offset(r, m), Offset(l, b), Offset(r, b))
    }
    pts.forEach { drawCircle(color = color, radius = pipR, center = it) }
}

private fun polygonPath(cx: Float, cy: Float, r: Float, sides: Int): Path {
    val path = Path()
    for (i in 0 until sides) {
        val angle = Math.toRadians((i * (360.0 / sides) - 90.0))
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun buildFormulaPreview(counts: Map<DieType, Int>, mod: Int): String {
    val parts = DieType.entries.mapNotNull { t ->
        val c = counts[t] ?: 0
        if (c > 0) "${c}${t.label}" else null
    }.joinToString(" + ").ifEmpty { "0" }
    return when {
        mod > 0 -> "$parts + $mod"
        mod < 0 -> "$parts - ${-mod}"
        else -> parts
    }
}
