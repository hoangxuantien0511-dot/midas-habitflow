package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.HabitAppearance
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.RewardSlotRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

enum class CreateHabitError { EMPTY_NAME, TOO_LONG, DUPLICATE, FREE_LIMIT, STORAGE_ERROR }

sealed interface CreateHabitResult {
    data class Success(val habit: Habit) : CreateHabitResult
    data class Failure(val reason: CreateHabitError) : CreateHabitResult
}

@Singleton
class CreateHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
    private val rewardSlotRepository: RewardSlotRepository,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(
        name: String,
        source: String = "custom",
        isCustom: Boolean = true,
        iconKey: String? = null,
        colorKey: String? = null,
    ): CreateHabitResult = mutex.withLock {
        val trimmed = name.trim()
        try {
            when {
                trimmed.isEmpty() -> return@withLock reject(CreateHabitError.EMPTY_NAME, "empty_name")
                trimmed.length > MAX_HABIT_NAME_LENGTH -> return@withLock reject(CreateHabitError.TOO_LONG, "error")
            }

            val activeHabits = habitRepository.observeActive().first()
            if (activeHabits.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
                return@withLock reject(CreateHabitError.DUPLICATE, "duplicate")
            }

            val flags = featureFlagRepository.flags.first()
            val hasUnlimitedAccess = paywallRepository.isPremium() || !flags.paywallEnabled
            val bonusSlots = rewardSlotRepository.bonusSlotsFor(timeProvider.today())
            if (flags.paywallEnabled && !hasUnlimitedAccess && activeHabits.size >= flags.freeHabitLimit + bonusSlots) {
                return@withLock reject(CreateHabitError.FREE_LIMIT, "free_limit")
            }

            val now = timeProvider.now()
            val habit = Habit(
                id = 0L,
                name = trimmed,
                iconKey = HabitAppearance.resolveIconKey(iconKey, trimmed),
                colorKey = HabitAppearance.resolveColorKey(colorKey, trimmed),
                createdAt = now.toEpochMilli(),
                createdLocalDate = timeProvider.today(),
                sortOrder = (activeHabits.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            )
            val id = habitRepository.insert(habit)
            if (id <= 0L) return@withLock reject(CreateHabitError.STORAGE_ERROR, "error")
            val created = habit.copy(id = id)

            analyticsTracker.track(
                AnalyticsEvent(
                    name = "habit_created",
                    params = mapOf(
                        "source" to source,
                        "is_custom" to isCustom,
                        "habit_count_total" to (activeHabits.size + 1),
                    ),
                )
            )
            CreateHabitResult.Success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reject(CreateHabitError.STORAGE_ERROR, "error")
        }
    }

    private fun reject(error: CreateHabitError, analyticsReason: String): CreateHabitResult.Failure {
        analyticsTracker.track(
            AnalyticsEvent(
                name = "habit_create_failed",
                params = mapOf("reason" to analyticsReason),
            )
        )
        return CreateHabitResult.Failure(error)
    }

    companion object {
        const val MAX_HABIT_NAME_LENGTH = 40
    }
}
