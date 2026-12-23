package com.midas.habitflow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.midas.habitflow.data.local.entity.CheckInEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_ins ORDER BY localDate ASC, id ASC")
    fun observeAll(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE habitId = :habitId ORDER BY localDate ASC, id ASC")
    fun observeForHabit(habitId: Long): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE habitId = :habitId AND localDate = :localDate LIMIT 1")
    suspend fun getForDate(habitId: Long, localDate: String): CheckInEntity?

    @Query("SELECT localDate FROM check_ins WHERE habitId = :habitId")
    suspend fun getDatesForHabit(habitId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: CheckInEntity): Long

    @Query("DELETE FROM check_ins WHERE habitId = :habitId AND localDate = :localDate")
    suspend fun deleteForDate(habitId: Long, localDate: String): Int
}
