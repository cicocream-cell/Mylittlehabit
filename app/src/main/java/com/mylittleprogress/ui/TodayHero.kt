package com.mylittleprogress.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Kartu utama tab Hari ini: tanggal dan kemajuan hari ini, dengan motif orbit. */
@Composable
internal fun TodayHero(done: Int, total: Int, filterLabel: String, onFilter: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onPrimary
    val date = LocalDate.now()
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID")))
    val message = when {
        total == 0 -> "Belum ada jadwal hari ini"
        done == total -> "Semua selesai. Kerja bagus!"
        else -> "${total - done} langkah lagi hari ini"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = ink
    ) {
        Box {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width - 48.dp.toPx(), size.height / 2f)
                val orbit = Size(180.dp.toPx(), 64.dp.toPx())
                listOf(0f, 60f, 120f).forEach { angle ->
                    rotate(angle, center) {
                        drawOval(
                            color = ink.copy(alpha = 0.18f),
                            topLeft = center - Offset(orbit.width / 2f, orbit.height / 2f),
                            size = orbit,
                            style = Stroke(1.5.dp.toPx())
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Text(date, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                Text(
                    if (total == 0) "Hari santai" else "$done dari $total selesai",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else done.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = ink,
                    trackColor = ink.copy(alpha = 0.25f)
                )
                TextButton(
                    onClick = onFilter,
                    colors = ButtonDefaults.textButtonColors(contentColor = ink)
                ) { Text(filterLabel) }
            }
        }
    }
}
