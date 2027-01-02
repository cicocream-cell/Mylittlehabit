package com.mylittleprogress.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Pemilih berbentuk kapsul melayang dengan penanda yang bergeser. */
@Composable
internal fun FloatingPill(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        // Lebar mengecil bila pilihannya tidak muat di layar.
        val itemWidth = minOf(128.dp, (maxWidth - 8.dp) / labels.size)
        val x by animateDpAsState(itemWidth * selected, label = "pil")
        Surface(shape = CircleShape, color = colors.surface, shadowElevation = 3.dp, tonalElevation = 3.dp) {
            Box(Modifier.padding(4.dp)) {
                Box(Modifier.offset(x = x).size(itemWidth, 44.dp).clip(CircleShape).background(colors.primary))
                Row {
                    labels.forEachIndexed { i, label ->
                        Box(
                            Modifier.size(itemWidth, 44.dp).clip(CircleShape)
                                .selectable(selected = selected == i, role = Role.Tab, onClick = { onSelect(i) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected == i) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
