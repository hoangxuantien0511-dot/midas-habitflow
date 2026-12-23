package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.testing.FakeBridgeRepository
import com.midas.habitflow.testing.FakeCheckInRepository
import com.midas.habitflow.testing.FakeClockStateRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ToggleCheckInUseCaseTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val tokyo: ZoneId = ZoneId.of("Asia/Tokyo")

    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int, zone: ZoneId): Instant =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant()

    private class Fixture(initialInstant: Instant, initialZone: ZoneId) {
        val time = FakeTimeProvider(initialInstant, initialZone)
        val habits = FakeHabitRepository()
        val checkIns = FakeCheckInRepository()
        val bridges = FakeBridgeRepository()
        val clock = FakeClockStateRepository()
        val analytics = RecordingAnalyticsTracker()
        val reconcile = ReconcileClockUseCase(clock, bridges, time, analytics)
        val toggle = ToggleCheckInUseCase(checkIns, bridges, reconcile, time, analytics)

        fun reconcileOnly(): com.midas.habitflow.domain.streak.ReconcileResult = runBlocking { reconcile() }
    }

    private fun ToggleCheckInResult.success(): ToggleCheckInResult.Success {
        assertTrue("Expected Success but was $this", this is ToggleCheckInResult.Success)
        return this as ToggleCheckInResult.Success
    }

    @Test
    fun `TZ-01 late night New York check-in uses local date not UTC date`() = runBlocking {
        val instant = at(2026, 3, 10, 23, 50, ny)
        assertEquals(LocalDate.of(2026, 3, 11), instant.atZone(ZoneOffset.UTC).toLocalDate())
        val f = Fixture(instant, ny)

        val result = f.toggle.checkIn(1L).success()

        assertTrue(result.checkedIn)
        assertTrue(result.changed)
        assertEquals(LocalDate.of(2026, 3, 10), result.localDate)
        assertEquals(1, result.streak.current)
        assertTrue(result.streak.checkedToday)

        val stored = f.checkIns.getForDate(1L, LocalDate.of(2026, 3, 10))
        assertNotNull(stored)
        assertEquals(ny, stored!!.zoneId)
        assertEquals(ny.rules.getOffset(instant).totalSeconds, stored.utcOffsetSeconds)
        assertEquals(instant, stored.checkedInAt)
        assertNull(f.checkIns.getForDate(1L, LocalDate.of(2026, 3, 11)))

        val event = f.analytics.eventsNamed("habit_checked_in").single()
        assertEquals(1L, event.params["habit_id"])
        assertEquals(1, event.params["streak_count"])
        assertEquals("2026-03-10", event.params["local_date"])
        assertEquals("America/New_York", event.params["zone_id"])
        assertEquals(false, event.params["is_after_travel"])
    }

    @Test
    fun `TZ-06 toggling a checked habit today undoes it`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 12, 0, ny), ny)
        f.toggle.checkIn(1L).success()

        val result = f.toggle.toggle(1L).success()

        assertFalse(result.checkedIn)
        assertTrue(result.changed)
        assertEquals(LocalDate.of(2026, 3, 10), result.localDate)
        assertEquals(0, result.streak.current)
        assertFalse(result.streak.checkedToday)
        assertNull(f.checkIns.getForDate(1L, LocalDate.of(2026, 3, 10)))
        assertTrue(f.checkIns.all().isEmpty())

        val event = f.analytics.eventsNamed("check_in_undone").single()
        assertEquals(1L, event.params["habit_id"])
        assertEquals("2026-03-10", event.params["local_date"])
    }

    @Test
    fun `TZ-07 calling check-in twice same day is idempotent`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 12, 0, ny), ny)

        val first = f.toggle.checkIn(1L).success()
        val second = f.toggle.checkIn(1L).success()

        assertTrue(first.changed)
        assertFalse(second.changed)
        assertTrue(second.checkedIn)
        assertEquals(1, second.streak.current)
        assertEquals(1, f.checkIns.all().size)
        assertEquals(1, f.analytics.eventsNamed("habit_checked_in").size)
    }

    @Test
    fun `undo twice is idempotent and logs once`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 12, 0, ny), ny)
        f.toggle.checkIn(1L).success()

        val first = f.toggle.undo(1L).success()
        val second = f.toggle.undo(1L).success()

        assertTrue(first.changed)
        assertFalse(second.changed)
        assertFalse(second.checkedIn)
        assertTrue(f.checkIns.all().isEmpty())
        assertEquals(1, f.analytics.eventsNamed("check_in_undone").size)
    }

    @Test
    fun `TZ-08 and TZ-09 eastbound travel bridges skipped day then check-in continues streak`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 22, 0, ny), ny)
        f.toggle.checkIn(1L).success()

        val travelInstant = at(2026, 3, 12, 10, 0, tokyo)
        f.time.setTime(travelInstant, tokyo)
        val result = f.toggle.checkIn(1L).success()

        assertEquals(LocalDate.of(2026, 3, 12), result.localDate)
        assertTrue(result.checkedIn)
        assertTrue(result.changed)
        assertEquals(2, result.streak.current)
        assertEquals(2, result.streak.best)
        assertTrue(result.streak.checkedToday)
        assertEquals(listOf(LocalDate.of(2026, 3, 11)), result.reconcile.bridgesToCreate)

        assertEquals(setOf(LocalDate.of(2026, 3, 11)), f.bridges.getDates())
        assertEquals(
            setOf(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12)),
            f.checkIns.getDatesForHabit(1L),
        )

        val lastEvent = f.analytics.eventsNamed("habit_checked_in").last()
        assertEquals(2, lastEvent.params["streak_count"])
        assertEquals("2026-03-12", lastEvent.params["local_date"])
        assertEquals("Asia/Tokyo", lastEvent.params["zone_id"])
        assertEquals(true, lastEvent.params["is_after_travel"])
    }

    @Test
    fun `TZ-08 after travel without check-in today is not checked today`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 22, 0, ny), ny)
        val habitId = f.habits.seed(
            com.midas.habitflow.domain.model.Habit(
                id = 0L,
                name = "Read",
                createdAt = 0L,
                createdLocalDate = LocalDate.of(2026, 3, 1),
            )
        ).id
        f.toggle.checkIn(habitId).success()

        f.time.setTime(at(2026, 3, 12, 10, 0, tokyo), tokyo)
        val observation = f.reconcileOnly()

        assertEquals(listOf(LocalDate.of(2026, 3, 11)), observation.bridgesToCreate)
        assertEquals(setOf(LocalDate.of(2026, 3, 11)), f.bridges.getDates())
        val dates = f.checkIns.getDatesForHabit(habitId)
        val summary = com.midas.habitflow.domain.streak.StreakCalculator.summary(
            dates,
            f.bridges.getDates(),
            LocalDate.of(2026, 3, 12),
        )
        assertFalse(summary.checkedToday)
        assertEquals(1, summary.current)
    }

    @Test
    fun `TZ-10 and TZ-11 westbound repeat day keeps streak and checking in adds new local day`() = runBlocking {
        val f = Fixture(at(2026, 3, 12, 8, 0, tokyo), tokyo)
        f.toggle.checkIn(1L).success()

        f.time.setTime(at(2026, 3, 11, 19, 0, ny), ny)
        val travel = f.reconcileOnly()
        assertTrue(travel.shiftDays < 0)
        assertTrue(travel.bridgesToCreate.isEmpty())
        assertTrue(f.bridges.all().isEmpty())

        val result = f.toggle.checkIn(1L).success()

        assertEquals(LocalDate.of(2026, 3, 11), result.localDate)
        assertEquals(2, result.streak.current)
        assertEquals(2, result.streak.best)
        assertTrue(result.streak.checkedToday)
        assertEquals(
            setOf(LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 12)),
            f.checkIns.getDatesForHabit(1L),
        )
        assertTrue(f.bridges.all().isEmpty())
    }

    @Test
    fun `repository failure returns Failure without crashing`() = runBlocking {
        val f = Fixture(at(2026, 3, 10, 12, 0, ny), ny)
        f.checkIns.failOnRead = true

        val result = f.toggle.checkIn(1L)

        assertTrue(result is ToggleCheckInResult.Failure)
        assertTrue(f.analytics.eventsNamed("habit_checked_in").isEmpty())
    }
}
