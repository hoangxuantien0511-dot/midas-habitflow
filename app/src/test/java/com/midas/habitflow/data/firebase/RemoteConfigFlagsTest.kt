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
        assertEquals(18, map.size)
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
        )
        val flags = RemoteConfigFlags.fromLookup { values[it] }
        assertTrue(flags.adsEnabled)
        assertEquals(0L, flags.interstitialOpenMinIntervalSec)
        assertEquals(5L, flags.interstitialPreloadBufferSize)
        assertEquals(1L, flags.freeHabitLimit)
        assertEquals(0L, flags.paywallSoftPromptAfterCheckins)
        assertEquals("control", flags.paywallExperimentVariant)
    }
}
