package com.midas.habitflow.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val onboardingCompleted: Flow<Boolean>
    val paywallSoftPromptShown: Flow<Boolean>
    val lastInterstitialShownAt: Flow<Long?>
    val lastAppOpenShownAt: Flow<Long?>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setPaywallSoftPromptShown(shown: Boolean)
    suspend fun setLastInterstitialShownAt(epochMillis: Long)
    suspend fun setLastAppOpenShownAt(epochMillis: Long)
}
