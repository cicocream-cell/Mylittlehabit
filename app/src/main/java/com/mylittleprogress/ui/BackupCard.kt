package com.mylittleprogress.ui

import android.util.Log
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.AppDatabase
import com.mylittleprogress.widget.HabitWidgetProvider
import com.mylittleprogress.StreakFreezeStore
import com.mylittleprogress.DailyReflectionStore
import com.mylittleprogress.HabitArchiveStore
import com.mylittleprogress.data.CategoryEntity
import com.mylittleprogress.data.CompletionEntity
import com.mylittleprogress.data.HabitEntity
import com.mylittleprogress.data.MAX_CATEGORIES
import com.mylittleprogress.data.MAX_CATEGORY_LENGTH
import com.mylittleprogress.data.MAX_TARGET
import com.mylittleprogress.data.PALETTE_SIZE
import com.mylittleprogress.data.ProgressEntity
import com.mylittleprogress.reminder.HabitReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class RestoredHabit(
    val oldId: Long,
    val name: String,
    val createdAt: Long,
    val daysMask: Int,
    val note: String,
    val remindAt: Int,
    val targetValue: Int,
    val unit: String,
    val category: String,
    val isQuit: Boolean
)

private data class RestoredCompletion(val oldHabitId: Long, val date: String)

private data class RestoredCategory(val name: String, val colorIndex: Int)

private data class RestoredProgress(val oldHabitId: Long, val date: String, val amount: Int)

object BackupManager {
    private const val FAR_PAST = "0000-01-01"
    private const val FAR_FUTURE = "9999-12-31"
    private const val APP_TAG = "MyLittleProgress"

    // Isi file cadangan sebagai teks JSON. Tanpa cap waktu, jadi data yang sama selalu menghasilkan
    // teks yang sama (dipakai cadangan otomatis untuk mendeteksi perubahan).
    suspend fun buildJson(context: Context): String = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val dao = AppDatabase.get(app).habitDao()
        val habits = dao.observeHabits(LocalDate.now().toString()).first()
        val infoById = dao.observeHabitInfos().first().associateBy { it.id }
        val completions = dao.observeAllCompletions().first()
        val progress = dao.observeAllProgress().first()
        val categories = dao.observeCategories().first()

        val habitsJson = JSONArray()
        for (i in habits.indices) {
            val item = JSONObject()
            item.put("id", habits[i].id)
            item.put("name", habits[i].name)
            item.put("daysMask", habits[i].daysMask)
            item.put("note", habits[i].note)
            item.put("remindAt", habits[i].remindAt)
            item.put("targetValue", habits[i].targetValue)
            item.put("unit", habits[i].unit)
            item.put("category", habits[i].category)
            item.put("isQuit", habits[i].isQuit)
            val created = infoById[habits[i].id]?.createdAt ?: System.currentTimeMillis()
            item.put("createdAt", created)
            habitsJson.put(item)
        }

        val completionsJson = JSONArray()
        for (c in completions.sortedWith(compareBy({ it.habitId }, { it.date }))) {
            val item = JSONObject()
            item.put("habitId", c.habitId)
            item.put("date", c.date)
            completionsJson.put(item)
        }

        val categoriesJson = JSONArray()
        for (c in categories) {
            val item = JSONObject()
            item.put("name", c.name)
            item.put("colorIndex", c.colorIndex)
            categoriesJson.put(item)
        }

        val progressJson = JSONArray()
        for (a in progress.sortedWith(compareBy({ it.habitId }, { it.date }))) {
            val item = JSONObject()
            item.put("habitId", a.habitId)
            item.put("date", a.date)
            item.put("amount", a.amount)
            progressJson.put(item)
        }

        val notesJson = JSONObject()
        val notePrefs = app.getSharedPreferences("day_notes", Context.MODE_PRIVATE)
        for (entry in notePrefs.all.entries.sortedBy { it.key }) {
            val value = entry.value
            if (value is String) notesJson.put(entry.key, value)
        }

        val quotesJson = JSONArray()
        for (q in QuoteStore.load(app)) quotesJson.put(q)

        val reflectionsJson = DailyReflectionStore.toJson(app)

        val frozenJson = JSONArray()
        for (d in StreakFreezeStore.allDates(app).sorted()) frozenJson.put(d)

        val archivedJson = JSONArray()
        for (id in HabitArchiveStore.getIds(app).sorted()) archivedJson.put(id)

