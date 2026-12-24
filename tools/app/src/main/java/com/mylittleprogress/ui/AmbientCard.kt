package com.mylittleprogress.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mylittleprogress.R
import kotlinx.coroutines.delay

private class AmbientSound(val id: String, val name: String, val resId: Int)

// Berkasnya dibuat oleh tools/generate_ambient.py.
private val ambientSounds = listOf(
    AmbientSound("hujan", "Hujan", R.raw.amb_hujan),
    AmbientSound("ombak", "Ombak", R.raw.amb_ombak),
    AmbientSound("hutan", "Hutan", R.raw.amb_hutan),
    AmbientSound("api", "Api unggun", R.raw.amb_api),
    AmbientSound("malam", "Malam", R.raw.amb_malam)
)

private class AmbientPlayer {
    private var player: MediaPlayer? = null

    fun start(context: Context, sound: AmbientSound): Boolean {
        stop()
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                context.resources.openRawResourceFd(sound.resId).use { fd ->
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()
        return player != null
    }

    fun setVolume(volume: Float) {
        runCatching { player?.setVolume(volume, volume) }
    }

    fun stop() {
        player?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        player = null
    }
}

/**
 * Suara latar untuk menulis catatan atau menenangkan diri. Berhenti sendiri saat
 * waktunya habis, dan juga saat aplikasi ditutup atau pindah ke latar belakang.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember { AmbientPlayer() }
    var soundId by rememberSaveable { mutableStateOf(ambientSounds.first().id) }
    var minutes by rememberSaveable { mutableIntStateOf(20) }
    var playing by remember { mutableStateOf(false) }
    var remaining by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                playing = false
                player.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.stop()
        }
    }

    // Memutar, atau mengganti suara saat sedang berputar.
    LaunchedEffect(playing, soundId) {
        if (playing) {
            val sound = ambientSounds.first { it.id == soundId }
            if (!player.start(context, sound)) {
                failed = true
                playing = false
            }
        } else {
            player.stop()
        }
    }

    // Hitung mundur. Tiga detik terakhir volume turun pelan.
    LaunchedEffect(playing) {
        if (playing) {
            var left = minutes * 60
            while (left > 0) {
                remaining = left
                if (left <= 3) player.setVolume(left / 3f)
                delay(1_000)
                left--
            }
            playing = false
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Waktu tenang", fontWeight = FontWeight.Bold)
            Text(
                "Suara latar untuk menulis catatan atau menenangkan diri. Berhenti sendiri " +
                    "saat waktunya habis atau aplikasi ditutup.",
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ambientSounds.forEach { s ->
                    FilterChip(
                        selected = soundId == s.id,
                        onClick = { soundId = s.id },
                        label = { Text(s.name) }
                    )
                }
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 20, 30).forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        onClick = { minutes = m },
                        enabled = !playing,
                        label = { Text("$m mnt") }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        playing -> "Sisa %d.%02d".format(remaining / 60, remaining % 60)
                        failed -> "Suara tidak bisa diputar"
                        else -> ""
                    },
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.primary
                )
                Button(onClick = {
                    failed = false
                    if (!playing) remaining = minutes * 60
                    playing = !playing
                }) { Text(if (playing) "Berhenti" else "Mulai") }
            }
        }
    }
}
