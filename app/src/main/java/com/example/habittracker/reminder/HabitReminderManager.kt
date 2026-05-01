package com.example.habittracker.reminder

import android.content.Context
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.entity.HabitEntity
import java.time.LocalTime

/**
 * Simple helper to create a habit and schedule its reminder in one place.
 * Call from a ViewModel/UseCase after validating inputs.
 */
suspend fun createHabitWithReminder(
    context: Context,
    dao: HabitDao,
    habit: HabitEntity
): Long {
    val id = dao.insertHabit(habit)
    if (habit.reminderTime.isNotBlank()) {
        runCatching { LocalTime.parse(habit.reminderTime) }.getOrNull()?.let { time ->
            AlarmScheduler(context).scheduleDaily(id, habit.title, time)
        }
    }
    return id
}
