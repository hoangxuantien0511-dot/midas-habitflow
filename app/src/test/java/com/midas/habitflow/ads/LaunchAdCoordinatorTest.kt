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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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
class LaunchAdCoordinatorTest {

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
        outcomes: List<AdShowOutcome> = listOf(AdShowOutcome.Dismissed),
    ) : AdHost {
        private val queue = ArrayDeque(outcomes.ifEmpty { listOf(AdShowOutcome.Dismissed) })
        var shown = 0
        val shownNetworks = mutableListOf<String>()

        override fun isReady(): Boolean = ready

        override suspend fun show(
            source: InterstitialAdSource,
            flags: AppFlags,
            events: AdShowEvents,
        ): AdShowOutcome {
            shown++
            shownNetworks += source.networkId
            events.onImpression()
            events.onClicked()
            return queue.removeFirstOrNull() ?: AdShowOutcome.Dismissed
        }
    }

    private class Harness(
        val coordinator: LaunchAdCoordinator,
        val analytics: RecordingAnalyticsTracker,
        val preferences: FakeUserPreferencesRepository,
        val flags: FakeFeatureFlagRepository,
        val paywall: FakePaywallRepository,
        val appOpen: AppOpenAdCoordinator,
    )

    private fun TestScope.createHarness(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        onboarded: Boolean = true,
        softPromptShown: Boolean = false,
        lastShownAt: Long? = null,
        lastAppOpenAt: Long? = null,
        online: Boolean = true,
        sources: List<InterstitialAdSource> = listOf(FakeSource("admob")),
        consentGate: FakeAdConsentGate = FakeAdConsentGate(),
        baseEpochMs: Long = 1_700_000_000_000L,
    ): Harness {
        val analytics = RecordingAnalyticsTracker()
        val preferences = FakeUserPreferencesRepository(
            initialOnboardingCompleted = onboarded,
            initialSoftPromptShown = softPromptShown,
            initialLastInterstitialShownAt = lastShownAt,
            initialLastAppOpenShownAt = lastAppOpenAt,
        )
        val featureFlags = FakeFeatureFlagRepository(flags)
        val paywall = FakePaywallRepository(initialPremium = premium)
        val timeProvider = FakeTimeProvider(Instant.ofEpochMilli(baseEpochMs), ZoneId.of("UTC"))
        val adClock = object : AdClock {
            override fun nowMs(): Long = testScheduler.currentTime
        }
        val networkStatus = object : NetworkStatus {
            override fun isOnline(): Boolean = online
        }
        val adGapGate = AdGapGate(preferences, timeProvider)
        val appOpen = AppOpenAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = consentGate,
            adGapGate = adGapGate,
            source = FakeAppOpenSource(),
        )
        val coordinator = LaunchAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            adNetworkRouter = AdNetworkRouter(sources),
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = consentGate,
            adGapGate = adGapGate,
            appOpenAdCoordinator = appOpen,
        )
        return Harness(coordinator, analytics, preferences, featureFlags, paywall, appOpen)
    }

    private fun RecordingAnalyticsTracker.only(name: String): AnalyticsEvent {
        val matches = eventsNamed(name)
        assertEquals("expected exactly one $name event", 1, matches.size)
        return matches.first()
    }

    @Test
    fun `skips when premium`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(premium = true, sources = listOf(source))
        h.coordinator.runLaunch(FakeHost())
        assertEquals("premium", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
        assertTrue(h.analytics.eventsNamed("network_selected").isEmpty())
    }

    @Test
    fun `skips when paywall disabled because pro is unlocked`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(flags = AppFlags(paywallEnabled = false), sources = listOf(source))
        h.coordinator.runLaunch(FakeHost())
        assertEquals("premium", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
    }

    @Test
    fun `skips when ads or open interstitial disabled`() = runTest {
        val adsOff = FakeSource("admob")
        val h1 = createHarness(flags = AppFlags(adsEnabled = false), sources = listOf(adsOff))
        h1.coordinator.runLaunch(FakeHost())
        assertEquals("disabled", h1.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, adsOff.loadCalls)

        val openOff = FakeSource("admob")
        val h2 = createHarness(flags = AppFlags(interstitialOpenEnabled = false), sources = listOf(openOff))
        h2.coordinator.runLaunch(FakeHost())
        assertEquals("disabled", h2.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, openOff.loadCalls)
    }

    @Test
    fun `skips first launch when flag disabled without touching ad networks`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(
            flags = AppFlags(interstitialOnFirstLaunch = false),
            onboarded = false,
            sources = listOf(source),
        )
        h.coordinator.runLaunch(FakeHost())
        assertEquals("first_launch", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
    }

    @Test
    fun `shows on first launch before onboarding completes by default`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(onboarded = false, sources = listOf(source))
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals(1, source.loadCalls)
        assertEquals(1, host.shown)
        assertTrue(h.analytics.eventsNamed("ad_impression").isNotEmpty())
        assertTrue(h.coordinator.launchGateDone.value.not())
    }

    @Test
    fun `skips when gap since last interstitial is not elapsed`() = runTest {
        val now = 1_700_000_000_000L
        val source = FakeSource("admob")
        val h = createHarness(
            lastShownAt = now - 10_000L,
            sources = listOf(source),
        )
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals("gap", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
        assertEquals(0, host.shown)
    }

    @Test
    fun `skips when gap since last app open is not elapsed`() = runTest {
        val now = 1_700_000_000_000L
        val source = FakeSource("admob")
        val h = createHarness(
            lastAppOpenAt = now - 3_000L,
            sources = listOf(source),
        )
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals("gap", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
    }

    @Test
    fun `clicking launch ad suppresses the next app open resume`() = runTest {
        val h = createHarness(sources = listOf(FakeSource("admob")))
        h.coordinator.runLaunch(FakeHost())
        assertTrue(h.appOpen.consumeSkipNext())
        assertFalse(h.appOpen.consumeSkipNext())
    }

    @Test
    fun `skips when offline or activity not resumed`() = runTest {
        val offlineSource = FakeSource("admob")
        val h1 = createHarness(online = false, sources = listOf(offlineSource))
        h1.coordinator.runLaunch(FakeHost())
        assertEquals("offline", h1.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, offlineSource.loadCalls)

        val source = FakeSource("admob")
        val h2 = createHarness(sources = listOf(source))
        h2.coordinator.runLaunch(FakeHost(ready = false))
        assertEquals("not_resumed", h2.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
    }

    @Test
    fun `respects frequency cap`() = runTest {
        val now = 1_700_000_000_000L
        val recentSource = FakeSource("admob")
        val blocked = createHarness(
            flags = AppFlags(interstitialOpenMinIntervalSec = 3600),
            lastShownAt = now - 600_000L,
            sources = listOf(recentSource),
        )
        blocked.coordinator.runLaunch(FakeHost())
        assertEquals("frequency_cap", blocked.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, recentSource.loadCalls)

        val oldSource = FakeSource("admob")
        val allowed = createHarness(
            flags = AppFlags(interstitialOpenMinIntervalSec = 3600),
            lastShownAt = now - 3_600_000L,
            sources = listOf(oldSource),
        )
        val allowedHost = FakeHost()
        allowed.coordinator.runLaunch(allowedHost)
        assertEquals(1, allowedHost.shown)
    }

    @Test
    fun `happy path logs full funnel and persists last shown time`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(sources = listOf(source))
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals(1, source.loadCalls)
        assertEquals(listOf("admob"), host.shownNetworks)
        assertEquals(1, source.destroyed)

        val selected = h.analytics.only("network_selected")
        assertEquals("admob", selected.params["network"])
        assertEquals("admob", selected.params["priority_list"])
        assertEquals(0, selected.params["fallback_attempt"])

        assertEquals("admob", h.analytics.only("ad_requested").params["network"])
        val loaded = h.analytics.only("ad_loaded")
        assertEquals("admob", loaded.params["network"])
        assertEquals("interstitial", loaded.params["ad_format"])
        assertEquals("launch", loaded.params["placement"])
        assertEquals(0L, loaded.params["latency_ms"])

        assertEquals("admob", h.analytics.only("ad_impression").params["network"])
        assertEquals("admob", h.analytics.only("ad_clicked").params["network"])
        val dismissed = h.analytics.only("ad_dismissed")
        assertEquals("admob", dismissed.params["network"])
        assertEquals(0L, dismissed.params["shown_duration_ms"])

        assertTrue(h.analytics.eventsNamed("ad_failed").isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_skipped").isEmpty())
        assertEquals(1_700_000_000_000L, h.preferences.lastInterstitialShownAt.first())
    }

    @Test
    fun `falls back to second network when first fails to load`() = runTest {
        val admob = FakeSource("admob", loadBehavior = { AdLoadResult.Failed("load", "3") })
        val unity = FakeSource("unity")
        val h = createHarness(
            flags = AppFlags(adNetworkPriority = "admob,unity"),
            sources = listOf(admob, unity),
        )
        h.coordinator.runLaunch(FakeHost())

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
        assertEquals("3", failed.params["error_code"])
        assertEquals("unity", h.analytics.only("ad_impression").params["network"])
        assertEquals(1, admob.destroyed)
        assertEquals(1, unity.destroyed)
    }

    @Test
    fun `falls back to second network when first fails to show`() = runTest {
        val admob = FakeSource("admob")
        val unity = FakeSource("unity")
        val host = FakeHost(
            outcomes = listOf(
                AdShowOutcome.Failed("show", "2"),
                AdShowOutcome.Dismissed,
            )
        )
        val h = createHarness(
            flags = AppFlags(adNetworkPriority = "admob,unity"),
            sources = listOf(admob, unity),
        )
        h.coordinator.runLaunch(host)

        val failed = h.analytics.only("ad_failed")
        assertEquals("admob", failed.params["network"])
        assertEquals("show", failed.params["stage"])
        assertEquals("2", failed.params["error_code"])
        val selected = h.analytics.eventsNamed("network_selected")
        assertEquals(listOf("admob", "unity"), selected.map { it.params["network"] })
        assertEquals(listOf("admob", "unity"), host.shownNetworks)
    }

    @Test
    fun `times out within budget and continues without showing`() = runTest {
        val admob = FakeSource("admob", loadBehavior = {
            delay(10_000)
            AdLoadResult.Loaded
        })
        val unity = FakeSource("unity")
        val host = FakeHost()
        val h = createHarness(
            flags = AppFlags(adNetworkPriority = "admob,unity"),
            sources = listOf(admob, unity),
        )
        h.coordinator.runLaunch(host)

        assertEquals(0, host.shown)
        assertEquals(0, unity.loadCalls)
        val failed = h.analytics.only("ad_failed")
        assertEquals("admob", failed.params["network"])
        assertEquals("timeout", failed.params["stage"])
        assertEquals("timeout", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(1, admob.destroyed)
        assertFalse(h.analytics.eventsNamed("ad_impression").isNotEmpty())
        assertNull(h.preferences.lastInterstitialShownAt.first())
    }

    @Test
    fun `unconfigured network is skipped without selecting it`() = runTest {
        val unity = FakeSource("unity", configured = false)
        val admob = FakeSource("admob")
        val h = createHarness(
            flags = AppFlags(adNetworkPriority = "unity,admob"),
            sources = listOf(admob, unity),
        )
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        val selected = h.analytics.eventsNamed("network_selected")
        assertEquals(1, selected.size)
        assertEquals("admob", selected[0].params["network"])
        assertEquals(0, selected[0].params["fallback_attempt"])
        assertEquals(0, unity.loadCalls)
        assertEquals(listOf("admob"), host.shownNetworks)
    }

    @Test
    fun `skips when consent is denied without touching ad networks`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(
            sources = listOf(source),
            consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.DENIED),
        )
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals("consent", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
        assertEquals(0, host.shown)
        assertTrue(h.analytics.eventsNamed("network_selected").isEmpty())
    }

    @Test
    fun `skips when consent is not allowed after waiting`() = runTest {
        val source = FakeSource("admob")
        val h = createHarness(
            sources = listOf(source),
            consentGate = FakeAdConsentGate(
                initialStatus = AdConsentStatus.UPDATING,
                awaitDelayMs = 10_000L,
            ),
        )
        val host = FakeHost()
        h.coordinator.runLaunch(host)

        assertEquals("consent", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(0, source.loadCalls)
        assertEquals(0, host.shown)
    }

    @Test
    fun `waits for consent before selecting a network`() = runTest {
        val source = FakeSource("admob")
        val consentGate = FakeAdConsentGate(
            initialStatus = AdConsentStatus.UPDATING,
            awaitDelayMs = 1_000L,
        )
        val h = createHarness(sources = listOf(source), consentGate = consentGate)
        val host = FakeHost()
        val job = launch { h.coordinator.runLaunch(host) }
        runCurrent()
        assertEquals(0, source.loadCalls)
        assertEquals(0, host.shown)

        consentGate.statusState.value = AdConsentStatus.ALLOWED
        advanceUntilIdle()
        job.join()

        assertEquals(1, host.shown)
        assertTrue(h.analytics.eventsNamed("ad_impression").isNotEmpty())
    }

    @Test
    fun `skips when activity leaves resumed before show`() = runTest {
        val host = FakeHost(ready = true)
        val source = FakeSource("admob", loadBehavior = {
            host.ready = false
            AdLoadResult.Loaded
        })
        val h = createHarness(sources = listOf(source))
        h.coordinator.runLaunch(host)

        assertEquals(0, host.shown)
        assertEquals("not_resumed", h.analytics.only("ad_skipped").params["reason"])
        assertEquals(1, source.destroyed)
    }
}
