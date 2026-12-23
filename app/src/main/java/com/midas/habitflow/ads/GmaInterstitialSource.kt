package com.midas.habitflow.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.midas.habitflow.domain.model.AppFlags
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

class GmaInterstitialSource @Inject constructor() : InterstitialAdSource {
    override val networkId: String = "admob"

    private val mainHandler = Handler(Looper.getMainLooper())

    private var preloadId: String? = null

    override fun isConfigured(flags: AppFlags): Boolean = true

    override suspend fun load(flags: AppFlags): AdLoadResult {
        if (!MobileAds.isInitialized) return AdLoadResult.Failed("init", "sdk_not_initialized")
        val bufferSize = flags.interstitialPreloadBufferSize.toInt().coerceIn(1, 5)
        val adUnitId = AdUnitCatalog.interstitialUnitId(flags)
        val id = "habitflow_launch_interstitial"
        synchronized(this) { preloadId = id }
        return suspendCancellableCoroutine { cont ->
            val callback = object : PreloadCallback {
                override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) {
                    mainHandler.post { if (cont.isActive) cont.resume(AdLoadResult.Loaded) }
                }

                override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) {
                    mainHandler.post {
                        if (cont.isActive) cont.resume(AdLoadResult.Failed("load", adError.code.value.toString()))
                    }
                }

                override fun onAdsExhausted(preloadId: String) {
                    mainHandler.post {
                        if (cont.isActive) cont.resume(AdLoadResult.Failed("load", "exhausted"))
                    }
                }
            }
            mainHandler.post {
                if (!cont.isActive) return@post
                runCatching {
                    InterstitialAdPreloader.start(
                        id,
                        PreloadConfiguration(
                            AdRequest.Builder(adUnitId).build(),
                            bufferSize = bufferSize,
                        ),
                        callback,
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(AdLoadResult.Failed("load", "start_failed"))
                }
            }
        }
    }

    override suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome {
        val id = synchronized(this) { preloadId } ?: return AdShowOutcome.Failed("show", "not_loaded")
        return suspendCancellableCoroutine { cont ->
            mainHandler.post {
                if (!cont.isActive) return@post
                val ad = InterstitialAdPreloader.pollAd(id)
                if (ad == null) {
                    cont.resume(AdShowOutcome.Failed("show", "empty"))
                    return@post
                }
                var completed = false
                ad.adEventCallback = object : InterstitialAdEventCallback {
                    override fun onAdImpression() {
                        events.onImpression()
                    }

                    override fun onAdClicked() {
                        events.onClicked()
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
                runCatching { ad.show(activity) }.onFailure {
                    if (!completed) {
                        completed = true
                        if (cont.isActive) cont.resume(AdShowOutcome.Failed("show", "show_exception"))
                    }
                }
            }
        }
    }

    override fun destroy() {
        val id = synchronized(this) {
            val current = preloadId
            preloadId = null
            current
        } ?: return
        mainHandler.post { runCatching { InterstitialAdPreloader.destroy(id) } }
    }

}
