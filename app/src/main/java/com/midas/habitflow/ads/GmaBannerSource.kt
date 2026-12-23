package com.midas.habitflow.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

interface BannerAdEvents {
    fun onImpression()
    fun onClicked()
    fun onPaid(value: AdValue)
}

class GmaBannerSource @Inject constructor() {
    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun load(
        activity: Activity,
        unitId: String,
        widthDp: Int,
        events: BannerAdEvents,
    ): Result<AdView> {
        if (!MobileAds.isInitialized) {
            return Result.failure(AdAttemptFailure("init", "sdk_not_initialized"))
        }
        return suspendCancellableCoroutine { cont ->
            val adView = AdView(activity)
            cont.invokeOnCancellation {
                mainHandler.post { runCatching { adView.destroy() } }
            }
            val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                activity,
                widthDp.coerceAtLeast(320),
            )
            val request = BannerAdRequest.Builder(unitId, size).build()
            runCatching {
                adView.loadAd(
                    request,
                    object : AdLoadCallback<BannerAd> {
                        override fun onAdLoaded(ad: BannerAd) {
                            ad.adEventCallback = object : BannerAdEventCallback {
                                override fun onAdImpression() = events.onImpression()
                                override fun onAdClicked() = events.onClicked()
                                override fun onAdPaid(adValue: AdValue) = events.onPaid(adValue)
                            }
                            mainHandler.post {
                                if (cont.isActive) {
                                    cont.resume(Result.success(adView))
                                } else {
                                    runCatching { adView.destroy() }
                                }
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            mainHandler.post {
                                runCatching { adView.destroy() }
                                if (cont.isActive) {
                                    cont.resume(
                                        Result.failure(
                                            AdAttemptFailure("load", adError.code.value.toString())
                                        )
                                    )
                                }
                            }
                        }
                    },
                )
            }.onFailure {
                runCatching { adView.destroy() }
                if (cont.isActive) {
                    cont.resume(Result.failure(AdAttemptFailure("load", "load_exception")))
                }
            }
        }
    }
}
