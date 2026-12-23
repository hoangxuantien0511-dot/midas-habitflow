package com.midas.habitflow.testing

import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.core.time.TodaySnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class FakeTimeProvider(
    initialInstant: Instant,
    initialZone: ZoneId,
) : TimeProvider {
    private var instant: Instant = initialInstant
    private var zone: ZoneId = initialZone
    private val snapshots = MutableStateFlow(snapshot())

    override fun now(): Instant = instant

    override fun currentZone(): ZoneId = zone

    override fun observeToday(): Flow<TodaySnapshot> = snapshots

    fun setTime(newInstant: Instant, newZone: ZoneId = zone) {
        instant = newInstant
        zone = newZone
        snapshots.value = snapshot()
    }

    fun setLocalTime(
        localDateTime: LocalDateTime,
        newZone: ZoneId = zone,
    ) {
        setTime(localDateTime.atZone(newZone).toInstant(), newZone)
    }

    fun setLocalDate(date: LocalDate, hour: Int = 12, newZone: ZoneId = zone) {
        setLocalTime(date.atTime(hour, 0), newZone)
    }

    private fun snapshot(): TodaySnapshot = TodaySnapshot(
        instant = instant,
        zoneId = zone,
        today = instant.atZone(zone).toLocalDate(),
    )
}
