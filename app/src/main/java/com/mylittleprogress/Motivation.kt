package com.mylittleprogress

import java.time.LocalDate

object Motivation {

    enum class DayMood { START, PROGRESS, DONE, COMEBACK, REMINDER }

    fun moodFor(done: Int, total: Int, streakBroken: Boolean): DayMood = when {
        total == 0 -> DayMood.START
        done >= total -> DayMood.DONE
        done > 0 -> DayMood.PROGRESS
        streakBroken -> DayMood.COMEBACK
        else -> DayMood.START
    }

    fun quote(mood: DayMood, date: LocalDate, custom: List<String> = emptyList()): String {
        val pool = quotes.getValue(mood) + custom.filter { it.isNotBlank() }
        val index = Math.floorMod(date.toEpochDay() + mood.ordinal * 7L, pool.size.toLong()).toInt()
        return pool[index]
    }

    private val quotes: Map<DayMood, List<String>> = mapOf(

        DayMood.START to listOf(
            "Mulai dari yang paling kecil dulu.",
            "Satu centang sudah cukup untuk membuka hari ini.",
            "Tidak perlu sempurna, cukup mulai.",
            "Langkah kecil hari ini adalah bekal besok.",
            "Pelan-pelan juga tetap maju.",
            "Pilih satu kebiasaan termudah, lalu kerjakan sekarang.",
            "Hari baru, halaman baru. Kamu yang menulisnya.",
            "Dua menit pertama biasanya yang paling berat. Setelah itu mengalir.",
            "Kamu tidak harus siap, kamu hanya harus m
