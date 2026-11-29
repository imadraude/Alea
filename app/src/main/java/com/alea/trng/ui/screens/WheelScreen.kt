package com.alea.trng.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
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
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.WheelPalette
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private enum class WheelSheetMode {
    EDIT_CURRENT,
    CREATE_NEW
}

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
    val wheelPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.WHEEL }
    }

    var activePresetId by remember { mutableStateOf<String?>(initialPreset?.id ?: wheelPresets.firstOrNull()?.id) }
    var activePresetName by remember { mutableStateOf<String?>(initialPreset?.name ?: wheelPresets.firstOrNull()?.name) }
    var options by remember {
        mutableStateOf(
            initialPreset?.items?.takeIf { it.size >= 2 }
                ?: wheelPresets.firstOrNull()?.items?.takeIf { it.size >= 2 }
                ?: listOf("Піца", "Суші", "Бургер", "Борщ", "Паста", "Шаурма")
        )
    }

    var removeWinner by remember { mutableStateOf(false) }
    var lastWinner by remember { mutableStateOf<String?>(null) }
    var winnerSeq by remember { mutableStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf<WheelSheetMode?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wheelRotation = remember { Animatable(0f) }
    val pointerKick = remember { Animatable(0f) }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.category == PresetCategory.WHEEL && initialPreset.items.size >= 2) {
            activePresetId = initialPreset.id
            activePresetName = initialPreset.name
            options = initialPreset.items
            lastWinner = null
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
            prevBucket = bucket
        }
    }

    fun spinWheel() {
        if (isSpinning || options.size < 2) return
        val currentOptions = options
        scope.launch {
            isSpinning = true
            val winnerIdx = trng.nextInt(currentOptions.size)
            val sweep = 360f / currentOptions.size
            val innerOffset = (0.15f + trng.nextDouble().toFloat() * 0.70f) * sweep
            val segAngle = winnerIdx * sweep + innerOffset
            val desiredMod = ((270f - segAngle) % 360f + 360f) % 360f
            val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
            val deltaMod = (desiredMod - currentMod + 360f) % 360f
            val extraTurns = (5 + trng.nextInt(3)) * 360f
            val targetRotation = wheelRotation.value + extraTurns + deltaMod

            wheelRotation.animateTo(
                targetValue = targetRotation,
                animationSpec = tween(
                    durationMillis = 3600,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1.0f)
                )
            )

            val winner = currentOptions[winnerIdx]
            lastWinner = winner
            winnerSeq++
            haptics.celebrate()
            onRecordHistory(
                ToolKind.WHEEL,
                winner,
                "${activePresetName ?: "Колесо"} • із ${currentOptions.size} варіантів"
            )
            if (removeWinner && currentOptions.size > 2) {
                options = currentOptions.filterIndexed { i, _ -> i != winnerIdx }
            }
            isSpinning = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Колесо фортуни",
            subtitle = "${options.size} секторів • ${trng.activeSourceLabel()}",
            onBack = onBack,
            actions = {
                IconButton(onClick = { if (!isSpinning) sheetMode = WheelSheetMode.CREATE_NEW }) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Нове колесо",
                        tint = BrassGold
                    )
                }
                IconButton(onClick = { if (!isSpinning) sheetMode = WheelSheetMode.EDIT_CURRENT }) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Редагувати колесо",
                        tint = IvoryInk
                    )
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
            // Presets row with "+ Нове колесо" right up front
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isSpinning) { sheetMode = WheelSheetMode.CREATE_NEW },
                        shape = RoundedCornerShape(12.dp),
                        color = TableFeltElevated,
                        border = BorderStroke(1.dp, BrassGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                text = "Нове колесо",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrassBright
                            )
                        }
                    }
                }
                items(wheelPresets, key = { it.id }) { preset ->
                    TactileChip(
                        text = preset.name,
                        selected = activePresetId == preset.id,
                        onClick = {
                            if (!isSpinning && preset.items.size >= 2) {
                                activePresetId = preset.id
                                activePresetName = preset.name
                                options = preset.items
                                lastWinner = null
                            }
                        }
                    )
                }
            }

            // Clear manage bar for the active wheel / preset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeltOutlineButton(
                    text = "Змінити сектори (${options.size})",
                    onClick = { if (!isSpinning) sheetMode = WheelSheetMode.EDIT_CURRENT },
                    brassBorder = true,
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                if (activePresetId != null && wheelPresets.any { it.id == activePresetId }) {
                    Surface(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable(enabled = !isSpinning) { showDeleteConfirm = true },
                        shape = RoundedCornerShape(13.dp),
                        color = TableFeltSurface,
                        border = BorderStroke(1.dp, CrimsonSuit.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Видалити пресет",
                                tint = CrimsonSuit,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Видалити",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonSuit
                            )
                        }
                    }
                }
            }

            // Wheel Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .aspectRatio(1f)
                    .pointerInput(isSpinning, options) {
                        detectTapGestures { spinWheel() }
                    },
                contentAlignment = Alignment.Center
            ) {
                WheelCanvas(
                    options = options,
                    rotationDegrees = wheelRotation.value,
                    pointerAngle = pointerKick.value,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Winner card with animated pop
            FeltCard(brassAccent = lastWinner != null, modifier = Modifier.fillMaxWidth()) {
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
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "wheelWinner"
                    ) { (spinning, _, winner) ->
                        Text(
                            text = if (spinning) "Колесо обертається…" else (winner ?: "Натисни на колесо"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (winner != null && !spinning) BrassBright else IvoryMuted
                        )
                    }
                }
            }

            // Remove winner toggle
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Прибирати переможця",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Text(
                            text = "Кожен наступний спін без уже обраного пункту",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    }
                    Switch(
                        checked = removeWinner,
                        onCheckedChange = { removeWinner = it },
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

            BrassButton(
                text = "Крутити колесо",
                onClick = ::spinWheel,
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
                hasExistingPreset = !isCreate && activePresetId != null && wheelPresets.any { it.id == activePresetId },
                onApplyOnly = { updated ->
                    options = updated
                    lastWinner = null
                    if (isCreate) {
                        activePresetId = null
                        activePresetName = null
                    }
                    sheetMode = null
                },
                onSavePreset = { name, updated ->
                    val targetId = if (isCreate || activePresetId == null) {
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
                    options = saved.items
                    lastWinner = null
                    sheetMode = null
                },
                onDeleteExisting = {
                    val id = activePresetId
                    if (id != null) {
                        onDeletePreset(id)
                        val fallback = wheelPresets.firstOrNull { it.id != id }
                        activePresetId = fallback?.id
                        activePresetName = fallback?.name
                        if (fallback != null && fallback.items.size >= 2) {
                            options = fallback.items
                        }
                        lastWinner = null
                    }
                    sheetMode = null
                }
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = TableFeltSurface,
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
                            val fallback = wheelPresets.firstOrNull { it.id != id }
                            activePresetId = fallback?.id
                            activePresetName = fallback?.name
                            if (fallback != null && fallback.items.size >= 2) {
                                options = fallback.items
                            }
                            lastWinner = null
                        }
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
private fun WheelEditorSheetContent(
    isCreateNew: Boolean,
    initialName: String,
    initialOptions: List<String>,
    hasExistingPreset: Boolean,
    onApplyOnly: (List<String>) -> Unit,
    onSavePreset: (String, List<String>) -> Unit,
    onDeleteExisting: () -> Unit
) {
    var presetName by remember { mutableStateOf(initialName) }
    var newOptionText by remember { mutableStateOf("") }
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isCreateNew) "Нове колесо" else "Сектори колеса",
            style = MaterialTheme.typography.headlineMedium,
            color = IvoryInk
        )

        OutlinedTextField(
            value = presetName,
            onValueChange = { presetName = it },
            label = { Text("Назва пресета (напр. Настільні ігри)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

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
                color = BrassGold
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Додати",
                        tint = TableFeltDeep
                    )
                }
            }
        }

        Text(
            text = "Сектори (${draftOptions.size}, мінімум 2)",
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
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(WheelPalette[idx % WheelPalette.size])
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyLarge,
                            color = IvoryInk,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (draftOptions.size > 2) draftOptions.removeAt(idx)
                            },
                            enabled = draftOptions.size > 2,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Прибрати сектор",
                                tint = if (draftOptions.size > 2) CrimsonSuit else IvoryMuted.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isCreateNew) {
                FeltOutlineButton(
                    text = "Лише застосувати",
                    onClick = {
                        if (draftOptions.size >= 2) onApplyOnly(draftOptions.toList())
                    },
                    enabled = draftOptions.size >= 2
                )
            }
            BrassButton(
                text = if (isCreateNew) "Зберегти нове колесо" else "Зберегти пресет",
                onClick = {
                    if (draftOptions.size >= 2) {
                        val finalName = presetName.trim().ifEmpty { "Моє колесо" }
                        onSavePreset(finalName, draftOptions.toList())
                    }
                },
                enabled = draftOptions.size >= 2,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasExistingPreset) {
            TextButton(
                onClick = onDeleteExisting,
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
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = IvoryInk.toArgb()
            textAlign = Paint.Align.RIGHT
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension / 2f - 14.dp.toPx()
        val wheelR = outerR - 8.dp.toPx()
        val count = maxOf(1, options.size)
        val sweep = 360f / count

        drawCircle(color = TableFeltDeep, radius = outerR, center = Offset(cx, cy))
        drawCircle(
            color = BrassGold,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        labelPaint.textSize = when {
            count <= 6 -> 14.dp.toPx()
            count <= 10 -> 12.dp.toPx()
            else -> 10.dp.toPx()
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
            val rad = Math.toRadians(start.toDouble())
            val bx = cx + (wheelR * cos(rad)).toFloat()
            val by = cy + (wheelR * sin(rad)).toFloat()
            drawLine(
                color = BrassMuted.copy(alpha = 0.8f),
                start = Offset(cx, cy),
                end = Offset(bx, by),
                strokeWidth = 1.4.dp.toPx()
            )
            drawCircle(
                color = BrassBright,
                radius = 2.6.dp.toPx(),
                center = Offset(
                    cx + ((outerR - 3.dp.toPx()) * cos(rad)).toFloat(),
                    cy + ((outerR - 3.dp.toPx()) * sin(rad)).toFloat()
                )
            )

            val midAngle = start + sweep / 2f
            val rawLabel = options.getOrElse(i) { "" }
            val trimmed = if (rawLabel.length > 14) rawLabel.take(13) + "…" else rawLabel
            drawContext.canvas.nativeCanvas.apply {
                save()
                rotate(midAngle, cx, cy)
                drawText(trimmed, cx + wheelR - 14.dp.toPx(), cy + labelPaint.textSize * 0.35f, labelPaint)
                restore()
            }
        }

        // Center brass hub
        drawCircle(color = TableFeltDeep, radius = 22.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = BrassGold, radius = 22.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.5.dp.toPx()))
        drawCircle(color = BrassBright, radius = 7.dp.toPx(), center = Offset(cx, cy))

        // Top brass pointer with spring kick around pivot
        val ptrTopY = cy - outerR - 10.dp.toPx()
        val ptrBottomY = cy - wheelR + 14.dp.toPx()
        val ptr = Path().apply {
            moveTo(cx - 11.dp.toPx(), ptrTopY)
            lineTo(cx + 11.dp.toPx(), ptrTopY)
            lineTo(cx, ptrBottomY)
            close()
        }
        rotate(degrees = pointerAngle, pivot = Offset(cx, ptrTopY)) {
            drawPath(ptr, color = BrassBright)
            drawPath(ptr, color = TableFeltDeep, style = Stroke(width = 1.5.dp.toPx()))
        }
    }
}
