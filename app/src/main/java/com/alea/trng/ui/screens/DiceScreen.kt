package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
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
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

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

    val counts = remember {
        mutableStateMapOf<DieType, Int>().apply {
            DieType.entries.forEach { put(it, 0) }
            put(DieType.D6, 2)
        }
    }
    var modifierVal by remember { mutableIntStateOf(0) }
    var activePresetId by remember { mutableStateOf<String?>(initialPreset?.id) }
    var lastResult by remember { mutableStateOf<DiceRollResult?>(null) }
    var rollSeq by remember { mutableIntStateOf(0) }
    var isRolling by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tumbleAnim = remember { Animatable(0f) }
    val settleScale = remember { Animatable(1f) }

    fun loadPreset(preset: SavedPreset) {
        DieType.entries.forEach { counts[it] = 0 }
        var mod = 0
        for (token in preset.items) {
            if (token.startsWith("MOD:")) {
                mod = token.removePrefix("MOD:").toIntOrNull() ?: 0
            } else if (token.contains(":")) {
                val (dStr, cStr) = token.split(":")
                val type = DieType.entries.firstOrNull { it.name == dStr }
                val cnt = cStr.toIntOrNull() ?: 0
                if (type != null && cnt > 0) {
                    counts[type] = cnt
                }
            }
        }
        if (counts.values.sum() == 0) counts[DieType.D6] = 1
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

            launch {
                tumbleAnim.snapTo(0f)
                tumbleAnim.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
            }

            // Cycle preview faces every ~65ms while dice hop & tumble
            repeat(7) {
                lastResult = engine.roll(specs, modifierVal)
                delay(65)
            }

            val res = engine.roll(specs, modifierVal)
            lastResult = res
            rollSeq++
            haptics.thud()
            settleScale.snapTo(1.16f)
            settleScale.animateTo(
                1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
            )
            val breakdown = res.rolls.joinToString(", ") { "${it.type.label}:${it.value}" }
            onRecordHistory(
                ToolKind.DICE,
                "Сума: ${res.total}",
                "${res.formulaText()} ($breakdown)"
            )
            isRolling = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Кубики",
            subtitle = "Усі грані d4–d100 • без зміщення модуля",
            onBack = onBack,
            actions = {
                if (activePresetId != null && dicePresets.any { it.id == activePresetId }) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Видалити пресет",
                            tint = CrimsonSuit
                        )
                    }
                }
                IconButton(onClick = { showSaveDialog = true }) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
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
                                text = "Зберегти набір",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrassBright
                            )
                        }
                    }
                }
                items(dicePresets, key = { it.id }) { preset ->
                    TactileChip(
                        text = preset.name,
                        selected = activePresetId == preset.id,
                        onClick = { loadPreset(preset) }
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val res = lastResult
                    if (res == null) {
                        Text(
                            text = buildFormulaPreview(counts, modifierVal),
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrassBright
                        )
                        Text(
                            text = "Налаштуй набір кубиків нижче та кидай",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    } else {
                        AnimatedContent(
                            targetState = if (isRolling) "…" else res.total.toString(),
                            transitionSpec = {
                                (fadeIn(tween(160)) + scaleIn(initialScale = 0.86f, animationSpec = tween(160)))
                                    .togetherWith(fadeOut(tween(110)))
                            },
                            label = "diceTotal"
                        ) { textTotal ->
                            Text(
                                text = textTotal,
                                style = MaterialTheme.typography.displayLarge,
                                color = if (isRolling) IvoryMuted else BrassBright
                            )
                        }
                        Text(
                            text = res.formulaText(),
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryMuted
                        )
                        val hopPx = if (isRolling) {
                            -sin(tumbleAnim.value * Math.PI).toFloat() * with(density) { 16.dp.toPx() }
                        } else 0f
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            res.rolls.forEachIndexed { idx, dieRoll ->
                                val rot = if (isRolling) {
                                    (tumbleAnim.value * 360f) * if (idx % 2 == 0) 1f else -1f
                                } else 0f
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
                                )
                            }
                        }
                    }
                }
            }

            // Die selector grid
            FeltCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Набір кубиків (натисни + або −)",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DieType.entries.forEach { type ->
                            val c = counts[type] ?: 0
                            FeltCard(
                                brassAccent = c > 0,
                                elevated = c > 0,
                                onClick = {
                                    val total = counts.values.sum()
                                    if (total < 24) counts[type] = c + 1
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (c > 0) "${c}${type.label}" else type.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (c > 0) BrassBright else IvoryInk
                                    )
                                    if (c > 0) {
                                        IconButton(
                                            onClick = { counts[type] = maxOf(0, c - 1) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Remove,
                                                contentDescription = "Прибрати",
                                                tint = IvoryMuted,
                                                modifier = Modifier.size(16.dp)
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
                                onClick = { if (modifierVal > -20) modifierVal-- }
                            )
                            Text(
                                text = if (modifierVal >= 0) "+$modifierVal" else "$modifierVal",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrassGold
                            )
                            FeltOutlineButton(
                                text = "+",
                                onClick = { if (modifierVal < 50) modifierVal++ }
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
                        counts[DieType.D6] = 1
                        modifierVal = 0
                        lastResult = null
                    }
                )
                BrassButton(
                    text = "Кинути ${buildFormulaPreview(counts, modifierVal)}",
                    onClick = ::rollDice,
                    enabled = counts.values.sum() > 0 && !isRolling,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf(buildFormulaPreview(counts, modifierVal)) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = TableFeltSurface,
            title = { Text("Зберегти набір кубиків", color = IvoryInk) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва пресета") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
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
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = TableFeltSurface,
            title = { Text("Видалити пресет?", color = IvoryInk) },
            text = { Text("Пресет «$currentName» буде видалено.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        activePresetId?.let { onDeletePreset(it) }
                        activePresetId = null
                        showDeleteConfirm = false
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

@Composable
private fun DieVisualCard(
    roll: DieRoll,
    modifier: Modifier = Modifier
) {
    val isCritMax = roll.value == roll.type.sides && roll.type.sides >= 6
    val isCritMin = roll.value == 1 && roll.type.sides >= 6
    val strokeColor = when {
        isCritMax -> BrassBright
        isCritMin -> CrimsonSuit
        else -> BrassGold
    }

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
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawD6Pips(roll.value, w, h, strokeColor)
                }
                DieType.D4 -> {
                    val p = Path().apply {
                        moveTo(cx, pad)
                        lineTo(w - pad, h - pad)
                        lineTo(pad, h - pad)
                        close()
                    }
                    drawPath(p, color = TableFeltElevated)
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.8.dp.toPx()))
                }
                DieType.D8, DieType.D10 -> {
                    val p = Path().apply {
                        moveTo(cx, pad)
                        lineTo(w - pad * 1.2f, cy)
                        lineTo(cx, h - pad)
                        lineTo(pad * 1.2f, cy)
                        close()
                    }
                    drawPath(p, color = TableFeltElevated)
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.8.dp.toPx()))
                }
                DieType.D12, DieType.D20 -> {
                    val sides = if (roll.type == DieType.D12) 5 else 6
                    val r = (minOf(w, h) / 2f) - pad
                    val p = polygonPath(cx, cy, r, sides)
                    drawPath(p, color = TableFeltElevated)
                    drawPath(p, color = strokeColor, style = Stroke(width = 1.8.dp.toPx()))
                }
                DieType.D100 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    drawCircle(color = TableFeltElevated, radius = r, center = Offset(cx, cy))
                    drawCircle(color = strokeColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawD6Pips(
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
