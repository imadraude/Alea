package com.alea.trng.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import com.alea.trng.ui.theme.AleaMotion
import com.alea.trng.ui.theme.BrassBright
import com.alea.trng.ui.theme.BrassGold
import com.alea.trng.ui.theme.BrassMuted
import com.alea.trng.ui.theme.EmeraldPulse
import com.alea.trng.ui.theme.IvoryInk
import com.alea.trng.ui.theme.IvoryMuted
import com.alea.trng.ui.theme.MonoReadoutSmall
import com.alea.trng.ui.theme.NavIndicatorFelt
import com.alea.trng.ui.theme.TableFeltBorder
import com.alea.trng.ui.theme.TableFeltDeep
import com.alea.trng.ui.theme.TableFeltElevated
import com.alea.trng.ui.theme.TableFeltSurface
import kotlin.random.Random

/**
 * Generates a subtle 128×128 woven-felt noise tile once for rich tactile background depth.
 */
@Composable
private fun rememberFeltGrainBrush(): ShaderBrush {
    val tile: ImageBitmap = remember {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(1337)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val v = rng.nextInt(100)
            pixels[i] = when {
                v < 12 -> Color(0x0BFFFFFF).toArgb()
                v < 24 -> Color(0x0E000000).toArgb()
                else -> Color.Transparent.toArgb()
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        bmp.asImageBitmap()
    }
    return remember(tile) {
        ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    }
}

@Composable
fun FeltBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val grainBrush = rememberFeltGrainBrush()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TableFeltDeep)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF173128),
                            Color(0xFF0E1D17),
                            TableFeltDeep
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.85f
                    )
                )
                drawRect(brush = grainBrush)
            },
        content = content
    )
}

@Composable
fun FeltCard(
    modifier: Modifier = Modifier,
    brassAccent: Boolean = false,
    elevated: Boolean = false,
    shape: Shape = RoundedCornerShape(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bg = if (elevated) TableFeltElevated else TableFeltSurface
    val borderBrush = if (brassAccent) {
        Brush.verticalGradient(
            listOf(
                BrassBright.copy(alpha = 0.72f),
                BrassMuted.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                if (elevated) TableFeltBorder.copy(alpha = 0.95f) else TableFeltBorder.copy(alpha = 0.82f),
                Color(0xFF1B332A)
            )
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.975f else 1f,
        animationSpec = AleaMotion.PressSpring,
        label = "feltCardScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .let { base ->
                if (onClick != null) {
                    base.semantics { role = Role.Button }
                } else base
            },
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        val innerModifier = if (onClick != null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = ripple(color = BrassGold.copy(alpha = 0.22f)),
                onClick = onClick
            )
        } else {
            Modifier
        }
        Column(modifier = innerModifier, content = content)
    }
}

@Composable
fun BrassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = AleaMotion.PressSpring,
        label = "brassButtonScale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrassGold,
            contentColor = TableFeltDeep,
            disabledContainerColor = BrassMuted.copy(alpha = 0.35f),
            disabledContentColor = IvoryMuted
        ),
        border = BorderStroke(1.dp, if (enabled) BrassBright.copy(alpha = 0.7f) else TableFeltBorder),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FeltOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brassBorder: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = AleaMotion.PressSpring,
        label = "outlineButtonScale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(
            1.dp,
            when {
                !enabled -> TableFeltBorder.copy(alpha = 0.45f)
                brassBorder -> BrassMuted
                else -> TableFeltBorder
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = TableFeltSurface,
            contentColor = if (brassBorder) BrassBright else IvoryInk,
            disabledContainerColor = TableFeltSurface.copy(alpha = 0.5f),
            disabledContentColor = IvoryMuted.copy(alpha = 0.45f)
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AleaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = TableFeltDeep,
            checkedTrackColor = BrassGold,
            uncheckedThumbColor = IvoryMuted,
            uncheckedTrackColor = TableFeltDeep,
            uncheckedBorderColor = TableFeltBorder,
            disabledCheckedThumbColor = TableFeltDeep.copy(alpha = 0.6f),
            disabledCheckedTrackColor = BrassMuted.copy(alpha = 0.4f)
        )
    )
}

@Composable
fun aleaTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = IvoryInk,
    unfocusedTextColor = IvoryInk,
    focusedBorderColor = BrassGold,
    unfocusedBorderColor = TableFeltBorder,
    errorBorderColor = com.alea.trng.ui.theme.CrimsonSuit,
    focusedLabelColor = BrassBright,
    unfocusedLabelColor = IvoryMuted,
    errorLabelColor = com.alea.trng.ui.theme.CrimsonSuit,
    cursorColor = BrassBright,
    focusedPlaceholderColor = IvoryMuted.copy(alpha = 0.7f),
    unfocusedPlaceholderColor = IvoryMuted.copy(alpha = 0.7f),
    focusedContainerColor = TableFeltDeep.copy(alpha = 0.55f),
    unfocusedContainerColor = TableFeltDeep.copy(alpha = 0.4f)
)

@Composable
fun AleaDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(22.dp),
        containerColor = TableFeltSurface,
        titleContentColor = IvoryInk,
        textContentColor = IvoryMuted,
        tonalElevation = 0.dp,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

@Composable
fun LiveEntropyBadge(
    sourceDots: List<Color>,
    sourceSummary: String,
    totalDebiasedBits: Long,
    isHardwareActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "entropyPulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(
                onClick = onClick,
                role = Role.Button
            )
            .semantics {
                contentDescription = "$sourceSummary, накопичено ${formatCompactBits(totalDebiasedBits)}"
            },
        shape = RoundedCornerShape(50),
        color = TableFeltSurface,
        border = BorderStroke(1.dp, if (isHardwareActive) EmeraldPulse.copy(alpha = 0.45f) else TableFeltBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                sourceDots.forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = if (isHardwareActive) pulseAlpha else 0.75f))
                    )
                }
            }
            Text(
                text = sourceSummary,
                style = MaterialTheme.typography.labelMedium,
                color = IvoryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(TableFeltBorder)
            )
            Text(
                text = formatCompactBits(totalDebiasedBits),
                style = MonoReadoutSmall.copy(fontWeight = FontWeight.SemiBold),
                color = BrassBright,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ToolTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = IvoryInk
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

@Composable
fun TactileChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val bg by animateColorAsState(
        targetValue = if (selected) BrassGold else TableFeltSurface,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) TableFeltDeep else IvoryInk,
        animationSpec = tween(180),
        label = "chipFg"
    )
    val border = if (selected) BrassBright else TableFeltBorder

    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (enabled) fg else IvoryMuted.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Animated sliding pill segmented selector for mode switching (2–4 equal options).
 */
@Composable
fun AleaSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val clamped = selectedIndex.coerceIn(0, options.lastIndex)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp),
        shape = RoundedCornerShape(14.dp),
        color = TableFeltDeep,
        border = BorderStroke(1.dp, TableFeltBorder)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val segW = maxWidth / options.size
            val indicatorOffset by animateDpAsState(
                targetValue = segW * clamped,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "segOffset"
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segW)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrassGold)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { idx, label ->
                    val isSelected = idx == clamped
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) TableFeltDeep else IvoryMuted,
                        animationSpec = tween(160),
                        label = "segFg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                role = Role.Tab,
                                onClick = { onSelect(idx) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatCompactBits(bits: Long): String {
    return when {
        bits >= 1_000_000L -> formatUk("%.1f Мбіт", bits / 1_000_000.0)
        bits >= 1_000L -> formatUk("%.1f Кбіт", bits / 1_000.0)
        else -> "$bits біт"
    }
}
