package com.alea.trng.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

    var deckType by remember { mutableStateOf(DeckType.DECK_52) }
    var remaining by remember { mutableStateOf(engine.createShuffledDeck(DeckType.DECK_52)) }
    var drawn by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    val flipAnim = remember { Animatable(0f) }

    fun reshuffle(newType: DeckType = deckType) {
        deckType = newType
        remaining = engine.createShuffledDeck(newType)
        drawn = emptyList()
        haptics.snap()
    }

    fun drawCards(count: Int) {
        if (remaining.isEmpty()) return
        val (picked, rest) = engine.draw(remaining, count)
        remaining = rest
        drawn = picked + drawn
        haptics.snap()
        scope.launch {
            flipAnim.snapTo(90f)
            flipAnim.animateTo(0f, tween(300))
        }
        val title = picked.joinToString(" ") { it.shortTitle }
        onRecordHistory(
            ToolKind.CARDS,
            title,
            "Колода ${deckType.labelUk} • залишилось ${rest.size}"
        )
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
            // Deck type selector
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

            // Deck stack + latest drawn card
            FeltCard(brassAccent = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardBackView(
                            remainingCount = remaining.size,
                            modifier = Modifier.size(width = 112.dp, height = 162.dp)
                        )
                        Text(
                            text = "У колоді: ${remaining.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryMuted
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val top = drawn.firstOrNull()
                        if (top != null) {
                            PlayingCardView(
                                card = top,
                                modifier = Modifier
                                    .size(width = 112.dp, height = 162.dp)
                                    .graphicsLayer {
                                        rotationY = flipAnim.value
                                        cameraDistance = 12f * density
                                    }
                            )
                            Text(
                                text = top.shortTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = BrassGold
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(width = 112.dp, height = 162.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = TableFeltDeep,
                                border = BorderStroke(1.dp, TableFeltBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Порожньо",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryMuted
                                    )
                                }
                            }
                            Text(
                                text = "Витягни карту",
                                style = MaterialTheme.typography.labelMedium,
                                color = IvoryMuted
                            )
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
                    enabled = remaining.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
                FeltOutlineButton(
                    text = "Роздати 5",
                    onClick = { drawCards(5) },
                    enabled = remaining.isNotEmpty(),
                    brassBorder = true
                )
                FeltOutlineButton(
                    text = "Перетасувати",
                    onClick = { reshuffle() }
                )
            }

            // Drawn cards tray
            if (drawn.isNotEmpty()) {
                Text(
                    text = "Відкриті карти (${drawn.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(drawn) { _, card ->
                        PlayingCardView(
                            card = card,
                            modifier = Modifier.size(width = 86.dp, height = 124.dp)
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
    modifier: Modifier = Modifier
) {
    val ink = if (card.isRed) CrimsonSuit else CharcoalSuit
    val suitText = card.suit?.symbol ?: "★"
    val rankText = if (card.rank == Rank.JOKER) "JK" else card.rank.label

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = IvoryCard,
        border = BorderStroke(1.2.dp, BrassMuted.copy(alpha = 0.6f))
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
