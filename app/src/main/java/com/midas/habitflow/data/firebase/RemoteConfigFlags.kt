package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.model.AppFlags

object RemoteConfigFlags {
    fun defaultsMap(flags: AppFlags = AppFlags.defaults): Map<String, Any> = mapOf(
        "ads_enabled" to flags.adsEnabled,
        "interstitial_open_enabled" to flags.interstitialOpenEnabled,
        "interstitial_inapp_enabled" to flags.interstitialInAppEnabled,
        "app_open_enabled" to flags.appOpenEnabled,
        "rewarded_enabled" to flags.rewardedEnabled,
        "interstitial_on_first_launch" to flags.interstitialOnFirstLaunch,
        "interstitial_open_min_interval_sec" to flags.interstitialOpenMinIntervalSec,
        "inter_ad_gap_sec" to flags.interAdGapSec,
        "open_ad_gap_sec" to flags.openAdGapSec,
        "open_ad_inter_ad_gap_sec" to flags.openAdInterAdGapSec,
        "interstitial_preload_buffer_size" to flags.interstitialPreloadBufferSize,
        "ad_network_priority" to flags.adNetworkPriority,
        "admob_interstitial_unit_id" to flags.admobInterstitialUnitId,
        "admob_app_open_unit_id" to flags.admobAppOpenUnitId,
        "admob_rewarded_unit_id" to flags.admobRewardedUnitId,
        "unity_game_id" to flags.unityGameId,
        "unity_interstitial_placement_id" to flags.unityInterstitialPlacementId,
        "admob_native_unit_ids" to flags.admobNativeUnitIds,
        "native_home_enabled" to flags.nativeHomeEnabled,
        "native_language_1_enabled" to flags.nativeLanguage1Enabled,
        "admob_native_language_1_unit_ids" to flags.admobNativeLanguage1UnitIds,
        "native_language_2_enabled" to flags.nativeLanguage2Enabled,
        "admob_native_language_2_unit_ids" to flags.admobNativeLanguage2UnitIds,
        "native_onboarding_full_enabled" to flags.nativeOnboardingFullEnabled,
        "admob_native_onboarding_unit_ids" to flags.admobNativeOnboardingUnitIds,
        "banner_habit_detail_enabled" to flags.bannerHabitDetailEnabled,
        "admob_banner_habit_detail_unit_ids" to flags.admobBannerHabitDetailUnitIds,
        "native_home_reload_gap_sec" to flags.nativeHomeReloadGapSec,
        "ad_load_timeout_ms" to flags.adLoadTimeoutMs,
        "paywall_enabled" to flags.paywallEnabled,
        "free_habit_limit" to flags.freeHabitLimit,
        "paywall_show_onboarding_offer" to flags.paywallShowOnboardingOffer,
        "paywall_soft_prompt_after_checkins" to flags.paywallSoftPromptAfterCheckins,
        "paywall_experiment_variant" to flags.paywallExperimentVariant,
        "paywall_default_plan" to flags.paywallDefaultPlan,
        "paywall_annual_price" to flags.paywallAnnualPrice,
        "paywall_weekly_price" to flags.paywallWeeklyPrice,
        "onboarding_steps_enabled" to flags.onboardingStepsEnabled,
    )

    fun mergeDefaults(cached: Map<String, String>): Map<String, Any> {
        val defaults = defaultsMap()
        return defaults.mapValues { (key, fallback) ->
            val cachedValue = cached[key]?.trim()
            when {
                cachedValue.isNullOrEmpty() -> fallback
                fallback is Boolean -> cachedValue.lowercase().toBooleanStrictOrNull() ?: fallback
                fallback is Long -> cachedValue.toLongOrNull() ?: fallback
                else -> cachedValue
            }
        }
    }

