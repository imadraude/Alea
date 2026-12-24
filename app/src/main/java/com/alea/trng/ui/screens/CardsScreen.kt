package com.alea.trng.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.DeckEngine
import com.alea.trng.core.DeckType
import com.alea.trng.core.PlayingCard
import com.alea.trng.core.Rank
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CharcoalSuit
import com.alea.trng.ui.theme.CrimsonCard
import com.alea.trng.ui.theme.IvoryCard
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(trng) { DeckEngine(trng) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val trayListState = rememberLazyListState()

    var deckType by remember { mutableStateOf(DeckType.DECK_52) }
    var remaining by remember { mutableStateOf(engine.createShuffledDeck(DeckType.DECK_52)) }
    var drawn by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var inspectedCard by remember { mutableStateOf<PlayingCard?>(null) }
    var dealingCard by remember { mutableStateOf<PlayingCard?>(null) }
    var isAnimating by remember { mutableStateOf(false) }
    var showGridView by rememberSaveable { mutableStateOf(false) }

    val dealProgress = remember { Animatable(0f) }
    val shuffleProgress = remember { Animatable(0f) }

    fun reshuffle(newType: DeckType = deckType) {
        if (isAnimating) return
        scope.launch {
            isAnimating = true
            deckType = newType
            drawn = emptyList()
            inspectedCard = null
            dealingCard = null

            if (!reducedMotion) {
                haptics.tick()
                shuffleProgress.snapTo(0f)
                shuffleProgress.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
                haptics.tick()
                shuffleProgress.snapTo(0f)
                shuffleProgress.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
                shuffleProgress.snapTo(0f)
            }

            remaining = engine.createShuffledDeck(newType)
            haptics.snap()
            isAnimating = false
        }
    }

    fun drawCards(count: Int) {
        if (isAnimating || remaining.isEmpty()) return
        scope.launch {
            isAnimating = true
            val actual = minOf(count, remaining.size)
            val newlyDrawn = mutableListOf<PlayingCard>()
            val duration = if (actual == 1) 380 else 190

            repeat(actual) {
                val (pickedList, rest) = engine.draw(remaining, 1)
                val card = pickedList.firstOrNull() ?: return@repeat
                remaining = rest
                dealingCard = card
                haptics.snap()

                if (!reducedMotion) {
                    dealProgress.snapTo(0f)
                    dealProgress.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))
                } else {
                    dealProgress.snapTo(1f)
                }

                dealingCard = null
                drawn = listOf(card) + drawn
                inspectedCard = card
                newlyDrawn.add(card)
            }

            if (newlyDrawn.isNotEmpty()) {
                if (!showGridView) {
                    runCatching { trayListState.animateScrollToItem(0) }
                }
                val title = newlyDrawn.joinToString(" ") { it.shortTitle }
                onRecordHistory(
                    ToolKind.CARDS,
                    title,
                    "Колода ${deckType.labelUk} • залишилось ${remaining.size}"
                )
            }
            isAnimating = false
        }
    }

    val dealFiveLabel = if (remaining.size in 1..4) "Роздати ${remaining.size}" else "Роздати 5"

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Колода карт",
            subtitle = "Фішер-Єйтс на фізичному TRNG",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact labels that never truncate on narrow screens
            AleaSegmentedBar(
                options = listOf("36", "52", "54 + ★"),
                selectedIndex = DeckType.entries.indexOf(deckType),
                onSelect = { idx ->
                    val chosen = DeckType.entries[idx]
                    if (chosen != deckType) {
                        haptics.tick()
                        reshuffle(chosen)
                    }
                }
            )

            // Deck stack + flying animated deal + reveal slot
            FeltCard(brassAccent = true) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    val cardW = 112.dp
                    val cardH = 162.dp
                    val travelPx = with(density) { (maxWidth - cardW).toPx().coerceAtLeast(0f) }
                    val splitWave = sin(shuffleProgress.value * Math.PI).toFloat()
                    val splitShiftPx = with(density) { 28.dp.toPx() } * splitWave
                    val splitTilt = 7f * splitWave

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: physical deck stack (empty slot taps to reshuffle)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = cardW, height = cardH)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = !isAnimating,
                                        onClick = {
                                            if (remaining.isNotEmpty()) drawCards(1) else reshuffle()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (remaining.isEmpty()) {
                                    EmptyDeckSlot(
                                        modifier = Modifier.size(width = cardW, height = cardH)
                                    )
                                } else {
                                    if (remaining.size >= 28) {
                                        CardBackView(
                                            modifier = Modifier
                                                .size(width = cardW, height = cardH)
                                                .offset(x = (-6).dp, y = (-6).dp)
                                                .graphicsLayer {
                                                    translationX = -splitShiftPx
                                                    rotationZ = -splitTilt
                                                }
                                        )
                                    }
                                    if (remaining.size >= 14) {
                                        CardBackView(
                                            modifier = Modifier
                                                .size(width = cardW, height = cardH)
                                                .offset(x = (-4).dp, y = (-4).dp)
                                                .graphicsLayer {
                                                    translationX = splitShiftPx
                                                    rotationZ = splitTilt
                                                }
                                        )
                                    }
                                    if (remaining.size >= 2) {
                                        CardBackView(
                                            modifier = Modifier
                                                .size(width = cardW, height = cardH)
                                                .offset(x = (-2).dp, y = (-2).dp)
                                                .graphicsLayer {
                                                    translationX = -splitShiftPx * 0.5f
                                                }
                                        )
                                    }
                                    CardBackView(
                                        modifier = Modifier
                                            .size(width = cardW, height = cardH)
                                            .graphicsLayer {
                                                if (remaining.size == 1) translationX = -splitShiftPx
                                            }
                                    )
                                }
                            }
                            Text(
                                text = if (remaining.isNotEmpty()) "У колоді: ${remaining.size}" else "Порожньо",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (remaining.isNotEmpty()) IvoryMuted else BrassBright
                            )
                        }

                        // Right: reveal slot
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val shown = inspectedCard ?: drawn.firstOrNull()
                            if (shown != null) {
                                PlayingCardView(
                                    card = shown,
                                    isHighlighted = true,
                                    modifier = Modifier.size(width = cardW, height = cardH)
                                )
                                Text(
                                    text = shown.shortTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassBright
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(width = cardW, height = cardH),
                                    shape = RoundedCornerShape(14.dp),
                                    color = TableFeltDeep,
                                    border = BorderStroke(1.dp, com.alea.trng.ui.theme.TableFeltBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Натисни\nна колоду",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IvoryMuted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Text(
                                    text = "Стіл порожній",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvoryMuted
                                )
                            }
                        }
                    }

                    // Flying 3D-flipping card overlay during deal
                    val flying = dealingCard
                    if (flying != null) {
                        val p = dealProgress.value
                        val rotY = 180f * (1f - p)
                        val liftY = -sin(p * Math.PI).toFloat() * with(density) { 28.dp.toPx() }
                        val tiltZ = -sin(p * Math.PI).toFloat() * 7f
                        val scale = 1f + sin(p * Math.PI).toFloat() * 0.08f
                        Box(
                            modifier = Modifier
                                .size(width = cardW, height = cardH)
                                .graphicsLayer {
                                    translationX = travelPx * p
                                    translationY = liftY
                                    rotationZ = tiltZ
                                    rotationY = rotY
                                    scaleX = scale
                                    scaleY = scale
                                    cameraDistance = 14f * density.density
                                }
                        ) {
                            if (rotY > 90f) {
                                CardBackView(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f }
                                )
                            } else {
                                PlayingCardView(
                                    card = flying,
                                    isHighlighted = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrassButton(
                    text = if (remaining.isEmpty()) "Тасувати колоду" else "Витягнути 1",
                    onClick = { if (remaining.isEmpty()) reshuffle() else drawCards(1) },
                    enabled = !isAnimating,
                    modifier = Modifier.weight(1f)
                )
                if (remaining.isNotEmpty()) {
                    FeltOutlineButton(
                        text = dealFiveLabel,
                        onClick = { drawCards(5) },
                        enabled = !isAnimating,
                        brassBorder = true
                    )
                }
                FeltOutlineButton(
                    text = "Тасувати",
                    onClick = { reshuffle() },
                    enabled = !isAnimating
                )
            }

            // Drawn cards tray with Carousel / Grid switch
            if (drawn.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Відкриті карти (${drawn.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    IconButton(
                        onClick = { showGridView = !showGridView },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (showGridView) Icons.Outlined.ViewCarousel else Icons.Outlined.GridView,
                            contentDescription = if (showGridView) "Стрічка карт" else "Сітка карт",
                            tint = BrassGold
                        )
                    }
                }

                if (showGridView) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        drawn.forEach { card ->
                            PlayingCardView(
                                card = card,
                                isHighlighted = card == inspectedCard,
                                modifier = Modifier
                                    .size(width = 72.dp, height = 104.dp)
                                    .clickable {
                                        inspectedCard = card
                                        haptics.tick()
                                    }
                            )
                        }
                    }
                } else {
                    LazyRow(
                        state = trayListState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(
                            items = drawn,
                            key = { _, c -> "${c.rank.name}_${c.suit?.name}_${c.isRedJoker}" }
                        ) { _, card ->
                            PlayingCardView(
                                card = card,
                                isHighlighted = card == inspectedCard,
                                modifier = Modifier
                                    .size(width = 86.dp, height = 124.dp)
                                    .animateItem()
                                    .clickable {
                                        inspectedCard = card
                                        haptics.tick()
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDeckSlot(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = BrassGold.copy(alpha = 0.55f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            )
        }
        Text(
            text = "Тап —\nтасувати",
            style = MaterialTheme.typography.labelLarge,
            color = BrassBright,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CardBackView(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TableFeltSurface,
        border = BorderStroke(1.5.dp, BrassGold)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .background(TableFeltDeep, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = BrassMuted.copy(alpha = 0.65f),
                    style = Stroke(width = 1.dp.toPx())
                )
                val step = 14.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = BrassMuted.copy(alpha = 0.25f),
                        start = Offset(x, 0f),
                        end = Offset(0f, x),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
                drawCircle(
                    color = BrassGold.copy(alpha = 0.7f),
                    radius = 18.dp.toPx(),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            Text(
                text = "A",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif),
                color = BrassGold
            )
        }
    }
}

@Composable
private fun PlayingCardView(
    card: PlayingCard,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ink = if (card.isRed) CrimsonCard else CharcoalSuit
    val isJoker = card.rank == Rank.JOKER
    // Non-color distinction for red vs black joker (WCAG 1.4.1)
    val suitText = when {
        isJoker && card.isRedJoker -> "★♥"
        isJoker -> "✦♠"
        else -> card.suit?.symbol.orEmpty()
    }
    val rankText = when {
        isJoker && card.isRedJoker -> "R"
        isJoker -> "B"
        else -> card.rank.label
    }
    val spokenName = if (isJoker) {
        card.shortTitle
    } else {
        "${card.rank.label} ${card.suit?.nameUk.orEmpty()}"
    }

    Surface(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spokenName
        },
        shape = RoundedCornerShape(14.dp),
        color = IvoryCard,
        border = BorderStroke(
            width = if (isHighlighted) 2.2.dp else 1.2.dp,
            color = if (isHighlighted) BrassGold else BrassMuted.copy(alpha = 0.6f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = rankText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ink,
                    lineHeight = 15.sp
                )
                Text(
                    text = if (isJoker) "JK" else suitText,
                    fontSize = if (isJoker) 11.sp else 13.sp,
                    fontWeight = if (isJoker) FontWeight.Bold else FontWeight.Normal,
                    color = ink,
                    lineHeight = 13.sp
                )
            }

            Text(
                text = if (isJoker) (if (card.isRedJoker) "★" else "✦") else suitText,
                fontSize = 32.sp,
                color = ink,
                modifier = Modifier.align(Alignment.Center)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer { rotationZ = 180f },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = rankText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ink,
                    lineHeight = 15.sp
                )
                Text(
                    text = if (isJoker) "JK" else suitText,
                    fontSize = if (isJoker) 11.sp else 13.sp,
                    fontWeight = if (isJoker) FontWeight.Bold else FontWeight.Normal,
                    color = ink,
                    lineHeight = 13.sp
                )
            }
        }
    }
}
