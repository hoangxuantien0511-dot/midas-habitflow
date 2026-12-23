package com.midas.habitflow.feature.paywall

import androidx.lifecycle.SavedStateHandle
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.usecase.PurchaseMockUseCase
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.MainDispatcherRule
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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
class PaywallViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private class Fixture(
        val viewModel: PaywallViewModel,
        val paywall: FakePaywallRepository,
        val analytics: RecordingAnalyticsTracker,
        val flags: FakeFeatureFlagRepository,
    )

    private fun TestScope.createFixture(
        placement: String = "home_header",
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
    ): Fixture {
        val paywall = FakePaywallRepository(initialPremium = premium)
        val analytics = RecordingAnalyticsTracker()
        val flagRepository = FakeFeatureFlagRepository(flags)
        val timeProvider = FakeTimeProvider(Instant.parse("2026-12-23T15:00:00Z"), ZoneId.of("UTC"))
        val viewModel = PaywallViewModel(
            savedStateHandle = SavedStateHandle(mapOf("placement" to placement)),
            featureFlagRepository = flagRepository,
            paywallRepository = paywall,
            purchaseMockUseCase = PurchaseMockUseCase(paywall, timeProvider, analytics),
            analyticsTracker = analytics,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        runCurrent()
        return Fixture(viewModel, paywall, analytics, flagRepository)
    }

    @Test
    fun `init logs paywall viewed and experiment exposure with placement`() = runTest(dispatcher) {
        val f = createFixture(placement = "settings")

        val viewed = f.analytics.eventsNamed("paywall_viewed").single()
        assertEquals("settings", viewed.params["placement"])
        assertEquals("control", viewed.params["experiment_variant"])
        val exposure = f.analytics.eventsNamed("experiment_exposure").single()
        assertEquals("paywall_plans", exposure.params["experiment"])
        assertEquals("control", exposure.params["variant"])
        assertEquals("settings", exposure.params["placement"])

        advanceUntilIdle()
        assertEquals("settings", f.viewModel.uiState.value.placement)
        assertEquals("annual", f.viewModel.uiState.value.selectedPlan)
        assertEquals("$29.99/year", f.viewModel.uiState.value.annualPrice)
        assertEquals("$4.99/week", f.viewModel.uiState.value.weeklyPrice)
    }

    @Test
    fun `weekly first experiment selects weekly plan by default`() = runTest(dispatcher) {
        val f = createFixture(flags = AppFlags(paywallExperimentVariant = "weekly_first"))
        advanceUntilIdle()

        assertEquals("weekly", f.viewModel.uiState.value.selectedPlan)
        assertEquals("weekly_first", f.viewModel.uiState.value.experimentVariant)
        val viewed = f.analytics.eventsNamed("paywall_viewed").single()
        assertEquals("weekly_first", viewed.params["experiment_variant"])
    }

    @Test
    fun `select plan logs event and purchase completes with weekly plan`() = runTest(dispatcher) {
        val f = createFixture()
        advanceUntilIdle()

        f.viewModel.selectPlan("weekly")
        runCurrent()
        assertEquals("weekly", f.viewModel.uiState.value.selectedPlan)
        val selected = f.analytics.eventsNamed("paywall_plan_selected").single()
        assertEquals("weekly", selected.params["plan_id"])
        assertEquals("control", selected.params["experiment_variant"])

        f.viewModel.purchase()
        runCurrent()
        assertTrue(f.viewModel.uiState.value.processing)
        assertEquals("weekly", f.analytics.eventsNamed("purchase_mock_started").single().params["plan_id"])
        assertFalse(f.paywall.premiumState.value)

        advanceTimeBy(349)
        runCurrent()
        assertTrue(f.viewModel.uiState.value.processing)
        assertFalse(f.paywall.premiumState.value)

        advanceTimeBy(2)
        advanceUntilIdle()
        val state = f.viewModel.uiState.value
        assertFalse(state.processing)
        assertTrue(state.finished)
        assertTrue(f.paywall.premiumState.value)
        assertEquals("weekly", f.paywall.planState.value)
        val completed = f.analytics.eventsNamed("purchase_mock_completed").single()
        assertEquals("weekly", completed.params["plan_id"])
        assertEquals("$4.99/week", completed.params["price"])
        assertEquals("home_header", completed.params["placement"])
        assertEquals("control", completed.params["experiment_variant"])
    }

    @Test
    fun `dismiss during processing cancels purchase and logs cancelled`() = runTest(dispatcher) {
        val f = createFixture()
        advanceUntilIdle()

        f.viewModel.purchase()
        runCurrent()
        assertTrue(f.viewModel.uiState.value.processing)

        f.viewModel.dismiss("back")
        runCurrent()
        assertFalse(f.viewModel.uiState.value.processing)
        assertTrue(f.viewModel.uiState.value.finished)
        val cancelled = f.analytics.eventsNamed("purchase_mock_cancelled").single()
        assertEquals("annual", cancelled.params["plan_id"])
        assertEquals("home_header", cancelled.params["placement"])
        val dismissed = f.analytics.eventsNamed("paywall_dismissed").single()
        assertEquals("back", dismissed.params["dismiss_method"])

        advanceUntilIdle()
        assertFalse(f.paywall.premiumState.value)
        assertTrue(f.analytics.eventsNamed("purchase_mock_completed").isEmpty())
    }

    @Test
    fun `purchase is ignored when already premium and restore explains state`() = runTest(dispatcher) {
        val f = createFixture(premium = true)
        advanceUntilIdle()

        f.viewModel.purchase()
        runCurrent()
        advanceUntilIdle()
        assertFalse(f.viewModel.uiState.value.processing)
        assertTrue(f.analytics.eventsNamed("purchase_mock_started").isEmpty())

        f.viewModel.restore()
        runCurrent()
        assertTrue(f.viewModel.uiState.value.message!!.contains("already active"))
        f.viewModel.dismiss("not_now")
        assertEquals("not_now", f.analytics.eventsNamed("paywall_dismissed").single().params["dismiss_method"])
        assertNull(f.analytics.eventsNamed("purchase_mock_cancelled").firstOrNull())
    }
}
