package com.alea.trng.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alea.trng.core.EntropyConfig
import com.alea.trng.core.EntropyTelemetry
import com.alea.trng.data.HistoryEntry
import com.alea.trng.data.ToolKind
import com.alea.trng.hardware.HardwareStatus
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.LiveEntropyBadge
import com.alea.trng.ui.components.UkLocale
import com.alea.trng.ui.components.ukCount
import com.alea.trng.ui.theme.AmberWarn
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutSmall
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.WheelPalette
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TableHubScreen(
    telemetryFlow: StateFlow<EntropyTelemetry>,
    config: EntropyConfig,
    hardwareStatus: HardwareStatus,
    lastHistory: HistoryEntry?,
    hapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenHistory: () -> Unit,
    onSelectTool: (ToolKind) -> Unit,
    modifier: Modifier = Modifier
) {
    // Only the tiny leaf composables observe telemetryFlow so the grid itself never recomposes.
    val sourceDots = remember(config, hardwareStatus) {
        buildList {
            if (config.useSensors) add(if (hardwareStatus.sensorsActive) EmeraldPulse else IvoryMuted)
            if (config.useMicrophone) add(if (hardwareStatus.micActive) BrassBright else AmberWarn)
            if (config.useCamera) add(if (hardwareStatus.cameraActive) Color(0xFF7BD3EA) else AmberWarn)
            if (config.useHardwareOsRng) add(BrassGold)
            if (isEmpty()) add(IvoryMuted.copy(alpha = 0.5f))
        }
    }
    val activeCount = sourceDots.size
    val isAnyPhysical = hardwareStatus.sensorsActive || hardwareStatus.micActive || hardwareStatus.cameraActive
    val sourceSummary = remember(config, activeCount) {
        when {
            !config.useSensors && !config.useMicrophone && !config.useCamera && !config.useHardwareOsRng -> "Лише пул"
            activeCount == 1 && config.useSensors -> "Датчики"
            activeCount == 1 && config.useHardwareOsRng -> "TRNG SoC"
            else -> ukCount(activeCount, "джерело", "джерела", "джерел")
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", UkLocale) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Alea",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LiveHubBadge(
                        telemetryFlow = telemetryFlow,
                        sourceDots = sourceDots,
                        sourceSummary = sourceSummary,
                        isHardwareActive = isAnyPhysical,
                        onClick = onOpenLab
                    )
                    IconButton(
                        onClick = onToggleHaptics,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = if (hapticsEnabled) "Вимкнути вібрацію" else "Увімкнути вібрацію",
                            tint = if (hapticsEnabled) BrassGold else IvoryMuted.copy(alpha = 0.55f),
                            modifier = Modifier.drawWithContent {
                                drawContent()
                                if (!hapticsEnabled) {
                                    drawLine(
                                        color = IvoryMuted,
                                        start = Offset(size.width * 0.14f, size.height * 0.86f),
                                        end = Offset(size.width * 0.86f, size.height * 0.14f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            LiveNoiseStripCard(
                telemetryFlow = telemetryFlow,
                onOpenLab = onOpenLab
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeaturedToolCard(
                    title = "Колесо",
                    subtitle = "Ваги, список, оберт пальцем",
                    onClick = { onSelectTool(ToolKind.WHEEL) },
                    modifier = Modifier.weight(1f),
                    illustration = { WheelMiniGraphic(Modifier.size(56.dp)) }
                )
                FeaturedToolCard(
                    title = "Кубики",
                    subtitle = "d4–d100, dF і правила",
                    onClick = { onSelectTool(ToolKind.DICE) },
                    modifier = Modifier.weight(1f),
                    illustration = { D20MiniGraphic(Modifier.size(56.dp)) }
                )
            }
        }

        item {
            FeltCard(
                brassAccent = true,
                elevated = true,
                onClick = { onSelectTool(ToolKind.FINGERS) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FingersMiniGraphic(Modifier.size(52.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Палець-жереб",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryInk
                        )
                        Text(
                            text = "Усі кладуть пальці на екран — 1, кілька, групи або черга",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted,
                            maxLines = 2
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = BrassGold
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GridToolCard(
                        title = "Монетка",
                        subtitle = "Орел або решка",
                        icon = Icons.Outlined.MonetizationOn,
                        onClick = { onSelectTool(ToolKind.COIN) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Карти",
                        subtitle = "36, 52 або 54 з джокерами",
                        icon = Icons.Outlined.Style,
                        onClick = { onSelectTool(ToolKind.CARDS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GridToolCard(
                        title = "Числа",
                        subtitle = "Цілі, дійсні, Гаус, дати",
                        icon = Icons.Outlined.Pin,
                        onClick = { onSelectTool(ToolKind.NUMBERS) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Рішення",
                        subtitle = "Так/Ні, Оракул, Вибір",
                        icon = Icons.Outlined.Psychology,
                        onClick = { onSelectTool(ToolKind.DECISION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GridToolCard(
                        title = "Команди",
                        subtitle = "Групи, пари, Санта",
                        icon = Icons.Outlined.Groups,
                        onClick = { onSelectTool(ToolKind.TEAMS) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Ключі",
                        subtitle = "Пароль, фраза, PIN, UUID",
                        icon = Icons.Outlined.Key,
                        onClick = { onSelectTool(ToolKind.CRYPTO) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GridToolCard(
                        title = "Сліпий жереб",
                        subtitle = "Сірники й ролі по черзі",
                        icon = Icons.Outlined.VisibilityOff,
                        onClick = { onSelectTool(ToolKind.LOTTERY) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Таймер-сюрприз",
                        subtitle = "Прихований час до вибуху",
                        icon = Icons.Outlined.LocalFireDepartment,
                        onClick = { onSelectTool(ToolKind.TIMER) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GridToolCard(
                        title = "Літери",
                        subtitle = "Укр. або латиниця без повторів",
                        icon = Icons.Outlined.SortByAlpha,
                        onClick = { onSelectTool(ToolKind.LETTERS) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Стрілка 360°",
                        subtitle = "Компас і пляшечка",
                        icon = Icons.Outlined.Explore,
                        onClick = { onSelectTool(ToolKind.SPINNER) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            if (lastHistory != null) {
                FeltCard(
                    onClick = { onSelectTool(lastHistory.tool) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TableFeltDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = toolIconForHub(lastHistory.tool),
                                contentDescription = null,
                                tint = BrassGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Останнє • ${lastHistory.tool.titleUk} • ${timeFmt.format(Date(lastHistory.timestampMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lastHistory.primaryResult.replace("\n", " • "),
                                style = MaterialTheme.typography.titleMedium,
                                color = BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Історія",
                                tint = IvoryMuted
                            )
                        }
                    }
                }
            } else {
                FeltCard(
                    onClick = onOpenLab,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Працює офлайн",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryInk
                            )
                            Text(
                                text = "Усі тести шуму у вкладці «Ентропія»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted,
                                maxLines = 2
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BrassGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHubBadge(
    telemetryFlow: StateFlow<EntropyTelemetry>,
    sourceDots: List<Color>,
    sourceSummary: String,
    isHardwareActive: Boolean,
    onClick: () -> Unit
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    LiveEntropyBadge(
        sourceDots = sourceDots,
        sourceSummary = sourceSummary,
        totalDebiasedBits = telemetry.totalDebiasedBits,
        isHardwareActive = isHardwareActive,
        onClick = onClick
    )
}

@Composable
private fun LiveNoiseStripCard(
    telemetryFlow: StateFlow<EntropyTelemetry>,
    onOpenLab: () -> Unit
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    FeltCard(
        onClick = onOpenLab,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Потік шуму",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
                Spacer(Modifier.height(3.dp))
                val rateText = when {
                    telemetry.debiasedBitsPerSecond > 0 ->
                        "${telemetry.debiasedBitsPerSecond} біт/с чист. (з ${telemetry.rawBitsPerSecond} сир.)"
                    telemetry.rawBitsPerSecond > 0 ->
                        "${telemetry.rawBitsPerSecond} біт/с сир. • SHA-256"
                    else ->
                        "Фізичні датчики • SHA-256"
                }
                Text(
                    text = rateText,
                    style = MonoReadoutSmall,
                    color = IvoryMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MiniNoiseStrip(
                waveform = telemetry.recentWaveform,
                modifier = Modifier
                    .width(104.dp)
                    .height(38.dp)
                    .semantics { contentDescription = "Осцилограф шуму" }
            )
        }
    }
}

private fun toolIconForHub(tool: ToolKind): ImageVector = when (tool) {
    ToolKind.COIN -> Icons.Outlined.MonetizationOn
    ToolKind.DICE -> Icons.Outlined.Casino
    ToolKind.WHEEL -> Icons.Outlined.DonutLarge
    ToolKind.CARDS -> Icons.Outlined.Style
    ToolKind.NUMBERS -> Icons.Outlined.Pin
    ToolKind.DECISION -> Icons.Outlined.Psychology
    ToolKind.TEAMS -> Icons.Outlined.Groups
    ToolKind.CRYPTO -> Icons.Outlined.Key
    ToolKind.FINGERS -> Icons.Outlined.TouchApp
    ToolKind.LOTTERY -> Icons.Outlined.VisibilityOff
    ToolKind.TIMER -> Icons.Outlined.LocalFireDepartment
    ToolKind.LETTERS -> Icons.Outlined.SortByAlpha
    ToolKind.SPINNER -> Icons.Outlined.Explore
}

@Composable
private fun FeaturedToolCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: @Composable () -> Unit
) {
    FeltCard(
        brassAccent = true,
        elevated = true,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            illustration()
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GridToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FeltCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrassGold,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniNoiseStrip(
    waveform: FloatArray,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        drawLine(
            color = TableFeltBorder.copy(alpha = 0.7f),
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
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, EmeraldPulse.copy(alpha = 0.22f))
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(EmeraldPulse.copy(alpha = 0.25f), EmeraldPulse)
            ),
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun WheelMiniGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f - 2.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val count = 6
        val sweep = 360f / count
        for (i in 0 until count) {
            drawArc(
                color = WheelPalette[i % WheelPalette.size],
                startAngle = i * sweep - 90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f)
            )
            val rad = Math.toRadians((i * sweep - 90f).toDouble())
            drawLine(
                color = BrassMuted,
                start = center,
                end = Offset(
                    center.x + (r * cos(rad)).toFloat(),
                    center.y + (r * sin(rad)).toFloat()
                ),
                strokeWidth = 1.dp.toPx()
            )
        }
        drawCircle(
            color = BrassGold,
            radius = r,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = BrassBright,
            radius = 5.dp.toPx(),
            center = center
        )
    }
}

@Composable
private fun D20MiniGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f - 2.dp.toPx()
        val ir = r * 0.56f

        val outer = Array(6) { i ->
            val a = Math.toRadians((i * 60 - 90).toDouble())
            Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }
        val inner = Array(3) { i ->
            val a = Math.toRadians((i * 120 - 90).toDouble())
            Offset(cx + (ir * cos(a)).toFloat(), cy + (ir * sin(a)).toFloat())
        }

        val outerPath = Path().apply {
            moveTo(outer[0].x, outer[0].y)
            for (i in 1..5) lineTo(outer[i].x, outer[i].y)
            close()
        }
        drawPath(outerPath, color = Color(0xFF1A332A))
        drawPath(outerPath, color = BrassGold, style = Stroke(width = 2.dp.toPx()))

        val innerPath = Path().apply {
            moveTo(inner[0].x, inner[0].y)
            lineTo(inner[1].x, inner[1].y)
            lineTo(inner[2].x, inner[2].y)
            close()
        }
        drawPath(innerPath, color = BrassBright, style = Stroke(width = 1.6.dp.toPx()))

        val spoke = BrassGold.copy(alpha = 0.78f)
        val sw = 1.2.dp.toPx()
        drawLine(spoke, outer[0], inner[0], sw)
        drawLine(spoke, outer[1], inner[0], sw)
        drawLine(spoke, outer[5], inner[0], sw)
        drawLine(spoke, outer[1], inner[1], sw)
        drawLine(spoke, outer[2], inner[1], sw)
        drawLine(spoke, outer[3], inner[1], sw)
        drawLine(spoke, outer[3], inner[2], sw)
        drawLine(spoke, outer[4], inner[2], sw)
        drawLine(spoke, outer[5], inner[2], sw)

        drawCircle(color = IvoryInk, radius = 2.6.dp.toPx(), center = Offset(cx, cy + r * 0.04f))
    }
}

@Composable
private fun FingersMiniGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dots = listOf(
            Triple(Offset(w * 0.30f, h * 0.34f), 9.dp.toPx(), WheelPalette[1]),
            Triple(Offset(w * 0.72f, h * 0.30f), 8.dp.toPx(), WheelPalette[3]),
            Triple(Offset(w * 0.52f, h * 0.68f), 11.dp.toPx(), BrassBright)
        )
        dots.forEachIndexed { idx, (pos, r, col) ->
            if (idx == 2) {
                drawCircle(color = BrassBright.copy(alpha = 0.25f), radius = r * 1.45f, center = pos)
            }
            drawCircle(color = col, radius = r, center = pos)
            drawCircle(
                color = if (idx == 2) IvoryInk else BrassGold.copy(alpha = 0.65f),
                radius = r + 2.dp.toPx(),
                center = pos,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }
}
