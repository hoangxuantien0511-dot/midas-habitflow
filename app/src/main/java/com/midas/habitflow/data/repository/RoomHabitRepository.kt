package com.midas.habitflow.data.repository

import com.midas.habitflow.data.local.dao.HabitDao
import com.midas.habitflow.data.local.toDomain
import com.midas.habitflow.data.local.toEntity
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class RoomHabitRepository @Inject constructor(
    private val dao: HabitDao,
) : HabitRepository {
    override fun observeAll(): Flow<List<Habit>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActive(): Flow<List<Habit>> =
        dao.observeActive().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): Habit? = dao.getById(id)?.toDomain()

    override suspend fun insert(habit: Habit): Long = dao.insert(habit.toEntity())

    override suspend fun update(habit: Habit) = dao.update(habit.toEntity())

    override suspend fun archive(id: Long, archivedAt: Instant) =
        dao.archive(id, archivedAt.toEpochMilli())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}
