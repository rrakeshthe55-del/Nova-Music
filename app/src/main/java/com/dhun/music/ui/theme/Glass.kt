package com.dhun.music.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Frosted-glass surface: translucent fill + hairline border. Works on every API
 * level; real blur is applied separately with [novaBlur] (API 31+).
 */
fun Modifier.novaGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color = Color.White,
    alpha: Float = 0.07f
): Modifier = this
    .clip(shape)
    .background(tint.copy(alpha = alpha))
    .border(1.dp, tint.copy(alpha = 0.12f), shape)

/** Real blur only where the platform supports it; below API 31 it is a no-op. */
fun Modifier.novaBlur(radius: Dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) blur(radius) else this

/** Blur radius derived from the 0–100 user slider. */
fun blurRadiusFromPercent(percent: Int): Dp = (percent.coerceIn(0, 100) * 0.24f).dp

@Composable
fun glassTint(darkTheme: Boolean): Color = if (darkTheme) Color.White else Color.Black
