package com.midas.habitflow.domain.model

data class AppFlags(
    val adsEnabled: Boolean = true,
    val interstitialOpenEnabled: Boolean = true,
    val interstitialInAppEnabled: Boolean = true,
    val appOpenEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val interstitialOnFirstLaunch: Boolean = true,
    val interstitialOpenMinIntervalSec: Long = 0,
    val interAdGapSec: Long = 30,
    val openAdGapSec: Long = 7,
    val openAdInterAdGapSec: Long = 7,
    val interstitialPreloadBufferSize: Long = 2,
    val adNetworkPriority: String = "admob",
    val admobInterstitialUnitId: String = "",
    val admobAppOpenUnitId: String = "",
    val admobRewardedUnitId: String = "",
    val unityGameId: String = "",
    val unityInterstitialPlacementId: String = "",
    val admobNativeUnitIds: String = "",
    val nativeHomeEnabled: Boolean = true,
    val nativeHomeReloadGapSec: Long = 0,
    val adLoadTimeoutMs: Long = 5000,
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
