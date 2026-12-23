package com.midas.habitflow.domain.streak

import com.midas.habitflow.domain.model.BridgeDay
import com.midas.habitflow.domain.model.ZoneObservation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ReconcileResult(
    val bridgesToCreate: List<LocalDate>,
    val observation: ZoneObservation,
    val shiftDays: Int,
    val timezoneChanged: Boolean,
)

object TravelReconciler {
    const val MAX_BRIDGE_DAYS = 2
    const val REASON_TRAVEL_SKIP = BridgeDay.REASON_TRAVEL_SKIP

    fun reconcile(
        previous: ZoneObservation?,
        now: Instant,
        currentZone: ZoneId,
    ): ReconcileResult {
        val currentToday = now.atZone(currentZone).toLocalDate()
        val currentObservation = ZoneObservation(
            observedAt = now,
            observedLocalDate = currentToday,
            observedZoneId = currentZone,
        )
        if (previous == null) {
            return ReconcileResult(
                bridgesToCreate = emptyList(),
                observation = currentObservation,
                shiftDays = 0,
                timezoneChanged = false,
            )
        }

        val projectedPrevDate = previous.observedAt.atZone(currentZone).toLocalDate()
        val shiftDays = ChronoUnit.DAYS.between(previous.observedLocalDate, projectedPrevDate).toInt()
        val bridges = mutableListOf<LocalDate>()
        if (shiftDays > 0) {
            val maxBridge = minOf(shiftDays, MAX_BRIDGE_DAYS)
            for (offset in 1..maxBridge) {
                val bridgeDate = previous.observedLocalDate.plusDays(offset.toLong())
                if (bridgeDate < currentToday) bridges += bridgeDate
            }
        }

        return ReconcileResult(
            bridgesToCreate = bridges,
            observation = currentObservation,
            shiftDays = shiftDays,
            timezoneChanged = previous.observedZoneId != currentZone,
        )
    }
}
