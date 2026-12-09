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

/** The three visual modes from the brief. */
enum class NovaVisualMode(val id: String, val label: String) {
    AMOLED("amoled", "Pure AMOLED"),
    GLASS("glass", "Liquid Glass"),
    DYNAMIC("dynamic", "Dynamic Artwork");

    companion object {
        fun from(id: String?): NovaVisualMode = entries.firstOrNull { it.id == id } ?: GLASS
    }
}

data class NovaAccent(val id: String, val label: String, val color: Color)

val NovaAccents = listOf(
    NovaAccent("orange", "Ember", Color(0xFFFF5A1F)),
    NovaAccent("violet", "Nebula", Color(0xFF7C5CFF)),
    NovaAccent("mint", "Aurora", Color(0xFF1DB954)),
    NovaAccent("blue", "Ice", Color(0xFF2F80FF)),
    NovaAccent("pink", "Flare", Color(0xFFFF3B7F))
)

fun accentColor(id: String?): Color =
    NovaAccents.firstOrNull { it.id == id }?.color ?: NovaAccents.first().color

val NovaOrange = Color(0xFFFF5A1F)
val NovaOrangeSoft = Color(0xFFFFE8DD)
val Success = Color(0xFF1DB954)

private fun darkScheme(mode: NovaVisualMode, accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFF5F5F7),
    onSecondary = Color(0xFF0B0B0F),
    background = when (mode) {
        NovaVisualMode.AMOLED -> Color(0xFF000000)
        NovaVisualMode.GLASS -> Color(0xFF0A0A10)
        NovaVisualMode.DYNAMIC -> Color(0xFF0D0B12)
    },
    onBackground = Color(0xFFF5F5F7),
    surface = when (mode) {
        NovaVisualMode.AMOLED -> Color(0xFF08080A)
        NovaVisualMode.GLASS -> Color(0xFF14141C)
        NovaVisualMode.DYNAMIC -> Color(0xFF161320)
    },
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = when (mode) {
        NovaVisualMode.AMOLED -> Color(0xFF121215)
        NovaVisualMode.GLASS -> Color(0xFF1E1E29)
        NovaVisualMode.DYNAMIC -> Color(0xFF211C2E)
    },
    onSurfaceVariant = Color(0xFF9C9CA8),
    outline = Color(0xFF2A2A33),
    error = Color(0xFFFF6B6B)
)

private fun lightScheme(mode: NovaVisualMode, accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = Color(0xFF201005),
    secondary = Color(0xFF111114),
    onSecondary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0B0B0D),
    surface = if (mode == NovaVisualMode.GLASS) Color(0xFFF1F1F5) else Color(0xFFF5F5F7),
    onSurface = Color(0xFF0B0B0D),
    surfaceVariant = Color(0xFFEAEAEF),
    onSurfaceVariant = Color(0xFF6B6B75),
    outline = Color(0xFFE1E1E7),
    error = Color(0xFFD92D20)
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
fun NovaTheme(
    darkTheme: Boolean,
    visualMode: NovaVisualMode = NovaVisualMode.GLASS,
    accent: Color = NovaOrange,
    content: @Composable () -> Unit
) {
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
        colorScheme = if (darkTheme) darkScheme(visualMode, accent) else lightScheme(visualMode, accent),
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}

// Legacy aliases kept so older references still compile.
val Violet = NovaOrange
val Coral = NovaOrange
val Mint = Success
val Ink = Color(0xFF0C0C0F)
val SurfaceOne = Color(0xFF16161B)
val SurfaceTwo = Color(0xFF212128)
val TextPrimary = Color(0xFF0B0B0D)
val TextSecondary = Color(0xFF6B6B75)
