package com.midas.habitflow.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BrutalButton
import com.midas.habitflow.core.designsystem.BrutalCard
import com.midas.habitflow.core.designsystem.BrutalChoiceChip
import com.midas.habitflow.core.designsystem.BrutalCoral
import com.midas.habitflow.core.designsystem.BrutalInk
import com.midas.habitflow.core.designsystem.BrutalLime
import com.midas.habitflow.core.designsystem.BrutalPink
import com.midas.habitflow.core.designsystem.BrutalSun
import com.midas.habitflow.core.designsystem.BrutalViolet
import com.midas.habitflow.core.designsystem.ConfettiBurst
import com.midas.habitflow.core.designsystem.EmptyStateScene
import com.midas.habitflow.core.designsystem.GlobeGlyph
import com.midas.habitflow.core.designsystem.HabitAppearancePicker
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.Sparkle
import com.midas.habitflow.core.designsystem.StarburstBadge
import com.midas.habitflow.core.designsystem.Sticker
import com.midas.habitflow.core.designsystem.habitColor
import com.midas.habitflow.domain.model.DayStatus
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateLabel = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)

private val QUICK_PICKS = listOf(
    "Drink water",
    "Walk for 5 minutes",
    "Read 10 pages",
    "Stretch",
    "Journal",
    "Make my bed",
)

