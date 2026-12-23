package com.midas.habitflow.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.BuildConfig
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val premium: Boolean = false,
    val planId: String? = null,
    val paywallEnabled: Boolean = true,
    val adsEnabled: Boolean = true,
    val freeHabitLimit: Long = 3,
    val adNetworkPriority: String = "admob",
    val paywallExperimentVariant: String = "control",
    val paywallDefaultPlan: String = "annual",
    val annualPrice: String = "$29.99/year",
    val weeklyPrice: String = "$4.99/week",
    val message: String? = null,
    val versionName: String = BuildConfig.VERSION_NAME,
    val debugBuild: Boolean = BuildConfig.DEBUG,
    val firebaseEnabled: Boolean = BuildConfig.FIREBASE_ENABLED,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    paywallRepository: PaywallRepository,
    private val featureFlagRepository: FeatureFlagRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val resetDemoUseCase: ResetDemoUseCase,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        paywallRepository.premium,
        paywallRepository.planId,
        featureFlagRepository.flags,
        message,
    ) { premium, planId, flags, localMessage ->
        SettingsUiState(
            premium = premium,
            planId = planId,
            paywallEnabled = flags.paywallEnabled,
            adsEnabled = flags.adsEnabled,
            freeHabitLimit = flags.freeHabitLimit,
            adNetworkPriority = flags.adNetworkPriority,
            paywallExperimentVariant = flags.paywallExperimentVariant,
            paywallDefaultPlan = flags.paywallDefaultPlan,
            annualPrice = flags.paywallAnnualPrice,
            weeklyPrice = flags.paywallWeeklyPrice,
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

    fun clearMessage() {
        message.value = null
    }
}
