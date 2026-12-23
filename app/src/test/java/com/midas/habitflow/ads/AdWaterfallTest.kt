package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdWaterfallTest {

    @Test
    fun `unit ids parse csv trims blanks and dedupes`() {
        val ids = AdUnitCatalog.parseUnitIds(" unit-1 , ,unit-2,unit-1 ", AdUnitCatalog.TEST_BANNER)
        assertEquals(listOf("unit-1", "unit-2"), ids)
    }

    @Test
    fun `blank unit ids fall back to admob test units`() {
        val defaults = AppFlags.defaults
        assertEquals(listOf(AdUnitCatalog.TEST_BANNER), AdUnitCatalog.bannerUnitIds(defaults))
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), AdUnitCatalog.nativeUnitIds(defaults))
        assertEquals(AdUnitCatalog.TEST_INTERSTITIAL, AdUnitCatalog.interstitialUnitId(defaults))
        assertEquals("test", AdUnitCatalog.unitSource(defaults.admobBannerUnitIds))
    }

    @Test
    fun `configured unit ids are used in order and marked as rc`() {
        val flags = AppFlags(admobBannerUnitIds = "unit-1,unit-2", admobInterstitialUnitId = "inter-1")
        assertEquals(listOf("unit-1", "unit-2"), AdUnitCatalog.bannerUnitIds(flags))
        assertEquals("inter-1", AdUnitCatalog.interstitialUnitId(flags))
        assertEquals("rc", AdUnitCatalog.unitSource(flags.admobBannerUnitIds))
    }

    @Test
    fun `waterfall returns first success and stops trying`() = runTest {
        val tried = mutableListOf<String>()
        val result = AdWaterfall.load(listOf("unit-1", "unit-2", "unit-3")) { unitId, index ->
            tried += "$unitId@$index"
            if (unitId == "unit-2") Result.success("ad-from-2") else Result.failure(AdAttemptFailure("load", "3"))
        }
        assertEquals("ad-from-2", result.getOrNull())
        assertEquals(listOf("unit-1@0", "unit-2@1"), tried)
    }

    @Test
    fun `waterfall returns last failure when every unit fails`() = runTest {
        val tried = mutableListOf<String>()
        val result = AdWaterfall.load<String>(listOf("unit-1", "unit-2")) { unitId, _ ->
            tried += unitId
            Result.failure(AdAttemptFailure("load", "error-$unitId"))
        }
        assertTrue(result.isFailure)
        assertEquals(listOf("unit-1", "unit-2"), tried)
        val failure = result.exceptionOrNull() as AdAttemptFailure
        assertEquals("load", failure.stage)
        assertEquals("error-unit-2", failure.errorCode)
    }

    @Test
    fun `empty unit list fails without calling attempt`() = runTest {
        var calls = 0
        val result = AdWaterfall.load<Unit>(emptyList()) { _, _ ->
            calls++
            Result.success(Unit)
        }
        assertTrue(result.isFailure)
        assertEquals(0, calls)
        assertEquals("no_units", (result.exceptionOrNull() as AdAttemptFailure).errorCode)
    }
}
