package com.midas.habitflow.ads

import android.app.Activity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.midas.habitflow.core.findActivity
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.WeakReference
import javax.inject.Inject
import kotlin.coroutines.resume

sealed interface HabitDetailBannerState {
    data object Hidden : HabitDetailBannerState
    data object Loading : HabitDetailBannerState
    data class Ready(val adView: AdView) : HabitDetailBannerState
}

private data class BannerSnapshot(
    val flags: AppFlags = AppFlags.defaults,
    val premium: Boolean = false,
    val consent: AdConsentStatus = AdConsentStatus.NOT_STARTED,
)

/**
 * Anchored adaptive banner docked at the bottom of Habit Detail screen (controlled by
 * `banner_habit_detail_enabled` + `admob_banner_habit_detail_unit_ids` waterfall).
 */
@HiltViewModel
class HabitDetailBannerViewModel @Inject constructor(
    featureFlagRepository: FeatureFlagRepository,
    paywallRepository: PaywallRepository,
    private val consentGate: AdConsentGate,
    private val networkStatus: NetworkStatus,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
) : ViewModel() {
    private val snapshot = MutableStateFlow(BannerSnapshot())
    private var activityRef: WeakReference<Activity>? = null
    private var loading = false
    private var skipLoggedReason: String? = null
    private var loadJob: Job? = null

    private val _state = MutableStateFlow<HabitDetailBannerState>(HabitDetailBannerState.Hidden)
    val state: StateFlow<HabitDetailBannerState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                featureFlagRepository.flags,
                paywallRepository.premium,
                consentGate.status,
            ) { flags, premium, consent ->
                BannerSnapshot(flags, premium, consent)
            }.collect { latest ->
                snapshot.value = latest
                reconcile()
            }
        }
    }

    fun onVisible(activity: Activity) {
        activityRef = WeakReference(activity)
        reconcile()
    }

    fun onHidden() {
        activityRef = null
        teardown()
    }

    override fun onCleared() {
        activityRef = null
        teardown()
    }

    private fun reconcile() {
        val current = snapshot.value
        val decision = NativeAdPolicy.decide(
            flags = current.flags,
            premium = current.premium,
            placementEnabled = current.flags.bannerHabitDetailEnabled,
            consent = current.consent,
            online = networkStatus.isOnline(),
        )
        if (decision is NativeAdDecision.Hide) {
            if (decision.reason != REASON_CONSENT_PENDING) logSkipOnce(decision.reason)
            teardown()
            return
        }
        val activity = activityRef?.get() ?: return
        if (loading || _state.value is HabitDetailBannerState.Ready) return
        skipLoggedReason = null
        startLoad(activity, current.flags)
    }

    private fun startLoad(activity: Activity, flags: AppFlags) {
        if (!MobileAds.isInitialized) {
            logSkipOnce("sdk_not_initialized")
            return
        }
        loading = true
        _state.value = HabitDetailBannerState.Loading
        val csv = flags.admobBannerHabitDetailUnitIds
        val unitIds = AdUnitCatalog.bannerHabitDetailUnitIds(flags)
        val unitSource = AdUnitCatalog.unitSource(csv)
        val widthDp = (activity.resources.displayMetrics.widthPixels / activity.resources.displayMetrics.density)
            .toInt()
            .coerceAtLeast(320)
        val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp)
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
                    loadSingleBanner(activity, unitId, adSize, index, unitSource, lastTier)
                }
            }
            if (!loading) {
                result?.getOrNull()?.destroy()
                return@launch
            }
            loading = false
            val latencyMs = (adClock.nowMs() - startedAt).coerceAtLeast(0L)
            if (result != null && result.isSuccess) {
                _state.value = HabitDetailBannerState.Ready(result.getOrThrow())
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
                _state.value = HabitDetailBannerState.Hidden
            }
        }
    }

    private suspend fun loadSingleBanner(
        activity: Activity,
        unitId: String,
        adSize: AdSize,
        unitIndex: Int,
        unitSource: String,
        floorTier: String,
    ): Result<AdView> = suspendCancellableCoroutine { cont ->
        val adView = AdView(activity)
        cont.invokeOnCancellation {
            activity.runOnUiThread { runCatching { adView.destroy() } }
        }
        val request = BannerAdRequest.Builder(unitId, adSize).build()
        adView.loadAd(
            request,
            object : AdLoadCallback<BannerAd> {
                override fun onAdLoaded(ad: BannerAd) {
                    ad.adEventCallback = object : BannerAdEventCallback {
                        override fun onAdImpression() {
                            analyticsTracker.track(
                                AnalyticsEvent("ad_impression", adParams(unitIndex, unitSource, floorTier))
                            )
                        }

                        override fun onAdClicked() {
                            analyticsTracker.track(
                                AnalyticsEvent("ad_clicked", adParams(unitIndex, unitSource, floorTier))
                            )
                        }

                        override fun onAdPaid(value: AdValue) {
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
                    if (cont.isActive) {
                        cont.resume(Result.success(adView))
                    } else {
                        activity.runOnUiThread { runCatching { adView.destroy() } }
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    activity.runOnUiThread { runCatching { adView.destroy() } }
                    if (cont.isActive) {
                        cont.resume(Result.failure(AdAttemptFailure("load", adError.code.value.toString())))
                    }
                }
            },
        )
    }

    private fun teardown() {
        loadJob?.cancel()
        loadJob = null
        loading = false
        val current = _state.value
        if (current is HabitDetailBannerState.Ready) {
            runCatching { current.adView.destroy() }
        }
        _state.value = HabitDetailBannerState.Hidden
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

    private fun adParams(unitIndex: Int, unitSource: String, floorTier: String): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to PLACEMENT_ID,
        "network" to NETWORK,
        "unit_index" to unitIndex,
        "unit_source" to unitSource,
        "floor_tier" to floorTier,
    )

    companion object {
        const val AD_FORMAT = "banner"
        const val PLACEMENT_ID = "habit_detail_banner"
        const val NETWORK = "admob"
        private const val REASON_CONSENT_PENDING = "consent_pending"
    }
}

@Composable
fun HabitDetailBannerSlot(
    modifier: Modifier = Modifier,
    viewModel: HabitDetailBannerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = rememberAdPalette()

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> context.findActivity()?.let(viewModel::onVisible)
                Lifecycle.Event.ON_PAUSE -> viewModel.onHidden()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            context.findActivity()?.let(viewModel::onVisible)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onHidden()
        }
    }

    when (val current = state) {
        HabitDetailBannerState.Hidden -> Unit
        HabitDetailBannerState.Loading -> {
            val transition = rememberInfiniteTransition(label = "detail_banner_shimmer")
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1_200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "detail_banner_shimmer_progress",
            )
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .border(0.5.dp, palette.border)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .drawWithCache {
                            val band = size.width * 0.7f
                            val x = -band + progress * (size.width + band)
                            val brush = Brush.linearGradient(
                                colors = listOf(palette.shimmerBase, palette.shimmerHi, palette.shimmerBase),
                                start = Offset(x, 0f),
                                end = Offset(x + band, 0f),
                            )
                            onDrawBehind { drawRect(brush) }
                        },
                )
            }
        }
        is HabitDetailBannerState.Ready -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .border(0.5.dp, palette.border)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                key(current.adView) {
                    AndroidView(
                        factory = { current.adView },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
