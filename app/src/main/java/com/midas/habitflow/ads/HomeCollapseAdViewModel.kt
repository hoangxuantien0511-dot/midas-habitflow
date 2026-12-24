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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface HomeCollapseAdState {
    data object Hidden : HomeCollapseAdState
    data object Loading : HomeCollapseAdState
    data class Large(val ad: NativeAd) : HomeCollapseAdState
    data class Small(val ad: NativeAd) : HomeCollapseAdState
}

private data class CollapseSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
)

/**
 * Native collapsible on Home: opens large over the bottom of the screen, collapses into the strip
 * docked below the bottom navigation. Mirrors Mixora's NativeCollapseAd, driven by Compose state.
 * The strip is hosted by the tab scaffold, so switching tabs keeps the same ad alive; only leaving
 * the tabbed scaffold or backgrounding the app tears it down.
 */
@HiltViewModel
class HomeCollapseAdViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val nativeAdSource: NativeAdSource,
) : ViewModel() {
    private val snapshot = MutableStateFlow(CollapseSnapshot())
    private var visible = false
    private var loading = false
    private var skipLoggedReason: String? = null
    private var loadJob: Job? = null
    private var reloadTimerJob: Job? = null

    private val _state = MutableStateFlow<HomeCollapseAdState>(HomeCollapseAdState.Hidden)
    val state: StateFlow<HomeCollapseAdState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
            ) { flags, premium, consent ->
                CollapseSnapshot(flags, premium, consent)
            }.collect { latest ->
                snapshot.value = latest
                reconcile()
            }
        }
    }

    fun onHomeVisible() {
        visible = true
        reconcile()
    }

    fun onHomeHidden() {
        visible = false
        teardown()
    }

    fun collapse() {
        val large = _state.value as? HomeCollapseAdState.Large ?: return
        _state.value = HomeCollapseAdState.Small(large.ad)
    }

    override fun onCleared() {
        teardown()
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
            teardown()
            return
        }
        if (!visible) return
        if (loading || _state.value !is HomeCollapseAdState.Hidden) return
        skipLoggedReason = null
        startLoad(current.flags, reload = false)
    }

    private fun startLoad(flags: AppFlags, reload: Boolean) {
        reloadTimerJob?.cancel()
        reloadTimerJob = null
        loading = true
        _state.value = HomeCollapseAdState.Loading
        val unitIds = AdUnitCatalog.nativeUnitIds(flags)
        val unitSource = AdUnitCatalog.unitSource(flags.admobNativeUnitIds)
        val startedAt = adClock.nowMs()
        var lastIndex = 0
        loadJob = viewModelScope.launch {
            val result = withTimeoutOrNull(flags.adLoadTimeoutMs) {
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
            val latencyMs = (adClock.nowMs() - startedAt).coerceAtLeast(0L)
            if (result != null && result.isSuccess) {
                if (reload) {
                    val remaining = MIN_RELOAD_SHIMMER_MS - latencyMs
                    if (remaining > 0) delay(remaining)
                    if (!loading) return@launch
                }
                loading = false
                _state.value = HomeCollapseAdState.Large(result.getOrThrow())
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(lastIndex, unitSource) + mapOf(
                            "latency_ms" to latencyMs,
                        ),
                    )
                )
            } else {
                loading = false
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
                _state.value = HomeCollapseAdState.Hidden
            }
            scheduleReload(flags)
        }
    }

    private fun scheduleReload(flags: AppFlags) {
        reloadTimerJob?.cancel()
        reloadTimerJob = null
        val gapMs = flags.nativeHomeReloadGapSec * 1000L
        if (gapMs <= 0L) return
        reloadTimerJob = viewModelScope.launch {
            delay(gapMs)
            reloadTimerJob = null
            if (visible && !loading) reloadCurrent()
        }
    }

    private fun reloadCurrent() {
        destroyCurrentAd()
        startLoad(snapshot.value.flags, reload = true)
    }

    private fun teardown() {
        reloadTimerJob?.cancel()
        reloadTimerJob = null
        loadJob?.cancel()
        loadJob = null
        loading = false
        destroyCurrentAd()
        _state.value = HomeCollapseAdState.Hidden
    }

    private fun destroyCurrentAd() {
        when (val current = _state.value) {
            is HomeCollapseAdState.Large -> runCatching { current.ad.destroy() }
            is HomeCollapseAdState.Small -> runCatching { current.ad.destroy() }
            else -> Unit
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
        const val PLACEMENT_ID = "home_collapse"
        const val NETWORK = "admob"
        const val MIN_RELOAD_SHIMMER_MS = 1_200L
        private const val REASON_CONSENT_PENDING = "consent_pending"
    }
}
