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
        assertEquals(25, map.size)
        val expectedKeys = setOf(
            "ads_enabled",
            "interstitial_open_enabled",
            "interstitial_on_first_launch",
            "interstitial_open_min_interval_sec",
            "interstitial_preload_buffer_size",
            "ad_network_priority",
            "admob_interstitial_unit_id",
            "unity_game_id",
            "unity_interstitial_placement_id",
            "admob_banner_unit_ids",
            "admob_native_unit_ids",
            "banner_home_enabled",
            "banner_insights_enabled",
            "native_insights_enabled",
            "banner_refresh_interval_sec",
            "banner_fail_timeout_ms",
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
        assertEquals(true, map["banner_home_enabled"])
        assertEquals(true, map["banner_insights_enabled"])
        assertEquals(60L, map["banner_refresh_interval_sec"])
        assertEquals(5000L, map["banner_fail_timeout_ms"])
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
            "interstitial_on_first_launch" to "true",
            "interstitial_open_min_interval_sec" to "120",
            "interstitial_preload_buffer_size" to "3",
            "ad_network_priority" to "admob,unity",
            "admob_interstitial_unit_id" to "unit-1",
            "unity_game_id" to "game-1",
            "unity_interstitial_placement_id" to "placement-1",
            "admob_banner_unit_ids" to "banner-1,banner-2",
            "admob_native_unit_ids" to "native-1",
            "banner_home_enabled" to "false",
            "banner_insights_enabled" to "false",
            "native_insights_enabled" to "false",
            "banner_refresh_interval_sec" to "120",
            "banner_fail_timeout_ms" to "3500",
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
        assertTrue(flags.interstitialOnFirstLaunch)
        assertEquals(120L, flags.interstitialOpenMinIntervalSec)
        assertEquals(3L, flags.interstitialPreloadBufferSize)
        assertEquals("admob,unity", flags.adNetworkPriority)
        assertEquals("unit-1", flags.admobInterstitialUnitId)
        assertEquals("game-1", flags.unityGameId)
        assertEquals("placement-1", flags.unityInterstitialPlacementId)
        assertEquals("banner-1,banner-2", flags.admobBannerUnitIds)
        assertEquals("native-1", flags.admobNativeUnitIds)
        assertFalse(flags.bannerHomeEnabled)
        assertFalse(flags.bannerInsightsEnabled)
        assertFalse(flags.nativeInsightsEnabled)
        assertEquals(120L, flags.bannerRefreshIntervalSec)
        assertEquals(3500L, flags.bannerFailTimeoutMs)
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
            "interstitial_preload_buffer_size" to "99",
            "free_habit_limit" to "0",
            "paywall_soft_prompt_after_checkins" to "abc",
            "paywall_experiment_variant" to "  ",
            "banner_home_enabled" to "maybe",
            "banner_refresh_interval_sec" to "5",
            "banner_fail_timeout_ms" to "99999",
        )
        val flags = RemoteConfigFlags.fromLookup { values[it] }
        assertTrue(flags.adsEnabled)
        assertEquals(0L, flags.interstitialOpenMinIntervalSec)
        assertEquals(5L, flags.interstitialPreloadBufferSize)
        assertEquals(1L, flags.freeHabitLimit)
        assertEquals(0L, flags.paywallSoftPromptAfterCheckins)
        assertEquals("control", flags.paywallExperimentVariant)
        assertTrue(flags.bannerHomeEnabled)
        assertEquals(30L, flags.bannerRefreshIntervalSec)
        assertEquals(15_000L, flags.bannerFailTimeoutMs)
    }

    @Test
    fun `merge defaults prefers valid cached values over static defaults`() {
        val merged = RemoteConfigFlags.mergeDefaults(
            mapOf(
                "ads_enabled" to "false",
                "banner_home_enabled" to "not-a-bool",
                "banner_refresh_interval_sec" to "180",
                "ad_network_priority" to "admob,unity",
                "paywall_annual_price" to "   ",
                "unknown_key" to "ignored",
            )
        )
        assertEquals(25, merged.size)
        assertEquals(false, merged["ads_enabled"])
        assertEquals(true, merged["banner_home_enabled"])
        assertEquals(180L, merged["banner_refresh_interval_sec"])
        assertEquals("admob,unity", merged["ad_network_priority"])
        assertEquals(AppFlags.defaults.paywallAnnualPrice, merged["paywall_annual_price"])
        assertFalse(merged.containsKey("unknown_key"))
        assertEquals(RemoteConfigFlags.defaultsMap(), RemoteConfigFlags.mergeDefaults(emptyMap()))
    }
}
