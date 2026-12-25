package com.midas.habitflow.ads

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.midas.habitflow.BuildConfig
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdsInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyticsTracker: AnalyticsTracker,
) : AdConsentGate {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val started = AtomicBoolean(false)
    private val sdkInitScheduled = AtomicBoolean(false)

    private val _status = MutableStateFlow(AdConsentStatus.NOT_STARTED)
    override val status: StateFlow<AdConsentStatus> = _status.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    @Volatile
    private var consentInformation: ConsentInformation? = null

    override fun ensureStarted(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        runOnMain {
            _status.value = AdConsentStatus.UPDATING
            val consent = UserMessagingPlatform.getConsentInformation(activity)
            consentInformation = consent
            consent.requestConsentInfoUpdate(
                activity,
                consentRequestParameters(activity.applicationContext),
                {
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "consent_info_updated",
                            params = mapOf(
                                "success" to true,
                                "can_request_ads" to consent.canRequestAds(),
                                "privacy_options_required" to isPrivacyOptionsRequired(consent),
                            ),
                        )
                    )
                    refreshPrivacyOptions(consent)
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        analyticsTracker.track(
                            AnalyticsEvent(
                                name = "consent_form_result",
                                params = mapOf(
                                    "status" to if (formError == null) "obtained" else "failed",
                                    "error_code" to (formError?.errorCode?.toString() ?: "none"),
                                ),
                            )
                        )
                        onConsentGathered(activity, consent)
                    }
                },
                { error ->
                    analyticsTracker.track(
                        AnalyticsEvent(
                            name = "consent_info_updated",
                            params = mapOf(
                                "success" to false,
                                "error_code" to error.errorCode.toString(),
                            ),
                        )
                    )
                    onConsentGathered(activity, consent)
                },
            )
        }
    }

    override suspend fun awaitAllowed(timeoutMs: Long): Boolean {
        when (_status.value) {
            AdConsentStatus.ALLOWED -> return true
            AdConsentStatus.DENIED, AdConsentStatus.FAILED -> return false
            AdConsentStatus.NOT_STARTED, AdConsentStatus.UPDATING -> Unit
        }
        val resolved = withTimeoutOrNull(timeoutMs) {
            _status.first { it == AdConsentStatus.ALLOWED || it == AdConsentStatus.DENIED || it == AdConsentStatus.FAILED }
        }
        return resolved == AdConsentStatus.ALLOWED
    }

    override fun showPrivacyOptions(activity: Activity) {
        analyticsTracker.track(AnalyticsEvent("privacy_options_opened"))
        runOnMain {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
                analyticsTracker.track(
                    AnalyticsEvent(
                        name = "privacy_options_result",
                        params = mapOf(
                            "status" to if (error == null) "obtained" else "failed",
                            "error_code" to (error?.errorCode?.toString() ?: "none"),
                        ),
                    )
                )
                consentInformation?.let { consent ->
                    refreshPrivacyOptions(consent)
                    onConsentGathered(activity, consent)
                }
            }
        }
    }

    private fun onConsentGathered(activity: Activity, consent: ConsentInformation) {
        refreshPrivacyOptions(consent)
        if (consent.canRequestAds()) {
            initializeSdk(activity)
        } else {
            _status.value = AdConsentStatus.DENIED
        }
    }

    private fun initializeSdk(activity: Activity) {
        if (MobileAds.isInitialized) {
            _status.value = AdConsentStatus.ALLOWED
            return
        }
        if (!sdkInitScheduled.compareAndSet(false, true)) return
        val appContext = activity.applicationContext
        val appId = resolveAppId(appContext)
        val worker = Thread {
            val startedInit = runCatching {
                MobileAds.initialize(
                    appContext,
                    // Native Validator overlay (test ads only) covered the Language screen CTA.
                    // Verified "No implementation issues found" first; disable the popup in favor of
                    // a clean first-run layout.
                    InitializationConfig.Builder(appId)
                        .setNativeValidatorDisabled()
                        .build(),
                ) {
                    mainHandler.post { _status.value = AdConsentStatus.ALLOWED }
                }
            }.isSuccess
            if (!startedInit) {
                mainHandler.post {
                    sdkInitScheduled.set(false)
                    _status.value = AdConsentStatus.FAILED
                }
            }
        }
        worker.name = "gma-init"
        worker.start()
    }

    private fun refreshPrivacyOptions(consent: ConsentInformation) {
        _privacyOptionsRequired.value = isPrivacyOptionsRequired(consent)
    }

    private fun isPrivacyOptionsRequired(consent: ConsentInformation): Boolean =
        consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    private fun consentRequestParameters(context: Context): ConsentRequestParameters {
        val builder = ConsentRequestParameters.Builder()
        if (BuildConfig.DEBUG && BuildConfig.UMP_DEBUG_EEA) {
            val debugSettings = ConsentDebugSettings.Builder(context)
                .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                .build()
            builder.setConsentDebugSettings(debugSettings)
        }
        return builder.build()
    }

    private fun resolveAppId(context: Context): String = runCatching {
        val info = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA,
        )
        info.metaData?.getString(META_APP_ID)?.takeIf { it.isNotBlank() }
    }.getOrNull() ?: TEST_APP_ID

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    companion object {
        const val META_APP_ID = "com.google.android.gms.ads.APPLICATION_ID"
        const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    }
}
