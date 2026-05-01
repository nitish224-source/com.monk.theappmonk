package com.example.habittracker.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.habittracker.data.db.DatabaseProvider
import java.time.LocalTime
import android.util.Log

class RescheduleWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val dao = DatabaseProvider.get(applicationContext).habitDao()
            val habits = dao.getHabitsForReschedule()
            val scheduler = AlarmScheduler(applicationContext)
            habits.forEach { habit ->
                val time = runCatching { LocalTime.parse(habit.reminderTime) }.getOrNull()
                if (time != null) {
                    scheduler.scheduleDaily(habitId = habit.id, title = habit.title, time = time)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.e("RescheduleWorker", "Failed to reschedule alarms", e)
            Result.failure()
        }
    }
}
