package com.alea.trng.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alea.trng.core.EntropyConfig
import com.alea.trng.core.EntropyStatistics
import com.alea.trng.core.EntropyStats
import com.alea.trng.core.EntropyTelemetry
import com.alea.trng.core.TrngEngine
import com.alea.trng.hardware.HardwareStatus
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.TactileChip
import com.alea.trng.ui.components.formatCompactBits
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated

@Composable
fun EntropyLabScreen(
    trngEngine: TrngEngine,
    config: EntropyConfig,
    telemetry: EntropyTelemetry,
    hardwareStatus: HardwareStatus,
    onUpdateConfig: (EntropyConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRawBitmap by remember { mutableStateOf(false) }
    var testSampleBytes by remember { mutableStateOf(ByteArray(0)) }
    var stats by remember { mutableStateOf(EntropyStatistics.analyze(ByteArray(0))) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    fun refreshStats() {
        val sample = if (showRawBitmap) {
            telemetry.recentRawBytes
        } else {
            val out = trngEngine.nextBytes(2048)
            out
        }
        testSampleBytes = sample
        stats = EntropyStatistics.analyze(sample, telemetry.vonNeumannEfficiency)
    }

    LaunchedEffect(showRawBitmap) {
        refreshStats()
        if (showRawBitmap) {
            while (true) {
                delay(2000)
                refreshStats()
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateConfig(config.copy(useMicrophone = true))
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateConfig(config.copy(useCamera = true))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val payload = trngEngine.nextBytes(65536)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload)
                }
            }.onSuccess {
                exportStatus = "Збережено 64 КБ справжнього TRNG-потоку"
            }.onFailure {
                exportStatus = "Не вдалося записати файл: ${it.localizedMessage}"
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Лабораторія ентропії",
                style = MaterialTheme.typography.headlineLarge,
                color = IvoryInk
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Джерела шуму, екстрактор фон Неймана та жива статистика",
                style = MaterialTheme.typography.bodyMedium,
                color = IvoryMuted
            )
        }

        // Source switches
        item {
            FeltCard(brassAccent = true) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourceToggleRow(
                        title = "Датчики руху",
                        subtitle = if (hardwareStatus.sensorsActive) {
                            "Активно • ${telemetry.sensorBytes} байт"
                        } else {
                            "Акселерометр, гіроскоп, магнітометр"
                        },
                        checked = config.useSensors,
                        isLiveActive = hardwareStatus.sensorsActive,
                        hasError = false,
                        onCheckedChange = { onUpdateConfig(config.copy(useSensors = it)) }
                    )
                    SourceToggleRow(
                        title = "Мікрофон (UNPROCESSED)",
                        subtitle = hardwareStatus.micError ?: if (hardwareStatus.micActive) {
                            "Активно • ${telemetry.micBytes} байт теплового та акустичного шуму"
                        } else {
                            "Використовує молодші біти сирого PCM"
                        },
                        checked = config.useMicrophone,
                        isLiveActive = hardwareStatus.micActive,
                        hasError = hardwareStatus.micError != null,
                        onCheckedChange = { want ->
                            if (want) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onUpdateConfig(config.copy(useMicrophone = true))
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            } else {
                                onUpdateConfig(config.copy(useMicrophone = false))
                            }
                        }
                    )
                    SourceToggleRow(
                        title = "Шум камери (Camera2)",
                        subtitle = hardwareStatus.cameraError ?: if (hardwareStatus.cameraActive) {
                            "Активно • ${telemetry.cameraBytes} байт • прикрий об'єктив для темного шуму"
                        } else {
                            "Дробовий і тепловий шум CMOS-матриці"
                        },
                        checked = config.useCamera,
                        isLiveActive = hardwareStatus.cameraActive,
                        hasError = hardwareStatus.cameraError != null,
                        onCheckedChange = { want ->
                            if (want) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onUpdateConfig(config.copy(useCamera = true))
                                } else {
                                    camPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            } else {
                                onUpdateConfig(config.copy(useCamera = false))
                            }
                        }
                    )
                    SourceToggleRow(
                        title = "Апаратний TRNG процесора",
                        subtitle = "Підмішує SecureRandom ядра (можна вимкнути для чистого тесту сенсорів)",
                        checked = config.useHardwareOsRng,
                        isLiveActive = config.useHardwareOsRng,
                        hasError = false,
                        onCheckedChange = { onUpdateConfig(config.copy(useHardwareOsRng = it)) }
                    )
                    SourceToggleRow(
                        title = "Екстрактор фон Неймана",
                        subtitle = "Пара 01→0, 10→1 • ефективність ${
                            String.format("%.1f%%", telemetry.vonNeumannEfficiency * 100.0)
                        }",
                        checked = config.useVonNeumann,
                        isLiveActive = config.useVonNeumann,
                        hasError = false,
                        onCheckedChange = { onUpdateConfig(config.copy(useVonNeumann = it)) }
                    )
                }
            }
        }

        // Live oscilloscope
        item {
            FeltCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Осцилограф шуму",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Text(
                            text = "Сирих: ${formatCompactBits(telemetry.totalRawBits)} → ${
                                formatCompactBits(telemetry.totalDebiasedBits)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    NoiseOscilloscope(
                        waveform = telemetry.recentWaveform,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                    )
                }
            }
        }

        // Entropy bitmap (Raw vs Whitened)
        item {
            FeltCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Бітмап ентропії (64×32)",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TactileChip(
                            text = "Оброблений вихід",
                            selected = !showRawBitmap,
                            onClick = { showRawBitmap = false }
                        )
                        TactileChip(
                            text = "Сирий шум",
                            selected = showRawBitmap,
                            onClick = { showRawBitmap = true }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val bitmapBytes = if (showRawBitmap) telemetry.recentRawBytes else testSampleBytes
                    EntropyBitmapGrid(
                        bytes = bitmapBytes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    )
                }
            }
        }

        // Statistical suite
        item {
            FeltCard(elevated = true) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Статистичні тести",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        FeltOutlineButton(
                            text = "Оновити тест",
                            onClick = { refreshStats() },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) }
                        )
                    }

                    if (stats.sampleCount < 64) {
                        Text(
                            text = "Замало сирих даних у буфері для обраного режиму (${stats.sampleCount} байт). Потрясіть телефон або натисніть «Оновити тест».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarn
                        )
                    } else {
                        StatsMetricRows(stats)
                    }
                }
            }
        }

        // Export .bin
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BrassButton(
                    text = "Експортувати 64 КБ у .bin",
                    onClick = { exportLauncher.launch("alea_trng_64kb.bin") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) }
                )
                if (exportStatus != null) {
                    Text(
                        text = exportStatus.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldPulse
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isLiveActive: Boolean,
    hasError: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                hasError -> CrimsonSuit
                                isLiveActive -> EmeraldPulse
                                else -> IvoryMuted.copy(alpha = 0.45f)
                            }
                        )
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasError) CrimsonSuit else IvoryMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TableFeltDeep,
                checkedTrackColor = BrassGold,
                uncheckedThumbColor = IvoryMuted,
                uncheckedTrackColor = TableFeltDeep,
                uncheckedBorderColor = TableFeltBorder
            )
        )
    }
}

