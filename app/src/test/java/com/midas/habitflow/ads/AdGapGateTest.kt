package com.midas.habitflow.ads

import com.midas.habitflow.domain.repository.UserPreferencesRepository
import com.midas.habitflow.testing.FakeTimeProvider
import com.midas.habitflow.testing.FakeUserPreferencesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AdGapGateTest {
    private val base = 1_700_000_000_000L
    private val time = FakeTimeProvider(Instant.ofEpochMilli(base), ZoneId.of("UTC"))

    @Test
    fun `no history allows both interstitial and app open`() = runTest {
        val gate = AdGapGate(FakeUserPreferencesRepository(), time)

        assertTrue(gate.canShowInterstitial(interInterGapMs = 30_000L, interOpenGapMs = 7_000L))
        assertTrue(gate.canShowAppOpen(openOpenGapMs = 7_000L, interOpenGapMs = 7_000L))
    }

    @Test
    fun `interstitial enforces inter to inter and inter to open gaps`() = runTest {
        val prefs = FakeUserPreferencesRepository(initialLastInterstitialShownAt = base)
        val gate = AdGapGate(prefs, time)

        time.setTime(Instant.ofEpochMilli(base + 6_000L))
        assertFalse(gate.canShowInterstitial(30_000L, 7_000L))
        assertFalse(gate.canShowAppOpen(7_000L, 7_000L))

        time.setTime(Instant.ofEpochMilli(base + 7_000L))
        assertFalse(gate.canShowInterstitial(30_000L, 7_000L))
        assertTrue(gate.canShowAppOpen(7_000L, 7_000L))

        time.setTime(Instant.ofEpochMilli(base + 30_000L))
        assertTrue(gate.canShowInterstitial(30_000L, 7_000L))
        assertTrue(gate.canShowAppOpen(7_000L, 7_000L))
    }

    @Test
    fun `app open enforces open to open and open to inter gaps`() = runTest {
        val prefs = FakeUserPreferencesRepository(initialLastAppOpenShownAt = base)
        val gate = AdGapGate(prefs, time)

        time.setTime(Instant.ofEpochMilli(base + 3_000L))
        assertFalse(gate.canShowAppOpen(7_000L, 7_000L))
        assertFalse(gate.canShowInterstitial(0L, 7_000L))

        time.setTime(Instant.ofEpochMilli(base + 7_000L))
        assertTrue(gate.canShowAppOpen(7_000L, 7_000L))
        assertTrue(gate.canShowInterstitial(0L, 7_000L))
    }

    @Test
    fun `record methods persist show timestamps in preferences`() = runTest {
        val prefs = FakeUserPreferencesRepository()
        val gate = AdGapGate(prefs, time)

        gate.recordInterstitialShown()
        gate.recordAppOpenShown()

        val now = base
        assertFalse(gate.canShowInterstitial(30_000L, 7_000L, nowMs = now))
        assertFalse(gate.canShowAppOpen(7_000L, 7_000L, nowMs = now))
        assertTrue(gate.canShowInterstitial(0L, 0L, nowMs = now))
        assertTrue(gate.canShowAppOpen(0L, 0L, nowMs = now))
    }

    @Test
    fun `recorded show blocks immediately even when the persisted read lags`() = runTest {
        val persisted = FakeUserPreferencesRepository()
        val lagging = object : UserPreferencesRepository by persisted {
            override suspend fun setLastAppOpenShownAt(epochMillis: Long) = Unit
        }
        val gate = AdGapGate(lagging, time)

        gate.recordAppOpenShown(nowMs = base)

        assertFalse(gate.canShowAppOpen(7_000L, 7_000L, nowMs = base + 1_500L))
        assertFalse(gate.canShowInterstitial(30_000L, 7_000L, nowMs = base + 1_500L))
        assertTrue(gate.canShowAppOpen(7_000L, 7_000L, nowMs = base + 7_000L))
    }

    @Test
    fun `zero gap disables that rule`() = runTest {
        val prefs = FakeUserPreferencesRepository(
            initialLastInterstitialShownAt = base,
            initialLastAppOpenShownAt = base,
        )
        val gate = AdGapGate(prefs, time)

        assertTrue(gate.canShowInterstitial(0L, 0L, nowMs = base))
        assertTrue(gate.canShowAppOpen(0L, 0L, nowMs = base))
        assertFalse(gate.canShowInterstitial(30_000L, 0L, nowMs = base + 1_000L))
        assertFalse(gate.canShowAppOpen(0L, 30_000L, nowMs = base + 1_000L))
    }
}
