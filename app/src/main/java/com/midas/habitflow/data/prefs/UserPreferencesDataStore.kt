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
}
