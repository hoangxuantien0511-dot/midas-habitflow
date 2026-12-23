package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.domain.model.DayStatus
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.testing.FakeBridgeRepository
import com.midas.habitflow.testing.FakeCheckInRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakeTimeProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ObserveTodayHabitsUseCaseTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val today: LocalDate = LocalDate.of(2026, 3, 12)
    private val instant: Instant = LocalDateTime.of(2026, 3, 12, 12, 0).atZone(ny).toInstant()

    private class Fixture(instant: Instant, private val zone: ZoneId, private val today: LocalDate) {
        val time = FakeTimeProvider(instant, zone)
        val habitRepo = FakeHabitRepository()
        val checkInRepo = FakeCheckInRepository()
        val bridgeRepo = FakeBridgeRepository()
        val useCase = ObserveTodayHabitsUseCase(habitRepo, checkInRepo, bridgeRepo, time)

        fun checkIn(habitId: Long, date: LocalDate) {
            checkInRepo.seed(
                CheckIn(
                    id = 0L,
                    habitId = habitId,
                    localDate = date,
                    checkedInAt = date.atStartOfDay(zone).toInstant(),
                    zoneId = zone,
                    utcOffsetSeconds = 0,
                )
            )
        }

        fun seedHabit(name: String, sortOrder: Int = 0, archivedAt: Long? = null): Habit =
            habitRepo.seed(
                Habit(
                    id = 0L,
                    name = name,
                    createdAt = 0L,
                    createdLocalDate = today.minusDays(30),
                    archivedAt = archivedAt,
                    sortOrder = sortOrder,
                )
            )
    }

    @Test
    fun `emits active habits sorted with progress and excludes archived`() = runBlocking {
        val f = Fixture(instant, ny, today)
        val habitA = f.seedHabit("Stretch", sortOrder = 1)
        val habitB = f.seedHabit("Read", sortOrder = 0)
        val archived = f.seedHabit("Old habit", sortOrder = -1, archivedAt = 999L)
        f.seedHabit("Old habit 2", sortOrder = -2, archivedAt = 999L)

        f.checkIn(habitA.id, today.minusDays(2))
        f.checkIn(habitA.id, today.minusDays(1))
        f.checkIn(habitA.id, today)
        f.checkIn(habitB.id, today.minusDays(3))
        f.checkIn(habitB.id, today.minusDays(2))
        f.checkIn(archived.id, today)

        val result = f.useCase().first()

        assertEquals(listOf(habitB.id, habitA.id), result.map { it.habit.id })

        val a = result.first { it.habit.id == habitA.id }
        assertEquals(3, a.streak.current)
        assertEquals(3, a.streak.best)
        assertTrue(a.streak.checkedToday)
        assertEquals(setOf(today.minusDays(2), today.minusDays(1), today), a.habit.days)
        assertEquals(DayStatus.DONE, a.last7Days.last().status)
        assertEquals(7, a.last7Days.size)

        val b = result.first { it.habit.id == habitB.id }
        assertEquals(0, b.streak.current)
        assertEquals(2, b.streak.best)
        assertFalse(b.streak.checkedToday)
        assertEquals(
            listOf(
                DayStatus.MISSED,
                DayStatus.MISSED,
                DayStatus.MISSED,
                DayStatus.DONE,
                DayStatus.DONE,
                DayStatus.MISSED,
                DayStatus.OPEN,
            ),
            b.last7Days.map { it.status },
        )
    }

    @Test
    fun `TZ-18 bridge is global across habits and progress updates when day changes`() = runBlocking {
        val f = Fixture(instant, ny, today)
        val habitA = f.seedHabit("A", sortOrder = 0)
        val habitB = f.seedHabit("B", sortOrder = 1)
        f.bridgeRepo.seed(today.minusDays(1))

        f.checkIn(habitA.id, today.minusDays(2))
        f.checkIn(habitA.id, today)
        f.checkIn(habitB.id, today.minusDays(2))

        val before = f.useCase().first()
        val aBefore = before.first { it.habit.id == habitA.id }
        val bBefore = before.first { it.habit.id == habitB.id }

        assertEquals(2, aBefore.streak.current)
        assertEquals(2, aBefore.streak.best)
        assertTrue(aBefore.streak.checkedToday)
        assertEquals(1, bBefore.streak.current)
        assertEquals(1, bBefore.streak.best)
        assertFalse(bBefore.streak.checkedToday)
        assertEquals(DayStatus.BRIDGE, bBefore.last7Days[5].status)
        assertEquals(1, bBefore.last7Days.count { it.status == DayStatus.BRIDGE })
        assertTrue(aBefore.habit.bridges.contains(today.minusDays(1)))
        assertTrue(bBefore.habit.bridges.contains(today.minusDays(1)))

        f.time.setLocalDate(today.plusDays(1), newZone = ny)
        val after = f.useCase().first()
        val aAfter = after.first { it.habit.id == habitA.id }
        assertEquals(2, aAfter.streak.current)
        assertEquals(2, aAfter.streak.best)
        assertFalse(aAfter.streak.checkedToday)
    }

    @Test
    fun `emits empty list when no active habits`() = runBlocking {
        val f = Fixture(instant, ny, today)

        assertTrue(f.useCase().first().isEmpty())
    }
}
