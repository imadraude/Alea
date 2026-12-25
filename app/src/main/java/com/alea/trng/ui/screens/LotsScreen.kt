package com.alea.trng.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaDialog
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.MonoReadoutSmall
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class LotsMode(val label: String) {
    MATCHES("Сірники"),
    ROLES("Ролі")
}

private data class RoleSlot(
    val name: String,
    val count: Int
)

private data class DrawnLot(
    val index: Int,
    val label: String,
    val isMarked: Boolean
)

// Palette crafted for authentic wooden splints, crimson sulfur heads, and brass-bound matchbox
private val WoodLight = Color(0xFFF6E7C8)
private val WoodMid = Color(0xFFE5C894)
private val WoodWarm = Color(0xFFD5B175)
private val WoodShadow = Color(0xFFA7824B)
private val WoodGrain = Color(0xFF8E6A36)
private val WoodCollar = Color(0xFF834F26)
private val WoodFracture = Color(0xFF916A39)

private val SulfurHighlight = Color(0xFFEF7A6B)
private val SulfurBright = Color(0xFFD63B33)
private val SulfurBody = Color(0xFFB32322)
private val SulfurDeep = Color(0xFF6B1317)

private val MatchboxTop = Color(0xFF1A3128)
private val MatchboxBottom = Color(0xFF0C1814)
private val MatchboxInterior = Color(0xFF060E0B)
private val DrawerRimLight = Color(0xFFD5B782)
private val DrawerRimDark = Color(0xFF8E6E3E)
private val StrikerBase = Color(0xFF42211C)
private val StrikerDot = Color(0xFF7B3E34)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LotsScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()

    var modeName by rememberSaveable { mutableStateOf(LotsMode.MATCHES.name) }
    val mode = remember(modeName) { LotsMode.entries.firstOrNull { it.name == modeName } ?: LotsMode.MATCHES }

    // Matchstick settings
    var totalPlayers by rememberSaveable { mutableIntStateOf(5) }
    var shortCount by rememberSaveable { mutableIntStateOf(1) }

    // Roles settings
    val roles = remember {
        mutableStateListOf(
            RoleSlot("Шпигун", 1),
            RoleSlot("Місцевий", 4)
        )
    }
    var newRoleName by remember { mutableStateOf("") }

    // Active round state (pass-and-play blind draw)
    var roundId by remember { mutableIntStateOf(0) }
    var roundLots by remember { mutableStateOf<List<DrawnLot>>(emptyList()) }
    var drawOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentlyRevealed by remember { mutableStateOf<DrawnLot?>(null) }
    var revealAll by remember { mutableStateOf(false) }
    var showRevealConfirm by remember { mutableStateOf(false) }

    val drawnIndices = remember(drawOrder) { drawOrder.toSet() }
    val totalRoleCount = roles.sumOf { it.count }

    fun resetRound() {
        roundLots = emptyList()
        drawOrder = emptyList()
        currentlyRevealed = null
        revealAll = false
    }

    fun startRound() {
        val deck = mutableListOf<Pair<String, Boolean>>()
        if (mode == LotsMode.MATCHES) {
            val marked = shortCount.coerceIn(1, (totalPlayers - 1).coerceAtLeast(1))
            repeat(marked) { deck.add("Короткий сірник" to true) }
            repeat(totalPlayers - marked) { deck.add("Довгий сірник" to false) }
            trng.shuffle(deck)
            roundLots = deck.mapIndexed { idx, (label, isMarked) -> DrawnLot(idx, label, isMarked) }
            onRecordHistory(
                ToolKind.LOTTERY,
                "Сірники: $marked із $totalPlayers",
                "Сліпий жереб по черзі"
            )
        } else {
            val validRoles = roles.filter { it.count > 0 && it.name.isNotBlank() }
            if (validRoles.sumOf { it.count } < 2) return
            validRoles.forEachIndexed { rIdx, slot ->
                repeat(slot.count) { deck.add(slot.name.trim() to (rIdx == 0)) }
            }
            trng.shuffle(deck)
            roundLots = deck.mapIndexed { idx, (label, isMarked) -> DrawnLot(idx, label, isMarked) }
            onRecordHistory(
                ToolKind.LOTTERY,
                "Ролі: ${deck.size} гравців",
                validRoles.joinToString(", ") { "${it.name} ×${it.count}" }
            )
        }
        roundId++
        drawOrder = emptyList()
        currentlyRevealed = null
        revealAll = false
        haptics.snap()
    }

    fun applyRoleTemplate(items: List<RoleSlot>) {
        roles.clear()
        roles.addAll(items)
        resetRound()
        haptics.tick()
    }

    val isRoundActive = roundLots.isNotEmpty()
    val allDrawn = isRoundActive && drawnIndices.size >= roundLots.size
    val currentPlayerNumber = drawnIndices.size + 1

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Сліпий жереб",
            subtitle = if (mode == LotsMode.MATCHES) {
                "Тягни сірник приватно й передавай телефон"
            } else {
                "Витягуй приватно й передавай телефон"
            },
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AleaSegmentedBar(
                options = LotsMode.entries.map { it.label },
                selectedIndex = LotsMode.entries.indexOf(mode),
                onSelect = { idx ->
                    val nextMode = LotsMode.entries[idx]
                    if (nextMode != mode) {
                        modeName = nextMode.name
                        resetRound()
                        haptics.tick()
                    }
                }
            )

            if (!isRoundActive) {
                // Setup stage
                if (mode == LotsMode.MATCHES) {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CounterRow(
                                label = "Усього сірників",
                                value = totalPlayers,
                                min = 2,
                                max = 20,
                                onChange = {
                                    totalPlayers = it
                                    if (shortCount >= it) shortCount = (it - 1).coerceAtLeast(1)
                                    haptics.tick()
                                }
                            )
                            CounterRow(
                                label = "Коротких сірників",
                                value = shortCount,
                                min = 1,
                                max = (totalPlayers - 1).coerceAtLeast(1),
                                onChange = {
                                    shortCount = it
                                    haptics.tick()
                                }
                            )
                            MatchSetupPreview(
                                total = totalPlayers,
                                shortCount = shortCount
                            )
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TactileChip(
                            text = "Шпигун (1+4)",
                            selected = false,
                            onClick = {
                                applyRoleTemplate(listOf(RoleSlot("Шпигун", 1), RoleSlot("Місцевий", 4)))
                            }
                        )
                        TactileChip(
                            text = "Мафія (6)",
                            selected = false,
                            onClick = {
                                applyRoleTemplate(
                                    listOf(RoleSlot("Мафія", 2), RoleSlot("Комісар", 1), RoleSlot("Мирний", 3))
                                )
                            }
                        )
                        TactileChip(
                            text = "Ведучий (1+5)",
                            selected = false,
                            onClick = {
                                applyRoleTemplate(listOf(RoleSlot("Ведучий", 1), RoleSlot("Гравець", 5)))
                            }
                        )
                    }

                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Набір ролей", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                                Text(
                                    text = ukCount(totalRoleCount, "гравець", "гравці", "гравців"),
                                    style = MonoReadoutMedium,
                                    color = BrassBright
                                )
                            }

                            roles.forEachIndexed { idx, slot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TableFeltDeep.copy(alpha = 0.6f))
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = slot.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (idx == 0) BrassBright else IvoryInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (slot.count > 1) {
                                                    roles[idx] = slot.copy(count = slot.count - 1)
                                                } else if (roles.size > 1) {
                                                    roles.removeAt(idx)
                                                }
                                                haptics.tick()
                                            },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(Icons.Outlined.Remove, "Менше", tint = IvoryInk)
                                        }
                                        Text(
                                            text = "${slot.count}",
                                            style = MonoReadoutMedium,
                                            color = BrassBright,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (totalRoleCount < 24) {
                                                    roles[idx] = slot.copy(count = slot.count + 1)
                                                    haptics.tick()
                                                }
                                            },
                                            enabled = totalRoleCount < 24,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, "Більше", tint = BrassGold)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newRoleName,
                                    onValueChange = { newRoleName = it },
                                    label = { Text("Нова роль") },
                                    singleLine = true,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            val clean = newRoleName.trim()
                                            if (clean.isNotEmpty() && totalRoleCount < 24) {
                                                roles.add(RoleSlot(clean, 1))
                                                newRoleName = ""
                                                haptics.tick()
                                            }
                                        }
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = newRoleName.trim().isNotEmpty() && totalRoleCount < 24) {
                                            roles.add(RoleSlot(newRoleName.trim(), 1))
                                            newRoleName = ""
                                            haptics.tick()
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (newRoleName.trim().isNotEmpty()) BrassGold else BrassMuted.copy(alpha = 0.35f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Add, "Додати роль", tint = TableFeltDeep)
                                    }
                                }
                            }
                        }
                    }
                }

                BrassButton(
                    text = if (mode == LotsMode.MATCHES) "Сховати в коробку й почати" else "Роздати ролі приватно",
                    onClick = ::startRound,
                    enabled = (mode == LotsMode.MATCHES && totalPlayers >= 2) || (mode == LotsMode.ROLES && totalRoleCount >= 2),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (allDrawn && currentlyRevealed == null) {
                RoundSummaryCard(
                    mode = mode,
                    roundLots = roundLots,
                    drawOrder = drawOrder,
                    revealAll = revealAll,
                    onRequestRevealAll = { showRevealConfirm = true },
                    onRematch = ::startRound,
                    onChangeSetup = ::resetRound
                )
            } else if (mode == LotsMode.MATCHES) {
                MatchesRoundCard(
                    roundId = roundId,
                    roundLots = roundLots,
                    drawnIndices = drawnIndices,
                    currentlyRevealed = currentlyRevealed,
                    currentPlayerNumber = currentPlayerNumber,
                    drawnCount = drawOrder.size,
                    allDrawn = allDrawn,
                    reducedMotion = reducedMotion,
                    haptics = haptics,
                    onDrawLot = { lot ->
                        if (lot.index !in drawnIndices && currentlyRevealed == null) {
                            drawOrder = drawOrder + lot.index
                            currentlyRevealed = lot
                        }
                    },
                    onHideRevealed = {
                        currentlyRevealed = null
                        haptics.tick()
                    },
                    onCancelRound = ::resetRound
                )
            } else {
                // Roles pass-and-play stage
                val revealed = currentlyRevealed
                AnimatedContent(
                    targetState = revealed,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = AleaMotion.PopSpring))
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "roleReveal"
                ) { active ->
                    if (active != null) {
                        FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Гравець ${drawOrder.size} із ${roundLots.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvoryMuted
                                )
                                Text(
                                    text = active.label,
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active.isMarked) CrimsonSuit else BrassBright,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Запам'ятай і сховай перед передачею",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                BrassButton(
                                    text = if (allDrawn) "Сховати й завершити" else "Сховати й передати далі",
                                    leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                                    onClick = {
                                        currentlyRevealed = null
                                        haptics.tick()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        FeltCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Черга: гравець $currentPlayerNumber із ${roundLots.size}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryInk
                                )
                                Text(
                                    text = "Торкнися будь-якого закритого конверта",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryMuted
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    roundLots.forEach { lot ->
                                        val isTaken = lot.index in drawnIndices
                                        Surface(
                                            modifier = Modifier
                                                .size(width = 64.dp, height = 84.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(enabled = !isTaken) {
                                                    drawOrder = drawOrder + lot.index
                                                    currentlyRevealed = lot
                                                    if (lot.isMarked) haptics.celebrate() else haptics.snap()
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isTaken) TableFeltDeep.copy(alpha = 0.4f) else TableFeltElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isTaken) TableFeltBorder.copy(alpha = 0.35f) else BrassGold
                                            )
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (isTaken) {
                                                    Text("—", color = IvoryMuted.copy(alpha = 0.35f))
                                                } else {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.Lock,
                                                            contentDescription = null,
                                                            tint = BrassBright,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = "#${lot.index + 1}",
                                                            style = MonoReadoutMedium,
                                                            color = IvoryMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                TextButton(onClick = ::resetRound) {
                                    Text("Скасувати раунд", color = IvoryMuted)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showRevealConfirm) {
        AleaDialog(
            onDismissRequest = { showRevealConfirm = false },
            title = { Text("Розкрити всі результати?", color = IvoryInk) },
            text = { Text("Усі гравці зможуть побачити повний розподіл цього раунду.", color = IvoryMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        revealAll = true
                        showRevealConfirm = false
                        haptics.snap()
                    }
                ) {
                    Text("Розкрити", color = BrassGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevealConfirm = false }) {
                    Text("Скасувати", color = IvoryMuted)
                }
            }
        )
    }
}

@Composable
private fun RoundSummaryCard(
    mode: LotsMode,
    roundLots: List<DrawnLot>,
    drawOrder: List<Int>,
    revealAll: Boolean,
    onRequestRevealAll: () -> Unit,
    onRematch: () -> Unit,
    onChangeSetup: () -> Unit
) {
    val lotsByIndex = remember(roundLots) { roundLots.associateBy { it.index } }
    FeltCard(brassAccent = true, elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (mode == LotsMode.MATCHES) "Усі сірники витягнуто" else "Усі витягнули жереб",
                style = MaterialTheme.typography.headlineMedium,
                color = BrassBright,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (mode == LotsMode.MATCHES) {
                    "Розіграно ${ukCount(roundLots.size, "сірник", "сірники", "сірників")}"
                } else {
                    "Роздано ${ukCount(roundLots.size, "жереб", "жереби", "жеребів")}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = IvoryMuted
            )

            AnimatedVisibility(visible = revealAll) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    drawOrder.forEachIndexed { turnIdx, lotIdx ->
                        val lot = lotsByIndex[lotIdx] ?: return@forEachIndexed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TableFeltDeep)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Гравець ${turnIdx + 1}",
                                    style = MonoReadoutMedium,
                                    color = IvoryInk
                                )
                                Text(
                                    text = "#${lot.index + 1}",
                                    style = MonoReadoutSmall,
                                    color = IvoryMuted.copy(alpha = 0.7f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (mode == LotsMode.MATCHES) {
                                    InlineMatchBadgeIcon(isShort = lot.isMarked, seed = lot.index)
                                }
                                Text(
                                    text = lot.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (lot.isMarked) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (lot.isMarked) CrimsonSuit else EmeraldPulse
                                )
                            }
                        }
                    }
                }
            }

            if (!revealAll) {
                FeltOutlineButton(
                    text = "Розкрити всі результати",
                    leadingIcon = { Icon(Icons.Outlined.Visibility, null, Modifier.size(18.dp)) },
                    onClick = onRequestRevealAll,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeltOutlineButton(
                    text = "Налаштування",
                    leadingIcon = { Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp)) },
                    onClick = onChangeSetup,
                    modifier = Modifier.weight(1f)
                )
                BrassButton(
                    text = "Ще раунд",
                    leadingIcon = { Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp)) },
                    onClick = onRematch,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MatchesRoundCard(
    roundId: Int,
    roundLots: List<DrawnLot>,
    drawnIndices: Set<Int>,
    currentlyRevealed: DrawnLot?,
    currentPlayerNumber: Int,
    drawnCount: Int,
    allDrawn: Boolean,
    reducedMotion: Boolean,
    haptics: HapticsHelper,
    onDrawLot: (DrawnLot) -> Unit,
    onHideRevealed: () -> Unit,
    onCancelRound: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val trayScrollState = rememberScrollState()

    // Active drag & pull-out animation state
    var activeDragIndex by remember(roundId) { mutableStateOf<Int?>(null) }
    val dragOffsetPx = remember(roundId) { Animatable(0f) }
    var crossedMidDrag by remember(roundId) { mutableStateOf(false) }

    var pullingLot by remember(roundId) { mutableStateOf<DrawnLot?>(null) }
    var pullOriginScreenX by remember(roundId) { mutableFloatStateOf(0f) }
    var pullStartHeadY by remember(roundId) { mutableFloatStateOf(0f) }
    val revealProgress = remember(roundId) { Animatable(0f) }
    val sparkProgress = remember(roundId) { Animatable(1f) }
    val shimmerProgress = remember(roundId) { Animatable(1f) }
    var isAnimating by remember(roundId) { mutableStateOf(false) }

    // Clear visual state when user hides the revealed match
    LaunchedEffect(currentlyRevealed) {
        if (currentlyRevealed == null && !isAnimating) {
            pullingLot = null
            activeDragIndex = null
            dragOffsetPx.snapTo(0f)
            revealProgress.snapTo(0f)
            sparkProgress.snapTo(1f)
            shimmerProgress.snapTo(1f)
        }
    }

    val remainingCount = (roundLots.size - drawnIndices.size).coerceAtLeast(0)
    val isShowingResult = currentlyRevealed != null && revealProgress.value >= 0.72f
    val headerPlayer = if (currentlyRevealed != null) drawnCount else currentPlayerNumber

    val stageHeightDp = 356.dp
    val boxHeightDp = 132.dp
    val boxBottomMarginDp = 14.dp
    val boxTopDp = stageHeightDp - boxBottomMarginDp - boxHeightDp // 210.dp
    val drawerLipDp = boxTopDp - 8.dp // 202.dp
    val restingHeadTopDp = drawerLipDp - 36.dp // 166.dp
    val commitThresholdPx = with(density) { 38.dp.toPx() }
    val maxPreCommitDragPx = with(density) { 40.dp.toPx() }
    val restingHeadTopPx = with(density) { restingHeadTopDp.toPx() }
    val clipLipYPx = with(density) { (boxTopDp - 3.dp).toPx() }

    val sparkAngles = remember {
        floatArrayOf(-155f, -125f, -65f, -25f, 20f, 55f, 120f, 160f)
    }

    val slotNumberPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val boxLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
    }

    fun commitDraw(lot: DrawnLot, originXInStagePx: Float, currentDragPx: Float) {
        if (isAnimating || currentlyRevealed != null || lot.index in drawnIndices) return
        scope.launch {
            isAnimating = true
            activeDragIndex = null
            pullingLot = lot
            pullOriginScreenX = originXInStagePx
            pullStartHeadY = restingHeadTopPx - currentDragPx
            onDrawLot(lot)
            haptics.snap()

            if (reducedMotion) {
                dragOffsetPx.snapTo(0f)
                revealProgress.snapTo(1f)
                sparkProgress.snapTo(1f)
                shimmerProgress.snapTo(1f)
                if (lot.isMarked) haptics.celebrate()
            } else {
                dragOffsetPx.snapTo(0f)
                revealProgress.snapTo(0f)
                sparkProgress.snapTo(1f)
                shimmerProgress.snapTo(1f)

                // Phase 1: Pull straight out of matchbox & glide smoothly into center spotlight
                revealProgress.animateTo(
                    targetValue = 0.56f,
                    animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
                )
                if (lot.isMarked) {
                    haptics.celebrate()
                    launch {
                        sparkProgress.snapTo(0f)
                        sparkProgress.animateTo(1f, tween(durationMillis = 520, easing = LinearEasing))
                    }
                } else {
                    launch {
                        shimmerProgress.snapTo(0f)
                        shimmerProgress.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
                    }
                }
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = AleaMotion.FeltEase)
                )
            }
            isAnimating = false
        }
    }

    FeltCard(
        brassAccent = currentlyRevealed != null,
        elevated = currentlyRevealed != null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Stable top status bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Гравець $headerPlayer із ${roundLots.size}",
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryInk
                    )
                    Text(
                        text = when {
                            currentlyRevealed != null -> "Запам'ятай і сховай перед передачею"
                            else -> "Потягни сірник вгору або торкнися"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TableFeltDeep,
                    border = BorderStroke(1.dp, TableFeltBorder)
                ) {
                    Text(
                        text = "$remainingCount/${roundLots.size}",
                        style = MonoReadoutMedium,
                        color = BrassBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Fixed-height physical Matchbox Stage (zero layout jump between pick and reveal)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeightDp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TableFeltDeep)
            ) {
                val stageWidthDp = maxWidth
                val stageWidthPx = with(density) { stageWidthDp.toPx() }
                val count = roundLots.size
                val isScrollable = count > 8

                val slotPitchDp = if (!isScrollable) {
                    ((stageWidthDp - 44.dp) / count.coerceAtLeast(1)).coerceIn(32.dp, 50.dp)
                } else {
                    38.dp
                }
                val boxWidthDp = if (!isScrollable) {
                    (slotPitchDp * count + 36.dp).coerceAtLeast(216.dp).coerceAtMost(stageWidthDp - 12.dp)
                } else {
                    slotPitchDp * count + 44.dp
                }
                val boxLeftOffsetDp = ((stageWidthDp - boxWidthDp) / 2f).coerceAtLeast(0.dp)
                val trayContentWidthDp = if (isScrollable) boxWidthDp + 24.dp else stageWidthDp
                val boxStartInTrayDp = if (isScrollable) 12.dp else boxLeftOffsetDp
                val firstSlotCenterInTrayDp = boxStartInTrayDp + (boxWidthDp - slotPitchDp * count) / 2f + slotPitchDp / 2f

                val revealVal = revealProgress.value
                val boxDimAlpha = (1f - ((revealVal - 0.35f) / 0.42f).coerceIn(0f, 1f))
                val boxShiftDownPx = with(density) { (revealVal * 26.dp.toPx()) }

                // Ambient felt spotlight backdrop
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val accentColor = when {
                        pullingLot?.isMarked == true && revealVal > 0.4f ->
                            CrimsonSuit.copy(alpha = 0.14f * ((revealVal - 0.4f) / 0.6f).coerceIn(0f, 1f))
                        pullingLot != null && revealVal > 0.4f ->
                            BrassGold.copy(alpha = 0.11f * ((revealVal - 0.4f) / 0.6f).coerceIn(0f, 1f))
                        else -> Color(0xFF1A362C).copy(alpha = 0.75f)
                    }
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor, Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.34f),
                            radius = size.maxDimension * 0.62f
                        )
                    )
                    // Subtle top border vignette
                    drawRoundRect(
                        color = TableFeltBorder.copy(alpha = 0.45f),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Interactive matchbox tray (horizontally scrollable only when count > 8)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = boxDimAlpha
                            translationY = boxShiftDownPx
                        }
                        .let { base ->
                            if (isScrollable && currentlyRevealed == null) {
                                base.horizontalScroll(trayScrollState)
                            } else {
                                base
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .width(trayContentWidthDp)
                            .fillMaxHeight()
                    ) {
                        val slotPitchPx = with(density) { slotPitchDp.toPx() }
                        val firstSlotCenterPx = with(density) { firstSlotCenterInTrayDp.toPx() }
                        val boxStartPx = with(density) { boxStartInTrayDp.toPx() }
                        val boxWidthPx = with(density) { boxWidthDp.toPx() }
                        val boxTopPx = with(density) { boxTopDp.toPx() }
                        val boxHeightPx = with(density) { boxHeightDp.toPx() }
                        val drawerLipPx = with(density) { drawerLipDp.toPx() }

                        // Layer 1: Box back wall + resting/dragging matchsticks (clipped at front lip) + box front sleeve
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawMatchboxBack(
                                boxLeft = boxStartPx,
                                boxWidth = boxWidthPx,
                                drawerLipY = drawerLipPx,
                                boxTopY = boxTopPx,
                                boxHeight = boxHeightPx
                            )

                            // Resting & pre-commit dragging matchsticks, strictly clipped at the front sleeve rim
                            val stickW = 7.dp.toPx()
                            clipRect(top = 0f, bottom = clipLipYPx) {
                                roundLots.forEach { lot ->
                                    val isAlreadyOut = lot.index in drawnIndices || pullingLot?.index == lot.index
                                    if (!isAlreadyOut) {
                                        val cx = firstSlotCenterPx + lot.index * slotPitchPx
                                        val isBeingDragged = activeDragIndex == lot.index
                                        val lift = if (isBeingDragged) dragOffsetPx.value else 0f
                                        val headY = restingHeadTopPx - lift
                                        // Always draw full concealed shaft pre-commit so no hint leaks
                                        drawMatchstick(
                                            centerX = cx,
                                            headTopY = headY,
                                            stickWidth = stickW,
                                            totalLength = 148.dp.toPx(),
                                            isShort = false,
                                            seed = lot.index + roundId * 31,
                                            highlight = if (isBeingDragged) (lift / commitThresholdPx).coerceIn(0f, 1f) else 0f
                                        )
                                    }
                                }
                            }

                            // Solid front sleeve of the matchbox (occludes lower sticks completely)
                            drawMatchboxFront(
                                boxLeft = boxStartPx,
                                boxWidth = boxWidthPx,
                                boxTopY = boxTopPx,
                                boxHeight = boxHeightPx,
                                remainingCount = remainingCount,
                                totalCount = roundLots.size,
                                labelPaint = boxLabelPaint,
                                slotNumberPaint = slotNumberPaint,
                                firstSlotCenterX = firstSlotCenterPx,
                                slotPitchPx = slotPitchPx,
                                drawnIndices = drawnIndices,
                                activeIndex = activeDragIndex ?: pullingLot?.index
                            )
                        }

                        // Layer 2: Invisible ergonomic touch & vertical-drag targets for each remaining matchstick
                        if (currentlyRevealed == null && !isAnimating) {
                            roundLots.forEach { lot ->
                                val isTaken = lot.index in drawnIndices
                                val slotCenterDp = firstSlotCenterInTrayDp + slotPitchDp * lot.index
                                val hitWidthDp = slotPitchDp.coerceAtLeast(34.dp)
                                val hitLeftDp = slotCenterDp - hitWidthDp / 2f
                                val slotCenterInTrayPx = firstSlotCenterPx + lot.index * slotPitchPx

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = with(density) { hitLeftDp.toPx() }.roundToInt(),
                                                y = with(density) { (restingHeadTopDp - 44.dp).toPx() }.roundToInt()
                                            )
                                        }
                                        .size(width = hitWidthDp, height = 104.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Сірник ${lot.index + 1}"
                                            stateDescription = if (isTaken) "Витягнуто" else "Доступний"
                                        }
                                        .then(
                                            if (!isTaken) {
                                                Modifier
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {
                                                            val screenX = slotCenterInTrayPx - trayScrollState.value
                                                            commitDraw(lot, screenX, 0f)
                                                        }
                                                    )
                                                    .pointerInput(roundId, lot.index, isTaken) {
                                                        var accumulatedDrag = 0f
                                                        detectVerticalDragGestures(
                                                            onDragStart = {
                                                                if (activeDragIndex == null && !isAnimating) {
                                                                    activeDragIndex = lot.index
                                                                    crossedMidDrag = false
                                                                    accumulatedDrag = 0f
                                                                    scope.launch { dragOffsetPx.snapTo(0f) }
                                                                    haptics.tick()
                                                                }
                                                            },
                                                            onVerticalDrag = { change, dragAmount ->
                                                                if (activeDragIndex != lot.index || isAnimating) return@detectVerticalDragGestures
                                                                change.consume()
                                                                accumulatedDrag = (accumulatedDrag - dragAmount)
                                                                    .coerceIn(0f, maxPreCommitDragPx + 24f)
                                                                if (!crossedMidDrag && accumulatedDrag >= commitThresholdPx * 0.52f) {
                                                                    crossedMidDrag = true
                                                                    haptics.tick()
                                                                }
                                                                if (accumulatedDrag >= commitThresholdPx) {
                                                                    val screenX = slotCenterInTrayPx - trayScrollState.value
                                                                    commitDraw(lot, screenX, commitThresholdPx)
                                                                } else {
                                                                    val target = accumulatedDrag
                                                                    scope.launch { dragOffsetPx.snapTo(target) }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                if (activeDragIndex == lot.index && !isAnimating) {
                                                                    scope.launch {
                                                                        dragOffsetPx.animateTo(
                                                                            0f,
                                                                            animationSpec = AleaMotion.SnappySpring
                                                                        )
                                                                        if (activeDragIndex == lot.index) {
                                                                            activeDragIndex = null
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                if (activeDragIndex == lot.index && !isAnimating) {
                                                                    scope.launch {
                                                                        dragOffsetPx.animateTo(
                                                                            0f,
                                                                            animationSpec = AleaMotion.SnappySpring
                                                                        )
                                                                        if (activeDragIndex == lot.index) {
                                                                            activeDragIndex = null
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        )
                                                    }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // Subtle scroll hint pills if there are 9..20 matches and box is scrollable
                if (isScrollable && currentlyRevealed == null) {
                    if (trayScrollState.value > 8) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 8.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(TableFeltSurface.copy(alpha = 0.86f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("←", style = MonoReadoutSmall, color = BrassBright)
                        }
                    }
                    if (trayScrollState.value < trayScrollState.maxValue - 8) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 8.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(TableFeltSurface.copy(alpha = 0.86f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("→", style = MonoReadoutSmall, color = BrassBright)
                        }
                    }
                }

                // Idle subtle directional pull cue above the matchbox
                if (currentlyRevealed == null && activeDragIndex == null) {
                    Text(
                        text = if (isScrollable) "↑ потягни • ↔ гортай" else "↑ потягни вгору",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassMuted.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    )
                }

                // Layer 3: Emerging / Hero Revealed Matchstick + Sparks / Shimmer
                val drawnLot = pullingLot
                if (drawnLot != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val liftPhase = (revealVal / 0.56f).coerceIn(0f, 1f)
                        val centerPhase = ((revealVal - 0.30f) / 0.70f).coerceIn(0f, 1f)
                        val smoothCenter = centerPhase * centerPhase * (3f - 2f * centerPhase)

                        val heroCenterX = stageWidthPx / 2f
                        val currentX = pullOriginScreenX + (heroCenterX - pullOriginScreenX) * smoothCenter

                        val heroHeadTopY = 20.dp.toPx()
                        val currentHeadY = pullStartHeadY + (heroHeadTopY - pullStartHeadY) * liftPhase

                        val trayStickW = 7.dp.toPx()
                        val heroStickW = 10.5.dp.toPx()
                        val stickW = trayStickW + (heroStickW - trayStickW) * smoothCenter

                        val fullLength = (152.dp.toPx() + (182.dp.toPx() - 152.dp.toPx()) * smoothCenter)
                        val shortLength = (80.dp.toPx() + (94.dp.toPx() - 80.dp.toPx()) * smoothCenter)
                        val stickLength = if (drawnLot.isMarked) shortLength else fullLength

                        // Clip strictly above the matchbox lip while emerging so it physically slides out
                        val bottomClip = if (revealVal < 0.62f) clipLipYPx + boxShiftDownPx else size.height
                        clipRect(top = 0f, bottom = bottomClip) {
                            // Ghost length guide for short match so length contrast is unmistakable
                            if (drawnLot.isMarked && smoothCenter > 0.35f) {
                                val ghostAlpha = ((smoothCenter - 0.35f) / 0.65f).coerceIn(0f, 1f) * 0.24f
                                val ghostTop = currentHeadY + stickLength + 6.dp.toPx()
                                val ghostBottom = currentHeadY + fullLength
                                if (ghostBottom > ghostTop) {
                                    drawRoundRect(
                                        color = IvoryMuted.copy(alpha = ghostAlpha),
                                        topLeft = Offset(currentX - stickW / 2f, ghostTop),
                                        size = Size(stickW, ghostBottom - ghostTop),
                                        cornerRadius = CornerRadius(2.dp.toPx()),
                                        style = Stroke(
                                            width = 1.2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
                                        )
                                    )
                                }
                            }

                            drawMatchstick(
                                centerX = currentX,
                                headTopY = currentHeadY,
                                stickWidth = stickW,
                                totalLength = stickLength,
                                isShort = drawnLot.isMarked,
                                seed = drawnLot.index + roundId * 31,
                                highlight = (1f - revealVal * 0.65f).coerceIn(0f, 1f)
                            )

                            // Calm brass glint sliding down a safe long match
                            val shim = shimmerProgress.value
                            if (!drawnLot.isMarked && shim < 1f) {
                                val glintY = currentHeadY + 24.dp.toPx() + shim * (stickLength - 28.dp.toPx())
                                val glintAlpha = sin(shim * PI).toFloat() * 0.55f
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            BrassBright.copy(alpha = glintAlpha),
                                            Color.Transparent
                                        ),
                                        startY = glintY - 18.dp.toPx(),
                                        endY = glintY + 18.dp.toPx()
                                    ),
                                    topLeft = Offset(currentX - stickW / 2f, glintY - 18.dp.toPx()),
                                    size = Size(stickW, 36.dp.toPx())
                                )
                            }
                        }

                        // Subtle ember & splinter spark burst at the snapped end of a short match
                        val spark = sparkProgress.value
                        if (drawnLot.isMarked && spark < 1f) {
                            val breakY = currentHeadY + stickLength
                            val fade = (1f - spark).pow(1.5f)
                            // Soft shock ring at the break
                            val ringR = 10.dp.toPx() + spark * 44.dp.toPx()
                            drawCircle(
                                color = CrimsonSuit.copy(alpha = 0.42f * fade),
                                radius = ringR,
                                center = Offset(currentX, breakY),
                                style = Stroke(width = 1.8.dp.toPx() * (1f - spark * 0.5f))
                            )
                            sparkAngles.forEachIndexed { i, deg ->
                                val rad = Math.toRadians(deg.toDouble())
                                val dist = 12.dp.toPx() + spark * (42.dp.toPx() + (i % 3) * 10.dp.toPx())
                                val px = currentX + (cos(rad) * dist).toFloat()
                                val py = breakY + (sin(rad) * dist).toFloat() + spark * spark * 14.dp.toPx()
                                val sparkColor = when (i % 3) {
                                    0 -> CrimsonSuit
                                    1 -> AmberWarn
                                    else -> BrassBright
                                }
                                drawCircle(
                                    color = sparkColor.copy(alpha = 0.85f * fade),
                                    radius = (2.6.dp.toPx() * (1f - spark * 0.55f)).coerceAtLeast(1f),
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }

                    // Reveal verdict overlay cleanly positioned in the lower zone of the stage
                    val verdictAlpha = ((revealVal - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    if (verdictAlpha > 0.01f) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp)
                                .alpha(verdictAlpha),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (drawnLot.isMarked) CrimsonSuit.copy(alpha = 0.16f) else BrassGold.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (drawnLot.isMarked) CrimsonSuit.copy(alpha = 0.5f) else BrassGold.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = "Сірник #${drawnLot.index + 1}",
                                    style = MonoReadoutSmall,
                                    color = if (drawnLot.isMarked) CrimsonSuit else BrassBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = drawnLot.label,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (drawnLot.isMarked) CrimsonSuit else BrassBright,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (drawnLot.isMarked) {
                                    "Випав короткий — твоя черга!"
                                } else {
                                    "Повний сірник — усе чисто"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Fixed-height action slot below stage (prevents any vertical bounce on reveal/hide)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                contentAlignment = Alignment.Center
            ) {
                if (currentlyRevealed != null) {
                    BrassButton(
                        text = if (allDrawn) "Сховати й завершити" else "Сховати й передати далі",
                        leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                        onClick = onHideRevealed,
                        enabled = isShowingResult || reducedMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    TextButton(onClick = onCancelRound) {
                        Text("Скасувати раунд", color = IvoryMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = IvoryInk,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = TableFeltDeep,
            border = BorderStroke(1.dp, TableFeltBorder)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (value > min) onChange(value - 1) },
                    enabled = value > min,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Outlined.Remove,
                        contentDescription = "Менше",
                        tint = if (value > min) IvoryInk else IvoryMuted.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value.toString(),
                    style = MonoReadoutMedium.copy(fontSize = 15.sp),
                    color = BrassBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(34.dp)
                )
                IconButton(
                    onClick = { if (value < max) onChange(value + 1) },
                    enabled = value < max,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Більше",
                        tint = if (value < max) BrassGold else IvoryMuted.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Clean setup preview showing all 2..20 matchsticks with flush heads,
 * clearly contrasting full-length splints against snapped short ones.
 */
@Composable
private fun MatchSetupPreview(
    total: Int,
    shortCount: Int
) {
    val longCount = (total - shortCount).coerceAtLeast(0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TableFeltDeep)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            val count = total.coerceIn(2, 20)
            val horizontalPad = 14.dp.toPx()
            val usableW = (size.width - horizontalPad * 2f).coerceAtLeast(40f)
            val maxPitch = 28.dp.toPx()
            val pitch = (usableW / count).coerceAtMost(maxPitch)
            val totalRowW = pitch * (count - 1)
            val startX = (size.width - totalRowW) / 2f

            // Scale matchstick width smoothly so 2..20 sticks all fit without crowding
            val stickW = (pitch * 0.30f).coerceIn(3.8.dp.toPx(), 7.5.dp.toPx())
            val headTopY = 8.dp.toPx()
            val longLen = size.height - headTopY - 8.dp.toPx()
            val shortLen = longLen * 0.52f

            // Subtle alignment hairline at the bottom of the full matchsticks
            val baselineY = headTopY + longLen
            drawLine(
                color = TableFeltBorder.copy(alpha = 0.55f),
                start = Offset(horizontalPad, baselineY + 3.dp.toPx()),
                end = Offset(size.width - horizontalPad, baselineY + 3.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            // Subtle dashed line marking the snapped short length
            val shortLineY = headTopY + shortLen
            drawLine(
                color = CrimsonSuit.copy(alpha = 0.25f),
                start = Offset(horizontalPad, shortLineY),
                end = Offset(size.width - horizontalPad, shortLineY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            for (i in 0 until count) {
                val isShort = i >= longCount
                val cx = startX + i * pitch
                drawMatchstick(
                    centerX = cx,
                    headTopY = headTopY,
                    stickWidth = stickW,
                    totalLength = if (isShort) shortLen else longLen,
                    isShort = isShort,
                    seed = i + 7
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(WoodMid)
                )
                Text(
                    text = "Довгих: $longCount",
                    style = MonoReadoutSmall,
                    color = IvoryMuted
                )
            }
            Text(
                text = "  •  ",
                style = MonoReadoutSmall,
                color = TableFeltBorder
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CrimsonSuit)
                )
                Text(
                    text = "Коротких: $shortCount",
                    style = MonoReadoutSmall,
                    color = CrimsonSuit
                )
            }
        }
    }
}

@Composable
private fun InlineMatchBadgeIcon(
    isShort: Boolean,
    seed: Int
) {
    Canvas(modifier = Modifier.size(width = 12.dp, height = 26.dp)) {
        val len = if (isShort) size.height * 0.58f else size.height - 2.dp.toPx()
        drawMatchstick(
            centerX = size.width / 2f,
            headTopY = 1.dp.toPx(),
            stickWidth = 3.2.dp.toPx(),
            totalLength = len,
            isShort = isShort,
            seed = seed
        )
    }
}

/**
 * Draws the recessed rear cavity and wooden drawer lip behind the resting matchsticks.
 */
private fun DrawScope.drawMatchboxBack(
    boxLeft: Float,
    boxWidth: Float,
    drawerLipY: Float,
    boxTopY: Float,
    boxHeight: Float
) {
    val corner = 12.dp.toPx()
    val drawerInset = 6.dp.toPx()
    val drawerLeft = boxLeft + drawerInset
    val drawerWidth = boxWidth - drawerInset * 2f

    // Ground drop shadow under the matchbox
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent),
            center = Offset(boxLeft + boxWidth / 2f, boxTopY + boxHeight + 3.dp.toPx()),
            radius = boxWidth * 0.56f
        ),
        topLeft = Offset(boxLeft - 10.dp.toPx(), boxTopY + boxHeight - 8.dp.toPx()),
        size = Size(boxWidth + 20.dp.toPx(), 22.dp.toPx())
    )

    // Wooden inner tray rim protruding slightly above the outer lacquer sleeve
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(DrawerRimDark, DrawerRimLight, WoodMid, DrawerRimDark),
            startX = drawerLeft,
            endX = drawerLeft + drawerWidth
        ),
        topLeft = Offset(drawerLeft, drawerLipY),
        size = Size(drawerWidth, (boxTopY - drawerLipY) + 14.dp.toPx()),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )

    // Dark recessed cavity inside the wooden tray where the matchsticks sit
    val wallPad = 4.dp.toPx()
    drawRoundRect(
        color = MatchboxInterior,
        topLeft = Offset(drawerLeft + wallPad, drawerLipY + 3.dp.toPx()),
        size = Size(drawerWidth - wallPad * 2f, (boxTopY - drawerLipY) + 10.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    // Outer box base shape behind front face (guards side edges)
    drawRoundRect(
        color = MatchboxBottom,
        topLeft = Offset(boxLeft, boxTopY),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(corner, corner)
    )
}

/**
 * Draws the solid front sleeve of the Alea brass-bound matchbox,
 * masking the lower portion of all resting matchsticks.
 */
private fun DrawScope.drawMatchboxFront(
    boxLeft: Float,
    boxWidth: Float,
    boxTopY: Float,
    boxHeight: Float,
    remainingCount: Int,
    totalCount: Int,
    labelPaint: Paint,
    slotNumberPaint: Paint,
    firstSlotCenterX: Float,
    slotPitchPx: Float,
    drawnIndices: Set<Int>,
    activeIndex: Int?
) {
    val corner = 12.dp.toPx()

    // Thin visible front wooden bevel of the inner tray right above the sleeve lip
    val drawerInset = 6.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(DrawerRimLight.copy(alpha = 0.85f), DrawerRimDark),
            startY = boxTopY - 3.dp.toPx(),
            endY = boxTopY + 1.dp.toPx()
        ),
        topLeft = Offset(boxLeft + drawerInset + 3.dp.toPx(), boxTopY - 3.dp.toPx()),
        size = Size(boxWidth - (drawerInset + 3.dp.toPx()) * 2f, 4.dp.toPx())
    )

    // Main outer lacquer sleeve body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(MatchboxTop, Color(0xFF12241D), MatchboxBottom),
            startY = boxTopY,
            endY = boxTopY + boxHeight
        ),
        topLeft = Offset(boxLeft, boxTopY),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(corner, corner)
    )

    // Subtle phosphorus striker strips on left and right edges of the sleeve
    val strikerW = 7.dp.toPx()
    val strikerTop = boxTopY + 16.dp.toPx()
    val strikerH = boxHeight - 32.dp.toPx()
    listOf(boxLeft + 3.dp.toPx(), boxLeft + boxWidth - strikerW - 3.dp.toPx()).forEach { sx ->
        drawRoundRect(
            color = StrikerBase,
            topLeft = Offset(sx, strikerTop),
            size = Size(strikerW, strikerH),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        val dotStep = 6.dp.toPx()
        var dy = strikerTop + 4.dp.toPx()
        var row = 0
        while (dy < strikerTop + strikerH - 3.dp.toPx()) {
            val dx = sx + if (row % 2 == 0) 2.2.dp.toPx() else 4.6.dp.toPx()
            drawCircle(color = StrikerDot, radius = 0.9.dp.toPx(), center = Offset(dx, dy))
            dy += dotStep
            row++
        }
    }

    // Burnished brass top binding bar along the sleeve lip
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(BrassMuted, BrassBright, BrassGold, BrassBright, BrassMuted),
            startX = boxLeft + 8.dp.toPx(),
            endX = boxLeft + boxWidth - 8.dp.toPx()
        ),
        start = Offset(boxLeft + 8.dp.toPx(), boxTopY + 1.2.dp.toPx()),
        end = Offset(boxLeft + boxWidth - 8.dp.toPx(), boxTopY + 1.2.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Outer sleeve hairline brass border
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(BrassGold.copy(alpha = 0.72f), BrassMuted.copy(alpha = 0.35f)),
            startY = boxTopY,
            endY = boxTopY + boxHeight
        ),
        topLeft = Offset(boxLeft, boxTopY),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Slot index marks engraved neatly under each matchstick along the upper rim
    slotNumberPaint.textSize = 9.5.sp.toPx()
    val slotLabelY = boxTopY + 16.dp.toPx()
    for (i in 0 until totalCount) {
        val cx = firstSlotCenterX + i * slotPitchPx
        val isTaken = i in drawnIndices
        val isActive = activeIndex == i
        slotNumberPaint.color = when {
            isActive -> BrassBright.toArgb()
            isTaken -> IvoryMuted.copy(alpha = 0.22f).toArgb()
            else -> BrassGold.copy(alpha = 0.78f).toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText(
            "${i + 1}",
            cx,
            slotLabelY,
            slotNumberPaint
        )
        // Tiny notch pip directly above number
        drawCircle(
            color = when {
                isActive -> BrassBright
                isTaken -> TableFeltBorder.copy(alpha = 0.3f)
                else -> BrassMuted.copy(alpha = 0.65f)
            },
            radius = if (isActive) 1.8.dp.toPx() else 1.2.dp.toPx(),
            center = Offset(cx, boxTopY + 6.5.dp.toPx())
        )
    }

    // Minimalist embossed Alea brass emblem plate in the center of the sleeve
    val plateMarginX = 18.dp.toPx()
    val plateTop = boxTopY + 28.dp.toPx()
    val plateW = (boxWidth - plateMarginX * 2f).coerceAtLeast(80.dp.toPx())
    val plateH = boxHeight - 40.dp.toPx()
    drawRoundRect(
        color = BrassMuted.copy(alpha = 0.34f),
        topLeft = Offset(boxLeft + plateMarginX, plateTop),
        size = Size(plateW, plateH),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )

    // Center diamond crest + crisp engraved status caption
    val cx = boxLeft + boxWidth / 2f
    val diamondY = plateTop + 20.dp.toPx()
    val dSize = 7.dp.toPx()
    val diamond = Path().apply {
        moveTo(cx, diamondY - dSize)
        lineTo(cx + dSize * 0.75f, diamondY)
        lineTo(cx, diamondY + dSize)
        lineTo(cx - dSize * 0.75f, diamondY)
        close()
    }
    drawPath(diamond, color = BrassGold.copy(alpha = 0.22f))
    drawPath(diamond, color = BrassGold.copy(alpha = 0.75f), style = Stroke(width = 1.1.dp.toPx()))
    // Subtle flanking brass accent lines beside the diamond
    val wingGap = 13.dp.toPx()
    val wingLen = (plateW * 0.22f).coerceIn(16.dp.toPx(), 42.dp.toPx())
    drawLine(
        color = BrassMuted.copy(alpha = 0.55f),
        start = Offset(cx - wingGap - wingLen, diamondY),
        end = Offset(cx - wingGap, diamondY),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = BrassMuted.copy(alpha = 0.55f),
        start = Offset(cx + wingGap, diamondY),
        end = Offset(cx + wingGap + wingLen, diamondY),
        strokeWidth = 1.dp.toPx()
    )

    labelPaint.textSize = 11.5.sp.toPx()
    labelPaint.color = BrassBright.copy(alpha = 0.84f).toArgb()
    drawContext.canvas.nativeCanvas.drawText(
        "ALEA • $remainingCount із $totalCount",
        cx,
        plateTop + plateH - 18.dp.toPx(),
        labelPaint
    )
}

/**
 * Renders a crisp, tactile wooden matchstick:
 * - Square-beveled aspen splint with directional lighting & subtle deterministic grain
 * - Paraffin-darkened collar right below the head
 * - Sculpted teardrop crimson sulfur head with specular highlight and matte mineral specks
 * - Clean flat cut (long) or jagged splintered fracture (short)
 */
private fun DrawScope.drawMatchstick(
    centerX: Float,
    headTopY: Float,
    stickWidth: Float,
    totalLength: Float,
    isShort: Boolean,
    seed: Int,
    highlight: Float = 0f
) {
    val headW = stickWidth * 1.76f
    val headH = stickWidth * 2.34f
    val shaftTopY = headTopY + headH * 0.74f
    val bottomY = (headTopY + totalLength).coerceAtLeast(shaftTopY + stickWidth * 1.4f)
    val halfW = stickWidth / 2f
    val leftX = centerX - halfW
    val rightX = centerX + halfW

    // Soft cast shadow for dimensional depth over felt
    val shadowDx = stickWidth * 0.22f
    val shadowDy = stickWidth * 0.18f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(leftX + shadowDx, shaftTopY + shadowDy),
        size = Size(stickWidth, (bottomY - shaftTopY).coerceAtLeast(4f)),
        cornerRadius = CornerRadius(stickWidth * 0.15f)
    )

    // Wooden splint body (flat bottom for long, jagged splinter break for short)
    val shaftPath = Path().apply {
        moveTo(leftX, shaftTopY)
        lineTo(rightX, shaftTopY)
        if (isShort) {
            val jag = (stickWidth * 0.78f).coerceAtMost((bottomY - shaftTopY) * 0.35f)
            val flip = if (seed % 2 == 0) 1f else -1f
            val p1 = bottomY - jag * (0.35f + 0.15f * flip)
            val p2 = bottomY - jag * 0.92f
            val p3 = bottomY - jag * 0.12f
            val p4 = bottomY - jag * (0.65f - 0.15f * flip)
            lineTo(rightX, p1)
            lineTo(centerX + halfW * 0.36f, p2)
            lineTo(centerX - halfW * 0.05f, p3)
            lineTo(centerX - halfW * 0.48f, p4)
            lineTo(leftX, bottomY - jag * 0.22f)
        } else {
            val bevel = stickWidth * 0.12f
            lineTo(rightX, bottomY - bevel)
            lineTo(rightX - bevel, bottomY)
            lineTo(leftX + bevel, bottomY)
            lineTo(leftX, bottomY - bevel)
        }
        close()
    }

    drawPath(
        path = shaftPath,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to WoodLight,
                0.28f to WoodMid,
                0.72f to WoodWarm,
                1.00f to WoodShadow
            ),
            startX = leftX,
            endX = rightX
        )
    )

    // Subtle deterministic wood grain streaks
    val g1Frac = 0.28f + ((seed * 17) % 19) / 100f
    val g2Frac = 0.62f + ((seed * 29) % 18) / 100f
    val grainBottom = if (isShort) bottomY - stickWidth * 0.8f else bottomY - stickWidth * 0.15f
    if (grainBottom > shaftTopY + 4f) {
        drawLine(
            color = WoodGrain.copy(alpha = 0.24f),
            start = Offset(leftX + stickWidth * g1Frac, shaftTopY + stickWidth * 0.3f),
            end = Offset(leftX + stickWidth * g1Frac, grainBottom),
            strokeWidth = (stickWidth * 0.09f).coerceAtLeast(0.6f)
        )
        drawLine(
            color = WoodGrain.copy(alpha = 0.18f),
            start = Offset(leftX + stickWidth * g2Frac, shaftTopY + stickWidth * 0.6f),
            end = Offset(leftX + stickWidth * g2Frac, grainBottom - stickWidth * 0.2f),
            strokeWidth = (stickWidth * 0.07f).coerceAtLeast(0.5f)
        )
    }

    // Subtle paraffin-dipped darkened collar directly under the sulfur head
    val collarH = (headH * 0.44f).coerceAtMost((bottomY - shaftTopY) * 0.4f)
    if (collarH > 2f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(WoodCollar.copy(alpha = 0.48f), Color.Transparent),
                startY = shaftTopY,
                endY = shaftTopY + collarH
            ),
            topLeft = Offset(leftX, shaftTopY),
            size = Size(stickWidth, collarH)
        )
    }

    // Crisp hairline contour on the wooden shaft (and darker exposed fiber line on broken tips)
    drawPath(
        path = shaftPath,
        color = if (isShort) WoodFracture.copy(alpha = 0.55f) else WoodShadow.copy(alpha = 0.42f),
        style = Stroke(
            width = (stickWidth * 0.08f).coerceAtLeast(0.75f),
            join = StrokeJoin.Miter
        )
    )

    // Sculpted teardrop crimson sulfur head
    val headHalfW = headW / 2f
    val neckHalfW = stickWidth * 0.56f
    val headBottomY = headTopY + headH
    val headPath = Path().apply {
        moveTo(centerX, headTopY)
        cubicTo(
            centerX + headHalfW * 0.96f, headTopY,
            centerX + headHalfW * 1.04f, headTopY + headH * 0.58f,
            centerX + neckHalfW, headBottomY
        )
        quadraticTo(
            centerX, headBottomY + stickWidth * 0.16f,
            centerX - neckHalfW, headBottomY
        )
        cubicTo(
            centerX - headHalfW * 1.04f, headTopY + headH * 0.58f,
            centerX - headHalfW * 0.96f, headTopY,
            centerX, headTopY
        )
        close()
    }

    // Sulfur head drop shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.26f),
        topLeft = Offset(centerX - headHalfW + shadowDx, headTopY + shadowDy),
        size = Size(headW, headH)
    )

    // 3D studio-lit radial shading on the sulfur bulb
    drawPath(
        path = headPath,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to SulfurHighlight,
                0.28f to SulfurBright,
                0.68f to SulfurBody,
                1.00f to SulfurDeep
            ),
            center = Offset(centerX - headHalfW * 0.26f, headTopY + headH * 0.30f),
            radius = headH * 0.92f
        )
    )

    // Soft upper-left specular highlight
    drawOval(
        color = Color(0xFFFFCFC4).copy(alpha = 0.38f + highlight * 0.16f),
        topLeft = Offset(centerX - headHalfW * 0.54f, headTopY + headH * 0.15f),
        size = Size(headW * 0.28f, headH * 0.32f)
    )

    // Matte mineral sulfur specks
    val speckR = (stickWidth * 0.08f).coerceAtLeast(0.65f)
    drawCircle(
        color = SulfurDeep.copy(alpha = 0.55f),
        radius = speckR,
        center = Offset(centerX + headHalfW * 0.28f, headTopY + headH * 0.58f)
    )
    drawCircle(
        color = SulfurDeep.copy(alpha = 0.45f),
        radius = speckR * 0.85f,
        center = Offset(centerX - headHalfW * 0.12f, headTopY + headH * 0.72f)
    )
    drawCircle(
        color = Color(0xFFFFD8CC).copy(alpha = 0.26f),
        radius = speckR * 0.75f,
        center = Offset(centerX + headHalfW * 0.16f, headTopY + headH * 0.32f)
    )

    // Crisp rim outline on head (brightens subtly when actively pulled)
    drawPath(
        path = headPath,
        color = if (highlight > 0.05f) {
            BrassBright.copy(alpha = 0.25f + highlight * 0.45f)
        } else {
            SulfurHighlight.copy(alpha = 0.26f)
        },
        style = Stroke(width = (stickWidth * 0.09f).coerceAtLeast(0.75f))
    )
}
