package com.alea.trng.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private enum class WheelSheetMode {
    EDIT_CURRENT,
    CREATE_NEW
}

private val DefaultWheelOptions = listOf("Піца", "Суші", "Бургер", "Борщ", "Паста", "Шаурма")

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

    var removeWinner by rememberSaveable { mutableStateOf(false) }
    var lastWinner by remember { mutableStateOf<String?>(null) }
    var winningIndex by remember { mutableIntStateOf(-1) }
    var winnerSeq by remember { mutableIntStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf<WheelSheetMode?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wheelRotation = remember { Animatable(0f) }
    val pointerKick = remember { Animatable(0f) }

    // Keep state synced if initialPreset changes or the active preset was edited from Presets tab.
    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.items.size >= 2) {
            activePresetId = initialPreset.id
            activePresetName = initialPreset.name
            baseOptions = initialPreset.items
            options = initialPreset.items
            lastWinner = null
            winningIndex = -1
        }
    }

    LaunchedEffect(wheelPresets, activePresetId) {
        val current = activePresetId?.let { id -> wheelPresets.firstOrNull { it.id == id } }
        if (current != null && !isSpinning && current.name != activePresetName) {
            activePresetName = current.name
        }
    }

    // Physical pointer kick + haptic tick every time a divider passes top pointer (270 deg)
    LaunchedEffect(options) {
        var prevBucket = -1
        snapshotFlow { wheelRotation.value }.collectLatest { rot ->
            if (!isSpinning || options.isEmpty()) {
                prevBucket = -1
                return@collectLatest
            }
            val sweep = 360f / options.size
            val rel = ((270f - rot) % 360f + 360f) % 360f
            val bucket = floor(rel / sweep).toInt()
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
        if (isSpinning || options.size < 2) return
        val currentOptions = options
        scope.launch {
            isSpinning = true
            winningIndex = -1
            val winnerIdx = trng.nextInt(currentOptions.size)
            val sweep = 360f / currentOptions.size
            val innerOffset = (0.16f + trng.nextDouble().toFloat() * 0.68f) * sweep
            val segAngle = winnerIdx * sweep + innerOffset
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
            onRecordHistory(
                ToolKind.WHEEL,
                winner,
                "${activePresetName ?: "Вільне колесо"} • із ${currentOptions.size}"
            )
            if (removeWinner && currentOptions.size > 2) {
                options = currentOptions.filterIndexed { i, _ -> i != winnerIdx }
                winningIndex = -1
            }
            isSpinning = false
        }
    }

    val wasTrimmed = options.size < baseOptions.size

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Колесо фортуни",
            subtitle = "${ukCount(options.size, "сектор", "сектори", "секторів")} • ${activePresetName ?: "Вільне колесо"}",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { if (!isSpinning) sheetMode = WheelSheetMode.CREATE_NEW },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Нове колесо",
                        tint = BrassGold
                    )
                }
                IconButton(
                    onClick = { if (!isSpinning) sheetMode = WheelSheetMode.EDIT_CURRENT },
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
                                if (!isSpinning && preset.items.size >= 2) {
                                    haptics.tick()
                                    activePresetId = preset.id
                                    activePresetName = preset.name
                                    baseOptions = preset.items
                                    options = preset.items
                                    lastWinner = null
                                    winningIndex = -1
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
                    .pointerInput(isSpinning, options) {
                        detectTapGestures { spinWheel(directionSign = 1f) }
                    }
                    .pointerInput(isSpinning, options) {
                        var lastAngleDeg = 0f
                        var totalDeltaDeg = 0f
                        var lastStepTime = 0L
                        var lastVelocityDegPerSec = 0f
                        detectDragGestures(
                            onDragStart = { start ->
                                if (isSpinning) return@detectDragGestures
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastAngleDeg = (atan2(start.y - cy, start.x - cx) * (180.0 / PI)).toFloat()
                                totalDeltaDeg = 0f
                                lastVelocityDegPerSec = 0f
                                lastStepTime = System.currentTimeMillis()
                            },
                            onDrag = { change, _ ->
                                if (isSpinning) return@detectDragGestures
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
                                if (isSpinning) return@detectDragGestures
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
                    rotationDegrees = wheelRotation.value,
                    pointerAngle = pointerKick.value,
                    winningIndex = winningIndex,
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
                        enabled = !isSpinning,
                        onClick = {
                            options = baseOptions
                            winningIndex = -1
                            lastWinner = null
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
                enabled = !isSpinning && options.size >= 2,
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
                hasExistingPreset = !isCreate && activePresetId != null &&
                    wheelPresets.any { it.id == activePresetId && it.category == PresetCategory.WHEEL },
                onApplyOnly = { updated ->
                    baseOptions = updated
                    options = updated
                    lastWinner = null
                    winningIndex = -1
                    if (isCreate) {
                        activePresetId = null
                        activePresetName = null
                    }
                    sheetMode = null
                    haptics.snap()
                },
                onSavePreset = { name, updated ->
                    val existingWheel = !isCreate && wheelPresets.any {
                        it.id == activePresetId && it.category == PresetCategory.WHEEL
                    }
                    val targetId = if (isCreate || !existingWheel) {
                        "wheel_${System.currentTimeMillis()}"
                    } else {
                        activePresetId!!
                    }
                    val saved = SavedPreset(
                        id = targetId,
                        category = PresetCategory.WHEEL,
                        name = name,
                        items = updated
                    )
                    onSavePreset(saved)
                    activePresetId = saved.id
                    activePresetName = saved.name
                    baseOptions = saved.items
                    options = saved.items
                    lastWinner = null
                    winningIndex = -1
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
                            options = nextItems
                            lastWinner = null
                            winningIndex = -1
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

@Composable
private fun WheelEditorSheetContent(
    isCreateNew: Boolean,
    initialName: String,
    initialOptions: List<String>,
    hasExistingPreset: Boolean,
    onApplyOnly: (List<String>) -> Unit,
    onSavePreset: (String, List<String>) -> Unit,
    onRequestDelete: () -> Unit
) {
    var presetName by remember { mutableStateOf(initialName) }
    var newOptionText by remember { mutableStateOf("") }
    var bulkMode by remember { mutableStateOf(false) }
    var bulkText by remember { mutableStateOf(initialOptions.joinToString("\n")) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var editingText by remember { mutableStateOf("") }

    val draftOptions = remember {
        mutableStateListOf<String>().apply { addAll(initialOptions) }
    }

    fun addItem() {
        val clean = newOptionText.trim()
        if (clean.isNotEmpty()) {
            draftOptions.add(clean)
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

    val effectiveOptions = if (bulkMode) {
        bulkText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    } else {
        draftOptions.toList()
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
                        val parsed = bulkText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        draftOptions.clear()
                        draftOptions.addAll(parsed)
                        bulkMode = false
                    } else {
                        commitInlineEdit()
                        bulkText = draftOptions.joinToString("\n")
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
                label = { Text("Один сектор на рядок (мін. 2)") },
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
                text = "Сектори (${draftOptions.size}, мін. 2) — натисни на текст, щоб змінити",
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                IconButton(
                                    onClick = {
                                        if (draftOptions.size > 2) draftOptions.removeAt(idx)
                                    },
                                    enabled = draftOptions.size > 2,
                                    modifier = Modifier.size(48.dp)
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
                        if (canSave) onApplyOnly(effectiveOptions)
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
                        onSavePreset(finalName, effectiveOptions)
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
    rotationDegrees: Float,
    pointerAngle: Float,
    winningIndex: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    // Run the glow pulse ONLY when there is an actual winning segment so idle/spinning wheels stay 0-overhead.
    val winPulse = if (winningIndex >= 0) {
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
        val sweep = 360f / count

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

        for (i in 0 until count) {
            val start = rotationDegrees + i * sweep
            val segColor = WheelPalette[i % WheelPalette.size]
            drawArc(
                color = segColor,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(cx - wheelR, cy - wheelR),
                size = Size(wheelR * 2f, wheelR * 2f)
            )
            if (i == winningIndex) {
                drawArc(
                    color = BrassBright.copy(alpha = 0.22f * winPulse),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(cx - wheelR, cy - wheelR),
                    size = Size(wheelR * 2f, wheelR * 2f)
                )
                drawArc(
                    color = BrassBright.copy(alpha = winPulse),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(cx - wheelR, cy - wheelR),
                    size = Size(wheelR * 2f, wheelR * 2f),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
            val rad = Math.toRadians(start.toDouble())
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

            // Keep labels upright on the left hemisphere of the wheel
            val midAngle = start + sweep / 2f
            val normMid = ((midAngle % 360f) + 360f) % 360f
            val flipText = normMid in 90f..270f
            val rawLabel = options.getOrElse(i) { "" }
            val trimmed = if (rawLabel.length > maxChars) rawLabel.take(maxChars - 1) + "…" else rawLabel
            labelPaint.color = if (i == winningIndex) BrassBright.toArgb() else IvoryInk.toArgb()

            drawContext.canvas.nativeCanvas.apply {
                save()
                if (flipText) {
                    rotate(midAngle + 180f, cx, cy)
                    labelPaint.textAlign = Paint.Align.LEFT
                    drawText(trimmed, cx - wheelR + 14.dp.toPx(), cy + labelPaint.textSize * 0.35f, labelPaint)
                } else {
                    rotate(midAngle, cx, cy)
                    labelPaint.textAlign = Paint.Align.RIGHT
                    drawText(trimmed, cx + wheelR - 14.dp.toPx(), cy + labelPaint.textSize * 0.35f, labelPaint)
                }
                restore()
            }
        }

        // Center brass hub
        drawCircle(color = TableFeltDeep, radius = 23.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = BrassGold, radius = 23.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.6.dp.toPx()))
        drawCircle(color = BrassBright, radius = 7.dp.toPx(), center = Offset(cx, cy))

        // Top brass pointer with shadow & spring kick around pivot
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
