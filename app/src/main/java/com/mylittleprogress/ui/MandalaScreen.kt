package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mylittleprogress.data.HabitWithToday
import org.json.JSONObject

internal object MandalaStore {
    private fun prefs(c: Context) = c.getSharedPreferences("mandala", Context.MODE_PRIVATE)
    fun load(c: Context) = runCatching { JSONObject(prefs(c).getString("data", "{}")!!) }.getOrDefault(JSONObject())
    fun save(c: Context, data: JSONObject) = prefs(c).edit().putString("data", data.toString()).apply()
}

private val areaNames = listOf("Kesehatan", "Ibadah", "Belajar", "Keuangan", "Karya", "Keluarga", "Teman", "Diri")

// Urutan penting: kata yang lebih khusus ditaruh lebih dulu.
private val iconRules = listOf(
    "sholat|salat|shalat" to "\uD83D\uDD4C",
    "rawatib|rawwatib|dhuha|sunnah" to "\uD83E\uDDCE",
    "dzikir|zikir|tasbih" to "\uD83D\uDCFF",
    "tahajud|tahajjud|witir" to "\uD83C\uDF19",
    "ngaji|mengaji|quran|al-quran|tilawah" to "\uD83D\uDCD6",
    "produk digital|website|aplikasi|coding|ngoding" to "\uD83D\uDCBB",
    "public speaking|presentasi|pidato" to "\uD83C\uDFA4",
    "problem solving|logika" to "\uD83E\uDDE9",
    "ai\\b|artificial" to "\uD83E\uDD16",
    "edit|editing" to "\u2702\uFE0F",
    "video|animasi" to "\uD83C\uDFAC",
    "inggris|english|bahasa" to "\uD83D\uDD24",
    "olahraga|lari|jogging|gym|senam" to "\uD83C\uDFC3",
    "tidur|istirahat" to "\uD83D\uDE34",
    "minum|air putih" to "\uD83D\uDCA7",
    "makan|sayur|buah|diet" to "\uD83E\uDD57",
    "sehat|kesehatan" to "\u2695\uFE0F",
    "ibadah|sholat|salat|doa|ngaji|quran" to "\uD83E\uDD32",
    "baca|buku|belajar|kursus|kuliah|sekolah" to "\uD83D\uDCDA",
    "uang|keuangan|tabung|nabung|menabung|investasi|gaji" to "\uD83D\uDCB0",
    "karya|karir|kerja|bisnis|usaha|proyek|konten" to "\uD83C\uDFA8",
    "family|keluarga|orang tua|ibu|ayah|anak" to "\uD83C\uDFE0",
    "teman|pertemanan|sahabat" to "\uD83E\uDD1D",
    "liburan|jalan-jalan|travel" to "\u2708\uFE0F",
    "diri|self" to "\uD83C\uDF31",
    "rencana|goal|goals|target|resolusi|tujuan" to "\uD83C\uDFAF"
).map { (words, icon) -> Regex("\\b($words)", RegexOption.IGNORE_CASE) to icon }

private val areaIcons = listOf("\u2695\uFE0F", "\uD83E\uDD32", "\uD83D\uDCDA", "\uD83D\uDCB0", "\uD83C\uDFA8", "\uD83C\uDFE0", "\uD83E\uDD1D", "\uD83C\uDF31")

private fun iconFor(text: String, fallback: String) =
    iconRules.firstOrNull { it.first.containsMatchIn(text) }?.second ?: fallback

// Emoji di awal teks dipakai sebagai ikon pilihan sendiri.
private fun splitIcon(text: String): Pair<String?, String> {
    val t = text.trim()
    val head = t.takeWhile { !it.isLetterOrDigit() && !it.isWhitespace() }
    val emoji = head.any { it.isSurrogate() || Character.getType(it) == Character.OTHER_SYMBOL.toInt() }
    return if (emoji) head to t.drop(head.length).trim() else null to t
}

// Batas 40 karakter tanpa membelah emoji di ujung teks.
private fun limit(text: String) =
    text.take(40).let { if (it.isNotEmpty() && it.last().isHighSurrogate()) it.dropLast(1) else it }

