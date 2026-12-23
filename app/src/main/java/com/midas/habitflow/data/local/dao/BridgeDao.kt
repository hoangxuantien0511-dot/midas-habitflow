package com.midas.habitflow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.midas.habitflow.data.local.entity.BridgeDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BridgeDao {
    @Query("SELECT * FROM calendar_bridges ORDER BY localDate ASC")
    fun observeAll(): Flow<List<BridgeDayEntity>>

    @Query("SELECT localDate FROM calendar_bridges")
    suspend fun getDates(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: BridgeDayEntity): Long
}
