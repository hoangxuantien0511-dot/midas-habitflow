package com.midas.habitflow.domain.usecase

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.domain.model.StreakSummary
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.streak.ReconcileResult
import com.midas.habitflow.domain.streak.StreakCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ToggleCheckInResult {
    data class Success(
        val checkedIn: Boolean,
        val changed: Boolean,
        val localDate: LocalDate,
        val streak: StreakSummary,
        val reconcile: ReconcileResult,
    ) : ToggleCheckInResult

    data class Failure(val cause: Throwable) : ToggleCheckInResult
}

@Singleton
class ToggleCheckInUseCase @Inject constructor(
    private val checkInRepository: CheckInRepository,
    private val bridgeRepository: BridgeRepository,
    private val reconcileClockUseCase: ReconcileClockUseCase,
    private val timeProvider: TimeProvider,
    private val analyticsTracker: AnalyticsTracker,
) {
    private val mutex = Mutex()

    suspend fun toggle(habitId: Long): ToggleCheckInResult =
        mutex.withLock { perform(habitId, Operation.TOGGLE) }

    suspend fun checkIn(habitId: Long): ToggleCheckInResult =
        mutex.withLock { perform(habitId, Operation.CHECK_IN) }

    suspend fun undo(habitId: Long): ToggleCheckInResult =
        mutex.withLock { perform(habitId, Operation.UNDO) }

    private suspend fun perform(habitId: Long, operation: Operation): ToggleCheckInResult {
        return try {
            val now = timeProvider.now()
            val zone = timeProvider.currentZone()
            val today = now.atZone(zone).toLocalDate()
            val reconcile = reconcileClockUseCase(now, zone)
            val existing = checkInRepository.getForDate(habitId, today)

            val shouldInsert = when (operation) {
                Operation.TOGGLE, Operation.CHECK_IN -> existing == null
                Operation.UNDO -> false
            }
            val shouldDelete = existing != null && when (operation) {
                Operation.TOGGLE, Operation.UNDO -> true
                Operation.CHECK_IN -> false
            }

            var changed = false
            if (shouldInsert) {
                val checkIn = CheckIn(
                    id = 0L,
                    habitId = habitId,
                    localDate = today,
                    checkedInAt = now,
                    zoneId = zone,
                    utcOffsetSeconds = zone.rules.getOffset(now).totalSeconds,
                )
                changed = checkInRepository.insert(checkIn) != -1L
            } else if (shouldDelete) {
                changed = checkInRepository.delete(habitId, today) > 0
            }

            val dates = checkInRepository.getDatesForHabit(habitId)
            val bridgeDates = bridgeRepository.getDates()
            val summary = StreakCalculator.summary(dates, bridgeDates, today)
            val checkedIn = today in dates

            if (changed) {
                if (checkedIn) {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "habit_checked_in",
                            params = mapOf(
                                "habit_id" to habitId,
                                "streak_count" to summary.current,
                                "local_date" to today.toString(),
                                "zone_id" to zone.id,
                                "is_after_travel" to (reconcile.bridgesToCreate.isNotEmpty() || today in bridgeDates),
                            ),
                        )
                    )
                } else {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "check_in_undone",
                            params = mapOf(
                                "habit_id" to habitId,
                                "local_date" to today.toString(),
                            ),
                        )
                    )
                }
            }

            ToggleCheckInResult.Success(
                checkedIn = checkedIn,
                changed = changed,
                localDate = today,
                streak = summary,
                reconcile = reconcile,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ToggleCheckInResult.Failure(e)
        }
    }

    private enum class Operation { TOGGLE, CHECK_IN, UNDO }
}