@Composable
internal fun MandalaCard(habits: List<HabitWithToday>, onMakeHabit: (String) -> Unit) {
    val context = LocalContext.current
    var data by remember { mutableStateOf(MandalaStore.load(context)) }
    var open by rememberSaveable { mutableStateOf(false) }
    fun put(key: String, value: Any) {
        data = JSONObject(data.toString()).put(key, value)
        MandalaStore.save(context, data)
    }
    // Kebiasaan yang dicentang di Hari ini ikut menandai tindakan Mandala.
    LaunchedEffect(habits) {
        val done = habits.filter { it.doneToday }.map { it.name.trim().lowercase() }.toSet()
        for (a in 0..7) for (i in 0..7) {
            if (data.optString("t$a$i").trim().lowercase() in done && !data.optBoolean("d$a$i")) put("d$a$i", true)
        }
    }
    fun filled(a: Int) = (0..7).filter { data.optString("t$a$it").isNotBlank() }
    val total = (0..7).sumOf { filled(it).size }
    val done = (0..7).sumOf { a -> filled(a).count { data.optBoolean("d$a$it") } }
    val progress by animateFloatAsState(if (total == 0) 0f else done / total.toFloat(), tween(800), label = "total")
    Card(onClick = { Sfx.tap(context); open = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).flipIn(0),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Mandala 2027", style = MaterialTheme.typography.titleMedium)
            Text(data.optString("goal").ifBlank { "Ketuk untuk menulis resolusimu" })
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text("$done dari $total tindakan", style = MaterialTheme.typography.labelSmall)
        }
    }
    if (!open) return
    var area by rememberSaveable { mutableIntStateOf(-1) }
    var cell by rememberSaveable { mutableIntStateOf(-1) }
    fun name(a: Int) = data.optString("n$a").ifBlank { areaNames[a] }
    fun back() { if (area >= 0) { area = -1; cell = -1 } else open = false }
    val tiltScope = rememberCoroutineScope()
    val tiltY = remember { Animatable(0f) }
    fun rest() {
        tiltScope.launch { tiltY.animateTo(0f, spring(dampingRatio = 0.4f)) }
    }
    Dialog(onDismissRequest = { back() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = LocalFocusManager.current
        fun finishTyping() {
            Sfx.tap(context)
            focus.clearFocus()
            cell = -1
        }
        Surface(Modifier.fillMaxSize()) {
        AppBackground(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val list = (if (area < 0) (0..7).toList() else listOf(area)).flatMap { x -> filled(x).map { "$x$it" } }
                val finished = list.count { data.optBoolean("d$it") }
                MenuHeader(
                    title = if (area < 0) "Mandala 2027" else name(area),
                    subtitle = "$finished dari ${list.size} tindakan selesai",
                    progress = if (list.isEmpty()) 0f else finished / list.size.toFloat(),
                    action = { TextButton(onClick = { back() }) { Text(if (area < 0) "Tutup" else "Kembali") } }
                )
                Text(
                    if (area < 0) "Pilih area. Titik merah berarti ada prioritas."
                    else "Ketuk tindakan untuk melingkarinya merah. Ketuk sekali lagi untuk menghapus lingkaran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    Modifier
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(onDragEnd = { rest() }, onDragCancel = { rest() }) { change, drag ->
                                change.consume()
                                tiltScope.launch { tiltY.snapTo((tiltY.value + drag / 8f).coerceIn(-35f, 35f)) }
                            }
                        }
                        .graphicsLayer {
                            rotationY = tiltY.value
                            cameraDistance = 10f * density
                        }
                ) {
                AnimatedContent(
                    targetState = area,
                    transitionSpec = { (fadeIn(tween(300)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(150)) },
                    label = "grid"
                ) { shown ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in 0..2) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (col in 0..2) {
                                val p = row * 3 + col
                                val i = if (p > 4) p - 1 else p
                                val m = Modifier.weight(1f).aspectRatio(1f)
                                if (p == 4) {
                                    val title = if (shown < 0) data.optString("goal").ifBlank { "Resolusi" } else name(shown)
                                    val icon = if (shown < 0) "\uD83C\uDFAF" else iconFor(title, areaIcons[shown])
                                    Cell(title, 0f, true, m, icon = icon) { cell = -1 }
                                } else if (shown < 0) {
                                    val f = filled(i)
                                    val pct = if (f.isEmpty()) 0f else f.count { data.optBoolean("d$i$it") } / f.size.toFloat()
                                    val urgent = f.any { data.optBoolean("p$i$it") && !data.optBoolean("d$i$it") }
                                    Cell(name(i), pct, false, m, icon = iconFor(name(i), areaIcons[i]), dot = urgent) { area = i; cell = -1 }
                                } else {
                                    val t = data.optString("t$shown$i")
                                    val ok = t.isNotBlank() && data.optBoolean("d$shown$i")
                                    val urgent = t.isNotBlank() && data.optBoolean("p$shown$i")
                                    Cell(
                                        t.ifBlank { "+" }, if (ok) 1f else 0f, false, m, done = ok,
                                        circle = urgent && !ok, selected = cell == i,
                                        icon = if (t.isBlank()) null else iconFor(t, iconFor(name(shown), areaIcons[shown]))
                                    ) {
                                        // Ketukan pertama melingkari, ketukan ulang pada kotak yang sama menghapus.
                                        if (t.isNotBlank() && !ok) {
                                            if (!urgent) put("p$shown$i", true)
                                            else if (cell == i) put("p$shown$i", false)
                                        }
                                        cell = i
                                    }
                                }
                            }
                        }
                    }
                }
                }
                val key = when {
                    area < 0 -> "goal"
                    cell < 0 -> "n$area"
                    else -> "t$area$cell"
                }
                OutlinedTextField(
                    value = if (area >= 0 && cell < 0) data.optString(key, areaNames[area]) else data.optString(key),
                    onValueChange = {
                        put(key, limit(it))
                        // Kotak yang dikosongkan tidak mewariskan tanda selesai atau prioritas.
                        if (area >= 0 && cell >= 0 && it.isBlank()) {
                            put("d$area$cell", false)
                            put("p$area$cell", false)
                        }
                    },
                    supportingText = { Text("Awali dengan emoji untuk memilih ikon sendiri") },
                    label = { Text(if (area < 0) "Tujuan utama" else if (cell < 0) "Nama area" else "Tindakan kecil") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { finishTyping() })
                )
                Button(onClick = { finishTyping() }, modifier = Modifier.fillMaxWidth()) { Text("Selesai") }
                if (area >= 0 && cell >= 0 && data.optString(key).isNotBlank()) {
                    val checked = data.optBoolean("d$area$cell")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, { Sfx.tick(context, it); put("d$area$cell", it) })
                        Text("Sudah dilakukan")
                    }
                    val action = data.optString(key).trim()
                    val linked = habits.any { it.name.equals(action, ignoreCase = true) }
                    OutlinedButton(enabled = !linked, onClick = { onMakeHabit(action) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (linked) "Sudah ada di Hari ini" else "Jadikan kebiasaan")
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun Cell(text: String, progress: Float, core: Boolean, modifier: Modifier,
    circle: Boolean = false, dot: Boolean = false, selected: Boolean = false, icon: String? = null, done: Boolean = false, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val cellShape = MaterialTheme.shapes.medium
    val source = remember { MutableInteractionSource() }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val burst = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.4f), label = "press")
    val fill by animateFloatAsState(progress, tween(700), label = "fill")
    Box(
        modifier
            .graphicsLayer {
                scaleX = press
                scaleY = press
                rotationY = spin.value
                cameraDistance = 12f * density
                shadowElevation = (if (pressed) 2.dp else 10.dp).toPx()
                shape = cellShape
            }
            .clip(cellShape)
            .background(if (core) colors.primary else colors.surface)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, cellShape)
            .clickable(source, LocalIndication.current) {
                Sfx.tap(context)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    burst.snapTo(0f)
                    burst.animateTo(1f, tween(450))
                }
                scope.launch {
                    spin.snapTo(0f)
                    spin.animateTo(360f, tween(450))
                    spin.snapTo(0f)
                }
                onClick()
            }
            .drawWithContent {
                drawContent()
                val red = Color(0xFFE53935)
                if (circle) drawOval(
                    red,
                    topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                    size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                    style = Stroke(3.dp.toPx())
                )
                if (dot) drawCircle(red, 5.dp.toPx(), Offset(size.width - 12.dp.toPx(), 12.dp.toPx()))
                val p = burst.value
                if (p < 1f) drawCircle(
                    if (core) colors.onPrimary else colors.primary,
                    radius = size.maxDimension * p,
                    alpha = 0.35f * (1f - p)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fill).background(colors.primary.copy(alpha = 0.3f)))
        Column(
            Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val (own, name) = splitIcon(text)
            val shownIcon = own ?: icon
            if (shownIcon != null) Text(shownIcon, fontSize = 24.sp, lineHeight = 30.sp)
            val label = if (done) "\u2713 $name".trim() else name
            // Huruf mengecil sampai teks muat tanpa terpotong atau putus di tengah kata.
            val density = LocalDensity.current
            var size by remember(label, density) { mutableStateOf(13.sp) }
            if (label.isNotEmpty()) Text(
                label,
                Modifier.weight(1f, fill = false),
                color = if (core) colors.onPrimary else colors.onSurface,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = size, lineHeight = size * 1.2f),
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    val midWord = (0 until layout.lineCount - 1).any {
                        val end = layout.getLineEnd(it)
                        end in 1 until label.length && !label[end - 1].isWhitespace() && !label[end].isWhitespace()
                    }
                    val cut = layout.hasVisualOverflow || layout.isLineEllipsized(layout.lineCount - 1)
                    if ((midWord || cut) && size.value > 8f) size = (size.value - 1f).sp
                }
            )
        }
    }
}
