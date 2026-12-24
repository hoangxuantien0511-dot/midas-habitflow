package com.midas.habitflow.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.midas.habitflow.data.prefs.PreferenceKeys
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {
    override val onboardingCompleted: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.ONBOARDING_COMPLETED] ?: false }

    override val languageCode: Flow<String?> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.LANGUAGE_CODE] }

    override val paywallSoftPromptShown: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.PAYWALL_SOFT_PROMPT_SHOWN] ?: false }

    override val lastInterstitialShownAt: Flow<Long?> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.LAST_INTERSTITIAL_SHOWN_AT] }

    override val lastAppOpenShownAt: Flow<Long?> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.LAST_APP_OPEN_SHOWN_AT] }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.ONBOARDING_COMPLETED] = completed
        }
    }

    override suspend fun setLanguageCode(code: String) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.LANGUAGE_CODE] = code
        }
    }

    override suspend fun setPaywallSoftPromptShown(shown: Boolean) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.PAYWALL_SOFT_PROMPT_SHOWN] = shown
        }
    }

    override suspend fun setLastInterstitialShownAt(epochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.LAST_INTERSTITIAL_SHOWN_AT] = epochMillis
        }
    }

    override suspend fun setLastAppOpenShownAt(epochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.LAST_APP_OPEN_SHOWN_AT] = epochMillis
        }
    }
}
