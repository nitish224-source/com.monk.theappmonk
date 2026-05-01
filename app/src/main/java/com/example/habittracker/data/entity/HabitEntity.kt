package com.example.habittracker.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val category: String,
    val targetDaysPerWeek: Int,
    @ColumnInfo(defaultValue = "") val reminderTime: String, // HH:mm string
    @ColumnInfo(defaultValue = "0") val categoryColor: Long, // ARGB stored as Long
    @ColumnInfo(defaultValue = "ANYTIME") val timeOfDay: String, // MORNING / AFTERNOON / EVENING / ANYTIME
    @ColumnInfo(defaultValue = "0") val targetValue: Int,
    @ColumnInfo(defaultValue = "") val unit: String,
    @ColumnInfo(defaultValue = "") val triggerContext: String
)
