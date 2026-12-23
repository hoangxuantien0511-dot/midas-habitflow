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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.lang.reflect.Proxy

@OptIn(ExperimentalCoroutinesApi::class)
class NativeInsightsViewModelTest {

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
        val viewModel: NativeInsightsViewModel,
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
        val viewModel = NativeInsightsViewModel(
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
    fun `loads native ad on resume and logs lifecycle events`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()
        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertFalse(h.viewModel.decided.value)

        h.viewModel.onResume()

        assertTrue(h.viewModel.decided.value)
        assertTrue(h.viewModel.state.value is NativeInsightsState.Ready)
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), h.source.calls)

        val requested = h.analytics.eventsNamed("ad_requested").single()
        assertEquals("native", requested.params["ad_format"])
        assertEquals("insights_native", requested.params["placement"])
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
    fun `waterfall tries the next native unit after a failure`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { unitId, _ ->
            if (unitId == "n1") Result.failure(AdAttemptFailure("load", "3")) else Result.success(fakeAd())
        }
        val h = createHarness(flags = AppFlags(admobNativeUnitIds = "n1,n2"), source = source)

        h.viewModel.onResume()

        assertTrue(h.viewModel.state.value is NativeInsightsState.Ready)
        assertEquals(listOf("n1", "n2"), source.calls)
        val loaded = h.analytics.eventsNamed("ad_loaded").single()
        assertEquals(1, loaded.params["unit_index"])
        assertEquals("rc", loaded.params["unit_source"])
    }

    @Test
    fun `fails without retry and logs ad_failed when source fails`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ -> Result.failure(AdAttemptFailure("load", "3")) }
        val h = createHarness(source = source)

        h.viewModel.onResume()

        assertEquals(NativeInsightsState.Failed, h.viewModel.state.value)
        assertEquals(1, source.calls.size)
        val failed = h.analytics.eventsNamed("ad_failed").single()
        assertEquals("load", failed.params["stage"])
        assertEquals("3", failed.params["error_code"])
        assertEquals("native", failed.params["ad_format"])
        assertEquals("insights_native", failed.params["placement"])
    }

    @Test
    fun `times out slow native load and marks failed`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ ->
            delay(60_000L)
            Result.success(fakeAd())
        }
        val h = createHarness(source = source)

        h.viewModel.onResume()
        assertEquals(NativeInsightsState.Loading, h.viewModel.state.value)

        advanceTimeBy(AppFlags.defaults.bannerFailTimeoutMs + 1L)
        runCurrent()

        assertEquals(NativeInsightsState.Failed, h.viewModel.state.value)
        val failed = h.analytics.eventsNamed("ad_failed").single()
        assertEquals("timeout", failed.params["stage"])
        assertEquals("timeout", failed.params["error_code"])
    }

    @Test
    fun `hides native and logs skip when flag disabled`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(flags = AppFlags(nativeInsightsEnabled = false))

        h.viewModel.onResume()

        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertTrue(h.viewModel.decided.value)
        assertTrue(h.source.calls.isEmpty())
        val skip = h.analytics.eventsNamed("ad_skipped").single()
        assertEquals("native", skip.params["ad_format"])
        assertEquals("insights_native", skip.params["placement"])
        assertEquals("disabled", skip.params["reason"])
    }

    @Test
    fun `does not log skip while consent is pending and loads once allowed`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(consentStatus = AdConsentStatus.NOT_STARTED)

        h.viewModel.onResume()
        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_skipped").isEmpty())

        h.consent.statusState.value = AdConsentStatus.ALLOWED

        assertTrue(h.viewModel.state.value is NativeInsightsState.Ready)
        assertEquals(1, h.source.calls.size)
    }

    @Test
    fun `hides native for premium users`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(premium = true)

        h.viewModel.onResume()

        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertEquals("premium", h.analytics.eventsNamed("ad_skipped").single().params["reason"])
    }

    @Test
    fun `hides native when offline`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness(online = false)

        h.viewModel.onResume()

        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertTrue(h.source.calls.isEmpty())
        assertEquals("offline", h.analytics.eventsNamed("ad_skipped").single().params["reason"])
    }

    @Test
    fun `keeps loaded ad across pause and reloads after ttl`() = runTest(dispatcherRule.testDispatcher) {
        val h = createHarness()
        h.viewModel.onResume()
        assertTrue(h.viewModel.state.value is NativeInsightsState.Ready)
        val firstAd = (h.viewModel.state.value as NativeInsightsState.Ready).ad

        h.viewModel.onPause()
        val afterPause = h.viewModel.state.value
        assertTrue(afterPause is NativeInsightsState.Ready)
        assertTrue((afterPause as NativeInsightsState.Ready).ad === firstAd)

        h.clock.now += 1000L
        h.viewModel.onResume()
        assertEquals(1, h.source.calls.size)
        val afterFastResume = h.viewModel.state.value
        assertTrue(afterFastResume is NativeInsightsState.Ready)
        assertTrue((afterFastResume as NativeInsightsState.Ready).ad === firstAd)

        h.viewModel.onPause()
        h.clock.now += NativeInsightsViewModel.TTL_MS
        h.viewModel.onResume()
        assertEquals(2, h.source.calls.size)
        val reloaded = h.viewModel.state.value
        assertTrue(reloaded is NativeInsightsState.Ready)
        assertTrue((reloaded as NativeInsightsState.Ready).ad !== firstAd)
    }

    @Test
    fun `dispose cancels in-flight load without logging failure`() = runTest(dispatcherRule.testDispatcher) {
        val source = FakeNativeSource { _, _ ->
            delay(60_000L)
            Result.success(fakeAd())
        }
        val h = createHarness(source = source)

        h.viewModel.onResume()
        assertEquals(NativeInsightsState.Loading, h.viewModel.state.value)

        h.viewModel.onScreenDisposed()
        advanceUntilIdle()

        assertEquals(NativeInsightsState.Idle, h.viewModel.state.value)
        assertFalse(h.viewModel.decided.value)
        assertTrue(h.analytics.eventsNamed("ad_failed").isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_loaded").isEmpty())
    }

    private class FakeAdClock(var now: Long = 1_000_000L) : AdClock {
        override fun nowMs(): Long = now
    }

    private companion object {
        fun fakeAd(): NativeAd = Proxy.newProxyInstance(
            NativeAd::class.java.classLoader,
            arrayOf(NativeAd::class.java),
        ) { _, method, _ ->
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                Double::class.javaPrimitiveType -> 0.0
                Float::class.javaPrimitiveType -> 0f
                else -> null
            }
        } as NativeAd
    }
}
