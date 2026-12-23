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
    val bannerHomeEnabled: Boolean? = null,
    val bannerInsightsEnabled: Boolean? = null,
    val nativeInsightsEnabled: Boolean? = null,
) {
    val isActive: Boolean
        get() = adsEnabled != null ||
            bannerHomeEnabled != null ||
            bannerInsightsEnabled != null ||
            nativeInsightsEnabled != null
}

interface DebugAdOverrides {
    val overrides: Flow<DebugOverrideState>
    suspend fun setAdsEnabled(value: Boolean?)
    suspend fun setBannerHomeEnabled(value: Boolean?)
    suspend fun setBannerInsightsEnabled(value: Boolean?)
    suspend fun setNativeInsightsEnabled(value: Boolean?)
    suspend fun clear()
}

@Singleton
class DataStoreDebugAdOverrides @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : DebugAdOverrides {
    override val overrides: Flow<DebugOverrideState> = dataStore.data.map { prefs ->
        DebugOverrideState(
            adsEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED]?.toBooleanStrictOrNull(),
            bannerHomeEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_BANNER_HOME]?.toBooleanStrictOrNull(),
            bannerInsightsEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_BANNER_INSIGHTS]?.toBooleanStrictOrNull(),
            nativeInsightsEnabled = prefs[PreferenceKeys.DEBUG_OVERRIDE_NATIVE_INSIGHTS]?.toBooleanStrictOrNull(),
        )
    }

    override suspend fun setAdsEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED, value)

    override suspend fun setBannerHomeEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_BANNER_HOME, value)

    override suspend fun setBannerInsightsEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_BANNER_INSIGHTS, value)

    override suspend fun setNativeInsightsEnabled(value: Boolean?) =
        write(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_INSIGHTS, value)

    override suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_ADS_ENABLED)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_BANNER_HOME)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_BANNER_INSIGHTS)
            prefs.remove(PreferenceKeys.DEBUG_OVERRIDE_NATIVE_INSIGHTS)
        }
    }

    private suspend fun write(key: Preferences.Key<String>, value: Boolean?) {
        dataStore.edit { prefs ->
            if (value == null) prefs.remove(key) else prefs[key] = value.toString()
        }
    }
}
