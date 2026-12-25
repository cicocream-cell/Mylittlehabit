package com.mylittleprogress.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mylittleprogress.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Logo "My Little Progress" versi 9B (Titanium Tajam) dengan efek kilau logam
 * dan cincin bingkai halus yang menyala saat animasi pembuka.
 */
@Composable
fun ProgressSproutLogo(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    shimmerProgress: Float = -1f,
    ringProgress: Float = 1f
) {
    val cornerFraction = 0.22f
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val glowColor = Color(0xFFD8DEE4).copy(alpha = 0.22f)

    Box(
        modifier = modifier.size(size + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        // Bingkai cahaya halus & cincin luar beranimasi
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val glowRadius = w * 0.48f
            drawCircle(
                color = glowColor,
                radius = glowRadius,
                center = Offset(cx, cy)
            )

            val pad = 3.dp.toPx()
            val ringStroke = 2.dp.toPx()
            val clampedRing = ringProgress.coerceIn(0f, 1f)
            if (clampedRing > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clampedRing,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2f, h - pad * 2f),
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )
            }
        }

        // Gambar logo 9B Titanium Tajam
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size * cornerFraction))
        ) {
            Image(
                painter = painterResource(id = R.drawable.splash_logo_9b),
                contentDescription = "Logo My Little Progress",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Sapuan kilau logam diagonal saat splash berlangsung
            if (shimmerProgress in 0f..1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val xOffset = (shimmerProgress * 2.2f - 0.6f) * w
                    val shimmerBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        start = Offset(xOffset - w * 0.32f, 0f),
                        end = Offset(xOffset + w * 0.32f, h)
                    )
                    drawRoundRect(
                        brush = shimmerBrush,
                        cornerRadius = CornerRadius(w * cornerFraction, w * cornerFraction)
                    )
                }
            }
        }
    }
}

/**
 * Animasi pembuka saat aplikasi baru dijalankan (~1,5 detik).
 * Bisa diketuk kapan saja untuk langsung masuk.
 */
@Composable
fun StartupSplash(onFinish: () -> Unit) {
    val badgeScale = remember { Animatable(0.68f) }
    val ringProgress = remember { Animatable(0f) }
    val shimmerProgress = remember { Animatable(-0.1f) }
    val textAlpha = remember { Animatable(0f) }
    val textShift = remember { Animatable(18f) }
    val exitAlpha = remember { Animatable(1f) }
    var finishing by remember { mutableStateOf(false) }

    val finishNow: () -> Unit = {
        if (!finishing) {
            finishing = true
            onFinish()
        }
    }

    LaunchedEffect(Unit) {
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(320)
            shimmerProgress.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(360)
            textAlpha.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360)
            textShift.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
        delay(1280)
        if (!finishing) {
            exitAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
            finishNow()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = finishNow
            ),
        color = MaterialTheme.colorScheme.background
    ) {
        SlowGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProgressSproutLogo(
                size = 116.dp,
                shimmerProgress = shimmerProgress.value,
                ringProgress = ringProgress.value,
                modifier = Modifier.graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                }
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "My Little Progress",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textShift.value.dp.toPx()
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Langkah kecil setiap hari",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textShift.value.dp.toPx()
                }
            )
        }
    }
}

/**
 * Layar saat aplikasi terkunci. Logo 9B Titanium Tajam dan nama muncul dengan animasi halus,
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
            ProgressSproutLogo(
                size = 104.dp,
                ringProgress = appear,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = appear
                }
            )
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
