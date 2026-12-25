package com.alea.trng.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.alea.trng.core.DeckEngine
import com.alea.trng.core.DeckType
import com.alea.trng.core.PlayingCard
import com.alea.trng.core.Rank
import com.alea.trng.core.Suit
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
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.IvoryCard
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
    val screenScrollState = rememberScrollState()

    var deckType by remember { mutableStateOf(DeckType.DECK_52) }
    var remaining by remember { mutableStateOf(engine.createShuffledDeck(DeckType.DECK_52)) }
    var drawn by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var inspectedCard by remember { mutableStateOf<PlayingCard?>(null) }
    var dealingCard by remember { mutableStateOf<PlayingCard?>(null) }
    var isAnimating by remember { mutableStateOf(false) }
    var showGridView by rememberSaveable { mutableStateOf(false) }
    var landingTiltZ by remember { mutableFloatStateOf(0f) }
    var shownDeckOffset by remember { mutableIntStateOf(0) }

    val dealProgress = remember { Animatable(0f) }
    val shuffleProgress = remember { Animatable(0f) }
    val slotPop = remember { Animatable(1f) }

    fun reshuffle(newType: DeckType = deckType) {
        if (isAnimating) return
        scope.launch {
            isAnimating = true
            deckType = newType
            drawn = emptyList()
            inspectedCard = null
            dealingCard = null
            shownDeckOffset = 0

            if (!reducedMotion) {
                haptics.tick()
                shuffleProgress.snapTo(0f)
                shuffleProgress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                haptics.tick()
                shuffleProgress.snapTo(0f)
                shuffleProgress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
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
            val duration = if (actual == 1) 420 else 250

            repeat(actual) {
                val (pickedList, rest) = engine.draw(remaining, 1)
                val card = pickedList.firstOrNull() ?: return@repeat
                // Keep deck visually populated while the last card is still flying
                remaining = rest
                shownDeckOffset = 1
                dealingCard = card
                landingTiltZ = (trng.nextDouble().toFloat() * 2f - 1f) * 3.5f
                haptics.snap()

                if (!reducedMotion) {
                    dealProgress.snapTo(0f)
                    dealProgress.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))
                } else {
                    dealProgress.snapTo(1f)
                }

                // Commit landed card into reveal slot atomically before removing flying overlay.
                // Append to the end so new cards appear chronologically left-to-right.
                drawn = drawn + card
                inspectedCard = card
                dealingCard = null
                shownDeckOffset = 0
                newlyDrawn.add(card)

                if (!reducedMotion && actual == 1) {
                    slotPop.snapTo(0.95f)
                    slotPop.animateTo(1f, tween(140, easing = LinearEasing))
                }
            }

            if (newlyDrawn.isNotEmpty()) {
                val title = newlyDrawn.joinToString(" ") { it.compactTitle }
                onRecordHistory(
                    ToolKind.CARDS,
                    title,
                    "${deckType.labelUk}, лишилось ${remaining.size}"
                )
            }
            isAnimating = false
        }
    }

    val dealFiveLabel = if (remaining.size in 1..4) "Роздати ${remaining.size}" else "Роздати 5"
    val visualDeckCount = remaining.size + shownDeckOffset

    LaunchedEffect(drawn.size, showGridView) {
        if (drawn.isNotEmpty() && !showGridView) {
            runCatching { trayListState.animateScrollToItem(drawn.lastIndex) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Колода карт",
            subtitle = "Повна колода, випадкове тасування",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(screenScrollState)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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

            // Deck stack + flying animated deal + reveal slot anchored strictly at Alignment.Top
            FeltCard(brassAccent = true) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    val cardW = 124.dp
                    val cardH = 178.dp
                    val travelPx = with(density) { (maxWidth - cardW).toPx().coerceAtLeast(0f) }
                    val splitWave = sin(shuffleProgress.value * PI).toFloat()
                    val splitShiftPx = with(density) { 26.dp.toPx() } * splitWave
                    val splitTilt = 7f * splitWave

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left: deck stack
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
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
                                if (visualDeckCount == 0) {
                                    EmptyDeckSlot(modifier = Modifier.size(width = cardW, height = cardH))
                                } else {
                                    if (visualDeckCount >= 28) {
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
                                    if (visualDeckCount >= 14) {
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
                                    if (visualDeckCount >= 2) {
                                        CardBackView(
                                            modifier = Modifier
                                                .size(width = cardW, height = cardH)
                                                .offset(x = (-2).dp, y = (-2).dp)
                                                .graphicsLayer {
                                                    translationX = -splitShiftPx * 0.4f
                                                }
                                        )
                                    }
                                    if (remaining.isNotEmpty()) {
                                        CardBackView(
                                            modifier = Modifier
                                                .size(width = cardW, height = cardH)
                                                .graphicsLayer {
                                                    if (visualDeckCount == 1) translationX = -splitShiftPx
                                                }
                                        )
                                    } else {
                                        EmptyDeckSlot(modifier = Modifier.size(width = cardW, height = cardH))
                                    }
                                }
                            }
                            Text(
                                text = if (remaining.isNotEmpty()) "У колоді: ${remaining.size}" else "Порожньо",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (remaining.isNotEmpty()) IvoryMuted else BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                    modifier = Modifier
                                        .size(width = cardW, height = cardH)
                                        .graphicsLayer {
                                            scaleX = slotPop.value
                                            scaleY = slotPop.value
                                            rotationZ = landingTiltZ
                                        }
                                )
                                Text(
                                    text = shown.shortTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Text(
                                    text = "Стіл порожній",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvoryMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Flying card overlay aligned to the exact top-left origin of the deck stack
                    val flying = dealingCard
                    if (flying != null) {
                        val p = dealProgress.value
                        val angleRad = PI * (1.0 - p)
                        val cosVal = cos(angleRad).toFloat()
                        val absCos = abs(cosVal)
                        val showingFront = cosVal >= 0f
                        val liftY = -sin(p * PI).toFloat() * with(density) { 26.dp.toPx() }
                        val tiltZ = sin(p * PI).toFloat() * -6f + landingTiltZ * p
                        val scale = 1f + sin(p * PI).toFloat() * 0.12f

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .zIndex(3f)
                                .size(width = cardW, height = cardH)
                                .graphicsLayer {
                                    translationX = travelPx * p
                                    translationY = liftY
                                    rotationZ = tiltZ
                                    scaleX = absCos.coerceAtLeast(0.03f) * scale
                                    scaleY = scale
                                }
                        ) {
                            if (!showingFront) {
                                CardBackView(modifier = Modifier.fillMaxSize())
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

            // Drawn tray wrapped in a balanced FeltCard with live suit counts so no dead space remains
            FeltCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (drawn.isEmpty()) "Відкриті карти" else "Відкриті (${drawn.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        if (drawn.isNotEmpty()) {
                            IconButton(
                                onClick = { showGridView = !showGridView },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = if (showGridView) Icons.Outlined.ViewCarousel else Icons.Outlined.GridView,
                                    contentDescription = if (showGridView) "Стрічка карт" else "Сітка карт",
                                    tint = BrassGold
                                )
                            }
                        }
                    }

                    if (drawn.isEmpty()) {
                        Text(
                            text = "Тут з’являться витягнуті карти — зліва направо, із підсвіткою останньої.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    } else {
                        // Compact suit breakdown bar
                        val spades = drawn.count { it.suit == Suit.SPADES }
                        val hearts = drawn.count { it.suit == Suit.HEARTS }
                        val diamonds = drawn.count { it.suit == Suit.DIAMONDS }
                        val clubs = drawn.count { it.suit == Suit.CLUBS }
                        val jokers = drawn.count { it.rank == Rank.JOKER }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("♠ $spades", style = MaterialTheme.typography.labelMedium, color = IvoryInk)
                            Text("♥ $hearts", style = MaterialTheme.typography.labelMedium, color = CrimsonSuit)
                            Text("♦ $diamonds", style = MaterialTheme.typography.labelMedium, color = CrimsonSuit)
                            Text("♣ $clubs", style = MaterialTheme.typography.labelMedium, color = IvoryInk)
                            if (jokers > 0) {
                                Text("★ $jokers", style = MaterialTheme.typography.labelMedium, color = BrassBright)
                            }
                        }

                        if (showGridView) {
                            // Full-width balanced 5-column grid so a 5-card deal fits cleanly on one row
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                drawn.chunked(5).forEach { rowCards ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowCards.forEach { card ->
                                            PlayingCardView(
                                                card = card,
                                                isHighlighted = card == inspectedCard,
                                                compact = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.69f)
                                                    .clickable {
                                                        inspectedCard = card
                                                        landingTiltZ = 0f
                                                        haptics.tick()
                                                    }
                                            )
                                        }
                                        repeat(5 - rowCards.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            // Size cards dynamically so all 5 cards of a standard deal fit simultaneously
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val gap = 6.dp
                                val compactW = ((maxWidth - gap * 4) / 5f).coerceIn(58.dp, 86.dp)
                                val compactH = compactW / 0.69f
                                LazyRow(
                                    state = trayListState,
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    items(
                                        items = drawn,
                                        key = { c -> "${c.rank.name}_${c.suit?.name}_${c.isRedJoker}" }
                                    ) { card ->
                                        PlayingCardView(
                                            card = card,
                                            isHighlighted = card == inspectedCard,
                                            compact = true,
                                            modifier = Modifier
                                                .size(width = compactW, height = compactH)
                                                .clickable {
                                                    inspectedCard = card
                                                    landingTiltZ = 0f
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
            text = "Тасувати",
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
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ink = if (card.isRed) CrimsonCard else CharcoalSuit
    val isJoker = card.rank == Rank.JOKER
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
    val spokenName = if (isJoker) card.shortTitle else "${card.rank.label} ${card.suit?.nameUk.orEmpty()}"
    val cornerPad = if (compact) 4.dp else 7.dp
    val cornerShape = if (compact) RoundedCornerShape(10.dp) else RoundedCornerShape(14.dp)
    val rankFontSize = if (compact) 12.sp else 15.sp
    val suitFontSize = if (compact) (if (isJoker) 9.sp else 10.sp) else (if (isJoker) 11.sp else 13.sp)
    val centerFontSize = if (compact) 22.sp else 32.sp

    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = spokenName },
        shape = cornerShape,
        color = IvoryCard,
        border = BorderStroke(
            width = if (isHighlighted) 2.2.dp else 1.2.dp,
            color = if (isHighlighted) BrassGold else BrassMuted.copy(alpha = 0.6f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(cornerPad)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = rankText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankFontSize,
                    color = ink,
                    lineHeight = rankFontSize
                )
                Text(
                    text = if (isJoker) "JK" else suitText,
                    fontSize = suitFontSize,
                    fontWeight = if (isJoker) FontWeight.Bold else FontWeight.Normal,
                    color = ink,
                    lineHeight = suitFontSize
                )
            }

            Text(
                text = if (isJoker) (if (card.isRedJoker) "★" else "✦") else suitText,
                fontSize = centerFontSize,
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
                    fontSize = rankFontSize,
                    color = ink,
                    lineHeight = rankFontSize
                )
                Text(
                    text = if (isJoker) "JK" else suitText,
                    fontSize = suitFontSize,
                    fontWeight = if (isJoker) FontWeight.Bold else FontWeight.Normal,
                    color = ink,
                    lineHeight = suitFontSize
                )
            }
        }
    }
}
