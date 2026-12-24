package com.midas.habitflow.data.local

import com.midas.habitflow.data.local.entity.BridgeDayEntity
import com.midas.habitflow.data.local.entity.CheckInEntity
import com.midas.habitflow.data.local.entity.HabitEntity
import com.midas.habitflow.data.local.entity.ZoneObservationEntity
import com.midas.habitflow.domain.model.BridgeDay
import com.midas.habitflow.domain.model.CheckIn
import com.midas.habitflow.domain.model.Habit
import com.midas.habitflow.domain.model.ZoneObservation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    createdAt = createdAt,
    createdLocalDate = LocalDate.parse(createdLocalDate),
    archivedAt = archivedAt,
    sortOrder = sortOrder,
    reminderMinuteOfDay = reminderMinuteOfDay,
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorKey = colorKey,
    createdAt = createdAt,
    createdLocalDate = createdLocalDate.toString(),
    archivedAt = archivedAt,
    sortOrder = sortOrder,
    reminderMinuteOfDay = reminderMinuteOfDay,
)

fun CheckInEntity.toDomain(): CheckIn = CheckIn(
    id = id,
    habitId = habitId,
    localDate = LocalDate.parse(localDate),
    checkedInAt = Instant.ofEpochMilli(checkedInAt),
    zoneId = ZoneId.of(zoneId),
    utcOffsetSeconds = utcOffsetSeconds,
)

fun CheckIn.toEntity(): CheckInEntity = CheckInEntity(
    id = id,
    habitId = habitId,
    localDate = localDate.toString(),
    checkedInAt = checkedInAt.toEpochMilli(),
    zoneId = zoneId.id,
    utcOffsetSeconds = utcOffsetSeconds,
)

fun BridgeDayEntity.toDomain(): BridgeDay = BridgeDay(
    id = id,
    localDate = LocalDate.parse(localDate),
    reason = reason,
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun ZoneObservationEntity.toDomain(): ZoneObservation = ZoneObservation(
    observedAt = Instant.ofEpochMilli(observedAt),
    observedLocalDate = LocalDate.parse(observedLocalDate),
    observedZoneId = ZoneId.of(observedZoneId),
)

fun ZoneObservation.toEntity(): ZoneObservationEntity = ZoneObservationEntity(
    id = ZoneObservationEntity.SINGLETON_ID,
    observedAt = observedAt.toEpochMilli(),
    observedLocalDate = observedLocalDate.toString(),
    observedZoneId = observedZoneId.id,
)
