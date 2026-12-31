package com.mylittleprogress.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Gold = Color(0xFFFFC83D)
private val GoldLight = Color(0xFFFFF0B8)
private val GoldDeep = Color(0xFFC98A00)

/**
 * Efek mewah untuk target dan hadiah tahunan: putaran 3D penuh, bingkai emas,
 * kilau menyapu, dan percikan bintang. [glow] = hadiah sudah terbuka.
 */
@Composable
internal fun Modifier.grand3D(taps: Int, glow: Boolean): Modifier {
    val reduce = rememberReduceMotion()
    val burst = remember { Animatable(0f) }
    LaunchedEffect(taps, glow) {
        if (!reduce && (taps > 0 || glow)) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
        }
    }
    val phase = if (glow && !reduce) {
        rememberInfiniteTransition(label = "kilau").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "kilau"
        )
    } else null

    return graphicsLayer {
        val t = burst.value
        val wave = sin(PI * t).toFloat()
        val float = phase?.let { sin(2 * PI * it.value).toFloat() } ?: 0f
        rotationY = 360f * t + 4f * float
        rotationX = 14f * wave
        scaleX = 1f + 0.07f * wave
        scaleY = 1f + 0.07f * wave
        cameraDistance = 16f * density
    }.drawWithContent {
        drawContent()
        val t = burst.value
        val running = t > 0f && t < 1f
        val corner = CornerRadius(16.dp.toPx())
        if (glow || running) {
            drawRoundRect(
                Brush.linearGradient(listOf(GoldDeep, GoldLight, Gold, GoldDeep)),
                cornerRadius = corner,
                style = Stroke(2.5.dp.toPx())
            )
        }
        val sweep = if (running) t else phase?.value
        if (sweep != null) {
            val x = -size.width + 3f * size.width * sweep
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, GoldLight.copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + size.width * 0.4f, size.height)
                ),
                cornerRadius = corner
            )
        }
        if (running) {
            repeat(32) { i ->
                val angle = (2 * PI * i / 32).toFloat()
                val reach = size.width * 0.55f * t * (0.55f + 0.15f * (i % 4))
                val p = Offset(
                    center.x + cos(angle) * reach,
                    center.y + sin(angle) * reach * 0.6f + 36.dp.toPx() * t * t
                )
                val s = (3 + i % 3 * 2).dp.toPx() * (1f - t * 0.5f)
                val color = (if (i % 3 == 0) GoldDeep else Gold).copy(alpha = 1f - t)
                drawLine(color, p.copy(x = p.x - s), p.copy(x = p.x + s), 2.dp.toPx())
                drawLine(color, p.copy(y = p.y - s), p.copy(y = p.y + s), 2.dp.toPx())
            }
        }
    }
}
