package com.mylittleprogress

import android.app.Application
import android.content.Intent
import android.util.Log
import kotlin.system.exitProcess

// Menangkap crash dan menampilkannya di layar supaya penyebabnya bisa dibaca.
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            try {
                val trace = Log.getStackTraceString(e).take(8000)
                startActivity(
                    Intent(this, CrashActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        .putExtra("trace", trace)
                )
                Thread.sleep(800)
            } catch (_: Throwable) {
            }
            android.os.Process.killProcess(android.os.Process.myPid())
            exitProcess(10)
        }
    }
}
