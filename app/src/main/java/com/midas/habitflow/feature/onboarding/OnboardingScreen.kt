package com.midas.habitflow.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midas.habitflow.ads.OnboardingFullAdState
import com.midas.habitflow.ads.OnboardingFullNativeAdOverlay
import com.midas.habitflow.ads.OnboardingFullNativeAdViewModel
import com.midas.habitflow.core.designsystem.BentoButton
import com.midas.habitflow.core.designsystem.BentoButter
import com.midas.habitflow.core.designsystem.BentoCard
import com.midas.habitflow.core.designsystem.BentoChoiceChip
import com.midas.habitflow.core.designsystem.BentoLilac
import com.midas.habitflow.core.designsystem.BentoMint
import com.midas.habitflow.core.designsystem.BentoPeach
import com.midas.habitflow.core.designsystem.HabitIconBadge
import com.midas.habitflow.core.designsystem.OnboardingScene
import com.midas.habitflow.core.designsystem.bentoHabitPastel
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.localizedMessage
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.usecase.CreateHabitUseCase

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
    fullAdViewModel: OnboardingFullNativeAdViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fullAdState by fullAdViewModel.state.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    var customInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.restartIfFinished()
        fullAdViewModel.preloadIfEligible()
    }

    Box(modifier = modifier.fillMaxSize()) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HABITFLOW",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = viewModel::skip, enabled = !state.submitting) {
                    Text(tr("Skip"), fontWeight = FontWeight.ExtraBold)
                }
            }
            ProgressDots(
                step = state.step,
                modifier = Modifier.padding(top = 6.dp),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 16.dp),
            ) {
                AnimatedContent(
                    targetState = state.step,
                    transitionSpec = {
                        (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 5 } + fadeOut())
                    },
                    label = "onboarding-step",
                ) { step ->
                    Column(Modifier.fillMaxWidth()) {
                        OnboardingScene(
                            step = step,
                            modifier = Modifier.padding(bottom = 20.dp),
                        )
                        when (step) {
                            0 -> GoalStep(
                                selectedGoal = state.goal,
                                onSelectGoal = viewModel::selectGoal,
                            )
                            1 -> HabitsStep(
                                state = state,
                                customInput = customInput,
                                onCustomInputChange = { if (it.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH) customInput = it },
                                onAddCustom = {
                                    val trimmed = customInput.trim()
                                    val canAdd = trimmed.isNotEmpty() &&
                                        trimmed.length <= CreateHabitUseCase.MAX_HABIT_NAME_LENGTH &&
                                        state.selected.none { it.name.equals(trimmed, ignoreCase = true) } &&
                                        state.selected.size < state.maxHabits
                                    viewModel.addCustom(customInput)
                                    if (canAdd) customInput = ""
                                },
                                onToggleQuickPick = viewModel::toggleQuickPick,
                                onRemove = viewModel::removeSelected,
                            )
                            else -> ReadyStep(state = state)
                        }
                    }
                }
            }

            state.message?.let { message ->
                Text(
                    text = strings.localizedMessage(message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.step > 0) {
                    BentoButton(
                        onClick = viewModel::back,
                        enabled = !state.submitting,
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(tr("Back"), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                BentoButton(
                    onClick = {
                        when {
                            state.step == 1 -> {
                                // Show full-screen native ad between onb2 (habits) and onb3 (ready) if ready.
                                if (!fullAdViewModel.tryShowBetweenSteps()) viewModel.next()
                            }
                            state.step < OnboardingViewModel.LAST_STEP -> viewModel.next()
                            else -> viewModel.finish()
                        }
                    },
                    enabled = !state.submitting && (state.step != 1 || state.selected.isNotEmpty()),
                    modifier = Modifier.weight(1.6f).heightIn(min = 56.dp),
                ) {
                    Text(
                        text = if (state.step < OnboardingViewModel.LAST_STEP) tr("Continue") else tr("Start my streak"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
    val showingAd = fullAdState as? OnboardingFullAdState.Showing
    if (showingAd != null) {
        OnboardingFullNativeAdOverlay(
            ad = showingAd.ad,
            onClose = {
                fullAdViewModel.dismiss()
                viewModel.next()
            },
        )
    }
    }
}

@Composable
private fun ProgressDots(step: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(OnboardingViewModel.LAST_STEP + 1) { index ->
            val width by animateDpAsState(
                targetValue = if (index == step) 32.dp else 10.dp,
                label = "dot-width",
            )
            val color by animateColorAsState(
                targetValue = when {
                    index == step -> scheme.primary
                    index < step -> BentoLilac
                    else -> scheme.surfaceVariant
                },
                label = "dot-color",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalStep(
    selectedGoal: String?,
    onSelectGoal: (String) -> Unit,
) {
    Text(
        text = tr("Small habits, big momentum."),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
        text = tr("Pick one goal so we can keep things simple. You can change your mind anytime."),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 24.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OnboardingViewModel.GOALS.forEach { (id, label) ->
            BentoChoiceChip(
                label = label,
                selected = selectedGoal == id,
                onClick = { onSelectGoal(id) },
                accent = when (id) {
                    "mind" -> BentoLilac
                    "money" -> BentoMint
                    else -> BentoButter
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitsStep(
    state: OnboardingUiState,
    customInput: String,
    onCustomInputChange: (String) -> Unit,
    onAddCustom: () -> Unit,
    onToggleQuickPick: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Text(
        text = tr("Pick your first habits"),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
        text = tr("Start tiny. Pick up to {0} on the Free plan, or write your own.", state.maxHabits),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 20.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OnboardingViewModel.QUICK_PICKS.forEach { name ->
            val selected = state.selected.any { it.name.equals(name, ignoreCase = true) }
            BentoChoiceChip(
                label = name,
                selected = selected,
                onClick = { onToggleQuickPick(name) },
            )
        }
    }

    val customSelected = state.selected.filter { it.isCustom }
    if (customSelected.isNotEmpty()) {
        Text(
            text = tr("Your own"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            customSelected.forEach { habit ->
                BentoChoiceChip(
                    label = habit.name,
                    selected = true,
                    onClick = { onRemove(habit.name) },
                    accent = BentoPeach,
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = customInput,
            onValueChange = onCustomInputChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            label = { Text(tr("Write my own")) },
            supportingText = { Text("${customInput.length}/${CreateHabitUseCase.MAX_HABIT_NAME_LENGTH}") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAddCustom() }),
        )
        TextButton(
            onClick = onAddCustom,
            enabled = customInput.trim().isNotEmpty() && state.selected.size < state.maxHabits,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(tr("Add"), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ReadyStep(state: OnboardingUiState) {
    Text(
        text = tr("Ready for your first tiny win?"),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
        text = tr("One tap a day is enough. Here's what we'll add to your Today list:"),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 20.dp),
    )
    if (state.selected.isEmpty()) {
        Text(
            text = tr("No habits selected yet — you can create one on the Today screen after you start."),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.selected.forEach { habit ->
                val iconKey = HabitAppearance.suggestIconKey(habit.name)
                val colorKey = HabitAppearance.suggestColorKey(habit.name)
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = bentoHabitPastel(colorKey),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HabitIconBadge(
                            iconKey = iconKey,
                            colorKey = colorKey,
                            size = 40.dp,
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = if (habit.isCustom) habit.name else tr(habit.name),
                            style = MaterialTheme.typography.titleMedium,
                            color = com.midas.habitflow.core.designsystem.BentoInk,
                        )
                    }
                }
            }
        }
    }
}
