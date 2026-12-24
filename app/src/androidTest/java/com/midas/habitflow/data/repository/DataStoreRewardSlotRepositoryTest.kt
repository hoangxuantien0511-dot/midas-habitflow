package com.midas.habitflow.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midas.habitflow.domain.repository.RewardSlotRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreRewardSlotRepositoryTest {
    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: DataStoreRewardSlotRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        file = File(context.cacheDir, "reward-slots-test-${UUID.randomUUID()}.preferences_pb")
        val dataStore: DataStore<Preferences> =
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = DataStoreRewardSlotRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun bonus_slot_is_capped_per_day_and_resets_on_next_day() = runBlocking {
        val day = LocalDate.of(2026, 12, 24)
        assertEquals(0, repository.bonusSlotsFor(day))

        repository.grantBonusSlot(day)
        assertEquals(1, repository.bonusSlotsFor(day))

        repository.grantBonusSlot(day)
        assertEquals(
            RewardSlotRepository.MAX_BONUS_SLOTS_PER_DAY,
            repository.bonusSlotsFor(day),
        )

        assertEquals(0, repository.bonusSlotsFor(day.plusDays(1)))
        repository.grantBonusSlot(day.plusDays(1))
        assertEquals(1, repository.bonusSlotsFor(day.plusDays(1)))
        assertEquals(0, repository.bonusSlotsFor(day))
    }
}
