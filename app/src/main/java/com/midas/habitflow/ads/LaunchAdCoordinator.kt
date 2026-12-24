package com.midas.habitflow.ads

import android.app.Activity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

interface AdHost {
    fun isReady(): Boolean
    suspend fun show(
        source: InterstitialAdSource,
        flags: AppFlags,
        events: AdShowEvents,
    ): AdShowOutcome
}

class AndroidAdHost(private val activity: Activity) : AdHost {
    override fun isReady(): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        val state = (activity as? LifecycleOwner)?.lifecycle?.currentState ?: return false
        return state.isAtLeast(Lifecycle.State.RESUMED)
    }

    override suspend fun show(
        source: InterstitialAdSource,
        flags: AppFlags,
        events: AdShowEvents,
    ): AdShowOutcome = source.show(activity, events)
}

@Singleton
class LaunchAdCoordinator @Inject constructor(
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val analyticsTracker: AnalyticsTracker,
    private val adNetworkRouter: AdNetworkRouter,
    private val timeProvider: TimeProvider,
    private val adClock: AdClock,
    private val networkStatus: NetworkStatus,
    private val consentGate: AdConsentGate,
    private val adGapGate: AdGapGate,
    private val appOpenAdCoordinator: AppOpenAdCoordinator,
) {
    private val handled = AtomicBoolean(false)

    private val _launchGateDone = MutableStateFlow(false)

    /** Flips to true once the launch ad flow finished (shown+dismissed or skipped). */
    val launchGateDone: StateFlow<Boolean> = _launchGateDone.asStateFlow()

    val isLaunchGateDone: Boolean
        get() = _launchGateDone.value

    fun triggerOnce(activity: Activity, scope: CoroutineScope) {
        if (!handled.compareAndSet(false, true)) return
        scope.launch(Dispatchers.Main.immediate) {
            try {
                runLaunch(AndroidAdHost(activity))
            } finally {
                _launchGateDone.value = true
            }
        }
    }

    internal suspend fun runLaunch(host: AdHost) {
        val flags = featureFlagRepository.flags.first()
        if (paywallRepository.isPremium()) return skip("premium")
        if (!flags.paywallEnabled) return skip("premium")
        if (!flags.adsEnabled || !flags.interstitialOpenEnabled) return skip("disabled")

        val onboarded = userPreferencesRepository.onboardingCompleted.first()
        if (!onboarded && !flags.interstitialOnFirstLaunch) return skip("first_launch")

        val minIntervalMs = flags.interstitialOpenMinIntervalSec * 1000L
        if (minIntervalMs > 0) {
            val lastShownAt = userPreferencesRepository.lastInterstitialShownAt.first()
            if (lastShownAt != null && timeProvider.now().toEpochMilli() - lastShownAt < minIntervalMs) {
                return skip("frequency_cap")
            }
        }

        if (!networkStatus.isOnline()) return skip("offline")
        if (!host.isReady()) return skip("not_resumed")
        if (!adGapGate.canShowInterstitial(flags.interAdGapSec * 1000L, flags.openAdInterAdGapSec * 1000L)) {
            return skip("gap")
        }
        if (!FullScreenGate.acquire(this)) return skip("busy")

        try {
            if (!consentGate.awaitAllowed(CONSENT_BUDGET_MS)) return skip("consent")
            if (!host.isReady()) return skip("not_resumed")

            val candidates = adNetworkRouter.candidates(flags)
            if (candidates.isEmpty()) return skip("disabled")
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
                val requestStarted = adClock.nowMs()
                val loadResult = try {
                    withTimeoutOrNull(remaining) { source.load(flags) }
                } catch (e: CancellationException) {
                    source.destroy()
                    throw e
                } catch (e: Exception) {
                    AdLoadResult.Failed("load", "exception")
                }

                if (loadResult == null) {
                    analyticsTracker.track(adFailed(network, "timeout"))
                    source.destroy()
                    continue
                }
                if (loadResult is AdLoadResult.Failed) {
                    analyticsTracker.track(adFailed(network, loadResult.stage, loadResult.errorCode))
                    source.destroy()
                    continue
                }

                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = mapOf(
                            "ad_format" to AD_FORMAT,
                            "placement" to PLACEMENT,
                            "network" to network,
                            "latency_ms" to (adClock.nowMs() - requestStarted).coerceAtLeast(0L),
                        ),
                    )
                )
                if (!host.isReady()) {
                    source.destroy()
                    skip("not_resumed")
                    return
                }
                val showStarted = adClock.nowMs()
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
                                params = mapOf(
                                    "ad_format" to AD_FORMAT,
                                    "placement" to PLACEMENT,
                                    "network" to network,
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
                    source.destroy()
                    throw e
                } catch (e: Exception) {
                    AdShowOutcome.Failed("show", "exception")
                }
                source.destroy()
                when (outcome) {
                    AdShowOutcome.Dismissed -> {
                        analyticsTracker.track(
                            AnalyticsEvent(
                                name = "ad_dismissed",
                                params = mapOf(
                                    "ad_format" to AD_FORMAT,
                                    "placement" to PLACEMENT,
                                    "network" to network,
                                    "shown_duration_ms" to (adClock.nowMs() - showStarted).coerceAtLeast(0L),
                                ),
                            )
                        )
                        runCatching { adGapGate.recordInterstitialShown() }
                        return
                    }
                    is AdShowOutcome.Failed -> {
                        analyticsTracker.track(adFailed(network, outcome.stage, outcome.errorCode))
                    }
                }
            }

            if (attempt > 0 && deadline - adClock.nowMs() <= 0) {
                skip("timeout")
            }
        } finally {
            FullScreenGate.release(this)
        }
    }

    private fun skip(reason: String) {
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
    }

    private fun adEvent(name: String, network: String): AnalyticsEvent = AnalyticsEvent(
        name = name,
        params = mapOf(
            "ad_format" to AD_FORMAT,
            "placement" to PLACEMENT,
            "network" to network,
        ),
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

    companion object {
        const val AD_FORMAT = "interstitial"
        const val PLACEMENT = "launch"
        const val LOAD_BUDGET_MS = 8000L
        // Covers UMP consent update plus the GMA initialize callback (must finish before load).
        const val CONSENT_BUDGET_MS = 7000L
    }
}
