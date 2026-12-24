package com.midas.habitflow.ads

import android.app.Activity
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class InAppAdRouter

sealed interface InAppInterstitialResult {
    data object Shown : InAppInterstitialResult
    data object NotReady : InAppInterstitialResult
    data class Skipped(val reason: String) : InAppInterstitialResult
}

/**
 * In-app interstitial shown at a natural pause point (closing the paywall without buying),
 * ported from Mixora's InterstitialAds IN_APP slot. The ad is preloaded in the background while
 * the user is on the paywall so the transition stays instant; if it is not ready we skip silently
 * and let the next resume preload it.
 */
@Singleton
class InAppInterstitialCoordinator @Inject constructor(
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val analyticsTracker: AnalyticsTracker,
    @InAppAdRouter private val adNetworkRouter: AdNetworkRouter,
    private val adClock: AdClock,
    private val networkStatus: NetworkStatus,
    private val consentGate: AdConsentGate,
    private val adGapGate: AdGapGate,
    private val appOpenAdCoordinator: AppOpenAdCoordinator,
) {
    private val loading = AtomicBoolean(false)

    @Volatile
    private var preloaded: InterstitialAdSource? = null

    fun preload(scope: CoroutineScope) {
        if (!loading.compareAndSet(false, true)) return
        scope.launch(Dispatchers.Main.immediate) {
            try {
                preloadIfNeeded()
            } finally {
                loading.set(false)
            }
        }
    }

    fun maybeShow(activity: Activity, scope: CoroutineScope) {
        if (!loading.compareAndSet(false, true)) return
        scope.launch(Dispatchers.Main.immediate) {
            try {
                val result = runShow(AndroidAdHost(activity))
                if (result is InAppInterstitialResult.NotReady) preloadIfNeeded()
            } finally {
                loading.set(false)
            }
        }
    }

    internal suspend fun preloadIfNeeded() {
        val flags = featureFlagRepository.flags.first()
        if (!canPreload(flags)) return
        if (preloaded != null) return
        val candidates = adNetworkRouter.candidates(flags)
        if (candidates.isEmpty()) return
        val priority = adNetworkRouter.priorityList(flags).joinToString(",")
        val deadline = adClock.nowMs() + LOAD_BUDGET_MS
        var attempt = 0
        for (source in candidates) {
            val remaining = deadline - adClock.nowMs()
            if (remaining <= 0) break
            val network = source.networkId
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "network_selected",
                    params = mapOf(
                        "network" to network,
                        "priority_list" to priority,
                        "fallback_attempt" to attempt,
                    ),
                )
            )
            attempt++
            analyticsTracker.track(adEvent("ad_requested", network))
            val started = adClock.nowMs()
            val result = try {
                withTimeoutOrNull(remaining) { source.load(flags) }
            } catch (e: CancellationException) {
                source.destroy()
                throw e
            } catch (e: Exception) {
                AdLoadResult.Failed("load", "exception")
            }
            if (result == AdLoadResult.Loaded) {
                preloaded = source
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams(network) + mapOf(
                            "latency_ms" to (adClock.nowMs() - started).coerceAtLeast(0L),
                        ),
                    )
                )
                return
            }
            if (result == null) {
                analyticsTracker.track(adFailed(network, "timeout"))
                source.destroy()
                continue
            }
            analyticsTracker.track(adFailed(network, (result as AdLoadResult.Failed).stage, result.errorCode))
            source.destroy()
        }
    }

    internal suspend fun runShow(host: AdHost): InAppInterstitialResult {
        val flags = featureFlagRepository.flags.first()
        if (paywallRepository.isPremium() || !flags.paywallEnabled) return skip("premium")
        if (!flags.adsEnabled || !flags.interstitialInAppEnabled) return skip("disabled")
        val source = preloaded
        if (source == null) {
            skip("not_ready")
            return InAppInterstitialResult.NotReady
        }
        if (!networkStatus.isOnline()) return skip("offline")
        if (!consentGate.awaitAllowed(0)) return skip("consent")
        if (!adGapGate.canShowInterstitial(flags.interAdGapSec * 1000L, flags.openAdInterAdGapSec * 1000L)) {
            return skip("gap")
        }
        if (!host.isReady()) return skip("not_resumed")
        if (!FullScreenGate.acquire(this)) return skip("busy")

        preloaded = null
        val network = source.networkId
        val showStarted = adClock.nowMs()
        var dismissed = false
        try {
            val events = object : AdShowEvents {
                override fun onImpression() {
                    analyticsTracker.track(adEvent("ad_impression", network))
                }

                override fun onClicked() {
                    analyticsTracker.track(adEvent("ad_clicked", network))
                    appOpenAdCoordinator.skipNextResume()
                }

                override fun onPaid(valueMicros: Long, currency: String) {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_paid",
                            params = adParams(network) + mapOf(
                                "value_micros" to valueMicros,
                                "currency" to currency,
                            ),
                        )
                    )
                }
            }
            val outcome = try {
                host.show(source, flags, events)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AdShowOutcome.Failed("show", "exception")
            }
            when (outcome) {
                AdShowOutcome.Dismissed -> {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_dismissed",
                            params = adParams(network) + mapOf(
                                "shown_duration_ms" to (adClock.nowMs() - showStarted).coerceAtLeast(0L),
                            ),
                        )
                    )
                    runCatching { adGapGate.recordInterstitialShown() }
                    dismissed = true
                }
                is AdShowOutcome.Failed -> {
                    analyticsTracker.track(adFailed(network, outcome.stage, outcome.errorCode))
                }
            }
        } finally {
            source.destroy()
            FullScreenGate.release(this)
        }
        return if (dismissed) InAppInterstitialResult.Shown else InAppInterstitialResult.Skipped("show_failed")
    }

    private suspend fun canPreload(flags: com.midas.habitflow.domain.model.AppFlags): Boolean =
        flags.adsEnabled &&
            flags.interstitialInAppEnabled &&
            flags.paywallEnabled &&
            !paywallRepository.isPremium() &&
            networkStatus.isOnline() &&
            consentGate.status.value == AdConsentStatus.ALLOWED

    private fun skip(reason: String): InAppInterstitialResult.Skipped {
        analyticsTracker.track(
            AnalyticsEvent(
                name = "ad_skipped",
                params = mapOf(
                    "ad_format" to AD_FORMAT,
                    "placement" to PLACEMENT,
                    "reason" to reason,
                ),
            )
        )
        return InAppInterstitialResult.Skipped(reason)
    }

    private fun adEvent(name: String, network: String): AnalyticsEvent = AnalyticsEvent(
        name = name,
        params = adParams(network),
    )

    private fun adFailed(network: String, stage: String, errorCode: String? = null): AnalyticsEvent {
        val params = mutableMapOf<String, Any>(
            "ad_format" to AD_FORMAT,
            "placement" to PLACEMENT,
            "network" to network,
            "stage" to stage,
        )
        if (errorCode != null) params["error_code"] = errorCode
        return AnalyticsEvent(name = "ad_failed", params = params)
    }

    private fun adParams(network: String): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to PLACEMENT,
        "network" to network,
    )

    companion object {
        const val AD_FORMAT = "interstitial"
        const val PLACEMENT = "in_app"
        const val LOAD_BUDGET_MS = 8000L
    }
}
