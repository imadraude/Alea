package com.alea.trng.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.PresetCategory
import com.alea.trng.data.SavedPreset
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.WheelPalette
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

private enum class WheelSheetMode {
    EDIT_CURRENT,
    CREATE_NEW
}

private val DefaultWheelOptions = listOf("Піца", "Суші", "Бургер", "Борщ", "Паста", "Шаурма")
private val WheelCollapseEasing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)

private data class WheelSpark(
    val radialFrac: Float,
    val angleFrac: Float,
    val speedDp: Float,
    val sizeDp: Float,
    val delay: Float,
    val isIvory: Boolean
)

private val EliminationSparks = listOf(
    WheelSpark(0.28f, 0.32f, 22f, 2.2f, 0.04f, false),
    WheelSpark(0.36f, 0.68f, 25f, 2.0f, 0.08f, true),
    WheelSpark(0.45f, 0.18f, 30f, 2.6f, 0.02f, false),
    WheelSpark(0.50f, 0.50f, 34f, 3.0f, 0.00f, false),
    WheelSpark(0.48f, 0.84f, 28f, 2.4f, 0.06f, true),
    WheelSpark(0.60f, 0.28f, 36f, 2.8f, 0.05f, true),
    WheelSpark(0.63f, 0.58f, 32f, 2.5f, 0.09f, false),
    WheelSpark(0.66f, 0.78f, 35f, 2.3f, 0.03f, false),
    WheelSpark(0.74f, 0.14f, 33f, 2.2f, 0.07f, false),
    WheelSpark(0.76f, 0.42f, 38f, 3.1f, 0.01f, true),
    WheelSpark(0.78f, 0.66f, 34f, 2.6f, 0.10f, false),
    WheelSpark(0.84f, 0.24f, 30f, 2.0f, 0.12f, true),
    WheelSpark(0.86f, 0.52f, 37f, 2.9f, 0.04f, false),
    WheelSpark(0.88f, 0.82f, 32f, 2.4f, 0.08f, false),
    WheelSpark(0.94f, 0.36f, 28f, 2.1f, 0.14f, true),
    WheelSpark(0.95f, 0.70f, 29f, 2.2f, 0.11f, false)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WheelScreen(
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
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    val wheelPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.WHEEL || (it.category == PresetCategory.LIST && it.items.size >= 2) }
    }

    var activePresetId by rememberSaveable {
        mutableStateOf(initialPreset?.id ?: wheelPresets.firstOrNull { it.category == PresetCategory.WHEEL }?.id)
    }
    var activePresetName by rememberSaveable {
        mutableStateOf(initialPreset?.name ?: wheelPresets.firstOrNull { it.category == PresetCategory.WHEEL }?.name)
    }
    var baseOptions by remember {
        mutableStateOf(
            initialPreset?.items?.takeIf { it.size >= 2 }
                ?: wheelPresets.firstOrNull { it.category == PresetCategory.WHEEL }?.items?.takeIf { it.size >= 2 }
                ?: DefaultWheelOptions
        )
    }
    var options by remember { mutableStateOf(baseOptions) }
    var baseWeights by remember {
        mutableStateOf(
            normalizeWeights(initialPreset?.weights ?: wheelPresets.firstOrNull { it.category == PresetCategory.WHEEL }?.weights.orEmpty(), baseOptions.size)
        )
    }
    var optionWeights by remember { mutableStateOf(baseWeights) }
    var optionColorIndices by remember { mutableStateOf(List(baseOptions.size) { it }) }

    var removeWinner by rememberSaveable { mutableStateOf(false) }
    var lastWinner by remember { mutableStateOf<String?>(null) }
    var winningIndex by remember { mutableIntStateOf(-1) }
    var eliminatingIndex by remember { mutableIntStateOf(-1) }
    var winnerSeq by remember { mutableIntStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var isEliminating by remember { mutableStateOf(false) }
    val isBusy = isSpinning || isEliminating
    var sheetMode by remember { mutableStateOf<WheelSheetMode?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wheelRotation = remember { Animatable(0f) }
    val pointerKick = remember { Animatable(0f) }
    val eliminationProgress = remember { Animatable(0f) }

    fun applyFreshOptions(nextItems: List<String>, nextWeights: List<Int> = emptyList()) {
        val normW = normalizeWeights(nextWeights, nextItems.size)
        options = nextItems
        optionWeights = normW
        optionColorIndices = List(nextItems.size) { it }
        lastWinner = null
        winningIndex = -1
        eliminatingIndex = -1
        isEliminating = false
    }

    // Keep state synced if initialPreset changes or the active preset was edited from Presets tab.
    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.items.size >= 2) {
            activePresetId = initialPreset.id
            activePresetName = initialPreset.name
            baseOptions = initialPreset.items
            baseWeights = normalizeWeights(initialPreset.weights, initialPreset.items.size)
            applyFreshOptions(initialPreset.items, baseWeights)
        }
    }

    LaunchedEffect(wheelPresets, activePresetId) {
        val current = activePresetId?.let { id -> wheelPresets.firstOrNull { it.id == id } }
        if (current != null && !isBusy && current.name != activePresetName) {
            activePresetName = current.name
        }
    }

    // Physical pointer kick + haptic tick every time a divider passes top pointer (270 deg)
    LaunchedEffect(options, optionWeights) {
        var prevBucket = -1
        snapshotFlow { wheelRotation.value }.collectLatest { rot ->
            if (!isSpinning || options.isEmpty()) {
                prevBucket = -1
                return@collectLatest
            }
            val weights = normalizeWeights(optionWeights, options.size)
            val totalW = weights.sum().toFloat().coerceAtLeast(1f)
            val rel = ((270f - rot) % 360f + 360f) % 360f
            val targetPos = (rel / 360f) * totalW
            var acc = 0f
            var bucket = 0
            for (i in weights.indices) {
                acc += weights[i]
                if (targetPos < acc) {
                    bucket = i
                    break
                }
            }
            if (prevBucket != -1 && bucket != prevBucket) {
                haptics.tick()
                if (!reducedMotion) {
                    launch {
                        pointerKick.snapTo(-22f)
                        pointerKick.animateTo(
                            0f,
                            animationSpec = spring(
                                dampingRatio = 0.45f,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
            }
            prevBucket = bucket
        }
    }

    fun spinWheel(directionSign: Float = 1f, extraBoostTurns: Int = 0) {
        if (isBusy || options.size < 2) return
        val currentOptions = options
        val currentWeights = normalizeWeights(optionWeights, currentOptions.size)
        val currentColors = optionColorIndices
        val totalW = currentWeights.sum().toFloat().coerceAtLeast(1f)
        scope.launch {
            isSpinning = true
            winningIndex = -1
            eliminatingIndex = -1
            val winnerIdx = trng.pickWeightedIndex(currentWeights)
            val winnerSweep = 360f * (currentWeights[winnerIdx] / totalW)
            var startOffset = 0f
            for (i in 0 until winnerIdx) startOffset += 360f * (currentWeights[i] / totalW)
            val innerOffset = (0.16f + trng.nextDouble().toFloat() * 0.68f) * winnerSweep
            val segAngle = startOffset + innerOffset
            val desiredMod = ((270f - segAngle) % 360f + 360f) % 360f
            val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f

            if (reducedMotion) {
                wheelRotation.snapTo(desiredMod)
            } else {
                val baseTurns = (5 + trng.nextInt(2) + extraBoostTurns.coerceIn(0, 4)) * 360f
                val deltaMod = if (directionSign >= 0f) {
                    (desiredMod - currentMod + 360f) % 360f
                } else {
                    -((currentMod - desiredMod + 360f) % 360f)
                }
                val targetRotation = wheelRotation.value + directionSign * baseTurns + deltaMod
                val duration = (3200 + extraBoostTurns * 260).coerceAtMost(4200)
                wheelRotation.animateTo(
                    targetValue = targetRotation,
                    animationSpec = tween(
                        durationMillis = duration,
                        easing = AleaMotion.WheelDecel
                    )
                )
            }

            val winner = currentOptions[winnerIdx]
            lastWinner = winner
            winningIndex = winnerIdx
            winnerSeq++
            haptics.celebrate()
            val wLabel = if (currentWeights[winnerIdx] > 1) " (вага ×${currentWeights[winnerIdx]})" else ""
            onRecordHistory(
                ToolKind.WHEEL,
                winner,
                "${activePresetName ?: "Вільне колесо"} • із ${currentOptions.size}$wLabel"
            )
            isSpinning = false

            if (removeWinner && currentOptions.size > 2) {
                val count = currentOptions.size
                val nextOptions = currentOptions.filterIndexed { i, _ -> i != winnerIdx }
                val nextWeights = currentWeights.filterIndexed { i, _ -> i != winnerIdx }
                val nextColors = List(count) { i -> currentColors.getOrElse(i) { i } }
                    .filterIndexed { i, _ -> i != winnerIdx }
                val winnerMid = wheelRotation.value + startOffset + winnerSweep / 2f
                val newStartIdx = if (winnerIdx < count - 1) winnerIdx else 0
                val nextTotalW = nextWeights.sum().toFloat().coerceAtLeast(1f)
                var nextOffset = 0f
                for (i in 0 until newStartIdx) nextOffset += 360f * (nextWeights[i] / nextTotalW)
                val nextRotation = winnerMid - nextOffset

                if (reducedMotion) {
                    wheelRotation.snapTo(nextRotation)
                    options = nextOptions
                    optionWeights = nextWeights
                    optionColorIndices = nextColors
                    winningIndex = -1
                } else {
                    isEliminating = true
                    delay(560L)
                    if (!removeWinner) {
                        isEliminating = false
                        return@launch
                    }
                    eliminatingIndex = winnerIdx
                    eliminationProgress.snapTo(0f)
                    haptics.tick()
                    eliminationProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 680)
                    )
                    wheelRotation.snapTo(nextRotation)
                    options = nextOptions
                    optionWeights = nextWeights
                    optionColorIndices = nextColors
                    winningIndex = -1
                    eliminatingIndex = -1
                    eliminationProgress.snapTo(0f)
                    haptics.snap()
                    launch {
                        pointerKick.snapTo(-10f)
                        pointerKick.animateTo(
                            0f,
                            animationSpec = spring(
                                dampingRatio = 0.48f,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    isEliminating = false
                }
            }
        }
    }

    val wasTrimmed = options.size < baseOptions.size
    val hasCustomWeights = remember(optionWeights) { optionWeights.any { it > 1 } }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Колесо фортуни",
            subtitle = "${ukCount(options.size, "сектор", "сектори", "секторів")}${if (hasCustomWeights) " • з вагами" else ""} • ${activePresetName ?: "Вільне колесо"}",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { if (!isBusy) sheetMode = WheelSheetMode.CREATE_NEW },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Нове колесо",
                        tint = BrassGold
                    )
                }
                IconButton(
                    onClick = { if (!isBusy) sheetMode = WheelSheetMode.EDIT_CURRENT },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Редагувати сектори",
                        tint = IvoryInk
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact preset strip
            if (wheelPresets.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(wheelPresets, key = { it.id }) { preset ->
                        TactileChip(
                            text = preset.name,
                            selected = activePresetId == preset.id,
                            onClick = {
                                if (!isBusy && preset.items.size >= 2) {
                                    haptics.tick()
                                    activePresetId = preset.id
                                    activePresetName = preset.name
                                    baseOptions = preset.items
                                    baseWeights = normalizeWeights(preset.weights, preset.items.size)
                                    applyFreshOptions(preset.items, baseWeights)
                                }
                            }
                        )
                    }
                }
            }

            // Wheel Canvas with both tap-to-spin and drag/fling-to-spin physics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .aspectRatio(1f)
                    .semantics {
                        contentDescription = "Колесо фортуни з ${ukCount(options.size, "сектора", "секторів", "секторів")}. Проведи пальцем або натисни, щоб крутити."
                    }
                    .pointerInput(isBusy, options) {
                        detectTapGestures { spinWheel(directionSign = 1f) }
                    }
                    .pointerInput(isBusy, options) {
                        var lastAngleDeg = 0f
                        var totalDeltaDeg = 0f
                        var lastStepTime = 0L
                        var lastVelocityDegPerSec = 0f
                        detectDragGestures(
                            onDragStart = { start ->
                                if (isBusy) return@detectDragGestures
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastAngleDeg = (atan2(start.y - cy, start.x - cx) * (180.0 / PI)).toFloat()
                                totalDeltaDeg = 0f
                                lastVelocityDegPerSec = 0f
                                lastStepTime = System.currentTimeMillis()
                            },
                            onDrag = { change, _ ->
                                if (isBusy) return@detectDragGestures
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val cur = (atan2(change.position.y - cy, change.position.x - cx) * (180.0 / PI)).toFloat()
                                var delta = cur - lastAngleDeg
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                lastAngleDeg = cur
                                totalDeltaDeg += delta
                                val now = System.currentTimeMillis()
                                val dt = (now - lastStepTime).coerceAtLeast(1L)
                                lastVelocityDegPerSec = (delta / dt) * 1000f
                                lastStepTime = now
                                scope.launch {
                                    wheelRotation.snapTo(wheelRotation.value + delta)
                                }
                            },
                            onDragEnd = {
                                if (isBusy) return@detectDragGestures
                                if (abs(lastVelocityDegPerSec) > 140f || abs(totalDeltaDeg) > 18f) {
                                    val dir = if (lastVelocityDegPerSec != 0f) {
                                        if (lastVelocityDegPerSec > 0f) 1f else -1f
                                    } else {
                                        if (totalDeltaDeg >= 0f) 1f else -1f
                                    }
                                    val boost = (abs(lastVelocityDegPerSec) / 500f).toInt().coerceIn(0, 3)
                                    spinWheel(directionSign = dir, extraBoostTurns = boost)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                WheelCanvas(
                    options = options,
                    weights = normalizeWeights(optionWeights, options.size),
                    colorIndices = optionColorIndices,
                    rotationDegrees = wheelRotation.value,
                    pointerAngle = pointerKick.value,
                    winningIndex = winningIndex,
                    eliminatingIndex = eliminatingIndex,
                    eliminationProgress = eliminationProgress.value,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Winner card with animated pop
            FeltCard(brassAccent = lastWinner != null, elevated = lastWinner != null, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = Triple(isSpinning, winnerSeq, lastWinner),
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)))
                                .togetherWith(fadeOut(tween(120)))
                        },
                        label = "wheelWinner"
                    ) { (spinning, _, winner) ->
                        Text(
                            text = if (spinning) "Крутиться…" else (winner ?: "Крутни пальцем або натисни"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (winner != null && !spinning) BrassBright else IvoryMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Restore trimmed options banner when removeWinner emptied sectors
            AnimatedVisibility(visible = wasTrimmed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (options.size <= 2) {
                            "Лишилось 2 сектори, більше не прибираю"
                        } else {
                            "Прибрано ${baseOptions.size - options.size} із ${baseOptions.size}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = !isBusy,
                        onClick = {
                            applyFreshOptions(baseOptions, baseWeights)
                            haptics.snap()
                        }
                    ) {
                        Icon(
                            Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            tint = BrassBright,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("Відновити", color = BrassBright)
                    }
                }
            }

            // Remove winner toggle
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Прибирати переможця",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Text(
                            text = "Випалі сектори зникають, поки не лишиться 2",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    }
                    AleaSwitch(
                        checked = removeWinner,
                        onCheckedChange = { removeWinner = it }
                    )
                }
            }

            BrassButton(
                text = "Крутити колесо",
                onClick = { spinWheel(directionSign = 1f) },
                enabled = !isBusy && options.size >= 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    val currentMode = sheetMode
    if (currentMode != null) {
        val isCreate = currentMode == WheelSheetMode.CREATE_NEW
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetMode = null },
            sheetState = sheetState,
            containerColor = TableFeltSurface
        ) {
            WheelEditorSheetContent(
                isCreateNew = isCreate,
                initialName = if (isCreate) "" else activePresetName.orEmpty(),
                initialOptions = if (isCreate) listOf("Варіант 1", "Варіант 2", "Варіант 3") else options,
                initialWeights = if (isCreate) listOf(1, 1, 1) else normalizeWeights(optionWeights, options.size),
                hasExistingPreset = !isCreate && activePresetId != null &&
                    wheelPresets.any { it.id == activePresetId && it.category == PresetCategory.WHEEL },
                onApplyOnly = { updated, updatedW ->
                    baseOptions = updated
                    baseWeights = normalizeWeights(updatedW, updated.size)
                    applyFreshOptions(updated, baseWeights)
                    if (isCreate) {
                        activePresetId = null
                        activePresetName = null
                    }
                    sheetMode = null
                    haptics.snap()
                },
                onSavePreset = { name, updated, updatedW ->
                    val existingWheel = !isCreate && wheelPresets.any {
                        it.id == activePresetId && it.category == PresetCategory.WHEEL
                    }
                    val targetId = if (isCreate || !existingWheel) {
                        "wheel_${System.currentTimeMillis()}"
                    } else {
                        activePresetId!!
                    }
                    val normW = normalizeWeights(updatedW, updated.size)
                    val saved = SavedPreset(
                        id = targetId,
                        category = PresetCategory.WHEEL,
                        name = name,
                        items = updated,
                        weights = if (normW.any { it > 1 }) normW else emptyList()
                    )
                    onSavePreset(saved)
                    activePresetId = saved.id
                    activePresetName = saved.name
                    baseOptions = saved.items
                    baseWeights = normW
                    applyFreshOptions(saved.items, normW)
                    sheetMode = null
                    haptics.snap()
                },
                onRequestDelete = {
                    sheetMode = null
                    showDeleteConfirm = true
                }
            )
        }
    }

    if (showDeleteConfirm) {
        AleaDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Видалити пресет?", color = IvoryInk) },
            text = {
                Text(
                    "Пресет «${activePresetName ?: "Колесо"}» буде видалено зі списку.",
                    color = IvoryMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = activePresetId
                        if (id != null) {
                            onDeletePreset(id)
                            val fallback = wheelPresets.firstOrNull {
                                it.id != id && it.category == PresetCategory.WHEEL
                            }
                            activePresetId = fallback?.id
                            activePresetName = fallback?.name
                            val nextItems = fallback?.items?.takeIf { it.size >= 2 } ?: DefaultWheelOptions
                            baseOptions = nextItems
                            baseWeights = normalizeWeights(fallback?.weights.orEmpty(), nextItems.size)
                            applyFreshOptions(nextItems, baseWeights)
                        }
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

private fun normalizeWeights(weights: List<Int>, size: Int): List<Int> {
    if (size <= 0) return emptyList()
    return List(size) { i -> weights.getOrElse(i) { 1 }.coerceIn(1, 10) }
}

private fun parseBulkWeightedLines(raw: String): Pair<List<String>, List<Int>> {
    val items = mutableListOf<String>()
    val weights = mutableListOf<Int>()
    val weightSuffix = Regex("""^(.*?)\s*\*(\d+)\s*$""")
    for (line in raw.lines()) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue
        val m = weightSuffix.matchEntire(trimmed)
        if (m != null && m.groupValues[1].trim().isNotEmpty()) {
            items.add(m.groupValues[1].trim())
            weights.add((m.groupValues[2].toIntOrNull() ?: 1).coerceIn(1, 10))
        } else {
            items.add(trimmed)
            weights.add(1)
        }
    }
    return items to weights
}

@Composable
private fun WheelEditorSheetContent(
    isCreateNew: Boolean,
    initialName: String,
    initialOptions: List<String>,
    initialWeights: List<Int>,
    hasExistingPreset: Boolean,
    onApplyOnly: (List<String>, List<Int>) -> Unit,
    onSavePreset: (String, List<String>, List<Int>) -> Unit,
    onRequestDelete: () -> Unit
) {
    var presetName by remember { mutableStateOf(initialName) }
    var newOptionText by remember { mutableStateOf("") }
    var bulkMode by remember { mutableStateOf(false) }
    var bulkText by remember {
        mutableStateOf(
            initialOptions.mapIndexed { i, s ->
                val w = initialWeights.getOrElse(i) { 1 }
                if (w > 1) "$s *$w" else s
            }.joinToString("\n")
        )
    }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var editingText by remember { mutableStateOf("") }

    val draftOptions = remember {
        mutableStateListOf<String>().apply { addAll(initialOptions) }
    }
    val draftWeights = remember {
        mutableStateListOf<Int>().apply { addAll(normalizeWeights(initialWeights, initialOptions.size)) }
    }

    fun addItem() {
        val clean = newOptionText.trim()
        if (clean.isNotEmpty()) {
            draftOptions.add(clean)
            draftWeights.add(1)
            newOptionText = ""
        }
    }

    fun commitInlineEdit() {
        if (editingIndex in draftOptions.indices) {
            val clean = editingText.trim()
            if (clean.isNotEmpty()) {
                draftOptions[editingIndex] = clean
            }
        }
        editingIndex = -1
        editingText = ""
    }

    val (effectiveOptions, effectiveWeights) = if (bulkMode) {
        parseBulkWeightedLines(bulkText)
    } else {
        draftOptions.toList() to draftWeights.toList()
    }
    val canSave = effectiveOptions.size >= 2

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isCreateNew) "Нове колесо" else "Сектори колеса",
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryInk
            )
            TactileChip(
                text = if (bulkMode) "Списком" else "Текстом",
                selected = bulkMode,
                onClick = {
                    if (bulkMode) {
                        val (parsedItems, parsedWeights) = parseBulkWeightedLines(bulkText)
                        draftOptions.clear()
                        draftOptions.addAll(parsedItems)
                        draftWeights.clear()
                        draftWeights.addAll(parsedWeights)
                        bulkMode = false
                    } else {
                        commitInlineEdit()
                        bulkText = draftOptions.mapIndexed { i, s ->
                            val w = draftWeights.getOrElse(i) { 1 }
                            if (w > 1) "$s *$w" else s
                        }.joinToString("\n")
                        bulkMode = true
                    }
                }
            )
        }

        OutlinedTextField(
            value = presetName,
            onValueChange = { presetName = it },
            label = { Text("Назва пресета") },
            singleLine = true,
            colors = aleaTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (bulkMode) {
            OutlinedTextField(
                value = bulkText,
                onValueChange = { bulkText = it },
                label = { Text("Сектор або «Назва *3» для ваги") },
                minLines = 5,
                maxLines = 10,
                colors = aleaTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newOptionText,
                    onValueChange = { newOptionText = it },
                    label = { Text("Новий сектор") },
                    singleLine = true,
                    colors = aleaTextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addItem() }),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = newOptionText.trim().isNotEmpty()) { addItem() },
                    shape = RoundedCornerShape(12.dp),
                    color = if (newOptionText.trim().isNotEmpty()) BrassGold else BrassMuted.copy(alpha = 0.35f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Додати сектор",
                            tint = TableFeltDeep
                        )
                    }
                }
            }

            Text(
                text = "Сектори (${draftOptions.size}, мін. 2) — натисни «×N», щоб змінити вагу",
                style = MaterialTheme.typography.labelMedium,
                color = IvoryMuted
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(draftOptions) { idx, item ->
                    val w = draftWeights.getOrElse(idx) { 1 }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TableFeltElevated,
                        border = BorderStroke(1.dp, TableFeltBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(WheelPalette[idx % WheelPalette.size])
                            )
                            if (editingIndex == idx) {
                                OutlinedTextField(
                                    value = editingText,
                                    onValueChange = { editingText = it },
                                    singleLine = true,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { commitInlineEdit() }),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = ::commitInlineEdit,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Готово",
                                        tint = BrassBright
                                    )
                                }
                            } else {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = IvoryInk,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            editingIndex = idx
                                            editingText = item
                                        }
                                        .padding(vertical = 8.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (w > 1) BrassGold.copy(alpha = 0.22f) else TableFeltDeep,
                                    border = BorderStroke(1.dp, if (w > 1) BrassGold else TableFeltBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val nextW = if (w >= 10) 1 else w + 1
                                            if (idx < draftWeights.size) {
                                                draftWeights[idx] = nextW
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "×$w",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (w > 1) BrassBright else IvoryMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (draftOptions.size > 2) {
                                            draftOptions.removeAt(idx)
                                            if (idx < draftWeights.size) draftWeights.removeAt(idx)
                                        }
                                    },
                                    enabled = draftOptions.size > 2,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Прибрати сектор",
                                        tint = if (draftOptions.size > 2) CrimsonSuit else IvoryMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!canSave) {
            Text(
                text = "Додай щонайменше 2 непорожні сектори",
                style = MaterialTheme.typography.bodyMedium,
                color = CrimsonSuit
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isCreateNew) {
                FeltOutlineButton(
                    text = "Застосувати",
                    onClick = {
                        commitInlineEdit()
                        if (canSave) onApplyOnly(effectiveOptions, effectiveWeights)
                    },
                    enabled = canSave
                )
            }
            BrassButton(
                text = if (isCreateNew) "Зберегти колесо" else "Зберегти пресет",
                onClick = {
                    commitInlineEdit()
                    if (canSave) {
                        val finalName = presetName.trim().ifEmpty { "Моє колесо" }
                        onSavePreset(finalName, effectiveOptions, effectiveWeights)
                    }
                },
                enabled = canSave,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasExistingPreset) {
            TextButton(
                onClick = onRequestDelete,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Видалити цей пресет", color = CrimsonSuit)
            }
        }
    }
}

