package com.mylittleprogress.ui

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Champagne = Color(0xFFE9C46A)
private val Ivory = Color(0xFFFFF4D6)

/**
 * Efek ketuk target dan hadiah tahunan: tekan halus 3D, satu sapuan cahaya,
 * dan garis emas tipis. [glow] = hadiah sudah terbuka.
 */
@Composable
internal fun Modifier.grand3D(taps: Int, glow: Boolean): Modifier {
    val reduce = rememberReduceMotion()
    val context = LocalContext.current
    val press = remember { Animatable(0f) }
    val shine = remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if (taps > 0 && !reduce) {
            press.animateTo(1f, tween(90))
            press.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 260f))
        }
    }
    LaunchedEffect(taps) {
        if (taps > 0 && !reduce) {
            shine.snapTo(0f)
            shine.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(taps) {
        if (taps > 0) Sfx.play(context, withContext(Dispatchers.Default) { Sfx.chime })
    }
    val phase = if (glow && !reduce) {
        rememberInfiniteTransition(label = "kilau").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
            label = "kilau"
        )
    } else null

    return graphicsLayer {
        val p = press.value
        scaleX = 1f - 0.035f * p
        scaleY = 1f - 0.035f * p
        rotationX = 7f * p
        cameraDistance = 18f * density
    }.drawWithContent {
        drawContent()
        val t = shine.value
        val running = t > 0f && t < 1f
        val fade = if (running) sin(PI * t).toFloat() else 0f
        val corner = CornerRadius(16.dp.toPx())
        val line = if (glow) 1f else fade
        if (line > 0f) {
            drawRoundRect(
                Brush.linearGradient(listOf(Champagne, Ivory, Champagne)),
                cornerRadius = corner,
                style = Stroke(1.25.dp.toPx()),
                alpha = line
            )
        }
        if (fade > 0f) {
            val spread = 7.dp.toPx() * t
            drawRoundRect(
                Champagne.copy(alpha = 0.45f * (1f - t)),
                topLeft = Offset(-spread, -spread),
                size = Size(size.width + 2 * spread, size.height + 2 * spread),
                cornerRadius = CornerRadius(16.dp.toPx() + spread),
                style = Stroke(1.dp.toPx())
            )
        }
        // Sapuan hanya di paruh pertama siklus agar ada jeda.
        val sweep = if (running) t else phase?.value?.times(2f)?.takeIf { it < 1f }
        if (sweep != null) {
            val x = -size.width * 0.5f + 2f * size.width * sweep
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Ivory.copy(alpha = 0.32f), Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + size.width * 0.35f, size.height * 0.5f)
                ),
                cornerRadius = corner
            )
        }
    }
}
