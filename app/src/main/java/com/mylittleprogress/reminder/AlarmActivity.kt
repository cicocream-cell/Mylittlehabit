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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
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

        val accent = Color(
            when (shown) {
                0 -> 0xFF72D6A0
                1 -> 0xFFF2D164
                2 -> 0xFFFF9D57
                else -> 0xFFF45D5D
            }
        )

        setContent {
            MyLittleProgressTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val motion = rememberInfiniteTransition(label = "nunas")
                    val bob by motion.animateFloat(
                        initialValue = -1f, targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            tween(if (shown == 3) 140 else 1400), RepeatMode.Reverse
                        ),
                        label = "gerak"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                                )
                            )
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 28.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(Pedas.mascot(shown)),
                            contentDescription = "Maskot Nunas",
                            modifier = Modifier.size(260.dp).graphicsLayer {
                                if (shown == 3) rotationZ = bob * 5f
                                else translationY = bob * 8.dp.toPx()
                            }
                        )
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            Pedas.line(shown, id),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(40.dp))
                        Button(
                            onClick = {
                                AlarmSupport.stop(applicationContext, id)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text("Matikan") }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                AlarmSupport.snooze(applicationContext, id, text, channel, level)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("Tunda ${AlarmSupport.SNOOZE_MINUTES} menit") }
                    }
                }
            }
        }
    }
}
