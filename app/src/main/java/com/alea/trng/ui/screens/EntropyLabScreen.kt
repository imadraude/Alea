package com.alea.trng.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alea.trng.core.EntropyConfig
import com.alea.trng.core.EntropySource
import com.alea.trng.core.EntropyStatistics
import com.alea.trng.core.EntropyStats
import com.alea.trng.core.EntropyTelemetry
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.HapticsHelper
import com.alea.trng.hardware.HardwareStatus
import com.alea.trng.hardware.SourceRunState
import com.alea.trng.ui.components.AleaSegmentedBar
import com.alea.trng.ui.components.AleaSwitch
import com.alea.trng.ui.components.BrassButton
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.FeltOutlineButton
import com.alea.trng.ui.components.formatCompactBits
import com.alea.trng.ui.components.formatUk
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.CrimsonSuit
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutMedium
import com.alea.trng.ui.theme.MonoReadoutSmall
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun EntropyLabScreen(
    trngEngine: TrngEngine,
    config: EntropyConfig,
    telemetryFlow: StateFlow<EntropyTelemetry>,
    hardwareStatus: HardwareStatus,
    haptics: HapticsHelper,
    onUpdateConfig: (EntropyConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showRawBitmap by rememberSaveable { mutableStateOf(false) }
    var testSampleBytes by remember { mutableStateOf(ByteArray(0)) }
    var stats by remember { mutableStateOf(EntropyStatistics.analyze(ByteArray(0))) }
    var exportSuccess by remember { mutableStateOf<String?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var permissionDeniedHint by remember { mutableStateOf<String?>(null) }
    var showStatsHelp by rememberSaveable { mutableStateOf(false) }

    fun refreshStats() {
        val sample = if (showRawBitmap) {
            trngEngine.snapshotRawBytes()
        } else {
            trngEngine.nextBytes(2048)
        }
        testSampleBytes = sample
        stats = EntropyStatistics.analyze(sample, trngEngine.vonNeumann.efficiency)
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

    fun openAppSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            context.startActivity(intent)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedHint = null
            onUpdateConfig(config.copy(useMicrophone = true))
        } else {
            permissionDeniedHint = "Доступ до мікрофона відхилено. Надай дозвіл у налаштуваннях застосунку."
            haptics.error()
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedHint = null
            onUpdateConfig(config.copy(useCamera = true))
        } else {
            permissionDeniedHint = "Доступ до камери відхилено. Надай дозвіл у налаштуваннях застосунку."
            haptics.error()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            exportSuccess = null
            exportError = null
            isExporting = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = trngEngine.nextBytes(65536)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload)
                        } ?: error("Не вдалося відкрити потік запису")
                    }
                }
                isExporting = false
                result.onSuccess {
                    exportSuccess = "Збережено 64 КБ випадкових байтів"
                    haptics.snap()
                }.onFailure {
                    exportError = "Не вийшло записати файл: ${it.localizedMessage ?: "невідома помилка"}"
                    haptics.error()
                }
            }
        }
    }

    val allSourcesOff = !config.useSensors && !config.useMicrophone && !config.useCamera && !config.useHardwareOsRng

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Ентропія",
                style = MaterialTheme.typography.headlineLarge,
                color = IvoryInk
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Джерела шуму й тести випадковості",
                style = MaterialTheme.typography.bodyMedium,
                color = IvoryMuted
            )
        }

        // Source switches — only counters observe telemetryFlow so toggles stay snappy
        item {
            FeltCard(brassAccent = true) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiveSourceToggleRow(
                        title = "Датчики руху",
                        telemetryFlow = telemetryFlow,
                        activeText = { t -> "Активно • ${t.sensorBytes} байт" },
                        idleText = "Акселерометр, гіроскоп, магнітометр",
                        checked = config.useSensors,
                        runState = if (hardwareStatus.sensorsActive) SourceRunState.ACTIVE else SourceRunState.IDLE,
                        onCheckedChange = { onUpdateConfig(config.copy(useSensors = it)) }
                    )
                    LiveSourceToggleRow(
                        title = "Мікрофон (UNPROCESSED)",
                        telemetryFlow = telemetryFlow,
                        activeText = { t -> "Активно • ${t.micBytes} байт" },
                        idleText = hardwareStatus.micError ?: when (hardwareStatus.micState) {
                            SourceRunState.STARTING -> "Запускаю…"
                            SourceRunState.ERROR -> "Помилка мікрофона"
                            else -> "Молодші біти сирого PCM"
                        },
                        checked = config.useMicrophone,
                        runState = hardwareStatus.micState,
                        onCheckedChange = { want ->
                            if (want) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    permissionDeniedHint = null
                                    onUpdateConfig(config.copy(useMicrophone = true))
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            } else {
                                onUpdateConfig(config.copy(useMicrophone = false))
                            }
                        }
                    )
                    LiveSourceToggleRow(
                        title = "Камера (Camera2)",
                        telemetryFlow = telemetryFlow,
                        activeText = { t -> "Активно • ${t.cameraBytes} байт • прикрий об’єктив" },
                        idleText = hardwareStatus.cameraError ?: when (hardwareStatus.cameraState) {
                            SourceRunState.STARTING -> "Відкриваю камеру…"
                            SourceRunState.ERROR -> "Помилка камери"
                            else -> "Шум CMOS-матриці"
                        },
                        checked = config.useCamera,
                        runState = hardwareStatus.cameraState,
                        onCheckedChange = { want ->
                            if (want) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    permissionDeniedHint = null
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
                        title = "TRNG процесора",
                        subtitle = "SecureRandom ядра (вимкни для чистого тесту датчиків)",
                        checked = config.useHardwareOsRng,
                        runState = if (config.useHardwareOsRng) SourceRunState.ACTIVE else SourceRunState.IDLE,
                        onCheckedChange = { onUpdateConfig(config.copy(useHardwareOsRng = it)) }
                    )
                    LiveSourceToggleRow(
                        title = "Екстрактор фон Неймана",
                        telemetryFlow = telemetryFlow,
                        activeText = { t ->
                            "01→0, 10→1 • ефективність ${formatUk("%.1f%%", t.vonNeumannEfficiency * 100.0)}"
                        },
                        idleText = "Прибирає перекіс 0/1",
                        checked = config.useVonNeumann,
                        runState = if (config.useVonNeumann) SourceRunState.ACTIVE else SourceRunState.IDLE,
                        onCheckedChange = { onUpdateConfig(config.copy(useVonNeumann = it)) }
                    )

                    AnimatedVisibility(visible = allSourcesOff) {
                        Text(
                            text = "Усі джерела вимкнено. Лишився тільки внутрішній стан SHA-256 — краще увімкни хоча б одне.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarn
                        )
                    }

                    AnimatedVisibility(visible = permissionDeniedHint != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = permissionDeniedHint.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonSuit,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = ::openAppSettings) {
                                Text("Налаштування", color = BrassBright)
                            }
                        }
                    }
                }
            }
        }

        // Interactive entropy touch collector
        item {
            EntropyTouchPad(
                onFeedBytes = { raw, wave ->
                    trngEngine.feedPhysicalEntropy(
                        source = EntropySource.SENSORS,
                        rawBytes = raw,
                        waveformSamples = wave
                    )
                },
                onPulse = { haptics.tick() }
            )
        }

        // Live oscilloscope isolated in its own composable
        item {
            LiveOscilloscopeCard(telemetryFlow = telemetryFlow)
        }

        // Entropy bitmap (Raw vs Whitened) — exact 2:1 aspect ratio, updated only on demand / every 2s
        item {
            FeltCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Бітмап 64×32",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                    Spacer(Modifier.height(8.dp))
                    AleaSegmentedBar(
                        options = listOf("Оброблений вихід", "Сирий шум"),
                        selectedIndex = if (showRawBitmap) 1 else 0,
                        onSelect = { showRawBitmap = (it == 1) }
                    )
                    Spacer(Modifier.height(10.dp))
                    EntropyBitmapGrid(
                        bytes = testSampleBytes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Статистичні тести",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryInk
                            )
                            IconButton(
                                onClick = { showStatsHelp = !showStatsHelp },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = "Пояснення тестів",
                                    tint = if (showStatsHelp) BrassBright else IvoryMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        FeltOutlineButton(
                            text = "Оновити",
                            onClick = {
                                haptics.tick()
                                refreshStats()
                            },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) }
                        )
                    }

                    AnimatedVisibility(visible = showStatsHelp) {
                        Text(
                            text = "Шеннон — щільність інформації (максимум 8,00 біт/байт). " +
                                "Монобіт (Z) — баланс 0 і 1 (норма < 2,58 при 99% довіри). " +
                                "χ² — рівномірність усіх 256 байтів (потрібно ≥ 256 байт). " +
                                "Автокореляція — відсутність залежності між сусідніми бітами. " +
                                "Серії (Runs) — перевіряє, чи чергуються 0 та 1 не надто часто й не надто рідко.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted
                        )
                    }

                    if (stats.sampleCount < 64) {
                        Text(
                            text = "Поки лише ${stats.sampleCount} байт. Потряси телефон, поводь пальцем вище або натисни «Оновити».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarn
                        )
                    } else {
                        StatsMetricRows(stats)
                    }
                }
            }
        }

        // Export .bin on IO dispatcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BrassButton(
                    text = if (isExporting) "Генерація 64 КБ…" else "Експортувати 64 КБ у .bin",
                    onClick = { exportLauncher.launch("alea_trng_64kb.bin") },
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TableFeltDeep
                            )
                        } else {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                        }
                    }
                )
                if (exportSuccess != null) {
                    Text(
                        text = exportSuccess.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldPulse
                    )
                }
                if (exportError != null) {
                    Text(
                        text = exportError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonSuit
                    )
                }
            }
        }
    }
}

