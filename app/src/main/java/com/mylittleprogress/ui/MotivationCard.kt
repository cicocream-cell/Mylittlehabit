package com.mylittleprogress.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mylittleprogress.Motivation
import java.time.LocalDate

@Composable
fun MotivationCard(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    streakBroken: Boolean = false,
    custom: List<String> = emptyList()
) {
    val mood = Motivation.moodFor(done, total, streakBroken)
    val text = remember(mood, custom) { Motivation.quote(mood, LocalDate.now(), custom) }

    Column(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        NoteCard(Modifier.padding(top = 12.dp))
    }
}
