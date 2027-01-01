package com.mylittleprogress.reminder

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.mylittleprogress.R

data class Tone(val id: String, val name: String, val group: String, val resId: Int)

// Nada alarm bawaan aplikasi. Berkasnya dibuat oleh tools/generate_assets.py.
object Tones {
    const val DEFAULT_ID = "default"

    val all: List<Tone> = listOf(
        Tone("embun", "Embun Pagi", "Lembut", R.raw.tone_embun),
        Tone("kotak_musik", "Kotak Musik", "Lembut", R.raw.tone_kotak_musik),
        Tone("fajar", "Fajar", "Lembut", R.raw.tone_fajar),
        Tone("kabut", "Kabut", "Lembut", R.raw.tone_kabut),
        Tone("senandung", "Senandung", "Lembut", R.raw.tone_senandung),

        Tone("langkah", "Langkah Ceria", "Semangat", R.raw.tone_langkah),
        Tone("mentari", "Mentari", "Semangat", R.raw.tone_mentari),
        Tone("lonjakan", "Lonjakan", "Semangat", R.raw.tone_lonjakan),
        Tone("pasar", "Pasar Pagi", "Semangat", R.raw.tone_pasar),
        Tone("terbang", "Terbang", "Semangat", R.raw.tone_terbang),

        Tone("danau", "Danau", "Tenang", R.raw.tone_danau),
        Tone("malam", "Malam Teduh", "Tenang", R.raw.tone_malam),
        Tone("hujan", "Hujan Tipis", "Tenang", R.raw.tone_hujan),
        Tone("bintang", "Bintang", "Tenang", R.raw.tone_bintang),
        Tone("napas", "Napas", "Tenang", R.raw.tone_napas)
    )

    fun byId(id: String?): Tone? = all.firstOrNull { it.id == id }
}

object ToneSettings {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE)

    fun selectedId(c: Context): String =
        prefs(c).getString("tone", Tones.DEFAULT_ID) ?: Tones.DEFAULT_ID

    fun select(c: Context, id: String) {
        prefs(c).edit().putString("tone", id).apply()
    }

    /** Nada terpilih, atau null kalau memakai bunyi bawaan HP. */
    fun selected(c: Context): Tone? = Tones.byId(selectedId(c))

    fun soundUri(c: Context): Uri? {
        val tone = selected(c)
        return if (tone != null) {
            // Pakai nama berkas: nomor resource bisa berubah tiap versi aplikasi.
            Uri.parse("android.resource://${c.packageName}/raw/tone_${tone.id}")
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    /**
     * Bunyi sebuah channel notifikasi tidak bisa diubah setelah dibuat, jadi tiap nada
     * memakai channel sendiri. Bunyi bawaan HP tetap memakai channel aslinya.
     */
    fun channelFor(c: Context, base: String): String {
        val tone = selected(c) ?: return base
        return "${base}_${tone.id}_v2"
    }
}
