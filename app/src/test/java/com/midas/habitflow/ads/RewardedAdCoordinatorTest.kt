package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.testing.FakeAdConsentGate
import com.midas.habitflow.testing.FakeAppOpenSource
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import com.midas.habitflow.testing.FakePaywallRepository
import com.midas.habitflow.testing.FakeRewardedSource
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import com.midas.habitflow.testing.RecordingAnalyticsTracker
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RewardedAdCoordinatorTest {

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
        var showBehavior: suspend (RewardedAdEvents) -> AdShowOutcome = { events ->
            events.onImpression()
            events.onReward("bonus_slot", 1)
            AdShowOutcome.Dismissed
        },
    ) : RewardedHost {
        var shown = 0

        override fun isReady(): Boolean = ready

        override suspend fun show(source: RewardedAdSource, events: RewardedAdEvents): AdShowOutcome {
            shown++
            return showBehavior(events)
        }
    }

    private class Harness(
        val coordinator: RewardedAdCoordinator,
        val source: FakeRewardedSource,
        val analytics: RecordingAnalyticsTracker,
        val appOpen: AppOpenAdCoordinator,
    )

    private fun createHarness(
        flags: AppFlags = AppFlags.defaults,
        premium: Boolean = false,
        online: Boolean = true,
        consentGate: FakeAdConsentGate = FakeAdConsentGate(),
        source: FakeRewardedSource = FakeRewardedSource(),
    ): Harness {
        val analytics = RecordingAnalyticsTracker()
        val paywall = FakePaywallRepository(initialPremium = premium)
        val featureFlags = FakeFeatureFlagRepository(flags)
        val preferences = FakeUserPreferencesRepository(initialOnboardingCompleted = true)
        val timeProvider = FakeTimeProvider(Instant.ofEpochMilli(1_700_000_000_000L), ZoneId.of("UTC"))
        val networkStatus = object : NetworkStatus {
            override fun isOnline(): Boolean = online
        }
        val adClock = object : AdClock {
            override fun nowMs(): Long = 0L
        }
        val appOpen = AppOpenAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            userPreferencesRepository = preferences,
            analyticsTracker = analytics,
            timeProvider = timeProvider,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = consentGate,
            adGapGate = AdGapGate(preferences, timeProvider),
            source = FakeAppOpenSource(),
        )
        val coordinator = RewardedAdCoordinator(
            featureFlagRepository = featureFlags,
            paywallRepository = paywall,
            analyticsTracker = analytics,
            adClock = adClock,
            networkStatus = networkStatus,
            consentGate = consentGate,
            appOpenAdCoordinator = appOpen,
            source = source,
        )
        return Harness(coordinator, source, analytics, appOpen)
    }

    private fun RecordingAnalyticsTracker.only(name: String): AnalyticsEvent {
        val matches = eventsNamed(name)
        assertEquals("expected exactly one $name event", 1, matches.size)
        return matches.first()
    }

    @Test
    fun `happy path loads on demand earns reward and logs funnel`() = runTest {
        val h = createHarness()
        val host = FakeHost()

        val outcome = h.coordinator.show(host)

        assertEquals(RewardedAdOutcome.Rewarded, outcome)
        assertEquals(1, h.source.loadCalls)
        assertEquals(1, host.shown)
        assertEquals("admob", h.analytics.only("ad_requested").params["network"])
        val loaded = h.analytics.only("ad_loaded")
        assertEquals("rewarded", loaded.params["ad_format"])
        assertEquals("extra_habit_slot", loaded.params["placement"])
        assertEquals("rewarded", h.analytics.only("ad_impression").params["ad_format"])
        val earned = h.analytics.only("ad_reward_earned")
        assertEquals("bonus_slot", earned.params["reward_type"])
        assertEquals(1, earned.params["reward_amount"])
        assertEquals("extra_habit_slot", h.analytics.only("ad_dismissed").params["placement"])
        assertEquals(1, h.source.destroyed)
        assertFalse(FullScreenGate.isBusy())
        assertEquals(
            AppOpenAdCoordinator.REASON_AFTER_REWARDED,
            h.appOpen.consumeSkipNextReason(),
        )
    }

    @Test
    fun `dismissed without reward is not rewarded`() = runTest {
        val h = createHarness()
        val host = FakeHost(showBehavior = { events ->
            events.onImpression()
            AdShowOutcome.Dismissed
        })

        val outcome = h.coordinator.show(host)

        assertEquals(RewardedAdOutcome.Dismissed, outcome)
        assertTrue(h.analytics.eventsNamed("ad_reward_earned").isEmpty())
        assertEquals(1, h.source.destroyed)
        assertFalse(FullScreenGate.isBusy())
    }

    @Test
    fun `paid and failed show events are logged`() = runTest {
        val paid = createHarness()
        val paidHost = FakeHost(showBehavior = { events ->
            events.onImpression()
            events.onPaid(4_000L, "USD")
            events.onReward("bonus_slot", 1)
            AdShowOutcome.Dismissed
        })
        assertEquals(RewardedAdOutcome.Rewarded, paid.coordinator.show(paidHost))
        val adPaid = paid.analytics.only("ad_paid")
        assertEquals(4_000L, adPaid.params["value_micros"])
        assertEquals("USD", adPaid.params["currency"])
        assertEquals("rewarded", adPaid.params["ad_format"])

        val failed = createHarness()
        val failedHost = FakeHost(showBehavior = { AdShowOutcome.Failed("show", "2") })
        val outcome = failed.coordinator.show(failedHost)
        assertEquals(RewardedAdOutcome.Unavailable("show_failed"), outcome)
        val adFailed = failed.analytics.only("ad_failed")
        assertEquals("show", adFailed.params["stage"])
        assertEquals("2", adFailed.params["error_code"])
        assertEquals(1, failed.source.destroyed)
        assertFalse(FullScreenGate.isBusy())
    }

    @Test
    fun `load failure returns unavailable and logs ad_failed`() = runTest {
        val h = createHarness(source = FakeRewardedSource(loadBehavior = { AdLoadResult.Failed("load", "3") }))

        val outcome = h.coordinator.show(FakeHost())

        assertEquals(RewardedAdOutcome.Unavailable("load_failed"), outcome)
        val failed = h.analytics.only("ad_failed")
        assertEquals("load", failed.params["stage"])
        assertEquals("3", failed.params["error_code"])
        assertEquals("rewarded", failed.params["ad_format"])
        assertTrue(h.analytics.eventsNamed("ad_skipped").isEmpty())
        assertTrue(h.analytics.eventsNamed("ad_impression").isEmpty())
        assertEquals(1, h.source.destroyed)
        assertFalse(FullScreenGate.isBusy())
    }

    @Test
    fun `load timeout returns unavailable and logs ad_failed timeout`() = runTest {
        val h = createHarness(source = FakeRewardedSource(loadBehavior = {
            delay(20_000)
            AdLoadResult.Loaded
        }))

        val outcome = h.coordinator.show(FakeHost())

        assertEquals(RewardedAdOutcome.Unavailable("timeout"), outcome)
        assertEquals("timeout", h.analytics.only("ad_failed").params["stage"])
        assertEquals(1, h.source.destroyed)
        assertTrue(h.analytics.eventsNamed("ad_impression").isEmpty())
    }

    @Test
    fun `skips each ineligible condition with the matching reason`() = runTest {
        createHarness(premium = true).also {
            assertEquals(RewardedAdOutcome.Unavailable("premium"), it.coordinator.show(FakeHost()))
            assertEquals("premium", it.analytics.only("ad_skipped").params["reason"])
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(flags = AppFlags(paywallEnabled = false)).also {
            assertEquals(RewardedAdOutcome.Unavailable("premium"), it.coordinator.show(FakeHost()))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(flags = AppFlags(adsEnabled = false)).also {
            assertEquals(RewardedAdOutcome.Unavailable("disabled"), it.coordinator.show(FakeHost()))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(flags = AppFlags(rewardedEnabled = false)).also {
            assertEquals(RewardedAdOutcome.Unavailable("disabled"), it.coordinator.show(FakeHost()))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(online = false).also {
            assertEquals(RewardedAdOutcome.Unavailable("offline"), it.coordinator.show(FakeHost()))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness(consentGate = FakeAdConsentGate(initialStatus = AdConsentStatus.DENIED)).also {
            assertEquals(RewardedAdOutcome.Unavailable("consent"), it.coordinator.show(FakeHost()))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness().also {
            assertEquals(RewardedAdOutcome.Unavailable("not_resumed"), it.coordinator.show(FakeHost(ready = false)))
            assertEquals(0, it.source.loadCalls)
        }
        createHarness().also {
            val other = Any()
            assertTrue(FullScreenGate.acquire(other))
            assertEquals(RewardedAdOutcome.Unavailable("busy"), it.coordinator.show(FakeHost()))
            assertEquals("busy", it.analytics.only("ad_skipped").params["reason"])
            assertEquals(0, it.source.loadCalls)
        }
    }
}
