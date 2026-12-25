package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.model.AppFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigFlagsTest {

    @Test
    fun `defaults map covers every documented remote config key`() {
        val map = RemoteConfigFlags.defaultsMap()
        assertEquals(38, map.size)
        val expectedKeys = setOf(
            "ads_enabled",
            "interstitial_open_enabled",
            "interstitial_inapp_enabled",
            "app_open_enabled",
            "rewarded_enabled",
            "interstitial_on_first_launch",
            "interstitial_open_min_interval_sec",
            "inter_ad_gap_sec",
            "open_ad_gap_sec",
            "open_ad_inter_ad_gap_sec",
            "interstitial_preload_buffer_size",
            "ad_network_priority",
            "admob_interstitial_unit_id",
            "admob_app_open_unit_id",
            "admob_rewarded_unit_id",
            "unity_game_id",
            "unity_interstitial_placement_id",
            "admob_native_unit_ids",
            "native_home_enabled",
            "native_language_1_enabled",
            "admob_native_language_1_unit_ids",
            "native_language_2_enabled",
            "admob_native_language_2_unit_ids",
            "native_onboarding_full_enabled",
            "admob_native_onboarding_unit_ids",
            "banner_habit_detail_enabled",
            "admob_banner_habit_detail_unit_ids",
            "native_home_reload_gap_sec",
            "ad_load_timeout_ms",
            "paywall_enabled",
            "free_habit_limit",
            "paywall_show_onboarding_offer",
            "paywall_soft_prompt_after_checkins",
            "paywall_experiment_variant",
            "paywall_default_plan",
            "paywall_annual_price",
            "paywall_weekly_price",
            "onboarding_steps_enabled",
        )
        assertEquals(expectedKeys, map.keys)
        assertEquals(AppFlags.defaults.adsEnabled, map["ads_enabled"])
        assertEquals(AppFlags.defaults.adNetworkPriority, map["ad_network_priority"])
        assertEquals(AppFlags.defaults.paywallAnnualPrice, map["paywall_annual_price"])
        assertEquals(true, map["native_home_enabled"])
        assertEquals(true, map["native_language_1_enabled"])
        assertEquals("", map["admob_native_language_1_unit_ids"])
        assertEquals(true, map["native_language_2_enabled"])
        assertEquals("", map["admob_native_language_2_unit_ids"])
        assertEquals(true, map["native_onboarding_full_enabled"])
        assertEquals("", map["admob_native_onboarding_unit_ids"])
        assertEquals(true, map["banner_habit_detail_enabled"])
        assertEquals("", map["admob_banner_habit_detail_unit_ids"])
        assertEquals(0L, map["native_home_reload_gap_sec"])
        assertEquals(5000L, map["ad_load_timeout_ms"])
        assertEquals(true, map["interstitial_inapp_enabled"])
        assertEquals(true, map["app_open_enabled"])
        assertEquals(true, map["rewarded_enabled"])
        assertEquals(30L, map["inter_ad_gap_sec"])
        assertEquals(7L, map["open_ad_gap_sec"])
        assertEquals(7L, map["open_ad_inter_ad_gap_sec"])
    }

    @Test
    fun `missing values fall back to defaults`() {
        assertEquals(AppFlags.defaults, RemoteConfigFlags.fromLookup { null })
    }

    @Test
    fun `overrides parse booleans longs and strings`() {
        val values = mapOf(
            "ads_enabled" to "false",
            "interstitial_open_enabled" to "false",
            "interstitial_inapp_enabled" to "false",
            "app_open_enabled" to "false",
            "rewarded_enabled" to "false",
            "interstitial_on_first_launch" to "true",
            "interstitial_open_min_interval_sec" to "120",
            "inter_ad_gap_sec" to "45",
            "open_ad_gap_sec" to "12",
            "open_ad_inter_ad_gap_sec" to "9",
            "interstitial_preload_buffer_size" to "3",
            "ad_network_priority" to "admob,unity",
            "admob_interstitial_unit_id" to "unit-1",
            "admob_app_open_unit_id" to "open-1",
            "admob_rewarded_unit_id" to "rewarded-1",
            "unity_game_id" to "game-1",
            "unity_interstitial_placement_id" to "placement-1",
            "admob_native_unit_ids" to "native-1,native-2",
            "native_home_enabled" to "false",
            "native_language_1_enabled" to "false",
            "admob_native_language_1_unit_ids" to "lang1-high,lang1-normal",
            "native_language_2_enabled" to "false",
            "admob_native_language_2_unit_ids" to "lang2-high,lang2-normal",
            "native_onboarding_full_enabled" to "false",
            "admob_native_onboarding_unit_ids" to "onb-high,onb-normal",
            "banner_habit_detail_enabled" to "false",
            "admob_banner_habit_detail_unit_ids" to "banner-high,banner-normal",
            "native_home_reload_gap_sec" to "30",
            "ad_load_timeout_ms" to "3500",
            "paywall_enabled" to "false",
            "free_habit_limit" to "5",
            "paywall_show_onboarding_offer" to "true",
            "paywall_soft_prompt_after_checkins" to "3",
            "paywall_experiment_variant" to "weekly_first",
            "paywall_default_plan" to "weekly",
            "paywall_annual_price" to "$19.99/year",
            "paywall_weekly_price" to "$3.99/week",
            "onboarding_steps_enabled" to "goal,habits",
        )
        val flags = RemoteConfigFlags.fromLookup { values[it] }
        assertFalse(flags.adsEnabled)
        assertFalse(flags.interstitialOpenEnabled)
        assertFalse(flags.interstitialInAppEnabled)
        assertFalse(flags.appOpenEnabled)
        assertFalse(flags.rewardedEnabled)
        assertTrue(flags.interstitialOnFirstLaunch)
        assertEquals(120L, flags.interstitialOpenMinIntervalSec)
        assertEquals(45L, flags.interAdGapSec)
        assertEquals(12L, flags.openAdGapSec)
        assertEquals(9L, flags.openAdInterAdGapSec)
        assertEquals(3L, flags.interstitialPreloadBufferSize)
        assertEquals("admob,unity", flags.adNetworkPriority)
        assertEquals("unit-1", flags.admobInterstitialUnitId)
        assertEquals("open-1", flags.admobAppOpenUnitId)
        assertEquals("rewarded-1", flags.admobRewardedUnitId)
        assertEquals("game-1", flags.unityGameId)
        assertEquals("placement-1", flags.unityInterstitialPlacementId)
        assertEquals("native-1,native-2", flags.admobNativeUnitIds)
        assertFalse(flags.nativeHomeEnabled)
        assertFalse(flags.nativeLanguage1Enabled)
        assertEquals("lang1-high,lang1-normal", flags.admobNativeLanguage1UnitIds)
        assertFalse(flags.nativeLanguage2Enabled)
        assertEquals("lang2-high,lang2-normal", flags.admobNativeLanguage2UnitIds)
        assertFalse(flags.nativeOnboardingFullEnabled)
        assertEquals("onb-high,onb-normal", flags.admobNativeOnboardingUnitIds)
        assertFalse(flags.bannerHabitDetailEnabled)
        assertEquals("banner-high,banner-normal", flags.admobBannerHabitDetailUnitIds)
        assertEquals(30L, flags.nativeHomeReloadGapSec)
        assertEquals(3500L, flags.adLoadTimeoutMs)
        assertFalse(flags.paywallEnabled)
        assertEquals(5L, flags.freeHabitLimit)
        assertTrue(flags.paywallShowOnboardingOffer)
        assertEquals(3L, flags.paywallSoftPromptAfterCheckins)
        assertEquals("weekly_first", flags.paywallExperimentVariant)
        assertEquals("weekly", flags.paywallDefaultPlan)
        assertEquals("$19.99/year", flags.paywallAnnualPrice)
        assertEquals("$3.99/week", flags.paywallWeeklyPrice)
        assertEquals("goal,habits", flags.onboardingStepsEnabled)
    }

    @Test
    fun `invalid values fall back and unsafe numbers are clamped`() {
        val values = mapOf(
            "ads_enabled" to "maybe",
            "interstitial_open_min_interval_sec" to "-5",
            "inter_ad_gap_sec" to "-5",
            "open_ad_gap_sec" to "99999",
            "open_ad_inter_ad_gap_sec" to "nope",
            "rewarded_enabled" to "maybe",
            "interstitial_preload_buffer_size" to "99",
            "free_habit_limit" to "0",
            "paywall_soft_prompt_after_checkins" to "abc",
            "paywall_experiment_variant" to "  ",
            "native_home_enabled" to "maybe",
            "native_home_reload_gap_sec" to "-5",
            "ad_load_timeout_ms" to "99999",
        )
        val flags = RemoteConfigFlags.fromLookup { values[it] }
        assertTrue(flags.adsEnabled)
        assertEquals(0L, flags.interstitialOpenMinIntervalSec)
        assertEquals(0L, flags.interAdGapSec)
        assertEquals(3600L, flags.openAdGapSec)
        assertEquals(7L, flags.openAdInterAdGapSec)
        assertTrue(flags.rewardedEnabled)
        assertEquals(5L, flags.interstitialPreloadBufferSize)
        assertEquals(1L, flags.freeHabitLimit)
        assertEquals(0L, flags.paywallSoftPromptAfterCheckins)
        assertEquals("control", flags.paywallExperimentVariant)
        assertTrue(flags.nativeHomeEnabled)
        assertEquals(0L, flags.nativeHomeReloadGapSec)
        assertEquals(15_000L, flags.adLoadTimeoutMs)

        val highGap = RemoteConfigFlags.fromLookup {
            if (it == "native_home_reload_gap_sec") "9999" else null
        }
        assertEquals(600L, highGap.nativeHomeReloadGapSec)
    }

    @Test
    fun `merge defaults prefers valid cached values over static defaults`() {
        val merged = RemoteConfigFlags.mergeDefaults(
            mapOf(
                "ads_enabled" to "false",
                "native_home_enabled" to "not-a-bool",
                "native_home_reload_gap_sec" to "180",
                "ad_network_priority" to "admob,unity",
                "paywall_annual_price" to "   ",
                "unknown_key" to "ignored",
            )
        )
        assertEquals(38, merged.size)
        assertEquals(false, merged["ads_enabled"])
        assertEquals(true, merged["native_home_enabled"])
        assertEquals(180L, merged["native_home_reload_gap_sec"])
        assertEquals("admob,unity", merged["ad_network_priority"])
        assertEquals(AppFlags.defaults.paywallAnnualPrice, merged["paywall_annual_price"])
        assertFalse(merged.containsKey("unknown_key"))
        assertEquals(RemoteConfigFlags.defaultsMap(), RemoteConfigFlags.mergeDefaults(emptyMap()))
    }
}
