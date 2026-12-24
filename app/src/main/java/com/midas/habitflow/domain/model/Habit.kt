package com.midas.habitflow.domain.model

import com.midas.habitflow.domain.streak.StreakCalculator
import java.time.LocalDate

data class Habit(
    val id: Long,
    val name: String,
    val iconKey: String? = null,
    val colorKey: String? = null,
    val createdAt: Long,
    val createdLocalDate: LocalDate,
    val archivedAt: Long? = null,
    val sortOrder: Int = 0,
    val reminderMinuteOfDay: Int? = null,
    val days: Set<LocalDate> = emptySet(),
    val bridges: Set<LocalDate> = emptySet(),
) {
    val isArchived: Boolean get() = archivedAt != null

    val hasReminder: Boolean get() = reminderMinuteOfDay != null && !isArchived

    fun checkedOn(date: LocalDate): Boolean = date in days

    fun streak(today: LocalDate): Int = StreakCalculator.currentStreak(days, bridges, today)

    fun streakSummary(today: LocalDate): StreakSummary =
        StreakCalculator.summary(days, bridges, today)
}
