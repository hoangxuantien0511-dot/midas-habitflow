package com.midas.habitflow.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class BridgeDay(
    val id: Long,
    val localDate: LocalDate,
    val reason: String = REASON_TRAVEL_SKIP,
    val createdAt: Instant,
) {
    companion object {
        const val REASON_TRAVEL_SKIP = "travel_skip"
    }
}

data class ZoneObservation(
    val observedAt: Instant,
    val observedLocalDate: LocalDate,
    val observedZoneId: ZoneId,
)
