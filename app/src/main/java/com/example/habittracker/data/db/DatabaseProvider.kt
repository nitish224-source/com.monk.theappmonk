package com.example.habittracker.data.db

import android.content.Context
import androidx.room.Room

object DatabaseProvider {
    @Volatile
    private var dbInstance: AppDatabase? = null

    fun get(context: Context): AppDatabase =
        dbInstance ?: synchronized(this) {
            dbInstance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "habit_tracker.db"
            ).fallbackToDestructiveMigration()
                .build()
                .also { dbInstance = it }
        }

    @Synchronized
    fun resetForTests() {
        dbInstance?.close()
        dbInstance = null
    }
}
