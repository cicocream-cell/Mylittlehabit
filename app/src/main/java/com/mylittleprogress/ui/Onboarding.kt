package com.mylittleprogress.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mylittleprogress.reminder.ReminderScheduler
import com.mylittleprogress.reminder.ReminderSettings
import kotlinx.coroutines.launch

/** Mengingat apakah pengenalan awal sudah dilihat. */
object OnboardingState {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("onboarding_prefs", Context.MODE_PRIVATE)

    fun setDone(c: Context) {
        prefs(c).edit().putBoolean("done", true).apply()
    }

    /**
     * Tampil hanya pada pemasangan baru. Pengguna lama yang memperbarui aplikasi
     * (waktu pembaruan jauh setelah waktu pasang pertama) tidak perlu melihatnya.
     */
    fun shouldShow(c: Context): Boolean {
        if (prefs(c).getBoolean("done", false)) return false
        return try {
            val info = c.packageManager.getPackageInfo(c.packageName, 0)
            info.lastUpdateTime - info.firstInstallTime < 60_000L
        } catch (e: Exception) {
            false
        }
    }
}

private class IntroPage(val symbol: String, val title: String, val body: String)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(pageCount = { 3 })
    val timeText = remember {
        "%02d.%02d".format(ReminderSettings.hour(context), ReminderSettings.minute(context))
    }
    val pages = remember(timeText) {
        listOf(
            IntroPage(
                "\u2713",
                "Langkah kecil, setiap hari",
                "Catat kebiasaan yang ingin kamu bangun. Tidak perlu sempurna, cukup konsisten sedikit demi sedikit."
            ),
            IntroPage(
                "\u2605",
                "Lihat kemajuanmu tumbuh",
                "Streak, ringkasan mingguan dan bulanan, serta pencapaian menemani prosesmu. Kalau sempat terputus, kamu selalu bisa bangkit lagi."
            ),
            IntroPage(
                timeText,
                "Mau diingatkan setiap hari?",
                "Pengingat harian akan muncul pukul $timeText. Jamnya bisa kamu ubah kapan saja di tab Atur. Datamu tersimpan di HP ini."
            )
        )
    }

    fun turnOn() {
        ReminderSettings.setEnabled(context, true)
        ReminderScheduler.schedule(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) turnOn()
        onFinish()
    }

    fun enableReminder() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            turnOn()
            onFinish()
        }
    }

    val last = pager.currentPage == 2

    AppBackground {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        SlowGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f)
            ) { index ->
                val page = pages[index]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            page.symbol,
                            fontSize = if (page.symbol.length > 1) 30.sp else 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(
                        page.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (i == pager.currentPage) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (last) enableReminder()
                    else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (last) "Aktifkan pengingat" else "Lanjut")
            }
            TextButton(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (last) "Nanti saja" else "Lewati")
            }
        }
    }
    }
}
