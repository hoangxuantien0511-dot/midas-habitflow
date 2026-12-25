package com.midas.habitflow.feature.habitdetail

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.ads.HabitDetailBannerSlot
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoMint
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoSoftButton
import com.midas.habitflow.core.designsystem.BentoSky
import com.midas.habitflow.core.designsystem.GlobeGlyph
import com.midas.habitflow.core.designsystem.HabitAppearancePicker
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.bentoHabitPastel
import com.midas.habitflow.core.designsystem.habitColor
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.core.i18n.rememberDateFormatter
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.model.StreakSummary
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.domain.usecase.RenameHabitError
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Calendar

private const val REMINDER_DIALOG_CLOSED = -1
private const val DEFAULT_REMINDER_MINUTE = 9 * 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var reminderDialogMinute by rememberSaveable { mutableStateOf(REMINDER_DIALOG_CLOSED) }
    var pendingReminderMinute by rememberSaveable { mutableStateOf(REMINDER_DIALOG_CLOSED) }

    val notificationsOffMessage = strings.t("Notifications are off. Turn them on in system settings to get reminders.")
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val minute = pendingReminderMinute
        pendingReminderMinute = REMINDER_DIALOG_CLOSED
        if (minute >= 0) {
            if (granted) {
                viewModel.setReminder(minute)
            } else {
                scope.launch { snackbarHostState.showSnackbar(notificationsOffMessage) }
            }
        }
    }
    fun applyReminder(minuteOfDay: Int) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        when {
            needsPermission -> {
                pendingReminderMinute = minuteOfDay
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            !NotificationManagerCompat.from(context).areNotificationsEnabled() -> {
                scope.launch { snackbarHostState.showSnackbar(notificationsOffMessage) }
            }
            else -> viewModel.setReminder(minuteOfDay)
        }
    }

    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
    }
    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(strings.localizedMessage(message))
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { HabitDetailBannerSlot() },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Text(
                        text = state.habit?.let { tr(it.name) } ?: tr("Habit"),
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back"))
                    }
                },
                actions = {
                    if (state.habit != null) {
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.clearAndSetSemantics {
                                    contentDescription = strings.t("Habit options")
                                },
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = null)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(tr("Change icon & color")) },
                                    onClick = { menuOpen = false; viewModel.openAppearance() },
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Edit name")) },
                                    onClick = { menuOpen = false; viewModel.openRename() },
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Archive")) },
                                    onClick = { menuOpen = false; viewModel.archive() },
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("Delete")) },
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
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            state.habit == null || state.streak == null -> Column(
                modifier = Modifier.padding(insets).fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tr("We couldn't find this habit."),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                BentoButton(onClick = onBack) {
                    Text(tr("Back to Today"), fontWeight = FontWeight.ExtraBold)
                }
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
                onReminderToggle = { enabled ->
                    if (enabled) {
                        reminderDialogMinute = state.habit?.reminderMinuteOfDay ?: DEFAULT_REMINDER_MINUTE
                    } else {
                        viewModel.setReminder(null)
                    }
                },
                onEditReminderTime = {
                    reminderDialogMinute = state.habit?.reminderMinuteOfDay ?: DEFAULT_REMINDER_MINUTE
                },
            )
        }
    }

    if (reminderDialogMinute >= 0) {
        ReminderTimeDialog(
            initialMinuteOfDay = reminderDialogMinute,
            onDismiss = { reminderDialogMinute = REMINDER_DIALOG_CLOSED },
            onConfirm = { minuteOfDay ->
                reminderDialogMinute = REMINDER_DIALOG_CLOSED
                applyReminder(minuteOfDay)
            },
        )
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
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(30.dp),
                title = { Text(tr("Delete habit?"), fontWeight = FontWeight.ExtraBold) },
                text = { Text(tr("“{0}” and its check-in history will be permanently deleted.", tr(habit.name))) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deleting = false
                            viewModel.delete()
                        },
                    ) {
                        Text(tr("Delete"), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleting = false }) {
                        Text(tr("Cancel"), fontWeight = FontWeight.ExtraBold)
                    }
                },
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
    onReminderToggle: (Boolean) -> Unit,
    onEditReminderTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = habitColor(habit.colorKey)
    val pastel = bentoHabitPastel(habit.colorKey)
    val monthLabel = rememberDateFormatter("MMMM yyyy")
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BentoCard(
            modifier = Modifier.fillMaxWidth(),
            color = pastel,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HabitIconBadge(
                        iconKey = habit.iconKey,
                        colorKey = habit.colorKey,
                        size = 56.dp,
                        backing = Color.White,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = tr(habit.name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = BentoInk,
                        )
                        Text(
                            text = when {
                                streak.current > 0 -> tr("{0}-day streak", streak.current)
                                streak.checkedToday -> tr("Day one starts now")
                                else -> tr("Start your streak today")
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BentoInk,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (streak.checkedToday) {
                        DetailTag(text = tr("Checked in today"))
                    }
                    DetailTag(
                        text = tr("Timezone-safe"),
                        leading = {
                            GlobeGlyph(
                                tint = BentoInk,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                Text(
                    text = tr("Streaks follow your local timezone — even when you travel."),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BentoInk.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                title = tr("Current streak"),
                value = streak.current.toString(),
                unit = if (streak.current == 1) tr("day") else tr("days"),
                color = BentoButter,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatCard(
                title = tr("Best streak"),
                value = streak.best.toString(),
                unit = if (streak.best == 1) tr("day") else tr("days"),
                color = BentoPeach,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatCard(
                title = tr("Total check-ins"),
                value = streak.totalCheckIns.toString(),
                unit = tr("all time"),
                color = BentoSky,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        if (!habit.isArchived) {
            ReminderCard(
                minuteOfDay = habit.reminderMinuteOfDay,
                onToggle = onReminderToggle,
                onEditTime = onEditReminderTime,
            )
        }

        if (streak.isTodayBridge) {
            BentoCard(
                modifier = Modifier.fillMaxWidth(),
                color = BentoMint,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = tr("Travel day — your streak is safe."),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = BentoInk,
                )
            }
        }

        BentoCard(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = tr("Previous month"),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = month.format(monthLabel),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = tr("Next month"),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    val strings = LocalStrings.current
                    DayOfWeek.entries.forEach { day ->
                        Text(
                            text = day.getDisplayName(TextStyle.NARROW, strings.locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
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
                    LegendDot(accent, tr("Done"))
                    LegendDot(BentoButter, tr("Travel day"))
                    LegendDot(Color.White, tr("Today"), outlined = true)
                }
            }
        }

        if (streak.totalCheckIns == 0) {
            Text(
                text = tr("Day one starts with one tap."),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!habit.isArchived) {
            BentoButton(
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                containerColor = if (streak.checkedToday) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                contentColor = if (streak.checkedToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = if (streak.checkedToday) tr("Undo today's check-in") else tr("Check in today"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ReminderCard(
    minuteOfDay: Int?,
    onToggle: (Boolean) -> Unit,
    onEditTime: () -> Unit,
) {
    val context = LocalContext.current
    val timeLabel = remember(minuteOfDay, context) {
        minuteOfDay?.let { minutes ->
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, minutes / 60)
                set(Calendar.MINUTE, minutes % 60)
                set(Calendar.SECOND, 0)
            }
            DateFormat.getTimeFormat(context).format(calendar.time)
        }
    }
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        color = BentoMint,
        shape = RoundedCornerShape(30.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = BentoInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tr("Daily reminder"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BentoInk,
                    )
                    Text(
                        text = if (timeLabel != null) {
                            tr("Every day at {0}", timeLabel)
                        } else {
                            tr("Get a gentle nudge to check in.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BentoInk.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Switch(
                    checked = minuteOfDay != null,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = BentoInk,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White,
                        uncheckedThumbColor = BentoInk.copy(alpha = 0.55f),
                        uncheckedBorderColor = BentoInk.copy(alpha = 0.35f),
                    ),
                )
            }
            if (minuteOfDay != null) {
                BentoSoftButton(
                    onClick = onEditTime,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = BentoInk,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(tr("Change time"), fontWeight = FontWeight.ExtraBold, color = BentoInk)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val context = LocalContext.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialMinuteOfDay / 60,
        initialMinute = initialMinuteOfDay % 60,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(tr("Reminder time"), fontWeight = FontWeight.ExtraBold) },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            BentoButton(onClick = { onConfirm(timePickerState.hour * 60 + timePickerState.minute) }) {
                Text(tr("Save"), fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"), fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}

@Composable
private fun DetailTag(
    text: String,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        leading?.invoke()
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BentoInk,
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    BentoCard(
        modifier = modifier,
        color = color,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp,
                color = BentoInk,
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BentoInk.copy(alpha = 0.70f),
            )
            Text(
                text = title.uppercase(LocalStrings.current.locale),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = BentoInk.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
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
    val dayLabel = rememberDateFormatter("MMM d")
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((leading + daysInMonth + 6) / 7) * 7
    val scheme = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    val onAccent = if (accent.luminance() > 0.42f) BentoInk else Color.White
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
                            bridge -> BentoButter
                            isToday -> Color.White
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            done -> onAccent
                            bridge -> BentoInk
                            date.isAfter(today) -> scheme.onSurfaceVariant
                            else -> scheme.onSurface
                        }
                        val status = when {
                            done -> tr("done")
                            bridge -> tr("travel day")
                            isToday -> tr("today")
                            date.isAfter(today) -> tr("upcoming")
                            else -> tr("not checked in")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clearAndSetSemantics {
                                    contentDescription = strings.t("{0}, {1}", date.format(dayLabel), status)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (isToday && !done) {
                                            Modifier.border(2.dp, BentoInk, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayOfMonth.toString(),
                                    color = textColor,
                                    fontWeight = if (done || isToday) FontWeight.Black else FontWeight.SemiBold,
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
private fun LegendDot(color: Color, label: String, outlined: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (outlined) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    } else {
                        Modifier
                    },
                ),
        )
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(tr("Icon & color"), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HabitIconBadge(iconKey = iconKey, colorKey = colorKey, size = 48.dp)
                    Text(
                        text = tr(habit.name),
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
            BentoButton(onClick = { onSave(iconKey, colorKey) }) {
                Text(tr("Save"), fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"), fontWeight = FontWeight.ExtraBold)
            }
        },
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
        RenameHabitError.EMPTY_NAME -> tr("Give your habit a name.")
        RenameHabitError.TOO_LONG -> tr("Keep it under 40 characters.")
        RenameHabitError.DUPLICATE -> tr("Already on your list.")
        RenameHabitError.STORAGE_ERROR -> tr("Couldn't rename. Try again.")
        RenameHabitError.NOT_FOUND, null -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(tr("Edit habit name"), fontWeight = FontWeight.ExtraBold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH) name = it
                },
                singleLine = true,
                label = { Text(tr("Habit name")) },
                isError = errorText != null,
                supportingText = {
                    Text(errorText ?: "${name.length}/${CreateHabitUseCase.MAX_HABIT_NAME_LENGTH}")
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) onRename(trimmed) }),
            )
        },
        confirmButton = {
            BentoButton(
                onClick = { onRename(trimmed) },
                enabled = valid,
            ) {
                Text(tr("Save"), fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"), fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}
