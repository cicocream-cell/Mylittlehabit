package com.mylittleprogress

import android.util.Log
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val REPO = "cicocream-cell/MyLittleProgress-rilis"

data class UpdateInfo(val version: String, val pageUrl: String)

private fun versionParts(v: String): List<Int> =
    v.trim().removePrefix("v").removePrefix("V")
        .split(".", "-", "_")
        .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }

private fun isNewer(remote: String, local: String): Boolean {
    val a = versionParts(remote)
    val b = versionParts(local)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

suspend fun checkForUpdate(currentVersion: String): UpdateInfo? =
    withContext(Dispatchers.IO) {
        try {
            val conn = (URL("https://api.github.com/repos/$REPO/releases/latest")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            if (tag.isBlank() || !isNewer(tag, currentVersion)) return@withContext null
            val url = json.optString("html_url")
            if (!url.startsWith("https://github.com/$REPO/")) return@withContext null
            UpdateInfo(tag.removePrefix("v"), url)
        } catch (e: Exception) {
            Log.w("UpdateChecker", "Gagal memeriksa pembaruan", e)
            null
        }
    }

@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var dismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val current = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            Log.w("UpdateChecker", "Gagal membaca versionName", e)
            ""
        }
        if (current.isNotBlank()) info = checkForUpdate(current)
    }

    val update = info
    if (update != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text("Versi baru tersedia") },
            text = { Text("My Little Progress ${update.version} sudah tersedia. Unduh sekarang?") },
            confirmButton = {
                TextButton(onClick = {
                    dismissed = true
                    if (update.pageUrl.startsWith("https://github.com/$REPO/")) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.pageUrl)))
                    }
                }) { Text("Unduh") }
            },
            dismissButton = {
                TextButton(onClick = { dismissed = true }) { Text("Nanti") }
            }
        )
    }
}
