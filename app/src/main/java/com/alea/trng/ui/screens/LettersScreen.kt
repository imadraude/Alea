package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.AlphabetEngine
import com.alea.trng.core.AlphabetLang
import com.alea.trng.core.LetterFilter
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CharcoalSuit
import com.alea.trng.ui.theme.IvoryCard
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LettersScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(trng) { AlphabetEngine(trng) }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var langName by rememberSaveable { mutableStateOf(AlphabetLang.UK.name) }
    var filterName by rememberSaveable { mutableStateOf(LetterFilter.ALL.name) }
    var withoutRepeats by rememberSaveable { mutableStateOf(true) }

    val lang = remember(langName) { AlphabetLang.entries.firstOrNull { it.name == langName } ?: AlphabetLang.UK }
    val filter = remember(filterName) { LetterFilter.entries.firstOrNull { it.name == filterName } ?: LetterFilter.ALL }
    val fullPool = remember(lang, filter) { engine.pool(lang, filter) }

    var drawnLetters by remember(lang, filter) { mutableStateOf<List<Char>>(emptyList()) }
    var currentLetter by remember(lang, filter) { mutableStateOf<Char?>(null) }
    val tilePop = remember { Animatable(1f) }

    val availablePool = remember(fullPool, drawnLetters, withoutRepeats) {
        if (withoutRepeats) {
            val used = drawnLetters.toSet()
            fullPool.filterNot { it in used }
        } else {
            fullPool
        }
    }

    fun drawNext() {
        val poolNow = if (availablePool.isEmpty() && withoutRepeats) {
            drawnLetters = emptyList()
            fullPool
        } else {
            availablePool
        }
        if (poolNow.isEmpty()) return
        val picked = engine.pickLetter(poolNow)
        currentLetter = picked
        drawnLetters = if (withoutRepeats) drawnLetters + picked else (listOf(picked) + drawnLetters).take(16)
        haptics.snap()

        if (!reducedMotion) {
            scope.launch {
                tilePop.snapTo(0.84f)
                tilePop.animateTo(1f, animationSpec = AleaMotion.PopSpring)
            }
        }

        val left = if (withoutRepeats) (fullPool.size - drawnLetters.size).coerceAtLeast(0) else fullPool.size
        onRecordHistory(
            ToolKind.LETTERS,
            picked.toString(),
            "${lang.labelUk} • ${filter.labelUk}" + if (withoutRepeats) " (лишилось $left)" else ""
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Літери",
            subtitle = "Випадкова літера абетки для ігор у слова",
            onBack = onBack,
            actions = {
                if (drawnLetters.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            drawnLetters = emptyList()
                            currentLetter = null
                            haptics.tick()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, "Скинути коло", tint = BrassGold)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AleaSegmentedBar(
                options = AlphabetLang.entries.map { it.labelUk },
                selectedIndex = AlphabetLang.entries.indexOf(lang),
                onSelect = { idx ->
                    langName = AlphabetLang.entries[idx].name
                    haptics.tick()
                }
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LetterFilter.entries.forEach { f ->
                    TactileChip(
                        text = f.labelUk,
                        selected = filter == f,
                        onClick = {
                            filterName = f.name
                            haptics.tick()
                        }
                    )
                }
            }

            // Wooden / ivory letter tile
            FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(132.dp)
                            .graphicsLayer {
                                scaleX = tilePop.value
                                scaleY = tilePop.value
                            },
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(2.5.dp, BrassGold)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFAF6EE), IvoryCard, Color(0xFFD9CDB8))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = currentLetter,
                                transitionSpec = {
                                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.72f))
                                        .togetherWith(fadeOut(tween(90)))
                                },
                                label = "letterTile"
                            ) { ch ->
                                Text(
                                    text = ch?.toString() ?: "?",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 68.sp,
                                    color = if (ch != null) CharcoalSuit else Color(0xFF8C7E65)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (withoutRepeats) {
                            "Лишилось ${availablePool.size} із ${fullPool.size}"
                        } else {
                            "У пулі ${fullPool.size} літер"
                        },
                        style = MonoReadoutMedium,
                        color = if (availablePool.isEmpty() && withoutRepeats) BrassBright else IvoryMuted
                    )
                }
            }

            FeltCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Без повторів до кінця", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                        Text("Кожна літера випадає по разу за коло", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                    }
                    AleaSwitch(
                        checked = withoutRepeats,
                        onCheckedChange = {
                            withoutRepeats = it
                            drawnLetters = emptyList()
                            haptics.tick()
                        }
                    )
                }
            }

            FeltCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val usedSet = if (withoutRepeats) drawnLetters.toSet() else emptySet()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fullPool.forEach { ch ->
                            val isCurrent = ch == currentLetter
                            val isUsed = ch in usedSet && !isCurrent
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isCurrent -> BrassGold
                                            isUsed -> TableFeltDeep.copy(alpha = 0.45f)
                                            else -> TableFeltDeep
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        isCurrent -> TableFeltDeep
                                        isUsed -> IvoryMuted.copy(alpha = 0.30f)
                                        else -> IvoryInk
                                    }
                                )
                            }
                        }
                    }
                }
            }

            BrassButton(
                text = if (withoutRepeats && availablePool.isEmpty()) "Почати нове коло" else "Витягти літеру",
                onClick = ::drawNext,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
