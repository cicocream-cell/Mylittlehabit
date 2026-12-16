package com.mylittleprogress

import java.time.LocalDate

object Motivation {

    enum class DayMood { START, PROGRESS, DONE, COMEBACK, REMINDER }

    fun moodFor(done: Int, total: Int, streakBroken: Boolean): DayMood {
        if (total == 0) return DayMood.START
        if (done >= total) return DayMood.DONE
        if (done > 0) return DayMood.PROGRESS
        if (streakBroken) return DayMood.COMEBACK
        return DayMood.START
    }

    fun quote(mood: DayMood, date: LocalDate, custom: List<String> = emptyList()): String {
        val pool = quotes.getValue(mood) + custom.filter { it.isNotBlank() }
        val shift = mood.ordinal.toLong().times(7L)
        val index = Math.floorMod(date.toEpochDay() + shift, pool.size.toLong()).toInt()
        return pool[index]
    }

    private val startQuotes = listOf(
        "Mulai dari yang paling kecil dulu.",
        "Satu centang sudah cukup untuk membuka hari ini.",
        "Tidak perlu sempurna, cukup mulai.",
        "Langkah kecil hari ini adalah bekal besok.",
        "Pelan-pelan juga tetap maju.",
        "Pilih satu kebiasaan termudah, lalu kerjakan sekarang.",
        "Hari baru, halaman baru. Kamu yang menulisnya.",
        "Dua menit pertama biasanya yang paling berat. Setelah itu mengalir.",
        "Kamu tidak harus siap, kamu hanya harus mulai.",
        "Kemajuan kecil yang rutin mengalahkan niat besar yang tertunda."
    )

    private val progressQuotes = listOf(
        "Sudah jalan, tinggal sedikit lagi.",
        "Bagus, kamu sudah melewati bagian tersulit, yaitu memulai.",
        "Setiap centang itu bukti kecil bahwa kamu bisa diandalkan.",
        "Sisanya tidak seberat kelihatannya. Lanjut satu lagi.",
        "Kamu sudah di tengah jalan, jangan berhenti sekarang.",
        "Ritmemu bagus. Pertahankan.",
        "Satu lagi, lalu tarik napas dan lihat hasilnya.",
        "Kemajuan hari ini sudah nyata. Tinggal disempurnakan.",
        "Tidak harus cepat, yang penting terus bergerak.",
        "Pelan tapi pasti, kamu sedang menuju garis akhir hari ini."
    )

    private val doneQuotes = listOf(
        "Hari ini tuntas. Istirahat yang enak.",
        "Semua tercentang. Bangga boleh, kok.",
        "Kamu menepati janji pada dirimu sendiri hari ini.",
        "Konsistensi dibangun dari hari seperti ini.",
        "Selesai semua. Besok kita lanjut dengan tenang.",
        "Hari yang bagus. Nikmati rasa lega ini.",
        "Kebiasaan baik sedang tumbuh, dan kamu yang merawatnya.",
        "Luar biasa. Langkah kecil hari ini jadi fondasi esok.",
        "Tidak ada yang tersisa. Saatnya santai.",
        "Terima kasih sudah peduli pada dirimu hari ini."
    )

    private val comebackQuotes = listOf(
        "Satu hari terlewat bukan akhir. Lanjut lagi hari ini.",
        "Berhenti sebentar itu manusiawi. Kembali itu keberanian.",
        "Streak boleh putus, kebiasaanmu tetap milikmu.",
        "Tidak perlu mengejar yang lalu. Mulai dari hari ini saja.",
        "Selamat datang kembali. Kita mulai lagi dari satu centang.",
        "Yang penting bukan tidak pernah jatuh, tapi mau berdiri lagi.",
        "Hari yang terlewat tidak menghapus usahamu sebelumnya.",
        "Tidak ada yang tertinggal. Kamu selalu bisa mulai ulang.",
        "Pelan-pelan saja, tanpa menyalahkan diri sendiri.",
        "Satu centang hari ini sudah cukup untuk memulai streak baru."
    )

    private val reminderQuotes = listOf(
        "Satu langkah kecil hari ini?",
        "Sebentar saja, yuk centang yang belum.",
        "Kebiasaanmu menunggu, tanpa terburu-buru.",
        "Waktunya check-in dengan dirimu sendiri.",
        "Sedikit lagi untuk menutup hari dengan baik.",
        "Kecil tapi berarti. Ayo selesaikan.",
        "Jangan lupa hadiahi dirimu satu centang.",
        "Hari ini masih ada waktu. Kamu pasti bisa.",
        "Konsisten itu pilihan kecil yang diulang. Pilih sekarang.",
        "Small steps, meaningful progress."
    )

    private val quotes: Map<DayMood, List<String>> = mapOf(
        DayMood.START to startQuotes,
        DayMood.PROGRESS to progressQuotes,
        DayMood.DONE to doneQuotes,
        DayMood.COMEBACK to comebackQuotes,
        DayMood.REMINDER to reminderQuotes
    )
}