@Composable
fun HomeScreen(
    onOpenDetail: (Long) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    val completed = state.habits.count { it.streak.checkedToday }
    val bestStreak = state.habits.maxOfOrNull { it.streak.current } ?: 0
    var previousCompleted by remember { mutableIntStateOf(-1) }
    var burstId by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.loading, completed) {
        if (state.loading) return@LaunchedEffect
        if (previousCompleted in 0 until completed) burstId++
        previousCompleted = completed
    }

    LaunchedEffect(state.paywallPlacement) {
        val placement = state.paywallPlacement
        if (placement != null) {
            viewModel.consumePaywallPlacement()
            onOpenPaywall(placement)
        }
    }
    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BrutalButton(
                        onClick = viewModel::openCreateDialog,
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .heightIn(min = 58.dp),
                        shape = RoundedCornerShape(20.dp),
                        shadowOffset = 4.dp,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("New habit", fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                }
            },
        ) { insets ->
            Box(
                modifier = Modifier.padding(insets).fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Sticker(
                                    text = state.today.format(DateLabel),
                                    background = BrutalSun,
                                    rotation = -2f,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            when {
                                state.premium -> BrutalButton(
                                    onClick = onOpenSettings,
                                    containerColor = BrutalViolet,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    shadowOffset = 3.dp,
                                    horizontalPadding = 14.dp,
                                    verticalPadding = 9.dp,
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = BrutalSun,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Pro demo", fontWeight = FontWeight.Black, fontSize = 13.sp)
                                }
                                state.paywallEnabled -> BrutalButton(
                                    onClick = { onOpenPaywall("home_banner") },
                                    containerColor = BrutalViolet,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    shadowOffset = 3.dp,
                                    horizontalPadding = 14.dp,
                                    verticalPadding = 9.dp,
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = BrutalSun,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Try Pro", fontWeight = FontWeight.Black, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                    item {
                        ProgressScene(done = completed, total = state.habits.size, bestStreak = bestStreak)
                    }
                    item {
                        Last7DaysCard(
                            today = state.today,
                            habits = state.habits,
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "My habits",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.habits.isNotEmpty()) {
                                Sticker(
                                    text = if (state.habits.size == 1) "1 habit" else "${state.habits.size} habits",
                                    background = BrutalLime,
                                    rotation = 3f,
                                )
                            }
                        }
                    }
                    if (state.habits.isEmpty()) {
                        item {
                            BrutalCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                shadowOffset = 4.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    EmptyStateScene(Modifier.size(width = 150.dp, height = 112.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "What's one small win?",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Start with something you can do today, like a 5-minute walk. Tap New habit to begin.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                    items(state.habits, key = { it.habit.id }) { item ->
                        HabitRow(
                            item = item,
                            onToggle = { viewModel.toggle(item.habit.id) },
                            onOpenDetail = { onOpenDetail(item.habit.id) },
                            onArchive = { viewModel.archive(item.habit.id) },
                            onDelete = { deletingId = item.habit.id },
                        )
                    }
                }
            }
        }
        ConfettiBurst(trigger = burstId, modifier = Modifier.fillMaxSize())
    }

    if (state.createOpen) {
        CreateHabitDialog(
            error = state.createError,
            existingNames = state.habits.map { it.habit.name },
            onDismiss = viewModel::closeCreateDialog,
            onCreate = { name, source, isCustom, iconKey, colorKey ->
                viewModel.createHabit(name, source, isCustom, iconKey, colorKey)
            },
        )
    }

    state.habits.firstOrNull { it.habit.id == deletingId }?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete habit?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("“${item.habit.name}” and its check-in history will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingId = null
                        viewModel.delete(item.habit.id)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressScene(done: Int, total: Int, bestStreak: Int) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(done, total) {
        if (total > 0) {
            pop.snapTo(0.82f)
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (total == 0) 0f else done.toFloat() / total,
        animationSpec = tween(durationMillis = 550),
        label = "daily-goal-progress",
    )
    val shape = RoundedCornerShape(28.dp)
    val outline = MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .clip(shape)
                .background(outline),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(BrutalLime)
                .border(2.5.dp, outline, shape),
        ) {
            Sparkle(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 62.dp, end = 92.dp)
                    .size(20.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "DAILY GOAL",
                            color = BrutalInk,
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.6.sp,
                        )
                        Text(
                            text = if (total == 0) "Day one" else "$done / $total",
                            color = BrutalInk,
                            fontSize = 54.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-2).sp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = pop.value
                                scaleY = pop.value
                                transformOrigin = TransformOrigin(0f, 1f)
                            },
                        )
                    }
                    StarburstBadge(
                        text = if (total > 0 && done == total) "Yay!" else "GO",
                        color = BrutalSun,
                        size = 64.dp,
                        rotation = 10f,
                    )
                }
                Text(
                    text = when {
                        total == 0 -> "Start small."
                        done == total -> "All done!"
                        done == 0 -> "You've got this."
                        else -> "Keep going!"
                    },
                    color = BrutalInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (total > 0) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, BrutalInk, CircleShape),
                    ) {
                        if (progress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(BrutalViolet),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HeroPill(text = "Timezone-safe streak") {
                        GlobeGlyph(tint = BrutalInk, modifier = Modifier.size(12.dp))
                    }
                    if (bestStreak > 0) {
                        HeroPill(text = "Longest active: ${bestStreak}d") {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = BrutalInk,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPill(text: String, leading: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, BrutalInk, CircleShape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        leading()
        Text(text = text, color = BrutalInk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Last7DaysCard(
    today: java.time.LocalDate,
    habits: List<HabitWithProgress>,
) {
    val dates = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    val scheme = MaterialTheme.colorScheme
    BrutalCard(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Sticker(text = "this week", background = BrutalPink, rotation = 3f)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dates.forEach { date ->
                    val count = habits.count { it.habit.checkedOn(date) }
                    val label = date.format(DateLabel)
                    val isToday = date == today
                    val tileShape = RoundedCornerShape(12.dp)
                    val tint = if (isToday) Color.White else scheme.onSurface
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tileShape)
                            .background(if (isToday) BrutalViolet else scheme.surfaceVariant)
                            .border(2.dp, scheme.outline, tileShape)
                            .padding(vertical = 8.dp)
                            .clearAndSetSemantics {
                                contentDescription = "$label, $count check-ins" +
                                    if (isToday) ", today" else ""
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(date.dayOfWeek.name.take(1), color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(date.dayOfMonth.toString(), color = tint, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        count == 0 -> tint.copy(alpha = .22f)
                                        isToday -> BrutalLime
                                        else -> BrutalCoral
                                    },
                                )
                                .then(
                                    if (count > 0) Modifier.border(1.5.dp, BrutalInk, CircleShape) else Modifier,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitRow(
    item: HabitWithProgress,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val habit = item.habit
    val checked = item.streak.checkedToday
    val scheme = MaterialTheme.colorScheme
    val accent = habitColor(habit.colorKey)
    val haptics = LocalHapticFeedback.current
    val background by animateColorAsState(
        targetValue = if (checked) BrutalLime else scheme.surface,
        label = "check-in-bg",
    )
    val contentColor = if (checked) BrutalInk else scheme.onSurface
    val subtleColor = if (checked) BrutalInk.copy(alpha = 0.72f) else scheme.onSurfaceVariant
    val checkScale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked) {
            checkScale.snapTo(0.8f)
            checkScale.animateTo(1.18f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
            checkScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        } else {
            checkScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
        }
    }
    val shape = RoundedCornerShape(22.dp)
    val outline = scheme.outline
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = if (checked) 2.dp else 4.dp, y = if (checked) 2.dp else 4.dp)
                .clip(shape)
                .background(outline),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(background)
                .border(2.5.dp, outline, shape)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconToggleButton(
                checked = checked,
                onCheckedChange = {
                    if (!checked) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle()
                },
                modifier = Modifier.semantics {
                    contentDescription = if (checked) "Checked in ${habit.name}. Tap to undo"
                    else "Check in ${habit.name}"
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = checkScale.value
                            scaleY = checkScale.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(CircleShape)
                                .background(BrutalViolet)
                                .border(2.dp, BrutalInk, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                        }
                    } else {
                        Canvas(Modifier.matchParentSize()) {
                            val r = size.minDimension / 2f - 1.5.dp.toPx()
                            drawCircle(Color.White, radius = r)
                            drawCircle(outline, radius = r, style = Stroke(2.5.dp.toPx()))
                        }
                    }
                }
            }
            HabitIconBadge(
                iconKey = habit.iconKey,
                colorKey = habit.colorKey,
                size = 42.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(habit.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = contentColor)
                Row(
                    modifier = Modifier.padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.streak.current > 0) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BrutalSun)
                                .border(1.5.dp, BrutalInk, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = BrutalInk,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${item.streak.current}-day streak",
                                color = BrutalInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    } else {
                        Text(
                            "Start a streak today",
                            color = subtleColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                val history = item.last7Days.joinToString { day ->
                    val status = when (day.status) {
                        DayStatus.DONE -> "done"
                        DayStatus.BRIDGE -> "travel day"
                        DayStatus.OPEN -> "open"
                        DayStatus.MISSED -> "missed"
                        DayStatus.UPCOMING -> "upcoming"
                    }
                    "${day.date.format(DateLabel)} $status"
                }
                Row(
                    modifier = Modifier.padding(top = 6.dp).semantics { contentDescription = history },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item.last7Days.forEach { day ->
                        val color = when (day.status) {
                            DayStatus.DONE -> accent
                            DayStatus.BRIDGE -> BrutalSun
                            else -> contentColor.copy(alpha = .14f)
                        }
                        Box(
                            Modifier
                                .size(15.dp, 7.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (day.status == DayStatus.DONE || day.status == DayStatus.BRIDGE) {
                                        Modifier.border(1.dp, BrutalInk, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
            Box {
                var menu by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { menu = true },
                    modifier = Modifier.semantics { contentDescription = "Options for ${habit.name}" },
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = null, tint = contentColor)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("View details") },
                        onClick = { menu = false; onOpenDetail() },
                    )
                    DropdownMenuItem(
                        text = { Text("Archive") },
                        onClick = { menu = false; onArchive() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateHabitDialog(
    error: CreateHabitError?,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onCreate: (name: String, source: String, isCustom: Boolean, iconKey: String, colorKey: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var fromQuickPick by rememberSaveable { mutableStateOf(false) }
    var iconKey by rememberSaveable { mutableStateOf<String?>(null) }
    var colorKey by rememberSaveable { mutableStateOf<String?>(null) }
    val trimmed = name.trim()
    val effectiveIcon = iconKey ?: if (trimmed.isEmpty()) "sparkle" else HabitAppearance.suggestIconKey(trimmed)
    val effectiveColor = colorKey ?: if (trimmed.isEmpty()) "forest" else HabitAppearance.suggestColorKey(trimmed)
    val localDuplicate = existingNames.any { it.trim().equals(trimmed, ignoreCase = true) }
    val localTooLong = trimmed.length > CreateHabitUseCase.MAX_HABIT_NAME_LENGTH
    val valid = trimmed.isNotEmpty() && !localDuplicate && !localTooLong
    val serverError = when (error) {
        CreateHabitError.EMPTY_NAME -> "Give your habit a name."
        CreateHabitError.TOO_LONG -> "Keep it under 40 characters."
        CreateHabitError.DUPLICATE -> "Already on your list."
        CreateHabitError.STORAGE_ERROR -> "Couldn't save. Try again."
        CreateHabitError.FREE_LIMIT, null -> null
    }
    val errorText = when {
        localDuplicate -> "Already on your list."
        localTooLong -> "Keep it under 40 characters."
        else -> serverError
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("New daily habit", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(BrutalSun)
                        .border(2.dp, BrutalInk, RoundedCornerShape(18.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HabitIconBadge(iconKey = effectiveIcon, colorKey = effectiveColor, size = 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrutalInk.copy(alpha = 0.7f),
                        )
                        Text(
                            text = trimmed.ifEmpty { "Your new habit" },
                            style = MaterialTheme.typography.titleMedium,
                            color = BrutalInk,
                            maxLines = 1,
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH) {
                            name = it
                            fromQuickPick = false
                        }
                    },
                    singleLine = true,
                    label = { Text("Habit name") },
                    isError = errorText != null,
                    supportingText = {
                        Text(errorText ?: "${name.length}/${CreateHabitUseCase.MAX_HABIT_NAME_LENGTH}")
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (valid) {
                                onCreate(
                                    trimmed,
                                    if (fromQuickPick) "quick_pick" else "custom",
                                    !fromQuickPick,
                                    effectiveIcon,
                                    effectiveColor,
                                )
                            }
                        },
                    ),
                )
                Spacer(Modifier.height(8.dp))
                HabitAppearancePicker(
                    iconKey = effectiveIcon,
                    colorKey = effectiveColor,
                    onIconSelected = { iconKey = it },
                    onColorSelected = { colorKey = it },
                )
                Text(
                    text = "Quick picks",
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_PICKS.forEach { idea ->
                        BrutalChoiceChip(
                            label = idea,
                            selected = name == idea,
                            onClick = {
                                name = idea
                                fromQuickPick = true
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            BrutalButton(
                onClick = {
                    onCreate(
                        trimmed,
                        if (fromQuickPick) "quick_pick" else "custom",
                        !fromQuickPick,
                        effectiveIcon,
                        effectiveColor,
                    )
                },
                enabled = valid,
                shadowOffset = 3.dp,
            ) {
                Text("Create habit", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
