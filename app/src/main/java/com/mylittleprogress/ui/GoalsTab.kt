package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.REWARD_PERCENT
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.monthScore
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

/** done = target tercapai / liburan sudah dinikmati. month = bulan yang dipakai untuk klaim. */
data class GoalItem(val text: String, val done: Boolean = false, val month: String = "")

object GoalStore {
    const val GOALS = "goals2027"
    const val REWARDS = "rewards"
    const val MONTHLY = "monthly_plans"
    const val YEARLY_REWARDS = "yearly_rewards"
    const val WISHLIST = "wishlist"
    const val PLACES = "places"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("goals_2027", Context.MODE_PRIVATE)

    fun toJson(context: Context, key: String): JSONArray =
        JSONArray(prefs(context).getString(key, "[]"))

    fun parse(array: JSONArray): List<GoalItem> = (0 until array.length()).map {
        val o = array.getJSONObject(it)
        GoalItem(o.getString("text"), o.optBoolean("done"), o.optString("month"))
    }

    fun load(context: Context, key: String) = parse(toJson(context, key))

    fun save(context: Context, key: String, items: List<GoalItem>) {
        val array = JSONArray()
        items.forEach {
            array.put(JSONObject().put("text", it.text).put("done", it.done).put("month", it.month))
        }
        prefs(context).edit().putString(key, array.toString()).apply()
    }
}

