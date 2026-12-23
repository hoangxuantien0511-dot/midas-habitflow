package com.midas.habitflow.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.midas.habitflow.data.local.dao.BridgeDao
import com.midas.habitflow.data.local.dao.CheckInDao
import com.midas.habitflow.data.local.dao.HabitDao
import com.midas.habitflow.data.local.dao.ZoneObservationDao
import com.midas.habitflow.data.local.entity.BridgeDayEntity
import com.midas.habitflow.data.local.entity.CheckInEntity
import com.midas.habitflow.data.local.entity.HabitEntity
import com.midas.habitflow.data.local.entity.ZoneObservationEntity

@Database(
    entities = [
        HabitEntity::class,
        CheckInEntity::class,
        BridgeDayEntity::class,
        ZoneObservationEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class HabitFlowDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun checkInDao(): CheckInDao
    abstract fun bridgeDao(): BridgeDao
    abstract fun zoneObservationDao(): ZoneObservationDao
}
