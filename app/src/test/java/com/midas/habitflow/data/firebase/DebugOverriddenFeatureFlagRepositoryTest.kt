package com.midas.habitflow.data.firebase

import com.midas.habitflow.data.prefs.DebugOverrideState
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.testing.FakeDebugAdOverrides
import com.midas.habitflow.testing.FakeFeatureFlagRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugOverriddenFeatureFlagRepositoryTest {

    @Test
    fun `apply overrides only replaces non null fields`() {
        val flags = AppFlags(
            adsEnabled = true,
            nativeHomeEnabled = true,
        )
        val result = DebugOverriddenFeatureFlagRepository.applyOverrides(
            flags,
            DebugOverrideState(adsEnabled = false),
        )
        assertFalse(result.adsEnabled)
        assertTrue(result.nativeHomeEnabled)
        assertEquals(flags.copy(adsEnabled = false), result)

        val nativeOff = DebugOverriddenFeatureFlagRepository.applyOverrides(
            flags,
            DebugOverrideState(nativeHomeEnabled = false),
        )
        assertTrue(nativeOff.adsEnabled)
        assertFalse(nativeOff.nativeHomeEnabled)

        val placementsOff = DebugOverriddenFeatureFlagRepository.applyOverrides(
            flags,
            DebugOverrideState(
                interstitialOpenEnabled = false,
                interstitialInAppEnabled = false,
                appOpenEnabled = false,
                rewardedEnabled = false,
            ),
        )
        assertFalse(placementsOff.interstitialOpenEnabled)
        assertFalse(placementsOff.interstitialInAppEnabled)
        assertFalse(placementsOff.appOpenEnabled)
        assertFalse(placementsOff.rewardedEnabled)
        assertTrue(placementsOff.adsEnabled)
        assertTrue(placementsOff.nativeHomeEnabled)
    }

    @Test
    fun `repository applies per placement debug overrides`() = runTest {
        val delegate = FakeFeatureFlagRepository(AppFlags.defaults)
        val overrides = FakeDebugAdOverrides()
        val repository = DebugOverriddenFeatureFlagRepository(delegate, overrides)

        overrides.setInterstitialOpenEnabled(false)
        overrides.setInterstitialInAppEnabled(false)
        overrides.setAppOpenEnabled(false)
        overrides.setRewardedEnabled(false)

        val updated = repository.flags.first {
            !it.interstitialOpenEnabled &&
                !it.interstitialInAppEnabled &&
                !it.appOpenEnabled &&
                !it.rewardedEnabled
        }
        assertTrue(updated.adsEnabled)
        assertTrue(updated.nativeHomeEnabled)

        overrides.clear()
        val cleared = repository.flags.first { it.appOpenEnabled }
        assertTrue(cleared.rewardedEnabled)
        assertTrue(cleared.interstitialOpenEnabled)
        assertTrue(cleared.interstitialInAppEnabled)
    }

    @Test
    fun `repository combines delegate flags with live debug overrides`() = runTest {
        val delegate = FakeFeatureFlagRepository(AppFlags.defaults)
        val overrides = FakeDebugAdOverrides()
        val repository = DebugOverriddenFeatureFlagRepository(delegate, overrides)

        assertTrue(repository.flags.first().adsEnabled)
        assertTrue(repository.flags.first().nativeHomeEnabled)

        overrides.setAdsEnabled(false)
        overrides.setNativeHomeEnabled(false)
        val overridden = repository.flags.first { !it.adsEnabled }
        assertFalse(overridden.adsEnabled)
        assertFalse(overridden.nativeHomeEnabled)

        overrides.clear()
        val cleared = repository.flags.first { it.adsEnabled }
        assertTrue(cleared.nativeHomeEnabled)
        assertTrue(repository.flags.first().adsEnabled)
    }

    @Test
    fun `repository delegates initialize and refresh to base`() = runTest {
        val delegate = FakeFeatureFlagRepository(AppFlags.defaults)
        val repository = DebugOverriddenFeatureFlagRepository(delegate, FakeDebugAdOverrides())
        repository.initialize()
        assertEquals(Result.success(Unit), repository.refresh())
    }
}
