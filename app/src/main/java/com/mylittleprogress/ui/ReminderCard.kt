package com.mylittleprogress.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.rememberCoroutineScope
import com.mylittleprogress.reminder.AlarmSettings
import com.mylittleprogress.reminder.HabitReminderScheduler
import com.mylittleprogress.reminder.ReminderScheduler
import com.mylittleprogress.reminder.WeeklySummarySettings
import com.mylittleprogress.reminder.WeeklySummaryScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.mylittleprogress.reminder.ReminderSettings
import com.mylittleprogress.reminder.ToneSettings
import com.mylittleprogress.reminder.Tones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(ReminderSettings.isEnabled(context)) }
    var weeklyEnabled by remember { mutableStateOf(WeeklySummarySettings.isEnabled(context)) }
    var hour by remember { mutableIntStateOf(ReminderSettings.hour(context)) }
    var minute by remember { mutableIntStateOf(ReminderSettings.minute(context)) }
    var showPicker by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    var loud by remember { mutableStateOf(AlarmSettings.isLoud(context)) }
    var toneId by remember { mutableStateOf(ToneSettings.selectedId(context)) }
    var showTones by remember { mutableStateOf(false) }
    var angry by remember { mutableStateOf(AlarmSettings.isAngry(context)) }
    val scope = rememberCoroutineScope()

    fun turnOn() {
        ReminderSettings.setEnabled(context, true)
        ReminderScheduler.schedule(context)
        enabled = true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) turnOn() else denied = true }

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Pengingat harian",
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showPicker = true }) {
                Text("%02d.%02d".format(hour, minute))
            }
            Switch(
                modifier = Modifier.semantics { contentDescription = "Pengingat harian" },
                checked = enabled,
                onCheckedChange = { on ->
                    if (!on) {
                        ReminderSettings.setEnabled(context, false)
                        ReminderScheduler.cancel(context)
                        enabled = false
                    } else if (
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        turnOn()
                    }
                }
            )
        }
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mode alarm (bunyi keras, layar penuh)",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                modifier = Modifier.semantics { contentDescription = "Mode alarm, bunyi keras layar penuh" },
                checked = loud,
                onCheckedChange = { on ->
                    loud = on
                    AlarmSettings.setLoud(context, on)
                    // Jadwalkan ulang supaya jenis alarmnya ikut berubah.
                    if (ReminderSettings.isEnabled(context)) ReminderScheduler.schedule(context)
                    scope.launch(Dispatchers.IO) {
                        runCatching { HabitReminderScheduler.scheduleAll(context) }
                    }
                }
            )
        }
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mode marah \uD83D\uDE21 (Nunas makin galak)",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                modifier = Modifier.semantics { contentDescription = "Mode marah" },
                checked = angry,
                onCheckedChange = { on ->
                    angry = on
                    AlarmSettings.setAngry(context, on)
                }
            )
        }
        // Android 14+: tanpa izin ini alarm tidak bisa tampil layar penuh.
        if (loud && Build.VERSION.SDK_INT >= 34 &&
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == false
        ) {
            TextButton(
                modifier = Modifier.padding(horizontal = 8.dp),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + context.packageName)
                            )
                        )
                    }
                }
            ) { Text("Izinkan alarm layar penuh") }
        }
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Nada alarm",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = { showTones = true }) {
                Text(Tones.byId(toneId)?.name ?: "Bawaan HP")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Ringkasan mingguan",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Rekap tiap Minggu pukul 20:00",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = weeklyEnabled,
                onCheckedChange = { on ->
                    weeklyEnabled = on
                    WeeklySummarySettings.setEnabled(context, on)
                    if (on) WeeklySummaryScheduler.schedule(context)
                    else WeeklySummaryScheduler.cancel(context)
                }
            )
        }
        if (enabled || weeklyEnabled || denied) {
            NotificationWarning(Modifier.padding(horizontal = 16.dp))
        }
    }

    if (showTones) {
        ToneDialog(
            selectedId = toneId,
            onSave = { id ->
                ToneSettings.select(context, id)
                toneId = id
                showTones = false
            },
            onDismiss = { showTones = false }
        )
    }

    if (showPicker) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true
        )
        GlassAlert(
            onDismissRequest = { showPicker = false },
            title = { Text("Jam pengingat") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    hour = state.hour
                    minute = state.minute
                    ReminderSettings.setTime(context, hour, minute)
                    if (enabled) ReminderScheduler.schedule(context)
                    showPicker = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        )
    }
}
