package com.midas.habitflow.domain.model

data class AppFlags(
    val adsEnabled: Boolean = true,
    val interstitialOpenEnabled: Boolean = true,
    val interstitialOnFirstLaunch: Boolean = true,
    val interstitialOpenMinIntervalSec: Long = 0,
    val interstitialPreloadBufferSize: Long = 2,
    val adNetworkPriority: String = "admob",
    val admobInterstitialUnitId: String = "",
    val unityGameId: String = "",
    val unityInterstitialPlacementId: String = "",
    val admobBannerUnitIds: String = "",
    val admobNativeUnitIds: String = "",
    val bannerHomeEnabled: Boolean = true,
    val bannerInsightsEnabled: Boolean = true,
    val nativeInsightsEnabled: Boolean = true,
    val bannerRefreshIntervalSec: Long = 60,
    val bannerFailTimeoutMs: Long = 5000,
    val paywallEnabled: Boolean = true,
    val freeHabitLimit: Long = 3,
    val paywallShowOnboardingOffer: Boolean = false,
    val paywallSoftPromptAfterCheckins: Long = 0,
    val paywallExperimentVariant: String = "control",
    val paywallDefaultPlan: String = "annual",
    val paywallAnnualPrice: String = "$29.99/year",
    val paywallWeeklyPrice: String = "$4.99/week",
    val onboardingStepsEnabled: String = "goal,habits,ready",
) {
    companion object {
        val defaults: AppFlags = AppFlags()
    }
}
