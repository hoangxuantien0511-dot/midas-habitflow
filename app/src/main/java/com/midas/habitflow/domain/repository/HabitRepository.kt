package com.midas.habitflow.domain.repository

import com.midas.habitflow.domain.model.Habit
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface HabitRepository {
    fun observeAll(): Flow<List<Habit>>
    fun observeActive(): Flow<List<Habit>>
    suspend fun getById(id: Long): Habit?
    suspend fun insert(habit: Habit): Long
    suspend fun update(habit: Habit)
    suspend fun archive(id: Long, archivedAt: Instant)
    suspend fun delete(id: Long)
}
