package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.HabitWithProgress
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.streak.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveTodayHabitsUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val checkInRepository: CheckInRepository,
    private val bridgeRepository: BridgeRepository,
    private val timeProvider: TimeProvider,
) {
    operator fun invoke(): Flow<List<HabitWithProgress>> = combine(
        habitRepository.observeActive(),
        checkInRepository.observeAll(),
        bridgeRepository.observeAll(),
        timeProvider.observeToday(),
    ) { habits, checkIns, bridges, snapshot ->
        val datesByHabit = checkIns.groupBy { it.habitId }
        val bridgeDates = bridges.map { it.localDate }.toSet()
        habits
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .map { habit ->
                val dates = datesByHabit[habit.id].orEmpty().map { it.localDate }.toSet()
                val enriched = habit.copy(days = dates, bridges = bridgeDates)
                HabitWithProgress(
                    habit = enriched,
                    streak = StreakCalculator.summary(dates, bridgeDates, snapshot.today),
                    last7Days = StreakCalculator.last7Days(dates, bridgeDates, snapshot.today),
                )
            }
    }
}
