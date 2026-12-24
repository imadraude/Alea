package com.alea.trng.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.alea.trng.core.CryptoGenerators
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.components.copyToClipboard
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutLarge
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class CryptoTab(val label: String) {
    PASSWORD("Пароль"),
    HEX("Hex"),
    UUID("UUID"),
    BASE64("Base64")
}

@Composable
fun CryptoScreen(
    trng: TrngEngine,
    haptics: HapticsHelper,
    onRecordHistory: (ToolKind, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val generators = remember(trng) { CryptoGenerators(trng) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var tabName by rememberSaveable { mutableStateOf(CryptoTab.PASSWORD.name) }
    val tab = remember(tabName) { CryptoTab.entries.firstOrNull { it.name == tabName } ?: CryptoTab.PASSWORD }

    var length by rememberSaveable { mutableIntStateOf(20) }
    var useUpper by rememberSaveable { mutableStateOf(true) }
    var useLower by rememberSaveable { mutableStateOf(true) }
    var useDigits by rememberSaveable { mutableStateOf(true) }
    var useSymbols by rememberSaveable { mutableStateOf(true) }
    var excludeAmbiguous by rememberSaveable { mutableStateOf(false) }
    var groupVisually by rememberSaveable { mutableStateOf(true) }

    var hexBits by rememberSaveable { mutableIntStateOf(256) }
    var base64Bytes by rememberSaveable { mutableIntStateOf(32) }
    var generatedValue by remember { mutableStateOf("") }
    var displayValue by remember { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }
    var isScrambling by remember { mutableStateOf(false) }

    val activeCharGroups = listOf(useUpper, useLower, useDigits, useSymbols).count { it }

    fun buildCurrentValue(): String = when (tab) {
        CryptoTab.PASSWORD -> generators.generatePassword(
            length = length,
            useUpper = useUpper,
            useLower = useLower,
            useDigits = useDigits,
            useSymbols = useSymbols,
            excludeAmbiguous = excludeAmbiguous
        )
        CryptoTab.HEX -> generators.generateHexKey(hexBits)
        CryptoTab.UUID -> generators.generateUuidV4()
        CryptoTab.BASE64 -> generators.generateBase64Bytes(base64Bytes)
    }

    fun formatPasswordForDisplay(raw: String): String {
        if (!groupVisually || tab != CryptoTab.PASSWORD || raw.length < 8) return raw
        return raw.chunked(4).joinToString("  ")
    }

    fun generateWithMotion(record: Boolean) {
        if (isScrambling) return
        copiedBanner = false
        val target = buildCurrentValue()
        if (!record || reducedMotion) {
            generatedValue = target
            displayValue = target
            if (record) haptics.snap()
        } else {
            scope.launch {
                isScrambling = true
                // Subtle left-to-right scramble decode
                val steps = 5
                for (s in 1..steps) {
                    val lockedCount = (target.length * s) / steps
                    val scrambled = buildString(target.length) {
                        append(target.substring(0, lockedCount))
                        if (lockedCount < target.length) {
                            val noise = buildCurrentValue()
                            for (i in lockedCount until target.length) {
                                append(noise[i % noise.length])
                            }
                        }
                    }
                    displayValue = scrambled
                    delay(38)
                }
                generatedValue = target
                displayValue = target
                isScrambling = false
                haptics.snap()
            }
        }

        if (record) {
            // Never persist raw passwords, hex keys, or base64 secrets in SharedPreferences history.
            val (label, detail) = when (tab) {
                CryptoTab.PASSWORD -> {
                    val bits = generators.calculatePasswordEntropyBits(
                        length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous
                    )
                    "Пароль згенеровано (не збережено)" to "$length симв. • ~$bits біт ентропії"
                }
                CryptoTab.HEX -> "Hex-ключ згенеровано (не збережено)" to "$hexBits біт (${hexBits / 8} байт)"
                CryptoTab.UUID -> "UUID v4 згенеровано" to "RFC 4122"
                CryptoTab.BASE64 -> "Base64-ключ згенеровано (не збережено)" to "$base64Bytes байт"
            }
            onRecordHistory(ToolKind.CRYPTO, label, detail)
        }
    }

    LaunchedEffect(tab, length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous, hexBits, base64Bytes) {
        generateWithMotion(record = false)
    }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(1400)
            copiedBanner = false
        }
    }

    fun copyNow() {
        if (generatedValue.isEmpty()) return
        copyToClipboard(
            context = context,
            label = tab.label,
            text = generatedValue,
            sensitive = tab != CryptoTab.UUID
        )
        copiedBanner = true
        haptics.tick()
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Паролі і ключі",
            subtitle = "Секрети не зберігаються в історії",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AleaSegmentedBar(
                options = CryptoTab.entries.map { it.label },
                selectedIndex = CryptoTab.entries.indexOf(tab),
                onSelect = { idx ->
                    haptics.tick()
                    tabName = CryptoTab.entries[idx].name
                }
            )

            // Output readout card — selectable text + dedicated copy button
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val passwordBits = if (tab == CryptoTab.PASSWORD) {
                        generators.calculatePasswordEntropyBits(
                            length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous
                        )
                    } else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeText = when (tab) {
                            CryptoTab.PASSWORD -> "~$passwordBits біт ентропії"
                            CryptoTab.HEX -> "$hexBits біт (${hexBits / 8} байт)"
                            CryptoTab.UUID -> "RFC 4122 версія 4"
                            CryptoTab.BASE64 -> "${base64Bytes * 8} біт ($base64Bytes байт)"
                        }
                        Text(
                            text = badgeText,
                            style = MonoReadoutMedium,
                            color = EmeraldPulse
                        )
                        IconButton(
                            onClick = ::copyNow,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedBanner) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                contentDescription = "Скопіювати",
                                tint = if (copiedBanner) EmeraldPulse else BrassGold
                            )
                        }
                    }

                    if (tab == CryptoTab.PASSWORD) {
                        val (targetFrac, label, targetColor) = when {
                            passwordBits < 50 -> Triple(0.25f, "Слабкий", CrimsonSuit)
                            passwordBits < 80 -> Triple(0.50f, "Середній", AmberWarn)
                            passwordBits < 120 -> Triple(0.75f, "Надійний", BrassGold)
                            else -> Triple(1.0f, "Криптостійкий", EmeraldPulse)
                        }
                        val fillFrac by animateFloatAsState(
                            targetValue = targetFrac,
                            animationSpec = tween(260),
                            label = "strengthFill"
                        )
                        val barColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = tween(260),
                            label = "strengthColor"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(TableFeltDeep)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fillFrac)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(barColor)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = barColor
                            )
                        }
                    }

                    val coloredText = remember(displayValue, tab, groupVisually) {
                        val shown = formatPasswordForDisplay(displayValue)
                        buildAnnotatedString {
                            for (ch in shown) {
                                val c = when {
                                    tab != CryptoTab.PASSWORD -> BrassBright
                                    ch.isDigit() -> BrassBright
                                    ch.isLetter() || ch == ' ' -> IvoryInk
                                    else -> EmeraldPulse
                                }
                                withStyle(SpanStyle(color = c)) {
                                    append(ch)
                                }
                            }
                        }
                    }

                    SelectionContainer {
                        Text(
                            text = coloredText,
                            style = MonoReadoutLarge.copy(
                                color = if (isScrambling) IvoryMuted else BrassBright
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = IvoryMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (copiedBanner) "Скопійовано як чутливі дані" else "Копіюється без пробілів",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (copiedBanner) EmeraldPulse else IvoryMuted
                            )
                        }
                    }
                }
            }

            when (tab) {
                CryptoTab.PASSWORD -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Довжина пароля", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (length > 8) { length--; haptics.tick() } },
                                        enabled = length > 8,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Remove, "Коротший", tint = if (length > 8) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
                                    }
                                    Text(
                                        text = "$length",
                                        style = MonoReadoutMedium,
                                        color = BrassBright,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { if (length < 64) { length++; haptics.tick() } },
                                        enabled = length < 64,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, "Довший", tint = if (length < 64) BrassGold else IvoryMuted.copy(alpha = 0.35f))
                                    }
                                }
                            }
                            Slider(
                                value = length.toFloat(),
                                onValueChange = { length = it.toInt().coerceIn(8, 64) },
                                valueRange = 8f..64f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BrassGold,
                                    activeTrackColor = BrassGold,
                                    inactiveTrackColor = TableFeltElevated
                                )
                            )
                            CheckRow(
                                label = "Великі літери (A–Z)",
                                checked = useUpper,
                                enabled = !(useUpper && activeCharGroups == 1)
                            ) { useUpper = it }
                            CheckRow(
                                label = "Малі літери (a–z)",
                                checked = useLower,
                                enabled = !(useLower && activeCharGroups == 1)
                            ) { useLower = it }
                            CheckRow(
                                label = "Цифри (0–9)",
                                checked = useDigits,
                                enabled = !(useDigits && activeCharGroups == 1)
                            ) { useDigits = it }
                            CheckRow(
                                label = "Спецсимволи (!@#…)",
                                checked = useSymbols,
                                enabled = !(useSymbols && activeCharGroups == 1)
                            ) { useSymbols = it }
                            CheckRow(
                                label = "Без схожих (0, O, 1, l, I)",
                                checked = excludeAmbiguous,
                                enabled = true
                            ) { excludeAmbiguous = it }

                            if (activeCharGroups == 1) {
                                Text(
                                    text = "Щонайменше одна група символів має лишатися активною",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryMuted
                                )
                            }

                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Візуальне групування по 4",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = IvoryInk
                                )
                                AleaSwitch(
                                    checked = groupVisually,
                                    onCheckedChange = { groupVisually = it }
                                )
                            }
                        }
                    }
                }

                CryptoTab.HEX -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Розмір ключа", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(128, 256, 512).forEach { b ->
                                    TactileChip(
                                        text = "$b біт",
                                        selected = hexBits == b,
                                        onClick = { hexBits = b; haptics.tick() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                CryptoTab.UUID -> {
                    FeltCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "128-бітний випадковий ідентифікатор зі встановленими бітами версії 4 і варіанта RFC 4122.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted
                            )
                        }
                    }
                }

                CryptoTab.BASE64 -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Розмір сирого ключа", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(16, 32, 64).forEach { b ->
                                    TactileChip(
                                        text = "$b байт",
                                        selected = base64Bytes == b,
                                        onClick = { base64Bytes = b; haptics.tick() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrassButton(
                    text = "Згенерувати новий",
                    onClick = { generateWithMotion(record = true) },
                    enabled = !isScrambling,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) IvoryInk else IvoryMuted
        )
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = BrassGold,
                checkmarkColor = TableFeltDeep,
                uncheckedColor = TableFeltBorder,
                disabledCheckedColor = BrassGold.copy(alpha = 0.5f)
            )
        )
    }
}
