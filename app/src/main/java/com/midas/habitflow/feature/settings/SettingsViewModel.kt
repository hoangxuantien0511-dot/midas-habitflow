package com.midas.habitflow.feature.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.BuildConfig
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.AdConsentStatus
import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.data.prefs.DebugOverrideState
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import com.midas.habitflow.domain.usecase.ResetDemoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val premium: Boolean = false,
    val planId: String? = null,
    val paywallEnabled: Boolean = true,
    val adsEnabled: Boolean = true,
    val interstitialOpenEnabled: Boolean = true,
    val interstitialInAppEnabled: Boolean = true,
    val appOpenEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val interAdGapSec: Long = 30,
    val openAdGapSec: Long = 7,
    val openAdInterAdGapSec: Long = 7,
    val freeHabitLimit: Long = 3,
    val adNetworkPriority: String = "admob",
    val paywallExperimentVariant: String = "control",
    val paywallDefaultPlan: String = "annual",
    val annualPrice: String = "$29.99/year",
    val weeklyPrice: String = "$4.99/week",
    val nativeHomeEnabled: Boolean = true,
    val nativeLanguage1Enabled: Boolean = true,
    val nativeLanguage2Enabled: Boolean = true,
    val nativeOnboardingFullEnabled: Boolean = true,
    val bannerHabitDetailEnabled: Boolean = true,
    val adUnitSource: String = "test",
    val consentStatus: AdConsentStatus = AdConsentStatus.NOT_STARTED,
    val privacyOptionsRequired: Boolean = false,
    val debugOverrides: DebugOverrideState = DebugOverrideState(),
    val message: String? = null,
    val versionName: String = BuildConfig.VERSION_NAME,
    val debugBuild: Boolean = BuildConfig.DEBUG,
    val firebaseEnabled: Boolean = BuildConfig.FIREBASE_ENABLED,
)

private data class AdUiInfo(
    val status: AdConsentStatus,
    val privacyOptionsRequired: Boolean,
    val overrides: DebugOverrideState,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    paywallRepository: PaywallRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val resetDemoUseCase: ResetDemoUseCase,
    private val consentGate: AdConsentGate,
    private val debugAdOverrides: DebugAdOverrides,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    private val adInfo = combine(
        consentGate.status,
        consentGate.privacyOptionsRequired,
        debugAdOverrides.overrides,
    ) { status, privacyRequired, overrides ->
        AdUiInfo(status, privacyRequired, overrides)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        paywallRepository.premium,
        paywallRepository.planId,
        featureFlagRepository.flags,
        message,
        adInfo,
    ) { premium, planId, flags, localMessage, ad ->
        SettingsUiState(
            premium = premium,
            planId = planId,
            paywallEnabled = flags.paywallEnabled,
            adsEnabled = flags.adsEnabled,
            interstitialOpenEnabled = flags.interstitialOpenEnabled,
            interstitialInAppEnabled = flags.interstitialInAppEnabled,
            appOpenEnabled = flags.appOpenEnabled,
            rewardedEnabled = flags.rewardedEnabled,
            interAdGapSec = flags.interAdGapSec,
            openAdGapSec = flags.openAdGapSec,
            openAdInterAdGapSec = flags.openAdInterAdGapSec,
            freeHabitLimit = flags.freeHabitLimit,
            adNetworkPriority = flags.adNetworkPriority,
            paywallExperimentVariant = flags.paywallExperimentVariant,
            paywallDefaultPlan = flags.paywallDefaultPlan,
            annualPrice = flags.paywallAnnualPrice,
            weeklyPrice = flags.paywallWeeklyPrice,
            nativeHomeEnabled = flags.nativeHomeEnabled,
            nativeLanguage1Enabled = flags.nativeLanguage1Enabled,
            nativeLanguage2Enabled = flags.nativeLanguage2Enabled,
            nativeOnboardingFullEnabled = flags.nativeOnboardingFullEnabled,
            bannerHabitDetailEnabled = flags.bannerHabitDetailEnabled,
            adUnitSource = if (listOf(
                    flags.admobInterstitialUnitId,
                    flags.admobAppOpenUnitId,
                    flags.admobRewardedUnitId,
                    flags.admobNativeUnitIds,
                    flags.admobNativeLanguage1UnitIds,
                    flags.admobNativeLanguage2UnitIds,
                    flags.admobNativeOnboardingUnitIds,
                    flags.admobBannerHabitDetailUnitIds,
                ).all { it.isBlank() }
            ) {
                "test"
            } else {
                "rc"
            },
            consentStatus = ad.status,
            privacyOptionsRequired = ad.privacyOptionsRequired,
            debugOverrides = ad.overrides,
            message = localMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun resetDemo() {
        viewModelScope.launch {
            resetDemoUseCase()
            message.value = "Demo reset. You're back on the Free plan."
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            userPreferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun refreshFlags() {
        viewModelScope.launch {
            val result = featureFlagRepository.refresh()
            message.value = when {
                result.isSuccess && BuildConfig.FIREBASE_ENABLED ->
                    "Remote config refreshed from Firebase."
                result.isSuccess ->
                    "Config refreshed. Using local defaults (Firebase not configured in this build)."
                else -> "Couldn't refresh remote config. Keeping current values."
            }
        }
    }

    fun showPrivacyOptions(activity: Activity) {
        consentGate.showPrivacyOptions(activity)
    }

    fun setAdsOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setAdsEnabled(value) }
    }

    fun setInterstitialOpenOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setInterstitialOpenEnabled(value) }
    }

    fun setInterstitialInAppOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setInterstitialInAppEnabled(value) }
    }

    fun setAppOpenOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setAppOpenEnabled(value) }
    }

    fun setRewardedOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setRewardedEnabled(value) }
    }

    fun setNativeHomeOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setNativeHomeEnabled(value) }
    }

    fun setNativeLanguage1Override(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setNativeLanguage1Enabled(value) }
    }

    fun setNativeLanguage2Override(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setNativeLanguage2Enabled(value) }
    }

    fun setNativeOnboardingFullOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setNativeOnboardingFullEnabled(value) }
    }

    fun setBannerHabitDetailOverride(value: Boolean) {
        viewModelScope.launch { debugAdOverrides.setBannerHabitDetailEnabled(value) }
    }

    fun clearAdOverrides() {
        viewModelScope.launch { debugAdOverrides.clear() }
    }

    fun clearMessage() {
        message.value = null
    }
}
