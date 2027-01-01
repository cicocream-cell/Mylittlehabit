package com.mylittleprogress.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.R

private enum class SettingsPage(
    val title: String,
    val subtitle: String
) {
    THEME("Warna Tema", "Pilih palet aksen terang & gelap"),
    CATEGORY("Kategori", "Kelola label dan warna kebiasaan"),
    REMINDER("Pengingat", "Jadwal notifikasi dan nada alarm"),
    SECURITY("Keamanan", "Kunci biometrik atau PIN HP"),
    ACCESSIBILITY("Aksesibilitas", "Ukuran teks dan kenyamanan tampilan"),
    BACKUP("Backup dan Restore Data", "Cadangan manual dan otomatis"),
    ABOUT("Tentang Aplikasi", "Versi, pembaruan, dan informasi")
}

@Composable
internal fun SettingsTab(vm: HabitViewModel, modifier: Modifier = Modifier) {
    var activePage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }

    // Tombol kembali HP menutup halaman detail, bukan keluar dari aplikasi.
    androidx.activity.compose.BackHandler(enabled = activePage != null) { activePage = null }

    Crossfade(targetState = activePage, label = "settingsNav", modifier = modifier) { page ->
        if (page == null) {
            SettingsMenuList(
                onOpen = { activePage = it },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SettingsDetailPage(
                page = page,
                vm = vm,
                onBack = { activePage = null },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SettingsMenuList(
    onOpen: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentPalette = AppThemePalette.fromId(ThemeStore.selectedId)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MenuHeader("Pengaturan", "Sesuaikan aplikasi dengan caramu")
        Card(
            modifier = Modifier.fillMaxWidth().flipIn(0),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxWidth()) {
                SettingsPage.entries.forEachIndexed { idx, page ->
                    val subtitle = if (page == SettingsPage.THEME) {
                        "Aktif: ${currentPalette.label}"
                    } else {
                        page.subtitle
                    }
                    SettingsRow(
                        page = page,
                        subtitle = subtitle,
                        onClick = { onOpen(page) }
                    )
                    if (idx < SettingsPage.entries.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    page: SettingsPage,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(page = page)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                page.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "›",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SettingsDetailPage(
    page: SettingsPage,
    vm: HabitViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("‹  Kembali", fontWeight = FontWeight.Medium)
            }
        }
        Text(
            page.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(2.dp))
        when (page) {
            SettingsPage.THEME -> ThemePickerCard()
            SettingsPage.CATEGORY -> CategoryCard(vm)
            SettingsPage.REMINDER -> ReminderCard()
            SettingsPage.SECURITY -> LockCard()
            SettingsPage.ACCESSIBILITY -> AccessibilityCard()
            SettingsPage.BACKUP -> {
                Card(
                    modifier = Modifier.fillMaxWidth().flipIn(0),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.settings_backup_title),
                            fontWeight = FontWeight.Bold
                        )
                        BackupCard(Modifier.padding(top = 4.dp))
                    }
                }
            }
            SettingsPage.ABOUT -> AboutCard()
        }
    }
}

@Composable
private fun SettingsIconBadge(page: SettingsPage) {
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
            when (page) {
                SettingsPage.THEME -> {
                    // Palette circle + brush dot
                    drawCircle(fg, radius = w * 0.36f, style = stroke)
                    drawCircle(fg, radius = w * 0.09f, center = Offset(w * 0.38f, h * 0.38f))
                    drawCircle(fg, radius = w * 0.09f, center = Offset(w * 0.62f, h * 0.38f))
                    drawCircle(fg, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.64f))
                }
                SettingsPage.CATEGORY -> {
                    // 2x2 grid squares
                    val sq = w * 0.32f
                    val cr = CornerRadius(w * 0.08f, w * 0.08f)
                    drawRoundRect(fg, Offset(w * 0.12f, h * 0.12f), Size(sq, sq), cr, stroke)
                    drawRoundRect(fg, Offset(w * 0.56f, h * 0.12f), Size(sq, sq), cr, stroke)
                    drawRoundRect(fg, Offset(w * 0.12f, h * 0.56f), Size(sq, sq), cr, stroke)
                    drawRoundRect(fg, Offset(w * 0.56f, h * 0.56f), Size(sq, sq), cr, stroke)
                }
                SettingsPage.REMINDER -> {
                    // Bell shape
                    drawArc(
                        color = fg,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.22f, h * 0.16f),
                        size = Size(w * 0.56f, h * 0.52f),
                        style = stroke
                    )
                    drawLine(fg, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.16f, h * 0.70f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.84f, h * 0.70f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.14f, h * 0.70f), Offset(w * 0.86f, h * 0.70f), stroke.width, StrokeCap.Round)
                    drawCircle(fg, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.82f))
                }
                SettingsPage.SECURITY -> {
                    // Padlock
                    drawArc(
                        color = fg,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.29f, h * 0.14f),
                        size = Size(w * 0.42f, h * 0.42f),
                        style = stroke
                    )
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.18f, h * 0.44f),
                        size = Size(w * 0.64f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                        style = stroke
                    )
                    drawCircle(fg, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.65f))
                }
                SettingsPage.ACCESSIBILITY -> {
                    // Text / Aa bars
                    drawLine(fg, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.80f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.36f, h * 0.80f), Offset(w * 0.64f, h * 0.80f), stroke.width, StrokeCap.Round)
                }
                SettingsPage.BACKUP -> {
                    // Storage box + arrow
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.14f, h * 0.50f),
                        size = Size(w * 0.72f, h * 0.34f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        style = stroke
                    )
                    drawLine(fg, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.54f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.34f, h * 0.38f), Offset(w * 0.50f, h * 0.54f), stroke.width, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.66f, h * 0.38f), Offset(w * 0.50f, h * 0.54f), stroke.width, StrokeCap.Round)
                }
                SettingsPage.ABOUT -> {
                    // Info icon (i)
                    drawCircle(fg, radius = w * 0.40f, style = stroke)
                    drawCircle(fg, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.32f))
                    drawLine(fg, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.72f), stroke.width, StrokeCap.Round)
                }
            }
        }
    }
}
