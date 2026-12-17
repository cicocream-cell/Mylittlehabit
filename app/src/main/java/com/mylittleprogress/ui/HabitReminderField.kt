package com.mylittleprogress.ui

import android.Manifest
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import android.provider.Settings
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

// Menit sejak tengah malam -> "07.30".
fun formatMinutes(minutes: Int): String = "%02d.%02d".format(minutes / 60, minutes % 60)

// Baris "Pengingat" di dialog tambah/ubah kebiasaan. minutes = -1 berarti tanpa pengingat.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeField(
    minutes: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (minutes >= 0) NotificationWarning()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Pengingat",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f)
        )
        if (minutes >= 0) {
            TextButton(onClick = { showPicker = true }) { Text(formatMinutes(minutes)) }
            TextButton(onClick = { onChange(-1) }) { Text("Hapus") }
        } else {
            TextButton(onClick = { showPicker = true }) { Text("Atur jam") }
        }
    }

    if (showPicker) {
        val start = if (minutes >= 0) minutes else 8 * 60
        val state = rememberTimePickerState(
            initialHour = start / 60,
            initialMinute = start % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Jam pengingat") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onChange(state.hour * 60 + state.minute)
                    showPicker = false
                    askNotificationPermission()
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        )
    }
}

// Peringatan bila notifikasi aplikasi mati, dengan jalan pintas ke pengaturan HP.
@Composable
fun NotificationWarning(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Diperiksa ulang setiap layar kembali aktif, misalnya sepulang dari pengaturan.
    val focused = LocalWindowInfo.current.isWindowFocused
    val allowed = remember(focused) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    if (allowed) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Notifikasi mati, jadi pengingat tidak akan muncul.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }) { Text("Buka pengaturan") }
    }
}
