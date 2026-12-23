package com.midas.habitflow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.midas.habitflow.data.local.entity.ZoneObservationEntity

@Dao
interface ZoneObservationDao {
    @Query("SELECT * FROM zone_observations WHERE id = 1 LIMIT 1")
    suspend fun get(): ZoneObservationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ZoneObservationEntity)
}
