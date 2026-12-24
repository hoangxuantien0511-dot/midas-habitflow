package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakeReminderScheduler
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ManageHabitUseCasesTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val instant: Instant = LocalDateTime.of(2026, 3, 10, 9, 30).atZone(ny).toInstant()

    private fun habit(id: Long, name: String, archivedAt: Long? = null) = Habit(
        id = id,
        name = name,
        createdAt = 0L,
        createdLocalDate = LocalDate.of(2026, 3, 1),
        archivedAt = archivedAt,
        sortOrder = id.toInt(),
    )

    @Test
    fun `archive stamps time and logs analytics`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Drink water"))
        val analytics = RecordingAnalyticsTracker()
        val scheduler = FakeReminderScheduler()
        val useCase = ArchiveHabitUseCase(habits, FakeTimeProvider(instant, ny), analytics, scheduler)

        useCase(seeded.id)

        val stored = habits.all().single()
        assertEquals(instant.toEpochMilli(), stored.archivedAt)
        assertTrue(stored.isArchived)
        assertEquals(listOf(seeded.id), scheduler.syncedIds)
        val event = analytics.eventsNamed("habit_archived").single()
        assertEquals(seeded.id, event.params["habit_id"])
    }

    @Test
    fun `delete removes habit and logs analytics`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Stretch"))
        val analytics = RecordingAnalyticsTracker()
        val scheduler = FakeReminderScheduler()
        val useCase = DeleteHabitUseCase(habits, analytics, scheduler)

        useCase(seeded.id)

        assertTrue(habits.all().isEmpty())
        assertEquals(listOf(seeded.id), scheduler.syncedIds)
        val event = analytics.eventsNamed("habit_deleted").single()
        assertEquals(seeded.id, event.params["habit_id"])
    }

    @Test
    fun `rename trims and updates active habit`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val useCase = RenameHabitUseCase(habits)

        val result = useCase(seeded.id, "  Evening walk  ")

        assertEquals(RenameHabitResult.Success("Evening walk"), result)
        assertEquals("Evening walk", habits.all().single().name)
    }

    @Test
    fun `rename rejects empty and too long names`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val useCase = RenameHabitUseCase(habits)

        assertEquals(
            RenameHabitResult.Failure(RenameHabitError.EMPTY_NAME),
            useCase(seeded.id, "   "),
        )
        assertEquals(
            RenameHabitResult.Failure(RenameHabitError.TOO_LONG),
            useCase(seeded.id, "a".repeat(CreateHabitUseCase.MAX_HABIT_NAME_LENGTH + 1)),
        )
        assertEquals("Walk", habits.all().single().name)
    }

    @Test
    fun `rename rejects duplicate among active habits ignoring case`() = runBlocking {
        val habits = FakeHabitRepository()
        val walk = habits.seed(habit(0L, "Walk"))
        val water = habits.seed(habit(0L, "Water"))
        val useCase = RenameHabitUseCase(habits)

        val result = useCase(walk.id, "water")

        assertEquals(RenameHabitResult.Failure(RenameHabitError.DUPLICATE), result)
        assertEquals("Walk", habits.all().first { it.id == walk.id }.name)
        assertEquals("Water", habits.all().first { it.id == water.id }.name)
    }

    @Test
    fun `rename allows keeping own name and ignores archived duplicates`() = runBlocking {
        val habits = FakeHabitRepository()
        val active = habits.seed(habit(0L, "Walk"))
        habits.seed(habit(0L, "Walk", archivedAt = 123L))
        val useCase = RenameHabitUseCase(habits)

        val ownName = useCase(active.id, "walk")
        assertEquals(RenameHabitResult.Success("walk"), ownName)
        val renamed = useCase(active.id, "Morning walk")
        assertEquals(RenameHabitResult.Success("Morning walk"), renamed)
        assertEquals("Morning walk", habits.all().first { it.id == active.id }.name)
    }

    @Test
    fun `rename fails when habit is missing or storage errors`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val useCase = RenameHabitUseCase(habits)

        assertEquals(
            RenameHabitResult.Failure(RenameHabitError.NOT_FOUND),
            useCase(999L, "Run"),
        )

        habits.failUpdates = true
        assertEquals(
            RenameHabitResult.Failure(RenameHabitError.STORAGE_ERROR),
            useCase(seeded.id, "Run"),
        )
        habits.failUpdates = false
        assertFalse(habits.all().single().name == "Run")
    }

    @Test
    fun `update appearance stores valid icon and color`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk"))
        val useCase = UpdateHabitAppearanceUseCase(habits)

        assertTrue(useCase(seeded.id, "bolt", "coral"))

        val stored = habits.all().single()
        assertEquals("bolt", stored.iconKey)
        assertEquals("coral", stored.colorKey)
        assertEquals("Walk", stored.name)
    }

    @Test
    fun `update appearance rejects invalid keys without touching habit`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk").copy(iconKey = "walk", colorKey = "forest"))
        val useCase = UpdateHabitAppearanceUseCase(habits)

        assertFalse(useCase(seeded.id, "rocket", "forest"))
        assertFalse(useCase(seeded.id, "walk", "black"))

        val stored = habits.all().single()
        assertEquals("walk", stored.iconKey)
        assertEquals("forest", stored.colorKey)
    }

    @Test
    fun `update appearance fails for missing habit or storage error`() = runBlocking {
        val habits = FakeHabitRepository()
        val seeded = habits.seed(habit(0L, "Walk").copy(iconKey = "walk", colorKey = "forest"))
        val useCase = UpdateHabitAppearanceUseCase(habits)

        assertFalse(useCase(999L, "bolt", "coral"))

        habits.failUpdates = true
        assertFalse(useCase(seeded.id, "bolt", "coral"))
        habits.failUpdates = false
        assertEquals("walk", habits.all().single().iconKey)
    }
}
