package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.aleaTextFieldColors
import com.alea.trng.ui.components.copyToClipboard
import com.alea.trng.ui.components.formatUk
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private enum class NumbersMode(val label: String) {
    INT("Цілі"),
    FLOAT("Дійсні"),
    GAUSS("Гаус"),
    DATETIME("Дата/час")
}

private enum class DateTimeKind(val label: String) {
    DATE("Дата"),
    TIME("Час"),
    BOTH("Обидва")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumbersScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var modeName by rememberSaveable { mutableStateOf(NumbersMode.INT.name) }
    val mode = remember(modeName) { NumbersMode.entries.firstOrNull { it.name == modeName } ?: NumbersMode.INT }

    // Shared integer / general controls
    var minText by rememberSaveable { mutableStateOf("1") }
    var maxText by rememberSaveable { mutableStateOf("100") }
    var count by rememberSaveable { mutableIntStateOf(1) }
    var uniqueOnly by rememberSaveable { mutableStateOf(true) }
    var sorted by rememberSaveable { mutableStateOf(false) }

    // Float & Gaussian controls
    var floatMinText by rememberSaveable { mutableStateOf("0") }
    var floatMaxText by rememberSaveable { mutableStateOf("1") }
    var decimals by rememberSaveable { mutableIntStateOf(3) }
    var meanText by rememberSaveable { mutableStateOf("0") }
    var stdDevText by rememberSaveable { mutableStateOf("1") }

    // Date / Time controls
    var dtKindName by rememberSaveable { mutableStateOf(DateTimeKind.DATE.name) }
    val dtKind = remember(dtKindName) { DateTimeKind.entries.firstOrNull { it.name == dtKindName } ?: DateTimeKind.DATE }
    val currentYear = remember { LocalDate.now().year }
    var startDateText by rememberSaveable { mutableStateOf("$currentYear-01-01") }
    var endDateText by rememberSaveable { mutableStateOf("$currentYear-12-31") }
    var startTimeText by rememberSaveable { mutableStateOf("00:00") }
    var endTimeText by rememberSaveable { mutableStateOf("23:59") }

    var displayResults by remember { mutableStateOf<List<String>>(emptyList()) }
    var statsNote by remember { mutableStateOf<String?>(null) }
    var resultSeq by remember { mutableIntStateOf(0) }
    var isGenerating by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    val popScale = remember { Animatable(1f) }
    val dateFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    // Validations
    val minVal = minText.trim().toIntOrNull()
    val maxVal = maxText.trim().toIntOrNull()
    val intBoundsValid = minVal != null && maxVal != null
    val intLow = if (intBoundsValid) minOf(minVal!!, maxVal!!) else 1
    val intHigh = if (intBoundsValid) maxOf(minVal!!, maxVal!!) else 100
    val intSpan = if (intBoundsValid) (intHigh.toLong() - intLow.toLong() + 1L) else 0L
    val maxAllowedIntCount = if (uniqueOnly && intBoundsValid) intSpan.coerceIn(1L, 50L).toInt() else 50

    val fMin = floatMinText.trim().replace(',', '.').toDoubleOrNull()
    val fMax = floatMaxText.trim().replace(',', '.').toDoubleOrNull()
    val gMean = meanText.trim().replace(',', '.').toDoubleOrNull()
    val gStd = stdDevText.trim().replace(',', '.').toDoubleOrNull()

    val parsedStartDate = remember(startDateText) { runCatching { LocalDate.parse(startDateText.trim(), dateFmt) }.getOrNull() }
    val parsedEndDate = remember(endDateText) { runCatching { LocalDate.parse(endDateText.trim(), dateFmt) }.getOrNull() }
    val parsedStartTime = remember(startTimeText) { runCatching { LocalTime.parse(startTimeText.trim(), timeFmt) }.getOrNull() }
    val parsedEndTime = remember(endTimeText) { runCatching { LocalTime.parse(endTimeText.trim(), timeFmt) }.getOrNull() }

    val maxAllowedCount = if (mode == NumbersMode.INT) maxAllowedIntCount else 30

