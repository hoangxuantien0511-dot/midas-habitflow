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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreUserPreferencesRepositoryTest {
    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStoreUserPreferencesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        file = File(context.cacheDir, "user-prefs-test-${UUID.randomUUID()}.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = DataStoreUserPreferencesRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun onboarding_completed_defaults_false_and_persists_round_trip() = runBlocking {
        assertFalse(repository.onboardingCompleted.first())

        repository.setOnboardingCompleted(true)

        assertTrue(repository.onboardingCompleted.first())
        assertEquals(true, dataStore.data.first()[PreferenceKeys.ONBOARDING_COMPLETED])

        repository.setOnboardingCompleted(false)

        assertFalse(repository.onboardingCompleted.first())
        assertEquals(false, dataStore.data.first()[PreferenceKeys.ONBOARDING_COMPLETED])
    }

    @Test
    fun soft_prompt_and_last_interstitial_persist_round_trip() = runBlocking {
        assertFalse(repository.paywallSoftPromptShown.first())
        assertEquals(null, repository.lastInterstitialShownAt.first())

        repository.setPaywallSoftPromptShown(true)
        repository.setLastInterstitialShownAt(1_700_000_000_000L)

        assertTrue(repository.paywallSoftPromptShown.first())
        assertEquals(1_700_000_000_000L, repository.lastInterstitialShownAt.first())
        assertEquals(true, dataStore.data.first()[PreferenceKeys.PAYWALL_SOFT_PROMPT_SHOWN])
        assertEquals(
            1_700_000_000_000L,
            dataStore.data.first()[PreferenceKeys.LAST_INTERSTITIAL_SHOWN_AT],
        )

        repository.setPaywallSoftPromptShown(false)
        repository.setLastInterstitialShownAt(1_700_000_777_000L)

        assertFalse(repository.paywallSoftPromptShown.first())
        assertEquals(1_700_000_777_000L, repository.lastInterstitialShownAt.first())
    }

    @Test
    fun language_code_defaults_null_and_persists_round_trip() = runBlocking {
        assertEquals(null, repository.languageCode.first())

        repository.setLanguageCode("")

        assertEquals("", repository.languageCode.first())
        assertEquals("", dataStore.data.first()[PreferenceKeys.LANGUAGE_CODE])

        repository.setLanguageCode("vi")

        assertEquals("vi", repository.languageCode.first())
        assertEquals("vi", dataStore.data.first()[PreferenceKeys.LANGUAGE_CODE])
    }

    @Test
    fun last_app_open_persists_round_trip() = runBlocking {
        assertEquals(null, repository.lastAppOpenShownAt.first())

        repository.setLastAppOpenShownAt(1_700_000_123_000L)

        assertEquals(1_700_000_123_000L, repository.lastAppOpenShownAt.first())
        assertEquals(
            1_700_000_123_000L,
            dataStore.data.first()[PreferenceKeys.LAST_APP_OPEN_SHOWN_AT],
        )
    }
}
