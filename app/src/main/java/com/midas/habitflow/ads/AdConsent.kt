package com.midas.habitflow.ads

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AdConsentStatus { NOT_STARTED, UPDATING, ALLOWED, DENIED, FAILED }

interface AdConsentGate {
    val status: StateFlow<AdConsentStatus>
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Starts the UMP consent round trip; safe to call repeatedly (only the first call runs). */
    fun ensureStarted(activity: Activity)

    /** Waits until consent is resolved or [timeoutMs] elapsed; true when ads may be requested. */
    suspend fun awaitAllowed(timeoutMs: Long): Boolean

    fun showPrivacyOptions(activity: Activity)
}
