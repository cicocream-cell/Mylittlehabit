package com.mylittleprogress.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.mylittleprogress.AppLock

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun LockCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var enabled by remember { mutableStateOf(AppLock.isEnabled(context)) }
    var message by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth().flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Kunci aplikasi", fontWeight = FontWeight.Bold)
                    Text(
                        "Minta sidik jari, wajah, atau PIN HP setiap aplikasi dibuka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    modifier = Modifier.semantics { contentDescription = "Kunci aplikasi" },
                    checked = enabled,
                    onCheckedChange = { want ->
                        if (activity == null) {
                            message = "Tidak bisa membuka verifikasi di layar ini."
                        } else if (!AppLock.isAvailable(context)) {
                            message = "Atur kunci layar (PIN, pola, atau sidik jari) di pengaturan HP dulu."
                        } else {
                            AppLock.authenticate(
                                activity = activity,
                                title = if (want) "Aktifkan kunci aplikasi" else "Matikan kunci aplikasi",
                                onSuccess = {
                                    AppLock.setEnabled(context, want)
                                    enabled = want
                                    message = null
                                }
                            )
                        }
                    }
                )
            }
            val m = message
            if (m != null) {
                Text(
                    m,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
