package com.example.habittracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class MarkCompleteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderConstants.ACTION_MARK_COMPLETE) return

        val habitId = intent.getLongExtra(ReminderConstants.EXTRA_HABIT_ID, -1)
        if (habitId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val dao = DatabaseProvider.get(context).habitDao()
                val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val existing = dao.getLatestHabitLogForDate(habitId, today)
                if (existing == null) {
                    dao.insertHabitLog(
                        HabitLogEntity(
                            habitId = habitId,
                            date = today,
                            isCompleted = true
                        )
                    )
                } else if (!existing.isCompleted) {
                    dao.updateHabitLog(existing.copy(isCompleted = true))
                }
                dao.deleteDuplicateLogsForDate(habitId, today)
                NotificationManagerCompat.from(context).cancel(habitId.notificationId())
            } catch (t: Throwable) {
                android.util.Log.e("MarkCompleteReceiver", "Failed to mark habit complete from notification", t)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