        ThemeStore.init(app)

        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("version", 8)
        root.put(GoalStore.GOALS, GoalStore.toJson(app, GoalStore.GOALS))
        root.put(GoalStore.REWARDS, GoalStore.toJson(app, GoalStore.REWARDS))
        root.put(GoalStore.MONTHLY, GoalStore.toJson(app, GoalStore.MONTHLY))
        root.put(GoalStore.YEARLY_REWARDS, GoalStore.toJson(app, GoalStore.YEARLY_REWARDS))
        root.put(GoalStore.WISHLIST, GoalStore.toJson(app, GoalStore.WISHLIST))
        root.put(GoalStore.PLACES, GoalStore.toJson(app, GoalStore.PLACES))
        root.put("mandala", MandalaStore.load(app))
        root.put("categories", categoriesJson)
        root.put("habits", habitsJson)
        root.put("completions", completionsJson)
        root.put("progress", progressJson)
        root.put("notes", notesJson)
        root.put("quotes", quotesJson)
        root.put("reviews", ReviewStore.toJson(app))
        root.put("reflections", reflectionsJson)
        root.put("frozenDates", frozenJson)
        root.put("archivedIds", archivedJson)
        root.put("themePalette", ThemeStore.selectedId)

        root.toString()
    }

    suspend fun backup(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = buildJson(context)
            val output = context.applicationContext.contentResolver.openOutputStream(uri, "wt")
                ?: return@withContext false
            output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Exception) {
            Log.e("BackupCard", "Gagal menyimpan cadangan", e)
            false
        }
    }

    suspend fun restore(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            val input = app.contentResolver.openInputStream(uri) ?: return@withContext false
            val text = input.use { String(it.readBytes(), Charsets.UTF_8) }

            // Baca dan periksa semuanya dulu, sebelum ada data yang diubah.
            val root = JSONObject(text)
            if (root.optString("app") != APP_TAG) return@withContext false

            val habitsJson = root.getJSONArray("habits")
            val restoredHabits = ArrayList<RestoredHabit>()
            for (i in 0 until habitsJson.length()) {
                val item = habitsJson.getJSONObject(i)
                val name = item.getString("name").trim()
                if (name.isEmpty()) return@withContext false
                // Cadangan lama (versi 1) belum punya jadwal dan catatan: pakai bawaan.
                val mask = (item.optInt("daysMask", ALL_DAYS) and ALL_DAYS)
                    .takeIf { it != 0 } ?: ALL_DAYS
                val note = item.optString("note", "").trim().take(200)
                // Cadangan lama belum punya pengingat per kebiasaan: tanpa pengingat.
                val remindAt = item.optInt("remindAt", -1).takeIf { it in 0 until 1440 } ?: -1
                // Cadangan lama belum punya target angka: kebiasaan ya/tidak biasa.
                val targetValue = item.optInt("targetValue", 0).takeIf { it in 0..MAX_TARGET } ?: 0
                val unit = if (targetValue > 0) item.optString("unit", "").trim().take(12) else ""
                val category = item.optString("category", "").trim().take(16)
                restoredHabits.add(
                    RestoredHabit(
                        item.getLong("id"), name, item.getLong("createdAt"),
                        mask, note, remindAt, targetValue, unit, category,
                        item.optBoolean("isQuit", false)
                    )
                )
            }

            val completionsJson = root.optJSONArray("completions") ?: JSONArray()
            val restoredCompletions = ArrayList<RestoredCompletion>()
            for (i in 0 until completionsJson.length()) {
                val item = completionsJson.getJSONObject(i)
                restoredCompletions.add(
                    RestoredCompletion(item.getLong("habitId"), item.getString("date"))
                )
            }

            // Daftar kategori (cadangan lama tidak punya: dibentuk dari kategori kebiasaan).
            val categoriesJson = root.optJSONArray("categories") ?: JSONArray()
            val restoredCategories = ArrayList<RestoredCategory>()
            fun addRestoredCategory(rawName: String, colorIndex: Int) {
                val name = rawName.trim().take(MAX_CATEGORY_LENGTH)
                if (name.isEmpty()) return
                if (restoredCategories.size >= MAX_CATEGORIES) return
                if (restoredCategories.any { it.name.equals(name, ignoreCase = true) }) return
                restoredCategories.add(RestoredCategory(name, colorIndex))
            }
            for (i in 0 until categoriesJson.length()) {
                val item = categoriesJson.getJSONObject(i)
                addRestoredCategory(
                    item.getString("name"),
                    item.optInt("colorIndex", i).let { Math.floorMod(it, PALETTE_SIZE) }
                )
            }
            for (h in restoredHabits) {
                addRestoredCategory(h.category, restoredCategories.size % PALETTE_SIZE)
            }

            val progressJson = root.optJSONArray("progress") ?: JSONArray()
            val restoredProgress = ArrayList<RestoredProgress>()
            for (i in 0 until progressJson.length()) {
                val item = progressJson.getJSONObject(i)
                val amount = item.getInt("amount")
                if (amount > 0) {
                    restoredProgress.add(
                        RestoredProgress(
                            item.getLong("habitId"),
                            item.getString("date"),
                            amount.coerceAtMost(MAX_TARGET)
                        )
                    )
                }
            }

            val notesJson = root.optJSONObject("notes") ?: JSONObject()
            val quotesJson = root.optJSONArray("quotes") ?: JSONArray()

            // Teks catatan dan kutipan juga dibaca dulu, supaya kesalahan ketahuan sebelum data diubah.
            val notes = HashMap<String, String>()
            val keys = notesJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                notes[key] = notesJson.getString(key)
            }
            val quotes = ArrayList<String>()
            for (i in 0 until quotesJson.length()) quotes.add(quotesJson.getString(i))

            val reviewsJson = root.optJSONObject("reviews")
            val reflectionsJson = root.optJSONObject("reflections")
            val reflections = HashMap<String, String>()
            if (reflectionsJson != null) {
                val rKeys = reflectionsJson.keys()
                while (rKeys.hasNext()) {
                    val k = rKeys.next()
                    reflections[k] = reflectionsJson.getString(k)
                }
            }
            val frozenJson = root.optJSONArray("frozenDates")
            val frozenDates = if (frozenJson != null) {
                (0 until frozenJson.length()).map { frozenJson.getString(it) }.toSet()
            } else {
                null
            }
            val archivedJson = root.optJSONArray("archivedIds")
            val oldArchivedIds = if (archivedJson != null) {
                (0 until archivedJson.length()).map { archivedJson.getLong(it) }.toSet()
            } else {
                null
            }
            val restoredPalette = if (root.has("themePalette")) root.optInt("themePalette", 0) else null

            // Cadangan lama tidak punya daftar ini: data yang ada dibiarkan.
            val goals = root.optJSONArray(GoalStore.GOALS)?.let { GoalStore.parse(it) }
            val rewards = root.optJSONArray(GoalStore.REWARDS)?.let { GoalStore.parse(it) }

            val monthly = root.optJSONArray(GoalStore.MONTHLY)?.let { GoalStore.parse(it) }

            val yearRewards = root.optJSONArray(GoalStore.YEARLY_REWARDS)?.let { GoalStore.parse(it) }

            val wishlist = root.optJSONArray(GoalStore.WISHLIST)?.let { GoalStore.parse(it) }
            val places = root.optJSONArray(GoalStore.PLACES)?.let { GoalStore.parse(it) }
            val mandala = root.optJSONObject("mandala")

            // Mulai mengganti data. Satu transaksi: berhasil semua, atau tidak berubah sama sekali.
            val db = AppDatabase.get(app)
            val dao = db.habitDao()
            val oldIds = ArrayList<Long>()
            val reminders = ArrayList<Pair<Long, Int>>()
            val idMap = HashMap<Long, Long>()
            db.withTransaction {
                for (h in dao.observeHabitInfos().first()) {
                    oldIds.add(h.id)
                    dao.deleteHabit(h.id)
                }

                dao.clearCategories()
                for ((index, c) in restoredCategories.withIndex()) {
                    dao.insertCategory(CategoryEntity(name = c.name, colorIndex = c.colorIndex, sortOrder = index))
                }

                for ((index, h) in restoredHabits.withIndex()) {
                    val newId = dao.insertHabit(
                        HabitEntity(
                            name = h.name,
                            createdAt = h.createdAt,
                            daysMask = h.daysMask,
                            note = h.note,
                            remindAt = h.remindAt,
                            sortOrder = index,
                            targetValue = h.targetValue,
                            unit = h.unit,
                            category = restoredCategories
                                .firstOrNull { it.name.equals(h.category, ignoreCase = true) }
                                ?.name ?: "",
                            isQuit = h.isQuit
                        )
                    )
                    idMap[h.oldId] = newId
                    reminders.add(newId to h.remindAt)
                }
                for (c in restoredCompletions) {
                    val newId = idMap[c.oldHabitId]
                    if (newId != null) dao.insertCompletion(CompletionEntity(newId, c.date))
                }
                for (a in restoredProgress) {
                    val newId = idMap[a.oldHabitId]
                    if (newId != null) dao.upsertProgress(ProgressEntity(newId, a.date, a.amount))
                }
            }

            val noteEditor = app.getSharedPreferences("day_notes", Context.MODE_PRIVATE).edit()
            noteEditor.clear()
            for ((key, value) in notes) noteEditor.putString(key, value)
            noteEditor.apply()
            QuoteStore.save(app, quotes)
            if (reviewsJson != null) ReviewStore.restore(app, reviewsJson)
            if (reflectionsJson != null) {
                DailyReflectionStore.replaceAll(app, reflections)
            }
            if (frozenDates != null) {
                app.getSharedPreferences("streak_freeze", Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet("frozen_dates", HashSet(frozenDates))
                    .apply()
                StreakFreezeStore.changes.value++
            }
            goals?.let { GoalStore.save(app, GoalStore.GOALS, it) }
            rewards?.let { GoalStore.save(app, GoalStore.REWARDS, it) }
            monthly?.let { GoalStore.save(app, GoalStore.MONTHLY, it) }
            yearRewards?.let { GoalStore.save(app, GoalStore.YEARLY_REWARDS, it) }
            wishlist?.let { GoalStore.save(app, GoalStore.WISHLIST, it) }
            places?.let { GoalStore.save(app, GoalStore.PLACES, it) }
            mandala?.let { MandalaStore.save(app, it) }

            if (oldArchivedIds != null) {
                val mapped = oldArchivedIds.mapNotNull { idMap[it] }.toSet()
                app.getSharedPreferences("habit_archive", Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet("archived_ids", HashSet(mapped.map { it.toString() }))
                    .apply()
                HabitArchiveStore.reload(app)
            }
            if (restoredPalette != null) {
                ThemeStore.select(app, AppThemePalette.fromId(restoredPalette))
            }
            HabitWidgetProvider.refresh(app)

            // Pengingat diatur setelah data tersimpan.
            runCatching {
                for (id in oldIds) HabitReminderScheduler.cancel(app, id)
                for ((id, remindAt) in reminders) HabitReminderScheduler.schedule(app, id, remindAt)
            }

            true
        } catch (e: Exception) {
            Log.e("BackupCard", "Gagal memulihkan cadangan", e)
            false
        }
    }
}

