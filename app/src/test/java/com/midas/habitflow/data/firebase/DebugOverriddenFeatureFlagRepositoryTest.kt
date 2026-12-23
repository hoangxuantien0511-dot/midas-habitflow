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
            bannerHomeEnabled = true,
            bannerInsightsEnabled = true,
            nativeInsightsEnabled = true,
        )
        val result = DebugOverriddenFeatureFlagRepository.applyOverrides(
            flags,
            DebugOverrideState(adsEnabled = false, bannerInsightsEnabled = false),
        )
        assertFalse(result.adsEnabled)
        assertTrue(result.bannerHomeEnabled)
        assertFalse(result.bannerInsightsEnabled)
        assertTrue(result.nativeInsightsEnabled)
        assertEquals(flags.copy(adsEnabled = false, bannerInsightsEnabled = false), result)
    }

    @Test
    fun `repository combines delegate flags with live debug overrides`() = runTest {
        val delegate = FakeFeatureFlagRepository(AppFlags.defaults)
        val overrides = FakeDebugAdOverrides()
        val repository = DebugOverriddenFeatureFlagRepository(delegate, overrides)

        assertTrue(repository.flags.first().adsEnabled)
        assertTrue(repository.flags.first().bannerHomeEnabled)

        overrides.setAdsEnabled(false)
        overrides.setBannerHomeEnabled(false)
        val overridden = repository.flags.first { !it.adsEnabled }
        assertFalse(overridden.adsEnabled)
        assertFalse(overridden.bannerHomeEnabled)
        assertTrue(overridden.bannerInsightsEnabled)

        overrides.clear()
        val cleared = repository.flags.first { it.adsEnabled }
        assertTrue(cleared.bannerHomeEnabled)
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
