package com.dhun.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Dhun brand palette: deep night background, violet primary, coral accent.
val Violet = Color(0xFF7C5CFF)
val Coral = Color(0xFFFF6B5B)
val Ink = Color(0xFF0B0B12)
val SurfaceOne = Color(0xFF15151F)
val SurfaceTwo = Color(0xFF1E1E2B)
val TextPrimary = Color(0xFFF2F2F7)
val TextSecondary = Color(0xFF9A9AAE)
val Mint = Color(0xFF4ED8A0)

private val DhunColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = SurfaceTwo,
    onPrimaryContainer = TextPrimary,
    secondary = Coral,
    onSecondary = Color.White,
    tertiary = Mint,
    onTertiary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = SurfaceOne,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceTwo,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF33334A),
    error = Color(0xFFFF6B6B)
)

private val DhunTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
)

@Composable
fun DhunTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DhunColors,
        typography = DhunTypography,
        content = content
    )
}
