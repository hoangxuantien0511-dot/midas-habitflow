package com.midas.habitflow.di

import android.content.Context
import androidx.room.Room
import com.midas.habitflow.data.local.HabitFlowDatabase
import com.midas.habitflow.data.local.dao.BridgeDao
import com.midas.habitflow.data.local.dao.CheckInDao
import com.midas.habitflow.data.local.dao.HabitDao
import com.midas.habitflow.data.local.dao.ZoneObservationDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HabitFlowDatabase =
        Room.databaseBuilder(context, HabitFlowDatabase::class.java, "habitflow.db")
            .addMigrations(HabitFlowDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideHabitDao(database: HabitFlowDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideCheckInDao(database: HabitFlowDatabase): CheckInDao = database.checkInDao()

    @Provides
    fun provideBridgeDao(database: HabitFlowDatabase): BridgeDao = database.bridgeDao()

    @Provides
    fun provideZoneObservationDao(database: HabitFlowDatabase): ZoneObservationDao =
        database.zoneObservationDao()
}
