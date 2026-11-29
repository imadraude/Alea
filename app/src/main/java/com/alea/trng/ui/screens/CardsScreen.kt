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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.DeckEngine
import com.alea.trng.core.DeckType
import com.alea.trng.core.PlayingCard
import com.alea.trng.core.Rank
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CharcoalSuit
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryCard
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltSurface
import kotlinx.coroutines.launch
import kotlin.math.sin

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

    var deckType by remember { mutableStateOf(DeckType.DECK_52) }
    var remaining by remember { mutableStateOf(engine.createShuffledDeck(DeckType.DECK_52)) }
    var drawn by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var inspectedCard by remember { mutableStateOf<PlayingCard?>(null) }
    var dealingCard by remember { mutableStateOf<PlayingCard?>(null) }
    var isAnimating by remember { mutableStateOf(false) }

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

            haptics.tick()
            shuffleProgress.snapTo(0f)
            shuffleProgress.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
            haptics.tick()
            shuffleProgress.snapTo(0f)
            shuffleProgress.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
            shuffleProgress.snapTo(0f)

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
            val duration = if (actual == 1) 380 else 210

            repeat(actual) {
                val (pickedList, rest) = engine.draw(remaining, 1)
                val card = pickedList.firstOrNull() ?: return@repeat
                remaining = rest
                dealingCard = card
                haptics.snap()

                dealProgress.snapTo(0f)
                dealProgress.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))

                dealingCard = null
                drawn = listOf(card) + drawn
                inspectedCard = card
                newlyDrawn.add(card)
            }

            if (newlyDrawn.isNotEmpty()) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckType.entries.forEach { t ->
                    TactileChip(
                        text = t.labelUk,
                        selected = deckType == t,
                        onClick = { reshuffle(t) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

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
                    val splitShiftPx = with(density) { 26.dp.toPx() } * sin(shuffleProgress.value * Math.PI).toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: physical deck stack (tappable)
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
                                        enabled = !isAnimating && remaining.isNotEmpty(),
                                        onClick = { drawCards(1) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (remaining.size >= 3) {
                                    CardBackView(
                                        remainingCount = remaining.size,
                                        modifier = Modifier
                                            .size(width = cardW, height = cardH)
                                            .offset(x = (-4).dp, y = (-4).dp)
                                            .graphicsLayer { translationX = -splitShiftPx }
                                    )
                                }
                                if (remaining.size >= 2) {
                                    CardBackView(
                                        remainingCount = remaining.size,
                                        modifier = Modifier
                                            .size(width = cardW, height = cardH)
                                            .offset(x = (-2).dp, y = (-2).dp)
                                            .graphicsLayer { translationX = splitShiftPx }
                                    )
                                }
                                CardBackView(
                                    remainingCount = remaining.size,
                                    modifier = Modifier
                                        .size(width = cardW, height = cardH)
                                        .graphicsLayer {
                                            if (remaining.size == 1) translationX = -splitShiftPx
                                        }
                                )
                            }
                            Text(
                                text = if (remaining.isNotEmpty()) "У колоді: ${remaining.size}" else "Колода порожня",
                                style = MaterialTheme.typography.labelMedium,
                                color = IvoryMuted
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
                                    border = BorderStroke(1.dp, TableFeltBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Натисни\nна колоду",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IvoryMuted,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                        val tiltZ = -sin(p * Math.PI).toFloat() * 6f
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
                                    remainingCount = remaining.size,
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
                    text = "Витягнути 1",
                    onClick = { drawCards(1) },
                    enabled = !isAnimating && remaining.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
                FeltOutlineButton(
                    text = "Роздати 5",
                    onClick = { drawCards(5) },
                    enabled = !isAnimating && remaining.isNotEmpty(),
                    brassBorder = true
                )
                FeltOutlineButton(
                    text = "Тасувати",
                    onClick = { reshuffle() },
                    enabled = !isAnimating
                )
            }

            // Drawn cards tray
            if (drawn.isNotEmpty()) {
                Text(
                    text = "Відкриті карти (${drawn.size}) — натисни, щоб оглянути",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
                LazyRow(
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
                                .clickable { inspectedCard = card }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBackView(
    remainingCount: Int,
    modifier: Modifier = Modifier
) {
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
                text = if (remainingCount > 0) "A" else "0",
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
    val ink = if (card.isRed) CrimsonSuit else CharcoalSuit
    val suitText = card.suit?.symbol ?: "★"
    val rankText = if (card.rank == Rank.JOKER) "JK" else card.rank.label

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = IvoryCard,
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.2.dp,
            color = if (isHighlighted) BrassGold else BrassMuted.copy(alpha = 0.6f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = rankText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ink,
                    lineHeight = 16.sp
                )
                Text(
                    text = suitText,
                    fontSize = 14.sp,
                    color = ink,
                    lineHeight = 14.sp
                )
            }

            Text(
                text = suitText,
                fontSize = 34.sp,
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
                    fontSize = 16.sp,
                    color = ink,
                    lineHeight = 16.sp
                )
                Text(
                    text = suitText,
                    fontSize = 14.sp,
                    color = ink,
                    lineHeight = 14.sp
                )
            }
        }
    }
}
