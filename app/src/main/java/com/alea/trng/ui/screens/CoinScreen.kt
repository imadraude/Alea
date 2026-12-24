package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.ShakeToActEffect
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CoinCountOptions = listOf(1, 3, 5, 10)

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
    val reducedMotion = rememberReducedMotion()

    var coinCount by rememberSaveable { mutableIntStateOf(1) }
    var isHeads by rememberSaveable { mutableStateOf(true) }
    var seriesResults by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var totalHeads by rememberSaveable { mutableIntStateOf(0) }
    var totalTails by rememberSaveable { mutableIntStateOf(0) }
    var hasFlipped by rememberSaveable { mutableStateOf(false) }
    var isFlipping by remember { mutableStateOf(false) }

    val rotX = remember { Animatable(0f) }
    val arcProgress = remember { Animatable(0f) }
    val landingBounce = remember { Animatable(1f) }

    fun performFlip(extraSpins: Int = 0) {
        if (isFlipping) return
        scope.launch {
            isFlipping = true
            haptics.snap()

            val results = List(coinCount) { trng.nextBoolean() }
            val primaryHeads = results.first()
            val startRot = rotX.value % 360f
            val targetAngleMod = if (primaryHeads) 0f else 180f

            if (reducedMotion) {
                rotX.snapTo(targetAngleMod)
                arcProgress.snapTo(0f)
            } else {
                val spins = (4 + extraSpins.coerceIn(0, 3)) * 360f
                val endRot = startRot + spins + ((targetAngleMod - startRot + 360f) % 360f)
                val dur = 820 + extraSpins * 140
                launch {
                    arcProgress.snapTo(0f)
                    arcProgress.animateTo(
                        1f,
                        animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
                    )
                }
                rotX.animateTo(
                    targetValue = endRot,
                    animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
                )
            }

            isHeads = primaryHeads
            seriesResults = results
            hasFlipped = true
            val hCount = results.count { it }
            val tCount = results.size - hCount
            totalHeads += hCount
            totalTails += tCount
            haptics.thud()

            if (!reducedMotion) {
                landingBounce.snapTo(0.92f)
                landingBounce.animateTo(
                    1f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                )
            }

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

    ShakeToActEffect(enabled = !isFlipping, onShake = { performFlip(1) })

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Монетка",
            subtitle = "Свайп вгору або струсни телефон • ${trng.activeSourceLabel()}",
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
                        },
                        modifier = Modifier.size(48.dp)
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
            // Compact segmented selector — never truncates on small widths
            AleaSegmentedBar(
                options = CoinCountOptions.map { "×$it" },
                selectedIndex = CoinCountOptions.indexOf(coinCount).coerceAtLeast(0),
                onSelect = { idx ->
                    coinCount = CoinCountOptions[idx]
                    haptics.tick()
                }
            )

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

            // 3D Engraved Coin with flight lift + dynamic felt shadow + swipe up gesture
            val arcSine = sin(arcProgress.value * PI).toFloat()
            val liftScale = (1f + arcSine * 0.18f) * landingBounce.value
            val normalizedRot = ((rotX.value % 360f) + 360f) % 360f
            val showFront = normalizedRot < 90f || normalizedRot > 270f
            val sheenShift = sin(normalizedRot * (PI / 180.0)).toFloat()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .graphicsLayer {
                            rotationX = rotX.value
                            scaleX = liftScale
                            scaleY = liftScale
                            translationY = -arcSine * 36f
                            cameraDistance = 12f * density
                        }
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = "Монета. Натисни або свайпни вгору, щоб підкинути."
                            stateDescription = when {
                                isFlipping -> "Обертається"
                                !hasFlipped -> "Не підкидалась"
                                isHeads -> "Орел"
                                else -> "Решка"
                            }
                        }
                        .clickable(
                            enabled = !isFlipping,
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { performFlip(0) }
                        )
                        .pointerInput(isFlipping) {
                            var dragSum = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragSum = 0f },
                                onVerticalDrag = { _, dragAmount -> dragSum += dragAmount },
                                onDragEnd = {
                                    if (!isFlipping && dragSum < -48f) {
                                        val extra = ((-dragSum) / 180f).toInt().coerceIn(0, 2)
                                        performFlip(extra)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CoinArtwork(
                        isHeads = showFront,
                        sheenShift = sheenShift,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationX = if (showFront) 0f else 180f
                            }
                    )
                }

                // Dynamic table shadow shrinks & softens as coin rises
                val shadowFactor = (1f - arcSine * 0.48f).coerceIn(0.45f, 1f)
                Box(
                    modifier = Modifier
                        .size(width = (138f * shadowFactor).dp, height = (14f * shadowFactor).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.42f * shadowFactor),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // Result headline
            Text(
                text = when {
                    isFlipping -> "Монета в повітрі…"
                    !hasFlipped -> "Натисни або свайпни вгору"
                    seriesResults.size == 1 -> if (isHeads) "ОРЕЛ" else "РЕШКА"
                    else -> {
                        val h = seriesResults.count { it }
                        val t = seriesResults.size - h
                        "Орел: $h • Решка: $t"
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                color = if (hasFlipped && !isFlipping) BrassBright else IvoryMuted
            )

            if (seriesResults.size > 1 && !isFlipping) {
                var visibleCount by remember(seriesResults) { mutableIntStateOf(0) }
                LaunchedEffect(seriesResults) {
                    if (reducedMotion) {
                        visibleCount = seriesResults.size
                    } else {
                        visibleCount = 0
                        for (i in 1..seriesResults.size) {
                            visibleCount = i
                            delay(55)
                        }
                    }
                }
                Text(
                    text = "Монета вгорі показує перший результат серії",
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryMuted
                )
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
                                border = BorderStroke(
                                    if (idx == 0) 2.dp else 1.dp,
                                    if (heads) BrassBright else TableFeltBorder
                                ),
                                modifier = Modifier
                                    .size(38.dp)
                                    .semantics {
                                        contentDescription = "Монета ${idx + 1}: ${if (heads) "Орел" else "Решка"}"
                                    }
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
                text = if (coinCount == 1) {
                    "Підкинути монету"
                } else {
                    "Підкинути ${ukCount(coinCount, "монету", "монети", "монет")}"
                },
                onClick = { performFlip(0) },
                enabled = !isFlipping,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CoinArtwork(
    isHeads: Boolean,
    sheenShift: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val rimBrush = if (isHeads) {
                Brush.linearGradient(
                    colors = listOf(BrassBright, BrassGold, BrassMuted, BrassGold),
                    start = Offset(0f, r * sheenShift),
                    end = Offset(size.width, size.height - r * sheenShift)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFDCE2DF), Color(0xFF98A39E), Color(0xFF6B7570), Color(0xFFBEC7C3)),
                    start = Offset(0f, r * sheenShift),
                    end = Offset(size.width, size.height - r * sheenShift)
                )
            }
            val faceBrush = if (isHeads) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2F2616), Color(0xFF1A160D)),
                    center = Offset(center.x, center.y - r * 0.2f * sheenShift),
                    radius = r
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1D3029), Color(0xFF0E1814)),
                    center = Offset(center.x, center.y - r * 0.2f * sheenShift),
                    radius = r
                )
            }

            drawCircle(brush = rimBrush, radius = r, center = center)
            drawCircle(brush = faceBrush, radius = r * 0.88f, center = center)

            val trimColor = if (isHeads) BrassGold else Color(0xFFBEC7C3)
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
                color = trimColor.copy(alpha = 0.72f),
                radius = r * 0.78f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Subtle sweeping metallic sheen
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                    start = Offset(0f, center.y - r * 0.5f + r * sheenShift * 0.5f),
                    end = Offset(size.width, center.y + r * 0.5f + r * sheenShift * 0.5f)
                ),
                radius = r * 0.88f,
                center = center
            )

            if (isHeads) {
                val crest = Path().apply {
                    moveTo(center.x - r * 0.27f, center.y + r * 0.04f)
                    lineTo(center.x - r * 0.33f, center.y - r * 0.20f)
                    lineTo(center.x - r * 0.14f, center.y - r * 0.06f)
                    lineTo(center.x, center.y - r * 0.32f)
                    lineTo(center.x + r * 0.14f, center.y - r * 0.06f)
                    lineTo(center.x + r * 0.33f, center.y - r * 0.20f)
                    lineTo(center.x + r * 0.27f, center.y + r * 0.04f)
                    close()
                }
                drawPath(crest, color = BrassBright, style = Stroke(width = 2.4.dp.toPx()))
                drawLine(
                    color = BrassGold,
                    start = Offset(center.x - r * 0.25f, center.y + r * 0.12f),
                    end = Offset(center.x + r * 0.25f, center.y + r * 0.12f),
                    strokeWidth = 2.4.dp.toPx()
                )
            } else {
                val star = Path()
                for (i in 0 until 16) {
                    val angle = Math.toRadians((i * 22.5 - 90.0))
                    val radLen = if (i % 2 == 0) r * 0.30f else r * 0.12f
                    val x = center.x + (radLen * cos(angle)).toFloat()
                    val y = center.y - r * 0.08f + (radLen * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = Color(0xFFDCE2DF), style = Stroke(width = 2.dp.toPx()))
            }
        }
        // Positioned inside safe lower band with maxLines=1 so font scaling never collides with emblem
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 46.dp, vertical = 34.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = if (isHeads) "ОРЕЛ" else "РЕШКА",
                style = MaterialTheme.typography.labelLarge,
                color = if (isHeads) BrassBright else Color(0xFFDCE2DF),
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