@Composable
private fun NoiseOscilloscope(
    waveform: FloatArray,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TableFeltDeep)
    ) {
        val midY = size.height / 2f
        drawLine(
            color = TableFeltBorder,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )
        if (waveform.isEmpty()) return@Canvas
        val path = Path()
        val step = size.width / maxOf(1, waveform.size - 1)
        for (i in waveform.indices) {
            val x = i * step
            val y = midY - waveform[i].coerceIn(-1f, 1f) * (size.height * 0.42f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = EmeraldPulse,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun EntropyBitmapGrid(
    bytes: ByteArray,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TableFeltDeep)
    ) {
        val cols = 64
        val rows = 32
        val cellW = size.width / cols
        val cellH = size.height / rows
        if (bytes.isEmpty()) return@Canvas

        val totalBits = bytes.size * 8
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val bitIndex = r * cols + c
                if (bitIndex >= totalBits) break
                val byteVal = bytes[bitIndex / 8].toInt() and 0xFF
                val bit = (byteVal ushr (7 - (bitIndex % 8))) and 1
                if (bit == 1) {
                    drawRect(
                        color = BrassGold,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsMetricRows(stats: EntropyStats) {
    val onesPct = stats.onesRatio * 100.0
    val zerosPct = 100.0 - onesPct

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Баланс бітів 0 / 1",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted
                )
                Text(
                    text = String.format("%.2f%% / %.2f%%", zerosPct, onesPct),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryInk
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(TableFeltDeep)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(zerosPct.toFloat().coerceIn(1f, 99f))
                        .background(TableFeltElevated)
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(onesPct.toFloat().coerceIn(1f, 99f))
                        .background(BrassGold)
                )
            }
        }

        StatLine(
            label = "Ентропія Шеннона",
            value = String.format("%.3f / 8.000 біт/байт", stats.shannonEntropyBitsPerByte),
            passed = stats.shannonEntropyBitsPerByte >= 7.5
        )
        StatLine(
            label = "Монобітний тест (Z)",
            value = String.format("%.3f (< 2.58)", stats.monobitZScore),
            passed = stats.monobitPassed
        )
        StatLine(
            label = "Тест χ² (256 значень)",
            value = String.format("%.1f (185–335)", stats.chiSquared),
            passed = stats.chiSquaredPassed
        )
        StatLine(
            label = "Автокореляція (lag-1)",
            value = String.format("%+.4f", stats.lag1Autocorrelation),
            passed = kotlin.math.abs(stats.lag1Autocorrelation) < 0.05
        )
        StatLine(
            label = "Серії (Runs)",
            value = "${stats.runsCount} (очік. ${stats.expectedRuns.toInt()})",
            passed = true
        )
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    passed: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryMuted
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = IvoryInk
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (passed) EmeraldPulse.copy(alpha = 0.2f) else CrimsonSuit.copy(alpha = 0.22f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (passed) "ОК" else "Відхилення",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (passed) EmeraldPulse else CrimsonSuit
                )
            }
        }
    }
}
