package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val CoinCountOptions = listOf(1, 3, 5, 10)
private val CoinDiameter = 176.dp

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
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    var coinCount by rememberSaveable { mutableIntStateOf(1) }
    var isHeads by rememberSaveable { mutableStateOf(true) }
    var seriesResults by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var totalHeads by rememberSaveable { mutableIntStateOf(0) }
    var totalTails by rememberSaveable { mutableIntStateOf(0) }
    var hasFlipped by rememberSaveable { mutableStateOf(false) }
    var isFlipping by remember { mutableStateOf(false) }

    // Continuous 3D flight & landing physics state
    val flightProgress = remember { Animatable(0f) } // 0 -> 1 ballistic toss
    val bounceProgress = remember { Animatable(1f) } // 0 -> 1 post-impact bounce & wobble
    val impactRipple = remember { Animatable(1f) }   // 0 -> 1 felt shockwave + brass sparks

    var spinStartDeg by remember { mutableFloatStateOf(0f) }
    var spinEndDeg by remember { mutableFloatStateOf(0f) }
    var flightPeakDp by remember { mutableFloatStateOf(118f) }
    var tiltZPeak by remember { mutableFloatStateOf(0f) }
    var tiltYPeak by remember { mutableFloatStateOf(0f) }
    var inFlightPhase by remember { mutableStateOf(false) }
    var currentAngleDeg by remember { mutableFloatStateOf(0f) }

    val sparkAngles = remember {
        FloatArray(10) { i -> (i * 36f + (if (i % 2 == 0) 8f else -8f)) }
    }

    fun performFlip(extraPower: Int = 0) {
        if (isFlipping) return
        scope.launch {
            isFlipping = true
            haptics.snap()

            val results = List(coinCount) { trng.nextBoolean() }
            val primaryHeads = results.first()
            val targetMod = if (primaryHeads) 0f else 180f

            if (reducedMotion) {
                currentAngleDeg = targetMod
                spinStartDeg = targetMod
                spinEndDeg = targetMod
                inFlightPhase = false
                flightProgress.snapTo(0f)
                bounceProgress.snapTo(1f)
                impactRipple.snapTo(1f)
            } else {
                val power = extraPower.coerceIn(0, 2)
                val baseTurns = (6 + trng.nextInt(2) + power) * 360f
                val startMod = ((currentAngleDeg % 360f) + 360f) % 360f
                val alignDelta = (targetMod - startMod + 360f) % 360f
                spinStartDeg = startMod
                spinEndDeg = startMod + baseTurns + alignDelta
                flightPeakDp = 114f + power * 18f + trng.nextInt(14).toFloat()
                tiltZPeak = ((trng.nextDouble().toFloat() * 2f) - 1f) * 14f
                tiltYPeak = ((trng.nextDouble().toFloat() * 2f) - 1f) * 18f

                inFlightPhase = true
                bounceProgress.snapTo(1f)
                impactRipple.snapTo(1f)
                flightProgress.snapTo(0f)

                val flightDuration = 820 + power * 120
                flightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = flightDuration, easing = LinearEasing)
                )

                // Exact impact moment on felt table
                currentAngleDeg = targetMod
                inFlightPhase = false
                haptics.thud()

                launch {
                    impactRipple.snapTo(0f)
                    impactRipple.animateTo(1f, tween(durationMillis = 520, easing = LinearEasing))
                }
                launch {
                    delay(175)
                    haptics.tick()
                }
                bounceProgress.snapTo(0f)
                bounceProgress.animateTo(1f, tween(durationMillis = 420, easing = LinearEasing))
            }

            isHeads = primaryHeads
            seriesResults = results
            hasFlipped = true
            val hCount = results.count { it }
            val tCount = results.size - hCount
            totalHeads += hCount
            totalTails += tCount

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

    // Derive instantaneous 3D kinematics
    val t = flightProgress.value
    val b = bounceProgress.value
    val bDecay = (1f - b).pow(2)

    val flightAngle = if (inFlightPhase) {
        // Fast launch velocity, smooth aerodynamic spin-down
        val spinEase = 1f - (1f - t).toDouble().pow(1.68).toFloat()
        spinStartDeg + (spinEndDeg - spinStartDeg) * spinEase
    } else {
        // Subtle post-impact wobble on felt before settling flat
        val settleWobble = if (b < 1f) sin(b * PI * 3.0).toFloat() * bDecay * 28f else 0f
        currentAngleDeg + settleWobble
    }

    // Ballistic gravity parabola h(t) = 4t(1-t)
    val heightDp = when {
        inFlightPhase -> 4f * t * (1f - t) * flightPeakDp
        b < 1f -> abs(sin(b * PI * 2.0)).toFloat() * bDecay * 22f
        else -> 0f
    }
    val heightNorm = (heightDp / 130f).coerceIn(0f, 1f)

    val tiltZDeg = when {
        inFlightPhase -> sin(t * PI).toFloat() * tiltZPeak
        b < 1f -> sin(b * PI * 3.0).toFloat() * bDecay * (if (tiltZPeak >= 0f) 6f else -6f)
        else -> 0f
    }
    val tiltYDeg = if (inFlightPhase) sin(t * 2f * PI).toFloat() * tiltYPeak else 0f
    val perspectiveScale = 1f + heightNorm * 0.30f

    val thetaRad = flightAngle * (PI / 180.0)
    val cosT = cos(thetaRad).toFloat()
    val sinT = sin(thetaRad).toFloat()
    val absCosT = abs(cosT)
    val showHeadsFace = cosT >= 0f

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Монетка",
            subtitle = "Свайпни вгору або струсни • ${trng.activeSourceLabel()}",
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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AleaSegmentedBar(
                options = CoinCountOptions.map { "×$it" },
                selectedIndex = CoinCountOptions.indexOf(coinCount).coerceAtLeast(0),
                onSelect = { idx ->
                    coinCount = CoinCountOptions[idx]
                    haptics.tick()
                }
            )

            // Compact session tally
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Орел", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                        Text(totalHeads.toString(), style = MaterialTheme.typography.headlineMedium, color = BrassBright)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Усього", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                        Text((totalHeads + totalTails).toString(), style = MaterialTheme.typography.headlineMedium, color = IvoryInk)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Решка", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                        Text(totalTails.toString(), style = MaterialTheme.typography.headlineMedium, color = IvoryInk)
                    }
                }
            }

            // Dedicated ballistic stage with headroom so the coin flies high without colliding with the tally card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(332.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Fixed felt landing pad: dynamic shadow + impact shockwave + sparks
                val ripple = impactRipple.value
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val cx = size.width / 2f
                    val baseY = size.height - 34.dp.toPx()

                    // Ground shadow reacts to both coin height and tilt angle
                    val shadowWidth = (156.dp.toPx() * (1f + heightNorm * 0.34f))
                    val shadowHeight = (26.dp.toPx() * (0.45f + 0.55f * absCosT) * (1f + heightNorm * 0.55f))
                    val shadowAlpha = (0.55f - heightNorm * 0.33f).coerceIn(0.14f, 0.55f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                            center = Offset(cx, baseY),
                            radius = shadowWidth * 0.58f
                        ),
                        topLeft = Offset(cx - shadowWidth / 2f, baseY - shadowHeight / 2f),
                        size = Size(shadowWidth, shadowHeight)
                    )

                    // Subtle impact ring + brass dust sparks on landing
                    if (ripple < 1f) {
                        val ringAlpha = (1f - ripple).pow(1.6f)
                        val rx = 64.dp.toPx() + ripple * 96.dp.toPx()
                        val ry = 14.dp.toPx() + ripple * 22.dp.toPx()
                        drawOval(
                            color = BrassBright.copy(alpha = 0.55f * ringAlpha),
                            topLeft = Offset(cx - rx, baseY - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = (2.2.dp.toPx() * (1f - ripple * 0.5f)))
                        )
                        for (deg in sparkAngles) {
                            val rad = Math.toRadians(deg.toDouble())
                            val dist = 48.dp.toPx() + ripple * 76.dp.toPx()
                            val px = cx + (cos(rad) * dist).toFloat()
                            val py = baseY + (sin(rad) * dist * 0.24f).toFloat() - sin(ripple * PI).toFloat() * 14.dp.toPx()
                            drawCircle(
                                color = BrassBright.copy(alpha = 0.78f * ringAlpha),
                                radius = (2.4.dp.toPx() * (1f - ripple * 0.5f)),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // True extruded 3D coin: solid milled rim + foreshortened face
                val translationYPx = with(density) { -heightDp.dp.toPx() }
                val edgeHalfPx = with(density) { 6.5.dp.toPx() }

                Box(
                    modifier = Modifier
                        .padding(bottom = 26.dp)
                        .size(CoinDiameter)
                        .zIndex(2f)
                        .graphicsLayer {
                            translationY = translationYPx
                            scaleX = perspectiveScale
                            scaleY = perspectiveScale
                            rotationZ = tiltZDeg
                            rotationY = tiltYDeg
                            cameraDistance = 14f * density.density
                        }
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
                                    if (!isFlipping && dragSum < -40f) {
                                        val extra = ((-dragSum) / 140f).toInt().coerceIn(0, 2)
                                        performFlip(extra)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ExtrudedCoin3D(
                        showHeadsFace = showHeadsFace,
                        absCosT = absCosT,
                        sinT = sinT,
                        edgeHalfPx = edgeHalfPx,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Result headline
            Text(
                text = when {
                    isFlipping -> "У повітрі…"
                    !hasFlipped -> "Натисни або свайпни вгору"
                    seriesResults.size == 1 -> if (isHeads) "ОРЕЛ" else "РЕШКА"
                    else -> {
                        val h = seriesResults.count { it }
                        val tRes = seriesResults.size - h
                        "Орел: $h • Решка: $tRes"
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
                    text = "На монеті — перший кидок серії",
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

            Spacer(Modifier.height(2.dp))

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

/**
 * Renders a physically thick coin by layering a milled metallic cylinder edge
 * behind the foreshortened face disc, so the coin never vanishes to a 0px sliver at 90°/270°.
 */
@Composable
private fun ExtrudedCoin3D(
    showHeadsFace: Boolean,
    absCosT: Float,
    sinT: Float,
    edgeHalfPx: Float,
    modifier: Modifier = Modifier
) {
    val edgeShift = sinT * edgeHalfPx
    val faceOffsetY = edgeShift * 0.65f
    val backEdgeY = -edgeShift * 0.85f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Metallic cylinder edge (visible whenever coin is tilted)
        if (abs(sinT) > 0.04f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val ry = (r * absCosT).coerceAtLeast(1f)
                val edgeBrush = if (showHeadsFace) {
                    Brush.horizontalGradient(
                        listOf(
                            BrassMuted,
                            BrassGold,
                            BrassBright,
                            BrassGold,
                            Color(0xFF5D4B28)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF5C6662),
                            Color(0xFF98A39E),
                            Color(0xFFDCE2DF),
                            Color(0xFF98A39E),
                            Color(0xFF4F5955)
                        )
                    )
                }
                val slices = 16
                for (i in 0..slices) {
                    val f = i.toFloat() / slices
                    val sliceY = backEdgeY + (faceOffsetY - backEdgeY) * f
                    drawOval(
                        brush = edgeBrush,
                        topLeft = Offset(cx - r, cy + sliceY - ry),
                        size = Size(r * 2f, ry * 2f)
                    )
                }
                // Crisp vertical reeding grooves around the visible rim band
                val grooveColor = Color.Black.copy(alpha = 0.22f)
                val minY = minOf(backEdgeY, faceOffsetY)
                val maxY = maxOf(backEdgeY, faceOffsetY)
                val bandH = maxY - minY
                if (bandH > 2f) {
                    for (k in -10..10) {
                        val frac = k / 10.5f
                        val xOff = sin(frac * (PI / 2.0)).toFloat() * r * 0.96f
                        val edgeY = sqrtSafe(1f - (xOff / r) * (xOff / r)) * ry * (if (sinT > 0f) -1f else 1f)
                        drawLine(
                            color = grooveColor,
                            start = Offset(cx + xOff, cy + minY + edgeY),
                            end = Offset(cx + xOff, cy + maxY + edgeY),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
        }

        // Front-facing foreshortened coin face (never mirrored because absCosT >= 0)
        if (absCosT > 0.02f) {
            CoinFaceArtwork(
                isHeads = showHeadsFace,
                sheenShift = sinT,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = faceOffsetY
                        scaleY = absCosT.coerceAtLeast(0.02f)
                    }
            )
        }
    }
}

private fun sqrtSafe(v: Float): Float = kotlin.math.sqrt(v.coerceAtLeast(0f))

@Composable
private fun CoinFaceArtwork(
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
                    colors = listOf(BrassBright, BrassGold, BrassMuted, BrassBright),
                    start = Offset(0f, r * (0.5f + sheenShift * 0.5f)),
                    end = Offset(size.width, size.height - r * (0.5f + sheenShift * 0.5f))
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE5EAE8), Color(0xFF98A39E), Color(0xFF6B7570), Color(0xFFDCE2DF)),
                    start = Offset(0f, r * (0.5f + sheenShift * 0.5f)),
                    end = Offset(size.width, size.height - r * (0.5f + sheenShift * 0.5f))
                )
            }
            val faceBrush = if (isHeads) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF352A17), Color(0xFF1A150C)),
                    center = Offset(center.x, center.y - r * 0.25f * sheenShift),
                    radius = r
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF21362E), Color(0xFF0E1814)),
                    center = Offset(center.x, center.y - r * 0.25f * sheenShift),
                    radius = r
                )
            }

            drawCircle(brush = rimBrush, radius = r, center = center)
            drawCircle(brush = faceBrush, radius = r * 0.87f, center = center)

            val trimColor = if (isHeads) BrassGold else Color(0xFFBEC7C3)
            for (deg in 0 until 360 step 15) {
                val rad = Math.toRadians(deg.toDouble())
                val p1 = Offset(
                    center.x + (r * 0.80f * cos(rad)).toFloat(),
                    center.y + (r * 0.80f * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (r * 0.855f * cos(rad)).toFloat(),
                    center.y + (r * 0.855f * sin(rad)).toFloat()
                )
                drawLine(color = trimColor.copy(alpha = 0.58f), start = p1, end = p2, strokeWidth = 1.4.dp.toPx())
            }

            drawCircle(
                color = trimColor.copy(alpha = 0.78f),
                radius = r * 0.77f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Dynamic specular band across the coin as it pitches toward the light source
            val sheenAlpha = (0.14f + abs(sheenShift) * 0.26f).coerceAtMost(0.4f)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = sheenAlpha),
                        Color.Transparent
                    ),
                    start = Offset(0f, center.y - r * 0.55f + r * sheenShift * 0.65f),
                    end = Offset(size.width, center.y + r * 0.35f + r * sheenShift * 0.65f)
                ),
                radius = r * 0.87f,
                center = center
            )

            if (isHeads) {
                val crest = Path().apply {
                    moveTo(center.x - r * 0.27f, center.y + r * 0.03f)
                    lineTo(center.x - r * 0.33f, center.y - r * 0.21f)
                    lineTo(center.x - r * 0.14f, center.y - r * 0.07f)
                    lineTo(center.x, center.y - r * 0.33f)
                    lineTo(center.x + r * 0.14f, center.y - r * 0.07f)
                    lineTo(center.x + r * 0.33f, center.y - r * 0.21f)
                    lineTo(center.x + r * 0.27f, center.y + r * 0.03f)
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
                    val radLen = if (i % 2 == 0) r * 0.31f else r * 0.12f
                    val x = center.x + (radLen * cos(angle)).toFloat()
                    val y = center.y - r * 0.08f + (radLen * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = Color(0xFFE5EAE8), style = Stroke(width = 2.dp.toPx()))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 38.dp, vertical = 28.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = if (isHeads) "ОРЕЛ" else "РЕШКА",
                style = MaterialTheme.typography.labelLarge,
                color = if (isHeads) BrassBright else Color(0xFFE5EAE8),
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
