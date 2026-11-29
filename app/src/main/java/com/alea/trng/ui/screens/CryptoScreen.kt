package com.alea.trng.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.alea.trng.core.CryptoGenerators
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.data.ToolKind
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.ToolTopBar
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated

private enum class CryptoTab(val label: String) {
    PASSWORD("Пароль"),
    HEX("Hex"),
    UUID("UUID v4"),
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
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var tab by remember { mutableStateOf(CryptoTab.PASSWORD) }
    var length by remember { mutableIntStateOf(20) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var excludeAmbiguous by remember { mutableStateOf(false) }

    var hexBits by remember { mutableIntStateOf(256) }
    var base64Bytes by remember { mutableIntStateOf(32) }
    var generatedValue by remember { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }

    fun generate(record: Boolean) {
        copiedBanner = false
        val value = when (tab) {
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
        generatedValue = value
        if (record) {
            haptics.snap()
            val detail = when (tab) {
                CryptoTab.PASSWORD -> "Пароль • $length симв."
                CryptoTab.HEX -> "Hex-ключ • $hexBits біт"
                CryptoTab.UUID -> "UUID v4"
                CryptoTab.BASE64 -> "Base64 • $base64Bytes байт"
            }
            val masked = if (tab == CryptoTab.PASSWORD) {
                value.take(3) + "•••" + value.takeLast(2)
            } else value
            onRecordHistory(ToolKind.CRYPTO, masked, detail)
        }
    }

    LaunchedEffect(tab) {
        generate(record = false)
    }

    Column(modifier = modifier.fillMaxSize()) {
        ToolTopBar(
            title = "Паролі і ключі",
            subtitle = "Локальний пул SHA-256 + фізичний шум",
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
                CryptoTab.entries.forEach { t ->
                    TactileChip(
                        text = t.label,
                        selected = tab == t,
                        onClick = { tab = t },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Output readout card
            FeltCard(brassAccent = true, elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeText = when (tab) {
                            CryptoTab.PASSWORD -> {
                                val bits = generators.calculatePasswordEntropyBits(
                                    length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous
                                )
                                "~$bits біт ентропії"
                            }
                            CryptoTab.HEX -> "$hexBits біт (${hexBits / 8} байт)"
                            CryptoTab.UUID -> "RFC 4122 версія 4"
                            CryptoTab.BASE64 -> "${base64Bytes * 8} біт ($base64Bytes байт)"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPulse
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(generatedValue))
                                copiedBanner = true
                                haptics.tick()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Скопіювати",
                                tint = BrassGold
                            )
                        }
                    }

                    Text(
                        text = generatedValue,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                            lineHeight = MaterialTheme.typography.titleMedium.lineHeight
                        ),
                        color = BrassBright
                    )

                    if (copiedBanner) {
                        Text(
                            text = "Скопійовано в буфер обміну",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                }
            }

            // Options per tab
            when (tab) {
                CryptoTab.PASSWORD -> {
                    FeltCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Довжина пароля", style = MaterialTheme.typography.bodyLarge, color = IvoryInk)
                                Text("$length", style = MaterialTheme.typography.titleMedium, color = BrassGold)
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
                            CheckRow("Великі літери (A–Z)", useUpper) { useUpper = it }
                            CheckRow("Малі літери (a–z)", useLower) { useLower = it }
                            CheckRow("Цифри (0–9)", useDigits) { useDigits = it }
                            CheckRow("Спецсимволи (!@#…)", useSymbols) { useSymbols = it }
                            CheckRow("Без схожих (0, O, 1, l, I)", excludeAmbiguous) { excludeAmbiguous = it }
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
                                        onClick = { hexBits = b; generate(false) },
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
                                        onClick = { base64Bytes = b; generate(false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BrassButton(
                text = "Згенерувати заново",
                onClick = { generate(record = true) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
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
            color = IvoryInk
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = BrassGold,
                checkmarkColor = TableFeltDeep,
                uncheckedColor = TableFeltBorder
            )
        )
    }
}
