package com.mylittleprogress.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DURATION = 4200
private val RibbonGold = Color(0xFFFFC83D)
private val RibbonLight = Color(0xFFFFF3C4)
private val RibbonDeep = Color(0xFFB87A00)

/** Bagian waktu [from]..[to] dari animasi, dipetakan ke 0..1. */
private fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)

private fun easeOut(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

private fun overshoot(x: Float): Float {
    val y = x - 1f
    return 1f + 2.7f * y * y * y + 1.7f * y * y
}

private fun quad(a: Offset, b: Offset, c: Offset, d: Offset) = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    lineTo(d.x, d.y)
    close()
}

/** Titik 3D (x kanan, y bawah, z ke penonton) diputar [yaw] lalu diproyeksikan dengan perspektif. */
private fun DrawScope.project(x: Float, y: Float, z: Float, yaw: Float, base: Offset): Offset {
    val rx = x * cos(yaw) + z * sin(yaw)
    val rz = -x * sin(yaw) + z * cos(yaw)
    val camera = 620.dp.toPx()
    val k = camera / (camera - rz)
    return Offset(base.x + rx * k, base.y + (y + rz * 0.34f) * k)
}

private fun DrawScope.topPath(half: Float, y: Float, yaw: Float, base: Offset) = quad(
    project(-half, y, -half, yaw, base),
    project(half, y, -half, yaw, base),
    project(half, y, half, yaw, base),
    project(-half, y, half, yaw, base)
)

/** Sisi-sisi kotak yang menghadap penonton, lengkap dengan cahaya dan pita. */
private fun DrawScope.sides(
    half: Float, top: Float, bottom: Float, yaw: Float, base: Offset, color: Color, alpha: Float
) {
    for (side in 0 until 4) {
        val phi = (side * PI / 2).toFloat()
        if (cos(phi + yaw) <= 0.01f) continue
        val light = cos(phi + yaw - 0.55f).coerceAtLeast(0f)
        val shade = lerp(color, Color.Black, 0.6f * (1f - light))
        fun at(u: Float, y: Float) = project(
            (sin(phi) + cos(phi) * u) * half, y, (cos(phi) - sin(phi) * u) * half, yaw, base
        )
        val face = quad(at(-1f, top), at(1f, top), at(1f, bottom), at(-1f, bottom))
        val from = at(0f, top)
        val to = at(0f, bottom)
        drawPath(
            face,
            Brush.linearGradient(
                listOf(lerp(shade, Color.White, 0.22f * light), shade, lerp(shade, Color.Black, 0.35f)),
                start = from,
                end = to
            ),
            alpha = alpha
        )
        drawPath(
            quad(at(-0.15f, top), at(0.15f, top), at(0.15f, bottom), at(-0.15f, bottom)),
            Brush.linearGradient(
                listOf(RibbonLight, RibbonGold, RibbonDeep),
                start = at(-0.15f, top),
                end = at(0.15f, bottom)
            ),
            alpha = alpha
        )
        drawLine(Color.White.copy(alpha = 0.35f * alpha * light), at(-1f, top), at(1f, top), 2.dp.toPx())
    }
}

private fun DrawScope.sparkle(center: Offset, size: Float, color: Color) {
    drawLine(color, center.copy(x = center.x - size), center.copy(x = center.x + size), size * 0.22f)
    drawLine(color, center.copy(y = center.y - size), center.copy(y = center.y + size), size * 0.22f)
    drawCircle(color, size * 0.25f, center)
}

private class Confetti(val angle: Float, val speed: Float, val spin: Float, val color: Color)

