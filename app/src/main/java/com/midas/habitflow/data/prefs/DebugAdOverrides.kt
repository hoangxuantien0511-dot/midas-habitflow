package com.midas.habitflow.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class DebugOverrideState(
    val adsEnabled: Boolean? = null,
    val interstitialOpenEnabled: Boolean? = null,
    val interstitialInAppEnabled: Boolean? = null,
    val appOpenEnabled: Boolean? = null,
    val rewardedEnabled: Boolean? = null,
    val nativeHomeEnabled: Boolean? = null,
    val nativeLanguage1Enabled: Boolean? = null,
    val nativeLanguage2Enabled: Boolean? = null,
    val nativeOnboardingFullEnabled: Boolean? = null,
    val bannerHabitDetailEnabled: Boolean? = null,
) {
    val isActive: Boolean
        get() = adsEnabled != null ||
            interstitialOpenEnabled != null ||
            interstitialInAppEnabled != null ||
            appOpenEnabled != null ||
            rewardedEnabled != null ||
            nativeHomeEnabled != null ||
            nativeLanguage1Enabled != null ||
            nativeLanguage2Enabled != null ||
            nativeOnboardingFullEnabled != null ||
            bannerHabitDetailEnabled != null
}

interface DebugAdOverrides {
    val overrides: Flow<DebugOverrideState>
    suspend fun setAdsEnabled(value: Boolean?)
    suspend fun setInterstitialOpenEnabled(value: Boolean?)
    suspend fun setInterstitialInAppEnabled(value: Boolean?)
    suspend fun setAppOpenEnabled(value: Boolean?)
    suspend fun setRewardedEnabled(value: Boolean?)
    suspend fun setNativeHomeEnabled(value: Boolean?)
    suspend fun setNativeLanguage1Enabled(value: Boolean?)
    suspend fun setNativeLanguage2Enabled(value: Boolean?)
    suspend fun setNativeOnboardingFullEnabled(value: Boolean?)
    suspend fun setBannerHabitDetailEnabled(value: Boolean?)
    suspend fun clear()
}

@Singleton
class DataStoreDebugAdOverrides @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : DebugAdOverrides {
    override val overrides: Flow<DebugOverrideState> = dataStore.data.map { prefs ->
        DebugOverrideState(
            adsEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED]?.toBooleanStrictOrNull(),
            interstitialOpenEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_INTER_OPEN]?.toBooleanStrictOrNull(),
            interstitialInAppEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_INTER_INAPP]?.toBooleanStrictOrNull(),
            appOpenEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_APP_OPEN]?.toBooleanStrictOrNull(),
            rewardedEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_REWARDED]?.toBooleanStrictOrNull(),
            nativeHomeEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_NATIVE_HOME]?.toBooleanStrictOrNull(),
            nativeLanguage1Enabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_1]?.toBooleanStrictOrNull(),
            nativeLanguage2Enabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_2]?.toBooleanStrictOrNull(),
            nativeOnboardingFullEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_NATIVE_ONBOARDING_FULL]?.toBooleanStrictOrNull(),
            bannerHabitDetailEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_BANNER_HABIT_DETAIL]?.toBooleanStrictOrNull(),
        )
    }

    override suspend fun setAdsEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED, value)

    override suspend fun setInterstitialOpenEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_INTER_OPEN, value)

    override suspend fun setInterstitialInAppEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_INTER_INAPP, value)

    override suspend fun setAppOpenEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_APP_OPEN, value)

    override suspend fun setRewardedEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_REWARDED, value)

    override suspend fun setNativeHomeEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_HOME, value)

    override suspend fun setNativeLanguage1Enabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_1, value)

    override suspend fun setNativeLanguage2Enabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_2, value)

    override suspend fun setNativeOnboardingFullEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_ONBOARDING_FULL, value)

    override suspend fun setBannerHabitDetailEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_BANNER_HABIT_DETAIL, value)

    override suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_INTER_OPEN)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_INTER_INAPP)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_APP_OPEN)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_REWARDED)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_HOME)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_1)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_LANGUAGE_2)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_ONBOARDING_FULL)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_BANNER_HABIT_DETAIL)
        }
    }

    private suspend fun write(key: Preferences.Key<String>, value: Boolean?) {
        dataStore.edit { prefs ->
            if (value == null) prefs.remove(key) else prefs[key] = value.toString()
        }
    }
}
