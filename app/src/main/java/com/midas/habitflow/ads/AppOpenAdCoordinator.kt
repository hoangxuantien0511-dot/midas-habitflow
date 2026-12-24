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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

interface AppOpenHost {
    fun isReady(): Boolean
    suspend fun show(source: AppOpenAdSource, events: AdShowEvents): AdShowOutcome
}

class AndroidAppOpenHost(private val activity: Activity) : AppOpenHost {
    override fun isReady(): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        val state = (activity as? LifecycleOwner)?.lifecycle?.currentState ?: return false
        return state.isAtLeast(Lifecycle.State.RESUMED)
    }

    override suspend fun show(source: AppOpenAdSource, events: AdShowEvents): AdShowOutcome =
        source.show(activity, events)
}

sealed interface AppOpenResult {
    data object Shown : AppOpenResult
    data object NotReady : AppOpenResult
    data class Skipped(val reason: String) : AppOpenResult
}

/**
 * App Open ad on foreground return, ported from Mixora's AppOpenAds: one cached ad with a 4h TTL,
 * preloaded while in background and after each dismiss; skipped on first foreground, during a
 * splash/launch ad, right after an ad click (Play Store round-trip), and while gap rules block it.
 */
@Singleton
class AppOpenAdCoordinator @Inject constructor(
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val analyticsTracker: AnalyticsTracker,
    private val timeProvider: TimeProvider,
    private val adClock: AdClock,
    private val networkStatus: NetworkStatus,
    private val consentGate: AdConsentGate,
    private val adGapGate: AdGapGate,
    private val source: AppOpenAdSource,
) {
    private val loading = java.util.concurrent.atomic.AtomicBoolean(false)

    @Volatile
    private var skipNextReason: String? = null

    @Volatile
    private var loadedAtMs = 0L

    fun skipNextResume(reason: String = REASON_AFTER_AD_CLICK) {
        skipNextReason = reason
    }

    internal fun consumeSkipNext(): Boolean = consumeSkipNextReason() != null

    internal fun consumeSkipNextReason(): String? {
        val current = skipNextReason
        skipNextReason = null
        return current
    }

    fun preload(scope: CoroutineScope) {
        if (!loading.compareAndSet(false, true)) return
        scope.launch(Dispatchers.Main.immediate) {
            try {
                loadIfNeeded()
            } finally {
                loading.set(false)
            }
        }
    }

    fun onAppForeground(activity: Activity, scope: CoroutineScope) {
        val skipReason = consumeSkipNextReason()
        scope.launch(Dispatchers.Main.immediate) {
            val result = handleForeground(AndroidAppOpenHost(activity), skipReason)
            if (result is AppOpenResult.Shown || result is AppOpenResult.NotReady) {
                startReload(scope)
            }
        }
    }

    private fun startReload(scope: CoroutineScope) {
        if (!loading.compareAndSet(false, true)) return
        scope.launch(Dispatchers.Main.immediate) {
            try {
                loadIfNeeded()
            } finally {
                loading.set(false)
            }
        }
    }

    internal suspend fun loadIfNeeded() {
        val flags = featureFlagRepository.flags.first()
        if (!canPreload(flags)) return
        if (isValid()) return
        if (source.hasLoadedAd()) {
            source.destroy()
            loadedAtMs = 0L
        }
        val started = adClock.nowMs()
        analyticsTracker.track(adEvent("ad_requested"))
        val result = try {
            withTimeoutOrNull(LOAD_BUDGET_MS) { source.load(flags) }
        } catch (e: CancellationException) {
            source.destroy()
            throw e
        } catch (e: Exception) {
            AdLoadResult.Failed("load", "exception")
        }
        when (result) {
            AdLoadResult.Loaded -> {
                loadedAtMs = timeProvider.now().toEpochMilli()
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "ad_loaded",
                        params = adParams() + mapOf(
                            "latency_ms" to (adClock.nowMs() - started).coerceAtLeast(0L),
                        ),
                    )
                )
            }
            is AdLoadResult.Failed -> {
                source.destroy()
                analyticsTracker.track(adFailed(result.stage, result.errorCode))
            }
            null -> {
                source.destroy()
                analyticsTracker.track(adFailed("timeout"))
            }
        }
    }

    internal suspend fun handleForeground(
        host: AppOpenHost,
        skipReason: String? = null,
    ): AppOpenResult {
        val flags = featureFlagRepository.flags.first()
        if (paywallRepository.isPremium() || !flags.paywallEnabled) return skip("premium")
        if (!flags.adsEnabled || !flags.appOpenEnabled) return skip("disabled")
        if (!userPreferencesRepository.onboardingCompleted.first()) return skip("onboarding")
        if (skipReason != null) return skip(skipReason)
        if (!networkStatus.isOnline()) return skip("offline")
        if (!consentGate.awaitAllowed(0)) return skip("consent")
        if (!adGapGate.canShowAppOpen(flags.openAdGapSec * 1000L, flags.openAdInterAdGapSec * 1000L)) {
            return skip("gap")
        }
        if (!host.isReady()) return skip("not_resumed")
        if (FullScreenGate.isBusy()) return skip("busy")
        if (!isValid()) {
            if (source.hasLoadedAd()) {
                source.destroy()
                loadedAtMs = 0L
            }
            skip("not_ready")
            return AppOpenResult.NotReady
        }
        if (!FullScreenGate.acquire(this)) return skip("busy")

        var dismissed = false
        val showStarted = adClock.nowMs()
        try {
            val events = object : AdShowEvents {
                override fun onImpression() {
                    analyticsTracker.track(adEvent("ad_impression"))
                }

                override fun onClicked() {
                    analyticsTracker.track(adEvent("ad_clicked"))
                    skipNextResume()
                }

                override fun onPaid(valueMicros: Long, currency: String) {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "ad_paid",
                            params = adParams() + mapOf(
                                "value_micros" to valueMicros,
                                "currency" to currency,
                            ),
                        )
                    )
                }
            }
            val outcome = try {
                host.show(source, events)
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
                            params = adParams() + mapOf(
                                "shown_duration_ms" to (adClock.nowMs() - showStarted).coerceAtLeast(0L),
                            ),
                        )
                    )
                    runCatching { adGapGate.recordAppOpenShown() }
                    dismissed = true
                }
                is AdShowOutcome.Failed -> {
                    analyticsTracker.track(adFailed(outcome.stage, outcome.errorCode))
                }
            }
        } finally {
            source.destroy()
            loadedAtMs = 0L
            FullScreenGate.release(this)
        }
        return if (dismissed) AppOpenResult.Shown else AppOpenResult.Skipped("show_failed")
    }

    private suspend fun canPreload(flags: AppFlags): Boolean =
        flags.adsEnabled &&
            flags.appOpenEnabled &&
            flags.paywallEnabled &&
            !paywallRepository.isPremium() &&
            networkStatus.isOnline() &&
            consentGate.status.value == AdConsentStatus.ALLOWED

    private fun isValid(): Boolean =
        source.hasLoadedAd() && loadedAtMs > 0L && !isExpired()

    private fun isExpired(): Boolean =
        loadedAtMs > 0L && timeProvider.now().toEpochMilli() - loadedAtMs >= TTL_MS

    private fun skip(reason: String): AppOpenResult.Skipped {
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
        return AppOpenResult.Skipped(reason)
    }

    private fun adEvent(name: String): AnalyticsEvent = AnalyticsEvent(
        name = name,
        params = adParams(),
    )

    private fun adFailed(stage: String, errorCode: String? = null): AnalyticsEvent {
        val params = mutableMapOf<String, Any>(
            "ad_format" to AD_FORMAT,
            "placement" to PLACEMENT,
            "network" to source.networkId,
            "stage" to stage,
        )
        if (errorCode != null) params["error_code"] = errorCode
        return AnalyticsEvent(name = "ad_failed", params = params)
    }

    private fun adParams(): Map<String, Any> = mapOf(
        "ad_format" to AD_FORMAT,
        "placement" to PLACEMENT,
        "network" to source.networkId,
    )

    companion object {
        const val AD_FORMAT = "app_open"
        const val PLACEMENT = "app_open"
        const val LOAD_BUDGET_MS = 8000L
        const val TTL_MS = 4 * 60 * 60 * 1000L
        const val REASON_AFTER_AD_CLICK = "after_ad_click"
        const val REASON_AFTER_REWARDED = "after_rewarded"
    }
}
