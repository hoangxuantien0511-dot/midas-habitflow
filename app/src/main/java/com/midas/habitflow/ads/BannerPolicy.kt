package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags

enum class BannerPlacement(val id: String) {
    HOME("home_banner"),
    INSIGHTS("insights_banner"),
}

sealed interface BannerDecision {
    data object Show : BannerDecision
    data class Hide(val reason: String) : BannerDecision
}

object BannerPolicy {
    fun decide(
        placement: BannerPlacement,
        flags: AppFlags,
        premium: Boolean,
        consent: AdConsentStatus,
        online: Boolean,
    ): BannerDecision {
        if (premium || !flags.paywallEnabled) return BannerDecision.Hide("premium")
        if (!flags.adsEnabled) return BannerDecision.Hide("disabled")
        val enabled = when (placement) {
            BannerPlacement.HOME -> flags.bannerHomeEnabled
            BannerPlacement.INSIGHTS -> flags.bannerInsightsEnabled
        }
        if (!enabled) return BannerDecision.Hide("disabled")
        when (consent) {
            AdConsentStatus.ALLOWED -> Unit
            AdConsentStatus.DENIED, AdConsentStatus.FAILED -> return BannerDecision.Hide("consent")
            AdConsentStatus.NOT_STARTED, AdConsentStatus.UPDATING -> return BannerDecision.Hide("consent_pending")
        }
        if (!online) return BannerDecision.Hide("offline")
        return BannerDecision.Show
    }
}
