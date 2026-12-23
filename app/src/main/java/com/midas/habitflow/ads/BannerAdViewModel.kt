package com.midas.habitflow.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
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
import java.lang.ref.WeakReference
import javax.inject.Inject

private data class BannerSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
    val placement: BannerPlacement? = null,
)

@HiltViewModel
class BannerAdViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val gmaBannerSource: GmaBannerSource,
) : ViewModel() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val placementFlow = MutableStateFlow<BannerPlacement?>(null)
    private val widthDpFlow = MutableStateFlow(MIN_WIDTH_DP)
    private val snapshot = MutableStateFlow(BannerSnapshot())

    private var resumed = false
    private var activityRef: WeakReference<Activity>? = null
    private var loading = false
    private var loaded = false
    private var failedAttempts = 0
    private var skipLoggedReason: String? = null
    private var loadJob: Job? = null
    private var timerJob: Job? = null

    private val _adView = MutableStateFlow<AdView?>(null)
    val adView: StateFlow<AdView?> = _adView.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
                placementFlow,
            ) { flags, premium, consent, placement ->
                BannerSnapshot(flags, premium, consent, placement)
            }.collect { latest ->
                snapshot.value = latest
                reconcile()
            }
        }
    }

    fun configure(placement: BannerPlacement, widthDp: Int) {
        val newWidth = widthDp.coerceAtLeast(MIN_WIDTH_DP)
        if (placementFlow.value == placement && widthDpFlow.value == newWidth) return
        val widthChanged = widthDpFlow.value != newWidth
        placementFlow.value = placement
        widthDpFlow.value = newWidth
        if (widthChanged && (loaded || loading)) tearDown()
        reconcile()
    }

    fun onResume(activity: Activity?) {
        if (activity != null) activityRef = WeakReference(activity)
        resumed = true
        failedAttempts = 0
        reconcile()
    }

    fun onPause() {
        resumed = false
        tearDown()
    }

    fun onScreenDisposed() {
        resumed = false
        tearDown()
    }

    private fun reconcile() {
        val current = snapshot.value
        val placement = current.placement ?: return
        val decision = BannerPolicy.decide(
            placement = placement,
            flags = current.flags,
            premium = current.premium,
            consent = current.consent,
            online = networkStatus.isOnline(),
        )
        if (decision is BannerDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(placement, decision.reason)
            tearDown()
            return
        }
        if (!resumed || loaded || loading) return
        val activity = activityRef?.get() ?: return
        skipLoggedReason = null
        startLoad(activity, placement, current.flags)
    }

    private fun startLoad(activity: Activity, placement: BannerPlacement, flags: AppFlags) {
        loading = true
        val unitIds = AdUnitCatalog.bannerUnitIds(flags)
        val unitSource = AdUnitCatalog.unitSource(flags.admobBannerUnitIds)
        val widthDp = widthDpFlow.value
        val startedAt = adClock.nowMs()
        var lastIndex = 0
        loadJob = viewModelScope.launch {
            val result = withTimeoutOrNull(flags.bannerFailTimeoutMs) {
                AdWaterfall.load(unitIds) { unitId, index ->
                    lastIndex = index
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_requested",
                            params = adParams(placement.id, index, unitSource),
                        )
                    )
                    gmaBannerSource.load(
                        activity = activity,
                        unitId = unitId,
                        widthDp = widthDp,
                        events = bannerEvents(placement, index, unitSource),
                    )
                }
            }
            if (!loading) return@launch
            loading = false
            if (result != null && result.isSuccess) {
                loaded = true
                failedAttempts = 0
                _adView.value = result.getOrThrow()
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(placement.id, lastIndex, unitSource) + mapOf(
                            "latency_ms" to (adClock.nowMs() - startedAt).coerceAtLeast(0L),
                        ),
                    )
                )
                scheduleReload(placement, flags.bannerRefreshIntervalSec)
            } else {
                val failure = result?.exceptionOrNull() as? AdAttemptFailure
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_failed",
                        params = adParams(placement.id, lastIndex, unitSource) + mapOf(
                            "stage" to if (result == null) "timeout" else (failure?.stage ?: "load"),
                            "error_code" to if (result == null) "timeout" else (failure?.errorCode ?: "unknown"),
                        ),
                    )
                )
                scheduleRetry()
            }
        }
    }

    private fun scheduleReload(placement: BannerPlacement, intervalSec: Long) {
        timerJob?.cancel()
        if (intervalSec <= 0) return
        timerJob = viewModelScope.launch {
            delay(intervalSec * 1000L)
            if (!resumed || loading) return@launch
            if (placementFlow.value != placement) return@launch
            releaseCurrentView()
            reconcile()
        }
    }

    private fun scheduleRetry() {
        failedAttempts++
        if (failedAttempts > MAX_RETRIES) return
        val delayMs = RETRY_DELAYS_MS[(failedAttempts - 1).coerceAtMost(RETRY_DELAYS_MS.lastIndex)]
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            delay(delayMs)
            if (resumed && !loading && !loaded) reconcile()
        }
    }

    private fun releaseCurrentView() {
        val view = _adView.value
        _adView.value = null
        loaded = false
        if (view != null) mainHandler.post { runCatching { view.destroy() } }
    }

    private fun tearDown() {
        loadJob?.cancel()
        loadJob = null
        timerJob?.cancel()
        timerJob = null
        loading = false
        failedAttempts = 0
        releaseCurrentView()
    }

    private fun logSkipOnce(placement: BannerPlacement, reason: String) {
        if (skipLoggedReason == reason) return
        skipLoggedReason = reason
        analyticsTracker.track(
            AnalyticsEvent(
                name = "ad_skipped",
                params = mapOf(
                    "ad_format" to AD_FORMAT,
                    "placement" to placement.id,
                    "network" to NETWORK,
                    "reason" to reason,
                ),
            )
        )
    }

    private fun bannerEvents(
        placement: BannerPlacement,
        unitIndex: Int,
        unitSource: String,
    ): BannerAdEvents = object : BannerAdEvents {
        override fun onImpression() {
            analyticsTracker.track(
                AnalyticsEvent("ad_impression", adParams(placement.id, unitIndex, unitSource))
            )
        }

        override fun onClicked() {
            analyticsTracker.track(
                AnalyticsEvent("ad_clicked", adParams(placement.id, unitIndex, unitSource))
            )
        }

        override fun onPaid(value: AdValue) {
            analyticsTracker.track(
                AnalyticsEvent(
                    "ad_paid",
                    adParams(placement.id, unitIndex, unitSource) + mapOf(
                        "value_micros" to value.valueMicros,
                        "currency" to value.currencyCode,
                    ),
                )
            )
        }
    }

    private fun adParams(
        placement: String,
        unitIndex: Int,
        unitSource: String,
    ): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to placement,
        "network" to NETWORK,
        "unit_index" to unitIndex,
        "unit_source" to unitSource,
    )

    companion object {
        const val MIN_WIDTH_DP = 320
        const val MAX_RETRIES = 3
        const val AD_FORMAT = "banner"
        const val NETWORK = "admob"
        private const val REASON_CONSENT_PENDING = "consent_pending"
        private val RETRY_DELAYS_MS = longArrayOf(5_000L, 15_000L, 30_000L)
    }
}
