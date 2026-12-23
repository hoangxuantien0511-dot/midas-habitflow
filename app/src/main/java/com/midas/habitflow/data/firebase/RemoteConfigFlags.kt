package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.model.AppFlags

object RemoteConfigFlags {
    fun defaultsMap(flags: AppFlags = AppFlags.defaults): Map<String, Any> = mapOf(
        "ads_enabled" to flags.adsEnabled,
        "interstitial_open_enabled" to flags.interstitialOpenEnabled,
        "interstitial_on_first_launch" to flags.interstitialOnFirstLaunch,
        "interstitial_open_min_interval_sec" to flags.interstitialOpenMinIntervalSec,
        "interstitial_preload_buffer_size" to flags.interstitialPreloadBufferSize,
        "ad_network_priority" to flags.adNetworkPriority,
        "admob_interstitial_unit_id" to flags.admobInterstitialUnitId,
        "unity_game_id" to flags.unityGameId,
        "unity_interstitial_placement_id" to flags.unityInterstitialPlacementId,
        "admob_banner_unit_ids" to flags.admobBannerUnitIds,
        "admob_native_unit_ids" to flags.admobNativeUnitIds,
        "banner_home_enabled" to flags.bannerHomeEnabled,
        "banner_insights_enabled" to flags.bannerInsightsEnabled,
        "native_insights_enabled" to flags.nativeInsightsEnabled,
        "banner_refresh_interval_sec" to flags.bannerRefreshIntervalSec,
        "banner_fail_timeout_ms" to flags.bannerFailTimeoutMs,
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
            interstitialOnFirstLaunch = bool("interstitial_on_first_launch", d.interstitialOnFirstLaunch),
            interstitialOpenMinIntervalSec = long(
                "interstitial_open_min_interval_sec",
                d.interstitialOpenMinIntervalSec,
            ).coerceAtLeast(0L),
            interstitialPreloadBufferSize = long(
                "interstitial_preload_buffer_size",
                d.interstitialPreloadBufferSize,
            ).coerceIn(1L, 5L),
            adNetworkPriority = string("ad_network_priority", d.adNetworkPriority),
            admobInterstitialUnitId = lookup("admob_interstitial_unit_id")?.trim() ?: d.admobInterstitialUnitId,
            unityGameId = lookup("unity_game_id")?.trim() ?: d.unityGameId,
            unityInterstitialPlacementId = lookup("unity_interstitial_placement_id")?.trim()
                ?: d.unityInterstitialPlacementId,
            admobBannerUnitIds = lookup("admob_banner_unit_ids")?.trim() ?: d.admobBannerUnitIds,
            admobNativeUnitIds = lookup("admob_native_unit_ids")?.trim() ?: d.admobNativeUnitIds,
            bannerHomeEnabled = bool("banner_home_enabled", d.bannerHomeEnabled),
            bannerInsightsEnabled = bool("banner_insights_enabled", d.bannerInsightsEnabled),
            nativeInsightsEnabled = bool("native_insights_enabled", d.nativeInsightsEnabled),
            bannerRefreshIntervalSec = long(
                "banner_refresh_interval_sec",
                d.bannerRefreshIntervalSec,
            ).coerceIn(30L, 600L),
            bannerFailTimeoutMs = long(
                "banner_fail_timeout_ms",
                d.bannerFailTimeoutMs,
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
