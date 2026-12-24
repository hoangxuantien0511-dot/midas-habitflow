package com.midas.habitflow.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.midas.habitflow.MainActivity
import com.midas.habitflow.R
import com.midas.habitflow.core.i18n.AppStrings
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.domain.model.Habit

object ReminderNotifier {
    const val CHANNEL_ID = "habit_reminders"
    const val EXTRA_HABIT_ID = "com.midas.habitflow.extra.HABIT_ID"
    const val ACTION_OPEN_HABIT = "com.midas.habitflow.action.OPEN_HABIT"
    private const val ACCENT_COLOR = 0xFF176B52.toInt()

    @SuppressLint("MissingPermission")
    fun show(context: Context, habit: Habit, streak: Int, strings: AppStrings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, strings.t("Habit reminders"), NotificationManager.IMPORTANCE_HIGH).apply {
                description = strings.t("Get a gentle nudge to check in.")
            },
        )

        val title = strings.lookup(habit.name)
        val body = if (streak > 0) {
            strings.t("Keep your {0}-day streak going — tap to check in.", streak)
        } else {
            strings.t("A tiny win is waiting — tap to check in.")
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_HABIT
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_HABIT_ID, habit.id)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            habit.id.toInt(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        manager.notify(habit.id.toInt(), notification)
    }
}
