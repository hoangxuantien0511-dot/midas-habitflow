package com.midas.habitflow.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BrandPine
import com.midas.habitflow.core.designsystem.GlobeGlyph
import com.midas.habitflow.core.designsystem.HabitAppearancePicker
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.habitColor
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.model.StreakSummary
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.domain.usecase.RenameHabitError
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MonthLabel = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val DayLabel = DateTimeFormatter.ofPattern("MMM d", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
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
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.habit?.name ?: "Habit",
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.habit != null) {
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.clearAndSetSemantics {
                                    contentDescription = "Habit options"
                                },
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = null)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Change icon & color") },
                                    onClick = { menuOpen = false; viewModel.openAppearance() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit name") },
                                    onClick = { menuOpen = false; viewModel.openRename() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive") },
                                    onClick = { menuOpen = false; viewModel.archive() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = { menuOpen = false; deleting = true },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { insets ->
        when {
            state.loading -> Box(
                modifier = Modifier.padding(insets).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.habit == null || state.streak == null -> Column(
                modifier = Modifier.padding(insets).fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "We couldn't find this habit.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Today") }
            }
            else -> DetailContent(
                modifier = Modifier.padding(insets),
                habit = state.habit!!,
                streak = state.streak!!,
                today = state.today,
                month = state.month,
                onToggle = viewModel::toggleToday,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
            )
        }
    }

    state.habit?.let { habit ->
        if (state.renameOpen) {
            RenameHabitDialog(
                currentName = habit.name,
                error = state.renameError,
                onDismiss = viewModel::closeRename,
                onRename = viewModel::rename,
            )
        }
        if (state.appearanceOpen) {
            AppearanceDialog(
                habit = habit,
                onDismiss = viewModel::closeAppearance,
                onSave = viewModel::updateAppearance,
            )
        }
        if (deleting) {
            AlertDialog(
                onDismissRequest = { deleting = false },
                title = { Text("Delete habit?") },
                text = { Text("“${habit.name}” and its check-in history will be permanently deleted.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deleting = false
                            viewModel.delete()
                        },
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    habit: Habit,
    streak: StreakSummary,
    today: LocalDate,
    month: YearMonth,
    onToggle: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = habitColor(habit.colorKey)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = accent.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HabitIconBadge(
                        iconKey = habit.iconKey,
                        colorKey = habit.colorKey,
                        size = 54.dp,
                        filled = streak.checkedToday,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when {
                                streak.current > 0 -> "${streak.current}-day streak"
                                streak.checkedToday -> "Day one starts now"
                                else -> "Start your streak today"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (streak.checkedToday) {
                        DetailTag(text = "Checked in today")
                    }
                    DetailTag(
                        text = "Timezone-safe",
                        leading = {
                            GlobeGlyph(
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Streaks follow your local timezone — even when you travel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard("Current streak", streak.current.toString(), if (streak.current == 1) "day" else "days", Modifier.weight(1f))
            StatCard("Best streak", streak.best.toString(), if (streak.best == 1) "day" else "days", Modifier.weight(1f))
            StatCard("Total check-ins", streak.totalCheckIns.toString(), "all time", Modifier.weight(1f))
        }

        if (streak.isTodayBridge) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Travel day — your streak is safe.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = month.format(MonthLabel),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onNextMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                CalendarGrid(
                    month = month,
                    today = today,
                    doneDates = habit.days,
                    bridgeDates = habit.bridges,
                    accent = accent,
                )
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(accent, "Done")
                    LegendDot(MaterialTheme.colorScheme.secondary, "Travel day")
                    LegendDot(Color.Transparent, "Today", border = accent)
                }
            }
        }

        if (streak.totalCheckIns == 0) {
            Text(
                text = "Day one starts with one tap.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!habit.isArchived) {
            Button(
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = if (streak.checkedToday) "Undo today's check-in" else "Check in today",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DetailTag(
    text: String,
    leading: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            leading?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    today: LocalDate,
    doneDates: Set<LocalDate>,
    bridgeDates: Set<LocalDate>,
    accent: Color,
) {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((leading + daysInMonth + 6) / 7) * 7
    val scheme = MaterialTheme.colorScheme
    val onAccent = if (accent.luminance() > 0.45f) BrandPine else Color.White
    Column(modifier = Modifier.padding(top = 8.dp)) {
        for (weekStart in 0 until totalCells step 7) {
            Row(Modifier.fillMaxWidth()) {
                for (offset in 0 until 7) {
                    val cell = weekStart + offset
                    val dayOfMonth = cell - leading + 1
                    if (dayOfMonth !in 1..daysInMonth) {
                        Spacer(Modifier.weight(1f).height(44.dp))
                    } else {
                        val date = month.atDay(dayOfMonth)
                        val done = date in doneDates
                        val bridge = date in bridgeDates && !done
                        val isToday = date == today
                        val bg = when {
                            done -> accent
                            bridge -> scheme.secondary
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            done -> onAccent
                            bridge -> scheme.onSecondary
                            date.isAfter(today) -> scheme.onSurfaceVariant
                            else -> scheme.onSurface
                        }
                        val status = when {
                            done -> "done"
                            bridge -> "travel day"
                            isToday -> "today"
                            date.isAfter(today) -> "upcoming"
                            else -> "not checked in"
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clearAndSetSemantics {
                                    contentDescription = "${date.format(DayLabel)}, $status"
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (isToday) {
                                            Modifier.border(1.5.dp, accent, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayOfMonth.toString(),
                                    color = textColor,
                                    fontWeight = if (done || isToday) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, border: Color? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (border != null) Modifier.border(1.5.dp, border, CircleShape) else Modifier),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AppearanceDialog(
    habit: Habit,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var iconKey by rememberSaveable(habit.id) {
        mutableStateOf(HabitAppearance.resolveIconKey(habit.iconKey, habit.name))
    }
    var colorKey by rememberSaveable(habit.id) {
        mutableStateOf(HabitAppearance.resolveColorKey(habit.colorKey, habit.name))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Icon & color", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HabitIconBadge(iconKey = iconKey, colorKey = colorKey, size = 48.dp)
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                HabitAppearancePicker(
                    iconKey = iconKey,
                    colorKey = colorKey,
                    onIconSelected = { iconKey = it },
                    onColorSelected = { colorKey = it },
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(iconKey, colorKey) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RenameHabitDialog(
    currentName: String,
    error: RenameHabitError?,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    val trimmed = name.trim()
    val valid = trimmed.isNotEmpty() &&
        trimmed.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH &&
        trimmed != currentName
    val errorText = when (error) {
        RenameHabitError.EMPTY_NAME -> "Give your habit a name."
        RenameHabitError.TOO_LONG -> "Keep it under 40 characters."
        RenameHabitError.DUPLICATE -> "Already on your list."
        RenameHabitError.STORAGE_ERROR -> "Couldn't rename. Try again."
        RenameHabitError.NOT_FOUND, null -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit habit name", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH) name = it
                },
                singleLine = true,
                label = { Text("Habit name") },
                isError = errorText != null,
                supportingText = {
                    Text(errorText ?: "${name.length}/${CreateHabitUseCase.MAX_HABIT_NAME_LENGTH}")
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) onRename(trimmed) }),
            )
        },
        confirmButton = {
            Button(onClick = { onRename(trimmed) }, enabled = valid) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
