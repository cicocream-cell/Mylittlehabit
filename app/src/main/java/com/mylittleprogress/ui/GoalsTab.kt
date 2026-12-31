package com.mylittleprogress.ui

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
internal fun GoalsTab(modifier: Modifier = Modifier) {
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

    var editing by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }

    val today = LocalDate.now()
    val current = YearMonth.from(today)
    val previous = current.minusMonths(1)
    HabitArchiveStore.init(context)
    val archived = HabitArchiveStore.archivedIds
    val scores = remember(today, archived) {
        val dao = AppDatabase.get(context).habitDao()
        combine(
            dao.observeHabitInfos(),
            dao.observeCompletionsBetween(previous.atDay(1).toString(), today.toString())
        ) { habits, completions ->
            val active = habits.filter { it.id !in archived }
            val zone = ZoneId.systemDefault()
            monthScore(previous, today, active, completions, zone) to
                monthScore(current, today, active, completions, zone)
        }
    }.collectAsStateWithLifecycle(initialValue = null).value

    val monthName = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))
    val claimed = rewards.any { it.month == previous.toString() }
    val canClaim = scores?.first?.qualifies == true && !claimed

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth().animateContentSize()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target 2027", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${goals.count { it.done }} dari ${goals.size} tercapai")
                goals.forEachIndexed { i, goal ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = goal.done,
                            onCheckedChange = { c -> saveGoals(goals.mapIndexed { j, g -> if (i == j) g.copy(done = c) else g }) }
                        )
                        Text(
                            goal.text,
                            modifier = Modifier.weight(1f),
                            textDecoration = if (goal.done) TextDecoration.LineThrough else null
                        )
                        TextButton(onClick = { editing = true to i }) { Text("Ubah") }
                        TextButton(onClick = { saveGoals(goals.filterIndexed { j, _ -> i != j }) }) { Text("Hapus") }
                    }
                }
                AddField("Target baru") { saveGoals(goals + GoalItem(it)) }
            }
        }

        Card(Modifier.fillMaxWidth().animateContentSize()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hadiah liburan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Capai minimal $REWARD_PERCENT% habit dalam sebulan untuk membuka satu liburan.")
                scores?.let { (last, now) ->
                    Text("Bulan ini: ${now.percent}% (${now.done} dari ${now.possible})")
                    val shown by animateFloatAsState(now.percent / 100f, label = "bulan")
                    LinearProgressIndicator(
                        progress = { shown },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${previous.format(monthName)}: ${last.percent}% \u2013 " + when {
                            claimed -> "hadiah sudah diklaim"
                            last.qualifies -> "pilih satu liburan!"
                            else -> "belum terbuka"
                        },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                rewards.forEachIndexed { i, reward ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(reward.text)
                            if (reward.done) {
                                Text(
                                    "Diklaim untuk ${YearMonth.parse(reward.month).format(monthName)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        if (!reward.done && canClaim) {
                            TextButton(onClick = {
                                saveRewards(rewards.mapIndexed { j, r ->
                                    if (i == j) r.copy(done = true, month = previous.toString()) else r
                                })
                            }) { Text("Klaim") }
                        }
                        TextButton(onClick = { editing = false to i }) { Text("Ubah") }
                        TextButton(onClick = { saveRewards(rewards.filterIndexed { j, _ -> i != j }) }) { Text("Hapus") }
                    }
                }
                AddField("Tempat liburan, mis. pantai") { saveRewards(rewards + GoalItem(it)) }
            }
        }
    }

    editing?.let { (isGoal, index) ->
        val list = if (isGoal) goals else rewards
        list.getOrNull(index)?.let { item ->
            EditDialog(
                initial = item.text,
                onSave = { newText ->
                    val updated = list.mapIndexed { j, g -> if (j == index) g.copy(text = newText) else g }
                    if (isGoal) saveGoals(updated) else saveRewards(updated)
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
    }
}

@Composable
private fun EditDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah") },
        text = { OutlinedTextField(value = text, onValueChange = { text = it.take(80) }) },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun AddField(label: String, onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(80) },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            enabled = text.isNotBlank(),
            onClick = {
                onAdd(text.trim())
                text = ""
            }
        ) { Text("Tambah") }
    }
}
