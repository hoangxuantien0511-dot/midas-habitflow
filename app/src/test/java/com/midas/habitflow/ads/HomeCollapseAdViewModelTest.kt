package com.midas.habitflow.ads

import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.PrecisionType
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.testing.FakeAdConsentGate
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.MainDispatcherRule
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.lang.reflect.Proxy

@OptIn(ExperimentalCoroutinesApi::class)
class HomeCollapseAdViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private class FakeNativeSource(
        var behavior: suspend (String, NativeAdEvents) -> Result<NativeAd> = { _, _ -> Result.success(fakeAd()) },
    ) : NativeAdSource {
        val calls = mutableListOf<String>()
        var lastEvents: NativeAdEvents? = null

        override suspend fun load(unitId: String, events: NativeAdEvents): Result<NativeAd> {
            calls += unitId
            lastEvents = events
            return behavior(unitId, events)
        }
    }

    private class Harness(
        val viewModel: HomeCollapseAdViewModel,
        val analytics: RecordingAnalyticsTracker,
        val flags: FakeFeatureFlagRepository,
        val paywall: FakePaywallRepository,
        val consent: FakeAdConsentGate,
        val source: FakeNativeSource,
        val clock: FakeAdClock,
    )

    private fun TestScope.createHarness(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        consentStatus: AdConsentStatus = AdConsentStatus.ALLOWED,
        online: Boolean = true,
        source: FakeNativeSource = FakeNativeSource(),
    ): Harness {
        val analytics = RecordingAnalyticsTracker()
        val flagRepo = FakeFeatureFlagRepository(flags)
        val paywallRepo = FakePaywallRepository(initialPremium = premium)
        val consent = FakeAdConsentGate(initialStatus = consentStatus)
        val clock = FakeAdClock()
        val viewModel = HomeCollapseAdViewModel(
            featureFlagRepository = flagRepo,
            paywallRepository = paywallRepo,
            consentGate = consent,
            networkStatus = object : NetworkStatus {
                override fun isOnline(): Boolean = online
            },
            analyticsTracker = analytics,
            adClock = clock,
            nativeAdSource = source,
        )
        return Harness(viewModel, analytics, flagRepo, paywallRepo, consent, source, clock)
    }

    @Test
    fun `loads large ad when home becomes visible and logs lifecycle events`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()
        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)

        h.viewModel.onHomeVisible()

        assertTrue(h.viewModel.state.value is HomeCollapseAdState.Large)
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), h.source.calls)

        val requested = h.analytics.eventsNamed("ad_requested").single()
        assertEquals("native", requested.params["ad_format"])
        assertEquals("home_collapse", requested.params["placement"])
        assertEquals("admob", requested.params["network"])
        assertEquals(0, requested.params["unit_index"])
        assertEquals("test", requested.params["unit_source"])

        val loaded = h.analytics.eventsNamed("ad_loaded").single()
        assertEquals("native", loaded.params["ad_format"])
        assertTrue(loaded.params.containsKey("latency_ms"))

        val events = h.source.lastEvents!!
        events.onImpression()
        events.onClicked()
        events.onPaid(AdValue(PrecisionType.ESTIMATED, 1_500L, "USD"))

        assertEquals(1, h.analytics.eventsNamed("ad_impression").size)
        assertEquals(1, h.analytics.eventsNamed("ad_clicked").size)
        val paid = h.analytics.eventsNamed("ad_paid").single()
        assertEquals(1_500L, paid.params["value_micros"])
        assertEquals("USD", paid.params["currency"])
    }

    @Test
    fun `collapse moves the same ad into the small strip without reloading`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()
        h.viewModel.onHomeVisible()
        val largeAd = (h.viewModel.state.value as HomeCollapseAdState.Large).ad

        h.viewModel.collapse()

        val small = h.viewModel.state.value as HomeCollapseAdState.Small
        assertSame(largeAd, small.ad)
        assertEquals(1, h.source.calls.size)
        assertEquals(1, h.analytics.eventsNamed("ad_requested").size)
        assertEquals(1, h.analytics.eventsNamed("ad_loaded").size)

        h.viewModel.collapse()
        val afterSecondCollapse = h.viewModel.state.value as HomeCollapseAdState.Small
        assertSame(largeAd, afterSecondCollapse.ad)
        assertEquals(1, h.source.calls.size)
    }

    @Test
    fun `staying visible across tab switches keeps the same ad without reloading`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()
        h.viewModel.onHomeVisible()
        val firstAd = (h.viewModel.state.value as HomeCollapseAdState.Large).ad
        h.viewModel.collapse()

        h.viewModel.onHomeVisible()

        val small = h.viewModel.state.value as HomeCollapseAdState.Small
        assertSame(firstAd, small.ad)
        assertEquals(1, h.source.calls.size)
    }

    @Test
    fun `leaving home destroys the ad and returning loads a fresh one`() = runTest(dispatcherRule.testDispatcher) {
        var destroyed = false
        val source = FakeNativeSource { _, _ -> Result.success(fakeAd { destroyed = true }) }
        val h = createHarness(source = source)
        h.viewModel.onHomeVisible()
        val firstAd = (h.viewModel.state.value as HomeCollapseAdState.Large).ad

        h.viewModel.onHomeHidden()
        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(destroyed)

        h.viewModel.onHomeVisible()
        val second = h.viewModel.state.value as HomeCollapseAdState.Large
        assertEquals(2, source.calls.size)
        assertTrue(second.ad !== firstAd)
    }

    @Test
    fun `waterfall tries the next native unit after a failure`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { unitId, _ ->
            if (unitId == "n1") Result.failure(AdAttemptFailure("load", "3")) else Result.success(fakeAd())
        }
        val h = createHarness(flags = AppFlags(admobNativeUnitIds = "n1,n2"), source = source)

        h.viewModel.onHomeVisible()

        assertTrue(h.viewModel.state.value is HomeCollapseAdState.Large)
        assertEquals(listOf("n1", "n2"), source.calls)
        val loaded = h.analytics.eventsNamed("ad_loaded").single()
        assertEquals(1, loaded.params["unit_index"])
        assertEquals("rc", loaded.params["unit_source"])
    }

    @Test
    fun `fails without retry hides the slot and logs ad_failed`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ -> Result.failure(AdAttemptFailure("load", "3")) }
        val h = createHarness(source = source)

        h.viewModel.onHomeVisible()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertEquals(1, source.calls.size)
        val failed = h.analytics.eventsNamed("ad_failed").single()
        assertEquals("load", failed.params["stage"])
        assertEquals("3", failed.params["error_code"])
        assertEquals("native", failed.params["ad_format"])
        assertEquals("home_collapse", failed.params["placement"])
    }

    @Test
    fun `times out slow native load and hides the slot`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ ->
            delay(60_000L)
            Result.success(fakeAd())
        }
        val h = createHarness(source = source)

        h.viewModel.onHomeVisible()
        h.viewModel.onHomeVisible()
        assertEquals(HomeCollapseAdState.Loading, h.viewModel.state.value)
        assertEquals(1, source.calls.size)

        advanceTimeBy(AppFlags.defaults.adLoadTimeoutMs + 1L)
        runCurrent()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        val failed = h.analytics.eventsNamed("ad_failed").single()
        assertEquals("timeout", failed.params["stage"])
        assertEquals("timeout", failed.params["error_code"])
    }

    @Test
    fun `hides and logs skip when native home flag is disabled`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(flags = AppFlags(nativeHomeEnabled = false))

        h.viewModel.onHomeVisible()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        val skip = h.analytics.eventsNamed("ad_skipped").single()
        assertEquals("native", skip.params["ad_format"])
        assertEquals("home_collapse", skip.params["placement"])
        assertEquals("disabled", skip.params["reason"])
    }

    @Test
    fun `does not log skip while consent is pending and loads once allowed`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(consentStatus = AdConsentStatus.NOT_STARTED)

        h.viewModel.onHomeVisible()
        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_skipped").isEmpty())

        h.consent.statusState.value = AdConsentStatus.ALLOWED

        assertTrue(h.viewModel.state.value is HomeCollapseAdState.Large)
        assertEquals(1, h.source.calls.size)
    }

    @Test
    fun `hides for premium users`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(premium = true)

        h.viewModel.onHomeVisible()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertEquals("premium", h.analytics.eventsNamed("ad_skipped").single().params["reason"])
    }

    @Test
    fun `going premium mid-session destroys the shown ad and hides the slot`() = runTest(dispatcherRule.testDispatcher) {
        var destroyed = false
        val source = FakeNativeSource { _, _ -> Result.success(fakeAd { destroyed = true }) }
        val h = createHarness(source = source)
        h.viewModel.onHomeVisible()
        assertTrue(h.viewModel.state.value is HomeCollapseAdState.Large)

        h.paywall.premiumState.value = true
        runCurrent()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(destroyed)
        assertEquals("premium", h.analytics.eventsNamed("ad_skipped").single().params["reason"])
    }

    @Test
    fun `hides when offline`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(online = false)

        h.viewModel.onHomeVisible()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertEquals("offline", h.analytics.eventsNamed("ad_skipped").single().params["reason"])
    }

    @Test
    fun `reloads on the configured gap and keeps the loading skeleton at least the minimum duration`() =
        runTest(dispatcherRule.testDispatcher) {
            var firstDestroyed = false
            var call = 0
            val source = FakeNativeSource { _, _ ->
                call++
                if (call == 1) Result.success(fakeAd { firstDestroyed = true }) else Result.success(fakeAd())
            }
            val h = createHarness(flags = AppFlags(nativeHomeReloadGapSec = 15), source = source)

            h.viewModel.onHomeVisible()
            val firstAd = (h.viewModel.state.value as HomeCollapseAdState.Large).ad
            assertFalse(firstDestroyed)

            advanceTimeBy(15_000L)
            runCurrent()

            assertEquals(HomeCollapseAdState.Loading, h.viewModel.state.value)
            assertTrue(firstDestroyed)
            assertEquals(2, source.calls.size)

            advanceTimeBy(HomeCollapseAdViewModel.MIN_RELOAD_SHIMMER_MS - 1L)
            runCurrent()
            assertEquals(HomeCollapseAdState.Loading, h.viewModel.state.value)

            advanceTimeBy(2L)
            runCurrent()
            val reloaded = h.viewModel.state.value as HomeCollapseAdState.Large
            assertTrue(reloaded.ad !== firstAd)
            assertEquals(2, h.analytics.eventsNamed("ad_requested").size)
            assertEquals(2, h.analytics.eventsNamed("ad_loaded").size)

            // Stop the next timer so the test scheduler can go idle.
            h.viewModel.onHomeHidden()
        }

    @Test
    fun `does not reload on a timer when the reload gap is zero`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()

        h.viewModel.onHomeVisible()
        advanceTimeBy(60_000L)
        runCurrent()

        assertTrue(h.viewModel.state.value is HomeCollapseAdState.Large)
        assertEquals(1, h.source.calls.size)
    }

    @Test
    fun `dispose cancels in-flight load without logging failure`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ ->
            delay(60_000L)
            Result.success(fakeAd())
        }
        val h = createHarness(source = source)

        h.viewModel.onHomeVisible()
        assertEquals(HomeCollapseAdState.Loading, h.viewModel.state.value)

        h.viewModel.onHomeHidden()
        advanceUntilIdle()

        assertEquals(HomeCollapseAdState.Hidden, h.viewModel.state.value)
        assertTrue(h.analytics.eventsNamed("ad_failed").isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_loaded").isEmpty())
    }

    private class FakeAdClock(var now: Long = 1_000_000L) : AdClock {
        override fun nowMs(): Long = now
    }

    private companion object {
        fun fakeAd(onDestroy: () -> Unit = {}): NativeAd = Proxy.newProxyInstance(
            NativeAd::class.java.classLoader,
            arrayOf(NativeAd::class.java),
        ) { _, method, _ ->
            when {
                method.name == "destroy" -> {
                    onDestroy()
                    null
                }
                method.returnType == Boolean::class.javaPrimitiveType -> false
                method.returnType == Int::class.javaPrimitiveType -> 0
                method.returnType == Long::class.javaPrimitiveType -> 0L
                method.returnType == Double::class.javaPrimitiveType -> 0.0
                method.returnType == Float::class.javaPrimitiveType -> 0f
                else -> null
            }
        } as NativeAd
    }
}
