package com.midas.habitflow.domain.streak

import com.midas.habitflow.domain.model.ZoneObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TravelReconcilerTest {
    private val ny: ZoneId = ZoneId.of("America/New_York")
    private val tokyo: ZoneId = ZoneId.of("Asia/Tokyo")

    private fun at(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        zone: ZoneId,
    ) = LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant()

    @Test
    fun `first observation is saved without bridges`() {
        val now = at(2026, 3, 10, 22, 0, ny)
        val result = TravelReconciler.reconcile(previous = null, now = now, currentZone = ny)

        assertTrue(result.bridgesToCreate.isEmpty())
        assertEquals(0, result.shiftDays)
        assertFalse(result.timezoneChanged)
        assertEquals(LocalDate.of(2026, 3, 10), result.observation.observedLocalDate)
        assertEquals(ny, result.observation.observedZoneId)
        assertEquals(now, result.observation.observedAt)
    }

    @Test
    fun `TZ-08 eastbound flight creates bridge for skipped local day`() {
        val previousInstant = at(2026, 3, 10, 22, 0, ny)
        val previous = ZoneObservation(previousInstant, LocalDate.of(2026, 3, 10), ny)
        val now = at(2026, 3, 12, 10, 0, tokyo)

        val result = TravelReconciler.reconcile(previous, now, tokyo)

        assertEquals(1, result.shiftDays)
        assertEquals(listOf(LocalDate.of(2026, 3, 11)), result.bridgesToCreate)
        assertTrue(result.timezoneChanged)
        assertEquals(LocalDate.of(2026, 3, 12), result.observation.observedLocalDate)
        assertEquals(tokyo, result.observation.observedZoneId)
    }

    @Test
    fun `TZ-15 timezone setting change behaves like eastbound travel`() {
        val previousInstant = at(2026, 3, 10, 22, 0, ny)
        val previous = ZoneObservation(previousInstant, LocalDate.of(2026, 3, 10), ny)
        val now = at(2026, 3, 12, 10, 0, tokyo)

        val result = TravelReconciler.reconcile(previous, now, tokyo)

        assertEquals(listOf(LocalDate.of(2026, 3, 11)), result.bridgesToCreate)
        assertTrue(result.timezoneChanged)
    }

    @Test
    fun `no bridge when skipped day is still today`() {
        val previous = ZoneObservation(
            observedAt = at(2026, 3, 10, 22, 0, ny),
            observedLocalDate = LocalDate.of(2026, 3, 10),
            observedZoneId = ny,
        )
        val now = at(2026, 3, 11, 13, 0, tokyo)

        val result = TravelReconciler.reconcile(previous, now, tokyo)

        assertEquals(1, result.shiftDays)
        assertTrue(result.bridgesToCreate.isEmpty())
    }

    @Test
    fun `TZ-10 and TZ-16 westbound shift never creates a bridge`() {
        val previous = ZoneObservation(
            observedAt = at(2026, 3, 12, 8, 0, tokyo),
            observedLocalDate = LocalDate.of(2026, 3, 12),
            observedZoneId = tokyo,
        )
        val now = at(2026, 3, 11, 19, 0, ny)

        val result = TravelReconciler.reconcile(previous, now, ny)

        assertTrue(result.shiftDays < 0)
        assertTrue(result.bridgesToCreate.isEmpty())
        assertTrue(result.timezoneChanged)
        assertEquals(LocalDate.of(2026, 3, 11), result.observation.observedLocalDate)
    }

    @Test
    fun `same zone next day creates no bridge`() {
        val previous = ZoneObservation(
            observedAt = at(2026, 3, 10, 20, 0, ny),
            observedLocalDate = LocalDate.of(2026, 3, 10),
            observedZoneId = ny,
        )
        val now = at(2026, 3, 11, 8, 0, ny)

        val result = TravelReconciler.reconcile(previous, now, ny)

        assertEquals(0, result.shiftDays)
        assertTrue(result.bridgesToCreate.isEmpty())
        assertFalse(result.timezoneChanged)
        assertEquals(LocalDate.of(2026, 3, 11), result.observation.observedLocalDate)
    }

    @Test
    fun `TZ-12 long offline gap only bridges the timezone skip`() {
        val previous = ZoneObservation(
            observedAt = at(2026, 3, 1, 22, 0, ny),
            observedLocalDate = LocalDate.of(2026, 3, 1),
            observedZoneId = ny,
        )
        val now = at(2026, 3, 6, 10, 0, tokyo)

        val result = TravelReconciler.reconcile(previous, now, tokyo)

        assertEquals(1, result.shiftDays)
        assertEquals(listOf(LocalDate.of(2026, 3, 2)), result.bridgesToCreate)
    }

    @Test
    fun `shift larger than max bridge days is capped`() {
        val previous = ZoneObservation(
            observedAt = at(2026, 3, 3, 22, 0, ny),
            observedLocalDate = LocalDate.of(2026, 3, 1),
            observedZoneId = ny,
        )
        val now = at(2026, 3, 6, 10, 0, tokyo)

        val result = TravelReconciler.reconcile(previous, now, tokyo)

        assertEquals(3, result.shiftDays)
        assertEquals(
            listOf(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 3)),
            result.bridgesToCreate,
        )
    }
}
