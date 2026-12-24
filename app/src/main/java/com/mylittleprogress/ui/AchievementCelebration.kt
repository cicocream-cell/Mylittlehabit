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

private val celebrationPools: Map<String, List<String>> = mapOf(
    "Langkah pertama" to listOf(
        "Awal yang baik. Semua kebiasaan besar dimulai dari satu centang.",
        "Satu centang pertama sudah kamu ambil. Itu bagian yang paling sulit.",
        "Kamu sudah mulai, dan itu lebih dari yang kebanyakan orang lakukan.",
        "Halaman pertama selesai ditulis. Sisanya tinggal dilanjutkan.",
        "Langkah pertama selalu terasa kecil, tapi dari sinilah semuanya tumbuh."
    ),
    "10 centang" to listOf(
        "Sepuluh langkah kecil sudah kamu kumpulkan.",
        "Sepuluh kali kamu memilih untuk hadir. Mulai terasa nyata.",
        "Angkanya kecil, tapi artinya besar: kamu tidak berhenti di hari pertama.",
        "Sepuluh centang. Fondasimu mulai terbentuk.",
        "Sudah sepuluh kali kamu menepati janji pada dirimu sendiri."
    ),
    "100 centang" to listOf(
        "Seratus kali kamu menepati janji pada dirimu sendiri.",
        "Seratus centang. Bukan soal cepat, tapi soal terus kembali.",
        "Seratus langkah kecil kini jadi jejak yang bisa kamu lihat.",
        "Angka seratus ini dibangun dari hari-hari biasa yang kamu pilih untuk dijalani.",
        "Seratus kali kamu berusaha. Itu layak dirayakan."
    ),
    "500 centang" to listOf(
        "Lima ratus langkah. Ini sudah bukan kebetulan, ini kebiasaan.",
        "Lima ratus centang berarti lima ratus keputusan kecil yang kamu ambil sendiri.",
        "Perjalananmu sudah jauh. Lihat ke belakang sebentar, lalu lanjutkan.",
        "Konsistensi sebanyak ini hanya datang dari kesabaran. Hebat.",
        "Lima ratus kali kamu hadir untuk dirimu sendiri."
    ),
    "Streak 7 hari" to listOf(
        "Seminggu penuh konsisten. Ritmemu mulai terbentuk.",
        "Tujuh hari berturut-turut. Kebiasaan ini mulai punya tempat di harimu.",
        "Satu minggu tanpa putus. Pertahankan pelan-pelan.",
        "Tujuh hari, tujuh keputusan yang sama. Itu kekuatan yang tenang.",
        "Seminggu sudah terlewati dengan baik. Besok kita lanjut lagi."
    ),
    "Streak 30 hari" to listOf(
        "Sebulan tanpa putus. Kamu layak bangga dengan dirimu.",
        "Tiga puluh hari. Yang tadinya usaha kini mulai jadi bagian dari dirimu.",
        "Satu bulan penuh. Ini bukti bahwa kamu bisa diandalkan.",
        "Tiga puluh hari berturut-turut, tanpa perlu sempurna, hanya perlu hadir.",
        "Sebulan konsisten. Kebiasaan ini sudah punya akar."
    ),
    "Streak 100 hari" to listOf(
        "Seratus hari. Kamu membuktikan bahwa kamu bisa diandalkan.",
        "Seratus hari berturut-turut. Ini sudah jadi bagian dari dirimu.",
        "Lebih dari tiga bulan kamu menjaga satu kebiasaan. Luar biasa.",
        "Seratus hari tanpa putus adalah hasil dari kesabaran yang diulang.",
        "Banyak yang memulai, sedikit yang sampai seratus hari. Kamu sampai."
    ),
    "7 hari sempurna" to listOf(
        "Tujuh hari tuntas semuanya. Kerja yang rapi.",
        "Tujuh hari ketika tidak ada yang tertinggal. Rapi sekali.",
        "Tujuh hari sempurna. Kamu menyelesaikan semua yang kamu rencanakan.",
        "Tujuh kali kamu menutup hari dengan semua tercentang.",
        "Hari-hari tanpa sisa itu mulai bertambah. Pertahankan ritmenya."
    ),
    "30 hari sempurna" to listOf(
        "Tiga puluh hari sempurna. Luar biasa.",
        "Tiga puluh hari kamu menutup dengan semua tercentang. Itu disiplin yang tenang.",
        "Tiga puluh kali kamu menyelesaikan semuanya. Hebat.",
        "Hari-hari sempurna ini dibangun satu per satu. Kamu sudah sampai tiga puluh.",
        "Tiga puluh hari tuntas. Kamu merawat dirimu dengan sungguh-sungguh."
    ),
    "Bangkit lagi" to listOf(
        "Streakmu sempat putus, dan kamu kembali. Itu yang membuat konsistensi bertahan.",
        "Jatuh itu wajar. Kamu memilih bangkit, dan itu yang terpenting.",
        "Kamu kembali setelah berhenti. Itu keberanian kecil yang sering terlupa.",
        "Streak yang putus tidak menghapus usahamu. Kamu membangunnya lagi.",
        "Bangkit lagi itu tidak mudah. Kamu melakukannya."
    ),
    "Bangkit 3 kali" to listOf(
        "Tiga kali bangkit. Kamu tidak berhenti, kamu selalu kembali.",
        "Tiga kali jatuh, tiga kali kembali. Itu ketangguhan.",
        "Kamu sudah tiga kali membuktikan bahwa berhenti sebentar bukan akhir.",
        "Kembali lagi dan lagi, itu yang membedakan. Hebat.",
        "Tiga kali bangkit berarti kamu benar-benar tidak menyerah."
    )
)

private val genericLines = listOf(
    "Satu pencapaian baru terbuka. Terus lanjut, pelan tapi pasti.",
    "Pencapaian baru untukmu. Langkah kecil yang konsisten memang berarti.",
    "Kamu membuka satu pencapaian lagi. Nikmati prosesnya."
)

/** Memilih kalimat apresiasi acak, dan tidak sama dengan yang terakhir dipakai untuk pencapaian itu. */
internal fun celebrationLine(context: Context, title: String): String {
    val pool = celebrationPools[title] ?: genericLines
    val prefs = context.applicationContext
        .getSharedPreferences("achievement_prefs", Context.MODE_PRIVATE)
    val key = "line_$title"
    val last = prefs.getInt(key, -1)
    val choices = pool.indices.filter { it != last }.ifEmpty { pool.indices.toList() }
    val index = choices.random()
    prefs.edit().putInt(key, index).apply()
    return pool[index]
}

@Composable
private fun CelebrationDialog(a: Achievement, onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val line = remember(a.title) { celebrationLine(context, a.title) }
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
                                if (badgeArtRes(a.title) != null) {
                    BadgeArt(a.title, true, Modifier.size(150.dp).scale(pop))
                } else {
                                    if (badgeArtRes(a.title) != null) {
                    BadgeArt(a.title, true, Modifier.size(150.dp).scale(pop))
                } else {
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
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Lanjut")
                }
                TextButton(
                    onClick = { ShareCard.share(context, a, line) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bagikan sebagai gambar")
                }
            }
        }
    }
}
