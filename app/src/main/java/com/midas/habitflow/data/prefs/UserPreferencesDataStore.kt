package com.midas.habitflow.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

object PreferenceKeys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val PREMIUM_MOCK = booleanPreferencesKey("premium_mock")
    val PREMIUM_PLAN_ID = stringPreferencesKey("premium_plan_id")
    val PREMIUM_ACTIVATED_AT = longPreferencesKey("premium_activated_at")
    val PAYWALL_SOFT_PROMPT_SHOWN = booleanPreferencesKey("paywall_soft_prompt_shown")
    val LAST_INTERSTITIAL_SHOWN_AT = longPreferencesKey("last_interstitial_shown_at")
    val RC_LAST_GOOD = stringPreferencesKey("rc_last_good")
    val DEBUG_OVERRIDE_ADS_ENABLED = stringPreferencesKey("debug_override_ads_enabled")
    val DEBUG_OVERRIDE_BANNER_HOME = stringPreferencesKey("debug_override_banner_home")
    val DEBUG_OVERRIDE_BANNER_INSIGHTS = stringPreferencesKey("debug_override_banner_insights")
    val DEBUG_OVERRIDE_NATIVE_INSIGHTS = stringPreferencesKey("debug_override_native_insights")
}
