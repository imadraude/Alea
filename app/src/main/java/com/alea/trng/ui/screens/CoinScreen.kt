package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoinScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var coinCount by remember { mutableIntStateOf(1) }
    var isHeads by remember { mutableStateOf(true) }
    var seriesResults by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var totalHeads by remember { mutableIntStateOf(0) }
    var totalTails by remember { mutableIntStateOf(0) }
    var hasFlipped by remember { mutableStateOf(false) }
    var isFlipping by remember { mutableStateOf(false) }

    val rotX = remember { Animatable(0f) }
    val arcProgress = remember { Animatable(0f) }

    fun performFlip() {
        if (isFlipping) return
        scope.launch {
            isFlipping = true
            haptics.snap()

            val results = List(coinCount) { trng.nextBoolean() }
            val primaryHeads = results.first()
            val startRot = rotX.value % 360f
            val targetAngleMod = if (primaryHeads) 0f else 180f
            val spins = 4 * 360f
            val endRot = startRot + spins + ((targetAngleMod - startRot + 360f) % 360f)

            launch {
                arcProgress.snapTo(0f)
                arcProgress.animateTo(
                    1f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                )
            }
            rotX.animateTo(
                targetValue = endRot,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )

            isHeads = primaryHeads
            seriesResults = results
            hasFlipped = true
            val hCount = results.count { it }
            val tCount = results.size - hCount
            totalHeads += hCount
            totalTails += tCount
            haptics.thud()

            val summary = if (results.size == 1) {
                if (primaryHeads) "Орел" else "Решка"
            } else {
                "Орел: $hCount • Решка: $tCount"
            }
            val details = if (results.size > 1) {
                results.joinToString(" ") { if (it) "О" else "Р" }
            } else {
                "Серія сесії: Орел $totalHeads / Решка $totalTails"
            }
            onRecordHistory(ToolKind.COIN, summary, details)
            isFlipping = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Монетка",
            subtitle = "Фізичний TRNG • ${trng.activeSourceLabel()}",
            onBack = onBack,
            actions = {
                if (totalHeads + totalTails > 0) {
                    IconButton(
                        onClick = {
                            totalHeads = 0
                            totalTails = 0
                            seriesResults = emptyList()
                            hasFlipped = false
                            haptics.tick()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Скинути лічильник",
                            tint = BrassGold
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode selector: 1 coin or batch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1, 3, 5, 10).forEach { count ->
                    TactileChip(
                        text = when (count) {
                            1 -> "1 монета"
                            3 -> "3 монети"
                            else -> "$count монет"
                        },
                        selected = coinCount == count,
                        onClick = { coinCount = count },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Session tally
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Орел", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                        Text(
                            text = totalHeads.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrassBright
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Усього", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                        Text(
                            text = (totalHeads + totalTails).toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryInk
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Решка", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                        Text(
                            text = totalTails.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryInk
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // 3D Engraved Coin
            val liftScale = 1f + sin(arcProgress.value * Math.PI).toFloat() * 0.16f
            val normalizedRot = ((rotX.value % 360f) + 360f) % 360f
            val showFront = normalizedRot < 90f || normalizedRot > 270f

            Box(
                modifier = Modifier
                    .size(216.dp)
                    .graphicsLayer {
                        rotationX = rotX.value
                        scaleX = liftScale
                        scaleY = liftScale
                        cameraDistance = 12f * density
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = ::performFlip
                    ),
                contentAlignment = Alignment.Center
            ) {
                CoinArtwork(
                    isHeads = showFront,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationX = if (showFront) 0f else 180f
                        }
                )
            }

            // Result headline
            Text(
                text = when {
                    isFlipping -> "Монета в повітрі…"
                    !hasFlipped -> "Натисни на монету або кнопку"
                    seriesResults.size == 1 -> if (isHeads) "ОРЕЛ" else "РЕШКА"
                    else -> {
                        val h = seriesResults.count { it }
                        val t = seriesResults.size - h
                        "Орел: $h  •  Решка: $t"
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                color = if (hasFlipped && !isFlipping) BrassBright else IvoryMuted
            )

            if (seriesResults.size > 1 && !isFlipping) {
                var visibleCount by remember(seriesResults) { mutableIntStateOf(0) }
                LaunchedEffect(seriesResults) {
                    visibleCount = 0
                    for (i in 1..seriesResults.size) {
                        visibleCount = i
                        delay(50)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    seriesResults.forEachIndexed { idx, heads ->
                        AnimatedVisibility(
                            visible = idx < visibleCount,
                            enter = fadeIn(tween(150)) + scaleIn(
                                initialScale = 0.5f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                            )
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (heads) BrassGold else TableFeltDeep,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (heads) BrassBright else TableFeltBorder
                                ),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (heads) "О" else "Р",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (heads) TableFeltDeep else IvoryInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            BrassButton(
                text = if (coinCount == 1) "Підкинути монету" else "Підкинути $coinCount монет",
                onClick = ::performFlip,
                enabled = !isFlipping,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CoinArtwork(
    isHeads: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val rimBrush = if (isHeads) {
                Brush.linearGradient(
                    colors = listOf(BrassBright, BrassGold, BrassMuted, BrassGold)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFDCE2DF), Color(0xFF98A39E), Color(0xFF6B7570), Color(0xFFBEC7C3))
                )
            }
            val faceBrush = if (isHeads) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2B2416), Color(0xFF1A160D)),
                    center = center,
                    radius = r
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2A24), Color(0xFF0E1814)),
                    center = center,
                    radius = r
                )
            }

            drawCircle(brush = rimBrush, radius = r, center = center)
            drawCircle(brush = faceBrush, radius = r * 0.88f, center = center)

            val trimColor = if (isHeads) BrassGold else Color(0xFFBEC7C3)
            // Reeding / ticks
            for (deg in 0 until 360 step 15) {
                val rad = Math.toRadians(deg.toDouble())
                val p1 = Offset(
                    center.x + (r * 0.81f * cos(rad)).toFloat(),
                    center.y + (r * 0.81f * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (r * 0.86f * cos(rad)).toFloat(),
                    center.y + (r * 0.86f * sin(rad)).toFloat()
                )
                drawLine(color = trimColor.copy(alpha = 0.55f), start = p1, end = p2, strokeWidth = 1.5.dp.toPx())
            }

            drawCircle(
                color = trimColor.copy(alpha = 0.7f),
                radius = r * 0.78f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            if (isHeads) {
                // Geometric crown/crest
                val crest = Path().apply {
                    moveTo(center.x - r * 0.28f, center.y + r * 0.10f)
                    lineTo(center.x - r * 0.34f, center.y - r * 0.16f)
                    lineTo(center.x - r * 0.14f, center.y - r * 0.02f)
                    lineTo(center.x, center.y - r * 0.28f)
                    lineTo(center.x + r * 0.14f, center.y - r * 0.02f)
                    lineTo(center.x + r * 0.34f, center.y - r * 0.16f)
                    lineTo(center.x + r * 0.28f, center.y + r * 0.10f)
                    close()
                }
                drawPath(crest, color = BrassBright, style = Stroke(width = 2.4.dp.toPx()))
                drawLine(
                    color = BrassGold,
                    start = Offset(center.x - r * 0.26f, center.y + r * 0.18f),
                    end = Offset(center.x + r * 0.26f, center.y + r * 0.18f),
                    strokeWidth = 2.4.dp.toPx()
                )
            } else {
                // Geometric 8-point compass star
                val star = Path()
                for (i in 0 until 16) {
                    val angle = Math.toRadians((i * 22.5 - 90.0))
                    val radLen = if (i % 2 == 0) r * 0.32f else r * 0.13f
                    val x = center.x + (radLen * cos(angle)).toFloat()
                    val y = center.y - r * 0.04f + (radLen * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = Color(0xFFDCE2DF), style = Stroke(width = 2.dp.toPx()))
            }
        }
        Text(
            text = if (isHeads) "ОРЕЛ" else "РЕШКА",
            style = MaterialTheme.typography.labelMedium,
            color = if (isHeads) BrassBright else Color(0xFFDCE2DF),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp)
        )
    }
}
