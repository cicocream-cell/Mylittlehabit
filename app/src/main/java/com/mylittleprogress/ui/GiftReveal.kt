package com.mylittleprogress.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Bagian waktu [from]..[to] dari animasi, dipetakan ke 0..1. */
private fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)

private fun easeOut(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

private fun overshoot(x: Float): Float {
    val y = x - 1f
    return 1f + 2.7f * y * y * y + 1.7f * y * y
}

private fun DrawScope.face(color: Color, p1: Offset, p2: Offset, p3: Offset, p4: Offset) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(path, color)
}

/** Kotak hadiah 3D muncul, bergetar, terbuka, lalu mengeluarkan kartu liburan. */
@Composable
internal fun GiftReveal(
    emoji: String,
    title: String,
    label: String,
    gold: Boolean,
    onDismiss: () -> Unit
) {
    val reduce = rememberReduceMotion()
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (reduce) time.snapTo(1f)
        else time.animateTo(1f, tween(3200, easing = LinearEasing))
    }
    val boxColor = if (gold) Color(0xFF9B1D3A) else Color(0xFF3F51B5)
    val ribbon = Color(0xFFFFC83D)
    val ribbonLight = Color(0xFFFFF0B8)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().height(470.dp), contentAlignment = Alignment.TopCenter) {
                // Cahaya, percikan, dan bagian dalam kotak.
                Canvas(Modifier.fillMaxSize()) {
                    val t = time.value
                    val pop = overshoot(part(t, 0f, 0.25f))
                    val open = easeOut(part(t, 0.45f, 0.65f))
                    val mouth = Offset(center.x, 330.dp.toPx())
                    if (open > 0f) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(ribbonLight.copy(alpha = 0.8f * open), Color.Transparent),
                                center = mouth,
                                radius = 200.dp.toPx()
                            ),
                            radius = 200.dp.toPx(),
                            center = mouth
                        )
                    }
                    val burst = part(t, 0.55f, 1f)
                    if (burst > 0f && burst < 1f) {
                        repeat(40) { i ->
                            val angle = (2 * PI * i / 40).toFloat()
                            val reach = 190.dp.toPx() * easeOut(burst) * (0.5f + 0.17f * (i % 4))
                            drawCircle(
                                (if (i % 3 == 0) ribbonLight else ribbon).copy(alpha = 1f - burst),
                                radius = (2 + i % 3).dp.toPx(),
                                center = Offset(
                                    mouth.x + cos(angle) * reach,
                                    mouth.y + sin(angle) * reach - 70.dp.toPx() * burst
                                )
                            )
                        }
                    }
                    val w = 100.dp.toPx() * pop
                    val d = 26.dp.toPx() * pop
                    face(
                        Color(0xFF2A0A14),
                        Offset(center.x - w, mouth.y),
                        Offset(center.x - w + d, mouth.y - d),
                        Offset(center.x + w + d, mouth.y - d),
                        Offset(center.x + w, mouth.y)
                    )
                }

                // Kartu liburan keluar dari kotak sambil berputar.
                val out = part(time.value, 0.58f, 0.95f)
                if (out > 0f) {
                    Column(
                        Modifier
                            .padding(top = 20.dp)
                            .width(240.dp)
                            .height(270.dp)
                            .graphicsLayer {
                                val p = easeOut(part(time.value, 0.58f, 0.95f))
                                translationY = 240.dp.toPx() * (1f - p)
                                scaleX = 0.35f + 0.65f * p
                                scaleY = 0.35f + 0.65f * p
                                rotationY = 360f * p
                                rotationX = 18f * sin(PI * p).toFloat()
                                cameraDistance = 16f * density
                                shadowElevation = 24.dp.toPx()
                                shape = RoundedCornerShape(24.dp)
                                clip = true
                            }
                            .background(
                                Brush.linearGradient(
                                    if (gold) listOf(Color(0xFFFFF6D5), Color(0xFFFFD569), Color(0xFFE5A50A))
                                    else listOf(Color(0xFFE8F4FF), Color(0xFF9FD2FF))
                                )
                            )
                            .border(3.dp, Color.White, RoundedCornerShape(24.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val ink = Color(0xFF2B1D00)
                        Text("TIKET LIBURAN", color = ink, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text(emoji, fontSize = 64.sp)
                        Text(
                            title,
                            color = ink,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(label, color = ink, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Badan dan tutup kotak (di depan kartu).
                Canvas(Modifier.fillMaxSize()) {
                    val t = time.value
                    val pop = overshoot(part(t, 0f, 0.25f))
                    val shake = part(t, 0.25f, 0.45f)
                    val open = easeOut(part(t, 0.45f, 0.65f))
                    val x = center.x + sin(shake * PI * 8).toFloat() * 7.dp.toPx() * (1f - shake)
                    val top = 330.dp.toPx()
                    val w = 100.dp.toPx() * pop
                    val h = 115.dp.toPx() * pop
                    val d = 26.dp.toPx() * pop

                    face(
                        boxColor,
                        Offset(x - w, top), Offset(x + w, top),
                        Offset(x + w, top + h), Offset(x - w, top + h)
                    )
                    face(
                        lerpDark(boxColor),
                        Offset(x + w, top), Offset(x + w + d, top - d),
                        Offset(x + w + d, top + h - d), Offset(x + w, top + h)
                    )
                    drawRect(ribbon, Offset(x - w * 0.14f, top), Size(w * 0.28f, h))

                    // Tutup terangkat ke atas lalu menghilang ke samping.
                    val alpha = 1f - part(t, 0.55f, 0.7f)
                    if (alpha > 0f) {
                        val lx = x - 90.dp.toPx() * open
                        val ly = top - 130.dp.toPx() * open
                        val lw = w * 1.08f
                        val lh = 26.dp.toPx() * pop
                        val tilt = 45.dp.toPx() * open
                        face(
                            boxColor.copy(alpha = alpha),
                            Offset(lx - lw, ly - lh + tilt), Offset(lx + lw, ly - lh - tilt),
                            Offset(lx + lw, ly - tilt), Offset(lx - lw, ly + tilt)
                        )
                        face(
                            lerpLight(boxColor).copy(alpha = alpha),
                            Offset(lx - lw, ly - lh + tilt), Offset(lx - lw + d, ly - lh - d + tilt),
                            Offset(lx + lw + d, ly - lh - d - tilt), Offset(lx + lw, ly - lh - tilt)
                        )
                        face(
                            ribbon.copy(alpha = alpha),
                            Offset(lx - lw * 0.14f, ly - lh + tilt * 0.14f),
                            Offset(lx + lw * 0.14f, ly - lh - tilt * 0.14f),
                            Offset(lx + lw * 0.14f, ly - tilt * 0.14f),
                            Offset(lx - lw * 0.14f, ly + tilt * 0.14f)
                        )
                        drawCircle(ribbonLight.copy(alpha = alpha), 14.dp.toPx() * pop, Offset(lx - 14.dp.toPx(), ly - lh - d))
                        drawCircle(ribbon.copy(alpha = alpha), 14.dp.toPx() * pop, Offset(lx + 14.dp.toPx(), ly - lh - d))
                    }
                }
            }
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    }
}

private fun lerpDark(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.Black, 0.35f)

private fun lerpLight(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.White, 0.2f)
