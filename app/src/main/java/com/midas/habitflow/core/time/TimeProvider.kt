package com.midas.habitflow.core.time

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TodaySnapshot(
    val instant: Instant,
    val zoneId: ZoneId,
    val today: LocalDate,
)

interface TimeProvider {
    fun now(): Instant
    fun currentZone(): ZoneId
    fun today(): LocalDate = now().atZone(currentZone()).toLocalDate()
    fun observeToday(): Flow<TodaySnapshot>
}
