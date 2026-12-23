package com.midas.habitflow.feature.settings

import com.midas.habitflow.BuildConfig
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.data.prefs.DebugOverrideState
import com.midas.habitflow.data.firebase.DebugOverriddenFeatureFlagRepository
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.usecase.ResetDemoUseCase
import com.midas.habitflow.testing.FakeAdConsentGate
import com.midas.habitflow.testing.FakeDebugAdOverrides
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.MainDispatcherRule
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class Fixture(
        val viewModel: SettingsViewModel,
        val paywall: FakePaywallRepository,
        val flags: FakeFeatureFlagRepository,
        val preferences: FakeUserPreferencesRepository,
        val analytics: RecordingAnalyticsTracker,
        val consentGate: FakeAdConsentGate,
        val debugOverrides: FakeDebugAdOverrides,
    )

    private fun fixture(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = true,
        planId: String? = "annual",
        onboarded: Boolean = true,
        consentGate: FakeAdConsentGate = FakeAdConsentGate(),
        debugOverrides: FakeDebugAdOverrides = FakeDebugAdOverrides(),
    ): Fixture {
        val paywall = FakePaywallRepository(initialPremium = premium, initialPlanId = planId)
        val flagRepository = FakeFeatureFlagRepository(flags)
        val preferences = FakeUserPreferencesRepository(initialOnboardingCompleted = onboarded)
        val analytics = RecordingAnalyticsTracker()
        val viewModel = SettingsViewModel(
            paywallRepository = paywall,
            featureFlagRepository = DebugOverriddenFeatureFlagRepository(flagRepository, debugOverrides),
            userPreferencesRepository = preferences,
            resetDemoUseCase = ResetDemoUseCase(paywall, analytics),
            consentGate = consentGate,
            debugAdOverrides = debugOverrides,
        )
        return Fixture(viewModel, paywall, flagRepository, preferences, analytics, consentGate, debugOverrides)
    }

    @Test
    fun `state reflects premium plan and flags`() = runTest {
        val f = fixture(
            flags = AppFlags(
                adsEnabled = false,
                paywallEnabled = true,
                freeHabitLimit = 5,
                adNetworkPriority = "admob,unity",
                paywallExperimentVariant = "weekly_first",
                paywallDefaultPlan = "weekly",
                paywallAnnualPrice = "$19.99/year",
                paywallWeeklyPrice = "$3.99/week",
            ),
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }

        val state = f.viewModel.uiState.first { it.planId != null }
        assertTrue(state.premium)
        assertEquals("annual", state.planId)
        assertFalse(state.adsEnabled)
        assertTrue(state.paywallEnabled)
        assertEquals(5L, state.freeHabitLimit)
        assertEquals("admob,unity", state.adNetworkPriority)
        assertEquals("weekly_first", state.paywallExperimentVariant)
        assertEquals("weekly", state.paywallDefaultPlan)
        assertEquals("$19.99/year", state.annualPrice)
        assertEquals("$3.99/week", state.weeklyPrice)
        assertEquals(BuildConfig.VERSION_NAME, state.versionName)
        assertEquals(BuildConfig.DEBUG, state.debugBuild)
        assertEquals(BuildConfig.FIREBASE_ENABLED, state.firebaseEnabled)
        job.cancel()
    }

    @Test
    fun `reset demo returns to free plan with message and analytics`() = runTest {
        val f = fixture()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }
        f.viewModel.uiState.first { it.premium }

        f.viewModel.resetDemo()

        val state = f.viewModel.uiState.first { !it.premium && it.message != null }
        assertNull(state.planId)
        assertEquals("Demo reset. You're back on the Free plan.", state.message)
        assertEquals(listOf("demo_reset"), f.analytics.events.map { it.name })
        f.viewModel.clearMessage()
        assertNull(f.viewModel.uiState.value.message)
        job.cancel()
    }

    @Test
    fun `reset onboarding clears completed preference`() = runTest {
        val f = fixture(onboarded = true)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }

        f.viewModel.resetOnboarding()

        assertFalse(f.preferences.onboardingCompleted.first())
        assertTrue(f.viewModel.uiState.value.message == null)
        job.cancel()
    }

    @Test
    fun `refresh flags reports local defaults when firebase is not configured`() = runTest {
        val f = fixture()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }

        f.viewModel.refreshFlags()

        val message = f.viewModel.uiState.first { it.message != null }.message
        if (BuildConfig.FIREBASE_ENABLED) {
            assertEquals("Remote config refreshed from Firebase.", message)
        } else {
            assertEquals(
                "Config refreshed. Using local defaults (Firebase not configured in this build).",
                message,
            )
        }
        job.cancel()
    }

    @Test
    fun `state exposes ad toggles consent and debug overrides`() = runTest {
        val consentGate = FakeAdConsentGate(
            initialStatus = AdConsentStatus.DENIED,
            initialPrivacyRequired = true,
        )
        val debugOverrides = FakeDebugAdOverrides(
            DebugOverrideState(adsEnabled = false, bannerHomeEnabled = false),
        )
        val f = fixture(
            flags = AppFlags(
                bannerHomeEnabled = true,
                bannerInsightsEnabled = false,
                nativeInsightsEnabled = false,
            ),
            consentGate = consentGate,
            debugOverrides = debugOverrides,
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }
        val state = f.viewModel.uiState.first { it.planId != null }

        assertEquals(AdConsentStatus.DENIED, state.consentStatus)
        assertTrue(state.privacyOptionsRequired)
        assertFalse(state.bannerHomeEnabled)
        assertFalse(state.bannerInsightsEnabled)
        assertFalse(state.nativeInsightsEnabled)
        assertEquals("test", state.adUnitSource)
        assertTrue(state.debugOverrides.isActive)

        f.viewModel.setAdsOverride(true)
        f.viewModel.clearAdOverrides()
        val cleared = f.viewModel.uiState.first { !it.debugOverrides.isActive }
        assertTrue(cleared.adsEnabled)

        f.viewModel.clearAdOverrides()
        f.viewModel.setBannerInsightsOverride(true)
        val toggled = f.viewModel.uiState.first { it.bannerInsightsEnabled }
        assertTrue(toggled.bannerInsightsEnabled)
        job.cancel()
    }

    @Test
    fun `ad unit source reports rc when any unit id is configured`() = runTest {
        val f = fixture(flags = AppFlags(admobBannerUnitIds = "ca-app-pub-1/2"))
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }

        val state = f.viewModel.uiState.first { it.planId != null }
        assertEquals("rc", state.adUnitSource)
        job.cancel()
    }
}
