package com.midas.habitflow.domain.streak

import com.midas.habitflow.domain.model.DayState
import com.midas.habitflow.domain.model.DayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {
    private val today = LocalDate.of(2026, 3, 10)
    private fun day(offset: Long): LocalDate = today.plusDays(offset)

    @Test
    fun `TZ-02 basic streak with today checked in`() {
        val checkIns = setOf(day(-2), day(-1), today)
        val summary = StreakCalculator.summary(checkIns, emptySet(), today)
        assertEquals(3, summary.current)
        assertEquals(3, summary.best)
        assertTrue(summary.checkedToday)
        assertEquals(3, summary.totalCheckIns)
    }

    @Test
    fun `TZ-03 streak stays alive when yesterday checked in and today open`() {
        val summary = StreakCalculator.summary(setOf(day(-1)), emptySet(), today)
        assertEquals(1, summary.current)
        assertEquals(1, summary.best)
        assertFalse(summary.checkedToday)
    }

    @Test
    fun `TZ-04 missed yesterday breaks streak`() {
        val summary = StreakCalculator.summary(setOf(day(-2)), emptySet(), today)
        assertEquals(0, summary.current)
        assertEquals(1, summary.best)
    }

    @Test
    fun `TZ-05 checking in today after a break starts a new streak`() {
        val summary = StreakCalculator.summary(setOf(day(-2), today), emptySet(), today)
        assertEquals(1, summary.current)
        assertEquals(1, summary.best)
        assertTrue(summary.checkedToday)
    }

    @Test
    fun `TZ-10 westbound repeat day keeps streak via tomorrow grace`() {
        val summary = StreakCalculator.summary(setOf(day(1)), emptySet(), today)
        assertEquals(1, summary.current)
        assertEquals(1, summary.best)
        assertFalse(summary.checkedToday)
    }

    @Test
    fun `TZ-11 westbound repeat day then check in today counts both local days`() {
        val summary = StreakCalculator.summary(setOf(today, day(1)), emptySet(), today)
        assertEquals(2, summary.current)
        assertEquals(2, summary.best)
        assertTrue(summary.checkedToday)
    }

    @Test
    fun `TZ-17 bridge connects check-ins without adding a day`() {
        val checkIns = setOf(today.minusDays(2), today)
        val bridges = setOf(today.minusDays(1))
        val summary = StreakCalculator.summary(checkIns, bridges, today)
        assertEquals(2, summary.current)
        assertEquals(2, summary.best)
        assertEquals(2, summary.totalCheckIns)
    }

    @Test
    fun `bridge keeps streak alive while today is open`() {
        val checkIns = setOf(today.minusDays(2))
        val bridges = setOf(today.minusDays(1))
        val summary = StreakCalculator.summary(checkIns, bridges, today)
        assertEquals(1, summary.current)
        assertEquals(1, summary.best)
        assertFalse(summary.checkedToday)
    }

    @Test
    fun `bridge today is reported but does not count as checked today`() {
        val summary = StreakCalculator.summary(setOf(today.minusDays(1)), setOf(today), today)
        assertEquals(1, summary.current)
        assertFalse(summary.checkedToday)
        assertTrue(summary.isTodayBridge)
    }

    @Test
    fun `best streak resets when gap has no bridge`() {
        val checkIns = setOf(today.minusDays(5), today.minusDays(4), today.minusDays(1), today)
        assertEquals(2, StreakCalculator.bestStreak(checkIns, emptySet()))
    }

    @Test
    fun `best streak returns zero for no check-ins`() {
        assertEquals(0, StreakCalculator.bestStreak(emptySet(), emptySet()))
        assertEquals(0, StreakCalculator.currentStreak(emptySet(), emptySet(), today))
    }

    @Test
    fun `TZ-12 bridge only covers skipped day, real missed days still break streak`() {
        val oldToday = today.plusDays(4)
        val checkIns = setOf(today.minusDays(4))
        val bridges = setOf(today.minusDays(3))
        val summary = StreakCalculator.summary(checkIns, bridges, oldToday)
        assertEquals(0, summary.current)
        assertEquals(1, summary.best)
    }

    @Test
    fun `last seven days maps done bridge open and missed states`() {
        val checkIns = setOf(today.minusDays(2), today)
        val bridges = setOf(today.minusDays(1))
        val days: List<DayState> = StreakCalculator.last7Days(checkIns, bridges, today)

        assertEquals(7, days.size)
        assertEquals(today, days.last().date)
        assertEquals(DayStatus.MISSED, days.first().status)
        assertEquals(
            listOf(
                DayStatus.MISSED,
                DayStatus.MISSED,
                DayStatus.MISSED,
                DayStatus.MISSED,
                DayStatus.DONE,
                DayStatus.BRIDGE,
                DayStatus.DONE,
            ),
            days.map { it.status },
        )
    }

    @Test
    fun `today unchecked is open not missed`() {
        val days = StreakCalculator.last7Days(setOf(today.minusDays(1)), emptySet(), today)
        assertEquals(DayStatus.DONE, days[days.lastIndex - 1].status)
        assertEquals(DayStatus.OPEN, days.last().status)
    }
}
