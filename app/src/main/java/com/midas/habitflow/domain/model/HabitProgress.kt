package com.midas.habitflow.domain.model

import java.time.LocalDate

data class StreakSummary(
    val current: Int,
    val best: Int,
    val checkedToday: Boolean,
    val totalCheckIns: Int,
    val isTodayBridge: Boolean = false,
)

enum class DayStatus { DONE, OPEN, MISSED, BRIDGE, UPCOMING }

data class DayState(
    val date: LocalDate,
    val status: DayStatus,
)

data class HabitWithProgress(
    val habit: Habit,
    val streak: StreakSummary,
    val last7Days: List<DayState>,
)
