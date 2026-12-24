package com.midas.habitflow.feature.home

import com.midas.habitflow.ads.AdClock
import com.midas.habitflow.ads.AdGapGate
import com.midas.habitflow.ads.AppOpenAdCoordinator
import com.midas.habitflow.ads.NetworkStatus
import com.midas.habitflow.ads.RewardedAdCoordinator
import com.midas.habitflow.ads.RewardedAdOutcome
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.usecase.ArchiveHabitUseCase
import com.midas.habitflow.domain.usecase.CreateHabitError
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.domain.usecase.DeleteHabitUseCase
import com.midas.habitflow.domain.usecase.EvaluateSoftPromptUseCase
import com.midas.habitflow.domain.usecase.ObserveTodayHabitsUseCase
import com.midas.habitflow.domain.usecase.ReconcileClockUseCase
import com.midas.habitflow.domain.usecase.ToggleCheckInUseCase
import com.midas.habitflow.testing.FakeAdConsentGate
import com.midas.habitflow.testing.FakeAppOpenSource
import com.midas.habitflow.testing.FakeBridgeRepository
import com.midas.habitflow.testing.FakeCheckInRepository
import com.midas.habitflow.testing.FakeClockStateRepository
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeReminderScheduler
import com.midas.habitflow.testing.FakeRewardSlotRepository
import com.midas.habitflow.testing.FakeRewardedSource
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.MainDispatcherRule
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habitRepository = FakeHabitRepository()
    private val checkInRepository = FakeCheckInRepository()
    private val bridgeRepository = FakeBridgeRepository()
    private val clockStateRepository = FakeClockStateRepository()
    private val preferences = FakeUserPreferencesRepository(initialOnboardingCompleted = true)
    private val analytics = RecordingAnalyticsTracker()
    private val reminderScheduler = FakeReminderScheduler()
    private val paywall = FakePaywallRepository()
    private val rewardSlots = FakeRewardSlotRepository()
    private var flags = FakeFeatureFlagRepository(AppFlags.defaults)
    private val timeProvider = FakeTimeProvider(
        initialInstant = Instant.parse("2026-12-23T15:00:00Z"),
        initialZone = ZoneId.of("UTC"),
    )

    private fun createViewModel(): HomeViewModel {
        val reconcile = ReconcileClockUseCase(clockStateRepository, bridgeRepository, timeProvider, analytics)
        val adClock = object : AdClock {
            override fun nowMs(): Long = 0L
        }
        val networkStatus = object : NetworkStatus {
            override fun isOnline(): Boolean = true
        }
        val appOpenCoordinator = AppOpenAdCoordinator(
            featureFlagRepository = flags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = FakeAdConsentGate(),
            adGapGate = AdGapGate(preferences, timeProvider),
            source = FakeAppOpenSource(),
        )
        val rewardedCoordinator = RewardedAdCoordinator(
            featureFlagRepository = flags,
            paywallRepository = paywall,
            analyticsTracker = analytics,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = FakeAdConsentGate(),
            appOpenAdCoordinator = appOpenCoordinator,
            source = FakeRewardedSource(),
        )
        return HomeViewModel(
            observeTodayHabitsUseCase = ObserveTodayHabitsUseCase(
                habitRepository,
                checkInRepository,
                bridgeRepository,
                timeProvider,
            ),
            createHabitUseCase = CreateHabitUseCase(
                habitRepository,
                flags,
                paywall,
                timeProvider,
                analytics,
                rewardSlots,
            ),
            toggleCheckInUseCase = ToggleCheckInUseCase(
                checkInRepository,
                bridgeRepository,
                reconcile,
                timeProvider,
                analytics,
            ),
            archiveHabitUseCase = ArchiveHabitUseCase(habitRepository, timeProvider, analytics, reminderScheduler),
            deleteHabitUseCase = DeleteHabitUseCase(habitRepository, analytics, reminderScheduler),
            evaluateSoftPromptUseCase = EvaluateSoftPromptUseCase(
                flags,
                paywall,
                preferences,
                checkInRepository,
                analytics,
            ),
            paywallRepository = paywall,
            featureFlagRepository = flags,
            timeProvider = timeProvider,
            rewardedAdCoordinator = rewardedCoordinator,
            rewardSlotRepository = rewardSlots,
            analyticsTracker = analytics,
        )
    }

    private fun seedHabit(name: String, id: Long = 0L): Habit = habitRepository.seed(
        Habit(
            id = id,
            name = name,
            createdAt = 1_700_000_000_000L,
            createdLocalDate = LocalDate.of(2026, 12, 1),
        )
    )

    private suspend fun HomeViewModel.awaitState(predicate: (HomeUiState) -> Boolean): HomeUiState =
        uiState.first(predicate)

    @Test
    fun `initial state loads content with today from time provider`() = runTest {
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }

        val state = vm.awaitState { !it.loading }
        assertFalse(state.loading)
        assertEquals(LocalDate.of(2026, 12, 23), state.today)
        assertTrue(state.habits.isEmpty())
        assertFalse(state.premium)
        assertTrue(state.paywallEnabled)
        job.cancel()
    }

    @Test
    fun `create habit adds it to home and closes dialog`() = runTest {
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }

        vm.openCreateDialog()
        assertTrue(vm.awaitState { it.createOpen }.createOpen)

        vm.createHabit("Read 10 pages", "custom", true)
        val state = vm.awaitState { !it.createOpen && it.habits.size == 1 }
        assertEquals("Read 10 pages", state.habits.single().habit.name)
        assertNull(state.createError)
        job.cancel()
    }

    @Test
    fun `duplicate name sets create error`() = runTest {
        seedHabit("Read 10 pages")
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 1 }

        vm.openCreateDialog()
        vm.createHabit("  read 10 PAGES  ", "custom", true)

        val state = vm.awaitState { it.createError != null }
        assertEquals(CreateHabitError.DUPLICATE, state.createError)
        assertTrue(state.createOpen)
        job.cancel()
    }

    @Test
    fun `free limit opens paywall with habit_limit placement when rewarded is disabled`() = runTest {
        flags = FakeFeatureFlagRepository(AppFlags(rewardedEnabled = false))
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.openCreateDialog()
        vm.createHabit("Stretch", "custom", true)

        val state = vm.awaitState { it.paywallPlacement != null }
        assertEquals("habit_limit", state.paywallPlacement)
        assertFalse(state.createOpen)
        assertFalse(state.limitDialogVisible)
        vm.consumePaywallPlacement()
        assertNull(vm.uiState.value.paywallPlacement)
        job.cancel()
    }

    @Test
    fun `free limit opens rewarded limit dialog when rewarded ad is enabled`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.openCreateDialog()
        vm.createHabit("Stretch", "custom", true)

        val state = vm.awaitState { it.limitDialogVisible }
        assertEquals(3, state.freeHabitLimit)
        assertFalse(state.createOpen)
        assertNull(state.paywallPlacement)
        assertNull(state.limitMessage)
        job.cancel()
    }

    @Test
    fun `watching rewarded ad grants bonus slot and creates pending habit`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.createHabit("Stretch", "custom", true)
        vm.awaitState { it.limitDialogVisible }

        vm.confirmWatchRewardedWith { RewardedAdOutcome.Rewarded }

        val state = vm.awaitState { !it.limitDialogVisible && it.habits.size == 4 }
        assertEquals("Bonus slot unlocked — Stretch added!", state.message)
        assertTrue(state.habits.any { it.habit.name == "Stretch" })
        assertEquals(1, rewardSlots.bonusSlotsFor(LocalDate.of(2026, 12, 23)))
        val granted = analytics.eventsNamed("reward_granted").single()
        assertEquals("extra_habit_slot", granted.params["placement"])
        assertEquals("custom", granted.params["source"])
        assertEquals(1, granted.params["bonus_slots"])
        assertEquals(true, granted.params["granted"])
        job.cancel()
    }

    @Test
    fun `dismissed rewarded ad keeps dialog with a hint message`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.createHabit("Stretch", "custom", true)
        vm.awaitState { it.limitDialogVisible }

        vm.confirmWatchRewardedWith { RewardedAdOutcome.Dismissed }

        val state = vm.awaitState { !it.rewardLoading && it.limitMessage != null }
        assertEquals("Watch the full video to unlock today's bonus slot.", state.limitMessage)
        assertTrue(state.limitDialogVisible)
        assertEquals(3, state.habits.size)
        assertEquals(0, rewardSlots.bonusSlotsFor(LocalDate.of(2026, 12, 23)))
        job.cancel()
    }

    @Test
    fun `unavailable rewarded ad shows fallback message without granting slot`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.createHabit("Stretch", "custom", true)
        vm.awaitState { it.limitDialogVisible }

        vm.confirmWatchRewardedWith { RewardedAdOutcome.Unavailable("timeout") }

        val state = vm.awaitState { !it.rewardLoading && it.limitMessage != null }
        assertEquals("No video available right now. Try again or go Pro.", state.limitMessage)
        assertEquals(3, state.habits.size)
        assertEquals(0, rewardSlots.bonusSlotsFor(LocalDate.of(2026, 12, 23)))
        job.cancel()
    }

    @Test
    fun `go pro from limit dialog opens paywall and closes dialog`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.createHabit("Stretch", "custom", true)
        vm.awaitState { it.limitDialogVisible }

        vm.openPaywallFromLimit()

        val state = vm.awaitState { it.paywallPlacement != null }
        assertEquals("habit_limit", state.paywallPlacement)
        assertFalse(state.limitDialogVisible)
        job.cancel()
    }

    @Test
    fun `already used daily bonus slot goes straight to paywall`() = runTest {
        rewardSlots.grantBonusSlot(LocalDate.of(2026, 12, 23))
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        seedHabit("Meditate", 4)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 4 }

        vm.createHabit("Stretch", "custom", true)

        val state = vm.awaitState { it.paywallPlacement != null }
        assertEquals("habit_limit", state.paywallPlacement)
        assertFalse(state.limitDialogVisible)
        job.cancel()
    }

    @Test
    fun `dismissing limit dialog closes it without creating habit`() = runTest {
        seedHabit("Drink water", 1)
        seedHabit("Walk for 5 minutes", 2)
        seedHabit("Read 10 pages", 3)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 3 }

        vm.createHabit("Stretch", "custom", true)
        vm.awaitState { it.limitDialogVisible }

        vm.dismissLimitDialog()

        val state = vm.awaitState { !it.limitDialogVisible }
        assertEquals(3, state.habits.size)
        assertNull(state.message)
        job.cancel()
    }

    @Test
    fun `paywall disabled allows creating beyond free limit and exposes flag`() = runTest {
        flags = FakeFeatureFlagRepository(AppFlags(paywallEnabled = false, freeHabitLimit = 1))
        seedHabit("Drink water", 1)
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 1 }

        vm.createHabit("Read 10 pages", "custom", true)

        val state = vm.awaitState { it.habits.size == 2 }
        assertFalse(state.paywallEnabled)
        assertNull(state.paywallPlacement)
        job.cancel()
    }

    @Test
    fun `toggle check-in updates progress and second toggle undoes`() = runTest {
        val habit = seedHabit("Drink water")
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 1 }

        vm.toggle(habit.id)
        var state = vm.awaitState { it.habits.singleOrNull()?.streak?.checkedToday == true }
        assertEquals(1, state.habits.single().streak.current)

        vm.toggle(habit.id)
        state = vm.awaitState { it.habits.singleOrNull()?.streak?.checkedToday == false }
        assertEquals(0, state.habits.single().streak.current)
        job.cancel()
    }

    @Test
    fun `toggle failure shows friendly message`() = runTest {
        val habit = seedHabit("Drink water")
        checkInRepository.failOnRead = true
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 1 }

        vm.toggle(habit.id)

        val state = vm.awaitState { it.message != null }
        assertEquals("Couldn't save your check-in. Try again.", state.message)
        vm.clearMessage()
        assertNull(vm.uiState.value.message)
        job.cancel()
    }

    @Test
    fun `soft prompt opens paywall once threshold is reached`() = runTest {
        flags = FakeFeatureFlagRepository(AppFlags(paywallSoftPromptAfterCheckins = 1))
        val habit = seedHabit("Drink water")
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 1 }

        vm.toggle(habit.id)

        val state = vm.awaitState { it.paywallPlacement != null }
        assertEquals("soft_prompt", state.paywallPlacement)
        assertTrue(preferences.paywallSoftPromptShown.first())
        job.cancel()
    }

    @Test
    fun `archive and delete update habits with feedback messages`() = runTest {
        val first = seedHabit("Drink water")
        val second = seedHabit("Read 10 pages")
        val vm = createViewModel()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        vm.awaitState { !it.loading && it.habits.size == 2 }

        vm.archive(first.id)
        var state = vm.awaitState { it.habits.size == 1 && it.message != null }
        assertEquals("Habit archived", state.message)
        assertEquals(second.id, state.habits.single().habit.id)
        vm.clearMessage()

        vm.delete(second.id)
        state = vm.awaitState { it.habits.isEmpty() && it.message != null }
        assertEquals("Habit deleted", state.message)
        job.cancel()
    }
}
