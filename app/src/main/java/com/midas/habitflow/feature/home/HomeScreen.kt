package com.midas.habitflow.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.core.designsystem.BentoBadge
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoChoiceChip
import com.midas.habitflow.core.designsystem.BentoInk
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoMint
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.BentoRose
import com.midas.habitflow.core.designsystem.BentoStamp
import com.midas.habitflow.core.designsystem.ConfettiBurst
import com.midas.habitflow.core.designsystem.EmptyStateScene
import com.midas.habitflow.core.designsystem.GlobeGlyph
import com.midas.habitflow.core.designsystem.HabitAppearancePicker
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.bentoHabitPastel
import com.midas.habitflow.core.designsystem.habitCategoryLabel
import com.midas.habitflow.core.findActivity
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.core.i18n.rememberDateFormatter
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.domain.model.DayStatus
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import java.time.format.TextStyle

private val QUICK_PICKS = listOf(
    "Drink water",
    "Walk for 5 minutes",
    "Read 10 pages",
    "Stretch",
    "Journal",
    "Make my bed",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onOpenDetail: (Long) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val strings = LocalStrings.current
    val dateLabel = rememberDateFormatter("EEEE, MMM d")
    val snackbarHostState = remember { SnackbarHostState() }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val fabCollapsed by remember { derivedStateOf { listState.isScrollInProgress } }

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
            snackbarHostState.showSnackbar(strings.localizedMessage(message))
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { insets ->
            Box(
                modifier = Modifier.padding(insets).fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = state.today.format(dateLabel).uppercase(strings.locale),
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tr("Today"),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            when {
                                state.premium -> ProPill(label = tr("Pro demo"), onClick = onOpenSettings)
                                state.paywallEnabled -> ProPill(
                                    label = tr("Try Pro"),
                                    onClick = { onOpenPaywall("home_header") },
                                )
                            }
                        }
                    }
                    item {
                        SummaryBento(done = completed, total = state.habits.size, bestStreak = bestStreak)
                    }
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InfoBadge(text = tr("Timezone-safe streak"), background = BentoMint) {
                                GlobeGlyph(tint = BentoInk, modifier = Modifier.size(12.dp))
                            }
                            if (bestStreak > 0) {
                                InfoBadge(text = tr("Longest active: {0}d", bestStreak), background = BentoPeach) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = BentoInk,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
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
                                text = tr("My habits"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.habits.isNotEmpty()) {
                                BentoBadge(
                                    text = if (state.habits.size == 1) tr("1 habit") else tr("{0} habits", state.habits.size),
                                    background = BentoMint,
                                    rotation = 3f,
                                )
                            }
                        }
                    }
                    if (state.habits.isEmpty()) {
                        item {
                            BentoCard(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(30.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    EmptyStateScene(Modifier.size(width = 160.dp, height = 118.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = tr("What's one small win?"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = tr("Start with something you can do today, like a 5-minute walk. Tap New habit to begin."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                    items(state.habits.chunked(2), key = { row -> row.first().habit.id }) { row ->
                        HabitCardRow(
                            row = row,
                            onToggle = { viewModel.toggle(it) },
                            onOpenDetail = onOpenDetail,
                            onArchive = { viewModel.archive(it) },
                            onDeleteRequest = { deletingId = it },
                        )
                    }
                    item { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            NewHabitFab(collapsed = fabCollapsed, onClick = viewModel::openCreateDialog)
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

    if (state.limitDialogVisible) {
        HabitLimitDialog(
            freeHabitLimit = state.freeHabitLimit,
            loading = state.rewardLoading,
            message = state.limitMessage,
            onWatchAd = {
                context.findActivity()?.let { viewModel.confirmWatchRewarded(it) }
            },
            onGoPro = viewModel::openPaywallFromLimit,
            onDismiss = viewModel::dismissLimitDialog,
        )
    }

    state.habits.firstOrNull { it.habit.id == deletingId }?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp),
            title = { Text(tr("Delete habit?"), fontWeight = FontWeight.ExtraBold) },
            text = { Text(tr("“{0}” and its check-in history will be permanently deleted.", tr(item.habit.name))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingId = null
                        viewModel.delete(item.habit.id)
                    },
                ) {
                    Text(tr("Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text(tr("Cancel")) } },
        )
    }
}

@Composable
private fun ProPill(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    BentoButton(
        onClick = onClick,
        containerColor = scheme.primary,
        contentColor = scheme.onPrimary,
        shape = CircleShape,
        minHeight = 48.dp,
        horizontalPadding = 14.dp,
        verticalPadding = 8.dp,
    ) {
        Icon(
            Icons.Default.Star,
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}

@Composable
private fun SummaryBento(done: Int, total: Int, bestStreak: Int) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(done, total) {
        if (total > 0) {
            pop.snapTo(0.84f)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BentoCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            color = BentoButter,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = tr("DAILY GOAL"),
                        color = BentoInk.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.weight(1f).padding(top = 2.dp),
                    )
                    SlashMarks(modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$done/$total",
                    color = BentoInk,
                    fontSize = 58.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-2.5).sp,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        transformOrigin = TransformOrigin(0f, 1f)
                    },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("HABITS DONE"),
                    color = BentoInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        total == 0 -> tr("Start small.")
                        done == total -> tr("All done! You're doing great.")
                        done == 0 -> tr("You've got this.")
                        else -> tr("Keep going!")
                    },
                    color = BentoInk.copy(alpha = 0.74f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        BentoCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            color = BentoLilac,
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                Text(
                    text = tr("STREAK"),
                    color = BentoInk.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${bestStreak}d",
                    color = BentoInk,
                    fontSize = 58.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-2.5).sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("DAYS IN A ROW"),
                    color = BentoInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("Consistency counts."),
                    color = BentoInk.copy(alpha = 0.74f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            BentoStamp(
                text = tr("KEEP GOING").replaceFirst(" ", "\n"),
                color = BentoMint,
                size = 54.dp,
                rotation = 8f,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun SlashMarks(modifier: Modifier = Modifier, color: Color = BentoInk) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        drawLine(color, Offset(w * .14f, h * .34f), Offset(w * .40f, h * .78f), sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * .46f, h * .18f), Offset(w * .66f, h * .64f), sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * .76f, h * .08f), Offset(w * .90f, h * .44f), sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun InfoBadge(
    text: String,
    background: Color,
    rotation: Float = 0f,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .graphicsLayer { rotationZ = rotation }
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        leading()
        Text(text = text, color = BentoInk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Last7DaysCard(
    today: java.time.LocalDate,
    habits: List<HabitWithProgress>,
) {
    val dates = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    val scheme = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    val dateLabel = rememberDateFormatter("EEEE, MMM d")
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surface,
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("Last 7 days"),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                BentoBadge(text = "this week", background = BentoRose, rotation = 3f)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dates.forEach { date ->
                    val count = habits.count { it.habit.checkedOn(date) }
                    val label = date.format(dateLabel)
                    val isToday = date == today
                    val tileShape = RoundedCornerShape(16.dp)
                    val tint = if (isToday) BentoInk else scheme.onSurface
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tileShape)
                            .background(if (isToday) BentoLilac else scheme.surfaceVariant)
                            .padding(vertical = 8.dp)
                            .clearAndSetSemantics {
                                contentDescription = if (isToday) {
                                    strings.t("{0}, {1} check-ins, today", label, count)
                                } else {
                                    strings.t("{0}, {1} check-ins", label, count)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            date.dayOfWeek.getDisplayName(TextStyle.NARROW, strings.locale),
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(date.dayOfMonth.toString(), color = tint, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        count == 0 -> tint.copy(alpha = .22f)
                                        isToday -> BentoInk
                                        else -> BentoPeach
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCardRow(
    row: List<HabitWithProgress>,
    onToggle: (Long) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onDeleteRequest: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        row.forEach { item ->
            HabitCard(
                item = item,
                onToggle = { onToggle(item.habit.id) },
                onOpenDetail = { onOpenDetail(item.habit.id) },
                onArchive = { onArchive(item.habit.id) },
                onDeleteRequest = { onDeleteRequest(item.habit.id) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        if (row.size == 1) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun HabitCard(
    item: HabitWithProgress,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onArchive: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val habit = item.habit
    val strings = LocalStrings.current
    val dateLabel = rememberDateFormatter("EEEE, MMM d")
    val habitName = tr(habit.name)
    val checked = item.streak.checkedToday
    val pastel = bentoHabitPastel(habit.colorKey)
    val haptics = LocalHapticFeedback.current
    val background by animateColorAsState(
        targetValue = if (checked) pastel else pastel.copy(alpha = 0.80f),
        label = "habit-card-bg",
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
    var menu by remember { mutableStateOf(false) }

    BentoCard(
        modifier = modifier,
        color = background,
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr(habitCategoryLabel(habit.iconKey)).uppercase(strings.locale),
                    color = BentoInk.copy(alpha = 0.62f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconToggleButton(
                    checked = checked,
                    onCheckedChange = {
                        if (!checked) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggle()
                    },
                    modifier = Modifier.semantics {
                        contentDescription = if (checked) strings.t("Checked in {0}. Tap to undo", habitName)
                        else strings.t("Check in {0}", habitName)
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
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
                                    .background(BentoInk),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = pastel,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Canvas(Modifier.matchParentSize()) {
                                val r = size.minDimension / 2f - 1.5.dp.toPx()
                                drawCircle(BentoInk.copy(alpha = 0.45f), radius = r, style = Stroke(2.5.dp.toPx()))
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDetail),
                verticalAlignment = Alignment.Top,
            ) {
                HabitIconBadge(
                    iconKey = habit.iconKey,
                    colorKey = habit.colorKey,
                    size = 44.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = habitName,
                    fontSize = 21.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp,
                    color = BentoInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(top = 2.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.padding(end = 8.dp)) {
                if (item.streak.current > 0) {
                    Row(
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
                            text = tr("{0}-day streak", item.streak.current),
                            color = BentoInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else {
                    Text(
                        tr("Start a streak today"),
                        color = BentoInk.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                val history = item.last7Days.joinToString { day ->
                    val status = when (day.status) {
                        DayStatus.DONE -> strings.t("done")
                        DayStatus.BRIDGE -> strings.t("travel day")
                        DayStatus.OPEN -> strings.t("open")
                        DayStatus.MISSED -> strings.t("missed")
                        DayStatus.UPCOMING -> strings.t("upcoming")
                    }
                    "${day.date.format(dateLabel)} $status"
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = history },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item.last7Days.forEach { day ->
                        val color = when (day.status) {
                            DayStatus.DONE -> BentoInk
                            DayStatus.BRIDGE -> Color(0xFFC98A3C)
                            else -> BentoInk.copy(alpha = .18f)
                        }
                        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (checked) tr("DONE TODAY") else tr("NOT DONE YET"),
                        color = BentoInk.copy(alpha = 0.70f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(
                            onClick = { menu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = strings.t("Options for {0}", habitName) },
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = null,
                                tint = BentoInk.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("View details")) },
                                onClick = { menu = false; onOpenDetail() },
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Archive")) },
                                onClick = { menu = false; onArchive() },
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Delete")) },
                                onClick = { menu = false; onDeleteRequest() },
                            )
                        }
                    }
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
        CreateHabitError.EMPTY_NAME -> tr("Give your habit a name.")
        CreateHabitError.TOO_LONG -> tr("Keep it under 40 characters.")
        CreateHabitError.DUPLICATE -> tr("Already on your list.")
        CreateHabitError.STORAGE_ERROR -> tr("Couldn't save. Try again.")
        CreateHabitError.FREE_LIMIT, null -> null
    }
    val errorText = when {
        localDuplicate -> tr("Already on your list.")
        localTooLong -> tr("Keep it under 40 characters.")
        else -> serverError
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(tr("New daily habit"), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(BentoButter)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HabitIconBadge(iconKey = effectiveIcon, colorKey = effectiveColor, size = 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = tr("Preview"),
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoInk.copy(alpha = 0.65f),
                        )
                        Text(
                            text = trimmed.ifEmpty { tr("Your new habit") },
                            style = MaterialTheme.typography.titleMedium,
                            color = BentoInk,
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
                    label = { Text(tr("Habit name")) },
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
                    text = tr("Quick picks"),
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_PICKS.forEach { idea ->
                        val localizedIdea = tr(idea)
                        BentoChoiceChip(
                            label = idea,
                            selected = name == localizedIdea,
                            onClick = {
                                name = localizedIdea
                                fromQuickPick = true
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            BentoButton(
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
                Text(tr("Create habit"), fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } },
    )
}

@Composable
private fun HabitLimitDialog(
    freeHabitLimit: Int,
    loading: Boolean,
    message: String?,
    onWatchAd: () -> Unit,
    onGoPro: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        title = { Text(tr("Free slots full"), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "You're using all {0} free habit slots. Watch a short video to unlock +1 slot today, or go Pro for unlimited habits.",
                        freeHabitLimit,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                message?.let {
                    Text(
                        text = strings.localizedMessage(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(tr("Loading video…"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            BentoButton(onClick = onWatchAd, enabled = !loading) {
                Text(tr("Watch video · +1 slot"), fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onGoPro, enabled = !loading) {
                    Text(tr("Go Pro"), fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss, enabled = !loading) {
                    Text(tr("Not now"))
                }
            }
        },
    )
}

@Composable
private fun NewHabitFab(
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val horizontalPadding by animateDpAsState(
        targetValue = if (collapsed) 17.dp else 22.dp,
        label = "new-habit-fab-padding",
    )
    BentoButton(
        onClick = onClick,
        modifier = Modifier.animateContentSize(),
        minHeight = 58.dp,
        horizontalPadding = horizontalPadding,
        verticalPadding = 14.dp,
    ) {
        Icon(Icons.Default.Add, contentDescription = if (collapsed) tr("New habit") else null)
        AnimatedVisibility(
            visible = !collapsed,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                Text(tr("New habit"), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}
