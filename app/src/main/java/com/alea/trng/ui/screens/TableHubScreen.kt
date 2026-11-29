package com.alea.trng.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alea.trng.core.EntropyTelemetry
import com.alea.trng.data.ToolKind
import com.alea.trng.hardware.HardwareStatus
import com.alea.trng.ui.components.FeltCard
import com.alea.trng.ui.components.LiveEntropyBadge
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.WheelPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TableHubScreen(
    telemetry: EntropyTelemetry,
    hardwareStatus: HardwareStatus,
    sourceLabel: String,
    hapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    onOpenLab: () -> Unit,
    onSelectTool: (ToolKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAnyPhysical = hardwareStatus.sensorsActive || hardwareStatus.micActive || hardwareStatus.cameraActive

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveEntropyBadge(
                        sourceLabel = sourceLabel,
                        totalDebiasedBits = telemetry.totalDebiasedBits,
                        isHardwareActive = isAnyPhysical,
                        onClick = onOpenLab
                    )
                    IconButton(
                        onClick = onToggleHaptics,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = "Тактильний відгук",
                            tint = if (hapticsEnabled) BrassGold else IvoryMuted.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }

        // Live mini-oscilloscope strip
        item {
            FeltCard(
                onClick = onOpenLab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Живий потік шуму",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (telemetry.bitsPerSecond > 0) {
                                "${telemetry.bitsPerSecond} біт/с • фон Нейман + SHA-256"
                            } else {
                                "Збір фізичної ентропії • SHA-256"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MiniNoiseStrip(
                        waveform = telemetry.recentWaveform,
                        modifier = Modifier
                            .width(108.dp)
                            .height(34.dp)
                    )
                }
            }
        }

        // 2 featured tactile tools: Wheel & Dice
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeaturedToolCard(
                    title = "Колесо фортуни",
                    subtitle = "Свій список і фізика",
                    onClick = { onSelectTool(ToolKind.WHEEL) },
                    modifier = Modifier.weight(1f),
                    illustration = { WheelMiniGraphic(Modifier.size(56.dp)) }
                )
                FeaturedToolCard(
                    title = "Кубики",
                    subtitle = "d4 – d100 + формули",
                    onClick = { onSelectTool(ToolKind.DICE) },
                    modifier = Modifier.weight(1f),
                    illustration = { DiceMiniGraphic(Modifier.size(56.dp)) }
                )
            }
        }

        // Remaining 6 tools in a crisp 2-column grid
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
                        title = "Колода карт",
                        subtitle = "36, 52 або 54 карти",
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
                        subtitle = "Діапазон і вибірки",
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
                        title = "Команди і списки",
                        subtitle = "Поділ та перемішування",
                        icon = Icons.Outlined.Groups,
                        onClick = { onSelectTool(ToolKind.TEAMS) },
                        modifier = Modifier.weight(1f)
                    )
                    GridToolCard(
                        title = "Паролі і ключі",
                        subtitle = "Hex, UUID v4, Base64",
                        icon = Icons.Outlined.Key,
                        onClick = { onSelectTool(ToolKind.CRYPTO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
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
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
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
private fun DiceMiniGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val pad = 4.dp.toPx()
        val box = size.minDimension - pad * 2f
        drawRoundRect(
            color = Color(0xFF1E372D),
            topLeft = Offset(pad, pad),
            size = Size(box, box),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = BrassGold,
            topLeft = Offset(pad, pad),
            size = Size(box, box),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        val p1 = pad + box * 0.28f
        val p2 = pad + box * 0.50f
        val p3 = pad + box * 0.72f
        val pipR = 3.2.dp.toPx()
        listOf(
            Offset(p1, p1),
            Offset(p3, p1),
            Offset(p2, p2),
            Offset(p1, p3),
            Offset(p3, p3)
        ).forEach { pos ->
            drawCircle(color = BrassBright, radius = pipR, center = pos)
        }
    }
}
