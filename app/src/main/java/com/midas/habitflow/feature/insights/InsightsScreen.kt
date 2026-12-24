package com.midas.habitflow.feature.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BentoBadge
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoRose
import com.midas.habitflow.core.designsystem.EmptyStateScene
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.rememberDateFormatter
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.domain.model.HabitAppearance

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
                    text = tr("Insights"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                BentoBadge(text = "Wins only", background = BentoButter, rotation = 4f)
            }

            if (!state.hasData) {
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(30.dp),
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
                            text = tr("Your progress will show up here"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = tr("After your first check-in, you'll see your 7-day rhythm and wins."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InsightStat(
                        value = "${state.completionRatePercent}%",
                        label = tr("Completion (7 days)"),
                        color = BentoButter,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    InsightStat(
                        value = state.totalCheckIns.toString(),
                        label = tr("Total check-ins"),
                        color = BentoPeach,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }

                state.bestHabitName?.let { name ->
                    BentoCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(28.dp),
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
                                    text = tr("TOP HABIT"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = tr(name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(BentoButter)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = BentoInk,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = tr("{0}-day streak", state.bestHabitStreak),
                                    color = BentoInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }

                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr("Last 7 days"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            BentoBadge(text = "this week", background = BentoRose, rotation = 3f)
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
    BentoCard(
        modifier = modifier,
        color = color,
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.5).sp,
                color = BentoInk,
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BentoInk.copy(alpha = 0.70f),
            )
        }
    }
}

@Composable
private fun WeekBars(week: List<DayInsight>) {
    val maxTotal = week.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1
    val fullDay = rememberDateFormatter("EEEE, MMM d")
    val dayLetter = rememberDateFormatter("EEEEE")
    val strings = LocalStrings.current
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
                            strings.t("{0}: {1} of {2} habits done", day.date.format(fullDay), day.done, day.total)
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
                        .height((96 * animatedFraction).coerceAtLeast(10f).dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(if (isToday) BentoLilac else BentoButter),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = day.date.format(dayLetter),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday) FontWeight.Black else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
