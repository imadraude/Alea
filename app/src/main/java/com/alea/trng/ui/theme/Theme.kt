package com.alea.trng.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TableFeltDeep = Color(0xFF0B1612)
val TableFeltSurface = Color(0xFF12231D)
val TableFeltElevated = Color(0xFF182E26)
val TableFeltBorder = Color(0xFF213C32)

val BrassGold = Color(0xFFD4AF6A)
val BrassBright = Color(0xFFEBD096)
val BrassMuted = Color(0xFF8C7343)

val IvoryCard = Color(0xFFF5EFE2)
val IvoryInk = Color(0xFFF2ECE1)
val IvoryMuted = Color(0xFF9EB0A8)

val CrimsonSuit = Color(0xFFC63D3D)
val CharcoalSuit = Color(0xFF1A1E1C)
val EmeraldPulse = Color(0xFF34B37E)
val AmberWarn = Color(0xFFE09F3E)

val WheelPalette = listOf(
    Color(0xFF1B4332), // deep pine
    Color(0xFF7A2832), // burgundy
    Color(0xFF8E6D35), // burnished brass
    Color(0xFF1D3557), // midnight navy
    Color(0xFF4F3824), // walnut
    Color(0xFF2D5A46), // sage felt
    Color(0xFF4A2545), // plum
    Color(0xFF2B3A42)  // slate
)

private val AleaColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = TableFeltDeep,
    primaryContainer = TableFeltElevated,
    onPrimaryContainer = BrassBright,
    secondary = EmeraldPulse,
    onSecondary = TableFeltDeep,
    secondaryContainer = TableFeltSurface,
    onSecondaryContainer = IvoryInk,
    tertiary = BrassBright,
    onTertiary = TableFeltDeep,
    background = TableFeltDeep,
    onBackground = IvoryInk,
    surface = TableFeltSurface,
    onSurface = IvoryInk,
    surfaceVariant = TableFeltElevated,
    onSurfaceVariant = IvoryMuted,
    outline = TableFeltBorder,
    outlineVariant = BrassMuted,
    error = CrimsonSuit,
    onError = IvoryInk
)

val AleaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.25).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun AleaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AleaColorScheme,
        typography = AleaTypography,
        content = content
    )
}
