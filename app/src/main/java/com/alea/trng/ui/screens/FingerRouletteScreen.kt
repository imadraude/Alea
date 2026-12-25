package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Paint
import android.graphics.Typeface
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.WheelPalette
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

private enum class FingerMode(val label: String) {
    ONE("1"),
    MULTI("Кілька"),
    TEAMS("Групи"),
    ORDER("Порядок")
}

private data class ActiveFinger(
    val id: Long,
    val position: Offset,
    val colorIndex: Int
)

private data class FingerResultMarker(
    val id: Long,
    val position: Offset,
    val color: Color,
    val isHighlighted: Boolean,
    val badgeText: String? = null
)

private data class FingerRoundOutcome(
    val markers: List<FingerResultMarker>,
    val summary: String,
    val detail: String
)

private val GroupColors = listOf(
    Color(0xFFD4AF6A), // brass
    Color(0xFF34B37E), // emerald
    Color(0xFFEB6B6B), // crimson
    Color(0xFF7BD3EA), // sky
    Color(0xFFC596F5)  // violet
)

@Composable
fun FingerRouletteScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    var modeName by remember { mutableStateOf(FingerMode.ONE.name) }
    val mode = remember(modeName) {
        FingerMode.entries.firstOrNull { it.name == modeName } ?: FingerMode.ONE
    }
    var targetCount by remember { mutableIntStateOf(2) }
    var nextColorIdx by remember { mutableIntStateOf(0) }
    var lastEntropyFeedMs by remember { mutableLongStateOf(0L) }

    val activeFingers = remember { mutableStateMapOf<Long, ActiveFinger>() }
    var outcome by remember { mutableStateOf<FingerRoundOutcome?>(null) }
    var isLockedAfterWin by remember { mutableStateOf(false) }

    val countdown = remember { Animatable(0f) }

    val minRequired = when (mode) {
        FingerMode.ONE, FingerMode.ORDER -> 2
        FingerMode.MULTI -> targetCount.coerceAtLeast(2)
        FingerMode.TEAMS -> 2
    }

    val fingerKey = remember(activeFingers.keys.toList(), mode, targetCount, isLockedAfterWin) {
        if (isLockedAfterWin) {
            "locked"
        } else {
            "${mode.name}_${targetCount}_${activeFingers.keys.sorted().joinToString(",")}"
        }
    }

    LaunchedEffect(fingerKey) {
        val snapshot = activeFingers.values.toList()
        if (isLockedAfterWin || snapshot.size < minRequired) {
            countdown.snapTo(0f)
            return@LaunchedEffect
        }

        // Wait a beat, run countdown with escalating ticks, then commit TRNG decision
        countdown.snapTo(0f)
        val totalMs = if (reducedMotion) 600 else 2100
        val steps = if (reducedMotion) 1 else 3
        val perStepMs = totalMs / steps
        for (step in 1..steps) {
            if (!reducedMotion) {
                countdown.animateTo(
                    targetValue = step.toFloat() / steps.toFloat(),
                    animationSpec = tween(perStepMs, easing = LinearEasing)
                )
            } else {
                delay(perStepMs.toLong())
                countdown.snapTo(1f)
            }
            if (step < steps) haptics.tick() else haptics.snap()
        }

        // Lock current finger coordinates and pick result
        val live = activeFingers.values.toList()
        if (live.size < minRequired) {
            countdown.snapTo(0f)
            return@LaunchedEffect
        }

        val result: FingerRoundOutcome = when (mode) {
            FingerMode.ONE -> {
                val winnerIdx = trng.nextInt(live.size)
                val markers = live.mapIndexed { idx, f ->
                    val won = idx == winnerIdx
                    FingerResultMarker(
                        id = f.id,
                        position = f.position,
                        color = if (won) BrassBright else WheelPalette[f.colorIndex % WheelPalette.size],
                        isHighlighted = won,
                        badgeText = if (won) "★" else null
                    )
                }
                FingerRoundOutcome(
                    markers = markers,
                    summary = "Обрано 1 із ${live.size}",
                    detail = "1 переможець"
                )
            }
            FingerMode.MULTI -> {
                val k = minOf(targetCount, live.size)
                val winnerIndices = trng.sampleUnique(0, live.lastIndex, k).toSet()
                val markers = live.mapIndexed { idx, f ->
                    val won = idx in winnerIndices
                    FingerResultMarker(
                        id = f.id,
                        position = f.position,
                        color = if (won) BrassBright else WheelPalette[f.colorIndex % WheelPalette.size],
                        isHighlighted = won,
                        badgeText = if (won) "★" else null
                    )
                }
                FingerRoundOutcome(
                    markers = markers,
                    summary = "Обрано $k із ${live.size}",
                    detail = ukCount(k, "переможець", "переможці", "переможців")
                )
            }
            FingerMode.TEAMS -> {
                val groups = minOf(targetCount, live.size).coerceAtLeast(2)
                val order = live.indices.toMutableList()
                trng.shuffle(order)
                val teamByIdx = IntArray(live.size)
                order.forEachIndexed { pos, idx -> teamByIdx[idx] = pos % groups }
                val markers = live.mapIndexed { idx, f ->
                    val g = teamByIdx[idx]
                    FingerResultMarker(
                        id = f.id,
                        position = f.position,
                        color = GroupColors[g % GroupColors.size],
                        isHighlighted = true,
                        badgeText = "${g + 1}"
                    )
                }
                FingerRoundOutcome(
                    markers = markers,
                    summary = "Поділено на ${ukCount(groups, "групу", "групи", "груп")}",
                    detail = "${ukCount(live.size, "палець", "пальці", "пальців")} → $groups"
                )
            }
            FingerMode.ORDER -> {
                val order = live.indices.toMutableList()
                trng.shuffle(order)
                val rankByIdx = IntArray(live.size)
                order.forEachIndexed { rank, idx -> rankByIdx[idx] = rank + 1 }
                val markers = live.mapIndexed { idx, f ->
                    val r = rankByIdx[idx]
                    FingerResultMarker(
                        id = f.id,
                        position = f.position,
                        color = if (r == 1) BrassBright else WheelPalette[f.colorIndex % WheelPalette.size],
                        isHighlighted = true,
                        badgeText = "$r"
                    )
                }
                FingerRoundOutcome(
                    markers = markers,
                    summary = "Порядок 1–${live.size}",
                    detail = "Жереб черговості"
                )
            }
        }

        outcome = result
        isLockedAfterWin = true
        haptics.celebrate()
        onRecordHistory(ToolKind.FINGERS, result.summary, result.detail)
    }

    val pulse = if (!reducedMotion && (activeFingers.isNotEmpty() || outcome != null)) {
        val inf = rememberInfiniteTransition(label = "fingerPulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "fingerPulseVal"
        )
        v
    } else {
        0.5f
    }

    val badgePaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            color = TableFeltDeep.toArgb()
        }
    }

    fun resetRound() {
        activeFingers.clear()
        outcome = null
        isLockedAfterWin = false
        haptics.tick()
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Палець-жереб",
            subtitle = "Усі кладуть пальці одночасно — без списків",
            onBack = onBack,
            actions = {
                if (outcome != null) {
                    IconButton(onClick = ::resetRound, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Новий раунд",
                            tint = BrassGold
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AleaSegmentedBar(
                options = FingerMode.entries.map { it.label },
                selectedIndex = FingerMode.entries.indexOf(mode),
                onSelect = { idx ->
                    val nextMode = FingerMode.entries[idx]
                    modeName = nextMode.name
                    if (nextMode == FingerMode.MULTI && targetCount < 2) targetCount = 2
                    resetRound()
                }
            )

            AnimatedVisibility(visible = mode == FingerMode.MULTI || mode == FingerMode.TEAMS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (mode == FingerMode.MULTI) "Обрати:" else "Груп:",
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryMuted
                    )
                    (2..5).forEach { n ->
                        TactileChip(
                            text = "$n",
                            selected = targetCount == n,
                            onClick = {
                                targetCount = n
                                resetRound()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Full tactile multi-touch felt area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(TableFeltDeep)
                    .border(
                        width = 1.5.dp,
                        color = if (outcome != null) BrassGold.copy(alpha = 0.85f) else TableFeltBorder,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val nowMs = System.currentTimeMillis()
                                val feedEntropy = (nowMs - lastEntropyFeedMs) >= 45L && event.changes.isNotEmpty()
                                var waveSample = 0f

                                if (isLockedAfterWin) {
                                    val anyPressed = event.changes.any { it.pressed }
                                    if (!anyPressed) {
                                        // Ready for next round once everyone lifts their fingers
                                        activeFingers.clear()
                                    }
                                    val newlyDown = event.changes.any { it.pressed && !it.previousPressed }
                                    if (newlyDown && activeFingers.isEmpty()) {
                                        outcome = null
                                        isLockedAfterWin = false
                                    }
                                }

                                if (!isLockedAfterWin) {
                                    val aliveIds = HashSet<Long>()
                                    for (change in event.changes) {
                                        if (change.pressed) {
                                            aliveIds.add(change.id.value)
                                            val existing = activeFingers[change.id.value]
                                            if (existing == null) {
                                                activeFingers[change.id.value] = ActiveFinger(
                                                    id = change.id.value,
                                                    position = change.position,
                                                    colorIndex = nextColorIdx++
                                                )
                                                haptics.tick()
                                            } else {
                                                activeFingers[change.id.value] = existing.copy(
                                                    position = change.position
                                                )
                                            }
                                            waveSample = ((change.position.x + change.position.y) % 200f) / 100f - 1f
                                        } else {
                                            activeFingers.remove(change.id.value)
                                        }
                                        change.consume()
                                    }
                                    val stale = activeFingers.keys.filter { it !in aliveIds }
                                    stale.forEach { activeFingers.remove(it) }
                                }

                                if (feedEntropy) {
                                    val first = event.changes.first()
                                    val buf = ByteBuffer.allocate(16)
                                        .putInt(first.position.x.toBits())
                                        .putInt(first.position.y.toBits())
                                        .putLong(System.nanoTime())
                                        .array()
                                    trng.feedPhysicalEntropy(
                                        source = EntropySource.SENSORS,
                                        rawBytes = buf,
                                        waveformSamples = floatArrayOf(waveSample)
                                    )
                                    lastEntropyFeedMs = nowMs
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle geometric corner markings on the felt table
                    val gridAlpha = 0.08f
                    drawCircle(
                        color = BrassGold.copy(alpha = gridAlpha),
                        radius = minOf(w, h) * 0.32f,
                        center = Offset(w / 2f, h / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = BrassGold.copy(alpha = gridAlpha * 0.6f),
                        radius = minOf(w, h) * 0.44f,
                        center = Offset(w / 2f, h / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val ringBaseR = with(density) { 44.dp.toPx() }
                    val res = outcome
                    if (res != null) {
                        for (m in res.markers) {
                            val r = if (m.isHighlighted) ringBaseR * (1.06f + pulse * 0.14f) else ringBaseR * 0.85f
                            val alpha = if (m.isHighlighted) 1f else 0.25f

                            if (m.isHighlighted) {
                                drawCircle(
                                    color = m.color.copy(alpha = 0.20f + pulse * 0.18f),
                                    radius = r * 1.38f,
                                    center = m.position
                                )
                            }
                            drawCircle(
                                color = m.color.copy(alpha = alpha),
                                radius = r,
                                center = m.position
                            )
                            drawCircle(
                                color = (if (m.isHighlighted) IvoryInk else m.color).copy(alpha = alpha),
                                radius = r + 5.dp.toPx(),
                                center = m.position,
                                style = Stroke(width = if (m.isHighlighted) 3.dp.toPx() else 1.5.dp.toPx())
                            )
                            val badge = m.badgeText
                            if (badge != null) {
                                badgePaint.textSize = with(density) { 28.sp.toPx() }
                                badgePaint.color = TableFeltDeep.toArgb()
                                drawContext.canvas.nativeCanvas.drawText(
                                    badge,
                                    m.position.x,
                                    m.position.y + badgePaint.textSize * 0.35f,
                                    badgePaint
                                )
                            }
                        }
                    } else {
                        val prog = countdown.value
                        val list = activeFingers.values.toList()
                        for (f in list) {
                            val col = WheelPalette[f.colorIndex % WheelPalette.size]
                            val r = ringBaseR * (0.94f + pulse * 0.08f)
                            drawCircle(
                                color = col.copy(alpha = 0.85f),
                                radius = r,
                                center = f.position
                            )
                            drawCircle(
                                color = BrassBright.copy(alpha = 0.45f),
                                radius = r + 9.dp.toPx(),
                                center = f.position,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            if (prog > 0f) {
                                val arcR = r + 9.dp.toPx()
                                drawArc(
                                    color = BrassBright,
                                    startAngle = -90f,
                                    sweepAngle = 360f * prog,
                                    useCenter = false,
                                    topLeft = Offset(f.position.x - arcR, f.position.y - arcR),
                                    size = Size(arcR * 2f, arcR * 2f),
                                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }

                // Quiet centered hint while table is empty
                if (activeFingers.isEmpty() && outcome == null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Прикладіть пальці",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrassBright,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = when (mode) {
                                FingerMode.ONE -> "Щонайменше 2 пальці — оберу одного"
                                FingerMode.MULTI -> "Потрібно мінімум $minRequired — оберу $targetCount"
                                FingerMode.TEAMS -> "Покладіть пальці — поділю на $targetCount"
                                FingerMode.ORDER -> "Щонайменше 2 пальці — виставлю чергу 1, 2, 3…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom live status bar
            FeltCard(brassAccent = outcome != null, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = when {
                        outcome != null -> outcome!!.summary
                        activeFingers.size >= minRequired -> "Тримайте пальці…"
                        activeFingers.isNotEmpty() -> "Ще ${minRequired - activeFingers.size}…"
                        else -> "Готово до раунду"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (outcome != null) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (outcome != null) BrassBright else IvoryInk
                    )
                    Text(
                        text = if (outcome != null) {
                            "Відпустіть і почніть знову"
                        } else {
                            ukCount(activeFingers.size, "палець", "пальці", "пальців")
                        },
                        style = MonoReadoutMedium,
                        color = IvoryMuted
                    )
                }
            }
        }
    }
}
