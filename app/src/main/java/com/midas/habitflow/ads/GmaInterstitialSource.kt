package com.midas.habitflow.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.midas.habitflow.domain.model.AppFlags
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlin.coroutines.resume

class GmaInterstitialSource @Inject constructor() : InterstitialAdSource {
    override val networkId: String = "admob"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Any()
    private val activeIds = ArrayDeque<String>()

    override fun isConfigured(flags: AppFlags): Boolean = true

    override suspend fun load(flags: AppFlags): AdLoadResult {
        if (!MobileAds.isInitialized) return AdLoadResult.Failed("init", "sdk_not_initialized")
        val bufferSize = flags.interstitialPreloadBufferSize.toInt().coerceIn(1, 5)
        val adUnitId = AdUnitCatalog.interstitialUnitId(flags)
        val id = "${PRELOAD_PREFIX}_${sequence.incrementAndGet()}"
        synchronized(lock) { activeIds.addLast(id) }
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
                if (!cont.isActive) {
                    mainHandler.post { runCatching { InterstitialAdPreloader.destroy(id) } }
                    return@post
                }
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
        val id = synchronized(lock) { activeIds.lastOrNull() }
            ?: return AdShowOutcome.Failed("show", "not_loaded")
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
        val ids = synchronized(lock) {
            val copy = activeIds.toList()
            activeIds.clear()
            copy
        }
        if (ids.isEmpty()) return
        mainHandler.post { ids.forEach { id -> runCatching { InterstitialAdPreloader.destroy(id) } } }
    }

    companion object {
        const val PRELOAD_PREFIX = "habitflow_interstitial"
        private val sequence = AtomicLong(0)
    }
}
