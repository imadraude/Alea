package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.core.DiceEngine
import com.alea.trng.core.DiceRollResult
import com.alea.trng.core.DiceRule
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
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CharcoalSuit
import com.alea.trng.ui.theme.CrimsonCard
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryCard
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.ShakeToActEffect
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
    var ruleName by rememberSaveable { mutableStateOf(DiceRule.NORMAL.name) }
    val activeRule = remember(ruleName) {
        DiceRule.entries.firstOrNull { it.name == ruleName } ?: DiceRule.NORMAL
    }
    var activePresetId by rememberSaveable { mutableStateOf(initialPreset?.id) }
    var displayedResult by remember { mutableStateOf<DiceRollResult?>(null) }
    var restingTilts by remember { mutableStateOf<List<Float>>(emptyList()) }
    var rollSeq by remember { mutableIntStateOf(0) }
    var isRolling by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Brief cup-shake & exit pulse before new dice drop individually onto the felt
    val exitAlpha = remember { Animatable(1f) }

    fun loadPreset(preset: SavedPreset) {
        DieType.entries.forEach { counts[it] = 0 }
        var mod = 0
        var total = 0
        var rule = DiceRule.NORMAL
        for (token in preset.items) {
            if (token.startsWith("MOD:")) {
                mod = token.removePrefix("MOD:").toIntOrNull() ?: 0
            } else if (token.startsWith("RULE:")) {
                val rName = token.removePrefix("RULE:")
                rule = DiceRule.entries.firstOrNull { it.name == rName } ?: DiceRule.NORMAL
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
        ruleName = rule.name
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

            val finalRes = engine.roll(specs, modifierVal, activeRule)
            val newTilts = List(finalRes.rolls.size) {
                (trng.nextDouble().toFloat() * 2f - 1f) * 8f
            }

            if (!reducedMotion && displayedResult != null) {
                exitAlpha.animateTo(0f, tween(110))
            }

            displayedResult = finalRes
            restingTilts = newTilts
            rollSeq++
            exitAlpha.snapTo(1f)

            if (!reducedMotion) {
                val staggerMs = 45L
                val taps = minOf(finalRes.rolls.size, 4)
                for (i in 0 until taps) {
                    launch {
                        delay(190L + i * staggerMs)
                        if (i == taps - 1) haptics.thud() else haptics.tick()
                    }
                }
                delay(280L + (finalRes.rolls.size.coerceAtMost(8) * staggerMs))
            } else {
                haptics.thud()
            }

            val breakdown = finalRes.rolls.joinToString(", ") {
                val flag = when {
                    it.isDropped -> " [відкин.]"
                    it.isExploded -> "!"
                    else -> ""
                }
                "${it.type.label}:${it.displayValue}$flag"
            }
            val altNote = finalRes.altTotal?.let { " • відкинута спроба: $it" }.orEmpty()
            onRecordHistory(
                ToolKind.DICE,
                "Сума: ${finalRes.total}",
                "${finalRes.formulaText()} ($breakdown)$altNote"
            )
            isRolling = false
        }
    }

    ShakeToActEffect(enabled = !isRolling && totalDiceCount > 0, onShake = ::rollDice)

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Кубики",
            subtitle = "Кидай d4–d100 кнопкою або тряскою",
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

            // Tray result display — fixed slots prevent vertical layout jump while rolling
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = tween(180))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val res = displayedResult
                    if (res == null) {
                        Text(
                            text = buildFormulaPreview(counts, modifierVal),
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrassBright
                        )
                        Text(
                            text = "Обери кубики нижче або струсни телефон",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = if (isRolling) "…" else res.total.toString(),
                                transitionSpec = {
                                    (slideInVertically(tween(170)) { it / 2 } + fadeIn(tween(170)))
                                        .togetherWith(slideOutVertically(tween(100)) { -it / 2 } + fadeOut(tween(100)))
                                },
                                label = "diceTotal"
                            ) { textTotal ->
                                Text(
                                    text = textTotal,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (isRolling) IvoryMuted else BrassBright,
                                    maxLines = 1
                                )
                            }
                        }

                        // Always keep breakdown slot measured so the card never jumps up/down during a roll
                        val altNote = res.altTotal?.let { "\nВідкинута спроба: $it" }.orEmpty()
                        Text(
                            text = buildGroupBreakdown(res) + altNote,
                            style = MonoReadoutMedium,
                            color = IvoryMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = if (isRolling) 0f else 1f }
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 4.dp)
                                .graphicsLayer { alpha = exitAlpha.value }
                        ) {
                            res.rolls.forEachIndexed { idx, dieRoll ->
                                val targetTilt = restingTilts.getOrElse(idx) { 0f }
                                key(rollSeq, idx) {
                                    SettlingDieItem(
                                        roll = dieRoll,
                                        index = idx,
                                        targetTilt = targetTilt,
                                        reducedMotion = reducedMotion,
                                        densityPx = density.density
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Die picker chips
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiceRule.entries.forEach { rule ->
                            TactileChip(
                                text = rule.labelUk,
                                selected = activeRule == rule,
                                onClick = {
                                    ruleName = rule.name
                                    activePresetId = null
                                    haptics.tick()
                                }
                            )
                        }
                    }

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
                                        text = if (type.isFudge) "dF (Fate: −, ○, +)" else "${type.label} (${type.sides} граней)",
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
                                            Icon(Icons.Outlined.Remove, "Прибрати ${type.label}", tint = IvoryInk)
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
                                                Icons.Outlined.Add,
                                                "Додати ${type.label}",
                                                tint = if (totalDiceCount < MAX_TOTAL_DICE) BrassGold else IvoryMuted.copy(alpha = 0.35f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Модифікатор", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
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
                        ruleName = DiceRule.NORMAL.name
                        activePresetId = null
                        displayedResult = null
                        restingTilts = emptyList()
                        haptics.tick()
                    }
                )
                BrassButton(
                    text = "Кинути ${buildFormulaPreview(counts, modifierVal, activeRule)}",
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
            title = { Text("Зберегти набір", color = IvoryInk) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва") },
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
                        if (activeRule != DiceRule.NORMAL) {
                            tokens.add("RULE:${activeRule.name}")
                        }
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
            text = { Text("Видалити «$currentName»?", color = IvoryMuted) },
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

/**
 * Each die drops individually onto the felt with a crisp spring settle—no squashing or flickering pips.
 */
@Composable
private fun SettlingDieItem(
    roll: DieRoll,
    index: Int,
    targetTilt: Float,
    reducedMotion: Boolean,
    densityPx: Float
) {
    val drop = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index.coerceAtMost(8) * 45L))
            drop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val p = drop.value
    val startY = -36f * densityPx
    val startScale = 1.28f
    val startRotOffset = if (index % 2 == 0) -24f else 24f

    val ty = startY * (1f - p)
    val scale = 1f + (startScale - 1f) * (1f - p)
    val rot = targetTilt + startRotOffset * (1f - p)
    val baseAlpha = if (roll.isDropped) 0.42f else 1f
    val alpha = (p * 2.2f).coerceIn(0f, 1f) * baseAlpha
    val liftNorm = (1f - p).coerceIn(0f, 1f)
    val shadowScale = 1f + liftNorm * 0.25f
    val shadowAlpha = (0.44f - liftNorm * 0.28f).coerceIn(0.10f, 0.44f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        DieVisualCard(
            roll = roll,
            showFace = true,
            modifier = Modifier
                .size(66.dp)
                .graphicsLayer {
                    translationY = ty
                    rotationZ = rot
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .semantics {
                    contentDescription = "${roll.type.label}: ${roll.displayValue}" +
                        when {
                            roll.isDropped -> " (відкинуто)"
                            roll.isExploded -> " (вибух)"
                            else -> ""
                        }
                }
        )
        Box(
            modifier = Modifier
                .size(width = (44f * shadowScale).dp, height = 5.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = shadowAlpha * alpha))
        )
    }
}

private fun buildGroupBreakdown(res: DiceRollResult): String {
    val grouped = res.rolls.groupBy { it.type }
    val parts = grouped.entries.map { (type, rolls) ->
        if (rolls.size == 1) {
            val r = rolls.first()
            val suffix = if (r.isExploded) "!" else ""
            "${type.label}: ${r.displayValue}$suffix"
        } else {
            val sum = rolls.filterNot { it.isDropped }.sumOf { it.value }
            val listStr = rolls.joinToString("+") { r ->
                when {
                    r.isDropped -> "(${r.displayValue})"
                    r.isExploded -> "${r.displayValue}!"
                    else -> r.displayValue
                }
            }
            "${rolls.size}${type.label}: $sum ($listStr)"
        }
    }.toMutableList()
    if (res.modifier > 0) parts.add("+${res.modifier}")
    else if (res.modifier < 0) parts.add("${res.modifier}")
    if (res.rule != DiceRule.NORMAL) parts.add(0, res.rule.labelUk)
    return parts.joinToString(" • ")
}

/**
 * Tactile ivory d6 with recessed pips and faceted brass/emerald polyhedra for d4–d100.
 */
@Composable
private fun DieVisualCard(
    roll: DieRoll,
    showFace: Boolean,
    modifier: Modifier = Modifier
) {
    val isCritMax = (roll.type == DieType.D20 || roll.type == DieType.D100) && roll.value == roll.type.sides
    val isCritMin = roll.type == DieType.D20 && roll.value == 1
    val rimColor = when {
        roll.isExploded -> Color(0xFFE09F3E)
        roll.isDropped -> IvoryMuted.copy(alpha = 0.45f)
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
            val pad = 3.dp.toPx()

            when (roll.type) {
                DieType.D6 -> {
                    val corner = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                    // Beveled ivory body with warm bottom-right depth
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFAF6EE), IvoryCard, Color(0xFFD9CDB8)),
                            start = Offset(pad, pad),
                            end = Offset(w - pad, h - pad)
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = corner
                    )
                    // Subtle concave top dish for physical feel
                    val dishPad = pad + 4.dp.toPx()
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFCF6), Color(0xFFE8DEC9)),
                            center = Offset(cx - 3.dp.toPx(), cy - 3.dp.toPx()),
                            radius = w * 0.62f
                        ),
                        topLeft = Offset(dishPad, dishPad),
                        size = Size(w - dishPad * 2, h - dishPad * 2),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFFBBA989),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = corner,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    if (showFace) {
                        val pipColor = if (roll.value == 1) CrimsonCard else CharcoalSuit
                        drawD6Pips(roll.value, w, h, pipColor)
                    }
                }
                DieType.D4 -> {
                    val top = Offset(cx, pad)
                    val br = Offset(w - pad, h - pad)
                    val bl = Offset(pad, h - pad)
                    val leftFace = Path().apply { moveTo(top.x, top.y); lineTo(cx, h - pad); lineTo(bl.x, bl.y); close() }
                    val rightFace = Path().apply { moveTo(top.x, top.y); lineTo(br.x, br.y); lineTo(cx, h - pad); close() }
                    val outer = Path().apply { moveTo(top.x, top.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close() }
                    drawPath(leftFace, Color(0xFF234538))
                    drawPath(rightFace, Color(0xFF152A22))
                    drawPath(outer, color = rimColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D8 -> {
                    val top = Offset(cx, pad)
                    val right = Offset(w - pad * 1.4f, cy)
                    val bottom = Offset(cx, h - pad)
                    val left = Offset(pad * 1.4f, cy)
                    val upper = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(left.x, left.y); close() }
                    val lower = Path().apply { moveTo(left.x, left.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); close() }
                    val outer = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close() }
                    drawPath(upper, Color(0xFF244739))
                    drawPath(lower, Color(0xFF13261F))
                    drawLine(rimColor.copy(alpha = 0.3f), top, bottom, 1.dp.toPx())
                    drawPath(outer, color = rimColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D10 -> {
                    val top = Offset(cx, pad)
                    val right = Offset(w - pad, h * 0.42f)
                    val bottom = Offset(cx, h - pad)
                    val left = Offset(pad, h * 0.42f)
                    val mid = Offset(cx, h * 0.62f)
                    val outer = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close() }
                    drawPath(Path().apply { moveTo(top.x, top.y); lineTo(mid.x, mid.y); lineTo(left.x, left.y); close() }, Color(0xFF274D3E))
                    drawPath(Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(mid.x, mid.y); close() }, Color(0xFF1C382D))
                    drawPath(Path().apply { moveTo(left.x, left.y); lineTo(mid.x, mid.y); lineTo(bottom.x, bottom.y); close() }, Color(0xFF152B22))
                    drawPath(Path().apply { moveTo(mid.x, mid.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); close() }, Color(0xFF102019))
                    drawPath(outer, color = rimColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D12 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    val outer = polygonPath(cx, cy, r, 5)
                    val inner = polygonPath(cx, cy, r * 0.56f, 5)
                    drawPath(outer, brush = Brush.linearGradient(listOf(Color(0xFF295041), Color(0xFF12231D))))
                    drawPath(inner, Color(0xFF1A342A))
                    drawPath(inner, color = rimColor.copy(alpha = 0.38f), style = Stroke(width = 1.1.dp.toPx()))
                    drawPath(outer, color = rimColor, style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.D20 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    val outerPts = Array(6) { i ->
                        val a = Math.toRadians((i * 60 - 90).toDouble())
                        Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
                    }
                    val innerPts = Array(3) { i ->
                        val a = Math.toRadians((i * 120 - 90).toDouble())
                        Offset(cx + (r * 0.6f * cos(a)).toFloat(), cy + (r * 0.6f * sin(a)).toFloat())
                    }
                    val outerPath = Path().apply {
                        moveTo(outerPts[0].x, outerPts[0].y)
                        for (i in 1..5) lineTo(outerPts[i].x, outerPts[i].y)
                        close()
                    }
                    val baseFill = if (isCritMax) Brush.linearGradient(listOf(Color(0xFF5A4925), Color(0xFF292110)))
                    else if (isCritMin) Brush.linearGradient(listOf(Color(0xFF4E2323), Color(0xFF241111)))
                    else Brush.linearGradient(listOf(Color(0xFF2B5444), Color(0xFF12241D)))
                    drawPath(outerPath, brush = baseFill)
                    val innerPath = Path().apply {
                        moveTo(innerPts[0].x, innerPts[0].y)
                        lineTo(innerPts[1].x, innerPts[1].y)
                        lineTo(innerPts[2].x, innerPts[2].y)
                        close()
                    }
                    drawPath(innerPath, Color.White.copy(alpha = 0.05f))
                    drawPath(innerPath, color = rimColor.copy(alpha = 0.4f), style = Stroke(width = 1.1.dp.toPx()))
                    val spoke = rimColor.copy(alpha = 0.35f)
                    drawLine(spoke, outerPts[0], innerPts[0], 1.dp.toPx())
                    drawLine(spoke, outerPts[1], innerPts[0], 1.dp.toPx())
                    drawLine(spoke, outerPts[5], innerPts[0], 1.dp.toPx())
                    drawLine(spoke, outerPts[2], innerPts[1], 1.dp.toPx())
                    drawLine(spoke, outerPts[4], innerPts[2], 1.dp.toPx())
                    drawPath(outerPath, color = rimColor, style = Stroke(width = 2.dp.toPx()))
                }
                DieType.D100 -> {
                    val r = (minOf(w, h) / 2f) - pad
                    val fill = if (isCritMax) Brush.radialGradient(listOf(Color(0xFF5B4A26), Color(0xFF221C0E)))
                    else Brush.radialGradient(listOf(Color(0xFF274D3E), Color(0xFF11211B)))
                    drawCircle(brush = fill, radius = r, center = Offset(cx, cy))
                    drawCircle(color = rimColor.copy(alpha = 0.32f), radius = r * 0.78f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = rimColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.9.dp.toPx()))
                }
                DieType.DF -> {
                    val corner = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                    val fill = Brush.linearGradient(
                        colors = listOf(Color(0xFF2B5444), Color(0xFF142720)),
                        start = Offset(pad, pad),
                        end = Offset(w - pad, h - pad)
                    )
                    drawRoundRect(
                        brush = fill,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = rimColor,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = corner,
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                }
            }
        }
        if (roll.type != DieType.D6 && showFace) {
            Text(
                text = roll.displayValue + if (roll.isExploded) "!" else "",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = when {
                    roll.type.isFudge && roll.value == 1 -> Color(0xFF34B37E)
                    roll.type.isFudge && roll.value == -1 -> CrimsonSuit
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
    val l = w * 0.30f
    val c = w * 0.50f
    val r = w * 0.70f
    val t = h * 0.30f
    val m = h * 0.50f
    val b = h * 0.70f
    val pipR = if (value == 1) 4.4.dp.toPx() else 3.4.dp.toPx()
    val pts = when (value) {
        1 -> listOf(Offset(c, m))
        2 -> listOf(Offset(l, t), Offset(r, b))
        3 -> listOf(Offset(l, t), Offset(c, m), Offset(r, b))
        4 -> listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
        5 -> listOf(Offset(l, t), Offset(r, t), Offset(c, m), Offset(l, b), Offset(r, b))
        else -> listOf(Offset(l, t), Offset(r, t), Offset(l, m), Offset(r, m), Offset(l, b), Offset(r, b))
    }
    pts.forEach { pos ->
        // Subtle lower specular rim mimics a concave drilled pip
        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = pipR, center = Offset(pos.x + 0.7f, pos.y + 0.9f))
        drawCircle(color = color, radius = pipR, center = pos)
    }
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

private fun buildFormulaPreview(
    counts: Map<DieType, Int>,
    mod: Int,
    rule: DiceRule = DiceRule.NORMAL
): String {
    val parts = DieType.entries.mapNotNull { t ->
        val c = counts[t] ?: 0
        if (c > 0) "${c}${t.label}" else null
    }.joinToString(" + ").ifEmpty { "0" }
    val withMod = when {
        mod > 0 -> "$parts + $mod"
        mod < 0 -> "$parts - ${-mod}"
        else -> parts
    }
    return if (rule.shortTag.isNotEmpty()) "$withMod ${rule.shortTag}" else withMod
}
