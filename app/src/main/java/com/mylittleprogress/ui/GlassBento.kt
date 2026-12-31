package com.mylittleprogress.ui

import android.graphics.Bitmap
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.random.Random

/** Butiran halus, dibuat sekali lalu diulang seperti ubin. */
@Composable
private fun rememberGrain(): Brush = remember {
    val size = 128
    val random = Random(7)
    val pixels = IntArray(size * size) {
        val v = random.nextInt(256)
        android.graphics.Color.argb(16, v, v, v)
    }
    val image = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}

/** Dialog bergaya kaca: latar buram, semburat warna tema, dan grain. */
@Composable
fun GlassDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String = "Simpan",
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 60 }
            }
        }
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(28.dp)
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
        Column(
            Modifier
                .flipIn(0)
                .heightIn(max = maxHeight)
                .clip(shape)
                .background(colors.surface.copy(alpha = 0.92f))
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.28f),
                            Color.Transparent,
                            colors.tertiary.copy(alpha = 0.22f)
                        )
                    )
                )
                .background(rememberGrain())
                .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                .padding(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(6.dp))
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) { Text("Batal") }
                Button(onClick = onSave) { Text(saveLabel) }
            }
        }
    }
}

/** Satu kotak kaca dalam susunan bento. */
@Composable
fun BentoTile(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = if (dark) 0.07f else 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.8f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Pengganti AlertDialog dengan gaya kaca yang sama. */
@Composable
fun GlassAlert(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismissRequest) {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(28.dp)
        Column(
            modifier
                .flipIn(0)
                .fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.9f).dp)
                .clip(shape)
                .background(colors.surface)
                .background(
                    Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.22f), Color.Transparent, colors.tertiary.copy(alpha = 0.18f))
                    )
                )
                .background(rememberGrain())
                .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            title?.let { ProvideTextStyle(MaterialTheme.typography.titleLarge, it) }
            text?.let {
                Box(Modifier.weight(1f, fill = false)) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, it)
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}
