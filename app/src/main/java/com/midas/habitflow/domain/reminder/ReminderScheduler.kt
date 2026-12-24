package com.midas.habitflow.domain.reminder

interface ReminderScheduler {
    /** Reconciles the alarm for one habit against its current stored state. */
    suspend fun sync(habitId: Long)

    /** Reconciles every alarm against the active habits (app start, boot, time/timezone change). */
    suspend fun rescheduleAll()
}
