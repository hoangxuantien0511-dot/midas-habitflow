package com.midas.habitflow.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.data.prefs.PreferenceKeys
import com.midas.habitflow.domain.reminder.ReminderSchedule
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.domain.repository.HabitRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-habit reminders backed by [AlarmManager.setAndAllowWhileIdle] (inexact). Inexact alarms need
 * no SCHEDULE_EXACT_ALARM permission and are never delivered early, so after a reminder fires the
 * receiver re-arms for the next local day. The set of scheduled habit ids is persisted in DataStore
 * so stale alarms (habit deleted/archived/reminder cleared) can be cancelled on reschedule.
 */
@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitRepository: HabitRepository,
    private val timeProvider: TimeProvider,
    private val dataStore: DataStore<Preferences>,
) : ReminderScheduler {
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val mutex = Mutex()

    override suspend fun sync(habitId: Long) = mutex.withLock {
        val habit = habitRepository.getById(habitId)
        val scheduled = readScheduledIds().toMutableSet()
        val minuteOfDay = habit?.takeIf { !it.isArchived }?.reminderMinuteOfDay
        if (minuteOfDay == null) {
            cancelAlarm(habitId)
            scheduled.remove(habitId)
        } else {
            scheduleAlarm(habitId, minuteOfDay)
            scheduled.add(habitId)
        }
        writeScheduledIds(scheduled)
    }

    override suspend fun rescheduleAll() = mutex.withLock {
        val withReminder = habitRepository.observeActive().first()
            .filter { it.reminderMinuteOfDay != null }
        val currentIds = withReminder.map { it.id }.toSet()
        (readScheduledIds() - currentIds).forEach(::cancelAlarm)
        withReminder.forEach { habit -> scheduleAlarm(habit.id, habit.reminderMinuteOfDay!!) }
        writeScheduledIds(currentIds)
    }

    private fun scheduleAlarm(habitId: Long, minuteOfDay: Int) {
        val triggerAt = ReminderSchedule.nextTriggerAt(
            minuteOfDay = minuteOfDay,
            now = timeProvider.now(),
            zone = timeProvider.currentZone(),
        )
        val pendingIntent = reminderPendingIntent(habitId, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt.toEpochMilli(),
            pendingIntent,
        )
    }

    private fun cancelAlarm(habitId: Long) {
        val existing = reminderPendingIntent(habitId, PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    private fun reminderPendingIntent(habitId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_HABIT_REMINDER
            data = "habitflow://reminder/$habitId".toUri()
            putExtra(ReminderNotifier.EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(habitId),
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestCode(habitId: Long): Int = (habitId and 0x7FFFFFFF).toInt()

    private suspend fun readScheduledIds(): Set<Long> =
        dataStore.data.first()[PreferenceKeys.REMINDER_SCHEDULED_IDS]
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    private suspend fun writeScheduledIds(ids: Set<Long>) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.REMINDER_SCHEDULED_IDS] = ids.map { it.toString() }.toSet()
        }
    }

    companion object {
        const val ACTION_HABIT_REMINDER = "com.midas.habitflow.action.HABIT_REMINDER"
    }
}
