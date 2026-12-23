package com.midas.habitflow.data.repository

import com.midas.habitflow.data.local.dao.CheckInDao
import com.midas.habitflow.data.local.toDomain
import com.midas.habitflow.data.local.toEntity
import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.domain.repository.CheckInRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomCheckInRepository @Inject constructor(
    private val dao: CheckInDao,
) : CheckInRepository {
    override fun observeAll(): Flow<List<CheckIn>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeForHabit(habitId: Long): Flow<List<CheckIn>> =
        dao.observeForHabit(habitId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getForDate(habitId: Long, date: LocalDate): CheckIn? =
        dao.getForDate(habitId, date.toString())?.toDomain()

    override suspend fun getDatesForHabit(habitId: Long): Set<LocalDate> =
        dao.getDatesForHabit(habitId).map { LocalDate.parse(it) }.toSet()

    override suspend fun insert(checkIn: CheckIn): Long = dao.insert(checkIn.toEntity())

    override suspend fun delete(habitId: Long, date: LocalDate): Int =
        dao.deleteForDate(habitId, date.toString())
}
