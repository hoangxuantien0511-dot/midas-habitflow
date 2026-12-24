package com.midas.habitflow.ads

import android.app.Activity
import com.midas.habitflow.domain.model.AppFlags

interface AdShowEvents {
    fun onImpression()
    fun onClicked()
    fun onPaid(valueMicros: Long, currency: String) {}
}

sealed interface AdLoadResult {
    data object Loaded : AdLoadResult
    data class Failed(val stage: String, val errorCode: String? = null) : AdLoadResult
}

sealed interface AdShowOutcome {
    data object Dismissed : AdShowOutcome
    data class Failed(val stage: String, val errorCode: String? = null) : AdShowOutcome
}

interface InterstitialAdSource {
    val networkId: String
    fun isConfigured(flags: AppFlags): Boolean
    suspend fun load(flags: AppFlags): AdLoadResult
    suspend fun show(activity: Activity, events: AdShowEvents): AdShowOutcome
    fun destroy()
}
