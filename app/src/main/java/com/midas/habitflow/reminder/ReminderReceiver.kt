package com.midas.habitflow.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.midas.habitflow.core.i18n.AppLanguage
import com.midas.habitflow.core.i18n.AppStrings
import com.midas.habitflow.core.time.TimeProvider
import com.midas.habitflow.domain.reminder.ReminderScheduler
import com.midas.habitflow.domain.repository.BridgeRepository
import com.midas.habitflow.domain.repository.CheckInRepository
import com.midas.habitflow.domain.repository.HabitRepository
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import com.midas.habitflow.domain.streak.StreakCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject
    lateinit var habitRepository: HabitRepository

    @Inject
    lateinit var checkInRepository: CheckInRepository

    @Inject
    lateinit var bridgeRepository: BridgeRepository

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderNotifier.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                deliver(appContext, habitId)
            } finally {
                runCatching { reminderScheduler.sync(habitId) }
                pending.finish()
            }
        }
    }

    private suspend fun deliver(context: Context, habitId: Long) {
        val habit = habitRepository.getById(habitId)
        if (habit == null || habit.isArchived || habit.reminderMinuteOfDay == null) return
        val today = timeProvider.today()
        if (checkInRepository.getForDate(habitId, today) != null) return
        val streak = StreakCalculator.currentStreak(
            checkInRepository.getDatesForHabit(habitId),
            bridgeRepository.getDates(),
            today,
        )
        val strings = AppStrings.load(
            context,
            AppLanguage.resolve(userPreferencesRepository.languageCode.first(), context.resources.configuration.locales[0]),
        )
        ReminderNotifier.show(context, habit, streak, strings)
    }
}