@Composable
private fun EntropyTouchPad(
    onFeedBytes: (ByteArray, FloatArray) -> Unit,
    onPulse: () -> Unit
) {
    val trail = remember { mutableStateListOf<Offset>() }
    var strokesCollected by remember { mutableIntStateOf(0) }

    FeltCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Сплеск ентропії дотиком",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryInk
                    )
                }
                if (strokesCollected > 0) {
                    Text(
                        text = "+$strokesCollected порцій",
                        style = MonoReadoutSmall,
                        color = EmeraldPulse
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TableFeltDeep)
                    .pointerInput(Unit) {
                        var lastFeedNs = 0L
                        detectDragGestures(
                            onDragStart = { start ->
                                trail.clear()
                                trail.add(start)
                                onPulse()
                            },
                            onDrag = { change, _ ->
                                val pos = change.position
                                trail.add(pos)
                                if (trail.size > 26) trail.removeAt(0)
                                val nowNs = System.nanoTime()
                                if (nowNs - lastFeedNs >= 18_000_000L) {
                                    lastFeedNs = nowNs
                                    val xi = pos.x.toBits()
                                    val yi = pos.y.toBits()
                                    val bytes = byteArrayOf(
                                        (xi and 0xFF).toByte(),
                                        ((xi ushr 8) and 0xFF).toByte(),
                                        (yi and 0xFF).toByte(),
                                        ((yi ushr 8) and 0xFF).toByte(),
                                        (nowNs and 0xFFL).toByte(),
                                        ((nowNs ushr 8) and 0xFFL).toByte()
                                    )
                                    val nx = ((pos.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                                    val ny = ((pos.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                                    onFeedBytes(bytes, floatArrayOf(nx, ny))
                                    strokesCollected++
                                }
                            },
                            onDragEnd = { trail.clear() },
                            onDragCancel = { trail.clear() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (trail.size >= 2) {
                        val p = Path().apply {
                            moveTo(trail[0].x, trail[0].y)
                            for (i in 1 until trail.size) {
                                lineTo(trail[i].x, trail[i].y)
                            }
                        }
                        drawPath(
                            path = p,
                            brush = Brush.linearGradient(listOf(EmeraldPulse.copy(alpha = 0.2f), BrassBright)),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val tip = trail.last()
                        drawCircle(color = BrassBright, radius = 5.dp.toPx(), center = tip)
                    }
                }
                if (trail.isEmpty()) {
                    Text(
                        text = "Поводь пальцем, щоб додати шуму",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryMuted.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveSourceToggleRow(
    title: String,
    telemetryFlow: StateFlow<EntropyTelemetry>,
    activeText: (EntropyTelemetry) -> String,
    idleText: String,
    checked: Boolean,
    runState: SourceRunState,
    onCheckedChange: (Boolean) -> Unit
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    SourceToggleRow(
        title = title,
        subtitle = if (runState == SourceRunState.ACTIVE) activeText(telemetry) else idleText,
        checked = checked,
        runState = runState,
        onCheckedChange = onCheckedChange
    )
}

@Composable
private fun LiveOscilloscopeCard(telemetryFlow: StateFlow<EntropyTelemetry>) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    FeltCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Осцилограф",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
                Text(
                    text = "${formatCompactBits(telemetry.totalRawBits)} → ${
                        formatCompactBits(telemetry.totalDebiasedBits)
                    }",
                    style = MonoReadoutSmall,
                    color = BrassGold
                )
            }
            Spacer(Modifier.height(10.dp))
            NoiseOscilloscope(
                waveform = telemetry.recentWaveform,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Швидкість: ${telemetry.rawBitsPerSecond} біт/с сир. → ${telemetry.debiasedBitsPerSecond} біт/с чист.",
                style = MonoReadoutSmall,
                color = IvoryMuted
            )
        }
    }
}

@Composable
private fun SourceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    runState: SourceRunState,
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
                if (runState == SourceRunState.STARTING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(10.dp),
                        strokeWidth = 1.6.dp,
                        color = AmberWarn
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when (runState) {
                                    SourceRunState.ERROR -> CrimsonSuit
                                    SourceRunState.ACTIVE -> EmeraldPulse
                                    else -> IvoryMuted.copy(alpha = 0.45f)
                                }
                            )
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (runState == SourceRunState.ERROR) CrimsonSuit else IvoryMuted
            )
        }
        AleaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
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
            color = TableFeltBorder.copy(alpha = 0.65f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )
        if (waveform.size < 2) return@Canvas
        val path = Path()
        val fillPath = Path()
        val step = size.width / (waveform.size - 1)
        for (i in waveform.indices) {
            val x = i * step
            val y = midY - waveform[i].coerceIn(-1f, 1f) * (size.height * 0.42f)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, midY)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, midY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.horizontalGradient(listOf(Color.Transparent, EmeraldPulse.copy(alpha = 0.18f)))
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(EmeraldPulse.copy(alpha = 0.35f), EmeraldPulse)),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Renders the 64×32 bit matrix into a single nearest-neighbor ImageBitmap instead of 2048 drawRect calls.
 */
@Composable
private fun EntropyBitmapGrid(
    bytes: ByteArray,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bytes) {
        val cols = 64
        val rows = 32
        val bmp = Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(cols * rows)
        val onColor = BrassGold.toArgb()
        val offColor = TableFeltDeep.toArgb()
        val totalBits = bytes.size * 8
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val bitIndex = r * cols + c
                val isOne = if (bitIndex < totalBits) {
                    val byteVal = bytes[bitIndex / 8].toInt() and 0xFF
                    ((byteVal ushr (7 - (bitIndex % 8))) and 1) == 1
                } else {
                    false
                }
                pixels[r * cols + c] = if (isOne) onColor else offColor
            }
        }
        bmp.setPixels(pixels, 0, cols, 0, 0, cols, rows)
        bmp.asImageBitmap()
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TableFeltDeep)
    ) {
        drawImage(
            image = imageBitmap,
            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.None
        )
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
                    text = formatUk("%.2f%% / %.2f%%", zerosPct, onesPct),
                    style = MonoReadoutMedium,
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
                        .background(TableFeltBorder)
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
            value = formatUk("%.3f / 8,000", stats.shannonEntropyBitsPerByte),
            passed = stats.shannonEntropyBitsPerByte >= 7.5
        )
        StatLine(
            label = "Монобітний тест (Z)",
            value = formatUk("%.3f (< 2,58)", stats.monobitZScore),
            passed = stats.monobitPassed
        )
        StatLine(
            label = "Тест χ² (256 значень)",
            value = if (stats.chiSquaredApplicable) {
                formatUk("%.1f (185–335)", stats.chiSquared)
            } else {
                "Потрібно ≥ 256 байт"
            },
            passed = if (stats.chiSquaredApplicable) stats.chiSquaredPassed else null
        )
        StatLine(
            label = "Автокореляція (lag-1)",
            value = formatUk("%+.4f", stats.lag1Autocorrelation),
            passed = abs(stats.lag1Autocorrelation) < 0.05
        )
        StatLine(
            label = "Серії (Runs)",
            value = formatUk("%d (очік. %d, Z=%.2f)", stats.runsCount, stats.expectedRuns.toInt(), stats.runsZScore),
            passed = stats.runsPassed
        )
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    passed: Boolean?
) {
    val badgeBg = when (passed) {
        true -> EmeraldPulse.copy(alpha = 0.16f)
        false -> CrimsonSuit.copy(alpha = 0.16f)
        null -> AmberWarn.copy(alpha = 0.16f)
    }
    val badgeFg = when (passed) {
        true -> EmeraldPulse
        false -> CrimsonSuit
        null -> AmberWarn
    }
    val badgeText = when (passed) {
        true -> "ОК"
        false -> "Відхилення"
        null -> "Мало даних"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryMuted,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = value,
                style = MonoReadoutMedium,
                color = IvoryInk
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg
                )
            }
        }
    }
}
