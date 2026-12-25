package com.midas.habitflow.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

object PreferenceKeys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val LANGUAGE_CODE = stringPreferencesKey("language_code")
    val PREMIUM_MOCK = booleanPreferencesKey("premium_mock")
    val PREMIUM_PLAN_ID = stringPreferencesKey("premium_plan_id")
    val PREMIUM_ACTIVATED_AT = longPreferencesKey("premium_activated_at")
    val PAYWALL_SOFT_PROMPT_SHOWN = booleanPreferencesKey("paywall_soft_prompt_shown")
    val LAST_INTERSTITIAL_SHOWN_AT = longPreferencesKey("last_interstitial_shown_at")
    val LAST_APP_OPEN_SHOWN_AT = longPreferencesKey("last_app_open_shown_at")
    val REWARD_BONUS_DATE = stringPreferencesKey("reward_bonus_date")
    val REWARD_BONUS_SLOTS = intPreferencesKey("reward_bonus_slots")
    val RC_LAST_GOOD = stringPreferencesKey("rc_last_good")
    val DEBUG_OVERRIDE_ADS_ENABLED = stringPreferencesKey("debug_override_ads_enabled")
    val DEBUG_OVERRIDE_INTER_OPEN = stringPreferencesKey("debug_override_inter_open")
    val DEBUG_OVERRIDE_INTER_INAPP = stringPreferencesKey("debug_override_inter_inapp")
    val DEBUG_OVERRIDE_APP_OPEN = stringPreferencesKey("debug_override_app_open")
    val DEBUG_OVERRIDE_REWARDED = stringPreferencesKey("debug_override_rewarded")
    val DEBUG_OVERRIDE_NATIVE_HOME = stringPreferencesKey("debug_override_native_home")
    val DEBUG_OVERRIDE_NATIVE_LANGUAGE_1 = stringPreferencesKey("debug_override_native_language_1")
    val DEBUG_OVERRIDE_NATIVE_LANGUAGE_2 = stringPreferencesKey("debug_override_native_language_2")
    val DEBUG_OVERRIDE_NATIVE_ONBOARDING_FULL = stringPreferencesKey("debug_override_native_onboarding_full")
    val DEBUG_OVERRIDE_BANNER_HABIT_DETAIL = stringPreferencesKey("debug_override_banner_habit_detail")
    val REMINDER_SCHEDULED_IDS = stringSetPreferencesKey("reminder_scheduled_ids")
}
