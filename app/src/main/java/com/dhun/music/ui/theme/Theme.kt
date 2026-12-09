package com.dhun.music.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// Nova brand: orange accent, black type, white (light) or near-black (dark) canvas.
val NovaOrange = Color(0xFFFF5A1F)
val NovaOrangeSoft = Color(0xFFFFE8DD)
val Success = Color(0xFF1DB954)

private val LightColors = lightColorScheme(
    primary = NovaOrange,
    onPrimary = Color.White,
    primaryContainer = NovaOrangeSoft,
    onPrimaryContainer = Color(0xFF3A1405),
    secondary = Color(0xFF111114),
    onSecondary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0B0B0D),
    surface = Color(0xFFF4F4F6),
    onSurface = Color(0xFF0B0B0D),
    surfaceVariant = Color(0xFFEDEDF1),
    onSurfaceVariant = Color(0xFF6B6B75),
    outline = Color(0xFFE1E1E7),
    error = Color(0xFFD92D20)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7A3D),
    onPrimary = Color(0xFF1A0A03),
    primaryContainer = Color(0xFF3A1A0B),
    onPrimaryContainer = Color(0xFFFFD9C6),
    secondary = Color(0xFFF5F5F7),
    onSecondary = Color(0xFF111114),
    background = Color(0xFF0C0C0F),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF16161B),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF212128),
    onSurfaceVariant = Color(0xFF9C9CA8),
    outline = Color(0xFF2A2A33),
    error = Color(0xFFFF6B6B)
)

private val NovaTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp),
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
)

private val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun Context.findActivity(): Activity? {
    var context: Context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

@Composable
fun NovaTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}

// Kept so any older reference still compiles; new UI reads MaterialTheme.colorScheme.
val Violet = NovaOrange
val Coral = NovaOrange
val Mint = Success
val Ink = Color(0xFF0C0C0F)
val SurfaceOne = Color(0xFF16161B)
val SurfaceTwo = Color(0xFF212128)
val TextPrimary = Color(0xFF0B0B0D)
val TextSecondary = Color(0xFF6B6B75)
