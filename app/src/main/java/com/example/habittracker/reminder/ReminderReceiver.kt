package com.example.habittracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import com.example.habittracker.data.db.DatabaseProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderConstants.ACTION_REMINDER) return

        val habitId = intent.getLongExtra(ReminderConstants.EXTRA_HABIT_ID, -1)
        val title = intent.getStringExtra(ReminderConstants.EXTRA_HABIT_TITLE) ?: "Habit"
        if (habitId == -1L) return

        val markIntent = Intent(context, MarkCompleteReceiver::class.java).apply {
            action = ReminderConstants.ACTION_MARK_COMPLETE
            putExtra(ReminderConstants.EXTRA_HABIT_ID, habitId)
            putExtra(ReminderConstants.EXTRA_HABIT_TITLE, title)
        }
        val pendingMark = PendingIntent.getBroadcast(
            context,
            habitId.notificationId() + 1,
            markIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        NotificationHelper.showReminder(context, habitId, title, pendingMark)

        // Reschedule for next day if the habit still exists
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val dao = DatabaseProvider.get(context).habitDao()
                val habit = dao.getHabitsForReschedule().firstOrNull { it.id == habitId }
                habit?.let {
                    val time = runCatching { LocalTime.parse(it.reminderTime) }.getOrNull()
                    if (time != null) {
                        AlarmScheduler(context).scheduleDaily(habitId, it.title, time)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
