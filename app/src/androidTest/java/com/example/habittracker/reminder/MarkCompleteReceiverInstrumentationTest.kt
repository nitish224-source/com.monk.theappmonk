package com.example.habittracker.reminder

import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import androidx.test.platform.app.InstrumentationRegistry
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

@SmallTest
@RunWith(AndroidJUnit4::class)
class MarkCompleteReceiverInstrumentationTest {

    private lateinit var context: Context
    private lateinit var dao: HabitDao
    private val createdHabitIds = mutableListOf<Long>()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        dao = DatabaseProvider.get(context).habitDao()
    }

    @After
    fun tearDown() = runBlocking {
        createdHabitIds.forEach { habitId ->
            dao.deleteLogsForHabit(habitId)
            dao.deleteHabitById(habitId)
        }
        DatabaseProvider.resetForTests()
    }

    @Test
    fun markCompleteBroadcast_insertsCompletedLogForToday() = runBlocking {
        val habitId = createTestHabit()
        sendMarkCompleteBroadcast(habitId)

        val today = todayStartMillis()
        val log = awaitCompletedLog(habitId, today)

        assertNotNull("Receiver should insert completion log for today", log)
        assertTrue("Inserted log must be completed", log!!.isCompleted)
        assertEquals("Log date should match today's start millis", today, log.date)
    }

    @Test
    fun markCompleteBroadcast_isIdempotentAndKeepsSingleLogForDay() = runBlocking {
        val habitId = createTestHabit()
        val today = todayStartMillis()

        sendMarkCompleteBroadcast(habitId)
        awaitCompletedLog(habitId, today)

        // Simulate quick repeated taps on the same notification action.
        sendMarkCompleteBroadcast(habitId)
        awaitCompletedLog(habitId, today)

        val logsForToday = dao.getHabitLogsBetween(today, today).filter { it.habitId == habitId }
        assertEquals("Receiver should keep at most one log entry per habit/day", 1, logsForToday.size)
        assertTrue("Final log should be completed", logsForToday.first().isCompleted)
    }

    private suspend fun awaitCompletedLog(
        habitId: Long,
        todayStartMillis: Long,
        timeoutMs: Long = 5_000,
        pollMs: Long = 100
    ): HabitLogEntity? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val log = dao.getLatestHabitLogForDate(habitId, todayStartMillis)
            if (log?.isCompleted == true) return log
            delay(pollMs)
        }
        return dao.getLatestHabitLogForDate(habitId, todayStartMillis)
    }

    private fun sendMarkCompleteBroadcast(habitId: Long) {
        val intent = Intent(context, MarkCompleteReceiver::class.java).apply {
            action = ReminderConstants.ACTION_MARK_COMPLETE
            putExtra(ReminderConstants.EXTRA_HABIT_ID, habitId)
        }
        context.sendBroadcast(intent)
    }

    private suspend fun createTestHabit(): Long {
        val habitId = dao.insertHabit(
            HabitEntity(
                title = "ReceiverTest-${System.currentTimeMillis()}-${Random.nextInt(1000)}",
                description = "",
                category = "Testing",
                targetDaysPerWeek = 7,
                reminderTime = "08:00",
                categoryColor = 0xFF6366F1L,
                timeOfDay = "ANYTIME",
                targetValue = 1,
                unit = "times",
                triggerContext = ""
            )
        )
        createdHabitIds += habitId
        return habitId
    }

    private fun todayStartMillis(): Long =
        LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

}
