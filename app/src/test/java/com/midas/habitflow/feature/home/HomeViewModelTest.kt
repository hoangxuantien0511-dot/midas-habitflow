package com.midas.habitflow.feature.home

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
import com.midas.habitflow.testing.FakeBridgeRepository
import com.midas.habitflow.testing.FakeCheckInRepository
import com.midas.habitflow.testing.FakeClockStateRepository
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakePaywallRepository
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
    private val paywall = FakePaywallRepository()
    private var flags = FakeFeatureFlagRepository(AppFlags.defaults)
    private val timeProvider = FakeTimeProvider(
        initialInstant = Instant.parse("2026-12-23T15:00:00Z"),
        initialZone = ZoneId.of("UTC"),
    )

    private fun createViewModel(): HomeViewModel {
        val reconcile = ReconcileClockUseCase(clockStateRepository, bridgeRepository, timeProvider, analytics)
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
            ),
            toggleCheckInUseCase = ToggleCheckInUseCase(
                checkInRepository,
                bridgeRepository,
                reconcile,
                timeProvider,
                analytics,
            ),
            archiveHabitUseCase = ArchiveHabitUseCase(habitRepository, timeProvider, analytics),
            deleteHabitUseCase = DeleteHabitUseCase(habitRepository, analytics),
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
    fun `free limit opens paywall with habit_limit placement`() = runTest {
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
        vm.consumePaywallPlacement()
        assertNull(vm.uiState.value.paywallPlacement)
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
