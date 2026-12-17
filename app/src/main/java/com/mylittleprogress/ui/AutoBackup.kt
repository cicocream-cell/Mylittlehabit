package com.mylittleprogress.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Cadangan otomatis: menyalin data ke satu file pilihan pengguna setiap kali aplikasi ditutup,
 * tetapi hanya bila isinya berubah sejak cadangan terakhir.
 */
object AutoBackup {
    private const val PREFS = "auto_backup"
    private const val KEY_URI = "uri"
    private const val KEY_HASH = "hash"
    private const val KEY_TIME = "time"
    private const val KEY_FAILED = "failed"

    private val mutex = Mutex()

    /** Naik setiap status berubah, supaya tampilan kartu ikut diperbarui. */
    var changeTick by mutableIntStateOf(0)
        private set

    private fun store(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = store(context).getString(KEY_URI, null) != null

    fun lastBackupAt(context: Context): Long = store(context).getLong(KEY_TIME, 0L)

    fun hasFailed(context: Context): Boolean = store(context).getBoolean(KEY_FAILED, false)

    /** Mulai memakai [uri] sebagai file cadangan otomatis (menggantikan lokasi sebelumnya). */
    fun enable(context: Context, uri: Uri) {
        val app = context.applicationContext
        releaseOld(app)
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Sebagian penyedia file tidak mendukung izin permanen; penulisan tetap dicoba.
        }
        store(app).edit()
            .putString(KEY_URI, uri.toString())
            .remove(KEY_HASH)
            .remove(KEY_TIME)
            .putBoolean(KEY_FAILED, false)
            .apply()
        changeTick++
    }

    fun disable(context: Context) {
        val app = context.applicationContext
        releaseOld(app)
        store(app).edit().clear().apply()
        changeTick++
    }

    private fun releaseOld(app: Context) {
        val old = store(app).getString(KEY_URI, null) ?: return
        try {
            app.contentResolver.releasePersistableUriPermission(
                Uri.parse(old),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Boleh dilewati.
        }
    }

    /**
     * Tulis cadangan bila isinya berubah (atau [force]). Mengembalikan true bila file sudah
     * mutakhir, false bila penulisan gagal atau cadangan otomatis belum diaktifkan.
     */
    suspend fun run(context: Context, force: Boolean = false): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val prefs = store(app)
            val target = prefs.getString(KEY_URI, null) ?: return@withContext false
            try {
                val json = BackupManager.buildJson(app)
                val hash = sha256(json)
                val upToDate = prefs.getString(KEY_HASH, null) == hash && !prefs.getBoolean(KEY_FAILED, false)
                if (!force && upToDate) return@withContext true

                val output = app.contentResolver.openOutputStream(Uri.parse(target), "wt")
                    ?: throw IllegalStateException("Lokasi cadangan tidak bisa dibuka")
                output.use { it.write(json.toByteArray(Charsets.UTF_8)) }

                prefs.edit()
                    .putString(KEY_HASH, hash)
                    .putLong(KEY_TIME, System.currentTimeMillis())
                    .putBoolean(KEY_FAILED, false)
                    .apply()
                true
            } catch (e: Exception) {
                prefs.edit().putBoolean(KEY_FAILED, true).apply()
                false
            } finally {
                changeTick++
            }
        }
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
