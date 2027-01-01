package com.mylittleprogress.ui

import android.util.Log
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mylittleprogress.UpdateInfo
import com.mylittleprogress.checkForUpdate
import kotlinx.coroutines.launch

private const val REPO_URL = "https://github.com/cicocream-cell/MyLittleProgress-rilis/releases/latest"

/** Judul kecil untuk mengelompokkan kartu di tab Atur. */
@Composable
fun SettingsLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 4.dp, top = 4.dp)
            .semantics { heading() }
    )
}

@Composable
fun AboutCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            Log.w("AboutCard", "Gagal membaca versionName", e)
            ""
        }
    }
    var showIntro by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }

    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Log.w("AboutCard", "Gagal membuka tautan: $url", e)
            status = "Tidak ada aplikasi untuk membuka tautan ini."
        }
    }

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "My Little Progress",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            )
            if (version.isNotBlank()) {
                Text(
                    "Versi $version",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Catat langkah kecilmu setiap hari dan rayakan kemajuannya.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Datamu tersimpan di HP ini. Aplikasi hanya memakai internet untuk memeriksa pembaruan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "\u00A9 2027 Demzal. Hak cipta dilindungi. Dilarang menyalin atau menyebarkan ulang tanpa izin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Unduh resmi (Android):\ngithub.com/cicocream-cell/MyLittleProgress-rilis/releases/latest\n\n" +
                    "Ketuk app-release.apk, lalu pasang. Jika muncul peringatan, izinkan pemasangan dari browser. " +
                    "Kalau ada versi baru, aplikasi akan memberi tahu saat dibuka (perlu internet). " +
                    "Untuk memperbarui, jangan hapus aplikasi lama agar datamu tidak hilang.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !checking && version.isNotBlank(),
                    onClick = {
                        checking = true
                        status = null
                        update = null
                        scope.launch {
                            val found = checkForUpdate(version)
                            update = found
                            status = if (found == null) {
                                "Kamu sudah memakai versi terbaru, atau HP sedang tidak terhubung ke internet."
                            } else {
                                "Versi ${found.version} sudah tersedia."
                            }
                            checking = false
                        }
                    }
                ) {
                    Text(if (checking) "Memeriksa..." else "Cek pembaruan")
                }
                TextButton(onClick = { open(REPO_URL) }) { Text("Halaman unduhan") }
            }
            TextButton(onClick = { showIntro = true }) { Text("Lihat pengenalan aplikasi") }
            status?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            update?.let { info ->
                Spacer(Modifier.height(8.dp))
                Button(onClick = { open(info.pageUrl) }) { Text("Unduh versi ${info.version}") }
            }
        }
    }

    if (showIntro) {
        Dialog(
            onDismissRequest = { showIntro = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            OnboardingScreen(onFinish = { showIntro = false })
        }
    }
}
