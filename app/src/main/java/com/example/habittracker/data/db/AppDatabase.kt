package com.example.habittracker.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
}
