package com.midas.habitflow.ads

import com.midas.habitflow.domain.model.AppFlags
import javax.inject.Inject

class AdNetworkRouter(
    private val sources: List<InterstitialAdSource>,
) {
    @Inject
    constructor(
        gmaInterstitialSource: GmaInterstitialSource,
        unityInterstitialSource: UnityInterstitialSource,
    ) : this(listOf(gmaInterstitialSource, unityInterstitialSource))

    fun priorityList(flags: AppFlags): List<String> =
        flags.adNetworkPriority
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun candidates(flags: AppFlags): List<InterstitialAdSource> =
        priorityList(flags).mapNotNull { id ->
            sources.firstOrNull { it.networkId == id && it.isConfigured(flags) }
        }
}
