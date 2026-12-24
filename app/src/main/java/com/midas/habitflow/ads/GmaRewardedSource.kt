package com.midas.habitflow.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.midas.habitflow.domain.model.AppFlags
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

interface RewardedAdEvents {
    fun onImpression()
    fun onClicked()
    fun onPaid(valueMicros: Long, currency: String)
    fun onReward(type: String, amount: Int)
}

interface RewardedAdSource {
    val networkId: String
    suspend fun load(flags: AppFlags): AdLoadResult
    suspend fun show(activity: Activity, events: RewardedAdEvents): AdShowOutcome
    fun destroy()
}

/** GMA Next-Gen Rewarded ad loaded on demand via [RewardedAd.load]. */
class GmaRewardedSource @Inject constructor() : RewardedAdSource {
    override val networkId: String = "admob"

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var ad: RewardedAd? = null

    override suspend fun load(flags: AppFlags): AdLoadResult {
        if (!MobileAds.isInitialized) return AdLoadResult.Failed("init", "sdk_not_initialized")
        val adUnitId = AdUnitCatalog.rewardedUnitId(flags)
        return suspendCancellableCoroutine { cont ->
            mainHandler.post {
                if (!cont.isActive) return@post
                runCatching {
                    RewardedAd.load(
                        AdRequest.Builder(adUnitId).build(),
                        object : AdLoadCallback<RewardedAd> {
                            override fun onAdLoaded(loaded: RewardedAd) {
                                mainHandler.post {
                                    if (!cont.isActive) {
                                        runCatching { loaded.destroy() }
                                        return@post
                                    }
                                    replaceAd(loaded)
                                    cont.resume(AdLoadResult.Loaded)
                                }
                            }

                            override fun onAdFailedToLoad(adError: LoadAdError) {
                                mainHandler.post {
                                    if (cont.isActive) {
                                        cont.resume(AdLoadResult.Failed("load", adError.code.value.toString()))
                                    }
                                }
                            }
                        },
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(AdLoadResult.Failed("load", "load_exception"))
                }
            }
        }
    }

    override suspend fun show(activity: Activity, events: RewardedAdEvents): AdShowOutcome {
        val current = ad ?: return AdShowOutcome.Failed("show", "not_loaded")
        ad = null
        return suspendCancellableCoroutine { cont ->
            mainHandler.post {
                if (!cont.isActive) {
                    runCatching { current.destroy() }
                    return@post
                }
                var completed = false
                current.adEventCallback = object : RewardedAdEventCallback {
                    override fun onAdImpression() {
                        events.onImpression()
                    }

                    override fun onAdClicked() {
                        events.onClicked()
                    }

                    override fun onAdPaid(adValue: AdValue) {
                        events.onPaid(adValue.valueMicros, adValue.currencyCode)
                    }

                    override fun onAdDismissedFullScreenContent() {
                        if (completed) return
                        completed = true
                        if (cont.isActive) cont.resume(AdShowOutcome.Dismissed)
                    }

                    override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                        if (completed) return
                        completed = true
                        if (cont.isActive) {
                            cont.resume(AdShowOutcome.Failed("show", error.code.value.toString()))
                        }
                    }
                }
                val rewardListener = object : OnUserEarnedRewardListener {
                    override fun onUserEarnedReward(rewardItem: RewardItem) {
                        events.onReward(rewardItem.type, rewardItem.amount)
                    }
                }
                runCatching { current.show(activity, rewardListener) }.onFailure {
                    if (!completed) {
                        completed = true
                        if (cont.isActive) cont.resume(AdShowOutcome.Failed("show", "show_exception"))
                    }
                }
            }
        }
    }

    override fun destroy() {
        mainHandler.post { clearAd() }
    }

    private fun replaceAd(loaded: RewardedAd) {
        val previous = ad
        ad = loaded
        if (previous != null && previous !== loaded) runCatching { previous.destroy() }
    }

    private fun clearAd() {
        val current = ad
        ad = null
        if (current != null) runCatching { current.destroy() }
    }
}
