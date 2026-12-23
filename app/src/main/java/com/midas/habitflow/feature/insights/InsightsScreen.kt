package com.midas.habitflow.feature.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BrutalCard
import com.midas.habitflow.core.designsystem.BrutalInk
import com.midas.habitflow.core.designsystem.BrutalLime
import com.midas.habitflow.core.designsystem.BrutalPink
import com.midas.habitflow.core.designsystem.BrutalSun
import com.midas.habitflow.core.designsystem.BrutalViolet
import com.midas.habitflow.core.designsystem.EmptyStateScene
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.Sticker
import com.midas.habitflow.domain.model.HabitAppearance
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayLetter = DateTimeFormatter.ofPattern("E", Locale.US)
private val FullDay = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)

@Composable
fun InsightsScreen(
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Sticker(text = "Wins only", background = BrutalSun, rotation = 4f)
            }

            if (!state.hasData) {
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EmptyStateScene(
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .size(width = 190.dp, height = 140.dp),
                        )
                        Text(
                            text = "Your progress will show up here",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "After your first check-in, you'll see your 7-day rhythm and wins.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InsightStat(
                        value = "${state.completionRatePercent}%",
                        label = "Completion (7 days)",
                        color = BrutalLime,
                        modifier = Modifier.weight(1f),
                    )
                    InsightStat(
                        value = state.totalCheckIns.toString(),
                        label = "Total check-ins",
                        color = BrutalPink,
                        modifier = Modifier.weight(1f),
                    )
                }

                state.bestHabitName?.let { name ->
                    BrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HabitIconBadge(
                                iconKey = HabitAppearance.suggestIconKey(name),
                                colorKey = HabitAppearance.suggestColorKey(name),
                                size = 42.dp,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "TOP HABIT",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BrutalSun)
                                    .border(1.5.dp, BrutalInk, CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = BrutalInk,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${state.bestHabitStreak}-day streak",
                                    color = BrutalInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }

                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Last 7 days",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            Sticker(text = "this week", background = BrutalLime, rotation = 3f)
                        }
                        Spacer(Modifier.height(14.dp))
                        WeekBars(week = state.week)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InsightStat(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    BrutalCard(
        modifier = modifier,
        color = color,
        shape = RoundedCornerShape(20.dp),
        shadowOffset = 3.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = BrutalInk,
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrutalInk.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun WeekBars(week: List<DayInsight>) {
    val maxTotal = week.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        week.forEachIndexed { index, day ->
            val fraction = if (day.total == 0) 0f else day.done.toFloat() / maxTotal
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 550),
                label = "week-bar",
            )
            val isToday = index == week.lastIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {
                        contentDescription =
                            "${day.date.format(FullDay)}: ${day.done} of ${day.total} habits done"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = if (day.total == 0) "–" else "${day.done}/${day.total}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((96 * animatedFraction).coerceAtLeast(8f).dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(if (isToday) BrutalViolet else BrutalSun)
                        .border(2.dp, BrutalInk, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = day.date.format(DayLetter).take(1),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday) FontWeight.Black else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
