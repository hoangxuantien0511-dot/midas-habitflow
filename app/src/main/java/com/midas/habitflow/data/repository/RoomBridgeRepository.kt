package com.midas.habitflow.data.repository

import com.midas.habitflow.data.local.dao.BridgeDao
import com.midas.habitflow.data.local.dao.ZoneObservationDao
import com.midas.habitflow.data.local.entity.BridgeDayEntity
import com.midas.habitflow.data.local.toDomain
import com.midas.habitflow.data.local.toEntity
import com.midas.habitflow.domain.model.BridgeDay
import com.midas.habitflow.domain.model.ZoneObservation
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.ClockStateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class RoomBridgeRepository @Inject constructor(
    private val dao: BridgeDao,
) : BridgeRepository {
    override fun observeAll(): Flow<List<BridgeDay>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDates(): Set<LocalDate> =
        dao.getDates().map { LocalDate.parse(it) }.toSet()

    override suspend fun insertIfAbsent(
        localDate: LocalDate,
        reason: String,
        createdAt: Instant,
    ): Boolean {
        val rowId = dao.insert(
            BridgeDayEntity(
                localDate = localDate.toString(),
                reason = reason,
                createdAt = createdAt.toEpochMilli(),
            )
        )
        return rowId != -1L
    }
}

class RoomClockStateRepository @Inject constructor(
    private val dao: ZoneObservationDao,
) : ClockStateRepository {
    override suspend fun getObservation(): ZoneObservation? = dao.get()?.toDomain()

    override suspend fun saveObservation(observation: ZoneObservation) =
        dao.upsert(observation.toEntity())
}
