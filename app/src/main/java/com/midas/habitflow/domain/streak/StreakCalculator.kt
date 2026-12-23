package com.midas.habitflow.domain.streak

import com.midas.habitflow.domain.model.DayState
import com.midas.habitflow.domain.model.DayStatus
import com.midas.habitflow.domain.model.StreakSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object StreakCalculator {

    fun currentStreak(
        checkInDates: Set<LocalDate>,
        bridgeDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        val anchor: LocalDate = when {
            // Westbound repeat: a check-in on local tomorrow means the user already
            // checked in on the date that is "tomorrow" in the new zone. Anchor there
            // so both distinct local dates count (TZ-11) without double counting.
            today.plusDays(1) in checkInDates -> today.plusDays(1)
            today in checkInDates -> today
            today.minusDays(1) in checkInDates || today.minusDays(1) in bridgeDates -> today.minusDays(1)
            else -> return 0
        }
        var count = 0
        var day = anchor
        while (day in checkInDates || day in bridgeDates) {
            if (day in checkInDates) count++
            day = day.minusDays(1)
        }
        return count
    }

    fun bestStreak(
        checkInDates: Set<LocalDate>,
        bridgeDates: Set<LocalDate>,
    ): Int {
        if (checkInDates.isEmpty()) return 0
        val sorted = checkInDates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val current = sorted[i]
            val gap = ChronoUnit.DAYS.between(prev, current)
            val bridged = gap > 1 && (1 until gap).all { offset ->
                prev.plusDays(offset) in bridgeDates
            }
            run = if (gap == 1L || bridged) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }

    fun summary(
        checkInDates: Set<LocalDate>,
        bridgeDates: Set<LocalDate>,
        today: LocalDate,
    ): StreakSummary = StreakSummary(
        current = currentStreak(checkInDates, bridgeDates, today),
        best = bestStreak(checkInDates, bridgeDates),
        checkedToday = today in checkInDates,
        totalCheckIns = checkInDates.size,
        isTodayBridge = today in bridgeDates,
    )

    fun last7Days(
        checkInDates: Set<LocalDate>,
        bridgeDates: Set<LocalDate>,
        today: LocalDate,
    ): List<DayState> = (6L downTo 0L).map { offset ->
        val date = today.minusDays(offset)
        val status = when {
            date in checkInDates -> DayStatus.DONE
            date in bridgeDates -> DayStatus.BRIDGE
            date > today -> DayStatus.UPCOMING
            date == today -> DayStatus.OPEN
            else -> DayStatus.MISSED
        }
        DayState(date, status)
    }
}
