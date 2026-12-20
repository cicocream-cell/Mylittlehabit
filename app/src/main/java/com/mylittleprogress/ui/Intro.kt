package com.mylittleprogress.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Layar saat aplikasi terkunci. Logo dan nama muncul dengan animasi halus,
 * sementara permintaan sidik jari ditunda sebentar oleh MainActivity.
 * Tombol "Buka kunci" muncul belakangan sebagai cadangan kalau verifikasi dibatalkan.
 */
@Composable
fun LockedIntro(onUnlock: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
        delay(1200)
        showButton = true
    }

    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "lockScale"
    )
    val appear by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "lockAppear"
    )
    val buttonAlpha by animateFloatAsState(
        targetValue = if (showButton) 1f else 0f,
        animationSpec = tween(400),
        label = "lockButton"
    )
    val pulse by rememberInfiniteTransition(label = "lockPulse").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lockPulseAlpha"
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        SlowGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = appear
                    }
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "\u2713",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "My Little Progress",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.graphicsLayer { alpha = appear }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Aplikasi terkunci",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { alpha = appear * pulse }
            )
            Spacer(Modifier.height(24.dp))
            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                Button(
                    onClick = onUnlock,
                    enabled = showButton,
                    modifier = Modifier.graphicsLayer { alpha = buttonAlpha }
                ) {
                    Text("Buka kunci")
                }
            }
        }
    }
}

/**
 * Isi aplikasi memudar masuk dan naik sedikit saat pertama tampil,
 * supaya tidak terasa muncul tiba-tiba. Tidak diputar ulang saat layar diputar.
 */
@Composable
fun RevealOnStart(content: @Composable () -> Unit) {
    var reveal by rememberSaveable { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (reveal) 1f else 0f,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "reveal"
    )
    LaunchedEffect(Unit) { reveal = true }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 24.dp.toPx()
            }
    ) {
        content()
    }
}
