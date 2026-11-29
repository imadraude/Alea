package com.alea.trng.ui.screens

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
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
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.WheelPalette
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun WheelScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    presets: List<SavedPreset>,
    initialPreset: SavedPreset?,
    onSavePreset: (SavedPreset) -> Unit,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var options by remember {
        mutableStateOf(
            listOf("Піца", "Суші", "Бургер", "Борщ", "Паста", "Шаурма")
        )
    }
    var removeWinner by remember { mutableStateOf(false) }
    var lastWinner by remember { mutableStateOf<String?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }

    val wheelRotation = remember { Animatable(0f) }

    LaunchedEffect(initialPreset?.id) {
        if (initialPreset != null && initialPreset.category == PresetCategory.WHEEL && initialPreset.items.size >= 2) {
            options = initialPreset.items
            lastWinner = null
        }
    }

    // Emit subtle haptic tick each time a segment boundary passes the top pointer (270 deg)
    LaunchedEffect(options) {
        var prevBucket = -1
        snapshotFlow { wheelRotation.value }.collectLatest { rot ->
            if (!isSpinning || options.isEmpty()) return@collectLatest
            val sweep = 360f / options.size
            val rel = ((270f - rot) % 360f + 360f) % 360f
            val bucket = floor(rel / sweep).toInt()
            if (prevBucket != -1 && bucket != prevBucket) {
                haptics.tick()
            }
            prevBucket = bucket
        }
    }

    val wheelPresets = remember(presets) {
        presets.filter { it.category == PresetCategory.WHEEL }
    }

    fun spinWheel() {
        if (isSpinning || options.size < 2) return
        val currentOptions = options
        scope.launch {
            isSpinning = true
            val winnerIdx = trng.nextInt(currentOptions.size)
            val sweep = 360f / currentOptions.size
            // Target angle within winner segment with slight natural offset inside [15%, 85%]
            val innerOffset = (0.15f + trng.nextDouble().toFloat() * 0.70f) * sweep
            val segAngle = winnerIdx * sweep + innerOffset
            // Segment i starts at `wheelRotation + i * sweep`. Pointer is at 270 deg (top).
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
            haptics.celebrate()
            onRecordHistory(
                ToolKind.WHEEL,
                winner,
                "Із ${currentOptions.size} варіантів"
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
                IconButton(onClick = { if (!isSpinning) showEditor = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Редагувати варіанти",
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (wheelPresets.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(wheelPresets, key = { it.id }) { preset ->
                        TactileChip(
                            text = preset.name,
                            selected = options == preset.items,
                            onClick = {
                                if (!isSpinning && preset.items.size >= 2) {
                                    options = preset.items
                                    lastWinner = null
                                }
                            }
                        )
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
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Winner card
            FeltCard(brassAccent = lastWinner != null, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isSpinning) "Колесо обертається…" else (lastWinner ?: "Натисни на колесо"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (lastWinner != null && !isSpinning) BrassBright else IvoryMuted
                    )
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

    if (showEditor) {
        WheelEditorDialog(
            currentOptions = options,
            onDismiss = { showEditor = false },
            onApply = { updated, saveName ->
                options = updated
                lastWinner = null
                if (!saveName.isNullOrBlank()) {
                    onSavePreset(
                        SavedPreset(
                            id = "wheel_${System.currentTimeMillis()}",
                            category = PresetCategory.WHEEL,
                            name = saveName.trim(),
                            items = updated
                        )
                    )
                }
                showEditor = false
            }
        )
    }
}

@Composable
private fun WheelCanvas(
    options: List<String>,
    rotationDegrees: Float,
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

        // Brass outer bezel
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
            // Rim rivet at each segment divider
            drawCircle(
                color = BrassBright,
                radius = 2.6.dp.toPx(),
                center = Offset(
                    cx + ((outerR - 3.dp.toPx()) * cos(rad)).toFloat(),
                    cy + ((outerR - 3.dp.toPx()) * sin(rad)).toFloat()
                )
            )

            // Radial label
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

        // Top brass pointer
        val ptrTopY = cy - outerR - 10.dp.toPx()
        val ptrBottomY = cy - wheelR + 14.dp.toPx()
        val ptr = Path().apply {
            moveTo(cx - 11.dp.toPx(), ptrTopY)
            lineTo(cx + 11.dp.toPx(), ptrTopY)
            lineTo(cx, ptrBottomY)
            close()
        }
        drawPath(ptr, color = BrassBright)
        drawPath(ptr, color = TableFeltDeep, style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
private fun WheelEditorDialog(
    currentOptions: List<String>,
    onDismiss: () -> Unit,
    onApply: (List<String>, String?) -> Unit
) {
    var text by remember { mutableStateOf(currentOptions.joinToString("\n")) }
    var presetName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TableFeltSurface,
        title = { Text("Варіанти колеса", color = IvoryInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("По одному варіанту в рядку (мін. 2)") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Зберегти як пресет (необов'язково)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val list = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    if (list.size >= 2) {
                        onApply(list, presetName.takeIf { it.isNotBlank() })
                    }
                }
            ) {
                Text("Застосувати", color = BrassGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = IvoryMuted)
            }
        }
    )
}
