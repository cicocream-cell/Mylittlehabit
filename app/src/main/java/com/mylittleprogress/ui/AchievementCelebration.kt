package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.Achievement
import com.mylittleprogress.HabitViewModel

/** Mengingat pencapaian mana yang sudah dirayakan, supaya tiap pencapaian hanya dirayakan sekali. */
private object AchievementSeen {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("achievement_prefs", Context.MODE_PRIVATE)

    fun isInitialized(c: Context) = prefs(c).getBoolean("initialized", false)

    fun seen(c: Context): Set<String> =
        (prefs(c).getStringSet("seen", emptySet()) ?: emptySet()).toSet()

    fun save(c: Context, titles: Set<String>) {
        prefs(c).edit()
            .putStringSet("seen", HashSet(titles))
            .putBoolean("initialized", true)
            .apply()
    }
}

/**
 * Menampilkan kartu perayaan saat sebuah pencapaian baru terbuka.
 * Pencapaian yang sudah terbuka sebelum fitur ini ada dianggap sudah dirayakan (tanpa pop-up).
 */
@Composable
fun AchievementCelebration(vm: HabitViewModel) {
    val context = LocalContext.current
    val state by vm.overview.collectAsStateWithLifecycle()
    var seen by remember { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(state) {
        val o = state ?: return@LaunchedEffect
        if (seen == null) {
            if (AchievementSeen.isInitialized(context)) {
                seen = AchievementSeen.seen(context)
            } else {
                val already = o.achievements.filter { it.unlocked }.map { it.title }.toSet()
                AchievementSeen.save(context, already)
                seen = already
            }
        }
    }

    val o = state
    val s = seen
    if (o == null || s == null) return
    val next = o.achievements.firstOrNull { it.unlocked && it.title !in s } ?: return

    CelebrationDialog(next) {
        val updated = s + next.title
        AchievementSeen.save(context, updated)
        seen = updated
    }
}

internal fun celebrationLine(title: String): String = when (title) {
    "Langkah pertama" -> "Awal yang baik. Semua kebiasaan besar dimulai dari satu centang."
    "10 centang" -> "Sepuluh langkah kecil sudah kamu kumpulkan."
    "100 centang" -> "Seratus kali kamu menepati janji pada dirimu sendiri."
    "500 centang" -> "Lima ratus langkah. Ini sudah bukan kebetulan, ini kebiasaan."
    "Streak 7 hari" -> "Seminggu penuh konsisten. Ritmemu mulai terbentuk."
    "Streak 30 hari" -> "Sebulan tanpa putus. Kamu layak bangga dengan dirimu."
    "Streak 100 hari" -> "Seratus hari. Kamu membuktikan bahwa kamu bisa diandalkan."
    "7 hari sempurna" -> "Tujuh hari tuntas semuanya. Kerja yang rapi."
    "30 hari sempurna" -> "Tiga puluh hari sempurna. Luar biasa."
    "Bangkit lagi" -> "Streakmu sempat putus, dan kamu kembali. Itu yang membuat konsistensi bertahan."
    "Bangkit 3 kali" -> "Tiga kali bangkit. Kamu tidak berhenti, kamu selalu kembali."
    else -> "Satu pencapaian baru terbuka. Terus lanjut, pelan tapi pasti."
}

@Composable
private fun CelebrationDialog(a: Achievement, onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(a.title) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        shown = true
    }
    val pop by animateFloatAsState(
        targetValue = if (shown) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "badgePop"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .scale(pop)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "\u2605",
                        fontSize = 34.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Pencapaian baru",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    a.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    celebrationLine(a.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Lanjut")
                }
                TextButton(
                    onClick = { ShareCard.share(context, a, celebrationLine(a.title)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bagikan sebagai gambar")
                }
            }
        }
    }
}
