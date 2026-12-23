package com.midas.habitflow.feature.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.domain.model.DayStatus
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HeroPine = Color(0xFF104638)
private val HeroMint = Color(0xFFBCF5CA)
private val HeroInk = Color(0xFF16392E)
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                                colors = ButtonDefaults.filledTonalButtonColors(Color(0xFFFFE6AC), HeroInk),
                            ) {
                                Text("Pro demo", fontWeight = FontWeight.Bold)
                            }
                            state.paywallEnabled -> FilledTonalButton(
                                onClick = { onOpenPaywall("home_banner") },
                                colors = ButtonDefaults.filledTonalButtonColors(Color(0xFFFFE6AC), HeroInk),
                            ) {
                                Text("Try Pro", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item {
                    val completed = state.habits.count { it.streak.checkedToday }
                    ProgressScene(done = completed, total = state.habits.size)
                }
                item {
                    Last7DaysCard(
                        today = state.today,
                        habits = state.habits,
                    )
                }
                item {
                    Text(
                        text = "My habits",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (state.habits.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "What's one small win?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Start with something you can do today, like a 5-minute walk. Tap New habit to begin.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (state.createOpen) {
        CreateHabitDialog(
            error = state.createError,
            existingNames = state.habits.map { it.habit.name },
            onDismiss = viewModel::closeCreateDialog,
            onCreate = { name, source, isCustom -> viewModel.createHabit(name, source, isCustom) },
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

@Composable
private fun ProgressScene(done: Int, total: Int) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(HeroPine)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val r = minOf(h * .23f, w * .105f)
            val sun = Offset(w * .79f, h * .41f)
            drawCircle(Color(0xFFFFCB63), r, sun)
            for (dx in listOf(-.27f, .27f)) drawCircle(HeroInk, r * .07f, sun + Offset(r * dx, -r * .07f))
            drawArc(
                HeroInk, 12f, 156f, false, sun + Offset(-.2f * r, 0f), Size(.4f * r, .3f * r),
                style = Stroke(.06f * r),
            )
            for ((x, y) in listOf(.61f to .24f, .92f to .16f, .64f to .5f)) {
                val p = Offset(x * w, y * h)
                drawLine(HeroMint, p - Offset(0f, r * .15f), p + Offset(0f, r * .15f), 1.6.dp.toPx())
                drawLine(HeroMint, p - Offset(r * .12f, 0f), p + Offset(r * .12f, 0f), 1.6.dp.toPx())
            }
            drawPath(Path().apply {
                moveTo(w * .4f, h)
                cubicTo(w * .6f, h, w * .72f, h * .44f, w, h * .54f)
                lineTo(w, h); close()
            }, HeroMint)
            drawPath(Path().apply {
                moveTo(w * .32f, h)
                cubicTo(w * .68f, h * .48f, w * .68f, h, w, h * .71f)
                lineTo(w, h); close()
            }, Color(0xFF38AC7C))
        }
        Column(Modifier.fillMaxWidth(.62f).padding(start = 20.dp, top = 20.dp, bottom = 30.dp)) {
            Text(
                text = "DAILY GOAL",
                color = HeroMint,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = if (total == 0) "Day one" else "$done / $total",
                color = Color.White,
                fontSize = 32.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.ExtraBold,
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
            )
        }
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
    val background by animateColorAsState(
        targetValue = if (checked) scheme.surfaceVariant else scheme.surface,
        label = "check-in-bg",
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = background,
        contentColor = scheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconToggleButton(
                checked = checked,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics {
                    contentDescription = if (checked) "Checked in ${habit.name}. Tap to undo"
                    else "Check in ${habit.name}"
                },
            ) {
                if (checked) {
                    Box(
                        modifier = Modifier.size(32.dp).background(scheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = scheme.onPrimary)
                    }
                } else {
                    Canvas(Modifier.size(30.dp)) {
                        drawCircle(scheme.primary, style = Stroke(2.dp.toPx()))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(habit.name, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                val streakText = when {
                    item.streak.current > 0 -> "${item.streak.current}-day streak"
                    else -> "Start a streak today"
                }
                Text(streakText, color = scheme.onSurfaceVariant, fontSize = 13.sp)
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
                            DayStatus.DONE -> scheme.primary
                            DayStatus.BRIDGE -> scheme.secondary
                            else -> scheme.onSurface.copy(alpha = .15f)
                        }
                        Box(Modifier.size(12.dp, 6.dp).background(color, CircleShape))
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
    onCreate: (name: String, source: String, isCustom: Boolean) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var fromQuickPick by rememberSaveable { mutableStateOf(false) }
    val trimmed = name.trim()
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
                                onCreate(trimmed, if (fromQuickPick) "quick_pick" else "custom", !fromQuickPick)
                            }
                        },
                    ),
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
                    onCreate(trimmed, if (fromQuickPick) "quick_pick" else "custom", !fromQuickPick)
                },
                enabled = valid,
            ) {
                Text("Create habit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
