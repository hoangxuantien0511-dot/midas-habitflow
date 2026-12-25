package com.midas.habitflow.ads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface OnboardingFullAdState {
    data object Hidden : OnboardingFullAdState
    data class Showing(val ad: NativeAd, val floorTier: String) : OnboardingFullAdState
}

private data class OnbAdSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
)

/**
 * Full-screen native ad placed between onboarding step 2 (habits) and step 3 (ready), modeled
 * after m15-dj's OnboardingActivity + OnboardingAdFragment (native_onboarding_2). Preloads early
 * during onboarding using the high-floor -> normal waterfall (`admob_native_onboarding_unit_ids`).
 * If the ad isn't ready, disabled, premium, offline, or denied consent, the user proceeds straight
 * to step 3 without waiting.
 */
@HiltViewModel
class OnboardingFullNativeAdViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val nativeAdSource: NativeAdSource,
) : ViewModel() {
    private val snapshot = MutableStateFlow(OnbAdSnapshot())
    private var preloadedAd: NativeAd? = null
    private var preloadedFloorTier: String = "test"
    private var loading = false
    private var shownOnce = false
    private var skipLoggedReason: String? = null
    private var shownAtMs: Long = 0L
    private var loadJob: Job? = null

    private val _state = MutableStateFlow<OnboardingFullAdState>(OnboardingFullAdState.Hidden)
    val state: StateFlow<OnboardingFullAdState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
            ) { flags, premium, consent ->
                OnbAdSnapshot(flags, premium, consent)
            }.collect { latest ->
                snapshot.value = latest
                preloadIfEligible()
            }
        }
    }

    fun preloadIfEligible() {
        if (shownOnce || loading || preloadedAd != null || _state.value is OnboardingFullAdState.Showing) return
        val current = snapshot.value
        val decision = NativeAdPolicy.decide(
            flags = current.flags,
            premium = current.premium,
            placementEnabled = current.flags.nativeOnboardingFullEnabled,
            consent = current.consent,
            online = networkStatus.isOnline(),
        )
        if (decision is NativeAdDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(decision.reason)
            return
        }
        skipLoggedReason = null
        startPreload(current.flags)
    }

    /**
     * Shows the preloaded full-screen native ad if ready and eligible.
     * Returns true if the overlay is now showing (caller should wait for [dismiss] before advancing
     * to step 3); false if skipped so caller advances immediately.
     */
    fun tryShowBetweenSteps(): Boolean {
        if (shownOnce) return false
        val current = snapshot.value
        val decision = NativeAdPolicy.decide(
            flags = current.flags,
            premium = current.premium,
            placementEnabled = current.flags.nativeOnboardingFullEnabled,
            consent = current.consent,
            online = networkStatus.isOnline(),
        )
        if (decision is NativeAdDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(decision.reason)
            return false
        }
        val ad = preloadedAd ?: run {
            logSkipOnce("not_ready")
            return false
        }
        preloadedAd = null
        shownOnce = true
        shownAtMs = adClock.nowMs()
        _state.value = OnboardingFullAdState.Showing(ad, preloadedFloorTier)
        return true
    }

    fun dismiss() {
        val current = _state.value
        if (current is OnboardingFullAdState.Showing) {
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "ad_dismissed",
                    params = mapOf(
                        "ad_format" to AD_FORMAT,
                        "placement" to PLACEMENT_ID,
                        "network" to NETWORK,
                        "floor_tier" to current.floorTier,
                        "shown_duration_ms" to (adClock.nowMs() - shownAtMs).coerceAtLeast(0L),
                    ),
                )
            )
            runCatching { current.ad.destroy() }
        }
        _state.value = OnboardingFullAdState.Hidden
    }

    fun resetSession() {
        loadJob?.cancel()
        loadJob = null
        loading = false
        shownOnce = false
        skipLoggedReason = null
        preloadedAd?.let { runCatching { it.destroy() } }
        preloadedAd = null
        dismiss()
    }

    override fun onCleared() {
        loadJob?.cancel()
        loadJob = null
        preloadedAd?.let { runCatching { it.destroy() } }
        preloadedAd = null
        val current = _state.value
        if (current is OnboardingFullAdState.Showing) {
            runCatching { current.ad.destroy() }
        }
    }

    private fun startPreload(flags: AppFlags) {
        loading = true
        val csv = flags.admobNativeOnboardingUnitIds
        val unitIds = AdUnitCatalog.nativeOnboardingUnitIds(flags)
        val unitSource = AdUnitCatalog.unitSource(csv)
        val startedAt = adClock.nowMs()
        var lastIndex = 0
        var lastTier = AdUnitCatalog.floorTier(csv, 0, unitIds.size)
        loadJob = viewModelScope.launch {
            val result = withTimeoutOrNull(flags.adLoadTimeoutMs) {
                AdWaterfall.load(unitIds) { unitId, index ->
                    lastIndex = index
                    lastTier = AdUnitCatalog.floorTier(csv, index, unitIds.size)
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_requested",
                            params = adParams(index, unitSource, lastTier),
                        )
                    )
                    nativeAdSource.load(unitId, nativeEvents(index, unitSource, lastTier))
                }
            }
            if (!loading) return@launch
            loading = false
            val latencyMs = (adClock.nowMs() - startedAt).coerceAtLeast(0L)
            if (result != null && result.isSuccess) {
                preloadedAd = result.getOrThrow()
                preloadedFloorTier = lastTier
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(lastIndex, unitSource, lastTier) + mapOf(
                            "latency_ms" to latencyMs,
                        ),
                    )
                )
            } else {
                val failure = result?.exceptionOrNull() as? AdAttemptFailure
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_failed",
                        params = adParams(lastIndex, unitSource, lastTier) + mapOf(
                            "stage" to if (result == null) "timeout" else (failure?.stage ?: "load"),
                            "error_code" to if (result == null) "timeout" else (failure?.errorCode ?: "unknown"),
                        ),
                    )
                )
            }
        }
    }

    private fun logSkipOnce(reason: String) {
        if (skipLoggedReason == reason) return
        skipLoggedReason = reason
        analyticsTracker.track(
            AnalyticsEvent(
                name = "ad_skipped",
                params = mapOf(
                    "ad_format" to AD_FORMAT,
                    "placement" to PLACEMENT_ID,
                    "network" to NETWORK,
                    "reason" to reason,
                ),
            )
        )
    }

    private fun nativeEvents(
        unitIndex: Int,
        unitSource: String,
        floorTier: String,
    ): NativeAdEvents = object : NativeAdEvents {
        override fun onImpression() {
            analyticsTracker.track(AnalyticsEvent("ad_impression", adParams(unitIndex, unitSource, floorTier)))
        }

        override fun onClicked() {
            analyticsTracker.track(AnalyticsEvent("ad_clicked", adParams(unitIndex, unitSource, floorTier)))
        }

        override fun onPaid(value: AdValue) {
            analyticsTracker.track(
                AnalyticsEvent(
                    "ad_paid",
                    adParams(unitIndex, unitSource, floorTier) + mapOf(
                        "value_micros" to value.valueMicros,
                        "currency" to value.currencyCode,
                    ),
                )
            )
        }
    }

    private fun adParams(unitIndex: Int, unitSource: String, floorTier: String): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to PLACEMENT_ID,
        "network" to NETWORK,
        "unit_index" to unitIndex,
        "unit_source" to unitSource,
        "floor_tier" to floorTier,
    )

    companion object {
        const val AD_FORMAT = "native"
        const val PLACEMENT_ID = "onboarding_native_full"
        const val NETWORK = "admob"
        private const val REASON_CONSENT_PENDING = "consent_pending"
    }
}