@Composable
private fun WheelCanvas(
    options: List<String>,
    weights: List<Int>,
    colorIndices: List<Int>,
    rotationDegrees: Float,
    pointerAngle: Float,
    winningIndex: Int,
    eliminatingIndex: Int,
    eliminationProgress: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isEliminatingSlice = eliminatingIndex in options.indices
    // Run the glow pulse ONLY while a winning segment is highlighted and not yet dissolving.
    val winPulse = if (winningIndex >= 0 && !isEliminatingSlice) {
        val infinite = rememberInfiniteTransition(label = "winGlow")
        val value by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "winPulse"
        )
        value
    } else {
        0f
    }

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = IvoryInk.toArgb()
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension / 2f - 14.dp.toPx()
        val wheelR = outerR - 9.dp.toPx()
        val count = maxOf(1, options.size)
        val normWeights = normalizeWeights(weights, count)
        val totalBaseWeight = normWeights.sum().toFloat().coerceAtLeast(1f)
        val baseSweeps = FloatArray(count) { i -> 360f * (normWeights[i] / totalBaseWeight) }
        val baseStarts = FloatArray(count)
        run {
            var acc = rotationDegrees
            for (i in 0 until count) {
                baseStarts[i] = acc
                acc += baseSweeps[i]
            }
        }
        val collapseT = if (isEliminatingSlice) {
            WheelCollapseEasing.transform(eliminationProgress.coerceIn(0f, 1f))
        } else {
            0f
        }
        val elimBaseSweep = if (isEliminatingSlice) baseSweeps[eliminatingIndex] else 0f
        val origWinnerMid = if (isEliminatingSlice) {
            baseStarts[eliminatingIndex] + elimBaseSweep / 2f
        } else {
            0f
        }
        val wElim = if (isEliminatingSlice) normWeights[eliminatingIndex].toFloat() else 0f
        val totalWeight = if (isEliminatingSlice && count > 1) {
            (totalBaseWeight - wElim * collapseT).coerceAtLeast(1f)
        } else {
            totalBaseWeight
        }
        val winnerSweep = if (isEliminatingSlice && count > 1) {
            360f * ((wElim * (1f - collapseT)) / totalWeight)
        } else {
            elimBaseSweep
        }

        // Ground shadow under wheel rim
        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = outerR + 3.dp.toPx(),
            center = Offset(cx, cy + 4.dp.toPx())
        )
        drawCircle(color = TableFeltDeep, radius = outerR, center = Offset(cx, cy))
        drawCircle(
            color = BrassGold,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        val baseSp = when {
            count <= 6 -> 13.5f
            count <= 10 -> 11.5f
            count <= 14 -> 10f
            else -> 8.5f
        }
        labelPaint.textSize = with(density) { baseSp.sp.toPx() }.coerceAtMost(24.dp.toPx())

        val maxChars = when {
            count <= 6 -> 15
            count <= 10 -> 13
            else -> 10
        }

        val sliceAngles = FloatArray(count)
        val sliceSweeps = FloatArray(count)
        if (isEliminatingSlice && count > 1) {
            sliceAngles[eliminatingIndex] = origWinnerMid - winnerSweep / 2f
            sliceSweeps[eliminatingIndex] = winnerSweep
            var cursor = origWinnerMid + winnerSweep / 2f
            for (step in 1 until count) {
                val i = (eliminatingIndex + step) % count
                val sw = 360f * (normWeights[i] / totalWeight)
                sliceAngles[i] = cursor
                sliceSweeps[i] = sw
                cursor += sw
            }
        } else {
            for (i in 0 until count) {
                sliceAngles[i] = baseStarts[i]
                sliceSweeps[i] = baseSweeps[i]
            }
        }

        val wheelTopLeft = Offset(cx - wheelR, cy - wheelR)
        val wheelArcSize = Size(wheelR * 2f, wheelR * 2f)

        // 1. Slice fills and labels (closing slice hides text so nothing clips while narrowing)
        for (i in 0 until count) {
            val start = sliceAngles[i]
            val segSweep = sliceSweeps[i]
            if (segSweep < 0.25f) continue

            val baseColor = WheelPalette[colorIndices.getOrElse(i) { i } % WheelPalette.size]
            val fillColor = if (isEliminatingSlice && i == eliminatingIndex) {
                lerp(baseColor, BrassBright, (collapseT * 0.72f).coerceIn(0f, 1f))
                    .copy(alpha = (1f - collapseT * 0.65f).coerceIn(0f, 1f))
            } else {
                baseColor
            }
            drawArc(
                color = fillColor,
                startAngle = start,
                sweepAngle = segSweep,
                useCenter = true,
                topLeft = wheelTopLeft,
                size = wheelArcSize
            )
            if (i == winningIndex && !isEliminatingSlice) {
                drawArc(
                    color = BrassBright.copy(alpha = 0.22f * winPulse),
                    startAngle = start,
                    sweepAngle = segSweep,
                    useCenter = true,
                    topLeft = wheelTopLeft,
                    size = wheelArcSize
                )
                drawArc(
                    color = BrassBright.copy(alpha = winPulse),
                    startAngle = start,
                    sweepAngle = segSweep,
                    useCenter = true,
                    topLeft = wheelTopLeft,
                    size = wheelArcSize,
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }

            if (!(isEliminatingSlice && i == eliminatingIndex)) {
                val midAngle = start + segSweep / 2f
                val rawLabel = options.getOrElse(i) { "" }
                val trimmed = if (rawLabel.length > maxChars) rawLabel.take(maxChars - 1) + "…" else rawLabel
                labelPaint.color = if (i == winningIndex && !isEliminatingSlice) {
                    BrassBright.toArgb()
                } else {
                    IvoryInk.toArgb()
                }
                labelPaint.textAlign = Paint.Align.RIGHT
                labelPaint.alpha = 255

                drawContext.canvas.nativeCanvas.apply {
                    save()
                    rotate(midAngle, cx, cy)
                    drawText(trimmed, cx + wheelR - 14.dp.toPx(), cy + labelPaint.textSize * 0.35f, labelPaint)
                    restore()
                }
            }
        }

        // 2. Dividers and rim rivets glide smoothly together as the winning slot closes
        for (i in 0 until count) {
            if (isEliminatingSlice && i == eliminatingIndex && winnerSweep < 0.8f) continue
            val rad = Math.toRadians(sliceAngles[i].toDouble())
            val bx = cx + (wheelR * cos(rad)).toFloat()
            val by = cy + (wheelR * sin(rad)).toFloat()
            drawLine(
                color = BrassMuted.copy(alpha = 0.78f),
                start = Offset(cx, cy),
                end = Offset(bx, by),
                strokeWidth = 1.4.dp.toPx()
            )
            drawCircle(
                color = BrassBright,
                radius = 2.8.dp.toPx(),
                center = Offset(
                    cx + ((outerR - 3.5.dp.toPx()) * cos(rad)).toFloat(),
                    cy + ((outerR - 3.5.dp.toPx()) * sin(rad)).toFloat()
                )
            )
        }

        // 3. Subtle brass seam flash right as the two neighboring dividers pinch shut
        if (isEliminatingSlice && eliminationProgress > 0.70f) {
            val seamT = ((eliminationProgress - 0.70f) / 0.30f).coerceIn(0f, 1f)
            val seamGlow = sin(seamT * PI).toFloat()
            val seamRad = Math.toRadians(origWinnerMid.toDouble())
            val cosR = cos(seamRad).toFloat()
            val sinR = sin(seamRad).toFloat()
            drawLine(
                color = BrassBright.copy(alpha = 0.85f * seamGlow),
                start = Offset(cx, cy),
                end = Offset(cx + wheelR * cosR, cy + wheelR * sinR),
                strokeWidth = (1.6f + 3.0f * seamGlow).dp.toPx()
            )
            drawCircle(
                color = BrassBright.copy(alpha = 0.9f * seamGlow),
                radius = (3.0f + 5.5f * seamGlow).dp.toPx(),
                center = Offset(
                    cx + (outerR - 3.5.dp.toPx()) * cosR,
                    cy + (outerR - 3.5.dp.toPx()) * sinR
                )
            )
        }

        // 4. Center brass hub
        drawCircle(color = TableFeltDeep, radius = 23.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = BrassGold, radius = 23.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.6.dp.toPx()))
        drawCircle(color = BrassBright, radius = 7.dp.toPx(), center = Offset(cx, cy))

        // 5. Lifted-off dissolving ghost slice + brass ember burst
        if (isEliminatingSlice) {
            val origStart = baseStarts[eliminatingIndex]
            val midRad = Math.toRadians(origWinnerMid.toDouble())
            val cosMid = cos(midRad).toFloat()
            val sinMid = sin(midRad).toFloat()
            val baseColor = WheelPalette[colorIndices.getOrElse(eliminatingIndex) { eliminatingIndex } % WheelPalette.size]

            val ghostT = (eliminationProgress / 0.72f).coerceIn(0f, 1f)
            val ghostEase = 1f - (1f - ghostT).pow(3)
            val ghostAlpha = (1f - ghostT).pow(1.4f)

            if (ghostAlpha > 0.01f) {
                val liftPx = 18.dp.toPx() * ghostEase
                val ghostScale = 1f + 0.045f * ghostEase
                val ghostFill = lerp(baseColor, BrassBright, 0.25f + 0.45f * ghostEase)
                val rawLabel = options.getOrElse(eliminatingIndex) { "" }
                val trimmed = if (rawLabel.length > maxChars) rawLabel.take(maxChars - 1) + "…" else rawLabel

                withTransform({
                    translate(left = cosMid * liftPx, top = sinMid * liftPx)
                    scale(scaleX = ghostScale, scaleY = ghostScale, pivot = Offset(cx, cy))
                }) {
                    drawArc(
                        color = ghostFill.copy(alpha = 0.92f * ghostAlpha),
                        startAngle = origStart,
                        sweepAngle = elimBaseSweep,
                        useCenter = true,
                        topLeft = wheelTopLeft,
                        size = wheelArcSize
                    )
                    drawArc(
                        color = BrassBright.copy(alpha = ghostAlpha),
                        startAngle = origStart,
                        sweepAngle = elimBaseSweep,
                        useCenter = true,
                        topLeft = wheelTopLeft,
                        size = wheelArcSize,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    labelPaint.color = BrassBright.toArgb()
                    labelPaint.textAlign = Paint.Align.RIGHT
                    labelPaint.alpha = (255f * ghostAlpha).toInt().coerceIn(0, 255)
                    drawContext.canvas.nativeCanvas.apply {
                        save()
                        rotate(origWinnerMid, cx, cy)
                        drawText(trimmed, cx + wheelR - 14.dp.toPx(), cy + labelPaint.textSize * 0.35f, labelPaint)
                        restore()
                    }
                    labelPaint.alpha = 255
                }
            }

            // Deterministic brass dust/spark particles fanning outward from the departing wedge
            for (spark in EliminationSparks) {
                val span = (0.88f - spark.delay).coerceAtLeast(0.1f)
                val p = ((eliminationProgress - spark.delay) / span).coerceIn(0f, 1f)
                if (p <= 0f || p >= 1f) continue
                val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
                val fadeOut = (1f - p).pow(1.6f)
                val alpha = fadeIn * fadeOut
                if (alpha <= 0.01f) continue

                val travelEase = 1f - (1f - p).pow(2)
                val ang = origStart + elimBaseSweep * spark.angleFrac +
                    (spark.angleFrac - 0.5f) * 8f * travelEase
                val sparkRad = Math.toRadians(ang.toDouble())
                val dist = wheelR * spark.radialFrac + spark.speedDp.dp.toPx() * travelEase
                val px = cx + dist * cos(sparkRad).toFloat()
                val py = cy + dist * sin(sparkRad).toFloat()
                val radius = spark.sizeDp.dp.toPx() * (1f - 0.45f * p)
                val color = if (spark.isIvory) IvoryInk else BrassBright

                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(px, py)
                )
            }
        }

        // 6. Top brass pointer with shadow & spring kick around pivot
        val ptrTopY = cy - outerR - 11.dp.toPx()
        val ptrBottomY = cy - wheelR + 14.dp.toPx()
        val ptr = Path().apply {
            moveTo(cx - 11.dp.toPx(), ptrTopY)
            lineTo(cx + 11.dp.toPx(), ptrTopY)
            lineTo(cx, ptrBottomY)
            close()
        }
        rotate(degrees = pointerAngle, pivot = Offset(cx, ptrTopY)) {
            drawPath(ptr, color = BrassBright)
            drawPath(ptr, color = TableFeltDeep, style = Stroke(width = 1.6.dp.toPx()))
        }
    }
}
