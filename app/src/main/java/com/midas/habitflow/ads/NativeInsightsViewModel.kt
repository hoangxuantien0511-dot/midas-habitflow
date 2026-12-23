package com.midas.habitflow.ads

import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface NativeInsightsState {
    data object Idle : NativeInsightsState
    data object Loading : NativeInsightsState
    data class Ready(val ad: NativeAd) : NativeInsightsState
    data object Failed : NativeInsightsState
}

private data class NativeSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
)

@HiltViewModel
class NativeInsightsViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val nativeAdSource: NativeAdSource,
) : ViewModel() {
    private val snapshot = MutableStateFlow(NativeSnapshot())
    private var resumed = false
    private var loading = false
    private var loadedAtMs: Long? = null
    private var skipLoggedReason: String? = null
    private var loadJob: Job? = null

    private val _state = MutableStateFlow<NativeInsightsState>(NativeInsightsState.Idle)
    val state: StateFlow<NativeInsightsState> = _state.asStateFlow()

    private val _decided = MutableStateFlow(false)
    val decided: StateFlow<Boolean> = _decided.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
            ) { flags, premium, consent ->
                NativeSnapshot(flags, premium, consent)
            }.collect { latest ->
                snapshot.value = latest
                reconcile()
            }
        }
    }

    fun onResume() {
        resumed = true
        reconcile()
    }

    fun onPause() {
        resumed = false
        cancelLoad()
    }

    fun onScreenDisposed() {
        resumed = false
        cancelLoad()
        loadedAtMs = null
        _state.value = NativeInsightsState.Idle
        _decided.value = false
    }

    private fun reconcile() {
        val current = snapshot.value
        val decision = NativeAdPolicy.decide(
            flags = current.flags,
            premium = current.premium,
            consent = current.consent,
            online = networkStatus.isOnline(),
        )
        if (decision is NativeAdDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(decision.reason)
            cancelLoad()
            loadedAtMs = null
            _state.value = NativeInsightsState.Idle
            _decided.value = true
            return
        }
        if (!resumed) return
        _decided.value = true
        val ready = _state.value as? NativeInsightsState.Ready
        if (ready != null) {
            val loadedAt = loadedAtMs ?: 0L
            if (adClock.nowMs() - loadedAt < TTL_MS) return
            loadedAtMs = null
            _state.value = NativeInsightsState.Loading
        }
        if (loading) return
        skipLoggedReason = null
        startLoad(current.flags)
    }

    private fun startLoad(flags: AppFlags) {
        loading = true
        _state.value = NativeInsightsState.Loading
        val unitIds = AdUnitCatalog.nativeUnitIds(flags)
        val unitSource = AdUnitCatalog.unitSource(flags.admobNativeUnitIds)
        val startedAt = adClock.nowMs()
        var lastIndex = 0
        loadJob = viewModelScope.launch {
            val result = withTimeoutOrNull(flags.bannerFailTimeoutMs) {
                AdWaterfall.load(unitIds) { unitId, index ->
                    lastIndex = index
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_requested",
                            params = adParams(index, unitSource),
                        )
                    )
                    nativeAdSource.load(unitId, nativeEvents(index, unitSource))
                }
            }
            if (!loading) return@launch
            loading = false
            if (result != null && result.isSuccess) {
                loadedAtMs = adClock.nowMs()
                _state.value = NativeInsightsState.Ready(result.getOrThrow())
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(lastIndex, unitSource) + mapOf(
                            "latency_ms" to (adClock.nowMs() - startedAt).coerceAtLeast(0L),
                        ),
                    )
                )
            } else {
                val failure = result?.exceptionOrNull() as? AdAttemptFailure
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_failed",
                        params = adParams(lastIndex, unitSource) + mapOf(
                            "stage" to if (result == null) "timeout" else (failure?.stage ?: "load"),
                            "error_code" to if (result == null) "timeout" else (failure?.errorCode ?: "unknown"),
                        ),
                    )
                )
                _state.value = NativeInsightsState.Failed
            }
        }
    }

    private fun cancelLoad() {
        loadJob?.cancel()
        loadJob = null
        loading = false
        if (_state.value is NativeInsightsState.Loading) {
            _state.value = NativeInsightsState.Idle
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

    private fun nativeEvents(unitIndex: Int, unitSource: String): NativeAdEvents = object : NativeAdEvents {
        override fun onImpression() {
            analyticsTracker.track(AnalyticsEvent("ad_impression", adParams(unitIndex, unitSource)))
        }

        override fun onClicked() {
            analyticsTracker.track(AnalyticsEvent("ad_clicked", adParams(unitIndex, unitSource)))
        }

        override fun onPaid(value: AdValue) {
            analyticsTracker.track(
                AnalyticsEvent(
                    "ad_paid",
                    adParams(unitIndex, unitSource) + mapOf(
                        "value_micros" to value.valueMicros,
                        "currency" to value.currencyCode,
                    ),
                )
            )
        }
    }

    private fun adParams(unitIndex: Int, unitSource: String): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to PLACEMENT_ID,
        "network" to NETWORK,
        "unit_index" to unitIndex,
        "unit_source" to unitSource,
    )

    companion object {
        const val AD_FORMAT = "native"
        const val PLACEMENT_ID = "insights_native"
        const val NETWORK = "admob"
        const val TTL_MS = 30L * 60L * 1000L
        private const val REASON_CONSENT_PENDING = "consent_pending"
    }
}
