package com.midas.habitflow.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class CheckIn(
    val id: Long,
    val habitId: Long,
    val localDate: LocalDate,
    val checkedInAt: Instant,
    val zoneId: ZoneId,
    val utcOffsetSeconds: Int,
)
