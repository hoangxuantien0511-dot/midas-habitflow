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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface LanguageSlotState {
    data object Hidden : LanguageSlotState
    data object Loading : LanguageSlotState
    data class Ready(val ad: NativeAd, val floorTier: String) : LanguageSlotState
}

data class LanguageNativeAdUiState(
    val slot1: LanguageSlotState = LanguageSlotState.Hidden,
    val slot2: LanguageSlotState = LanguageSlotState.Hidden,
    val showClickSlot: Boolean = false,
)

private data class LanguageAdSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
)

/**
 * Dual native ad holder for the first-run Language screen, mirroring m15-dj's LanguageActivity:
 * - `language_native_1` (`LANGUAGE_1`) loads and shows immediately.
 * - `language_native_2` (`LANGUAGE_2`) preloads hidden in parallel.
 * - On the first tap on a language item ([onLanguageTapped]), swaps smoothly to `LANGUAGE_2`
 *   if it loaded; otherwise keeps `LANGUAGE_1` visible with no blank flash.
 * Both slots use high-floor -> normal waterfalls and log `floor_tier` (`high` | `normal` | `test`).
 */
@HiltViewModel
class LanguageNativeAdViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val nativeAdSource: NativeAdSource,
) : ViewModel() {
    private val snapshot = MutableStateFlow(LanguageAdSnapshot())
    private var active = false
    private var loading1 = false
    private var loading2 = false
    private var hasTappedLanguage = false
    private var skipLogged1: String? = null
    private var skipLogged2: String? = null
    private var job1: Job? = null
    private var job2: Job? = null

    private val _state = MutableStateFlow(LanguageNativeAdUiState())
    val state: StateFlow<LanguageNativeAdUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
            ) { flags, premium, consent ->
                LanguageAdSnapshot(flags, premium, consent)
            }.collect { latest ->
                snapshot.value = latest
                reconcile()
            }
        }
    }

    fun start() {
        active = true
        reconcile()
    }

    fun stop() {
        active = false
        teardownAll()
    }

    fun onLanguageTapped() {
        hasTappedLanguage = true
        updateSwapState()
    }

    override fun onCleared() {
        teardownAll()
    }

    private fun reconcile() {
        if (!active) return
        val current = snapshot.value
        val online = networkStatus.isOnline()

        reconcileSlot(
            placementId = PLACEMENT_1,
            enabled = current.flags.nativeLanguage1Enabled,
            csv = current.flags.admobNativeLanguage1UnitIds,
            unitIds = AdUnitCatalog.nativeLanguage1UnitIds(current.flags),
            flags = current.flags,
            premium = current.premium,
            consent = current.consent,
            online = online,
            isSlot1 = true,
        )
        reconcileSlot(
            placementId = PLACEMENT_2,
            enabled = current.flags.nativeLanguage2Enabled,
            csv = current.flags.admobNativeLanguage2UnitIds,
            unitIds = AdUnitCatalog.nativeLanguage2UnitIds(current.flags),
            flags = current.flags,
            premium = current.premium,
            consent = current.consent,
            online = online,
            isSlot1 = false,
        )
    }

    private fun reconcileSlot(
        placementId: String,
        enabled: Boolean,
        csv: String,
        unitIds: List<String>,
        flags: AppFlags,
        premium: Boolean,
        consent: AdConsentStatus,
        online: Boolean,
        isSlot1: Boolean,
    ) {
        val decision = NativeAdPolicy.decide(
            flags = flags,
            premium = premium,
            placementEnabled = enabled,
            consent = consent,
            online = online,
        )
        if (decision is NativeAdDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(placementId, decision.reason, isSlot1)
            teardownSlot(isSlot1)
            return
        }
        val isLoading = if (isSlot1) loading1 else loading2
        val slotState = if (isSlot1) _state.value.slot1 else _state.value.slot2
        if (isLoading || slotState is LanguageSlotState.Ready) return
        if (isSlot1) skipLogged1 = null else skipLogged2 = null
        startLoad(placementId, csv, unitIds, flags, isSlot1)
    }

    private fun startLoad(
        placementId: String,
        csv: String,
        unitIds: List<String>,
        flags: AppFlags,
        isSlot1: Boolean,
    ) {
        if (isSlot1) {
            loading1 = true
            _state.update { it.copy(slot1 = LanguageSlotState.Loading) }
        } else {
            loading2 = true
            _state.update { it.copy(slot2 = LanguageSlotState.Loading) }
        }
        val unitSource = AdUnitCatalog.unitSource(csv)
        val startedAt = adClock.nowMs()
        var lastIndex = 0
        var lastTier = AdUnitCatalog.floorTier(csv, 0, unitIds.size)
        val job = viewModelScope.launch {
            val result = withTimeoutOrNull(flags.adLoadTimeoutMs) {
                AdWaterfall.load(unitIds) { unitId, index ->
                    lastIndex = index
                    lastTier = AdUnitCatalog.floorTier(csv, index, unitIds.size)
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_requested",
                            params = adParams(placementId, index, unitSource, lastTier),
                        )
                    )
                    nativeAdSource.load(unitId, nativeEvents(placementId, index, unitSource, lastTier))
                }
            }
            val stillLoading = if (isSlot1) loading1 else loading2
            if (!stillLoading) return@launch
            if (isSlot1) loading1 = false else loading2 = false
            val latencyMs = (adClock.nowMs() - startedAt).coerceAtLeast(0L)
            if (result != null && result.isSuccess) {
                val ready = LanguageSlotState.Ready(result.getOrThrow(), lastTier)
                _state.update { if (isSlot1) it.copy(slot1 = ready) else it.copy(slot2 = ready) }
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(placementId, lastIndex, unitSource, lastTier) + mapOf(
                            "latency_ms" to latencyMs,
                        ),
                    )
                )
                updateSwapState()
            } else {
                val failure = result?.exceptionOrNull() as? AdAttemptFailure
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_failed",
                        params = adParams(placementId, lastIndex, unitSource, lastTier) + mapOf(
                            "stage" to if (result == null) "timeout" else (failure?.stage ?: "load"),
                            "error_code" to if (result == null) "timeout" else (failure?.errorCode ?: "unknown"),
                        ),
                    )
                )
                _state.update {
                    if (isSlot1) it.copy(slot1 = LanguageSlotState.Hidden) else it.copy(slot2 = LanguageSlotState.Hidden)
                }
                updateSwapState()
            }
        }
        if (isSlot1) job1 = job else job2 = job
    }

    private fun updateSwapState() {
        val current = _state.value
        val shouldSwap = hasTappedLanguage && current.slot2 is LanguageSlotState.Ready
        if (current.showClickSlot != shouldSwap) {
            _state.update { it.copy(showClickSlot = shouldSwap) }
        }
    }

    private fun teardownSlot(isSlot1: Boolean) {
        if (isSlot1) {
            job1?.cancel()
            job1 = null
            loading1 = false
            (_state.value.slot1 as? LanguageSlotState.Ready)?.ad?.destroy()
            _state.update { it.copy(slot1 = LanguageSlotState.Hidden) }
        } else {
            job2?.cancel()
            job2 = null
            loading2 = false
            (_state.value.slot2 as? LanguageSlotState.Ready)?.ad?.destroy()
            _state.update { it.copy(slot2 = LanguageSlotState.Hidden, showClickSlot = false) }
        }
    }

    private fun teardownAll() {
        teardownSlot(isSlot1 = true)
        teardownSlot(isSlot1 = false)
    }

    private fun logSkipOnce(placementId: String, reason: String, isSlot1: Boolean) {
        val last = if (isSlot1) skipLogged1 else skipLogged2
        if (last == reason) return
        if (isSlot1) skipLogged1 = reason else skipLogged2 = reason
        analyticsTracker.track(
            AnalyticsEvent(
                name = "ad_skipped",
                params = mapOf(
                    "ad_format" to AD_FORMAT,
                    "placement" to placementId,
                    "network" to NETWORK,
                    "reason" to reason,
                ),
            )
        )
    }

    private fun nativeEvents(
        placementId: String,
        unitIndex: Int,
        unitSource: String,
        floorTier: String,
    ): NativeAdEvents = object : NativeAdEvents {
        override fun onImpression() {
            analyticsTracker.track(AnalyticsEvent("ad_impression", adParams(placementId, unitIndex, unitSource, floorTier)))
        }

        override fun onClicked() {
            analyticsTracker.track(AnalyticsEvent("ad_clicked", adParams(placementId, unitIndex, unitSource, floorTier)))
        }

        override fun onPaid(value: AdValue) {
            analyticsTracker.track(
                AnalyticsEvent(
                    "ad_paid",
                    adParams(placementId, unitIndex, unitSource, floorTier) + mapOf(
                        "value_micros" to value.valueMicros,
                        "currency" to value.currencyCode,
                    ),
                )
            )
        }
    }

    private fun adParams(
        placementId: String,
        unitIndex: Int,
        unitSource: String,
        floorTier: String,
    ): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to placementId,
        "network" to NETWORK,
        "unit_index" to unitIndex,
        "unit_source" to unitSource,
        "floor_tier" to floorTier,
    )

    companion object {
        const val AD_FORMAT = "native"
        const val PLACEMENT_1 = "language_native_1"
        const val PLACEMENT_2 = "language_native_2"
        const val NETWORK = "admob"
        private const val REASON_CONSENT_PENDING = "consent_pending"
    }
}
