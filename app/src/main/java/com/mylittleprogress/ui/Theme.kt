package com.mylittleprogress.ui

import android.content.Context
import com.mylittleprogress.widget.HabitWidgetProvider
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Palet warna aksen pilihan pengguna.
enum class AppThemePalette(
    val id: Int,
    val label: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color
) {
    SAGE(0, "Hijau", Color(0xFF3F7D58), Color(0xFF7DBE96), Color(0xFF0E2A1A)),
    OCEAN(1, "Biru", Color(0xFF34678C), Color(0xFF7AB1D9), Color(0xFF0C2333)),
    TERRACOTTA(2, "Terakota", Color(0xFFA0563B), Color(0xFFE09A7F), Color(0xFF33180F)),
    LAVENDER(3, "Ungu", Color(0xFF6A5A9E), Color(0xFFB3A6E0), Color(0xFF1F1838)),
    FOKUS(4, "Fokus", Color(0xFF3D4FC4), Color(0xFFA9B4FF), Color(0xFF111A4D));

    companion object {
        fun fromId(id: Int): AppThemePalette = entries.firstOrNull { it.id == id } ?: SAGE
    }
}

object ThemeStore {
    private const val PREFS = "theme_prefs"
    private const val KEY_PALETTE = "palette_id"

    var selectedId by mutableIntStateOf(0)
        private set

    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        selectedId = prefs.getInt(KEY_PALETTE, 0)
        loaded = true
    }

    fun select(context: Context, palette: AppThemePalette) {
        selectedId = palette.id
        loaded = true
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_PALETTE, palette.id)
            .apply()
        HabitWidgetProvider.refresh(context)
    }
}

// Terang: abu kebiruan lembut, tinta gelap.
private val Mist = Color(0xFFEEF2F4)
private val Ink = Color(0xFF1F2A33)
private val Muted = Color(0xFF5E6B75)
private val Brick = Color(0xFF9B3B3B)

private fun lightSchemeFor(palette: AppThemePalette) = lightColorScheme(
    primary = palette.lightPrimary,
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
private fun darkSchemeFor(palette: AppThemePalette) = darkColorScheme(
    primary = palette.darkPrimary,
    onPrimary = palette.darkOnPrimary,
    background = Color(0xFF12181D),
    onBackground = Color(0xFFE6EBEE),
    surface = Color(0xFF1A2128),
    onSurface = Color(0xFFE6EBEE),
    surfaceVariant = Color(0xFF26303A),
    onSurfaceVariant = Color(0xFF9AA6B0),
    outline = Color(0xFF3A4651),
    error = Color(0xFFE08A8A)
)

private val AppTypography = Typography().run {
    copy(
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        bodySmall = bodySmall.copy(lineHeight = 18.sp)
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun MyLittleProgressTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { ThemeStore.init(context) }
    val palette = AppThemePalette.fromId(ThemeStore.selectedId)
    MaterialTheme(
        colorScheme = (if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette)).let { c ->
            val soft = androidx.compose.ui.graphics.lerp(c.surface, c.primary, 0.14f)
            c.copy(
                primaryContainer = soft, onPrimaryContainer = c.onSurface,
                secondaryContainer = soft, onSecondaryContainer = c.onSurface,
                tertiary = c.primary
            )
        },
        shapes = AppShapes,
        typography = AppTypography,
        content = content
    )
}

@Composable
fun ThemePickerCard() {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val current = AppThemePalette.fromId(ThemeStore.selectedId)

    Card(
        modifier = Modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Tema warna", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Pilih warna aksen yang paling nyaman dilihat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AppThemePalette.entries.forEach { palette ->
                    val selected = palette == current
                    val swatch = if (dark) palette.darkPrimary else palette.lightPrimary
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { ThemeStore.select(context, palette) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            palette.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
