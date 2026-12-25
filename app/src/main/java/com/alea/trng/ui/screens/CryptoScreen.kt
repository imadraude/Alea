package com.alea.trng.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.alea.trng.core.PassphraseLang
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
    PASSPHRASE("Фраза"),
    PIN("PIN"),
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

    // Password state
    var length by rememberSaveable { mutableIntStateOf(20) }
    var useUpper by rememberSaveable { mutableStateOf(true) }
    var useLower by rememberSaveable { mutableStateOf(true) }
    var useDigits by rememberSaveable { mutableStateOf(true) }
    var useSymbols by rememberSaveable { mutableStateOf(true) }
    var excludeAmbiguous by rememberSaveable { mutableStateOf(false) }
    var groupVisually by rememberSaveable { mutableStateOf(true) }

    // Passphrase (Diceware) state
    var wordCount by rememberSaveable { mutableIntStateOf(6) }
    var phraseLangName by rememberSaveable { mutableStateOf(PassphraseLang.UK.name) }
    val phraseLang = remember(phraseLangName) {
        PassphraseLang.entries.firstOrNull { it.name == phraseLangName } ?: PassphraseLang.UK
    }
    var phraseSeparator by rememberSaveable { mutableStateOf("-") }
    var phraseCapitalize by rememberSaveable { mutableStateOf(false) }
    var phraseAppendDigit by rememberSaveable { mutableStateOf(true) }

    // PIN state
    var pinLength by rememberSaveable { mutableIntStateOf(6) }
    var pinAvoidSeq by rememberSaveable { mutableStateOf(true) }

    // Binary / ID state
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
        CryptoTab.PASSPHRASE -> generators.generatePassphrase(
            wordCount = wordCount,
            lang = phraseLang,
            separator = phraseSeparator,
            capitalize = phraseCapitalize,
            appendDigit = phraseAppendDigit
        )
        CryptoTab.PIN -> generators.generatePin(
            length = pinLength,
            avoidRepeatsAndSeq = pinAvoidSeq
        )
        CryptoTab.HEX -> generators.generateHexKey(hexBits)
        CryptoTab.UUID -> generators.generateUuidV4()
        CryptoTab.BASE64 -> generators.generateBase64Bytes(base64Bytes)
    }

    fun formatForDisplay(raw: String): String {
        if (tab == CryptoTab.PASSWORD && groupVisually && raw.length >= 8) {
            return raw.chunked(4).joinToString("  ")
        }
        if (tab == CryptoTab.PIN && raw.length >= 6) {
            return raw.chunked(if (raw.length == 8 || raw.length == 12) 4 else 3).joinToString(" ")
        }
        return raw
    }

    val entropyBits = remember(
        tab, length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous,
        wordCount, phraseLang, phraseCapitalize, phraseAppendDigit,
        pinLength, pinAvoidSeq, hexBits, base64Bytes
    ) {
        when (tab) {
            CryptoTab.PASSWORD -> generators.calculatePasswordEntropyBits(
                length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous
            )
            CryptoTab.PASSPHRASE -> generators.calculatePassphraseEntropyBits(
                wordCount, phraseLang, phraseCapitalize, phraseAppendDigit
            )
            CryptoTab.PIN -> generators.calculatePinEntropyBits(pinLength, pinAvoidSeq)
            CryptoTab.HEX -> hexBits
            CryptoTab.UUID -> 122
            CryptoTab.BASE64 -> base64Bytes * 8
        }
    }

    fun generateWithMotion(record: Boolean) {
        if (isScrambling) return
        copiedBanner = false
        val target = buildCurrentValue()
        val canScramble = tab != CryptoTab.PASSPHRASE
        if (!record || reducedMotion || !canScramble) {
            generatedValue = target
            displayValue = target
            if (record) haptics.snap()
        } else {
            scope.launch {
                isScrambling = true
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
            // Never persist raw secrets in SharedPreferences history.
            val (label, detail) = when (tab) {
                CryptoTab.PASSWORD -> "Пароль (не збережено)" to "$length симв. • ~$entropyBits біт"
                CryptoTab.PASSPHRASE -> "Фраза Diceware (не збережено)" to "$wordCount слів (${phraseLang.labelUk}) • ~$entropyBits біт"
                CryptoTab.PIN -> "PIN-код (не збережено)" to "$pinLength цифр • ~$entropyBits біт"
                CryptoTab.HEX -> "Hex-ключ (не збережено)" to "$hexBits біт (${hexBits / 8} байт)"
                CryptoTab.UUID -> "UUID v4" to "RFC 4122"
                CryptoTab.BASE64 -> "Base64-ключ (не збережено)" to "$base64Bytes байт"
            }
            onRecordHistory(ToolKind.CRYPTO, label, detail)
        }
    }

    LaunchedEffect(
        tab, length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous,
        wordCount, phraseLang, phraseSeparator, phraseCapitalize, phraseAppendDigit,
        pinLength, pinAvoidSeq, hexBits, base64Bytes
    ) {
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
            subtitle = "Не зберігаються в історії",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(CryptoTab.entries) { item ->
                    TactileChip(
                        text = item.label,
                        selected = tab == item,
                        onClick = {
                            haptics.tick()
                            tabName = item.name
                        }
                    )
                }
            }

            // Output readout card
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeText = when (tab) {
                            CryptoTab.PASSWORD, CryptoTab.PASSPHRASE, CryptoTab.PIN -> "~$entropyBits біт ентропії"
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

                    if (tab == CryptoTab.PASSWORD || tab == CryptoTab.PASSPHRASE || tab == CryptoTab.PIN) {
                        val (targetFrac, label, targetColor) = when {
                            tab == CryptoTab.PIN && entropyBits < 20 -> Triple(0.25f, "Короткий", AmberWarn)
                            tab == CryptoTab.PIN -> Triple(0.55f, "Для PIN норм", BrassGold)
                            entropyBits < 50 -> Triple(0.25f, "Слабкий", CrimsonSuit)
                            entropyBits < 65 -> Triple(0.50f, "Середній", AmberWarn)
                            entropyBits < 100 -> Triple(0.78f, "Надійний", BrassGold)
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
                        val shown = formatForDisplay(displayValue)
                        buildAnnotatedString {
                            for (ch in shown) {
                                val c = when {
                                    tab == CryptoTab.PIN -> BrassBright
                                    tab == CryptoTab.PASSPHRASE -> when {
                                        ch.isDigit() -> BrassBright
                                        ch.isLetter() -> IvoryInk
                                        else -> EmeraldPulse
                                    }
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
                            text = when {
                                copiedBanner -> "Скопійовано (приховано в системі)"
                                tab == CryptoTab.PASSWORD || tab == CryptoTab.PIN -> "Копіюється без пробілів"
                                else -> "Офлайн-генерація з пулу ентропії"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copiedBanner) EmeraldPulse else IvoryMuted
                        )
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
                            CheckRow("Великі літери (A–Z)", useUpper, !(useUpper && activeCharGroups == 1)) { useUpper = it }
                            CheckRow("Малі літери (a–z)", useLower, !(useLower && activeCharGroups == 1)) { useLower = it }
                            CheckRow("Цифри (0–9)", useDigits, !(useDigits && activeCharGroups == 1)) { useDigits = it }
                            CheckRow("Спецсимволи (!@#…)", useSymbols, !(useSymbols && activeCharGroups == 1)) { useSymbols = it }
                            CheckRow("Без схожих (0, O, 1, l, I)", excludeAmbiguous, true) { excludeAmbiguous = it }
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
                                Text("Розділяти по 4 символи", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                AleaSwitch(checked = groupVisually, onCheckedChange = { groupVisually = it })
                            }
                        }
                    }
                }

                CryptoTab.PASSPHRASE -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Словник (512 слів, 9 біт/слово)", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                            AleaSegmentedBar(
                                options = PassphraseLang.entries.map { it.labelUk },
                                selectedIndex = PassphraseLang.entries.indexOf(phraseLang),
                                onSelect = {
                                    phraseLangName = PassphraseLang.entries[it].name
                                    haptics.tick()
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Кількість слів", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (wordCount > 4) { wordCount--; haptics.tick() } },
                                        enabled = wordCount > 4,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Remove, "Менше", tint = if (wordCount > 4) IvoryInk else IvoryMuted.copy(alpha = 0.35f))
                                    }
                                    Text("$wordCount", style = MonoReadoutMedium, color = BrassBright, modifier = Modifier.padding(horizontal = 4.dp))
                                    IconButton(
                                        onClick = { if (wordCount < 10) { wordCount++; haptics.tick() } },
                                        enabled = wordCount < 10,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, "Більше", tint = if (wordCount < 10) BrassGold else IvoryMuted.copy(alpha = 0.35f))
                                    }
                                }
                            }
                            Text("Роздільник", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("-" to "−", " " to "Пробіл", "_" to "_", "." to ".").forEach { (sep, lbl) ->
                                    TactileChip(
                                        text = lbl,
                                        selected = phraseSeparator == sep,
                                        onClick = { phraseSeparator = sep; haptics.tick() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Велика перша літера", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                AleaSwitch(checked = phraseCapitalize, onCheckedChange = { phraseCapitalize = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Додати випадкову цифру", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                AleaSwitch(checked = phraseAppendDigit, onCheckedChange = { phraseAppendDigit = it })
                            }
                        }
                    }
                }

                CryptoTab.PIN -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Довжина PIN-коду", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 6, 8, 12).forEach { n ->
                                    TactileChip(
                                        text = "$n",
                                        selected = pinLength == n,
                                        onClick = { pinLength = n; haptics.tick() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Без повторів і 123/321", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                    Text("Уникає однакових цифр поруч і послідовностей", style = MaterialTheme.typography.labelSmall, color = IvoryMuted)
                                }
                                AleaSwitch(checked = pinAvoidSeq, onCheckedChange = { pinAvoidSeq = it })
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
                                text = "128-бітний ID стандарту UUID v4 (RFC 4122).",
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
