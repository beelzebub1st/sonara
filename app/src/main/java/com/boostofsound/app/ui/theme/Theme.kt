package com.boostofsound.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Molten-brass on ink — audio gear, not generic dark purple
val Ink = Color(0xFF0A0A0B)
val InkElevated = Color(0xFF141416)
val InkCard = Color(0xFF1A1A1D)
val Brass = Color(0xFFE8A838)
val BrassHot = Color(0xFFFFC857)
val BrassDim = Color(0xFFB07A20)
val Cream = Color(0xFFF3EDE2)
val CreamMuted = Color(0xFF9C9488)
val Danger = Color(0xFFFF6B5A)

@Deprecated("Use Brass", ReplaceWith("Brass"))
val Amber = Brass
@Deprecated("Use InkCard", ReplaceWith("InkCard"))
val CharcoalCard = InkCard
@Deprecated("Use CreamMuted", ReplaceWith("CreamMuted"))
val MistMuted = CreamMuted
@Deprecated("Use Ink", ReplaceWith("Ink"))
val Charcoal = Ink
@Deprecated("Use InkElevated", ReplaceWith("InkElevated"))
val CharcoalElevated = InkElevated

val ScreenGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A1408),
        Ink,
        Color(0xFF070708)
    )
)

private val DarkColors = darkColorScheme(
    primary = Brass,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = Color(0xFF3D2E0A),
    onPrimaryContainer = BrassHot,
    secondary = BrassDim,
    onSecondary = Cream,
    background = Ink,
    onBackground = Cream,
    surface = InkElevated,
    onSurface = Cream,
    surfaceVariant = InkCard,
    onSurfaceVariant = CreamMuted,
    outline = Color(0xFF2E2E32),
    error = Danger
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 56.sp,
        letterSpacing = (-1.5).sp,
        lineHeight = 60.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        letterSpacing = (-1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun BoostOfSoundTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}
