package com.mylittleprogress.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/** Efek suara yang dibuat langsung di aplikasi, tanpa berkas audio. */
internal object Sfx {
    private const val RATE = 44100

    fun enabled(context: Context) =
        context.getSharedPreferences("sfx", Context.MODE_PRIVATE).getBoolean("on", true)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences("sfx", Context.MODE_PRIVATE).edit().putBoolean("on", on).apply()
    }

    /** Denting lembut saat kartu tahunan diketuk. */
    val chime: ShortArray by lazy {
        val out = FloatArray(RATE * 7 / 10)
        bell(out, 0f, 1318.5f, 0.22f, 7f)
        bell(out, 0.07f, 1975.5f, 0.16f, 7f)
        pcm(out)
    }

    /** Selaras dengan animasi hadiah: desing, gemuruh, letupan, lalu fanfare. */
    val fanfare: ShortArray by lazy {
        val out = FloatArray(RATE * 43 / 10)
        val random = Random(3)
        // Desing naik saat kotak berputar masuk.
        var phase = 0.0
        for (i in 0 until RATE * 13 / 10) {
            val p = i / (RATE * 1.3f)
            phase += 2 * PI * (180 + 620 * p * p) / RATE
            out[i] += (sin(phase) * 0.12 * sin(PI * p)).toFloat()
        }
        // Gemuruh drum yang makin rapat sebelum terbuka.
        var at = 1.25f
        var gap = 0.09f
        while (at < 2.0f) {
            noise(out, random, at, 0.16f * (at - 0.9f), 55f)
            at += gap
            gap = (gap * 0.88f).coerceAtLeast(0.035f)
        }
        // Letupan.
        noise(out, random, 2.02f, 0.5f, 14f)
        bell(out, 2.02f, 130.8f, 0.4f, 5f)
        // Fanfare C mayor.
        listOf(523.25f, 659.25f, 783.99f, 1046.5f).forEachIndexed { i, f ->
            bell(out, 2.15f + i * 0.13f, f, 0.2f, 3.5f)
        }
        listOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f).forEach { f ->
            bell(out, 2.75f, f, 0.13f, 2f)
        }
        repeat(18) {
            bell(out, 2.8f + random.nextFloat() * 1.1f, 2000f + random.nextFloat() * 2200f, 0.05f, 12f)
        }
        pcm(out)
    }

    private val check: ShortArray by lazy {
        val out = FloatArray(RATE * 35 / 100)
        bell(out, 0f, 880f, 0.14f, 16f)
        bell(out, 0.06f, 1318.5f, 0.16f, 13f)
        pcm(out)
    }

    private val uncheck: ShortArray by lazy {
        val out = FloatArray(RATE / 5)
        bell(out, 0f, 523.25f, 0.11f, 22f)
        pcm(out)
    }

    // Tetap berbunyi walau kartunya langsung pindah atau tersaring setelah dicentang.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun tick(context: Context, done: Boolean) {
        val app = context.applicationContext
        scope.launch { play(app, if (done) check else uncheck) }
    }

    private val tapSound: ShortArray by lazy {
        val out = FloatArray(RATE / 10)
        bell(out, 0f, 1046.5f, 0.09f, 40f)
        pcm(out)
    }

    fun tap(context: Context) {
        val app = context.applicationContext
        scope.launch { play(app, tapSound) }
    }

    private fun bell(out: FloatArray, start: Float, freq: Float, volume: Float, decay: Float) {
        val from = (start * RATE).toInt()
        for (i in from until out.size) {
            val t = (i - from) / RATE.toFloat()
            val envelope = exp(-decay * t) * (t * 200f).coerceAtMost(1f)
            if (t > 0.05f && envelope < 0.002f) break
            val w = 2 * PI * freq * t
            out[i] += ((sin(w) + 0.3 * sin(2 * w) + 0.12 * sin(3 * w)) * volume * envelope).toFloat()
        }
    }

    private fun noise(out: FloatArray, random: Random, start: Float, volume: Float, decay: Float) {
        val from = (start * RATE).toInt()
        for (i in from until out.size) {
            val t = (i - from) / RATE.toFloat()
            val envelope = exp(-decay * t)
            if (envelope < 0.002f) break
            out[i] += (random.nextFloat() * 2f - 1f) * volume * envelope
        }
    }

    private fun pcm(out: FloatArray) = ShortArray(out.size) { i ->
        val tail = ((out.size - i) / 2000f).coerceAtMost(1f)
        (out[i].coerceIn(-1f, 1f) * tail * 28000f).toInt().toShort()
    }

    /** Diam bila suara dimatikan atau HP dalam mode senyap/getar. */
    suspend fun play(context: Context, data: ShortArray) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (!enabled(context) || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.size * 2)
                .build()
        }.getOrNull() ?: return
        try {
            track.write(data, 0, data.size)
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                track.play()
                delay(data.size * 1000L / RATE + 100)
            }
        } finally {
            track.release()
        }
    }
}
