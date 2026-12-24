package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeRewardSlotRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CreateHabitUseCaseTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val instant: Instant = LocalDateTime.of(2026, 3, 10, 12, 0).atZone(ny).toInstant()

    private class Fixture(instant: Instant, zone: ZoneId) {
        val time = FakeTimeProvider(instant, zone)
        val habits = FakeHabitRepository()
        val flags = FakeFeatureFlagRepository()
        val paywall = FakePaywallRepository()
        val analytics = RecordingAnalyticsTracker()
        val rewardSlots = FakeRewardSlotRepository()
        val useCase = CreateHabitUseCase(habits, flags, paywall, time, analytics, rewardSlots)
    }

    private fun Seed(
        name: String,
        archivedAt: Long? = null,
        sortOrder: Int = 0,
    ): Habit = Habit(
        id = 0L,
        name = name,
        createdAt = 0L,
        createdLocalDate = LocalDate.of(2026, 3, 1),
        archivedAt = archivedAt,
        sortOrder = sortOrder,
    )

    @Test
    fun `creates trimmed habit and logs analytics`() = runBlocking {
        val f = Fixture(instant, ny)

        val result = f.useCase("  Drink water  ", source = "quick_pick", isCustom = false)

        assertTrue(result is CreateHabitResult.Success)
        val habit = (result as CreateHabitResult.Success).habit
        assertEquals("Drink water", habit.name)
        assertEquals(1L, habit.id)
        assertEquals(instant.toEpochMilli(), habit.createdAt)
        assertEquals(LocalDate.of(2026, 3, 10), habit.createdLocalDate)
        assertEquals(0, habit.sortOrder)
        assertEquals(1, f.habits.all().size)

        val event = f.analytics.eventsNamed("habit_created").single()
        assertEquals("quick_pick", event.params["source"])
        assertEquals(false, event.params["is_custom"])
        assertEquals(1, event.params["habit_count_total"])
    }

    @Test
    fun `rejects blank name`() = runBlocking {
        val f = Fixture(instant, ny)

        val result = f.useCase("   ")

        assertEquals(CreateHabitResult.Failure(CreateHabitError.EMPTY_NAME), result)
        assertTrue(f.habits.all().isEmpty())
        assertEquals("empty_name", f.analytics.eventsNamed("habit_create_failed").single().params["reason"])
    }

    @Test
    fun `rejects name longer than 40 characters`() = runBlocking {
        val f = Fixture(instant, ny)

        val result = f.useCase("a".repeat(41))

        assertEquals(CreateHabitResult.Failure(CreateHabitError.TOO_LONG), result)
        assertEquals("error", f.analytics.eventsNamed("habit_create_failed").single().params["reason"])
        assertTrue(f.habits.all().isEmpty())
    }

    @Test
    fun `accepts name of exactly 40 characters`() = runBlocking {
        val f = Fixture(instant, ny)

        val result = f.useCase("a".repeat(40))

        assertTrue(result is CreateHabitResult.Success)
        assertEquals(40, (result as CreateHabitResult.Success).habit.name.length)
    }

    @Test
    fun `rejects duplicate name ignoring case and outer whitespace`() = runBlocking {
        val f = Fixture(instant, ny)
        f.habits.seed(Seed("Drink water"))

        val result = f.useCase("  drink WATER ")

        assertEquals(CreateHabitResult.Failure(CreateHabitError.DUPLICATE), result)
        assertEquals(1, f.habits.all().size)
        assertEquals("duplicate", f.analytics.eventsNamed("habit_create_failed").single().params["reason"])
    }

    @Test
    fun `archived habit does not block duplicate name or free-limit count`() = runBlocking {
        val f = Fixture(instant, ny)
        f.habits.seed(Seed("Drink water", archivedAt = 123L, sortOrder = 0))
        f.flags.set(AppFlags(freeHabitLimit = 1))

        val result = f.useCase("Drink water")

        assertTrue(result is CreateHabitResult.Success)
        val created = (result as CreateHabitResult.Success).habit
        assertEquals("Drink water", created.name)
        assertEquals(0, created.sortOrder)
    }

    @Test
    fun `free user hitting limit gets FREE_LIMIT`() = runBlocking {
        val f = Fixture(instant, ny)
        f.useCase("One")
        f.useCase("Two")
        f.useCase("Three")

        val result = f.useCase("Four")

        assertEquals(CreateHabitResult.Failure(CreateHabitError.FREE_LIMIT), result)
        assertEquals(3, f.habits.all().size)
        assertEquals("free_limit", f.analytics.eventsNamed("habit_create_failed").single().params["reason"])
    }

    @Test
    fun `rewarded bonus slot unlocks one extra habit for the same local day`() = runBlocking {
        val f = Fixture(instant, ny)
        f.useCase("One")
        f.useCase("Two")
        f.useCase("Three")
        assertEquals(CreateHabitResult.Failure(CreateHabitError.FREE_LIMIT), f.useCase("Four"))

        f.rewardSlots.grantBonusSlot(LocalDate.of(2026, 3, 10))

        assertTrue(f.useCase("Four") is CreateHabitResult.Success)
        assertEquals(4, f.habits.all().size)
        assertEquals(CreateHabitResult.Failure(CreateHabitError.FREE_LIMIT), f.useCase("Five"))
    }

    @Test
    fun `rewarded bonus slot expires on the next local day`() = runBlocking {
        val f = Fixture(instant, ny)
        f.useCase("One")
        f.useCase("Two")
        f.useCase("Three")
        f.rewardSlots.grantBonusSlot(LocalDate.of(2026, 3, 10))
        assertTrue(f.useCase("Four") is CreateHabitResult.Success)

        f.time.setLocalDate(LocalDate.of(2026, 3, 11), hour = 9)

        assertEquals(CreateHabitResult.Failure(CreateHabitError.FREE_LIMIT), f.useCase("Five"))
    }

    @Test
    fun `bonus slot does not unlock extra habits when paywall is disabled`() = runBlocking {
        val f = Fixture(instant, ny)
        f.flags.set(AppFlags(paywallEnabled = false, freeHabitLimit = 1))
        f.rewardSlots.grantBonusSlot(LocalDate.of(2026, 3, 10))

        assertTrue(f.useCase("One") is CreateHabitResult.Success)
        assertTrue(f.useCase("Two") is CreateHabitResult.Success)
        assertTrue(f.useCase("Three") is CreateHabitResult.Success)
    }

    @Test
    fun `premium user bypasses free limit`() = runBlocking {
        val f = Fixture(instant, ny)
        f.paywall.activateMock("annual", instant)
        f.useCase("One")
        f.useCase("Two")
        f.useCase("Three")

        val result = f.useCase("Four")

        assertTrue(result is CreateHabitResult.Success)
        assertEquals(4, f.habits.all().size)
    }

    @Test
    fun `paywall disabled treats user as premium and allows unlimited habits`() = runBlocking {
        val f = Fixture(instant, ny)
        f.flags.set(AppFlags(paywallEnabled = false, freeHabitLimit = 1))

        assertTrue(f.useCase("One") is CreateHabitResult.Success)
        assertTrue(f.useCase("Two") is CreateHabitResult.Success)
        assertTrue(f.useCase("Three") is CreateHabitResult.Success)
        assertEquals(3, f.habits.all().size)
    }

    @Test
    fun `free limit follows configured flag value`() = runBlocking {
        val f = Fixture(instant, ny)
        f.flags.set(AppFlags(freeHabitLimit = 1))
        assertTrue(f.useCase("One") is CreateHabitResult.Success)

        val result = f.useCase("Two")

        assertEquals(CreateHabitResult.Failure(CreateHabitError.FREE_LIMIT), result)
    }

    @Test
    fun `storage error returns STORAGE_ERROR and logs failure`() = runBlocking {
        val f = Fixture(instant, ny)
        f.habits.failInserts = true

        val result = f.useCase("Read")

        assertEquals(CreateHabitResult.Failure(CreateHabitError.STORAGE_ERROR), result)
        assertEquals("error", f.analytics.eventsNamed("habit_create_failed").single().params["reason"])
    }

    @Test
    fun `stores requested icon and color keys`() = runBlocking {
        val f = Fixture(instant, ny)

        val result = f.useCase("Practice guitar", iconKey = "heart", colorKey = "violet")

        assertTrue(result is CreateHabitResult.Success)
        val habit = (result as CreateHabitResult.Success).habit
        assertEquals("heart", habit.iconKey)
        assertEquals("violet", habit.colorKey)
        val stored = f.habits.all().single()
        assertEquals("heart", stored.iconKey)
        assertEquals("violet", stored.colorKey)
    }

    @Test
    fun `derives appearance from name when keys are missing or invalid`() = runBlocking {
        val f = Fixture(instant, ny)

        val defaulted = f.useCase("Drink water") as CreateHabitResult.Success
        assertEquals("water", defaulted.habit.iconKey)
        assertEquals("sky", defaulted.habit.colorKey)

        val fallback = f.useCase("Read 10 pages", iconKey = "nope", colorKey = "nope") as CreateHabitResult.Success
        assertEquals("book", fallback.habit.iconKey)
        assertEquals("amber", fallback.habit.colorKey)
    }
}
