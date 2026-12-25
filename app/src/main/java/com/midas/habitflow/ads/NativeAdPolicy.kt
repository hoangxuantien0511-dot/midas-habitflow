package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags

sealed interface NativeAdDecision {
    data object Show : NativeAdDecision
    data class Hide(val reason: String) : NativeAdDecision
}

object NativeAdPolicy {
    fun decide(
        flags: AppFlags,
        premium: Boolean,
        consent: AdConsentStatus,
        online: Boolean,
    ): NativeAdDecision = decide(
        flags = flags,
        premium = premium,
        placementEnabled = flags.nativeHomeEnabled,
        consent = consent,
        online = online,
    )

    fun decide(
        flags: AppFlags,
        premium: Boolean,
        placementEnabled: Boolean,
        consent: AdConsentStatus,
        online: Boolean,
    ): NativeAdDecision {
        if (premium || !flags.paywallEnabled) return NativeAdDecision.Hide("premium")
        if (!flags.adsEnabled) return NativeAdDecision.Hide("disabled")
        if (!placementEnabled) return NativeAdDecision.Hide("disabled")
        when (consent) {
            AdConsentStatus.ALLOWED -> Unit
            AdConsentStatus.DENIED, AdConsentStatus.FAILED -> return NativeAdDecision.Hide("consent")
            AdConsentStatus.NOT_STARTED, AdConsentStatus.UPDATING -> return NativeAdDecision.Hide("consent_pending")
        }
        if (!online) return NativeAdDecision.Hide("offline")
        return NativeAdDecision.Show
    }
}
