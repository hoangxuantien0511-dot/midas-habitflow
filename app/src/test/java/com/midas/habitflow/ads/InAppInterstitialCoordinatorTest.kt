package com.midas.habitflow.ads

import android.app.Activity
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
class InAppInterstitialCoordinatorTest {
    private val base = 1_700_000_000_000L

    @Before
    fun setUp() {
        FullScreenGate.clearForTest()
    }

    @After
    fun tearDown() {
        FullScreenGate.clearForTest()
    }

    private class FakeSource(
        override val networkId: String,
        private val configured: Boolean = true,
        private val loadBehavior: suspend () -> AdLoadResult = { AdLoadResult.Loaded },
        private val showBehavior: suspend (AdShowEvents) -> AdShowOutcome = { events ->
            events.onImpression()
            events.onClicked()
            AdShowOutcome.Dismissed
        },
    ) : InterstitialAdSource {
        var loadCalls = 0
        var showCalls = 0
        var destroyed = 0

        override fun isConfigured(flags: AppFlags): Boolean = configured

        override suspend fun load(flags: AppFlags): AdLoadResult {
            loadCalls++
            return loadBehavior()
        }

        override suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome {
            showCalls++
            return showBehavior(events)
        }

        override fun destroy() {
            destroyed++
        }
    }

    private class FakeHost(
        var ready: Boolean = true,
        var outcome: AdShowOutcome = AdShowOutcome.Dismissed,
        var click: Boolean = true,
        var pay: Pair<Long, String>? = null,
    ) : AdHost {
        var shown = 0

        override fun isReady(): Boolean = ready

        override suspend fun show(
            source: InterstitialAdSource,
            flags: AppFlags,
            events: AdShowEvents,
        ): AdShowOutcome {
            shown++
            events.onImpression()
            if (click) events.onClicked()
            pay?.let { events.onPaid(it.first, it.second) }
            return outcome
        }
    }

    private class MutableNetwork(var online: Boolean = true) : NetworkStatus {
        override fun isOnline(): Boolean = online
    }

    private class Harness(
        val coordinator: InAppInterstitialCoordinator,
        val analytics: RecordingAnalyticsTracker,
        val preferences: FakeUserPreferencesRepository,
        val appOpen: AppOpenAdCoordinator,
        val network: MutableNetwork,
    )

