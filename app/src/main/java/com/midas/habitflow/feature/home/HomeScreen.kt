package com.midas.habitflow.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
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
import com.midas.habitflow.core.designsystem.BrandAmber
import com.midas.habitflow.core.designsystem.BrandGradient
import com.midas.habitflow.core.designsystem.BrandInk
import com.midas.habitflow.core.designsystem.BrandMint
import com.midas.habitflow.core.designsystem.ConfettiBurst
import com.midas.habitflow.core.designsystem.EmptyStateScene
import com.midas.habitflow.core.designsystem.GlobeGlyph
import com.midas.habitflow.core.designsystem.HabitAppearancePicker
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.drawBrandLandscape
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
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = viewModel::openCreateDialog,
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("New habit", fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = state.today.format(DateLabel),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            when {
                                state.premium -> FilledTonalButton(
                                    onClick = onOpenSettings,
                                    colors = ButtonDefaults.filledTonalButtonColors(Color(0xFFFFE6AC), BrandInk),
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = BrandInk,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pro demo", fontWeight = FontWeight.Bold)
                                }
                                state.paywallEnabled -> FilledTonalButton(
                                    onClick = { onOpenPaywall("home_banner") },
                                    colors = ButtonDefaults.filledTonalButtonColors(Color(0xFFFFE6AC), BrandInk),
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = BrandInk,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Try Pro", fontWeight = FontWeight.Bold)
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
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "My habits",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.habits.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "${state.habits.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (state.habits.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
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
            title = { Text("Delete habit?") },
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(BrandGradient),
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawBrandLandscape(
                sunCenter = Offset(size.width * .80f, size.height * .40f),
                sunRadius = minOf(size.height * .22f, size.width * .095f),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp),
        ) {
            Text(
                text = "DAILY GOAL",
                color = BrandMint,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = if (total == 0) "Day one" else "$done / $total",
                color = Color.White,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(0f, 1f)
                },
            )
            Text(
                text = when {
                    total == 0 -> "Start small."
                    done == total -> "All done!"
                    done == 0 -> "You've got this."
                    else -> "Keep going!"
                },
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (total > 0) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(BrandAmber),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(0.78f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeroPill(text = "Timezone-safe streak") {
                    GlobeGlyph(tint = BrandMint, modifier = Modifier.size(12.dp))
                }
                if (bestStreak > 0) {
                    HeroPill(text = "Longest active: ${bestStreak}d") {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = BrandAmber,
                            modifier = Modifier.size(12.dp),
                        )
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
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        leading()
        Text(text = text, color = BrandMint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Last7DaysCard(
    today: java.time.LocalDate,
    habits: List<HabitWithProgress>,
) {
    val dates = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                dates.forEach { date ->
                    val count = habits.count { it.habit.checkedOn(date) }
                    val label = date.format(DateLabel)
                    val isToday = date == today
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(vertical = 8.dp)
                            .clearAndSetSemantics {
                                contentDescription = "$label, $count check-ins" +
                                    if (isToday) ", today" else ""
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val tint = if (isToday) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                        Text(date.dayOfWeek.name.take(1), color = tint, fontSize = 12.sp)
                        Text(date.dayOfMonth.toString(), color = tint, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(
                                    color = when {
                                        count == 0 -> tint.copy(alpha = .18f)
                                        isToday -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    shape = CircleShape,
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
        targetValue = if (checked) scheme.surfaceVariant else scheme.surface,
        label = "check-in-bg",
    )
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
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = background,
        contentColor = scheme.onSurface,
        shadowElevation = if (checked) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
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
                        .size(32.dp)
                        .graphicsLayer {
                            scaleX = checkScale.value
                            scaleY = checkScale.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Box(
                            modifier = Modifier.matchParentSize().background(accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                        }
                    } else {
                        Canvas(Modifier.matchParentSize()) {
                            drawCircle(accent, style = Stroke(2.2.dp.toPx()))
                        }
                    }
                }
            }
            HabitIconBadge(
                iconKey = habit.iconKey,
                colorKey = habit.colorKey,
                size = 38.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(habit.name, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.streak.current > 0) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = habitColor("amber"),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${item.streak.current}-day streak",
                            color = scheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Text("Start a streak today", color = scheme.onSurfaceVariant, fontSize = 13.sp)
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
                            DayStatus.BRIDGE -> scheme.secondary
                            else -> scheme.onSurface.copy(alpha = .12f)
                        }
                        Box(Modifier.size(14.dp, 6.dp).background(color, CircleShape))
                    }
                }
            }
            Box {
                var menu by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { menu = true },
                    modifier = Modifier.semantics { contentDescription = "Options for ${habit.name}" },
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = null)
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
        title = { Text("New daily habit", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HabitIconBadge(iconKey = effectiveIcon, colorKey = effectiveColor, size = 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = trimmed.ifEmpty { "Your new habit" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QUICK_PICKS.forEach { idea ->
                        AssistChip(
                            onClick = {
                                name = idea
                                fromQuickPick = true
                            },
                            label = { Text(idea) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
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
            ) {
                Text("Create habit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
