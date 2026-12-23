package com.midas.habitflow.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.usecase.ArchiveHabitUseCase
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitResult
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.domain.usecase.DeleteHabitUseCase
import com.midas.habitflow.domain.usecase.EvaluateSoftPromptUseCase
import com.midas.habitflow.domain.usecase.ObserveTodayHabitsUseCase
import com.midas.habitflow.domain.usecase.ToggleCheckInResult
import com.midas.habitflow.domain.usecase.ToggleCheckInUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private data class HomeOverlay(
    val createOpen: Boolean = false,
    val createError: CreateHabitError? = null,
    val paywallPlacement: String? = null,
    val message: String? = null,
)

data class HomeUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val habits: List<HabitWithProgress> = emptyList(),
    val premium: Boolean = false,
    val paywallEnabled: Boolean = true,
    val createOpen: Boolean = false,
    val createError: CreateHabitError? = null,
    val paywallPlacement: String? = null,
    val message: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeTodayHabitsUseCase: ObserveTodayHabitsUseCase,
    private val createHabitUseCase: CreateHabitUseCase,
    private val toggleCheckInUseCase: ToggleCheckInUseCase,
    private val archiveHabitUseCase: ArchiveHabitUseCase,
    private val deleteHabitUseCase: DeleteHabitUseCase,
    private val evaluateSoftPromptUseCase: EvaluateSoftPromptUseCase,
    paywallRepository: PaywallRepository,
    featureFlagRepository: FeatureFlagRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val overlay = MutableStateFlow(HomeOverlay())

    val uiState: StateFlow<HomeUiState> = combine(
        observeTodayHabitsUseCase(),
        timeProvider.observeToday(),
        paywallRepository.premium,
        featureFlagRepository.flags,
        overlay,
    ) { habits, snapshot, premium, flags, local ->
        HomeUiState(
            loading = false,
            today = snapshot.today,
            habits = habits,
            premium = premium,
            paywallEnabled = flags.paywallEnabled,
            createOpen = local.createOpen,
            createError = local.createError,
            paywallPlacement = local.paywallPlacement,
            message = local.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(today = timeProvider.today()),
    )

    fun openCreateDialog() {
        overlay.update { it.copy(createOpen = true, createError = null) }
    }

    fun closeCreateDialog() {
        overlay.update { it.copy(createOpen = false, createError = null) }
    }

    fun createHabit(
        name: String,
        source: String,
        isCustom: Boolean,
        iconKey: String? = null,
        colorKey: String? = null,
    ) {
        viewModelScope.launch {
            when (val result = createHabitUseCase(name, source, isCustom, iconKey, colorKey)) {
                is CreateHabitResult.Success -> overlay.update {
                    it.copy(createOpen = false, createError = null)
                }
                is CreateHabitResult.Failure -> {
                    if (result.reason == CreateHabitError.FREE_LIMIT) {
                        overlay.update {
                            it.copy(createOpen = false, createError = null, paywallPlacement = "habit_limit")
                        }
                    } else {
                        overlay.update { it.copy(createError = result.reason) }
                    }
                }
            }
        }
    }

    fun consumePaywallPlacement() {
        overlay.update { it.copy(paywallPlacement = null) }
    }

    fun toggle(habitId: Long) {
        viewModelScope.launch {
            when (val result = toggleCheckInUseCase.toggle(habitId)) {
                is ToggleCheckInResult.Success -> {
                    if (result.checkedIn && result.changed && evaluateSoftPromptUseCase()) {
                        overlay.update { it.copy(paywallPlacement = "soft_prompt") }
                    }
                }
                is ToggleCheckInResult.Failure -> overlay.update {
                    it.copy(message = "Couldn't save your check-in. Try again.")
                }
            }
        }
    }

    fun archive(habitId: Long) {
        viewModelScope.launch {
            runCatching { archiveHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(message = "Habit archived") } }
                .onFailure { overlay.update { it.copy(message = "Couldn't archive this habit. Try again.") } }
        }
    }

    fun delete(habitId: Long) {
        viewModelScope.launch {
            runCatching { deleteHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(message = "Habit deleted") } }
                .onFailure { overlay.update { it.copy(message = "Couldn't delete this habit. Try again.") } }
        }
    }

    fun clearMessage() {
        overlay.update { it.copy(message = null) }
    }
}
