package com.midas.habitflow.ads

import android.app.Activity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

interface RewardedHost {
    fun isReady(): Boolean
    suspend fun show(source: RewardedAdSource, events: RewardedAdEvents): AdShowOutcome
}

class AndroidRewardedHost(private val activity: Activity) : RewardedHost {
    override fun isReady(): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        val state = (activity as? LifecycleOwner)?.lifecycle?.currentState ?: return false
        return state.isAtLeast(Lifecycle.State.RESUMED)
    }

    override suspend fun show(source: RewardedAdSource, events: RewardedAdEvents): AdShowOutcome =
        source.show(activity, events)
}

sealed interface RewardedAdOutcome {
    data object Rewarded : RewardedAdOutcome
    data object Dismissed : RewardedAdOutcome
    data class Unavailable(val reason: String) : RewardedAdOutcome
}

/**
 * Opt-in rewarded ad (Mixora's RewardedAds): loaded on demand when the user asks for a reward,
 * never preloaded; the reward is granted only if the SDK fires onUserEarnedReward.
 */
@Singleton
class RewardedAdCoordinator @Inject constructor(
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val analyticsTracker: AnalyticsTracker,
    private val adClock: AdClock,
    private val networkStatus: NetworkStatus,
    private val consentGate: AdConsentGate,
    private val appOpenAdCoordinator: AppOpenAdCoordinator,
    private val source: RewardedAdSource,
) {
    suspend fun show(activity: Activity, placement: String = PLACEMENT): RewardedAdOutcome =
        show(AndroidRewardedHost(activity), placement)

    internal suspend fun show(host: RewardedHost, placement: String = PLACEMENT): RewardedAdOutcome {
        val flags = featureFlagRepository.flags.first()
        if (paywallRepository.isPremium() || !flags.paywallEnabled) return unavailable(placement, "premium")
        if (!flags.adsEnabled || !flags.rewardedEnabled) return unavailable(placement, "disabled")
        if (!networkStatus.isOnline()) return unavailable(placement, "offline")
        if (!consentGate.awaitAllowed(0)) return unavailable(placement, "consent")
        if (!host.isReady()) return unavailable(placement, "not_resumed")
        if (!FullScreenGate.acquire(this)) return unavailable(placement, "busy")

        try {
            val network = source.networkId
            val requestStarted = adClock.nowMs()
            analyticsTracker.track(adEvent("ad_requested", network, placement))
            val loadResult = try {
                withTimeoutOrNull(LOAD_BUDGET_MS) { source.load(flags) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AdLoadResult.Failed("load", "exception")
            }
            if (loadResult != AdLoadResult.Loaded) {
                val event = when (loadResult) {
                    null -> adFailed(network, placement, "timeout")
                    is AdLoadResult.Failed -> adFailed(network, placement, loadResult.stage, loadResult.errorCode)
                    AdLoadResult.Loaded -> null
                }
                if (event != null) analyticsTracker.track(event)
                return unavailable(
                    placement,
                    if (loadResult == null) "timeout" else "load_failed",
                    logSkip = false,
                )
            }
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "ad_loaded",
                    params = adParams(network, placement) + mapOf(
                        "latency_ms" to (adClock.nowMs() - requestStarted).coerceAtLeast(0L),
                    ),
                )
            )

            var rewardEarned = false
            val events = object : RewardedAdEvents {
                override fun onImpression() {
                    analyticsTracker.track(adEvent("ad_impression", network, placement))
                }

                override fun onClicked() {
                    analyticsTracker.track(adEvent("ad_clicked", network, placement))
                }

                override fun onPaid(valueMicros: Long, currency: String) {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_paid",
                            params = adParams(network, placement) + mapOf(
                                "value_micros" to valueMicros,
                                "currency" to currency,
                            ),
                        )
                    )
                }

                override fun onReward(type: String, amount: Int) {
                    rewardEarned = true
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_reward_earned",
                            params = adParams(network, placement) + mapOf(
                                "reward_type" to type,
                                "reward_amount" to amount,
                            ),
                        )
                    )
                }
            }
            val showStarted = adClock.nowMs()
            // Returning from the rewarded ad's activity must not chain into an app open ad.
            appOpenAdCoordinator.skipNextResume(AppOpenAdCoordinator.REASON_AFTER_REWARDED)
            val outcome = try {
                host.show(source, events)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AdShowOutcome.Failed("show", "exception")
            }
            return when (outcome) {
                AdShowOutcome.Dismissed -> {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_dismissed",
                            params = adParams(network, placement) + mapOf(
                                "shown_duration_ms" to (adClock.nowMs() - showStarted).coerceAtLeast(0L),
                            ),
                        )
                    )
                    if (rewardEarned) RewardedAdOutcome.Rewarded else RewardedAdOutcome.Dismissed
                }
                is AdShowOutcome.Failed -> {
                    analyticsTracker.track(adFailed(network, placement, outcome.stage, outcome.errorCode))
                    RewardedAdOutcome.Unavailable("show_failed")
                }
            }
        } finally {
            source.destroy()
            FullScreenGate.release(this)
        }
    }

    private fun unavailable(placement: String, reason: String, logSkip: Boolean = true): RewardedAdOutcome.Unavailable {
        if (logSkip) {
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "ad_skipped",
                    params = mapOf(
                        "ad_format" to AD_FORMAT,
                        "placement" to placement,
                        "reason" to reason,
                    ),
                )
            )
        }
        return RewardedAdOutcome.Unavailable(reason)
    }

    private fun adEvent(name: String, network: String, placement: String): AnalyticsEvent = AnalyticsEvent(
        name = name,
        params = adParams(network, placement),
    )

    private fun adFailed(
        network: String,
        placement: String,
        stage: String,
        errorCode: String? = null,
    ): AnalyticsEvent {
        val params = mutableMapOf<String, Any>(
            "ad_format" to AD_FORMAT,
            "placement" to placement,
            "network" to network,
            "stage" to stage,
        )
        if (errorCode != null) params["error_code"] = errorCode
        return AnalyticsEvent(name = "ad_failed", params = params)
    }

    private fun adParams(network: String, placement: String): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to placement,
        "network" to network,
    )

    companion object {
        const val AD_FORMAT = "rewarded"
        const val PLACEMENT = "extra_habit_slot"
        const val LOAD_BUDGET_MS = 8000L
    }
}
