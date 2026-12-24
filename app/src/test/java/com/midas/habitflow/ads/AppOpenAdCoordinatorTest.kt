package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.testing.FakeAdConsentGate
import com.midas.habitflow.testing.FakeAppOpenSource
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AppOpenAdCoordinatorTest {
    private val base = 1_700_000_000_000L

    @Before
    fun setUp() {
        FullScreenGate.clearForTest()
    }

    @After
    fun tearDown() {
        FullScreenGate.clearForTest()
    }

    private class FakeHost(
        var ready: Boolean = true,
        var outcome: AdShowOutcome = AdShowOutcome.Dismissed,
        var click: Boolean = true,
        var pay: Pair<Long, String>? = null,
    ) : AppOpenHost {
        var shown = 0

        override fun isReady(): Boolean = ready

        override suspend fun show(source: AppOpenAdSource, events: AdShowEvents): AdShowOutcome {
            shown++
            if (outcome !is AdShowOutcome.Dismissed) return outcome
            events.onImpression()
            if (click) events.onClicked()
            pay?.let { events.onPaid(it.first, it.second) }
            return outcome
        }
    }

    private class Harness(
        val coordinator: AppOpenAdCoordinator,
        val source: FakeAppOpenSource,
        val analytics: RecordingAnalyticsTracker,
        val preferences: FakeUserPreferencesRepository,
        val timeProvider: FakeTimeProvider,
        val flags: FakeFeatureFlagRepository,
    )

    private fun createHarness(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        onboarded: Boolean = true,
        lastInterstitialAt: Long? = null,
        lastAppOpenAt: Long? = null,
        online: Boolean = true,
        consentGate: FakeAdConsentGate = FakeAdConsentGate(),
        source: FakeAppOpenSource = FakeAppOpenSource(),
    ): Harness {
        val analytics = RecordingAnalyticsTracker()
        val preferences = FakeUserPreferencesRepository(
            initialOnboardingCompleted = onboarded,
            initialLastInterstitialShownAt = lastInterstitialAt,
            initialLastAppOpenShownAt = lastAppOpenAt,
        )
        val featureFlags = FakeFeatureFlagRepository(flags)
        val paywall = FakePaywallRepository(initialPremium = premium)
        val timeProvider = FakeTimeProvider(Instant.ofEpochMilli(base), ZoneId.of("UTC"))
        val adClock = object : AdClock {
            override fun nowMs(): Long = 0L
        }
        val networkStatus = object : NetworkStatus {
            override fun isOnline(): Boolean = online
        }
        val coordinator = AppOpenAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = consentGate,
            adGapGate = AdGapGate(preferences, timeProvider),
            source = source,
        )
        return Harness(coordinator, source, analytics, preferences, timeProvider, featureFlags)
    }

    private fun RecordingAnalyticsTracker.only(name: String): AnalyticsEvent {
        val matches = eventsNamed(name)
        assertEquals("expected exactly one $name event", 1, matches.size)
        return matches.first()
    }

    @Test
    fun `preload loads once and logs request and load`() = runTest {
        val h = createHarness()

        h.coordinator.loadIfNeeded()

        assertEquals(1, h.source.loadCalls)
        assertTrue(h.source.hasLoadedAd())
        assertEquals("admob", h.analytics.only("ad_requested").params["network"])
        val loaded = h.analytics.only("ad_loaded")
        assertEquals("app_open", loaded.params["ad_format"])
        assertEquals("app_open", loaded.params["placement"])
        assertEquals(0L, loaded.params["latency_ms"])

        h.coordinator.loadIfNeeded()
        assertEquals(1, h.source.loadCalls)
    }

    @Test
    fun `preload skipped when disabled premium offline or consent not allowed`() = runTest {
        createHarness(flags = AppFlags(adsEnabled = false)).also { it.coordinator.loadIfNeeded(); assertEquals(0, it.source.loadCalls) }
        createHarness(flags = AppFlags(appOpenEnabled = false)).also { it.coordinator.loadIfNeeded(); assertEquals(0, it.source.loadCalls) }
        createHarness(flags = AppFlags(paywallEnabled = false)).also { it.coordinator.loadIfNeeded(); assertEquals(0, it.source.loadCalls) }
        createHarness(premium = true).also { it.coordinator.loadIfNeeded(); assertEquals(0, it.source.loadCalls) }
        createHarness(online = false).also { it.coordinator.loadIfNeeded(); assertEquals(0, it.source.loadCalls) }
        createHarness(consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.DENIED)).also {
            it.coordinator.loadIfNeeded()
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.UPDATING)).also {
            it.coordinator.loadIfNeeded()
            assertEquals(0, it.source.loadCalls)
        }
    }

    @Test
    fun `preload failure and timeout log ad_failed and destroy`() = runTest {
        val failed = createHarness(source = FakeAppOpenSource(loadBehavior = { AdLoadResult.Failed("load", "3") }))
        failed.coordinator.loadIfNeeded()
        assertEquals("load", failed.analytics.only("ad_failed").params["stage"])
        assertEquals("3", failed.analytics.only("ad_failed").params["error_code"])
        assertEquals(1, failed.source.destroyed)
        assertFalse(failed.source.hasLoadedAd())

        val timeout = createHarness(source = FakeAppOpenSource(loadBehavior = {
            delay(10_000)
            AdLoadResult.Loaded
        }))
        timeout.coordinator.loadIfNeeded()
        assertEquals("timeout", timeout.analytics.only("ad_failed").params["stage"])
        assertEquals(1, timeout.source.destroyed)
        assertFalse(timeout.source.hasLoadedAd())
    }

    @Test
    fun `happy path shows ad logs funnel records gap and suppresses next resume after click`() = runTest {
        val h = createHarness()
        h.coordinator.loadIfNeeded()
        val host = FakeHost()

        val result = h.coordinator.handleForeground(host)

        assertEquals(AppOpenResult.Shown, result)
        assertEquals(1, host.shown)
        assertEquals("admob", h.analytics.only("ad_impression").params["network"])
        assertEquals("app_open", h.analytics.only("ad_impression").params["ad_format"])
        assertTrue(h.analytics.eventsNamed("ad_clicked").isNotEmpty())
        val dismissed = h.analytics.only("ad_dismissed")
        assertEquals("app_open", dismissed.params["placement"])
        assertEquals(base, h.preferences.lastAppOpenShownAt.first())
        assertEquals(1, h.source.destroyed)
        assertFalse(h.source.hasLoadedAd())
        assertFalse(FullScreenGate.isBusy())
        assertTrue(h.coordinator.consumeSkipNext())
        assertFalse(h.coordinator.consumeSkipNext())
    }

    @Test
    fun `paid and failed show events are logged`() = runTest {
        val paid = createHarness()
        paid.coordinator.loadIfNeeded()
        val paidHost = FakeHost(click = false, pay = 2_500L to "USD")
        assertEquals(AppOpenResult.Shown, paid.coordinator.handleForeground(paidHost))
        val adPaid = paid.analytics.only("ad_paid")
        assertEquals(2_500L, adPaid.params["value_micros"])
        assertEquals("USD", adPaid.params["currency"])
        assertFalse(paid.coordinator.consumeSkipNext())

        val failed = createHarness()
        failed.coordinator.loadIfNeeded()
        val failedHost = FakeHost(outcome = AdShowOutcome.Failed("show", "2"))
        val result = failed.coordinator.handleForeground(failedHost)
        assertEquals(AppOpenResult.Skipped("show_failed"), result)
        val adFailed = failed.analytics.only("ad_failed")
        assertEquals("show", adFailed.params["stage"])
        assertEquals("2", adFailed.params["error_code"])
        assertEquals(1, failed.source.destroyed)
        assertFalse(FullScreenGate.isBusy())
        assertFalse(failed.analytics.eventsNamed("ad_impression").isNotEmpty())
        assertNull(failed.preferences.lastAppOpenShownAt.first())
    }

    @Test
    fun `preloaded ad expires after ttl and is treated as not ready`() = runTest {
        val h = createHarness()
        h.coordinator.loadIfNeeded()
        assertTrue(h.source.hasLoadedAd())

        h.timeProvider.setTime(Instant.ofEpochMilli(base + AppOpenAdCoordinator.TTL_MS))

        val result = h.coordinator.handleForeground(FakeHost())

        assertEquals(AppOpenResult.NotReady, result)
        assertEquals("not_ready", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(1, h.source.destroyed)
        assertFalse(h.source.hasLoadedAd())
    }

    @Test
    fun `skips each ineligible condition with the matching reason`() = runTest {
        createHarness(premium = true).also {
            it.coordinator.loadIfNeeded()
            assertEquals(AppOpenResult.Skipped("premium"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(flags = AppFlags(paywallEnabled = false)).also {
            assertEquals(AppOpenResult.Skipped("premium"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(flags = AppFlags(adsEnabled = false)).also {
            assertEquals(AppOpenResult.Skipped("disabled"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(flags = AppFlags(appOpenEnabled = false)).also {
            assertEquals(AppOpenResult.Skipped("disabled"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(onboarded = false).also {
            assertEquals(AppOpenResult.Skipped("onboarding"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness().also {
            it.coordinator.loadIfNeeded()
            val host = FakeHost()
            val result = it.coordinator.handleForeground(host, skipReason = AppOpenAdCoordinator.REASON_AFTER_AD_CLICK)
            assertEquals(AppOpenResult.Skipped("after_ad_click"), result)
            assertEquals(0, host.shown)
            assertEquals("after_ad_click", it.analytics.only("ad_skipped").params["reason"])
            assertTrue(it.source.hasLoadedAd())
        }
        createHarness().also {
            it.coordinator.loadIfNeeded()
            val host = FakeHost()
            it.coordinator.skipNextResume(AppOpenAdCoordinator.REASON_AFTER_REWARDED)
            val result = it.coordinator.handleForeground(host, it.coordinator.consumeSkipNextReason())
            assertEquals(AppOpenResult.Skipped("after_rewarded"), result)
            assertEquals(0, host.shown)
            assertEquals("after_rewarded", it.analytics.only("ad_skipped").params["reason"])
            assertTrue(it.source.hasLoadedAd())
        }
        createHarness(online = false).also {
            assertEquals(AppOpenResult.Skipped("offline"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.DENIED)).also {
            assertEquals(AppOpenResult.Skipped("consent"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(lastAppOpenAt = base - 3_000L).also {
            assertEquals(AppOpenResult.Skipped("gap"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness(lastInterstitialAt = base - 6_000L).also {
            assertEquals(AppOpenResult.Skipped("gap"), it.coordinator.handleForeground(FakeHost()))
        }
        createHarness().also {
            it.coordinator.loadIfNeeded()
            assertEquals(AppOpenResult.Skipped("not_resumed"), it.coordinator.handleForeground(FakeHost(ready = false)))
        }
    }

    @Test
    fun `returns not ready without logging gap when no ad was preloaded`() = runTest {
        val h = createHarness()

        val result = h.coordinator.handleForeground(FakeHost())

        assertEquals(AppOpenResult.NotReady, result)
        assertEquals("not_ready", h.analytics.only("ad_skipped").params["reason"])
        assertTrue(h.analytics.eventsNamed("ad_impression").isEmpty())
    }

    @Test
    fun `skips when another full screen ad owns the gate`() = runTest {
        val h = createHarness()
        h.coordinator.loadIfNeeded()
        val other = Any()
        assertTrue(FullScreenGate.acquire(other))

        val host = FakeHost()
        val result = h.coordinator.handleForeground(host)

        assertEquals(AppOpenResult.Skipped("busy"), result)
        assertEquals(0, host.shown)
        assertEquals(0, h.source.destroyed)
        assertTrue(h.source.hasLoadedAd())
    }
}
