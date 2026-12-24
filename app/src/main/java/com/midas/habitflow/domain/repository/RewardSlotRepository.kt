package com.midas.habitflow.domain.repository

import java.time.LocalDate

interface RewardSlotRepository {
    suspend fun bonusSlotsFor(localDate: LocalDate): Int
    suspend fun grantBonusSlot(localDate: LocalDate)

    companion object {
        const val MAX_BONUS_SLOTS_PER_DAY = 1
    }
}
