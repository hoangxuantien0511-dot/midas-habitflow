package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakeReminderScheduler
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SetHabitReminderUseCaseTest {
    private fun habit(id: Long, name: String, archivedAt: Long? = null) = Habit(
        id = id,
        name = name,
        createdAt = 0L,
        createdLocalDate = LocalDate.of(2026, 3, 1),
        archivedAt = archivedAt,
        sortOrder = id.toInt(),
    )

    @Test
    fun `sets reminder, syncs alarm and logs analytics`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Drink water"))
        val scheduler = FakeReminderScheduler()
        val analytics = RecordingAnalyticsTracker()
        val useCase = SetHabitReminderUseCase(habits, scheduler, analytics)

        val saved = useCase(seeded.id, 8 * 60 + 15)

        assertTrue(saved)
        assertEquals(8 * 60 + 15, habits.all().single().reminderMinuteOfDay)
        assertEquals(listOf(seeded.id), scheduler.syncedIds)
        val event = analytics.eventsNamed("habit_reminder_set").single()
        assertEquals(seeded.id, event.params["habit_id"])
        assertEquals(true, event.params["enabled"])
    }

    @Test
    fun `clears reminder, syncs alarm and logs disabled`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Stretch").copy(reminderMinuteOfDay = 7 * 60))
        val scheduler = FakeReminderScheduler()
        val analytics = RecordingAnalyticsTracker()
        val useCase = SetHabitReminderUseCase(habits, scheduler, analytics)

        val saved = useCase(seeded.id, null)

        assertTrue(saved)
        assertNull(habits.all().single().reminderMinuteOfDay)
        assertEquals(listOf(seeded.id), scheduler.syncedIds)
        val event = analytics.eventsNamed("habit_reminder_set").single()
        assertEquals(false, event.params["enabled"])
    }

    @Test
    fun `rejects out of range minutes without touching habit`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val scheduler = FakeReminderScheduler()
        val analytics = RecordingAnalyticsTracker()
        val useCase = SetHabitReminderUseCase(habits, scheduler, analytics)

        assertFalse(useCase(seeded.id, -1))
        assertFalse(useCase(seeded.id, 24 * 60))
        assertFalse(useCase(seeded.id, 9999))

        assertNull(habits.all().single().reminderMinuteOfDay)
        assertTrue(scheduler.syncedIds.isEmpty())
        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun `fails for missing habit`() = runBlocking {
        val habits = FakeHabitRepository()
        val scheduler = FakeReminderScheduler()
        val useCase = SetHabitReminderUseCase(habits, scheduler, RecordingAnalyticsTracker())

        assertFalse(useCase(404L, 9 * 60))
        assertTrue(scheduler.syncedIds.isEmpty())
    }

    @Test
    fun `fails when storage or scheduler errors`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val scheduler = FakeReminderScheduler()
        val analytics = RecordingAnalyticsTracker()
        val useCase = SetHabitReminderUseCase(habits, scheduler, analytics)

        habits.failUpdates = true
        assertFalse(useCase(seeded.id, 9 * 60))
        habits.failUpdates = false

        scheduler.failOnSync = true
        assertFalse(useCase(seeded.id, 9 * 60))
        scheduler.failOnSync = false

        assertTrue(analytics.events.isEmpty())
    }
}
