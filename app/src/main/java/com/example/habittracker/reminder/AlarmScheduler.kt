package com.example.habittracker.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.*

class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleDaily(habitId: Long, title: String, time: LocalTime) {
        val triggerAt = runCatching { nextOccurrence(time).toInstant().toEpochMilli() }
            .getOrElse { return } // If time parsing fails, bail silently
        val pending = reminderPendingIntent(habitId, title)

        // Prefer exact; gracefully degrade if permission is missing
        val canExact = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                return
            } catch (se: SecurityException) {
                // fall through to window-based scheduling
            }
        }

        // Fallback: inexact but safe
        val windowLength = 5 * 60 * 1000L // 5 minutes window
        try {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                windowLength,
                pending
            )
        } catch (se: SecurityException) {
            // Last resort: basic set (may still be clamped by the OS)
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(habitId: Long) {
        val pending = reminderPendingIntent(habitId, "")
        try {
            alarmManager.cancel(pending)
        } catch (_: SecurityException) {
            // Ignore; nothing else to do without permission
        }
    }

    private fun nextOccurrence(time: LocalTime): ZonedDateTime {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val next = now.withHour(time.hour).withMinute(time.minute).withSecond(0).withNano(0)
        return if (next.isAfter(now)) next else next.plusDays(1)
    }

    private fun reminderPendingIntent(habitId: Long, title: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderConstants.ACTION_REMINDER
            putExtra(ReminderConstants.EXTRA_HABIT_ID, habitId)
            putExtra(ReminderConstants.EXTRA_HABIT_TITLE, title)
        }
        return PendingIntent.getBroadcast(
            context,
            habitId.notificationId(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
