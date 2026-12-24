package com.mylittleprogress.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import com.mylittleprogress.R

// Gambarnya dibuat oleh tools/generate_badges.py.
internal fun badgeArtRes(title: String): Int? = when (title) {
    "Langkah pertama" -> R.drawable.badge_langkah
    "10 centang" -> R.drawable.badge_centang_10
    "100 centang" -> R.drawable.badge_centang_100
    "500 centang" -> R.drawable.badge_centang_500
    "Streak 7 hari" -> R.drawable.badge_streak_7
    "Streak 30 hari" -> R.drawable.badge_streak_30
    "Streak 100 hari" -> R.drawable.badge_streak_100
    "7 hari sempurna" -> R.drawable.badge_sempurna_7
    "30 hari sempurna" -> R.drawable.badge_sempurna_30
    "Bangkit lagi" -> R.drawable.badge_bangkit_1
    "Bangkit 3 kali" -> R.drawable.badge_bangkit_3
    else -> null
}

/** Ilustrasi lencana. Yang belum terbuka tampil abu-abu dan pudar. */
@Composable
fun BadgeArt(title: String, unlocked: Boolean, modifier: Modifier = Modifier) {
    val res = badgeArtRes(title) ?: return
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = if (unlocked) modifier else modifier.alpha(0.55f),
        colorFilter = if (unlocked) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    )
}