    fun fromLookup(lookup: (String) -> String?): AppFlags {
        val d = AppFlags.defaults
        fun bool(key: String, fallback: Boolean): Boolean =
            lookup(key)?.trim()?.lowercase()?.let {
                when (it) {
                    "true" -> true
                    "false" -> false
                    else -> null
                }
            } ?: fallback

        fun long(key: String, fallback: Long): Long =
            lookup(key)?.trim()?.toLongOrNull() ?: fallback

        fun string(key: String, fallback: String): String =
            lookup(key)?.takeIf { it.isNotBlank() } ?: fallback

        return AppFlags(
            adsEnabled = bool("ads_enabled", d.adsEnabled),
            interstitialOpenEnabled = bool("interstitial_open_enabled", d.interstitialOpenEnabled),
            interstitialInAppEnabled = bool("interstitial_inapp_enabled", d.interstitialInAppEnabled),
            appOpenEnabled = bool("app_open_enabled", d.appOpenEnabled),
            rewardedEnabled = bool("rewarded_enabled", d.rewardedEnabled),
            interstitialOnFirstLaunch = bool("interstitial_on_first_launch", d.interstitialOnFirstLaunch),
            interstitialOpenMinIntervalSec = long(
                "interstitial_open_min_interval_sec",
                d.interstitialOpenMinIntervalSec,
            ).coerceAtLeast(0L),
            interAdGapSec = long("inter_ad_gap_sec", d.interAdGapSec).coerceIn(0L, 3600L),
            openAdGapSec = long("open_ad_gap_sec", d.openAdGapSec).coerceIn(0L, 3600L),
            openAdInterAdGapSec = long("open_ad_inter_ad_gap_sec", d.openAdInterAdGapSec).coerceIn(0L, 3600L),
            interstitialPreloadBufferSize = long(
                "interstitial_preload_buffer_size",
                d.interstitialPreloadBufferSize,
            ).coerceIn(1L, 5L),
            adNetworkPriority = string("ad_network_priority", d.adNetworkPriority),
            admobInterstitialUnitId = lookup("admob_interstitial_unit_id")?.trim() ?: d.admobInterstitialUnitId,
            admobAppOpenUnitId = lookup("admob_app_open_unit_id")?.trim() ?: d.admobAppOpenUnitId,
            admobRewardedUnitId = lookup("admob_rewarded_unit_id")?.trim() ?: d.admobRewardedUnitId,
            unityGameId = lookup("unity_game_id")?.trim() ?: d.unityGameId,
            unityInterstitialPlacementId = lookup("unity_interstitial_placement_id")?.trim()
                ?: d.unityInterstitialPlacementId,
            admobNativeUnitIds = lookup("admob_native_unit_ids")?.trim() ?: d.admobNativeUnitIds,
            nativeHomeEnabled = bool("native_home_enabled", d.nativeHomeEnabled),
            nativeLanguage1Enabled = bool("native_language_1_enabled", d.nativeLanguage1Enabled),
            admobNativeLanguage1UnitIds = lookup("admob_native_language_1_unit_ids")?.trim()
                ?: d.admobNativeLanguage1UnitIds,
            nativeLanguage2Enabled = bool("native_language_2_enabled", d.nativeLanguage2Enabled),
            admobNativeLanguage2UnitIds = lookup("admob_native_language_2_unit_ids")?.trim()
                ?: d.admobNativeLanguage2UnitIds,
            nativeOnboardingFullEnabled = bool("native_onboarding_full_enabled", d.nativeOnboardingFullEnabled),
            admobNativeOnboardingUnitIds = lookup("admob_native_onboarding_unit_ids")?.trim()
                ?: d.admobNativeOnboardingUnitIds,
            bannerHabitDetailEnabled = bool("banner_habit_detail_enabled", d.bannerHabitDetailEnabled),
            admobBannerHabitDetailUnitIds = lookup("admob_banner_habit_detail_unit_ids")?.trim()
                ?: d.admobBannerHabitDetailUnitIds,
            nativeHomeReloadGapSec = long(
                "native_home_reload_gap_sec",
                d.nativeHomeReloadGapSec,
            ).coerceIn(0L, 600L),
            adLoadTimeoutMs = long(
                "ad_load_timeout_ms",
                d.adLoadTimeoutMs,
            ).coerceIn(1000L, 15_000L),
            paywallEnabled = bool("paywall_enabled", d.paywallEnabled),
            freeHabitLimit = long("free_habit_limit", d.freeHabitLimit).coerceAtLeast(1L),
            paywallShowOnboardingOffer = bool("paywall_show_onboarding_offer", d.paywallShowOnboardingOffer),
            paywallSoftPromptAfterCheckins = long(
                "paywall_soft_prompt_after_checkins",
                d.paywallSoftPromptAfterCheckins,
            ).coerceAtLeast(0L),
            paywallExperimentVariant = string("paywall_experiment_variant", d.paywallExperimentVariant),
            paywallDefaultPlan = string("paywall_default_plan", d.paywallDefaultPlan),
            paywallAnnualPrice = string("paywall_annual_price", d.paywallAnnualPrice),
            paywallWeeklyPrice = string("paywall_weekly_price", d.paywallWeeklyPrice),
            onboardingStepsEnabled = string("onboarding_steps_enabled", d.onboardingStepsEnabled),
        )
    }
}
