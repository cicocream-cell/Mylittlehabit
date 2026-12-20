package com.mylittleprogress

import android.app.Activity
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

// Layar sederhana (tanpa Compose) untuk menampilkan penyebab crash.
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent.getStringExtra("trace") ?: "(tidak ada keterangan)"
        val text = TextView(this).apply {
            this.text = "My Little Progress berhenti.\nScreenshot layar ini lalu kirim ke Claude.\n\n$trace"
            textSize = 11f
            setTextIsSelectable(true)
            setPadding(32, 140, 32, 48)
        }
        setContentView(ScrollView(this).apply { addView(text) })
    }
}
