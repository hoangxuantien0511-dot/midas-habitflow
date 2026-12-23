package com.midas.habitflow.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.usecase.ObserveTodayHabitsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DayInsight(
    val date: LocalDate,
    val done: Int,
    val total: Int,
)

data class InsightsUiState(
    val loading: Boolean = true,
    val week: List<DayInsight> = emptyList(),
    val totalHabits: Int = 0,
    val completionRatePercent: Int = 0,
    val totalCheckIns: Int = 0,
    val bestHabitName: String? = null,
    val bestHabitStreak: Int = 0,
    val hasData: Boolean = false,
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    observeTodayHabitsUseCase: ObserveTodayHabitsUseCase,
    timeProvider: TimeProvider,
) : ViewModel() {
    val uiState: StateFlow<InsightsUiState> = combine(
        observeTodayHabitsUseCase(),
        timeProvider.observeToday(),
    ) { habits, snapshot ->
        val dates = (6L downTo 0L).map { snapshot.today.minusDays(it) }
        val week = dates.map { date ->
            DayInsight(
                date = date,
                done = habits.count { it.habit.checkedOn(date) },
                total = habits.size,
            )
        }
        val totalSlots = habits.size * week.size
        val totalDone = week.sumOf { it.done }
        val best = habits.maxWithOrNull(
            compareBy({ it.streak.current }, { it.streak.best }, { it.streak.totalCheckIns })
        )
        InsightsUiState(
            loading = false,
            week = week,
            totalHabits = habits.size,
            completionRatePercent = if (totalSlots == 0) 0 else (totalDone * 100) / totalSlots,
            totalCheckIns = habits.sumOf { it.streak.totalCheckIns },
            bestHabitName = best?.habit?.name,
            bestHabitStreak = best?.streak?.current ?: 0,
            hasData = habits.any { it.streak.totalCheckIns > 0 },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )
}
