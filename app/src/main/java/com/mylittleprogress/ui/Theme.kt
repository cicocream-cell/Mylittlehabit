package com.mylittleprogress.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Abu kebiruan lembut, tinta gelap, hijau lumut untuk "selesai".
private val Mist = Color(0xFFEEF2F4)
private val Ink = Color(0xFF1F2A33)
private val Muted = Color(0xFF5E6B75)
private val Moss = Color(0xFF3F7D58)
private val Brick = Color(0xFF9B3B3B)

private val Scheme = lightColorScheme(
    primary = Moss,
    onPrimary = Color.White,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    error = Brick
)

@Composable
fun MyLittleProgressTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
