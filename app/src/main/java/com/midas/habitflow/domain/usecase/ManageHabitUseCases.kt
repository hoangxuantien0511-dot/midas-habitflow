package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.HabitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArchiveHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
    private val reminderScheduler: ReminderScheduler,
) {
    suspend operator fun invoke(habitId: Long) {
        habitRepository.archive(habitId, timeProvider.now())
        reminderScheduler.sync(habitId)
        analyticsTracker.track(AnalyticsEvent("habit_archived", params = mapOf("habit_id" to habitId)))
    }
}

@Singleton
class DeleteHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val analyticsTracker: AnalyticsTracker,
    private val reminderScheduler: ReminderScheduler,
) {
    suspend operator fun invoke(habitId: Long) {
        habitRepository.delete(habitId)
        reminderScheduler.sync(habitId)
        analyticsTracker.track(AnalyticsEvent("habit_deleted", params = mapOf("habit_id" to habitId)))
    }
}

enum class RenameHabitError { EMPTY_NAME, TOO_LONG, DUPLICATE, NOT_FOUND, STORAGE_ERROR }

sealed interface RenameHabitResult {
    data class Success(val habitName: String) : RenameHabitResult
    data class Failure(val reason: RenameHabitError) : RenameHabitResult
}

@Singleton
class UpdateHabitAppearanceUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(habitId: Long, iconKey: String, colorKey: String): Boolean = mutex.withLock {
        if (!HabitAppearance.isValidIconKey(iconKey) || !HabitAppearance.isValidColorKey(colorKey)) {
            return@withLock false
        }
        try {
            val habit = habitRepository.getById(habitId) ?: return@withLock false
            habitRepository.update(habit.copy(iconKey = iconKey, colorKey = colorKey))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }
}

@Singleton
class RenameHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(habitId: Long, name: String): RenameHabitResult = mutex.withLock {
        val trimmed = name.trim()
        try {
            when {
                trimmed.isEmpty() -> return@withLock RenameHabitResult.Failure(RenameHabitError.EMPTY_NAME)
                trimmed.length > CreateHabitUseCase.MAX_HABIT_NAME_LENGTH ->
                    return@withLock RenameHabitResult.Failure(RenameHabitError.TOO_LONG)
            }
            val habit = habitRepository.getById(habitId)
                ?: return@withLock RenameHabitResult.Failure(RenameHabitError.NOT_FOUND)
            val active = habitRepository.observeActive().first()
            if (active.any { it.id != habitId && it.name.trim().equals(trimmed, ignoreCase = true) }) {
                return@withLock RenameHabitResult.Failure(RenameHabitError.DUPLICATE)
            }
            habitRepository.update(habit.copy(name = trimmed))
            RenameHabitResult.Success(trimmed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            RenameHabitResult.Failure(RenameHabitError.STORAGE_ERROR)
        }
    }
}
