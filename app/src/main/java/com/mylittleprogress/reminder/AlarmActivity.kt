package com.mylittleprogress.reminder

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mylittleprogress.MainActivity
import com.mylittleprogress.ui.MyLittleProgressTheme

// Layar alarm penuh: tampil di atas layar kunci, bunyinya berasal dari notifikasi.
class AlarmActivity : ComponentActivity() {

    // Alarm lain masuk saat layar ini masih terbuka: muat ulang dengan isi yang baru.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val id = intent.getIntExtra(AlarmSupport.EXTRA_NOTIF_ID, -1)
        val text = intent.getStringExtra(AlarmSupport.EXTRA_TEXT) ?: ""
        val channel = intent.getStringExtra(AlarmSupport.EXTRA_CHANNEL) ?: AlarmSupport.CHANNEL_HABIT

        val level = intent.getIntExtra(AlarmSupport.EXTRA_LEVEL, 0)
        val mood = AlarmMood.of(level)

        setContent {
            MyLittleProgressTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(mood.color), contentColor = Color.White) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(mood.face, style = MaterialTheme.typography.displayLarge)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "My Little Progress",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = {
                                AlarmSupport.snooze(applicationContext, id, text, channel, level)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White, contentColor = Color.Black
                            )
                        ) { Text("Tunda ${AlarmSupport.SNOOZE_MINUTES} menit") }
                        Spacer(Modifier.height(24.dp))
                        Text(
                            "Ketuk di sini untuk membuka aplikasi",
                            modifier = Modifier.clickable {
                                AlarmSupport.stop(applicationContext, id)
                                startActivity(Intent(this@AlarmActivity, MainActivity::class.java))
                                finish()
                            }.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
