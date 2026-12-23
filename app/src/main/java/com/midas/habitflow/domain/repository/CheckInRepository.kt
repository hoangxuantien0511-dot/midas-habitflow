package com.midas.habitflow.domain.repository

import com.midas.habitflow.domain.model.CheckIn
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface CheckInRepository {
    fun observeAll(): Flow<List<CheckIn>>
    fun observeForHabit(habitId: Long): Flow<List<CheckIn>>
    suspend fun getForDate(habitId: Long, date: LocalDate): CheckIn?
    suspend fun getDatesForHabit(habitId: Long): Set<LocalDate>
    suspend fun insert(checkIn: CheckIn): Long
    suspend fun delete(habitId: Long, date: LocalDate): Int
}

interface BridgeRepository {
    fun observeAll(): Flow<List<com.midas.habitflow.domain.model.BridgeDay>>
    suspend fun getDates(): Set<LocalDate>
    suspend fun insertIfAbsent(localDate: LocalDate, reason: String, createdAt: Instant): Boolean
}

interface ClockStateRepository {
    suspend fun getObservation(): com.midas.habitflow.domain.model.ZoneObservation?
    suspend fun saveObservation(observation: com.midas.habitflow.domain.model.ZoneObservation)
}