    val validationError: String? = when (mode) {
        NumbersMode.INT -> when {
            minVal == null || maxVal == null -> "Введи коректні цілі числа для меж"
            uniqueOnly && count.toLong() > intSpan -> "У діапазоні $intLow..$intHigh лише $intSpan унікальних чисел"
            else -> null
        }
        NumbersMode.FLOAT -> when {
            fMin == null || fMax == null -> "Введи коректні дійсні межі"
            else -> null
        }
        NumbersMode.GAUSS -> when {
            gMean == null || gStd == null -> "Введи коректні μ та σ"
            gStd < 0.0 -> "Відхилення σ не може бути від'ємним"
            else -> null
        }
        NumbersMode.DATETIME -> when (dtKind) {
            DateTimeKind.DATE -> if (parsedStartDate == null || parsedEndDate == null) "Формат дати: РРРР-ММ-ДД" else null
            DateTimeKind.TIME -> if (parsedStartTime == null || parsedEndTime == null) "Формат часу: ГГ:ХХ" else null
            DateTimeKind.BOTH -> when {
                parsedStartDate == null || parsedEndDate == null -> "Формат дати: РРРР-ММ-ДД"
                parsedStartTime == null || parsedEndTime == null -> "Формат часу: ГГ:ХХ"
                else -> null
            }
        }
    }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(1200)
            copiedBanner = false
        }
    }

    fun toggleSign(current: String): String {
        val trimmed = current.trim()
        return when {
            trimmed.startsWith("-") -> trimmed.removePrefix("-")
            trimmed.isEmpty() -> "-"
            else -> "-$trimmed"
        }
    }

    fun generate() {
        if (isGenerating || validationError != null) return
        copiedBanner = false

        scope.launch {
            isGenerating = true
            haptics.snap()
            statsNote = null

            val actualCount = if (mode == NumbersMode.INT) count else count.coerceIn(1, 30)
            val (finalStrings, detailText) = when (mode) {
                NumbersMode.INT -> {
                    if (!reducedMotion && actualCount == 1) {
                        repeat(4) {
                            displayResults = listOf(trng.nextIntRange(intLow, intHigh).toString())
                            delay(48)
                        }
                    }
                    val raw = if (uniqueOnly) {
                        trng.sampleUnique(intLow, intHigh, actualCount)
                    } else {
                        List(actualCount) { trng.nextIntRange(intLow, intHigh) }
                    }
                    val list = if (sorted) raw.sorted() else raw
                    list.map { it.toString() } to "Діапазон $intLow..$intHigh • кількість $actualCount"
                }
                NumbersMode.FLOAT -> {
                    val lo = minOf(fMin!!, fMax!!)
                    val hi = maxOf(fMin, fMax)
                    val raw = List(actualCount) { trng.nextDoubleRange(lo, hi) }
                    val list = if (sorted) raw.sorted() else raw
                    val fmt = "%.${decimals}f"
                    list.map { formatUk(fmt, it) } to "Дійсні $lo..$hi • $decimals зн."
                }
                NumbersMode.GAUSS -> {
                    val mu = gMean!!
                    val sigma = gStd!!
                    val raw = List(actualCount) { trng.nextGaussian(mu, sigma) }
                    val list = if (sorted) raw.sorted() else raw
                    val fmt = "%.${decimals}f"
                    if (raw.size >= 2) {
                        val avg = raw.average()
                        statsNote = "Середнє вибірки: ${formatUk(fmt, avg)}"
                    }
                    list.map { formatUk(fmt, it) } to "Гаус μ=$mu, σ=$sigma"
                }
                NumbersMode.DATETIME -> {
                    val dLo = parsedStartDate?.toEpochDay() ?: 0L
                    val dHi = parsedEndDate?.toEpochDay() ?: 0L
                    val dayMin = minOf(dLo, dHi)
                    val dayMax = maxOf(dLo, dHi)

                    val tLo = parsedStartTime?.toSecondOfDay()?.toLong() ?: 0L
                    val tHi = parsedEndTime?.toSecondOfDay()?.toLong() ?: 86399L
                    val secMin = minOf(tLo, tHi)
                    val secMax = maxOf(tLo, tHi)

                    val items = when (dtKind) {
                        DateTimeKind.DATE -> {
                            val days = List(actualCount) { trng.nextLongRange(dayMin, dayMax) }
                            val list = if (sorted) days.sorted() else days
                            list.map { LocalDate.ofEpochDay(it).format(dateFmt) }
                        }
                        DateTimeKind.TIME -> {
                            val secs = List(actualCount) { trng.nextLongRange(secMin, secMax) }
                            val list = if (sorted) secs.sorted() else secs
                            list.map { LocalTime.ofSecondOfDay(it).format(timeFmt) }
                        }
                        DateTimeKind.BOTH -> {
                            val pairs = List(actualCount) {
                                trng.nextLongRange(dayMin, dayMax) to trng.nextLongRange(secMin, secMax)
                            }
                            val list = if (sorted) pairs.sortedWith(compareBy({ it.first }, { it.second })) else pairs
                            list.map { (d, s) ->
                                "${LocalDate.ofEpochDay(d).format(dateFmt)} ${LocalTime.ofSecondOfDay(s).format(timeFmt)}"
                            }
                        }
                    }
                    items to when (dtKind) {
                        DateTimeKind.DATE -> "Дати $startDateText..$endDateText"
                        DateTimeKind.TIME -> "Час $startTimeText..$endTimeText"
                        DateTimeKind.BOTH -> "Дата і час"
                    }
                }
            }

            displayResults = finalStrings
            resultSeq++
            haptics.thud()
            if (!reducedMotion) {
                popScale.snapTo(1.1f)
                popScale.animateTo(1f, animationSpec = AleaMotion.PopSpring)
            }

            onRecordHistory(ToolKind.NUMBERS, finalStrings.joinToString(", "), detailText)
            isGenerating = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Числа",
            subtitle = "Цілі, дійсні, розподіл Гауса, дата/час",
            onBack = onBack,
            actions = {
                if (displayResults.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            copyToClipboard(context, "Числа", displayResults.joinToString(", "))
                            copiedBanner = true
                            haptics.tick()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (copiedBanner) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Копіювати",
                            tint = if (copiedBanner) EmeraldPulse else BrassGold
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AleaSegmentedBar(
                options = NumbersMode.entries.map { it.label },
                selectedIndex = NumbersMode.entries.indexOf(mode),
                onSelect = {
                    modeName = NumbersMode.entries[it].name
                    displayResults = emptyList()
                    statsNote = null
                    haptics.tick()
                }
            )

            if (mode == NumbersMode.INT) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileChip("1–10", minText == "1" && maxText == "10" && count == 1, {
                        minText = "1"; maxText = "10"; count = 1; haptics.tick()
                    })
                    TactileChip("1–100", minText == "1" && maxText == "100" && count == 1, {
                        minText = "1"; maxText = "100"; count = 1; haptics.tick()
                    })
                    TactileChip("−50…50", minText == "-50" && maxText == "50" && count == 1, {
                        minText = "-50"; maxText = "50"; count = 1; haptics.tick()
                    })
                    TactileChip("Лото 6 із 45", minText == "1" && maxText == "45" && count == 6 && uniqueOnly, {
                        minText = "1"; maxText = "45"; count = 6; uniqueOnly = true; sorted = true; haptics.tick()
                    })
                }
            } else if (mode == NumbersMode.DATETIME && dtKind != DateTimeKind.TIME) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val today = LocalDate.now()
                    TactileChip("Цей рік", false, {
                        startDateText = "${today.year}-01-01"
                        endDateText = "${today.year}-12-31"
                        haptics.tick()
                    })
                    TactileChip("Наступні 30 дн.", false, {
                        startDateText = today.format(dateFmt)
                        endDateText = today.plusDays(30).format(dateFmt)
                        haptics.tick()
                    })
                    TactileChip("Минулий рік", false, {
                        startDateText = "${today.year - 1}-01-01"
                        endDateText = "${today.year - 1}-12-31"
                        haptics.tick()
                    })
                }
            }

            // Result card
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        displayResults.isEmpty() -> {
                            Text("—", style = MaterialTheme.typography.displayLarge, color = IvoryMuted)
                            Text("Натисни кнопку нижче", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                        }
                        displayResults.size == 1 -> {
                            AnimatedContent(
                                targetState = displayResults.first(),
                                transitionSpec = {
                                    (slideInVertically(tween(150)) { it / 2 } + fadeIn(tween(150)))
                                        .togetherWith(slideOutVertically(tween(90)) { -it / 2 } + fadeOut(tween(90)))
                                },
                                label = "singleNumber"
                            ) { valStr ->
                                Text(
                                    text = valStr,
                                    style = if (valStr.length > 10) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                                    color = if (isGenerating) IvoryMuted else BrassBright,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = popScale.value
                                        scaleY = popScale.value
                                    }
                                )
                            }
                        }
                        else -> {
                            var visibleBalls by remember(resultSeq) { mutableIntStateOf(0) }
                            LaunchedEffect(resultSeq) {
                                if (reducedMotion || displayResults.size > 16) {
                                    visibleBalls = displayResults.size
                                } else {
                                    visibleBalls = 0
                                    for (i in 1..displayResults.size) {
                                        visibleBalls = i
                                        delay(36)
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = popScale.value
                                    scaleY = popScale.value
                                }
                            ) {
                                displayResults.forEachIndexed { idx, txt ->
                                    AnimatedVisibility(
                                        visible = idx < visibleBalls,
                                        enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.65f, animationSpec = AleaMotion.PopSpring)
                                    ) {
                                        Surface(
                                            shape = if (mode == NumbersMode.INT && uniqueOnly && displayResults.size <= 12) CircleShape else RoundedCornerShape(10.dp),
                                            color = TableFeltDeep,
                                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = txt,
                                                    style = MonoReadoutMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                                                    color = BrassBright
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (statsNote != null) {
                        Text(
                            text = statsNote!!,
                            style = MonoReadoutMedium,
                            color = IvoryMuted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    AnimatedVisibility(visible = copiedBanner) {
                        Text(
                            text = "Скопійовано в буфер обміну",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            // Mode-specific controls
            FeltCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (mode) {
                        NumbersMode.INT -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = minText,
                                    onValueChange = { minText = it },
                                    label = { Text("Від") },
                                    isError = minVal == null,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    trailingIcon = { TextButton(onClick = { minText = toggleSign(minText) }) { Text("±", color = BrassGold) } },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = maxText,
                                    onValueChange = { maxText = it },
                                    label = { Text("До") },
                                    isError = maxVal == null,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    trailingIcon = { TextButton(onClick = { maxText = toggleSign(maxText) }) { Text("±", color = BrassGold) } },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AnimatedVisibility(visible = intBoundsValid && minVal!! > maxVal!!) {
                                Text("Візьму діапазон $intLow…$intHigh", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                            }
                        }

                        NumbersMode.FLOAT -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = floatMinText,
                                    onValueChange = { floatMinText = it },
                                    label = { Text("Від") },
                                    isError = fMin == null,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = floatMaxText,
                                    onValueChange = { floatMaxText = it },
                                    label = { Text("До") },
                                    isError = fMax == null,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            DecimalsRow(decimals = decimals, maxDecimals = 6) { decimals = it; haptics.tick() }
                        }

                        NumbersMode.GAUSS -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = meanText,
                                    onValueChange = { meanText = it },
                                    label = { Text("Середнє (μ)") },
                                    isError = gMean == null,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = stdDevText,
                                    onValueChange = { stdDevText = it },
                                    label = { Text("Відхилення (σ)") },
                                    isError = gStd == null || gStd < 0.0,
                                    colors = aleaTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            DecimalsRow(decimals = decimals.coerceAtMost(4), maxDecimals = 4) { decimals = it; haptics.tick() }
                        }

                        NumbersMode.DATETIME -> {
                            AleaSegmentedBar(
                                options = DateTimeKind.entries.map { it.label },
                                selectedIndex = DateTimeKind.entries.indexOf(dtKind),
                                onSelect = { dtKindName = DateTimeKind.entries[it].name; haptics.tick() }
                            )
                            if (dtKind != DateTimeKind.TIME) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = startDateText,
                                        onValueChange = { startDateText = it },
                                        label = { Text("Від (РРРР-ММ-ДД)") },
                                        isError = parsedStartDate == null,
                                        colors = aleaTextFieldColors(),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = endDateText,
                                        onValueChange = { endDateText = it },
                                        label = { Text("До (РРРР-ММ-ДД)") },
                                        isError = parsedEndDate == null,
                                        colors = aleaTextFieldColors(),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (dtKind != DateTimeKind.DATE) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = startTimeText,
                                        onValueChange = { startTimeText = it },
                                        label = { Text("Від (ГГ:ХХ)") },
                                        isError = parsedStartTime == null,
                                        colors = aleaTextFieldColors(),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = endTimeText,
                                        onValueChange = { endTimeText = it },
                                        label = { Text("До (ГГ:ХХ)") },
                                        isError = parsedEndTime == null,
                                        colors = aleaTextFieldColors(),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Quantity control
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Кількість", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (count > 1) { count--; haptics.tick() } },
                                    enabled = count > 1,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Remove, "Менше", tint = if (count > 1) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
                                }
                                Text(
                                    text = count.coerceIn(1, maxAllowedCount).toString(),
                                    style = MonoReadoutMedium,
                                    color = BrassBright,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { if (count < maxAllowedCount) { count++; haptics.tick() } },
                                    enabled = count < maxAllowedCount,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, "Більше", tint = if (count < maxAllowedCount) BrassGold else IvoryMuted.copy(alpha = 0.35f))
                                }
                            }
                        }
                        Slider(
                            value = count.coerceIn(1, maxAllowedCount).toFloat(),
                            onValueChange = { count = it.toInt().coerceIn(1, maxAllowedCount) },
                            valueRange = 1f..maxAllowedCount.toFloat().coerceAtLeast(1f),
                            enabled = maxAllowedCount > 1,
                            colors = SliderDefaults.colors(
                                thumbColor = BrassGold,
                                activeTrackColor = BrassGold,
                                inactiveTrackColor = TableFeltElevated
                            )
                        )
                    }

                    if (mode == NumbersMode.INT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Без повторень", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                            AleaSwitch(
                                checked = uniqueOnly,
                                onCheckedChange = {
                                    uniqueOnly = it
                                    if (it && intBoundsValid && count > maxAllowedIntCount) {
                                        count = intSpan.coerceIn(1L, 50L).toInt()
                                    }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Відсортувати за зростанням", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                        AleaSwitch(checked = sorted, onCheckedChange = { sorted = it })
                    }
                }
            }

            if (validationError != null) {
                Text(validationError, style = MaterialTheme.typography.bodyMedium, color = CrimsonSuit)
            }

            BrassButton(
                text = when (mode) {
                    NumbersMode.DATETIME -> "Згенерувати"
                    else -> if (count == 1) "Згенерувати число" else "Згенерувати ($count)"
                },
                onClick = ::generate,
                enabled = !isGenerating && validationError == null,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DecimalsRow(
    decimals: Int,
    maxDecimals: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Знаків після коми", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (decimals > 1) onChange(decimals - 1) }, enabled = decimals > 1) {
                Icon(Icons.Outlined.Remove, "Менше", tint = if (decimals > 1) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
            }
            Text("$decimals", style = MonoReadoutMedium, color = BrassBright, modifier = Modifier.padding(horizontal = 4.dp))
            IconButton(onClick = { if (decimals < maxDecimals) onChange(decimals + 1) }, enabled = decimals < maxDecimals) {
                Icon(Icons.Outlined.Add, "Більше", tint = if (decimals < maxDecimals) BrassGold else IvoryMuted.copy(alpha = 0.35f))
            }
        }
    }
}
