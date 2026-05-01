package com.example.habittracker.data.dao

import androidx.room.*
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow

data class HabitWithLog(
    @Embedded val habit: HabitEntity,
    @ColumnInfo(name = "log_id") val logId: Long?,
    @ColumnInfo(name = "log_date") val logDate: Long?,
    @ColumnInfo(name = "log_completed") val isCompleted: Boolean?,
    @ColumnInfo(name = "log_progress") val progressValue: Int?
)

data class HabitCategoryRow(val id: Long, val category: String, val categoryColor: Long)

@Dao
interface HabitDao {
    // Habits
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    // Habit logs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLog(log: HabitLogEntity): Long

    @Update
    suspend fun updateHabitLog(log: HabitLogEntity)

    // Main query: habits for a given day joined with their log
    @Query(
        """
        SELECT h.*, l.id AS log_id, l.date AS log_date, l.isCompleted AS log_completed
        , l.progressValue AS log_progress
        FROM habits h
        LEFT JOIN habit_logs l ON l.id = (
            SELECT l2.id
            FROM habit_logs l2
            WHERE l2.habitId = h.id AND l2.date = :dayStartUtc
            ORDER BY l2.id DESC
            LIMIT 1
        )
        ORDER BY h.title ASC
        """
    )
    fun getHabitsForDate(dayStartUtc: Long): Flow<List<HabitWithLog>>

    @Query(
        """
        SELECT *
        FROM habit_logs
        WHERE habitId = :habitId AND date = :dayStartUtc
        ORDER BY id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestHabitLogForDate(habitId: Long, dayStartUtc: Long): HabitLogEntity?

    @Query(
        """
        DELETE FROM habit_logs
        WHERE habitId = :habitId
          AND date = :dayStartUtc
          AND id != (
              SELECT l2.id
              FROM habit_logs l2
              WHERE l2.habitId = :habitId AND l2.date = :dayStartUtc
              ORDER BY l2.id DESC
              LIMIT 1
          )
        """
    )
    suspend fun deleteDuplicateLogsForDate(habitId: Long, dayStartUtc: Long): Int

    @Query("SELECT * FROM habit_logs WHERE date BETWEEN :startUtc AND :endUtc ORDER BY date ASC")
    fun getHabitLogsInRange(startUtc: Long, endUtc: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE date BETWEEN :startUtc AND :endUtc")
    suspend fun getHabitLogsBetween(startUtc: Long, endUtc: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Long)

    @Query("SELECT id, category, categoryColor FROM habits")
    suspend fun getHabitCategories(): List<HabitCategoryRow>

    @Query("SELECT * FROM habits WHERE reminderTime != ''")
    suspend fun getHabitsForReschedule(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE triggerContext = :trigger")
    suspend fun getHabitsByTrigger(trigger: String): List<HabitEntity>

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    // ── Stats queries ──────────────────────────────────────────────────────────

    /** Total number of habits in the database. */
    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    /** Total completed log entries (ever). */
    @Query("SELECT COUNT(*) FROM habit_logs WHERE isCompleted = 1")
    suspend fun getTotalCompletedCount(): Int

    /** Completed log count within a date range. */
    @Query("SELECT COUNT(*) FROM habit_logs WHERE isCompleted = 1 AND date BETWEEN :startUtc AND :endUtc")
    suspend fun getCompletedCountInRange(startUtc: Long, endUtc: Long): Int

    /**
     * All distinct dates (epoch-millis, midnight UTC for device timezone) on which
     * at least one habit was completed, newest first. Used for streak calculation.
     */
    @Query("SELECT DISTINCT date FROM habit_logs WHERE isCompleted = 1 ORDER BY date DESC")
    suspend fun getDistinctCompletedDates(): List<Long>
}
