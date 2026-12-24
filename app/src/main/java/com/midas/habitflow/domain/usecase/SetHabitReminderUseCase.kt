package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.reminder.ReminderSchedule
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.HabitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SetHabitReminderUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val reminderScheduler: ReminderScheduler,
    private val analyticsTracker: AnalyticsTracker,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(habitId: Long, minuteOfDay: Int?): Boolean = mutex.withLock {
        if (minuteOfDay != null && !ReminderSchedule.isValidMinuteOfDay(minuteOfDay)) {
            return@withLock false
        }
        try {
            val habit = habitRepository.getById(habitId) ?: return@withLock false
            habitRepository.update(habit.copy(reminderMinuteOfDay = minuteOfDay))
            reminderScheduler.sync(habitId)
            analyticsTracker.track(
                AnalyticsEvent(
                    "habit_reminder_set",
                    params = mapOf("habit_id" to habitId, "enabled" to (minuteOfDay != null)),
                ),
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }
}
