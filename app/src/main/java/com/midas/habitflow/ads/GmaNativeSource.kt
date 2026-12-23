package com.midas.habitflow.ads

import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

interface NativeAdEvents {
    fun onImpression()
    fun onClicked()
    fun onPaid(value: AdValue)
}

interface NativeAdSource {
    suspend fun load(unitId: String, events: NativeAdEvents): Result<NativeAd>
}

class GmaNativeSource @Inject constructor() : NativeAdSource {
    private val mainHandler = Handler(Looper.getMainLooper())

    override suspend fun load(unitId: String, events: NativeAdEvents): Result<NativeAd> {
        if (!MobileAds.isInitialized) {
            return Result.failure(AdAttemptFailure("init", "sdk_not_initialized"))
        }
        return suspendCancellableCoroutine { cont ->
            var loaded: NativeAd? = null
            cont.invokeOnCancellation {
                loaded?.let { ad -> mainHandler.post { runCatching { ad.destroy() } } }
            }
            val request = NativeAdRequest.Builder(unitId, listOf(NativeAd.NativeAdType.NATIVE)).build()
            runCatching {
                NativeAdLoader.load(
                    request,
                    object : NativeAdLoaderCallback {
                        override fun onNativeAdLoaded(nativeAd: NativeAd) {
                            loaded = nativeAd
                            nativeAd.adEventCallback = object : NativeAdEventCallback {
                                override fun onAdImpression() = events.onImpression()
                                override fun onAdClicked() = events.onClicked()
                                override fun onAdPaid(adValue: AdValue) = events.onPaid(adValue)
                            }
                            mainHandler.post {
                                if (cont.isActive) {
                                    cont.resume(Result.success(nativeAd))
                                } else {
                                    runCatching { nativeAd.destroy() }
                                }
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            mainHandler.post {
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
                if (cont.isActive) {
                    cont.resume(Result.failure(AdAttemptFailure("load", "load_exception")))
                }
            }
        }
    }
}
