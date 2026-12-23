package com.midas.habitflow.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.midas.habitflow.core.time.AndroidTimeProvider
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.data.firebase.LocalFeatureFlagRepository
import com.midas.habitflow.data.firebase.LogcatAnalyticsTracker
import com.midas.habitflow.data.prefs.userPreferencesDataStore
import com.midas.habitflow.data.repository.DataStorePaywallRepository
import com.midas.habitflow.data.repository.DataStoreUserPreferencesRepository
import com.midas.habitflow.data.repository.RoomBridgeRepository
import com.midas.habitflow.data.repository.RoomCheckInRepository
import com.midas.habitflow.data.repository.RoomClockStateRepository
import com.midas.habitflow.data.repository.RoomHabitRepository
import com.midas.habitflow.domain.repository.AnalyticsTracker
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.ClockStateRepository
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.repository.PaywallRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: AndroidTimeProvider): TimeProvider

    @Binds
    @Singleton
    abstract fun bindHabitRepository(impl: RoomHabitRepository): HabitRepository

    @Binds
    @Singleton
    abstract fun bindCheckInRepository(impl: RoomCheckInRepository): CheckInRepository

    @Binds
    @Singleton
    abstract fun bindBridgeRepository(impl: RoomBridgeRepository): BridgeRepository

    @Binds
    @Singleton
    abstract fun bindClockStateRepository(impl: RoomClockStateRepository): ClockStateRepository

    @Binds
    @Singleton
    abstract fun bindPaywallRepository(impl: DataStorePaywallRepository): PaywallRepository

    @Binds
    @Singleton
    abstract fun bindFeatureFlagRepository(impl: LocalFeatureFlagRepository): FeatureFlagRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsTracker(impl: LogcatAnalyticsTracker): AnalyticsTracker

    companion object {
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.userPreferencesDataStore
    }
}
