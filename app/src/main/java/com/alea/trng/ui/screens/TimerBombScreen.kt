package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.formatUk
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonCard
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private enum class BombState {
    IDLE,
    RUNNING,
    PAUSED,
    BOOM
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerBombScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()

    var minSeconds by rememberSaveable { mutableIntStateOf(10) }
    var maxSeconds by rememberSaveable { mutableIntStateOf(30) }
    var tickHaptics by rememberSaveable { mutableStateOf(true) }
    var flashOnBoom by rememberSaveable { mutableStateOf(true) }

    var state by remember { mutableStateOf(BombState.IDLE) }
    var targetTotalMs by remember { mutableLongStateOf(0L) }
    var remainingMs by remember { mutableLongStateOf(0L) }
    var lastActualSeconds by remember { mutableDoubleStateOf(0.0) }
    var boomFlashAlpha by remember { mutableStateOf(false) }

    val low = minOf(minSeconds, maxSeconds)
    val high = maxOf(minSeconds, maxSeconds)

    fun startTimer() {
        val chosenMs = trng.nextLongRange(low * 1000L, high * 1000L)
        targetTotalMs = chosenMs
        remainingMs = chosenMs
        state = BombState.RUNNING
        boomFlashAlpha = false
        haptics.snap()
    }

    LaunchedEffect(state) {
        if (state == BombState.RUNNING) {
            var lastTickAt = System.currentTimeMillis()
            var lastStepMs = System.currentTimeMillis()
            while (state == BombState.RUNNING && remainingMs > 0L) {
                delay(50L)
                val now = System.currentTimeMillis()
                val dt = now - lastStepMs
                lastStepMs = now
                remainingMs = (remainingMs - dt).coerceAtLeast(0L)
                // Uniform pulse every ~1s so it never spoils how much time is left
                if (tickHaptics && now - lastTickAt >= 1000L && remainingMs > 0L) {
                    lastTickAt = now
                    haptics.tick()
                }
            }
            if (state == BombState.RUNNING && remainingMs <= 0L) {
                state = BombState.BOOM
                lastActualSeconds = targetTotalMs / 1000.0
                boomFlashAlpha = flashOnBoom && !reducedMotion
                haptics.celebrate()
                onRecordHistory(
                    ToolKind.TIMER,
                    formatUk("%.1f с", lastActualSeconds),
                    "Інтервал $low–$high с"
                )
                delay(180)
                haptics.thud()
                delay(220)
                boomFlashAlpha = false
            }
        }
    }

    val pulse = if (!reducedMotion && state == BombState.RUNNING) {
        val inf = rememberInfiniteTransition(label = "bombPulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(540), RepeatMode.Reverse),
            label = "bombPulseVal"
        )
        v
    } else {
        0f
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ToolTopBar(
                title = "Таймер-сюрприз",
                subtitle = "Випадковий час без підказки залишку",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeltCard(
                    brassAccent = state == BombState.RUNNING || state == BombState.BOOM,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BombGraphic(
                            state = state,
                            pulse = pulse,
                            modifier = Modifier.size(164.dp)
                        )
                        when (state) {
                            BombState.IDLE -> {
                                Text(
                                    text = "$low – $high с",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = BrassBright
                                )
                                Text(
                                    text = "Спрацює у випадкову мить у цьому інтервалі",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            BombState.RUNNING -> {
                                Text(
                                    text = "Відлік іде…",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = AmberWarn
                                )
                                Text(
                                    text = "Точний момент приховано",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted
                                )
                            }
                            BombState.PAUSED -> {
                                Text(
                                    text = "Пауза",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = IvoryInk
                                )
                                Text(
                                    text = "Можна продовжити або скинути раунд",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted
                                )
                            }
                            BombState.BOOM -> {
                                Text(
                                    text = "БАХ!",
                                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CrimsonSuit
                                )
                                Text(
                                    text = "Тривало ${formatUk("%.1f с", lastActualSeconds)}",
                                    style = MonoReadoutMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                                    color = BrassBright
                                )
                            }
                        }
                    }
                }

                // Controls depend on running state
                when (state) {
                    BombState.IDLE, BombState.BOOM -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                5 to 15,
                                10 to 30,
                                15 to 45,
                                30 to 90,
                                60 to 180
                            ).forEach { (lo, hi) ->
                                TactileChip(
                                    text = if (hi >= 120) "${lo / 60}–${hi / 60} хв" else "$lo–$hi с",
                                    selected = low == lo && high == hi,
                                    onClick = {
                                        minSeconds = lo
                                        maxSeconds = hi
                                        haptics.tick()
                                    }
                                )
                            }
                        }

                        FeltCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SecondsStepperRow(
                                    label = "Мінімум",
                                    value = minSeconds,
                                    onChange = {
                                        minSeconds = it.coerceIn(3, 300)
                                        haptics.tick()
                                    }
                                )
                                SecondsStepperRow(
                                    label = "Максимум",
                                    value = maxSeconds,
                                    onChange = {
                                        maxSeconds = it.coerceIn(3, 300)
                                        haptics.tick()
                                    }
                                )
                                AnimatedVisibility(visible = minSeconds > maxSeconds) {
                                    Text(
                                        text = "Візьму інтервал $low–$high с",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberWarn
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Рівномірне тикання", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                        Text("Раз на секунду — не видає кінець", style = MaterialTheme.typography.labelSmall, color = IvoryMuted)
                                    }
                                    AleaSwitch(checked = tickHaptics, onCheckedChange = { tickHaptics = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Спалах екрана при спрацюванні", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                    AleaSwitch(checked = flashOnBoom, onCheckedChange = { flashOnBoom = it })
                                }
                            }
                        }

                        BrassButton(
                            text = if (state == BombState.BOOM) "Запустити ще раз" else "Запалити ґніт",
                            onClick = ::startTimer,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BombState.RUNNING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FeltOutlineButton(
                                text = "Скинути",
                                onClick = {
                                    state = BombState.IDLE
                                    haptics.tick()
                                }
                            )
                            BrassButton(
                                text = "Пауза",
                                onClick = {
                                    state = BombState.PAUSED
                                    haptics.tick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    BombState.PAUSED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FeltOutlineButton(
                                text = "Скинути",
                                onClick = {
                                    state = BombState.IDLE
                                    haptics.tick()
                                }
                            )
                            BrassButton(
                                text = "Продовжити",
                                onClick = {
                                    state = BombState.RUNNING
                                    haptics.snap()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        if (boomFlashAlpha) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CrimsonSuit.copy(alpha = 0.42f))
            )
        }
    }
}

@Composable
private fun SecondsStepperRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit
) {
    val step = when {
        value < 30 -> 5
        value < 120 -> 10
        else -> 15
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((value - step).coerceAtLeast(3)) },
                enabled = value > 3
            ) {
                Icon(Icons.Outlined.Remove, "Менше", tint = if (value > 3) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
            }
            Text(
                text = if (value >= 60 && value % 60 == 0) "${value / 60} хв" else "$value с",
                style = MonoReadoutMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                color = BrassBright,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = { onChange((value + step).coerceAtMost(300)) },
                enabled = value < 300
            ) {
                Icon(Icons.Outlined.Add, "Більше", tint = if (value < 300) BrassGold else IvoryMuted.copy(alpha = 0.35f))
            }
        }
    }
}

