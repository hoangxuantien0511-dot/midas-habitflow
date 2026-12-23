package com.midas.habitflow.domain.usecase

import com.midas.habitflow.domain.repository.AnalyticsEvent
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EvaluateSoftPromptUseCase @Inject constructor(
    private val featureFlagRepository: FeatureFlagRepository,
    private val paywallRepository: PaywallRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val checkInRepository: CheckInRepository,
    private val analyticsTracker: AnalyticsTracker,
) {
    suspend operator fun invoke(): Boolean {
        val flags = featureFlagRepository.flags.first()
        val threshold = flags.paywallSoftPromptAfterCheckins
        if (threshold <= 0 || !flags.paywallEnabled) return false
        if (paywallRepository.isPremium()) return false
        if (userPreferencesRepository.paywallSoftPromptShown.first()) return false
        val totalCheckIns = checkInRepository.observeAll().first().size
        if (totalCheckIns < threshold) return false
        userPreferencesRepository.setPaywallSoftPromptShown(true)
        analyticsTracker.track(
            AnalyticsEvent(
                name = "experiment_exposure",
                params = mapOf(
                    "experiment" to "soft_prompt_after_checkins",
                    "variant" to threshold.toString(),
                    "placement" to "soft_prompt",
                ),
            )
        )
        return true
    }
}
