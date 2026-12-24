package com.midas.habitflow.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.analytics
import com.google.firebase.remoteconfig.remoteConfig
import com.midas.habitflow.BuildConfig
import com.midas.habitflow.ads.AdClock
import com.midas.habitflow.ads.AdConsentGate
import com.midas.habitflow.ads.AdNetworkRouter
import com.midas.habitflow.ads.AdsInitializer
import com.midas.habitflow.ads.AndroidNetworkStatus
import com.midas.habitflow.ads.AppOpenAdSource
import com.midas.habitflow.ads.GmaAppOpenSource
import com.midas.habitflow.ads.GmaInterstitialSource
import com.midas.habitflow.ads.GmaNativeSource
import com.midas.habitflow.ads.GmaRewardedSource
import com.midas.habitflow.ads.InAppAdRouter
import com.midas.habitflow.ads.NativeAdSource
import com.midas.habitflow.ads.NetworkStatus
import com.midas.habitflow.ads.RewardedAdSource
import com.midas.habitflow.ads.SystemAdClock
import com.midas.habitflow.ads.UnityInterstitialSource
import com.midas.habitflow.core.time.AndroidTimeProvider
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.data.firebase.CompositeAnalyticsTracker
import com.midas.habitflow.data.firebase.DataStoreRemoteConfigCache
import com.midas.habitflow.data.firebase.DebugOverriddenFeatureFlagRepository
import com.midas.habitflow.data.firebase.FirebaseAnalyticsTracker
import com.midas.habitflow.data.firebase.FirebaseFeatureFlagRepository
import com.midas.habitflow.data.firebase.LocalFeatureFlagRepository
import com.midas.habitflow.data.firebase.LogcatAnalyticsTracker
import com.midas.habitflow.data.prefs.DataStoreDebugAdOverrides
import com.midas.habitflow.data.prefs.DebugAdOverrides
import com.midas.habitflow.data.prefs.userPreferencesDataStore
import com.midas.habitflow.data.repository.DataStorePaywallRepository
import com.midas.habitflow.data.repository.DataStoreRewardSlotRepository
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
import com.midas.habitflow.domain.repository.RewardSlotRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.reminder.AlarmReminderScheduler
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
    abstract fun bindUserPreferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindRewardSlotRepository(impl: DataStoreRewardSlotRepository): RewardSlotRepository

    @Binds
    @Singleton
    abstract fun bindAppOpenAdSource(impl: GmaAppOpenSource): AppOpenAdSource

    @Binds
    @Singleton
    abstract fun bindRewardedAdSource(impl: GmaRewardedSource): RewardedAdSource

    @Binds
    @Singleton
    abstract fun bindAdClock(impl: SystemAdClock): AdClock

    @Binds
    @Singleton
    abstract fun bindNetworkStatus(impl: AndroidNetworkStatus): NetworkStatus

    @Binds
    @Singleton
    abstract fun bindAdConsentGate(impl: AdsInitializer): AdConsentGate

    @Binds
    @Singleton
    abstract fun bindNativeAdSource(impl: GmaNativeSource): NativeAdSource

    @Binds
    @Singleton
    abstract fun bindDebugAdOverrides(impl: DataStoreDebugAdOverrides): DebugAdOverrides

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    companion object {
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.userPreferencesDataStore

        @Provides
        @Singleton
        @InAppAdRouter
        fun provideInAppAdRouter(@ApplicationContext context: Context): AdNetworkRouter =
            AdNetworkRouter(listOf(GmaInterstitialSource(), UnityInterstitialSource(context)))

        @Provides
        @Singleton
        fun provideAnalyticsTracker(@ApplicationContext context: Context): AnalyticsTracker {
            val logcat = LogcatAnalyticsTracker()
            if (!BuildConfig.FIREBASE_ENABLED) return logcat
            val firebase = runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) return@runCatching null
                FirebaseAnalyticsTracker(Firebase.analytics)
            }.getOrNull() ?: return logcat
            return CompositeAnalyticsTracker(listOf(logcat, firebase))
        }

        @Provides
        @Singleton
        fun provideFeatureFlagRepository(
            @ApplicationContext context: Context,
            analyticsTracker: AnalyticsTracker,
            dataStore: DataStore<Preferences>,
            debugAdOverrides: DebugAdOverrides,
        ): FeatureFlagRepository {
            val base = if (!BuildConfig.FIREBASE_ENABLED) {
                LocalFeatureFlagRepository()
            } else {
                runCatching {
                    if (FirebaseApp.getApps(context).isEmpty()) return@runCatching null
                    FirebaseFeatureFlagRepository(
                        remoteConfig = Firebase.remoteConfig,
                        analyticsTracker = analyticsTracker,
                        debug = BuildConfig.DEBUG,
                        cache = DataStoreRemoteConfigCache(dataStore),
                    )
                }.getOrNull() ?: LocalFeatureFlagRepository()
            }
            return if (BuildConfig.DEBUG) DebugOverriddenFeatureFlagRepository(base, debugAdOverrides) else base
        }
    }
}
