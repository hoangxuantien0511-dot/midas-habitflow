package com.midas.habitflow.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.midas.habitflow.data.prefs.PreferenceKeys
import com.midas.habitflow.domain.repository.RewardSlotRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

class DataStoreRewardSlotRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : RewardSlotRepository {
    override suspend fun bonusSlotsFor(localDate: LocalDate): Int {
        val prefs = dataStore.data.first()
        return if (prefs[PreferenceKeys.REWARD_BONUS_DATE] == localDate.toString()) {
            (prefs[PreferenceKeys.REWARD_BONUS_SLOTS] ?: 0).coerceIn(0, RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY)
        } else {
            0
        }
    }

    override suspend fun grantBonusSlot(localDate: LocalDate) {
        dataStore.edit { prefs ->
            val sameDay = prefs[PreferenceKeys.REWARD_BONUS_DATE] == localDate.toString()
            val current = if (sameDay) prefs[PreferenceKeys.REWARD_BONUS_SLOTS] ?: 0 else 0
            prefs[PreferenceKeys.REWARD_BONUS_DATE] = localDate.toString()
            prefs[PreferenceKeys.REWARD_BONUS_SLOTS] =
                (current + 1).coerceAtMost(RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY)
        }
    }
}
