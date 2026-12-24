package com.mylittleprogress.ui

import android.util.Log
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.mylittleprogress.Achievement
import java.io.File

/** Membuat gambar kartu pencapaian lalu membukanya di menu bagikan Android. */
object ShareCard {
    private const val W = 1080
    private const val H = 1350

    private val GREEN = 0xFF7DBE96.toInt()
    private val ON_GREEN = 0xFF0E2A1A.toInt()

    fun share(context: Context, a: Achievement, line: String) {
        send(context) { render("PENCAPAIAN BARU", a.title, line, GREEN, ON_GREEN, "\u2605") }
    }

    fun shareRank(context: Context, info: RankInfo) {
        val line = "${Ranks.format(info.points)} poin. Bisakah kamu melampauinya?"
        send(context) {
            render("GELAR SAAT INI", info.title, line, info.color, info.onColor, info.level.toString())
        }
    }

    private fun send(context: Context, makeBitmap: () -> Bitmap) {
        try {
            val bitmap = makeBitmap()
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "kartu.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan"))
        } catch (e: Exception) {
            Log.w("ShareCard", "Gagal membagikan kartu pencapaian", e)
        }
    }

    private fun render(
        label: String,
        title: String,
        line: String,
        accent: Int,
        onAccent: Int,
        symbol: String
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val ink = 0xFFE6EBEE.toInt()
        val muted = 0xFF9AA6B0.toInt()

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                0xFF12181D.toInt(), 0xFF1D2A30.toInt(), Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A2128.toInt() }
        c.drawRoundRect(RectF(80f, 150f, W - 80f, H - 150f), 64f, 64f, card)

        val cx = W / 2f
        val cy = 430f
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        c.drawCircle(cx, cy, 130f, circle)
        val mark = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onAccent
            textSize = 150f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText(symbol, cx, cy + 52f, mark)

        val textWidth = W - 2 * 170

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 42f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
        }
        var y = drawCentered(c, label, labelPaint, 640f, textWidth)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 92f
            typeface = Typeface.DEFAULT_BOLD
        }
        y = drawCentered(c, title, titlePaint, y + 28f, textWidth)

        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 48f
        }
        drawCentered(c, line, body, y + 36f, textWidth)

        val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GREEN
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tagline = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 38f
        }
        val footerY = H - 150f - 190f
        val after = drawCentered(c, "My Little Progress", brand, footerY, textWidth)
        drawCentered(c, "Langkah kecil, kemajuan nyata.", tagline, after + 8f, textWidth)

        return bmp
    }

    /** Menggambar teks rata tengah, mengembalikan posisi y di bawah teks. */
    private fun drawCentered(c: Canvas, text: String, paint: TextPaint, top: Float, width: Int): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .build()
        c.save()
        c.translate((W - width) / 2f, top)
        layout.draw(c)
        c.restore()
        return top + layout.height
    }
}
