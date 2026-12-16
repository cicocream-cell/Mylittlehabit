package com.mylittleprogress.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Terang: abu kebiruan lembut, tinta gelap, hijau lumut untuk "selesai".
private val Mist = Color(0xFFEEF2F4)
private val Ink = Color(0xFF1F2A33)
private val Muted = Color(0xFF5E6B75)
private val Moss = Color(0xFF3F7D58)
private val Brick = Color(0xFF9B3B3B)

private val LightScheme = lightColorScheme(
    primary = Moss,
    onPrimary = Color.White,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE1E7EB),
    onSurfaceVariant = Muted,
    outline = Color(0xFFCBD3D9),
    error = Brick
)

// Gelap: nada yang sama, versi malam.
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF7DBE96),
    onPrimary = Color(0xFF0E2A1A),
    background = Color(0xFF12181D),
    onBackground = Color(0xFFE6EBEE),
    surface = Color(0xFF1A2128),
    onSurface = Color(0xFFE6EBEE),
    surfaceVariant = Color(0xFF26303A),
    onSurfaceVariant = Color(0xFF9AA6B0),
    outline = Color(0xFF3A4651),
    error = Color(0xFFE08A8A)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MyLittleProgressTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        shapes = AppShapes,
        content = content
    )
}
