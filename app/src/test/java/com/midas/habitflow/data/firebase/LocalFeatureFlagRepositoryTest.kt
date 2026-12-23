package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFeatureFlagRepositoryTest {

    @Test
    fun `defaults match documented remote config catalog`() {
        val flags = AppFlags.defaults
        assertTrue(flags.adsEnabled)
        assertTrue(flags.interstitialOpenEnabled)
        assertEquals(false, flags.interstitialOnFirstLaunch)
        assertEquals(0L, flags.interstitialOpenMinIntervalSec)
        assertEquals(2L, flags.interstitialPreloadBufferSize)
        assertEquals("admob", flags.adNetworkPriority)
        assertEquals("", flags.admobInterstitialUnitId)
        assertEquals("", flags.unityGameId)
        assertEquals("", flags.unityInterstitialPlacementId)
        assertTrue(flags.paywallEnabled)
        assertEquals(3L, flags.freeHabitLimit)
        assertEquals(false, flags.paywallShowOnboardingOffer)
        assertEquals(0L, flags.paywallSoftPromptAfterCheckins)
        assertEquals("control", flags.paywallExperimentVariant)
        assertEquals("annual", flags.paywallDefaultPlan)
        assertEquals("$29.99/year", flags.paywallAnnualPrice)
        assertEquals("$4.99/week", flags.paywallWeeklyPrice)
        assertEquals("goal,habits,ready", flags.onboardingStepsEnabled)
    }

    @Test
    fun `local repository exposes defaults and supports debug override`() = runBlocking {
        val repo = LocalFeatureFlagRepository()
        repo.initialize()
        assertEquals(AppFlags.defaults, repo.flags.first())
        assertTrue(repo.refresh().isSuccess)

        val updated = AppFlags(adsEnabled = false, freeHabitLimit = 1, adNetworkPriority = "admob,unity")
        repo.override(updated)

        assertEquals(updated, repo.flags.first())
    }

    @Test
    fun `logcat analytics format includes event name and params without PII`() {
        val formatted = LogcatAnalyticsTracker.format(
            AnalyticsEvent(
                name = "habit_checked_in",
                params = mapOf("habit_id" to 7L, "local_date" to "2026-03-10"),
            )
        )
        assertEquals(
            "ANALYTICS_EVENT name=habit_checked_in params={habit_id=7, local_date=2026-03-10}",
            formatted,
        )
        assertEquals("ANALYTICS_EVENT name=demo_reset params={}", LogcatAnalyticsTracker.format(AnalyticsEvent("demo_reset")))
    }
}
