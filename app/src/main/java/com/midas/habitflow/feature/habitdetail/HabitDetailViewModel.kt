package com.midas.habitflow.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.StreakSummary
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.streak.StreakCalculator
import com.midas.habitflow.domain.usecase.ArchiveHabitUseCase
import com.midas.habitflow.domain.usecase.DeleteHabitUseCase
import com.midas.habitflow.domain.usecase.RenameHabitError
import com.midas.habitflow.domain.usecase.RenameHabitResult
import com.midas.habitflow.domain.usecase.RenameHabitUseCase
import com.midas.habitflow.domain.usecase.SetHabitReminderUseCase
import com.midas.habitflow.domain.usecase.ToggleCheckInResult
import com.midas.habitflow.domain.usecase.ToggleCheckInUseCase
import com.midas.habitflow.domain.usecase.UpdateHabitAppearanceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

private data class DetailOverlay(
    val month: YearMonth? = null,
    val renameOpen: Boolean = false,
    val renameError: RenameHabitError? = null,
    val appearanceOpen: Boolean = false,
    val closed: Boolean = false,
    val message: String? = null,
)

data class HabitDetailUiState(
    val loading: Boolean = true,
    val habit: Habit? = null,
    val streak: StreakSummary? = null,
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.now(),
    val renameOpen: Boolean = false,
    val renameError: RenameHabitError? = null,
    val appearanceOpen: Boolean = false,
    val closed: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    habitRepository: HabitRepository,
    checkInRepository: CheckInRepository,
    bridgeRepository: BridgeRepository,
    private val toggleCheckInUseCase: ToggleCheckInUseCase,
    private val archiveHabitUseCase: ArchiveHabitUseCase,
    private val deleteHabitUseCase: DeleteHabitUseCase,
    private val renameHabitUseCase: RenameHabitUseCase,
    private val updateHabitAppearanceUseCase: UpdateHabitAppearanceUseCase,
    private val setHabitReminderUseCase: SetHabitReminderUseCase,
    timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {
    private val habitId: Long = savedStateHandle.get<Long>("habitId") ?: 0L
    private val overlay = MutableStateFlow(DetailOverlay())

    val uiState: StateFlow<HabitDetailUiState> = combine(
        habitRepository.observeAll(),
        checkInRepository.observeForHabit(habitId),
        bridgeRepository.observeAll(),
        timeProvider.observeToday(),
        overlay,
    ) { habits, checkIns, bridges, snapshot, local ->
        val bridgeDates = bridges.map { it.localDate }.toSet()
        val dates = checkIns.map { it.localDate }.toSet()
        val habit = habits.firstOrNull { it.id == habitId }
        val enriched = habit?.copy(days = dates, bridges = bridgeDates)
        HabitDetailUiState(
            loading = false,
            habit = enriched,
            streak = enriched?.let { StreakCalculator.summary(dates, bridgeDates, snapshot.today) },
            today = snapshot.today,
            month = local.month ?: YearMonth.from(snapshot.today),
            renameOpen = local.renameOpen,
            renameError = local.renameError,
            appearanceOpen = local.appearanceOpen,
            closed = local.closed,
            message = local.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState(loading = true, month = YearMonth.from(timeProvider.today())),
    )

    init {
        analyticsTracker.track(AnalyticsEvent("habit_detail_viewed", params = mapOf("habit_id" to habitId)))
    }

    fun toggleToday() {
        viewModelScope.launch {
            when (toggleCheckInUseCase.toggle(habitId)) {
                is ToggleCheckInResult.Success -> Unit
                is ToggleCheckInResult.Failure -> overlay.update {
                    it.copy(message = "Couldn't save your check-in. Try again.")
                }
            }
        }
    }

    fun archive() {
        viewModelScope.launch {
            runCatching { archiveHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(closed = true) } }
                .onFailure { overlay.update { it.copy(message = "Couldn't archive this habit. Try again.") } }
        }
    }

    fun delete() {
        viewModelScope.launch {
            runCatching { deleteHabitUseCase(habitId) }
                .onSuccess { overlay.update { it.copy(closed = true) } }
                .onFailure { overlay.update { it.copy(message = "Couldn't delete this habit. Try again.") } }
        }
    }

    fun openRename() {
        overlay.update { it.copy(renameOpen = true, renameError = null) }
    }

    fun closeRename() {
        overlay.update { it.copy(renameOpen = false, renameError = null) }
    }

    fun rename(name: String) {
        viewModelScope.launch {
            when (val result = renameHabitUseCase(habitId, name)) {
                is RenameHabitResult.Success -> overlay.update { it.copy(renameOpen = false, renameError = null) }
                is RenameHabitResult.Failure -> overlay.update { it.copy(renameError = result.reason) }
            }
        }
    }

    fun openAppearance() {
        overlay.update { it.copy(appearanceOpen = true) }
    }

    fun closeAppearance() {
        overlay.update { it.copy(appearanceOpen = false) }
    }

    fun updateAppearance(iconKey: String, colorKey: String) {
        viewModelScope.launch {
            val saved = updateHabitAppearanceUseCase(habitId, iconKey, colorKey)
            if (saved) {
                overlay.update { it.copy(appearanceOpen = false) }
            } else {
                overlay.update {
                    it.copy(appearanceOpen = false, message = "Couldn't save this look. Try again.")
                }
            }
        }
    }

    fun setReminder(minuteOfDay: Int?) {
        viewModelScope.launch {
            val saved = setHabitReminderUseCase(habitId, minuteOfDay)
            if (!saved) {
                overlay.update { it.copy(message = "Couldn't save the reminder. Try again.") }
            }
        }
    }

    fun previousMonth() {
        val current = uiState.value.month
        overlay.update { it.copy(month = current.minusMonths(1)) }
    }

    fun nextMonth() {
        val current = uiState.value.month
        overlay.update { it.copy(month = current.plusMonths(1)) }
    }

    fun clearMessage() {
        overlay.update { it.copy(message = null) }
    }
}
