package com.midas.habitflow.ads

import android.app.Activity
import android.content.Context
import com.midas.habitflow.BuildConfig
import com.midas.habitflow.domain.model.AppFlags
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.resume

class UnityInterstitialSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : InterstitialAdSource {
    override val networkId: String = "unity"

    private var loadedPlacementId: String? = null

    override fun isConfigured(flags: AppFlags): Boolean = gameId(flags).isNotBlank()

    override suspend fun load(flags: AppFlags): AdLoadResult = withContext(Dispatchers.Main.immediate) {
        val game = gameId(flags)
        if (game.isBlank()) return@withContext AdLoadResult.Failed("init", "not_configured")
        val placementId = placementId(flags)
        loadedPlacementId = placementId
        suspendCancellableCoroutine<AdLoadResult> { cont ->
            val loadListener = object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    if (cont.isActive) cont.resume(AdLoadResult.Loaded)
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String,
                ) {
                    if (cont.isActive) cont.resume(AdLoadResult.Failed("load", error.name))
                }
            }
            val initListener = object : IUnityAdsInitializationListener {
                override fun onInitializationComplete() {
                    runCatching { UnityAds.load(placementId, loadListener) }
                        .onFailure {
                            if (cont.isActive) cont.resume(AdLoadResult.Failed("init", "load_exception"))
                        }
                }

                override fun onInitializationFailed(
                    error: UnityAds.UnityAdsInitializationError,
                    message: String,
                ) {
                    if (cont.isActive) cont.resume(AdLoadResult.Failed("init", error.name))
                }
            }
            runCatching {
                if (UnityAds.isInitialized) {
                    UnityAds.load(placementId, loadListener)
                } else {
                    UnityAds.initialize(context, game, BuildConfig.DEBUG, initListener)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(AdLoadResult.Failed("init", "init_exception"))
            }
        }
    }

    override suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome =
        withContext(Dispatchers.Main.immediate) {
            val placementId = loadedPlacementId
                ?: return@withContext AdShowOutcome.Failed("show", "not_loaded")
            suspendCancellableCoroutine<AdShowOutcome> { cont ->
                var completed = false
                val listener = object : IUnityAdsShowListener {
                    override fun onUnityAdsShowStart(placementId: String) {
                        events.onImpression()
                    }

                    override fun onUnityAdsShowClick(placementId: String) {
                        events.onClicked()
                    }

                    override fun onUnityAdsShowComplete(
                        placementId: String,
                        state: UnityAds.UnityAdsShowCompletionState,
                    ) {
                        if (completed) return
                        completed = true
                        if (cont.isActive) cont.resume(AdShowOutcome.Dismissed)
                    }

                    override fun onUnityAdsShowFailure(
                        placementId: String,
                        error: UnityAds.UnityAdsShowError,
                        message: String,
                    ) {
                        if (completed) return
                        completed = true
                        if (cont.isActive) cont.resume(AdShowOutcome.Failed("show", error.name))
                    }
                }
                runCatching { UnityAds.show(activity, placementId, UnityAdsShowOptions(), listener) }
                    .onFailure {
                        if (!completed) {
                            completed = true
                            if (cont.isActive) cont.resume(AdShowOutcome.Failed("show", "show_exception"))
                        }
                    }
            }
        }

    override fun destroy() {
        loadedPlacementId = null
    }

    private fun gameId(flags: AppFlags): String =
        flags.unityGameId.ifBlank { BuildConfig.UNITY_GAME_ID }.trim()

    private fun placementId(flags: AppFlags): String =
        flags.unityInterstitialPlacementId.ifBlank { DEFAULT_PLACEMENT_ID }.trim()

    companion object {
        const val DEFAULT_PLACEMENT_ID = "Interstitial_Android"
    }
}
