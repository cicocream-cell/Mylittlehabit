package com.mylittleprogress.ui

import kotlin.math.roundToInt
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp

/** Efek mengecil halus saat disentuh. */
fun Modifier.pressScale(
    onClickLabel: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduce = rememberReduceMotion()
    val s by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    this
        .scale(s)
        .clickable(
            interactionSource = source,
            indication = null,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick
        )
}

/** Bar progres (0f..1f) yang terisi dengan transisi halus. */
@Composable
fun SmoothProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduce) 0 else 600),
        label = "progress"
    )
    val target = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
                stateDescription = "${(target * 100).roundToInt()} persen"
            }
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

/** Tombol centang bulat: warna dan ukuran beranimasi saat status berubah. */
@Composable
fun CheckDot(
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val reduce = rememberReduceMotion()
    val haptic = rememberHaptic()
    val bg by animateColorAsState(
        targetValue = if (done) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(if (reduce) 0 else 250),
        label = "checkBg"
    )
    val pop by animateFloatAsState(
        targetValue = if (done || reduce) 1f else 0.92f,
        animationSpec = if (reduce) tween(0) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkPop"
    )
    // Area sentuh 48dp (standar aksesibilitas); lingkaran yang terlihat tetap 36dp.
    Box(
        modifier
            .size(48.dp)
            .toggleable(
                value = done,
                role = Role.Checkbox,
                onValueChange = {
                    haptic()
                    onToggle()
                }
            )
            .semantics {
                if (label != null) contentDescription = label
                stateDescription = if (done) "Selesai" else "Belum selesai"
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(36.dp)
                .scale(pop)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Text(
                    "✓",
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.clearAndSetSemantics { }
                )
            }
        }
    }
}