@Composable
private fun BombGraphic(
    state: BombState,
    pulse: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.57f
        val r = size.minDimension * 0.32f * (if (state == BombState.RUNNING) 1f + pulse * 0.055f else 1f)

        if (state == BombState.BOOM) {
            // Starburst explosion
            val rays = 14
            val path = Path()
            for (i in 0 until rays * 2) {
                val a = Math.toRadians((i * (180.0 / rays) - 90.0))
                val rad = if (i % 2 == 0) size.minDimension * 0.48f else size.minDimension * 0.24f
                val x = cx + (rad * cos(a)).toFloat()
                val y = size.height / 2f + (rad * sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, brush = Brush.radialGradient(listOf(BrassBright, AmberWarn, CrimsonSuit)))
            drawPath(path, color = TableFeltDeep, style = Stroke(width = 2.dp.toPx()))
            return@Canvas
        }

        // Glow ring while ticking
        if (state == BombState.RUNNING) {
            drawCircle(
                color = AmberWarn.copy(alpha = 0.14f + pulse * 0.18f),
                radius = r * (1.28f + pulse * 0.12f),
                center = Offset(cx, cy)
            )
        }

        // Brass collar & fuse
        drawRoundRect(
            color = BrassGold,
            topLeft = Offset(cx - 12.dp.toPx(), cy - r - 12.dp.toPx()),
            size = Size(24.dp.toPx(), 16.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        val fusePath = Path().apply {
            moveTo(cx, cy - r - 12.dp.toPx())
            quadraticTo(cx + 8.dp.toPx(), cy - r - 30.dp.toPx(), cx + 24.dp.toPx(), cy - r - 22.dp.toPx())
        }
        drawPath(fusePath, color = BrassMuted, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

        // Animated spark at tip of fuse
        if (state == BombState.RUNNING) {
            val sparkR = (6f + pulse * 4f).dp.toPx()
            drawCircle(color = AmberWarn, radius = sparkR, center = Offset(cx + 24.dp.toPx(), cy - r - 22.dp.toPx()))
            drawCircle(color = BrassBright, radius = sparkR * 0.5f, center = Offset(cx + 24.dp.toPx(), cy - r - 22.dp.toPx()))
        }

        // Cast-iron / emerald-obsidian sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF394D46), Color(0xFF14211C), Color(0xFF0A120F)),
                center = Offset(cx - r * 0.28f, cy - r * 0.30f),
                radius = r * 1.25f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = if (state == BombState.RUNNING) AmberWarn else BrassGold,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.4.dp.toPx())
        )
        // Specular highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = r * 0.18f,
            center = Offset(cx - r * 0.32f, cy - r * 0.32f)
        )
        if (state == BombState.PAUSED) {
            drawRoundRect(
                color = CrimsonCard,
                topLeft = Offset(cx - 10.dp.toPx(), cy - 14.dp.toPx()),
                size = Size(7.dp.toPx(), 28.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
            drawRoundRect(
                color = CrimsonCard,
                topLeft = Offset(cx + 3.dp.toPx(), cy - 14.dp.toPx()),
                size = Size(7.dp.toPx(), 28.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }
    }
}
