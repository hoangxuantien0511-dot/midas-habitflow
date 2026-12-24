package com.midas.habitflow.domain.reminder

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

object ReminderSchedule {
    const val MINUTES_PER_DAY = 24 * 60

    fun isValidMinuteOfDay(minuteOfDay: Int): Boolean = minuteOfDay in 0 until MINUTES_PER_DAY

    /**
     * Next occurrence of the local wall-clock time [minuteOfDay], strictly after [now].
     * java.time resolves DST gaps/overlaps to the zone's rules, so reminders stay at the
     * same local time even when the user travels or DST shifts.
     */
    fun nextTriggerAt(minuteOfDay: Int, now: Instant, zone: ZoneId): Instant {
        val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
        val nowZoned = now.atZone(zone)
        val candidate = nowZoned.toLocalDate().atTime(time).atZone(zone)
        val next = if (candidate.isAfter(nowZoned)) candidate else nowZoned.toLocalDate().plusDays(1).atTime(time).atZone(zone)
        return next.toInstant()
    }
}
