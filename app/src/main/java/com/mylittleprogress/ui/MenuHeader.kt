package com.mylittleprogress.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Kartu judul yang sama untuk semua menu, mengikuti gaya menu 2027. */
@Composable
internal fun MenuHeader(
    title: String,
    subtitle: String,
    progress: Float? = null,
    action: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth().flipIn(0).clip(MaterialTheme.shapes.medium).sheen(colors.primary),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                action?.invoke()
            }
            if (progress != null) Ring(progress, colors.primary)
        }
    }
}

/** Naik turun perlahan. */
@Composable
internal fun Modifier.floating(): Modifier {
    if (rememberReduceMotion()) return this
    val y = rememberInfiniteTransition(label = "float").animateFloat(
        0f, -6f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "floatY"
    )
    return graphicsLayer { translationY = y.value * density }
}

/** Kilau cahaya yang melintas di kartu. */
@Composable
internal fun Modifier.sheen(color: Color): Modifier {
    if (rememberReduceMotion()) return this
    val x = rememberInfiniteTransition(label = "sheen").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "sheenX"
    )
    return drawWithContent {
        drawContent()
        val start = size.width * x.value
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, color.copy(alpha = 0.12f), Color.Transparent),
                start = Offset(start, 0f),
                end = Offset(start + size.width * 0.5f, size.height)
            )
        )
    }
}
