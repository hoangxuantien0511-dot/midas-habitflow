package com.midas.habitflow.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.midas.habitflow.data.prefs.PreferenceKeys
import com.midas.habitflow.domain.repository.PaywallRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class DataStorePaywallRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PaywallRepository {
    override val premium: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.PREMIUM_MOCK] ?: false }

    override val planId: Flow<String?> =
        dataStore.data.map { prefs -> prefs[PreferenceKeys.PREMIUM_PLAN_ID] }

    override suspend fun isPremium(): Boolean = premium.first()

    override suspend fun activateMock(planId: String, activatedAt: Instant) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.PREMIUM_MOCK] = true
            prefs[PreferenceKeys.PREMIUM_PLAN_ID] = planId
            prefs[PreferenceKeys.PREMIUM_ACTIVATED_AT] = activatedAt.toEpochMilli()
        }
    }

    override suspend fun reset() {
        dataStore.edit { prefs ->
            prefs.remove(PreferenceKeys.PREMIUM_MOCK)
            prefs.remove(PreferenceKeys.PREMIUM_PLAN_ID)
            prefs.remove(PreferenceKeys.PREMIUM_ACTIVATED_AT)
        }
    }
}
