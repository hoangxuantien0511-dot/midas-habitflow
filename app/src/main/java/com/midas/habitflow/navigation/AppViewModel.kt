package com.midas.habitflow.navigation

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.ads.InAppInterstitialCoordinator
import com.midas.habitflow.ads.LaunchAdCoordinator
import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LanguageState(val loaded: Boolean = false, val code: String? = null)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val analyticsTracker: AnalyticsTracker,
    launchAdCoordinator: LaunchAdCoordinator,
    private val inAppInterstitialCoordinator: InAppInterstitialCoordinator,
) : ViewModel() {
    val onboardingCompleted: StateFlow<Boolean?> = userPreferencesRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val launchGateDone: StateFlow<Boolean> = launchAdCoordinator.launchGateDone

    val languageState: StateFlow<LanguageState> = userPreferencesRepository.languageCode
        .map { code -> LanguageState(loaded = true, code = code) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LanguageState())

    private val _pendingPaywallPlacement = MutableStateFlow<String?>(null)
    val pendingPaywallPlacement: StateFlow<String?> = _pendingPaywallPlacement.asStateFlow()

    init {
        viewModelScope.launch { featureFlagRepository.initialize() }
        viewModelScope.launch {
            val flags = featureFlagRepository.flags.first()
            val premium = paywallRepository.isPremium()
            val onboarded = userPreferencesRepository.onboardingCompleted.first()
            val status = if (premium) "pro_mock" else "free"
            analyticsTracker.track(
                AnalyticsEvent(
                    name = "app_open",
                    params = mapOf(
                        "cold_start" to true,
                        "premium_status" to status,
                        "experiment_variant" to flags.paywallExperimentVariant,
                    ),
                )
            )
            analyticsTracker.setUserProperty("premium_status", status)
            analyticsTracker.setUserProperty("onboarding_completed", onboarded.toString())
            analyticsTracker.setUserProperty("experiment_variant", flags.paywallExperimentVariant)
        }
        viewModelScope.launch {
            combine(
                paywallRepository.premium,
                featureFlagRepository.flags,
                userPreferencesRepository.onboardingCompleted,
            ) { premium, flags, onboarded -> Triple(premium, flags, onboarded) }
                .collect { (premium, flags, onboarded) ->
                    analyticsTracker.setUserProperty("premium_status", if (premium) "pro_mock" else "free")
                    analyticsTracker.setUserProperty("onboarding_completed", onboarded.toString())
                    analyticsTracker.setUserProperty("experiment_variant", flags.paywallExperimentVariant)
                }
        }
        viewModelScope.launch {
            var previous: Boolean? = null
            userPreferencesRepository.onboardingCompleted.collect { completed ->
                if (previous == false && completed) {
                    val flags = featureFlagRepository.flags.first()
                    if (flags.paywallEnabled && flags.paywallShowOnboardingOffer && !paywallRepository.isPremium()) {
                        analyticsTracker.track(
                            AnalyticsEvent(
                                name = "experiment_exposure",
                                params = mapOf(
                                    "experiment" to "onboarding_offer",
                                    "variant" to "enabled",
                                    "placement" to "onboarding_offer",
                                ),
                            )
                        )
                        _pendingPaywallPlacement.value = "onboarding_offer"
                    }
                }
                previous = completed
            }
        }
    }

    fun selectLanguage(code: String) {
        viewModelScope.launch { userPreferencesRepository.setLanguageCode(code) }
    }

    fun consumePendingPaywall() {
        _pendingPaywallPlacement.value = null
    }

    fun onPaywallClosedWithoutPurchase(activity: Activity) {
        inAppInterstitialCoordinator.maybeShow(activity, viewModelScope)
    }
}
