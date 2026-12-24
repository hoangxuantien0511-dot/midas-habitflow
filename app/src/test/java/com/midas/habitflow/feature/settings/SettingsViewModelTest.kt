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
            DebugOverrideState(adsEnabled = false, nativeHomeEnabled = false),
        )
        val f = fixture(
            flags = AppFlags(nativeHomeEnabled = true),
            consentGate = consentGate,
            debugOverrides = debugOverrides,
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }
        val state = f.viewModel.uiState.first { it.planId != null }

        assertEquals(AdConsentStatus.DENIED, state.consentStatus)
        assertTrue(state.privacyOptionsRequired)
        assertFalse(state.nativeHomeEnabled)
        assertEquals("test", state.adUnitSource)
        assertTrue(state.debugOverrides.isActive)

        f.viewModel.setAdsOverride(true)
        f.viewModel.clearAdOverrides()
        val cleared = f.viewModel.uiState.first { !it.debugOverrides.isActive }
        assertTrue(cleared.adsEnabled)
        assertTrue(cleared.nativeHomeEnabled)

        f.viewModel.setNativeHomeOverride(false)
        val toggled = f.viewModel.uiState.first { !it.nativeHomeEnabled }
        assertFalse(toggled.nativeHomeEnabled)
        job.cancel()
    }

    @Test
    fun `ad unit source reports rc when any unit id is configured`() = runTest {
        val native = fixture(flags = AppFlags(admobNativeUnitIds = "ca-app-pub-1/2"))
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { native.viewModel.uiState.collect { } }
        assertEquals("rc", native.viewModel.uiState.first { it.planId != null }.adUnitSource)
        job.cancel()

        val appOpen = fixture(flags = AppFlags(admobAppOpenUnitId = "ca-app-pub-1/3"))
        val job2 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { appOpen.viewModel.uiState.collect { } }
        assertEquals("rc", appOpen.viewModel.uiState.first { it.planId != null }.adUnitSource)
        job2.cancel()

        val rewarded = fixture(flags = AppFlags(admobRewardedUnitId = "ca-app-pub-1/4"))
        val job3 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { rewarded.viewModel.uiState.collect { } }
        assertEquals("rc", rewarded.viewModel.uiState.first { it.planId != null }.adUnitSource)
        job3.cancel()
    }

    @Test
    fun `state exposes per placement flags gaps and overrides`() = runTest {
        val f = fixture(
            flags = AppFlags(
                interstitialOpenEnabled = false,
                interstitialInAppEnabled = true,
                appOpenEnabled = false,
                rewardedEnabled = true,
                interAdGapSec = 45,
                openAdGapSec = 12,
                openAdInterAdGapSec = 9,
            ),
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { f.viewModel.uiState.collect { } }
        val state = f.viewModel.uiState.first { it.planId != null }

        assertFalse(state.interstitialOpenEnabled)
        assertTrue(state.interstitialInAppEnabled)
        assertFalse(state.appOpenEnabled)
        assertTrue(state.rewardedEnabled)
        assertEquals(45L, state.interAdGapSec)
        assertEquals(12L, state.openAdGapSec)
        assertEquals(9L, state.openAdInterAdGapSec)

        f.viewModel.setInterstitialOpenOverride(true)
        f.viewModel.setInterstitialInAppOverride(false)
        f.viewModel.setAppOpenOverride(true)
        f.viewModel.setRewardedOverride(false)
        val toggled = f.viewModel.uiState.first {
            it.interstitialOpenEnabled &&
                !it.interstitialInAppEnabled &&
                it.appOpenEnabled &&
                !it.rewardedEnabled
        }
        assertTrue(toggled.debugOverrides.interstitialOpenEnabled == true)
        assertTrue(toggled.debugOverrides.interstitialInAppEnabled == false)
        assertTrue(toggled.debugOverrides.appOpenEnabled == true)
        assertTrue(toggled.debugOverrides.rewardedEnabled == false)

        f.viewModel.clearAdOverrides()
        val cleared = f.viewModel.uiState.first { !it.debugOverrides.isActive }
        assertFalse(cleared.interstitialOpenEnabled)
        assertTrue(cleared.interstitialInAppEnabled)
        assertFalse(cleared.appOpenEnabled)
        assertTrue(cleared.rewardedEnabled)
        job.cancel()
    }
}
