package com.midas.habitflow.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import com.midas.habitflow.domain.usecase.CreateHabitResult
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingHabit(val name: String, val isCustom: Boolean)

data class OnboardingUiState(
    val step: Int = 0,
    val goal: String? = null,
    val selected: List<OnboardingHabit> = listOf(OnboardingHabit("Drink water", isCustom = false)),
    val maxHabits: Int = 3,
    val submitting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val createHabitUseCase: CreateHabitUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private var startedAt = timeProvider.now().toEpochMilli()
    private var variant = "control"
    private var sessionFinished = false
    init {
        analyticsTracker.track(AnalyticsEvent("onboarding_started"))
        trackStepViewed(0)
        viewModelScope.launch {
            val flags = featureFlagRepository.flags.first()
            variant = flags.paywallExperimentVariant
            _state.update { it.copy(maxHabits = flags.freeHabitLimit.toInt().coerceAtLeast(1)) }
        }
    }

    fun selectGoal(goalId: String) {
        _state.update { it.copy(goal = goalId) }
        analyticsTracker.track(AnalyticsEvent("onboarding_goal_selected", params = mapOf("goal" to goalId)))
    }

    fun toggleQuickPick(name: String) {
        val current = _state.value
        val existing = current.selected.any { it.name.equals(name, ignoreCase = true) }
        if (existing) {
            _state.update { s -> s.copy(selected = s.selected.filterNot { it.name.equals(name, ignoreCase = true) }, message = null) }
        } else {
            if (current.selected.size >= current.maxHabits) {
                _state.update { it.copy(message = "You can pick up to ${it.maxHabits} habits for now.") }
                return
            }
            _state.update { it.copy(selected = it.selected + OnboardingHabit(name, isCustom = false), message = null) }
        }
    }

    fun addCustom(rawName: String) {
        val name = rawName.trim()
        val current = _state.value
        val error = when {
            name.isEmpty() -> "Type a habit name first."
            name.length > CreateHabitUseCase.MAX_HABIT_NAME_LENGTH -> "Keep it under 40 characters."
            current.selected.any { it.name.equals(name, ignoreCase = true) } -> "Already on your list."
            current.selected.size >= current.maxHabits -> "You can pick up to ${current.maxHabits} habits for now."
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        _state.update { it.copy(selected = it.selected + OnboardingHabit(name, isCustom = true), message = null) }
    }

    fun removeSelected(name: String) {
        _state.update { s -> s.copy(selected = s.selected.filterNot { it.name.equals(name, ignoreCase = true) }, message = null) }
    }

    fun next() {
        val step = _state.value.step
        if (step >= LAST_STEP) return
        val nextStep = step + 1
        _state.update { it.copy(step = nextStep, message = null) }
        trackStepViewed(nextStep)
    }

    fun back() {
        val step = _state.value.step
        if (step <= 0) return
        _state.update { it.copy(step = step - 1, message = null) }
    }

    fun restartIfFinished() {
        if (!sessionFinished) return
        sessionFinished = false
        startedAt = timeProvider.now().toEpochMilli()
        _state.value = OnboardingUiState(maxHabits = _state.value.maxHabits)
        analyticsTracker.track(AnalyticsEvent("onboarding_started"))
        trackStepViewed(0)
    }

    fun skip() {
        if (_state.value.submitting) return
        analyticsTracker.track(
            AnalyticsEvent("onboarding_skipped", params = mapOf("step" to stepName(_state.value.step)))
        )
        viewModelScope.launch {
            _state.update { it.copy(submitting = true) }
            userPreferencesRepository.setOnboardingCompleted(true)
            sessionFinished = true
            _state.update { it.copy(submitting = false) }
        }
    }

    fun finish() {
        val current = _state.value
        if (current.submitting) return
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            var created = 0
            for (habit in current.selected) {
                when (createHabitUseCase(habit.name, source = "onboarding", isCustom = habit.isCustom)) {
                    is CreateHabitResult.Success -> created++
                    is CreateHabitResult.Failure -> Unit
                }
            }
            val durationSec = ((timeProvider.now().toEpochMilli() - startedAt) / 1000L).coerceAtLeast(0L)
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "onboarding_completed",
                    params = mapOf(
                        "habit_count" to created,
                        "duration_sec" to durationSec,
                        "selected_templates" to current.selected.filterNot { it.isCustom }.joinToString(",") { it.name },
                        "experiment_variant" to variant,
                    ),
                )
            )
            userPreferencesRepository.setOnboardingCompleted(true)
            sessionFinished = true
            _state.update { it.copy(submitting = false) }
        }
    }

    private fun trackStepViewed(step: Int) {
        analyticsTracker.track(
            AnalyticsEvent(
                "onboarding_step_viewed",
                params = mapOf("step" to stepName(step), "experiment_variant" to variant),
            )
        )
    }

    private fun stepName(step: Int): String = when (step) {
        0 -> "goal"
        1 -> "habits"
        else -> "ready"
    }

    companion object {
        const val LAST_STEP = 2
        val QUICK_PICKS = listOf(
            "Drink water",
            "Walk for 5 minutes",
            "Read 10 pages",
            "Stretch",
            "Journal",
            "No doomscrolling",
            "Skincare",
            "Make my bed",
        )
        val GOALS = listOf(
            "health" to "Feel healthier",
            "focus" to "Focus better",
            "routine" to "Build a routine",
            "explore" to "Just exploring",
        )
    }
}
