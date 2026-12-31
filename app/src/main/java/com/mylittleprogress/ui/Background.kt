package com.mylittleprogress.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Latar seluruh aplikasi: gradasi vertikal yang sangat halus, dari warna latar tema
 * ke sedikit semburat hijau di bagian bawah. Statis, jadi tidak mengganggu dan hemat baterai.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val top = MaterialTheme.colorScheme.background
    val bottom = lerp(top, MaterialTheme.colorScheme.primary, 0.08f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, bottom)))
    ) {
        if (!rememberReduceMotion()) SlowGlow()
        Orbit3D()
        content()
    }
}

/**
 * Cahaya hijau samar yang bergeser sangat pelan. Dipakai hanya di layar kunci dan
 * pengenalan awal. Posisi dibaca saat menggambar, jadi tidak memicu komposisi ulang.
 */
@Composable
fun SlowGlow(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val t by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPos"
    )
    Canvas(modifier.fillMaxSize()) {
        val center = Offset(
            x = size.width * (0.3f + 0.4f * t),
            y = size.height * (0.30f + 0.12f * (1f - t))
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.20f), Color.Transparent),
                center = center,
                radius = size.width * 0.75f
            )
        )
    }
}

/** Cincin miring yang berputar pelan seperti giroskop. */
@Composable
private fun Orbit3D() {
    if (rememberReduceMotion()) return
    val color = MaterialTheme.colorScheme.primary
    val angle = rememberInfiniteTransition(label = "orbit").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "orbitAngle"
    )
    Box(Modifier.fillMaxSize()) {
        listOf(0f, 60f, 120f).forEach { start ->
            Canvas(
                Modifier.align(Alignment.TopEnd).offset(x = 70.dp, y = 40.dp).size(240.dp)
                    .graphicsLayer {
                        rotationX = 65f
                        rotationY = start
                        rotationZ = angle.value + start
                        cameraDistance = 14f * density
                    }
            ) {
                drawCircle(color.copy(alpha = 0.14f), style = Stroke(3.dp.toPx()))
                drawCircle(color.copy(alpha = 0.35f), 6.dp.toPx(), Offset(size.width / 2f, 0f))
            }
        }
    }
}
