package com.example.habittracker.reminder

object ReminderConstants {
    const val CHANNEL_ID = "habit_reminders"
    const val ACTION_REMINDER = "com.example.habittracker.ACTION_REMINDER"
    const val ACTION_MARK_COMPLETE = "com.example.habittracker.ACTION_MARK_COMPLETE"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_TITLE = "extra_habit_title"
}

internal fun Long.notificationId(): Int = (this and 0x7FFF_FFFFL).toInt()