/** Kotak hadiah 3D berputar, terbuka, lalu mengeluarkan tiket liburan. */
@Composable
internal fun GiftReveal(
    emoji: String,
    title: String,
    label: String,
    gold: Boolean,
    onDismiss: () -> Unit
) {
    val reduce = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    val time = remember { Animatable(0f) }
    var round by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var sound by remember { mutableStateOf(Sfx.enabled(context)) }
    LaunchedEffect(round, sound) {
        if (sound) Sfx.play(context, withContext(Dispatchers.Default) { Sfx.fanfare })
    }
    LaunchedEffect(round) {
        if (reduce) {
            time.snapTo(1f)
        } else {
            time.snapTo(0f)
            time.animateTo(1f, tween(DURATION, easing = LinearEasing))
        }
    }
    LaunchedEffect(round) {
        if (!reduce) {
            delay((DURATION * 0.5f).toLong())
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val loop: State<Float>? = if (reduce) null else rememberInfiniteTransition(label = "panggung")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "putar")

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val tiltX by animateFloatAsState(dragX, spring(dampingRatio = 0.5f), label = "miringX")
    val tiltY by animateFloatAsState(dragY, spring(dampingRatio = 0.5f), label = "miringY")

    val boxColor = if (gold) Color(0xFF26222E) else Color(0xFF1B2F6B)
    val glow = if (gold) Color(0xFFFFD66B) else Color(0xFF8FD0FF)
    val confetti = remember {
        val random = Random(7)
        val colors = listOf(RibbonGold, RibbonLight, Color(0xFFFF5C8A), Color(0xFF5CE1E6), Color(0xFF9DFF8A))
        List(110) {
            Confetti(
                angle = (-PI / 2 + (random.nextFloat() - 0.5f) * PI * 1.3).toFloat(),
                speed = 0.45f + random.nextFloat() * 0.75f,
                spin = 360f + random.nextFloat() * 1080f,
                color = colors[it % colors.size]
            )
        }
    }
    val stars = remember {
        val random = Random(21)
        List(24) { Triple(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(
                        if (gold) Color(0xFF2A2118) else Color(0xFF101C3D),
                        Color(0xFF050507)
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val l = loop?.value ?: 0f
                stars.forEach { (x, y, seed) ->
                    val twinkle = 0.5f + 0.5f * sin(2 * PI * (l * 4 + seed)).toFloat()
                    sparkle(
                        Offset(x * size.width, y * size.height),
                        (2f + seed * 4f).dp.toPx(),
                        glow.copy(alpha = 0.15f + 0.6f * twinkle)
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "SELAMAT",
                    color = glow,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 10.sp,
                    modifier = Modifier.graphicsLayer {
                        val p = easeOut(part(time.value, 0.7f, 0.9f))
                        alpha = p
                        translationY = 16.dp.toPx() * (1f - p)
                    }
                )
                Box(Modifier.fillMaxWidth().height(500.dp), contentAlignment = Alignment.TopCenter) {
                    // Sinar, bayangan lantai, dan bagian dalam kotak.
                    Canvas(Modifier.fillMaxSize()) {
                        val t = time.value
                        val l = loop?.value ?: 0f
                        val pop = overshoot(part(t, 0f, 0.28f))
                        val open = easeOut(part(t, 0.48f, 0.65f))
                        val base = Offset(center.x, 430.dp.toPx())
                        val mouth = Offset(center.x, 320.dp.toPx())
                        val heart = Offset(center.x, 180.dp.toPx())
                        if (open > 0f) {
                            val radius = 420.dp.toPx()
                            rotate(l * 360f, heart) {
                                repeat(12) { i ->
                                    val a = (2 * PI * i / 12).toFloat()
                                    val b = a + 0.14f
                                    val ray = Path().apply {
                                        moveTo(heart.x, heart.y)
                                        lineTo(heart.x + cos(a) * radius, heart.y + sin(a) * radius)
                                        lineTo(heart.x + cos(b) * radius, heart.y + sin(b) * radius)
                                        close()
                                    }
                                    drawPath(
                                        ray,
                                        Brush.radialGradient(
                                            listOf(glow.copy(alpha = 0.22f * open), Color.Transparent),
                                            center = heart,
                                            radius = radius
                                        )
                                    )
                                }
                            }
                        }
                        drawOval(
                            Brush.radialGradient(
                                listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent),
                                center = Offset(base.x, base.y + 30.dp.toPx()),
                                radius = 150.dp.toPx()
                            ),
                            topLeft = Offset(base.x - 150.dp.toPx(), base.y),
                            size = Size(300.dp.toPx(), 70.dp.toPx())
                        )
                        val half = 82.dp.toPx() * pop
                        val yaw = boxYaw(t, l)
                        if (half > 0f) {
                            drawPath(
                                topPath(half, -110.dp.toPx() * pop, yaw, base),
                                Brush.radialGradient(
                                    listOf(lerp(Color(0xFF22060F), RibbonLight, open), Color(0xFF22060F)),
                                    center = mouth,
                                    radius = 130.dp.toPx()
                                )
                            )
                        }
                    }

                    // Tiket liburan.
                    val shown by remember { derivedStateOf { time.value > 0.58f } }
                    if (shown) {
                        Column(
                            Modifier
                                .padding(top = 30.dp)
                                .width(260.dp)
                                .height(290.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragEnd = { dragX = 0f; dragY = 0f },
                                        onDragCancel = { dragX = 0f; dragY = 0f }
                                    ) { change, amount ->
                                        change.consume()
                                        dragY = (dragY + amount.x * 0.15f).coerceIn(-35f, 35f)
                                        dragX = (dragX - amount.y * 0.15f).coerceIn(-25f, 25f)
                                    }
                                }
                                .graphicsLayer {
                                    val p = easeOut(part(time.value, 0.58f, 0.92f))
                                    val l = loop?.value ?: 0f
                                    val bob = sin(2 * PI * l * 3).toFloat()
                                    translationY = 215.dp.toPx() * (1f - p) + 7.dp.toPx() * bob * p
                                    scaleX = 0.3f + 0.7f * p
                                    scaleY = 0.3f + 0.7f * p
                                    rotationY = 720f * p + tiltY + 9f * sin(2 * PI * l * 2).toFloat() * p
                                    rotationX = 22f * sin(PI * p).toFloat() + tiltX
                                    cameraDistance = 14f * density
                                    shadowElevation = 30.dp.toPx()
                                    shape = RoundedCornerShape(28.dp)
                                    clip = true
                                }
                                .background(
                                    Brush.linearGradient(
                                        if (gold) listOf(Color(0xFF35302A), Color(0xFF15130F), Color(0xFF29241B))
                                        else listOf(Color(0xFF24417F), Color(0xFF0D1736), Color(0xFF1B3266))
                                    )
                                )
                                .drawWithContent {
                                    drawContent()
                                    val l = loop?.value ?: 0f
                                    val x = size.width * (((l * 3) % 1f) * 3f - 1f) + tiltY * 6f
                                    drawRect(
                                        Brush.linearGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color(0x14FFFFFF),
                                                Color(0x3DFFF4D6),
                                                Color(0x14FFFFFF),
                                                Color.Transparent
                                            ),
                                            start = Offset(x, 0f),
                                            end = Offset(x + size.width * 0.7f, size.height * 0.6f)
                                        )
                                    )
                                }
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(glow, Color.Transparent, glow)),
                                    RoundedCornerShape(28.dp)
                                )
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("BOARDING PASS", color = glow, fontSize = 11.sp, letterSpacing = 3.sp)
                                Text("\u2708", color = glow, fontSize = 14.sp)
                            }
                            Column(
                                Modifier.weight(1f).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(emoji, fontSize = 52.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            // Garis sobekan tiket.
                            Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(
                                        glow.copy(alpha = 0.5f),
                                        Offset(x, center.y),
                                        Offset(x + 6.dp.toPx(), center.y),
                                        1.dp.toPx()
                                    )
                                    x += 11.dp.toPx()
                                }
                                val notch = Color(0xFF050507)
                                drawCircle(notch, 11.dp.toPx(), Offset(-22.dp.toPx(), center.y))
                                drawCircle(notch, 11.dp.toPx(), Offset(size.width + 22.dp.toPx(), center.y))
                            }
                            Text(
                                label.uppercase(),
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 11.sp,
                                letterSpacing = 2.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Canvas(Modifier.fillMaxWidth(0.8f).height(26.dp)) {
                                val bars = Random(title.hashCode())
                                var x = 0f
                                while (x < size.width) {
                                    val width = (1 + bars.nextInt(3)).dp.toPx()
                                    drawRect(glow, Offset(x, 0f), Size(width, size.height))
                                    x += width + (2 + bars.nextInt(2)).dp.toPx()
                                }
                            }
                        }
                    }

                    // Badan kotak, tutup, dan confetti (di depan tiket).
                    Canvas(Modifier.fillMaxSize()) {
                        val t = time.value
                        val l = loop?.value ?: 0f
                        val pop = overshoot(part(t, 0f, 0.28f))
                        val open = easeOut(part(t, 0.48f, 0.68f))
                        val base = Offset(center.x, 430.dp.toPx())
                        val half = 82.dp.toPx() * pop
                        val height = 110.dp.toPx() * pop
                        val yaw = boxYaw(t, l)
                        if (half > 0f) {
                            sides(half, -height, 0f, yaw, base, boxColor, 1f)
                        }
                        val fade = 1f - part(t, 0.6f, 0.74f)
                        if (half > 0f && fade > 0f) {
                            val lid = Offset(base.x - 110.dp.toPx() * open, base.y - 190.dp.toPx() * open)
                            rotate(-75f * open, Offset(lid.x, lid.y - height)) {
                                val top = -height - 30.dp.toPx() * pop
                                val wide = half * 1.1f
                                sides(wide, top, -height, yaw, lid, boxColor, fade)
                                drawPath(
                                    topPath(wide, top, yaw, lid),
                                    lerp(boxColor, Color.White, 0.18f),
                                    alpha = fade
                                )
                                val knot = project(0f, top, 0f, yaw, lid)
                                val r = 22.dp.toPx() * pop
                                listOf(-1f, 1f).forEach { dir ->
                                    drawOval(
                                        Brush.linearGradient(
                                            listOf(RibbonLight, RibbonGold, RibbonDeep),
                                            start = Offset(knot.x, knot.y - r),
                                            end = Offset(knot.x + dir * r * 2, knot.y)
                                        ),
                                        topLeft = Offset(knot.x + dir * r - r, knot.y - r),
                                        size = Size(r * 2, r * 1.2f),
                                        alpha = fade
                                    )
                                }
                                drawCircle(RibbonDeep.copy(alpha = fade), r * 0.4f, Offset(knot.x, knot.y - r * 0.4f))
                            }
                        }
                        val burst = part(t, 0.5f, 1f)
                        if (burst > 0f && burst < 1f) {
                            val mouth = Offset(center.x, 320.dp.toPx())
                            drawCircle(
                                glow.copy(alpha = (1f - burst) * 0.8f),
                                radius = 260.dp.toPx() * easeOut(burst),
                                center = mouth,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx() * (1f - burst))
                            )
                            confetti.forEachIndexed { i, piece ->
                                val reach = 380.dp.toPx() * piece.speed * easeOut(burst)
                                val p = Offset(
                                    mouth.x + cos(piece.angle) * reach * 0.8f,
                                    mouth.y + sin(piece.angle) * reach + 420.dp.toPx() * burst * burst
                                )
                                val alpha = 1f - part(burst, 0.7f, 1f)
                                val flip = cos(burst * piece.spin * 0.02f + i)
                                rotate(piece.spin * burst, p) {
                                    drawRect(
                                        piece.color.copy(alpha = alpha),
                                        Offset(p.x - 5.dp.toPx(), p.y - 3.dp.toPx() * flip),
                                        Size(10.dp.toPx(), 6.dp.toPx() * flip)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!reduce) {
                        FilledTonalButton(onClick = { round++ }) { Text("Putar ulang") }
                    }
                    FilledTonalButton(onClick = {
                        sound = !sound
                        Sfx.setEnabled(context, sound)
                    }) { Text(if (sound) "\uD83D\uDD0A" else "\uD83D\uDD07") }
                    Button(onClick = onDismiss) { Text("Tutup") }
                }
            }
        }
    }
}

/** Kotak berputar masuk, bergetar sebelum terbuka, lalu berayun pelan. */
private fun boxYaw(t: Float, loop: Float): Float {
    val spin = (1f - easeOut(part(t, 0f, 0.32f))) * (4 * PI).toFloat()
    val shake = part(t, 0.3f, 0.48f)
    val wobble = sin(shake * PI * 10).toFloat() * 0.16f * sin(shake * PI).toFloat()
    val sway = sin(2 * PI * loop * 2).toFloat() * 0.12f
    return 0.62f + spin + wobble + sway
}
