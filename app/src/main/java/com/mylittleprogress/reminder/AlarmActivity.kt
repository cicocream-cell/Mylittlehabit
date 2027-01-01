package com.mylittleprogress.reminder

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

        val angry = AlarmSettings.isAngry(applicationContext)
        val level = intent.getIntExtra(AlarmSupport.EXTRA_LEVEL, 0)
        val shown = if (angry) level else 0

        setContent {
            MyLittleProgressTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val motion = rememberInfiniteTransition(label = "marah")
                    val shake by motion.animateFloat(
                        initialValue = -4f * shown, targetValue = 4f * shown,
                        animationSpec = infiniteRepeatable(tween(110), RepeatMode.Reverse),
                        label = "goyang"
                    )
                    val pulse by motion.animateFloat(
                        initialValue = 0.08f, targetValue = 0.35f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "denyut"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (shown >= 2) Color(0xFFD32F2F).copy(alpha = pulse) else Color.Transparent)
                            .verticalScroll(rememberScrollState())
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(Pedas.mascot(shown)),
                            contentDescription = "Maskot Nunas",
                            modifier = Modifier.size(260.dp).graphicsLayer {
                                rotationZ = shake
                                if (shown >= 2) {
                                    scaleX = 1f + pulse / 3
                                    scaleY = 1f + pulse / 3
                                }
                            }
                        )
                        Spacer(Modifier.height(24.dp))
                        Text(
                            Pedas.title(shown),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            Pedas.line(shown, id),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = {
                                AlarmSupport.stop(applicationContext, id)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Matikan") }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                AlarmSupport.snooze(applicationContext, id, text, channel, level)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Tunda ${AlarmSupport.SNOOZE_MINUTES} menit") }
                    }
                }
            }
        }
    }
}