    private fun createHarness(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        lastInterstitialAt: Long? = null,
        lastAppOpenAt: Long? = null,
        online: Boolean = true,
        consentGate: FakeAdConsentGate = FakeAdConsentGate(),
        sources: List<InterstitialAdSource> = listOf(FakeSource("admob")),
    ): Harness {
        val analytics = RecordingAnalyticsTracker()
        val preferences = FakeUserPreferencesRepository(
            initialOnboardingCompleted = true,
            initialLastInterstitialShownAt = lastInterstitialAt,
            initialLastAppOpenShownAt = lastAppOpenAt,
        )
        val featureFlags = FakeFeatureFlagRepository(flags)
        val paywall = FakePaywallRepository(initialPremium = premium)
        val timeProvider = FakeTimeProvider(Instant.ofEpochMilli(base), ZoneId.of("UTC"))
        val adClock = object : AdClock {
            override fun nowMs(): Long = 0L
        }
        val network = MutableNetwork(online)
        val adGapGate = AdGapGate(preferences, timeProvider)
        val appOpen = AppOpenAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = network,
            consentGate = consentGate,
            adGapGate = adGapGate,
            source = FakeAppOpenSource(),
        )
        val coordinator = InAppInterstitialCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            analyticsTracker = analytics,
            adNetworkRouter = AdNetworkRouter(sources),
            adClock = adClock,
            networkStatus = network,
            consentGate = consentGate,
            adGapGate = adGapGate,
            appOpenAdCoordinator = appOpen,
        )
        return Harness(coordinator, analytics, preferences, appOpen, network)
    }

    private fun RecordingAnalyticsTracker.only(name: String): AnalyticsEvent {
        val matches = eventsNamed(name)
        assertEquals("expected exactly one $name event", 1, matches.size)
        return matches.first()
    }

    @Test
    fun `preload selects first network and logs load`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))

        h.coordinator.preloadIfNeeded()

        assertEquals(1, source.loadCalls)
        val selected = h.analytics.only("network_selected")
        assertEquals("admob", selected.params["network"])
        assertEquals("admob", selected.params["priority_list"])
        assertEquals(0, selected.params["fallback_attempt"])
        assertEquals("admob", h.analytics.only("ad_requested").params["network"])
        val loaded = h.analytics.only("ad_loaded")
        assertEquals("interstitial", loaded.params["ad_format"])
        assertEquals("in_app", loaded.params["placement"])

        h.coordinator.preloadIfNeeded()
        assertEquals(1, source.loadCalls)
    }

    @Test
    fun `preload falls back to second network when first fails`() = runTest {
        val admob = FakeSource("admob", loadBehavior = { AdLoadResult.Failed("load", "3") })
        val unity = FakeSource("unity")
        val h = createHarness(
            flags = AppFlags(adNetworkPriority = "admob,unity"),
            sources = listOf(admob, unity),
        )

        h.coordinator.preloadIfNeeded()

        val selected = h.analytics.eventsNamed("network_selected")
        assertEquals(2, selected.size)
        assertEquals("admob", selected[0].params["network"])
        assertEquals(0, selected[0].params["fallback_attempt"])
        assertEquals("unity", selected[1].params["network"])
        assertEquals(1, selected[1].params["fallback_attempt"])
        assertEquals("admob,unity", selected[1].params["priority_list"])
        val failed = h.analytics.only("ad_failed")
        assertEquals("admob", failed.params["network"])
        assertEquals("load", failed.params["stage"])
        assertEquals(1, admob.destroyed)
        assertEquals(0, unity.destroyed)
    }

    @Test
    fun `preload skipped when premium disabled offline or consent not allowed`() = runTest {
        createHarness(premium = true).also { it.coordinator.preloadIfNeeded(); assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty()) }
        createHarness(flags = AppFlags(adsEnabled = false)).also { it.coordinator.preloadIfNeeded(); assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty()) }
        createHarness(flags = AppFlags(interstitialInAppEnabled = false)).also { it.coordinator.preloadIfNeeded(); assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty()) }
        createHarness(flags = AppFlags(paywallEnabled = false)).also { it.coordinator.preloadIfNeeded(); assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty()) }
        createHarness(online = false).also { it.coordinator.preloadIfNeeded(); assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty()) }
        createHarness(consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.DENIED)).also {
            it.coordinator.preloadIfNeeded()
            assertTrue(it.analytics.eventsNamed("ad_requested").isEmpty())
        }
    }

    @Test
    fun `returns not ready when no ad was preloaded`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))
        val host = FakeHost()

        val result = h.coordinator.runShow(host)

        assertEquals(InAppInterstitialResult.NotReady, result)
        assertEquals("not_ready", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, host.shown)
        assertEquals(0, source.loadCalls)
    }

    @Test
    fun `happy path shows preloaded ad logs funnel records gap and suppresses app open`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))
        h.coordinator.preloadIfNeeded()
        val host = FakeHost()

        val result = h.coordinator.runShow(host)

        assertEquals(InAppInterstitialResult.Shown, result)
        assertEquals(1, host.shown)
        assertEquals("admob", h.analytics.only("ad_impression").params["network"])
        assertEquals("in_app", h.analytics.only("ad_impression").params["placement"])
        assertTrue(h.analytics.eventsNamed("ad_clicked").isNotEmpty())
        val dismissed = h.analytics.only("ad_dismissed")
        assertEquals("interstitial", dismissed.params["ad_format"])
        assertEquals("in_app", dismissed.params["placement"])
        assertEquals(base, h.preferences.lastInterstitialShownAt.first())
        assertEquals(1, source.destroyed)
        assertFalse(FullScreenGate.isBusy())
        assertTrue(h.appOpen.consumeSkipNext())

        // The preloaded ad was consumed; a second show must wait for a new preload.
        assertEquals(InAppInterstitialResult.NotReady, h.coordinator.runShow(FakeHost()))
    }

    @Test
    fun `paid and failed show events are logged`() = runTest {
        val paid = createHarness()
        paid.coordinator.preloadIfNeeded()
        assertEquals(InAppInterstitialResult.Shown, paid.coordinator.runShow(FakeHost(click = false, pay = 3_000L to "USD")))
        val adPaid = paid.analytics.only("ad_paid")
        assertEquals(3_000L, adPaid.params["value_micros"])
        assertEquals("USD", adPaid.params["currency"])

        val failedSource = FakeSource("admob")
        val failed = createHarness(sources = listOf(failedSource))
        failed.coordinator.preloadIfNeeded()
        val result = failed.coordinator.runShow(FakeHost(outcome = AdShowOutcome.Failed("show", "2")))
        assertEquals(InAppInterstitialResult.Skipped("show_failed"), result)
        val adFailed = failed.analytics.only("ad_failed")
        assertEquals("show", adFailed.params["stage"])
        assertEquals("2", adFailed.params["error_code"])
        assertEquals(1, failedSource.destroyed)
        assertFalse(FullScreenGate.isBusy())
        assertNull(failed.preferences.lastInterstitialShownAt.first())
    }

    @Test
    fun `skips keep the preloaded ad when conditions are not met`() = runTest {
        val gapSource = FakeSource("admob")
        val gap = createHarness(lastInterstitialAt = base - 10_000L, sources = listOf(gapSource))
        gap.coordinator.preloadIfNeeded()
        assertEquals(InAppInterstitialResult.Skipped("gap"), gap.coordinator.runShow(FakeHost()))
        assertEquals("gap", gap.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, gapSource.destroyed)

        val openGapSource = FakeSource("admob")
        val openGap = createHarness(lastAppOpenAt = base - 6_000L, sources = listOf(openGapSource))
        openGap.coordinator.preloadIfNeeded()
        assertEquals(InAppInterstitialResult.Skipped("gap"), openGap.coordinator.runShow(FakeHost()))

        val premiumSource = FakeSource("admob")
        val premium = createHarness(premium = true, sources = listOf(premiumSource))
        assertEquals(InAppInterstitialResult.Skipped("premium"), premium.coordinator.runShow(FakeHost()))

        val disabledSource = FakeSource("admob")
        val disabled = createHarness(flags = AppFlags(adsEnabled = false), sources = listOf(disabledSource))
        assertEquals(InAppInterstitialResult.Skipped("disabled"), disabled.coordinator.runShow(FakeHost()))

        val inAppOffSource = FakeSource("admob")
        val inAppOff = createHarness(flags = AppFlags(interstitialInAppEnabled = false), sources = listOf(inAppOffSource))
        inAppOff.coordinator.preloadIfNeeded()
        assertEquals(InAppInterstitialResult.Skipped("disabled"), inAppOff.coordinator.runShow(FakeHost()))
        assertEquals(0, inAppOffSource.destroyed)

        val consentSource = FakeSource("admob")
        val consentGate = FakeAdConsentGate()
        val consent = createHarness(consentGate = consentGate, sources = listOf(consentSource))
        consent.coordinator.preloadIfNeeded()
        consentGate.statusState.value = AdConsentStatus.DENIED
        assertEquals(InAppInterstitialResult.Skipped("consent"), consent.coordinator.runShow(FakeHost()))
        assertEquals(0, consentSource.destroyed)

        val notResumedSource = FakeSource("admob")
        val notResumed = createHarness(sources = listOf(notResumedSource))
        notResumed.coordinator.preloadIfNeeded()
        assertEquals(InAppInterstitialResult.Skipped("not_resumed"), notResumed.coordinator.runShow(FakeHost(ready = false)))
        assertEquals(0, notResumedSource.destroyed)
    }

    @Test
    fun `offline skip keeps ad for a later show once back online`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))
        h.coordinator.preloadIfNeeded()
        h.network.online = false

        assertEquals(InAppInterstitialResult.Skipped("offline"), h.coordinator.runShow(FakeHost()))
        assertEquals(0, source.destroyed)
        assertEquals(0, source.showCalls)

        h.network.online = true
        val host = FakeHost()
        assertEquals(InAppInterstitialResult.Shown, h.coordinator.runShow(host))
        assertEquals(1, host.shown)
        assertEquals(1, source.destroyed)
    }

    @Test
    fun `skips when another full screen ad owns the gate`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))
        h.coordinator.preloadIfNeeded()
        val other = Any()
        assertTrue(FullScreenGate.acquire(other))

        val host = FakeHost()
        val result = h.coordinator.runShow(host)

        assertEquals(InAppInterstitialResult.Skipped("busy"), result)
        assertEquals(0, host.shown)
        assertEquals(0, source.destroyed)
    }
}