@Composable
internal fun GoalsTab(
    modifier: Modifier = Modifier,
    habits: List<com.mylittleprogress.data.HabitWithToday> = emptyList(),
    onMakeHabit: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var goals by remember { mutableStateOf(GoalStore.load(context, GoalStore.GOALS)) }
    var rewards by remember { mutableStateOf(GoalStore.load(context, GoalStore.REWARDS)) }
    fun saveGoals(list: List<GoalItem>) {
        goals = list
        GoalStore.save(context, GoalStore.GOALS, list)
    }
    fun saveRewards(list: List<GoalItem>) {
        rewards = list
        GoalStore.save(context, GoalStore.REWARDS, list)
    }

    var plans by remember { mutableStateOf(GoalStore.load(context, GoalStore.MONTHLY)) }
    var yearRewards by remember { mutableStateOf(GoalStore.load(context, GoalStore.YEARLY_REWARDS)) }
    var wishes by remember { mutableStateOf(GoalStore.load(context, GoalStore.WISHLIST)) }
    var places by remember { mutableStateOf(GoalStore.load(context, GoalStore.PLACES)) }
    fun itemsOf(key: String) = when (key) {
        GoalStore.PLACES -> places
        GoalStore.WISHLIST -> wishes
        GoalStore.YEARLY_REWARDS -> yearRewards
        GoalStore.GOALS -> goals
        GoalStore.REWARDS -> rewards
        else -> plans
    }
    fun saveItems(key: String, list: List<GoalItem>) = when (key) {
        GoalStore.PLACES -> {
            places = list
            GoalStore.save(context, GoalStore.PLACES, list)
        }
        GoalStore.WISHLIST -> {
            wishes = list
            GoalStore.save(context, GoalStore.WISHLIST, list)
        }
        GoalStore.GOALS -> saveGoals(list)
        GoalStore.REWARDS -> saveRewards(list)
        GoalStore.YEARLY_REWARDS -> {
            yearRewards = list
            GoalStore.save(context, GoalStore.YEARLY_REWARDS, list)
        }
        else -> {
            plans = list
            GoalStore.save(context, GoalStore.MONTHLY, list)
        }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var wishTab by rememberSaveable { mutableIntStateOf(0) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var year by rememberSaveable { mutableIntStateOf(maxOf(2027, LocalDate.now().year)) }
    var editing by remember { mutableStateOf<Pair<String, Int>?>(null) }
    // Kunci daftar yang sedang ditambah.
    var adding by remember { mutableStateOf<String?>(null) }
    // Hadiah yang sedang dibuka: nama, keterangan, dan apakah hadiah tahunan.
    var reveal by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    val today = LocalDate.now()
    val current = YearMonth.from(today)
    val previous = current.minusMonths(1)
    HabitArchiveStore.init(context)
    val archived = HabitArchiveStore.archivedIds
    val scores = remember(today, archived) {
        val dao = AppDatabase.get(context).habitDao()
        combine(
            dao.observeHabitInfos(),
            dao.observeCompletionsBetween(previous.atDay(1).toString(), today.toString()),
            com.mylittleprogress.StreakFreezeStore.changes
        ) { habits, completions, _ ->
            val frozen = com.mylittleprogress.StreakFreezeStore.allDates(context)
            val active = habits.filter { it.id !in archived }
            val zone = ZoneId.systemDefault()
            monthScore(previous, today, active, completions, zone, frozen) to
                monthScore(current, today, active, completions, zone, frozen)
        }
    }.collectAsStateWithLifecycle(initialValue = null).value

    val monthName = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))
    val claimed = rewards.any { it.month == previous.toString() }
    val canClaim = scores?.first?.qualifies == true && !claimed

    Column(modifier) {
    FloatingPill(listOf("Bulanan", "Tahunan", "Wishlist", "Mandala"), tab) { tab = it }
    if (tab == 2) Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
        // Liburan adalah kategori di dalam Wishlist.
        FloatingPill(listOf("Keinginan", "Liburan"), wishTab) { wishTab = it }
        if (wishTab == 0) WishlistList(
        wishes = wishes,
        onAdd = { adding = GoalStore.WISHLIST },
        onToggle = { i -> saveItems(GoalStore.WISHLIST, wishes.mapIndexed { j, w -> if (i == j) w.copy(done = !w.done) else w }) },
        onEdit = { i -> editing = GoalStore.WISHLIST to i },
        onDelete = { i -> saveItems(GoalStore.WISHLIST, wishes.filterIndexed { j, _ -> i != j }) },
        modifier = Modifier.weight(1f)
        )
        else WishlistList(
        wishes = places,
        onAdd = { adding = GoalStore.PLACES },
        onToggle = { i -> saveItems(GoalStore.PLACES, places.mapIndexed { j, w -> if (i == j) w.copy(done = !w.done) else w }) },
        onEdit = { i -> editing = GoalStore.PLACES to i },
        onDelete = { i -> saveItems(GoalStore.PLACES, places.filterIndexed { j, _ -> i != j }) },
        modifier = Modifier.weight(1f),
        title = "Tempat impian",
        emptyHint = "Belum ada tempat. Tulis tempat yang ingin kamu kunjungi.",
        doneLabel = "Sudah dikunjungi",
        openLabel = "Belum dikunjungi",
        groupDone = true
        )
    } else if (tab == 3) Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)
    ) {
        MandalaCard(habits, onMakeHabit)
    } else Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val colors = MaterialTheme.colorScheme
        val month = current.plusMonths(monthOffset.toLong())
        val key = if (tab == 0) GoalStore.MONTHLY else GoalStore.GOALS
        val period = if (tab == 0) month.toString() else year.toString()
        val periodName = if (tab == 0) month.format(monthName) else year.toString()
        // Target lama (tanpa tahun) dianggap target 2027.
        val shown = itemsOf(key).withIndex().filter {
            it.value.month == period || (tab == 1 && year == 2027 && it.value.month.isEmpty())
        }
        val done = shown.count { it.value.done }

        MenuHeader(
            title = "Plan $periodName",
            subtitle = "$done dari ${shown.size} target tercapai",
            progress = if (shown.isEmpty()) 0f else done.toFloat() / shown.size
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { if (tab == 0) monthOffset-- else year-- }) { Text("\u2039 Sebelumnya") }
            TextButton(onClick = { if (tab == 0) monthOffset++ else year++ }) { Text("Berikutnya \u203A") }
        }

        SectionTitle(if (tab == 0) "Target bulan ini" else "Target tahun ini") { adding = key }
        if (shown.isEmpty()) Hint("Belum ada target untuk $periodName.")
        shown.forEach { (i, goal) ->
            androidx.compose.runtime.key(key, period, i) {
            ItemCard(
                emoji = if (goal.done) "\u2705" else goalEmoji(goal.text),
                title = goal.text,
                subtitle = if (goal.done) "Tercapai, keren!" else "Ketuk untuk tandai tercapai",
                crossed = goal.done,
                highlight = goal.done,
                grand = tab == 1,
                clean = tab == 0,
                onClick = { saveItems(key, itemsOf(key).mapIndexed { j, g -> if (i == j) g.copy(done = !g.done) else g }) },
                onEdit = { editing = key to i },
                onDelete = { saveItems(key, itemsOf(key).filterIndexed { j, _ -> i != j }) }
            )
            }
        }

        if (tab == 0) {
                SectionTitle("Hadiah bulanan") { adding = GoalStore.REWARDS }
        scores?.let { (last, now) ->
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = colors.surface)
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ring(now.percent / 100f, colors.primary)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Bulan ini", fontWeight = FontWeight.Bold)
                        Text(
                            if (now.percent >= REWARD_PERCENT) "Target $REWARD_PERCENT% tercapai, pertahankan!"
                            else "Kurang ${REWARD_PERCENT - now.percent}% lagi menuju liburan",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "${previous.format(monthName)}: ${last.percent}% \u00B7 " + when {
                                claimed -> "sudah diklaim"
                                last.qualifies -> "pilih liburanmu!"
                                else -> "terkunci"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (rewards.isEmpty()) Hint("Tambahkan tempat yang ingin kamu kunjungi.")
        rewards.forEachIndexed { i, reward ->
            ItemCard(
                emoji = tripEmoji(reward.text),
                title = reward.text,
                subtitle = when {
                    reward.done -> "\u2705 Diklaim" + (runCatching { " untuk " + YearMonth.parse(reward.month).format(monthName) }.getOrDefault(""))
                    canClaim -> "\uD83D\uDD13 Siap diklaim"
                    else -> "\uD83D\uDD12 Terbuka di $REWARD_PERCENT%"
                },
                highlight = reward.done || canClaim,
                actionLabel = if (!reward.done && canClaim) "Klaim" else null,
                onClick = {
                    if (reward.done || canClaim) {
                        reveal = Triple(reward.text, "Hadiah bulanan", false)
                    }
                    if (!reward.done && canClaim) {
                        saveRewards(rewards.mapIndexed { j, r ->
                            if (i == j) r.copy(done = true, month = previous.toString()) else r
                        })
                    }
                },
                onEdit = { editing = GoalStore.REWARDS to i },
                onDelete = { saveRewards(rewards.filterIndexed { j, _ -> i != j }) }
            )
        }
        } else {
            // Hadiah tahunan dibuka oleh target tahunan, bukan skor kebiasaan.
            val percent = if (shown.isEmpty()) 0 else done * 100 / shown.size
            val ofYear = yearRewards.withIndex().filter { it.value.month == period }
            val claimedYear = ofYear.any { it.value.done }
            val unlocked = percent >= REWARD_PERCENT && !claimedYear
            SectionTitle("Hadiah tahunan") { adding = GoalStore.YEARLY_REWARDS }
            Hint("Terbuka bila $REWARD_PERCENT% target tahun $year tercapai. Sekarang $percent%.")
            if (ofYear.isEmpty()) Hint("Tambahkan satu hadiah besar untuk tahun ini.")
            ofYear.forEach { (i, reward) ->
                ItemCard(
                    emoji = "\uD83C\uDFC6",
                    title = reward.text,
                    subtitle = when {
                        reward.done -> "\u2705 Diklaim untuk tahun $year"
                        unlocked -> "\uD83D\uDD13 Siap diklaim"
                        claimedYear -> "Hadiah tahun ini sudah dipilih"
                        else -> "\uD83D\uDD12 Terkunci"
                    },
                    highlight = reward.done || unlocked,
                    grand = reward.done || unlocked,
                    glow = unlocked,
                    actionLabel = if (!reward.done && unlocked) "Klaim" else null,
                    onClick = {
                        if (reward.done || unlocked) {
                            reveal = Triple(reward.text, "Hadiah tahunan $year", true)
                        }
                        if (!reward.done && unlocked) {
                            saveItems(GoalStore.YEARLY_REWARDS, yearRewards.mapIndexed { j, r ->
                                if (i == j) r.copy(done = true) else r
                            })
                        }
                    },
                    onEdit = { editing = GoalStore.YEARLY_REWARDS to i },
                    onDelete = { saveItems(GoalStore.YEARLY_REWARDS, yearRewards.filterIndexed { j, _ -> i != j }) }
                )
            }
        }
    }
    }

    reveal?.let { (text, label, gold) ->
        GiftReveal(tripEmoji(text), text, label, gold) { reveal = null }
    }

    adding?.let { key ->
        EditDialog(
            title = when (key) {
                GoalStore.REWARDS -> "Hadiah bulanan baru"
                GoalStore.YEARLY_REWARDS -> "Hadiah tahunan baru"
                GoalStore.WISHLIST -> "Wishlist baru"
                GoalStore.PLACES -> "Tempat baru"
                else -> "Target baru"
            },
            initial = "",
            onSave = {
                val period = when (key) {
                    GoalStore.MONTHLY -> current.plusMonths(monthOffset.toLong()).toString()
                    GoalStore.GOALS, GoalStore.YEARLY_REWARDS -> year.toString()
                    else -> ""
                }
                saveItems(key, itemsOf(key) + GoalItem(it, month = period))
                adding = null
            },
            onDismiss = { adding = null }
        )
    }

    editing?.let { (key, index) ->
        val list = itemsOf(key)
        list.getOrNull(index)?.let { item ->
            EditDialog(
                title = "Ubah",
                initial = item.text,
                onSave = { newText ->
                    saveItems(key, list.mapIndexed { j, g -> if (j == index) g.copy(text = newText) else g })
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
    }
}

/** Daftar bernomor satu kolom yang bisa digulir. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WishlistList(
    wishes: List<GoalItem>,
    onAdd: () -> Unit,
    onToggle: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Wishlist",
    emptyHint: String = "Belum ada wishlist. Tulis satu keinginanmu.",
    doneLabel: String = "Terwujud",
    openLabel: String = "Belum terwujud",
    groupDone: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    Column(modifier) {
        SectionTitle("$title ${wishes.count { it.done }}/${wishes.size}", onAdd)
        if (wishes.isEmpty()) {
            Hint(emptyHint)
            return@Column
        }
        Text(
            "Ketuk: tandai ${doneLabel.lowercase()}. Tekan lama: ubah atau hapus.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        // Satu kolom: urutan 1, 2, 3 terbaca lurus ke bawah dan teks tidak terjepit.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Lebar nomor ikut ukuran huruf, supaya "10." tidak terpotong ke baris bawah.
            val numberWidth = 32.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
            // Kelompokkan hanya tampilannya; indeks asli tetap dipakai untuk ubah dan hapus.
            val order = if (groupDone) wishes.indices.sortedBy { wishes[it].done } else wishes.indices.toList()
            order.forEachIndexed { pos, i -> androidx.compose.runtime.key(i) {
                val wish = wishes[i]
                if (groupDone && (pos == 0 || wishes[order[pos - 1]].done != wish.done)) {
                    Text(
                        if (wish.done) doneLabel else "Ingin dikunjungi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurfaceVariant
                    )
                }
                Box(Modifier.fillMaxWidth()) {
                    var menu by remember { mutableStateOf(false) }
                    var taps by remember { mutableIntStateOf(0) }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .tap3D(taps)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (wish.done) colors.primaryContainer else colors.surface)
                            .combinedClickable(
                                onClick = {
                                    taps++
                                    com.mylittleprogress.ui.Sfx.tick(context, !wish.done)
                                    onToggle(i)
                                },
                                onLongClickLabel = "Ubah atau hapus",
                                onLongClick = { menu = true }
                            )
                            .semantics { stateDescription = if (wish.done) doneLabel else openLabel }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Nomor sejajar dengan baris pertama; teks panjang turun rapi di sampingnya.
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                "${pos + 1}.",
                                Modifier.width(numberWidth).alignByBaseline(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                wish.text,
                                modifier = Modifier.weight(1f).alignByBaseline(),
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (wish.done) TextDecoration.LineThrough else null
                            )
                        }
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Ubah") }, onClick = { menu = false; onEdit(i) })
                        DropdownMenuItem(
                            text = { Text("Hapus", color = colors.error) },
                            onClick = { menu = false; onDelete(i) }
                        )
                    }
                }
            }
        } }
    }
}

private fun goalEmoji(text: String): String {
    val t = text.lowercase()
    return when {
        "qur" in t || "ibadah" in t || "sholat" in t -> "\uD83D\uDCD6"
        "tubuh" in t || "sehat" in t || "badan" in t -> "\uD83D\uDCAA"
        "uang" in t || "nabung" in t || "tabung" in t -> "\uD83D\uDCB0"
        "baca" in t || "belajar" in t || "kuliah" in t -> "\uD83D\uDCDA"
        else -> "\uD83C\uDF1F"
    }
}

private fun tripEmoji(text: String): String {
    val t = text.lowercase()
    return when {
        "pantai" in t || "pulau" in t -> "\uD83C\uDFD6\uFE0F"
        "gunung" in t || "ranu" in t || "bromo" in t || "camp" in t -> "\uD83C\uDFD5\uFE0F"
        "eksplor" in t || "kota" in t -> "\uD83E\uDDED"
        else -> "\u2708\uFE0F"
    }
}

@Composable
internal fun Ring(value: Float, color: Color) {
    val shown by animateFloatAsState(value, tween(700), label = "lingkaran")
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { shown },
            modifier = Modifier.fillMaxSize(),
            color = color,
            trackColor = color.copy(alpha = 0.2f),
            strokeWidth = 7.dp
        )
        Text("${(value * 100).toInt()}%", color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionTitle(title: String, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FilledTonalButton(onClick = onAdd) { Text("+ Tambah") }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ItemCard(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    crossed: Boolean = false,
    highlight: Boolean = false,
    actionLabel: String? = null,
    grand: Boolean = false,
    glow: Boolean = false,
    clean: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val effect = if (grand) Modifier.grand3D(taps, glow) else Modifier.tap3D(taps)
    val context = LocalContext.current
    // Satu sapuan cahaya lembut setiap kali target bulanan baru dicentang.
    val shine = remember { Animatable(0f) }
    val reduceMotion = rememberReduceMotion()
    LaunchedEffect(taps) {
        shine.snapTo(0f)
        if (clean && taps > 0 && crossed && !reduceMotion) shine.animateTo(1f, tween(750))
    }
    fun press() {
        taps++
        if (clean) com.mylittleprogress.ui.Sfx.tick(context, !crossed)
        if (grand) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        onClick()
    }
    Card(
        modifier = Modifier.fillMaxWidth().flipIn(1).then(effect)
            .drawWithContent {
                drawContent()
                val p = shine.value
                if (p > 0f && p < 1f) {
                    val x = -size.width * 0.4f + 1.8f * size.width * p
                    drawRoundRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, colors.primary.copy(alpha = 0.22f), Color.Transparent),
                            start = androidx.compose.ui.geometry.Offset(x, 0f),
                            end = androidx.compose.ui.geometry.Offset(x + size.width * 0.4f, 0f)
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())
                    )
                }
            }
            .animateContentSize(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = if (highlight) colors.primaryContainer else colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.clickable { press() }.padding(start = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(52.dp).clip(MaterialTheme.shapes.small).background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) { Text(emoji, style = MaterialTheme.typography.headlineSmall) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (crossed) TextDecoration.LineThrough else null
                )
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                if (actionLabel != null) Button(onClick = { press() }) { Text(actionLabel) }
            }
            Box {
                TextButton(
                    onClick = { menu = true },
                    modifier = Modifier.semantics { contentDescription = "Menu $title" }
                ) { Text("\u22EE") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Ubah") }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(
                        text = { Text("Hapus", color = colors.error) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditDialog(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    GlassAlert(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it.take(80) }) },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Kartu miring ke dalam (3D) lalu memantul kembali setiap kali [taps] bertambah. */
@Composable
private fun Modifier.tap3D(taps: Int): Modifier {
    if (rememberReduceMotion()) return this
    val press = remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            press.animateTo(1f, tween(110))
            press.animateTo(
                0f,
                androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 300f)
            )
        }
    }
    return graphicsLayer {
        val p = press.value
        rotationX = 8f * p
        scaleX = 1f - 0.035f * p
        scaleY = 1f - 0.035f * p
        cameraDistance = 10f * density
    }
}

/** Kartu muncul dengan membalik ke depan (3D). */
@Composable
internal fun Modifier.flipIn(order: Int): Modifier {
    if (rememberReduceMotion()) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(450, delayMillis = order * 90)) }
    return graphicsLayer {
        rotationX = -50f * (1f - progress.value)
        alpha = progress.value
        cameraDistance = 14f * density
    }
}
