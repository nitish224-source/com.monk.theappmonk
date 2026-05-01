package com.example.habittracker.data.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import com.example.habittracker.data.db.AppDatabase
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprehensive instrumented tests for [HabitDao].
 *
 * Uses an in-memory Room database so tests are fast and leave no disk artefacts.
 * Every public DAO method is exercised across happy path, edge, and error cases.
 *
 * Run with: ./gradlew connectedDebugAndroidTest
 */
@SmallTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class HabitDaoTest {

    private lateinit var db:  AppDatabase
    private lateinit var dao: HabitDao

    // ── Epoch millis helpers ──────────────────────────────────────────────────

    private val day1 = 1_700_000_000_000L  // arbitrary past date 1
    private val day2 = 1_700_086_400_000L  // day1 + 24 h
    private val day3 = 1_700_172_800_000L  // day1 + 48 h

    @Before
    fun createDb() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db  = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
                  .allowMainThreadQueries()
                  .build()
        dao = db.habitDao()
    }

    @After
    fun closeDb() = db.close()

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun makeHabit(
        title: String = "Run",
        category: String = "Fitness",
        reminderTime: String = "",
        timeOfDay: String = "MORNING",
        targetValue: Int = 0,
        categoryColor: Long = 0xFF6366F1L,
        triggerContext: String = ""
    ) = HabitEntity(
        title             = title,
        description       = "",
        category          = category,
        targetDaysPerWeek = 7,
        reminderTime      = reminderTime,
        categoryColor     = categoryColor,
        timeOfDay         = timeOfDay,
        targetValue       = targetValue,
        unit              = "",
        triggerContext    = triggerContext
    )

    private fun makeLog(
        habitId: Long,
        date: Long = day1,
        isCompleted: Boolean = true,
        progressValue: Int = 0
    ) = HabitLogEntity(
        habitId       = habitId,
        date          = date,
        isCompleted   = isCompleted,
        progressValue = progressValue
    )

    // ══════════════════════════════════════════════════════════════════════════
    // insertHabit / getHabitById
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun insertHabit_returnsPositiveId() = runTest {
        val id = dao.insertHabit(makeHabit())
        assertTrue("Auto-generated id must be > 0", id > 0)
    }

    @Test
    fun getHabitById_returnsInsertedHabit() = runTest {
        val id    = dao.insertHabit(makeHabit(title = "Meditate"))
        val habit = dao.getHabitById(id)
        assertNotNull(habit)
        assertEquals("Meditate", habit!!.title)
        assertEquals(id, habit.id)
    }

    @Test
    fun getHabitById_returnsNull_forNonExistentId() = runTest {
        assertNull(dao.getHabitById(9999L))
    }

    @Test
    fun insertHabit_setsAllFields() = runTest {
        val entity = makeHabit(
            title         = "Drink Water",
            category      = "Hydration",
            reminderTime  = "08:00",
            timeOfDay     = "MORNING",
            targetValue   = 8,
            categoryColor = 0xFF0EA5E9L
        )
        val id    = dao.insertHabit(entity)
        val saved = dao.getHabitById(id)!!
        assertEquals("Drink Water",  saved.title)
        assertEquals("Hydration",    saved.category)
        assertEquals("08:00",        saved.reminderTime)
        assertEquals("MORNING",      saved.timeOfDay)
        assertEquals(8,              saved.targetValue)
        assertEquals(0xFF0EA5E9L,    saved.categoryColor)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // updateHabit
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun updateHabit_changesFieldsInDb() = runTest {
        val id    = dao.insertHabit(makeHabit(title = "Old Title"))
        val saved = dao.getHabitById(id)!!
        dao.updateHabit(saved.copy(title = "New Title", targetValue = 10))
        val updated = dao.getHabitById(id)!!
        assertEquals("New Title", updated.title)
        assertEquals(10,          updated.targetValue)
    }

    @Test
    fun updateHabit_doesNotAffectOtherHabits() = runTest {
        val id1 = dao.insertHabit(makeHabit(title = "Habit A"))
        val id2 = dao.insertHabit(makeHabit(title = "Habit B"))
        dao.updateHabit(dao.getHabitById(id1)!!.copy(title = "Habit A updated"))
        assertEquals("Habit B", dao.getHabitById(id2)!!.title)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // deleteHabit
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun deleteHabit_removesHabit() = runTest {
        val id    = dao.insertHabit(makeHabit())
        val habit = dao.getHabitById(id)!!
        dao.deleteHabit(habit)
        assertNull(dao.getHabitById(id))
    }

    @Test
    fun deleteHabit_cascadesLogsViaDeletion() = runTest {
        val id = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = id, date = day1))
        dao.insertHabitLog(makeLog(habitId = id, date = day2))

        dao.deleteHabit(dao.getHabitById(id)!!)

        // Logs should no longer exist for the deleted habit
        val logs = dao.getHabitLogsBetween(day1, day3)
        assertTrue("Cascade delete should remove all logs", logs.isEmpty())
    }

    // ══════════════════════════════════════════════════════════════════════════
    // deleteHabitById
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun deleteHabitById_removesCorrectHabit() = runTest {
        val id1 = dao.insertHabit(makeHabit(title = "Keep"))
        val id2 = dao.insertHabit(makeHabit(title = "Delete"))
        dao.deleteHabitById(id2)
        assertNotNull(dao.getHabitById(id1))
        assertNull(dao.getHabitById(id2))
    }

    // ══════════════════════════════════════════════════════════════════════════
    // insertHabitLog / getHabitLogsInRange / getHabitLogsBetween
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun insertHabitLog_returnsPositiveId() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        val logId   = dao.insertHabitLog(makeLog(habitId = habitId))
        assertTrue(logId > 0)
    }

    @Test
    fun getHabitLogsBetween_returnsLogsInRange() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day3))

        val logs = dao.getHabitLogsBetween(day1, day2)
        assertEquals("Should return exactly 2 logs within [day1..day2]", 2, logs.size)
    }

    @Test
    fun getHabitLogsBetween_excludesLogsOutsideRange() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day3))

        val logs = dao.getHabitLogsBetween(day2, day2)
        assertTrue("No logs exactly on day2", logs.isEmpty())
    }

    @Test
    fun getHabitLogsInRange_flowEmitsCorrectLogs() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2))

        val logs = dao.getHabitLogsInRange(day1, day2).first()
        assertEquals(2, logs.size)
        assertTrue(logs.all { it.date in day1..day2 })
    }

    @Test
    fun habitLog_multipleLogsOnSameDayAllowed() = runTest {
        // No unique constraint on (habitId, date) — verify multiple inserts succeed
        val habitId = dao.insertHabit(makeHabit())
        val id1 = dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = false))
        val id2 = dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))
        assertTrue("Both logs should be inserted successfully", id1 > 0 && id2 > 0)
        assertTrue("Log ids must be distinct", id1 != id2)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // updateHabitLog
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun updateHabitLog_updatesIsCompletedAndProgress() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        val logId   = dao.insertHabitLog(makeLog(habitId = habitId, isCompleted = false, progressValue = 0))
        dao.updateHabitLog(HabitLogEntity(id = logId, habitId = habitId, date = day1, isCompleted = true, progressValue = 3))

        val updated = dao.getHabitLogsBetween(day1, day1).first()
        assertEquals(true, updated.isCompleted)
        assertEquals(3,    updated.progressValue)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // deleteLogsForHabit
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun deleteLogsForHabit_removesAllLogsForThatHabit() = runTest {
        val habitId1 = dao.insertHabit(makeHabit(title = "H1"))
        val habitId2 = dao.insertHabit(makeHabit(title = "H2"))
        dao.insertHabitLog(makeLog(habitId = habitId1, date = day1))
        dao.insertHabitLog(makeLog(habitId = habitId1, date = day2))
        dao.insertHabitLog(makeLog(habitId = habitId2, date = day1))

        dao.deleteLogsForHabit(habitId1)

        val remaining = dao.getHabitLogsBetween(day1, day3)
        assertTrue("Only logs for H2 should remain", remaining.all { it.habitId == habitId2 })
        assertEquals(1, remaining.size)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // getHabitsForDate (main JOIN query)
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun getHabitsForDate_returnsHabitWithNullLog_whenNoLogExists() = runTest {
        dao.insertHabit(makeHabit(title = "No Log"))
        val result = dao.getHabitsForDate(day1).first()
        assertEquals(1, result.size)
        assertNull("No log → isCompleted should be null", result[0].isCompleted)
        assertNull("No log → logId should be null", result[0].logId)
    }

    @Test
    fun getHabitsForDate_returnsHabitWithLog_whenLogExists() = runTest {
        val habitId = dao.insertHabit(makeHabit(title = "Has Log"))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))

        val result = dao.getHabitsForDate(day1).first()
        assertEquals(1, result.size)
        assertTrue(result[0].isCompleted ?: false)
        assertNotNull(result[0].logId)
    }

    @Test
    fun getHabitsForDate_doesNotJoinLogsFromOtherDays() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2, isCompleted = true))

        // Query day1 — log is on day2, so no match
        val result = dao.getHabitsForDate(day1).first()
        assertNull("Log on day2 should not appear when querying day1", result[0].isCompleted)
    }

    @Test
    fun getHabitsForDate_returnsAllHabits_orderedByTitle() = runTest {
        dao.insertHabit(makeHabit(title = "Zzz Sleep"))
        dao.insertHabit(makeHabit(title = "Aaa Read"))
        dao.insertHabit(makeHabit(title = "Mmm Meditate"))

        val result = dao.getHabitsForDate(day1).first()
        assertEquals(3, result.size)
        assertEquals("Aaa Read",     result[0].habit.title)
        assertEquals("Mmm Meditate", result[1].habit.title)
        assertEquals("Zzz Sleep",    result[2].habit.title)
    }

    @Test
    fun getHabitsForDate_multipleHabitsCorrectLogJoin() = runTest {
        val id1 = dao.insertHabit(makeHabit(title = "H1"))
        val id2 = dao.insertHabit(makeHabit(title = "H2"))
        dao.insertHabitLog(makeLog(habitId = id1, date = day1, isCompleted = true))
        // H2 has no log

        val result = dao.getHabitsForDate(day1).first()
        val h1Row  = result.first { it.habit.id == id1 }
        val h2Row  = result.first { it.habit.id == id2 }
        assertTrue(h1Row.isCompleted ?: false)
        assertNull(h2Row.isCompleted)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // getHabitsForReschedule
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun getHabitsForReschedule_returnsOnlyHabitsWithReminder() = runTest {
        dao.insertHabit(makeHabit(title = "With Reminder",    reminderTime = "09:00"))
        dao.insertHabit(makeHabit(title = "Without Reminder", reminderTime = ""))

        val result = dao.getHabitsForReschedule()
        assertEquals(1, result.size)
        assertEquals("With Reminder", result[0].title)
    }

    @Test
    fun getHabitsForReschedule_returnsEmpty_whenNoReminders() = runTest {
        dao.insertHabit(makeHabit(reminderTime = ""))
        assertTrue(dao.getHabitsForReschedule().isEmpty())
    }

    // ══════════════════════════════════════════════════════════════════════════
    // getHabitsByTrigger
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun getHabitsByTrigger_returnsMatchingHabits() = runTest {
        dao.insertHabit(makeHabit(title = "After Run",    triggerContext = "AFTER_RUN"))
        dao.insertHabit(makeHabit(title = "No Trigger",  triggerContext = ""))

        val result = dao.getHabitsByTrigger("AFTER_RUN")
        assertEquals(1, result.size)
        assertEquals("After Run", result[0].title)
    }

    @Test
    fun getHabitsByTrigger_returnsEmpty_forUnknownTrigger() = runTest {
        dao.insertHabit(makeHabit(triggerContext = "AFTER_RUN"))
        assertTrue(dao.getHabitsByTrigger("UNKNOWN").isEmpty())
    }

    // ══════════════════════════════════════════════════════════════════════════
    // getHabitCategories
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun getHabitCategories_returnsCorrectCategoryAndColor() = runTest {
        dao.insertHabit(makeHabit(category = "Fitness",   categoryColor = 0xFF10B981L))
        dao.insertHabit(makeHabit(category = "Hydration", categoryColor = 0xFF0EA5E9L))

        val categories = dao.getHabitCategories()
        assertEquals(2, categories.size)
        val fitness = categories.first { it.category == "Fitness" }
        assertEquals(0xFF10B981L, fitness.categoryColor)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Stats queries
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun getHabitCount_returnsCorrectCount() = runTest {
        assertEquals(0, dao.getHabitCount())
        dao.insertHabit(makeHabit())
        assertEquals(1, dao.getHabitCount())
        dao.insertHabit(makeHabit())
        assertEquals(2, dao.getHabitCount())
    }

    @Test
    fun getTotalCompletedCount_countOnlyCompleted() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2, isCompleted = false))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day3, isCompleted = true))

        assertEquals(2, dao.getTotalCompletedCount())
    }

    @Test
    fun getCompletedCountInRange_countsOnlyWithinRange() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day3, isCompleted = true))

        assertEquals("Only day1 and day2 in range", 2, dao.getCompletedCountInRange(day1, day2))
    }

    @Test
    fun getDistinctCompletedDates_returnsDistinctDates_newestFirst() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        // Insert 2 logs on day1 (both completed) — should count as 1 distinct date
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2, isCompleted = true))

        val dates = dao.getDistinctCompletedDates()
        assertEquals("Two distinct dates", 2, dates.size)
        assertTrue("Newest first: day2 before day1", dates[0] >= dates[1])
    }

    @Test
    fun getDistinctCompletedDates_excludesIncompleteEntries() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = false))
        dao.insertHabitLog(makeLog(habitId = habitId, date = day2, isCompleted = true))

        val dates = dao.getDistinctCompletedDates()
        assertEquals(1, dates.size)
        assertEquals(day2, dates[0])
    }

    @Test
    fun getDistinctCompletedDates_returnsEmpty_whenNothingCompleted() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        dao.insertHabitLog(makeLog(habitId = habitId, date = day1, isCompleted = false))
        assertTrue(dao.getDistinctCompletedDates().isEmpty())
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Foreign key / cascade behaviour
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun cascadeDelete_removesAllLogsWhenHabitIsDeleted() = runTest {
        val id = dao.insertHabit(makeHabit())
        repeat(3) { i -> dao.insertHabitLog(makeLog(habitId = id, date = day1 + i * 86_400_000L)) }

        dao.deleteHabitById(id)

        val remaining = dao.getHabitLogsBetween(day1, day3)
        assertTrue("All logs must be deleted via cascade", remaining.isEmpty())
    }

    @Test
    fun multipleHabits_logsAreIsolatedPerHabit() = runTest {
        val id1 = dao.insertHabit(makeHabit(title = "H1"))
        val id2 = dao.insertHabit(makeHabit(title = "H2"))
        dao.insertHabitLog(makeLog(habitId = id1, date = day1, isCompleted = true))
        dao.insertHabitLog(makeLog(habitId = id2, date = day1, isCompleted = false))

        val all = dao.getHabitLogsBetween(day1, day1)
        assertEquals(2, all.size)
        assertTrue(all.first { it.habitId == id1 }.isCompleted)
        assertTrue(!all.first { it.habitId == id2 }.isCompleted)
    }

    // ══════════════════════════════════════════════════════════════════════════
    // REPLACE conflict strategy for insertHabitLog
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    fun insertHabitLog_withOnConflictReplace_updatesExistingRowByPrimaryKey() = runTest {
        val habitId = dao.insertHabit(makeHabit())
        val logId   = dao.insertHabitLog(makeLog(habitId = habitId, isCompleted = false, progressValue = 0))

        // Re-insert with same primary key → REPLACE (update in place)
        dao.insertHabitLog(HabitLogEntity(id = logId, habitId = habitId, date = day1, isCompleted = true, progressValue = 5))

        val logs = dao.getHabitLogsBetween(day1, day1)
        assertEquals("REPLACE should not add a duplicate row", 1, logs.size)
        assertEquals(true, logs[0].isCompleted)
        assertEquals(5,    logs[0].progressValue)
    }
}
