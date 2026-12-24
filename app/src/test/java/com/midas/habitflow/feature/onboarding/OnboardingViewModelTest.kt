package com.midas.habitflow.feature.onboarding

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.usecase.CreateHabitUseCase
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakeHabitRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeRewardSlotRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.MainDispatcherRule
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = FakeHabitRepository()
    private val preferences = FakeUserPreferencesRepository(initialOnboardingCompleted = false)
    private val analytics = RecordingAnalyticsTracker()
    private val paywall = FakePaywallRepository()
    private val timeProvider = FakeTimeProvider(Instant.parse("2026-12-23T15:00:00Z"), ZoneId.of("UTC"))

    private fun createViewModel(flags: AppFlags = AppFlags.defaults): OnboardingViewModel =
        OnboardingViewModel(
            createHabitUseCase = CreateHabitUseCase(
                habits,
                FakeFeatureFlagRepository(flags),
                paywall,
                timeProvider,
                analytics,
                FakeRewardSlotRepository(),
            ),
            userPreferencesRepository = preferences,
            featureFlagRepository = FakeFeatureFlagRepository(flags),
            timeProvider = timeProvider,
            analyticsTracker = analytics,
        )

    @Test
    fun `init logs onboarding started and first step with max habits from flags`() = runTest {
        val vm = createViewModel(AppFlags(freeHabitLimit = 2))

        assertEquals(2, vm.state.value.maxHabits)
        assertEquals(listOf("onboarding_started", "onboarding_step_viewed"), analytics.events.map { it.name })
        assertEquals("goal", analytics.eventsNamed("onboarding_step_viewed").single().params["step"])
    }

    @Test
    fun `goal selection and quick picks respect free habit limit`() = runTest {
        val vm = createViewModel(AppFlags(freeHabitLimit = 2))

        vm.selectGoal("focus")
        assertEquals("focus", vm.state.value.goal)
        assertEquals("focus", analytics.eventsNamed("onboarding_goal_selected").single().params["goal"])

        assertEquals(listOf("Drink water"), vm.state.value.selected.map { it.name })
        vm.toggleQuickPick("Stretch")
        assertEquals(listOf("Drink water", "Stretch"), vm.state.value.selected.map { it.name })

        vm.toggleQuickPick("Journal")
        assertEquals(2, vm.state.value.selected.size)
        assertEquals("You can pick up to 2 habits for now.", vm.state.value.message)

        vm.toggleQuickPick("Stretch")
        assertEquals(listOf("Drink water"), vm.state.value.selected.map { it.name })
        assertNull(vm.state.value.message)
    }

    @Test
    fun `add custom validates blank length duplicates and limit`() = runTest {
        val vm = createViewModel(AppFlags(freeHabitLimit = 2))

        vm.addCustom("   ")
        assertEquals("Type a habit name first.", vm.state.value.message)

        vm.addCustom("x".repeat(41))
        assertEquals("Keep it under 40 characters.", vm.state.value.message)

        vm.addCustom(" drink WATER ")
        assertEquals("Already on your list.", vm.state.value.message)

        vm.addCustom("Meditate")
        assertEquals(listOf("Drink water", "Meditate"), vm.state.value.selected.map { it.name })
        assertNull(vm.state.value.message)

        vm.addCustom("Journal")
        assertEquals("You can pick up to 2 habits for now.", vm.state.value.message)
    }

    @Test
    fun `next and back walk steps and track viewed events`() = runTest {
        val vm = createViewModel()

        vm.back()
        assertEquals(0, vm.state.value.step)
        vm.next()
        assertEquals(1, vm.state.value.step)
        vm.next()
        assertEquals(OnboardingViewModel.LAST_STEP, vm.state.value.step)
        vm.next()
        assertEquals(OnboardingViewModel.LAST_STEP, vm.state.value.step)
        vm.back()
        assertEquals(1, vm.state.value.step)

        val steps = analytics.eventsNamed("onboarding_step_viewed").map { it.params["step"] }
        assertEquals(listOf("goal", "habits", "ready"), steps)
    }

    @Test
    fun `skip completes onboarding and logs skipped step`() = runTest {
        val vm = createViewModel()
        vm.next()

        vm.skip()

        assertTrue(preferences.onboardingCompleted.first())
        assertFalse(vm.state.value.submitting)
        assertEquals("habits", analytics.eventsNamed("onboarding_skipped").single().params["step"])
        assertTrue(habits.all().isEmpty())
    }

    @Test
    fun `finish creates selected habits and logs completion`() = runTest {
        val vm = createViewModel()
        vm.selectGoal("health")
        vm.addCustom("Meditate")
        vm.next()
        vm.next()

        vm.finish()

        assertTrue(preferences.onboardingCompleted.first())
        assertEquals(setOf("Drink water", "Meditate"), habits.all().map { it.name }.toSet())
        val completed = analytics.eventsNamed("onboarding_completed").single()
        assertEquals(2, completed.params["habit_count"])
        assertEquals("Drink water", completed.params["selected_templates"])
        assertEquals("control", completed.params["experiment_variant"])
        assertEquals(setOf("onboarding_started", "onboarding_completed"), habits.all().let { _ ->
            analytics.events.map { it.name }.filter { it == "onboarding_started" || it == "onboarding_completed" }.toSet()
        })
    }

    @Test
    fun `restartIfFinished resets wizard after completion`() = runTest {
        val vm = createViewModel()
        vm.selectGoal("health")
        vm.next()
        vm.next()
        vm.finish()
        assertEquals(2, vm.state.value.step)

        vm.restartIfFinished()

        assertEquals(0, vm.state.value.step)
        assertNull(vm.state.value.goal)
        assertEquals(listOf("Drink water"), vm.state.value.selected.map { it.name })
        assertEquals(2, analytics.eventsNamed("onboarding_started").size)
    }
}
