package com.alea.trng.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SpinnerSkin(val label: String) {
    ARROW("Стрілка"),
    BOTTLE("Пляшечка")
}

@Composable
fun SpinnerScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    var skinName by rememberSaveable { mutableStateOf(SpinnerSkin.ARROW.name) }
    val skin = remember(skinName) { SpinnerSkin.entries.firstOrNull { it.name == skinName } ?: SpinnerSkin.ARROW }
    var showScale by rememberSaveable { mutableStateOf(true) }
    var isSpinning by remember { mutableStateOf(false) }
    var landedAngle by remember { mutableDoubleStateOf(0.0) }
    var hasSpun by remember { mutableStateOf(false) }

    val rotation = remember { Animatable(0f) }

    fun compassLabel(deg: Double): String {
        val norm = ((deg % 360.0) + 360.0) % 360.0
        val dirs = listOf("Пн", "Пн-Сх", "Сх", "Пд-Сх", "Пд", "Пд-Зх", "Зх", "Пн-Зх")
        val idx = (((norm + 22.5) / 45.0).toInt()) % 8
        return dirs[idx]
    }

    fun spin(directionSign: Float = 1f, extraBoostTurns: Int = 0) {
        if (isSpinning) return
        scope.launch {
            isSpinning = true
            haptics.snap()
            val targetDeg = trng.nextDoubleRange(0.0, 360.0)
            val currentMod = ((rotation.value % 360f) + 360f) % 360f
            val desiredMod = targetDeg.toFloat()

            if (reducedMotion) {
                rotation.snapTo(desiredMod)
            } else {
                val baseTurns = (5 + trng.nextInt(3) + extraBoostTurns.coerceIn(0, 3)) * 360f
                val delta = if (directionSign >= 0f) {
                    (desiredMod - currentMod + 360f) % 360f
                } else {
                    -((currentMod - desiredMod + 360f) % 360f)
                }
                val finalTarget = rotation.value + directionSign * baseTurns + delta
                val duration = (2900 + extraBoostTurns * 260).coerceAtMost(4000)
                rotation.animateTo(
                    targetValue = finalTarget,
                    animationSpec = tween(durationMillis = duration, easing = AleaMotion.WheelDecel)
                )
            }

            landedAngle = targetDeg
            hasSpun = true
            haptics.celebrate()
            val rounded = targetDeg.roundToInt() % 360
            onRecordHistory(
                ToolKind.SPINNER,
                "$rounded° (${compassLabel(targetDeg)})",
                skin.label
            )
            isSpinning = false
        }
    }

    val cardinalPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            color = BrassBright.toArgb()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Стрілка 360°",
            subtitle = "Поклади телефон у центр столу й крутни",
            onBack = onBack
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
                options = SpinnerSkin.entries.map { it.label },
                selectedIndex = SpinnerSkin.entries.indexOf(skin),
                onSelect = { idx ->
                    skinName = SpinnerSkin.entries[idx].name
                    haptics.tick()
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .aspectRatio(1f)
                    .pointerInput(isSpinning) {
                        detectTapGestures { spin(1f) }
                    }
                    .pointerInput(isSpinning) {
                        var lastAngleDeg = 0f
                        var totalDelta = 0f
                        var lastVel = 0f
                        var lastTime = 0L
                        detectDragGestures(
                            onDragStart = { start ->
                                if (isSpinning) return@detectDragGestures
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastAngleDeg = (atan2(start.y - cy, start.x - cx) * (180.0 / PI)).toFloat()
                                totalDelta = 0f
                                lastVel = 0f
                                lastTime = System.currentTimeMillis()
                            },
                            onDrag = { change, _ ->
                                if (isSpinning) return@detectDragGestures
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val cur = (atan2(change.position.y - cy, change.position.x - cx) * (180.0 / PI)).toFloat()
                                var d = cur - lastAngleDeg
                                if (d > 180f) d -= 360f
                                if (d < -180f) d += 360f
                                lastAngleDeg = cur
                                totalDelta += d
                                val now = System.currentTimeMillis()
                                val dt = (now - lastTime).coerceAtLeast(1L)
                                lastVel = (d / dt) * 1000f
                                lastTime = now
                                val buf = ByteBuffer.allocate(12)
                                    .putFloat(change.position.x)
                                    .putFloat(change.position.y)
                                    .putInt(now.toInt())
                                    .array()
                                trng.feedPhysicalEntropy(EntropySource.SENSORS, buf)
                                scope.launch { rotation.snapTo(rotation.value + d) }
                            },
                            onDragEnd = {
                                if (isSpinning) return@detectDragGestures
                                if (abs(lastVel) > 130f || abs(totalDelta) > 16f) {
                                    val dir = if (lastVel != 0f) if (lastVel > 0f) 1f else -1f else if (totalDelta >= 0f) 1f else -1f
                                    val boost = (abs(lastVel) / 500f).toInt().coerceIn(0, 3)
                                    spin(dir, boost)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension / 2f - 10.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1A342A), TableFeltDeep),
                            center = Offset(cx, cy),
                            radius = outerR
                        ),
                        radius = outerR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = BrassGold,
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    if (showScale) {
                        for (deg in 0 until 360 step 15) {
                            val isMajor = deg % 90 == 0
                            val isMid = deg % 45 == 0
                            val len = when {
                                isMajor -> 14.dp.toPx()
                                isMid -> 10.dp.toPx()
                                else -> 6.dp.toPx()
                            }
                            val rad = Math.toRadians((deg - 90).toDouble())
                            val cosR = cos(rad).toFloat()
                            val sinR = sin(rad).toFloat()
                            drawLine(
                                color = if (isMajor) BrassBright else BrassMuted.copy(alpha = 0.7f),
                                start = Offset(cx + (outerR - len) * cosR, cy + (outerR - len) * sinR),
                                end = Offset(cx + (outerR - 3.dp.toPx()) * cosR, cy + (outerR - 3.dp.toPx()) * sinR),
                                strokeWidth = if (isMajor) 2.4.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        cardinalPaint.textSize = with(density) { 14.sp.toPx() }
                        val labelR = outerR - 27.dp.toPx()
                        listOf("Пн" to -90.0, "Сх" to 0.0, "Пд" to 90.0, "Зх" to 180.0).forEach { (txt, a) ->
                            val rad = Math.toRadians(a)
                            drawContext.canvas.nativeCanvas.drawText(
                                txt,
                                cx + labelR * cos(rad).toFloat(),
                                cy + labelR * sin(rad).toFloat() + cardinalPaint.textSize * 0.35f,
                                cardinalPaint
                            )
                        }
                    }

                    // Rotating pointer (arrow or glass bottle)
                    rotate(degrees = rotation.value, pivot = Offset(cx, cy)) {
                        val len = outerR * 0.72f
                        if (skin == SpinnerSkin.ARROW) {
                            // Front half (brass/crimson tip)
                            val north = Path().apply {
                                moveTo(cx, cy - len)
                                lineTo(cx + 18.dp.toPx(), cy)
                                lineTo(cx - 18.dp.toPx(), cy)
                                close()
                            }
                            val south = Path().apply {
                                moveTo(cx, cy + len * 0.68f)
                                lineTo(cx + 14.dp.toPx(), cy)
                                lineTo(cx - 14.dp.toPx(), cy)
                                close()
                            }
                            drawPath(north, color = BrassBright)
                            drawPath(north, color = CrimsonSuit, style = Stroke(width = 2.dp.toPx()))
                            drawPath(south, color = Color(0xFF28473C))
                            drawPath(south, color = BrassMuted, style = Stroke(width = 1.6.dp.toPx()))
                        } else {
                            // Top-down stylized emerald glass bottle pointing UP (-Y)
                            val bottleBody = Path().apply {
                                moveTo(cx - 24.dp.toPx(), cy + len * 0.62f)
                                lineTo(cx + 24.dp.toPx(), cy + len * 0.62f)
                                lineTo(cx + 26.dp.toPx(), cy - len * 0.14f)
                                cubicTo(
                                    cx + 24.dp.toPx(), cy - len * 0.42f,
                                    cx + 10.dp.toPx(), cy - len * 0.48f,
                                    cx + 9.dp.toPx(), cy - len * 0.86f
                                )
                                lineTo(cx - 9.dp.toPx(), cy - len * 0.86f)
                                cubicTo(
                                    cx - 10.dp.toPx(), cy - len * 0.48f,
                                    cx - 24.dp.toPx(), cy - len * 0.42f,
                                    cx - 26.dp.toPx(), cy - len * 0.14f
                                )
                                close()
                            }
                            drawPath(
                                bottleBody,
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0xFF145940), EmeraldPulse.copy(alpha = 0.85f), Color(0xFF0F3D2C))
                                )
                            )
                            drawPath(bottleBody, color = BrassBright.copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx()))
                            // Bottle neck cap ring
                            drawCircle(color = BrassGold, radius = 9.5.dp.toPx(), center = Offset(cx, cy - len * 0.88f))
                            drawCircle(color = TableFeltDeep, radius = 5.dp.toPx(), center = Offset(cx, cy - len * 0.88f))
                        }
                    }

                    // Center pivot pin
                    drawCircle(color = TableFeltDeep, radius = 14.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = BrassGold, radius = 14.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.2.dp.toPx()))
                    drawCircle(color = BrassBright, radius = 5.dp.toPx(), center = Offset(cx, cy))
                }
            }

            FeltCard(brassAccent = hasSpun, elevated = hasSpun, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isSpinning -> "Крутиться…"
                            hasSpun -> "${landedAngle.roundToInt() % 360}° • ${compassLabel(landedAngle)}"
                            else -> "Крутни пальцем або натисни"
                        },
                        style = if (hasSpun && !isSpinning) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge,
                        color = if (hasSpun && !isSpinning) BrassBright else IvoryMuted
                    )
                    if (hasSpun && !isSpinning) {
                        Text("0° = верх", style = MonoReadoutMedium, color = IvoryMuted)
                    }
                }
            }

            FeltCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Шкала градусів", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                    AleaSwitch(checked = showScale, onCheckedChange = { showScale = it })
                }
            }

            BrassButton(
                text = "Крутити",
                onClick = { spin(1f) },
                enabled = !isSpinning,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
