package com.example.habittracker

import android.app.Application
import android.util.Log
import com.example.habittracker.reminder.ActivityTransitionManager

class HabitApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("HABIT_CRASH", "Fatal Error on thread ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
        ActivityTransitionManager.register(this)
    }
}
