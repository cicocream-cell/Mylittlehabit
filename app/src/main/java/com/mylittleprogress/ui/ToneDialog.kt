package com.mylittleprogress.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mylittleprogress.reminder.Tone
import com.mylittleprogress.reminder.Tones
import kotlinx.coroutines.delay

private class PreviewPlayer {
    private var player: MediaPlayer? = null

    fun play(context: Context, tone: Tone, onDone: () -> Unit) {
        stop()
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                context.resources.openRawResourceFd(tone.resId).use { fd ->
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
                setOnCompletionListener { onDone() }
                prepare()
                start()
            }
        }.getOrNull()
        if (player == null) onDone()
    }

    fun stop() {
        player?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        player = null
    }
}

@Composable
fun ToneDialog(selectedId: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val player = remember { PreviewPlayer() }
    var current by remember { mutableStateOf(selectedId) }
    var playingId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) { onDispose { player.stop() } }

    // Pratinjau berhenti sendiri setelah 8 detik.
    LaunchedEffect(playingId) {
        if (playingId != null) {
            delay(8_000)
            player.stop()
            playingId = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nada alarm") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                ToneRow(
                    name = "Bawaan HP",
                    selected = current == Tones.DEFAULT_ID,
                    playing = false,
                    onSelect = { current = Tones.DEFAULT_ID },
                    onPlay = null
                )
                Tones.all.groupBy { it.group }.forEach { (group, tones) ->
                    Text(
                        group,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    tones.forEach { tone ->
                        val playing = playingId == tone.id
                        ToneRow(
                            name = tone.name,
                            selected = current == tone.id,
                            playing = playing,
                            onSelect = { current = tone.id },
                            onPlay = {
                                if (playing) {
                                    player.stop()
                                    playingId = null
                                } else {
                                    current = tone.id
                                    playingId = tone.id
                                    player.play(context, tone) { playingId = null }
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                player.stop()
                onSave(current)
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ToneRow(
    name: String,
    selected: Boolean,
    playing: Boolean,
    onSelect: () -> Unit,
    onPlay: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(name, modifier = Modifier.weight(1f).padding(start = 8.dp))
        if (onPlay != null) {
            TextButton(
                onClick = onPlay,
                modifier = Modifier.semantics {
                    contentDescription = (if (playing) "Hentikan " else "Putar ") + name
                }
            ) { Text(if (playing) "Stop" else "Putar") }
        }
    }
}
