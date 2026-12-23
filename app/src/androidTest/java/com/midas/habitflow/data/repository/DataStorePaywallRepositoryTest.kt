package com.midas.habitflow.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midas.habitflow.data.prefs.PreferenceKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStorePaywallRepositoryTest {
    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStorePaywallRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        file = File(context.cacheDir, "paywall-test-${UUID.randomUUID()}.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = DataStorePaywallRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun mock_purchase_persists_keys_and_reset_clears_entitlement() = runBlocking {
        assertFalse(repository.isPremium())
        assertNull(repository.planId.first())

        repository.activateMock("annual", Instant.ofEpochMilli(1_234L))

        assertTrue(repository.isPremium())
        assertEquals("annual", repository.planId.first())
        val stored = dataStore.data.first()
        assertEquals(true, stored[PreferenceKeys.PREMIUM_MOCK])
        assertEquals("annual", stored[PreferenceKeys.PREMIUM_PLAN_ID])
        assertEquals(1_234L, stored[PreferenceKeys.PREMIUM_ACTIVATED_AT])

        repository.reset()

        assertFalse(repository.isPremium())
        assertNull(repository.planId.first())
        assertNull(dataStore.data.first()[PreferenceKeys.PREMIUM_ACTIVATED_AT])
    }
}