@Composable
fun BackupCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = BackupManager.backup(context, uri)
                message = if (ok) "Cadangan tersimpan." else "Gagal menyimpan cadangan."
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestore = uri
    }

    // Cadangan otomatis: pilih file sekali, lalu disalin sendiri setiap aplikasi ditutup.
    val tick = AutoBackup.changeTick
    val autoOn = remember(tick) { AutoBackup.isEnabled(context) }
    val autoTime = remember(tick) { AutoBackup.lastBackupAt(context) }
    val autoFailed = remember(tick) { AutoBackup.hasFailed(context) }

    val autoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            AutoBackup.enable(context, uri)
            scope.launch {
                val ok = AutoBackup.run(context, force = true)
                message = if (ok) {
                    "Cadangan otomatis aktif."
                } else {
                    "Gagal menulis ke lokasi itu. Coba pilih lokasi lain."
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(onClick = {
                message = null
                createLauncher.launch("MyLittleProgress-" + LocalDate.now().toString() + ".json")
            }) { Text("Simpan cadangan") }
            TextButton(onClick = {
                message = null
                openLauncher.launch(
                    arrayOf("application/json", "text/plain", "application/octet-stream")
                )
            }) { Text("Pulihkan") }
        }
        Spacer(Modifier.height(8.dp))
        Text("Cadangan otomatis", style = MaterialTheme.typography.labelLarge)
        val autoStatus = when {
            !autoOn -> "Mati. Aktifkan supaya data disalin sendiri ke file pilihan Anda setiap aplikasi ditutup."
            autoFailed -> "Aktif, tetapi gagal menulis ke lokasi cadangan. Pilih lokasi lagi."
            autoTime > 0L -> "Aktif. Terakhir: " + Instant.ofEpochMilli(autoTime)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM yyyy HH.mm", Locale("id", "ID")))
            else -> "Aktif. Menunggu perubahan data."
        }
        Text(
            autoStatus,
            style = MaterialTheme.typography.bodySmall,
            color = if (autoOn && autoFailed) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            if (autoOn) {
                TextButton(onClick = {
                    message = null
                    autoLauncher.launch("MyLittleProgress-otomatis.json")
                }) { Text("Ganti lokasi") }
                TextButton(onClick = {
                    message = null
                    AutoBackup.disable(context)
                }) { Text("Matikan") }
            } else {
                TextButton(onClick = {
                    message = null
                    autoLauncher.launch("MyLittleProgress-otomatis.json")
                }) { Text("Aktifkan") }
            }
        }
        val info = message
        if (info != null) {
            Text(
                info,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    val chosen = pendingRestore
    if (chosen != null) {
        GlassAlert(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Pulihkan data?") },
            text = {
                Text("Semua data sekarang akan diganti dengan isi file cadangan. Tindakan ini tidak bisa dibatalkan.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    scope.launch {
                        val ok = BackupManager.restore(context, chosen)
                        message = if (ok) {
                            "Data dipulihkan. Tutup lalu buka aplikasi lagi."
                        } else {
                            "File cadangan tidak cocok atau rusak. Data tidak diubah."
                        }
                    }
                }) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Batal") }
            }
        )
    }
}
