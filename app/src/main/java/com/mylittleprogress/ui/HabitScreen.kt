package com.mylittleprogress.ui

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylittleprogress.DayCell
import com.mylittleprogress.HabitViewModel
import com.mylittleprogress.R
import androidx.compose.ui.res.stringResource
import com.mylittleprogress.Period
import com.mylittleprogress.ProgressState
import com.mylittleprogress.data.ALL_DAYS
import com.mylittleprogress.data.HabitWithToday
import com.mylittleprogress.data.PALETTE_SIZE
import java.time.LocalDate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

internal val Track: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant
internal val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitScreen(vm: HabitViewModel) {
    val pager = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val overview by vm.overview.collectAsStateWithLifecycle()
    var openAchievementsTick by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(containerColor = Color.Transparent) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.app_name),
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                )
                overview?.let { ov ->
                    RankChip(Ranks.rankFor(Ranks.points(ov))) {
                        openAchievementsTick++
                        scope.launch { pager.animateScrollToPage(1) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = pager.currentPage,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf(stringResource(R.string.tab_today), stringResource(R.string.tab_progress), stringResource(R.string.tab_settings), "2027").forEachIndexed { i, label ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        content = {
                            Text(
                                label,
                                modifier = Modifier.padding(vertical = 14.dp),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                pageSpacing = 20.dp
            ) { page ->
                val reduce = rememberReduceMotion()
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        if (reduce) return@graphicsLayer
                        val off = ((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
                        transformOrigin = TransformOrigin(if (off > 0f) 1f else 0f, 0.5f)
                        rotationY = -35f * off
                        alpha = 1f - 0.4f * kotlin.math.abs(off)
                        cameraDistance = 16f * density
                    }
                ) {
                when (page) {
                    0 -> TodayTab(vm, Modifier.fillMaxSize())
                    1 -> ProgressPage(vm, Modifier.fillMaxSize(), openAchievementsTick)
                    2 -> SettingsTab(vm, Modifier.fillMaxSize())
                    else -> GoalsTab(Modifier.fillMaxSize())
                }
                }
            }
        }
    }
}

@Composable
private fun ProgressPage(
    vm: HabitViewModel,
    modifier: Modifier = Modifier,
    openAchievementsTick: Int = 0
) {
    var monthly by rememberSaveable { mutableStateOf(false) }

    Column(modifier) {
        Box(Modifier.padding(top = 12.dp)) {
            MenuHeader("Progres", "Lihat perkembanganmu dari waktu ke waktu")
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            listOf(false to stringResource(R.string.period_week), true to stringResource(R.string.period_month)).forEach { (value, label) ->
                TextButton(onClick = { monthly = value }) {
                    Text(
                        label,
                        fontWeight = if (monthly == value) FontWeight.Bold else FontWeight.Normal,
                        color = if (monthly == value) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        ProgressTab(vm, if (monthly) Period.MONTH else Period.WEEK, Modifier.weight(1f), openAchievementsTick)
    }
}
