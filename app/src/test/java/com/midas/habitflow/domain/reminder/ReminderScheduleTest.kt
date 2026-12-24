package com.midas.habitflow.domain.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderScheduleTest {
    private fun instant(zone: ZoneId, y: Int, mo: Int, d: Int, h: Int, mi: Int): Instant =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant()

    @Test
    fun `valid minute range covers the whole day`() {
        assertTrue(ReminderSchedule.isValidMinuteOfDay(0))
        assertTrue(ReminderSchedule.isValidMinuteOfDay(9 * 60))
        assertTrue(ReminderSchedule.isValidMinuteOfDay(23 * 60 + 59))
        assertFalse(ReminderSchedule.isValidMinuteOfDay(-1))
        assertFalse(ReminderSchedule.isValidMinuteOfDay(24 * 60))
    }

    @Test
    fun `same day when the time is still ahead`() {
        val zone = ZoneId.of("America/New_York")
        val now = instant(zone, 2026, 3, 10, 8, 0)

        val next = ReminderSchedule.nextTriggerAt(9 * 60, now, zone)

        assertEquals(LocalDateTime.of(2026, 3, 10, 9, 0).atZone(zone).toInstant(), next)
    }

    @Test
    fun `next day when the time already passed or equals now`() {
        val zone = ZoneId.of("America/New_York")
        val now = instant(zone, 2026, 3, 10, 9, 0)

        assertEquals(
            LocalDateTime.of(2026, 3, 11, 9, 0).atZone(zone).toInstant(),
            ReminderSchedule.nextTriggerAt(9 * 60, now, zone),
        )
        assertEquals(
            LocalDateTime.of(2026, 3, 11, 8, 59).atZone(zone).toInstant(),
            ReminderSchedule.nextTriggerAt(8 * 60 + 59, instant(zone, 2026, 3, 10, 9, 0), zone),
        )
    }

    @Test
    fun `uses the user's local wall clock across timezones`() {
        val now = Instant.parse("2026-03-10T23:30:00Z")

        val tokyo = ReminderSchedule.nextTriggerAt(9 * 60, now, ZoneId.of("Asia/Tokyo"))
        assertEquals(LocalDateTime.of(2026, 3, 11, 9, 0).atZone(ZoneId.of("Asia/Tokyo")).toInstant(), tokyo)

        val newYork = ReminderSchedule.nextTriggerAt(9 * 60, now, ZoneId.of("America/New_York"))
        assertEquals(LocalDateTime.of(2026, 3, 11, 9, 0).atZone(ZoneId.of("America/New_York")).toInstant(), newYork)
    }

    @Test
    fun `spring forward gap resolves to the shifted local time`() {
        val zone = ZoneId.of("America/New_York")
        // 2026-03-08 02:00 does not exist in New York; clocks jump to 03:00.
        val now = instant(zone, 2026, 3, 7, 20, 0)

        val next = ReminderSchedule.nextTriggerAt(2 * 60 + 30, now, zone)

        assertEquals(LocalDateTime.of(2026, 3, 8, 3, 30).atZone(zone).toInstant(), next)
    }

    @Test
    fun `fall back overlap picks the earlier occurrence`() {
        val zone = ZoneId.of("America/New_York")
        // 2026-11-01 01:30 happens twice in New York; java.time picks the first (EDT) one.
        val now = instant(zone, 2026, 10, 31, 20, 0)

        val next = ReminderSchedule.nextTriggerAt(60 + 30, now, zone)

        assertEquals(LocalDateTime.of(2026, 11, 1, 1, 30).atZone(zone).toInstant(), next)
        assertEquals(LocalDateTime.of(2026, 11, 1, 1, 30).atZone(zone).toInstant(), instant(zone, 2026, 11, 1, 1, 30))
    }
}
