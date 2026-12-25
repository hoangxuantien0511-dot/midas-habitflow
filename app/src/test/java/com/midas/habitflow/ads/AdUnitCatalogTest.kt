package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import org.junit.Assert.assertEquals
import org.junit.Test

class AdUnitCatalogTest {

    @Test
    fun `blank language onboarding and banner unit ids fall back to test ids`() {
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), AdUnitCatalog.nativeLanguage1UnitIds(AppFlags()))
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), AdUnitCatalog.nativeLanguage2UnitIds(AppFlags()))
        assertEquals(listOf(AdUnitCatalog.TEST_NATIVE), AdUnitCatalog.nativeOnboardingUnitIds(AppFlags()))
        assertEquals(listOf(AdUnitCatalog.TEST_BANNER), AdUnitCatalog.bannerHabitDetailUnitIds(AppFlags()))
        assertEquals("test", AdUnitCatalog.floorTier("", index = 0, total = 1))
    }

    @Test
    fun `high floor waterfall preserves order and tags high then normal`() {
        val flags = AppFlags(
            admobNativeLanguage1UnitIds = " lang1-high , lang1-normal , , lang1-high ",
            admobNativeLanguage2UnitIds = "lang2-high,lang2-normal",
            admobNativeOnboardingUnitIds = "onb-high,onb-normal",
            admobBannerHabitDetailUnitIds = "ban-high,ban-normal",
        )
        val lang1Ids = AdUnitCatalog.nativeLanguage1UnitIds(flags)
        assertEquals(listOf("lang1-high", "lang1-normal"), lang1Ids)
        assertEquals("high", AdUnitCatalog.floorTier(flags.admobNativeLanguage1UnitIds, 0, lang1Ids.size))
        assertEquals("normal", AdUnitCatalog.floorTier(flags.admobNativeLanguage1UnitIds, 1, lang1Ids.size))

        val lang2Ids = AdUnitCatalog.nativeLanguage2UnitIds(flags)
        assertEquals(listOf("lang2-high", "lang2-normal"), lang2Ids)
        assertEquals("high", AdUnitCatalog.floorTier(flags.admobNativeLanguage2UnitIds, 0, lang2Ids.size))

        val onbIds = AdUnitCatalog.nativeOnboardingUnitIds(flags)
        assertEquals(listOf("onb-high", "onb-normal"), onbIds)
        assertEquals("high", AdUnitCatalog.floorTier(flags.admobNativeOnboardingUnitIds, 0, onbIds.size))

        val banIds = AdUnitCatalog.bannerHabitDetailUnitIds(flags)
        assertEquals(listOf("ban-high", "ban-normal"), banIds)
        assertEquals("high", AdUnitCatalog.floorTier(flags.admobBannerHabitDetailUnitIds, 0, banIds.size))
        assertEquals("normal", AdUnitCatalog.floorTier(flags.admobBannerHabitDetailUnitIds, 1, banIds.size))
    }

    @Test
    fun `single configured unit id is labeled normal floor`() {
        assertEquals("normal", AdUnitCatalog.floorTier("single-unit", index = 0, total = 1))
    }
}
