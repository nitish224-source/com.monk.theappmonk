package com.example.habittracker.feature.home

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.habittracker.data.dao.HabitCategoryRow
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.dao.HabitWithLog
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: FakeHabitDao
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao    = FakeHabitDao()
        viewModel  = HomeViewModel(fakeDao, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    @Test
    fun `initial selectedDate is today`() {
        assertEquals(LocalDate.now(), viewModel.selectedDate.value)
    }

    @Test
    fun `initial habits list is empty`() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.habits.value.isEmpty())
    }

    @Test
    fun `initial groupedHabits map is empty`() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.groupedHabits.value.isEmpty())
    }

    // ── quickAddHabit ─────────────────────────────────────────────────────────

    @Test
    fun `quickAddHabit inserts habit with trimmed title`() = runTest {
        viewModel.quickAddHabit("  Drink Water  ")
        advanceUntilIdle()
        val inserted = fakeDao.insertedHabits.firstOrNull()
        assertNotNull(inserted)
        assertEquals("Drink Water", inserted?.title)
    }

    @Test
    fun `quickAddHabit uses General as default category`() = runTest {
        viewModel.quickAddHabit("Run")
        advanceUntilIdle()
        assertEquals("General", fakeDao.insertedHabits.first().category)
    }

    @Test
    fun `quickAddHabit uses indigo as default color and it is fully opaque`() = runTest {
        viewModel.quickAddHabit("Meditate")
        advanceUntilIdle()
        val color = fakeDao.insertedHabits.first().categoryColor
        // 0xFF6366F1 stored as Long — lower 32 bits must not be zero for valid color
        val argb  = color.toInt()
        assertFalse("Default color must not be transparent (toInt() != 0)", argb == 0)
        val alpha = (argb ushr 24) and 0xFF
        assertEquals("Default color must be fully opaque", 0xFF, alpha)
    }

    @Test
    fun `quickAddHabit with blank title does not insert`() = runTest {
        viewModel.quickAddHabit("   ")
        advanceUntilIdle()
        assertTrue(fakeDao.insertedHabits.isEmpty())
    }

    @Test
    fun `quickAddHabit sets timeOfDay to ANYTIME`() = runTest {
        viewModel.quickAddHabit("Journal")
        advanceUntilIdle()
        assertEquals("ANYTIME", fakeDao.insertedHabits.first().timeOfDay)
    }

    // ── setDate ───────────────────────────────────────────────────────────────

    @Test
    fun `setDate updates selectedDate`() = runTest {
        val yesterday = LocalDate.now().minusDays(1)
        viewModel.setDate(yesterday)
        assertEquals(yesterday, viewModel.selectedDate.value)
    }

    // ── toggleHabitCompletion ─────────────────────────────────────────────────

    @Test
    fun `toggleHabitCompletion marks habit complete optimistically`() = runTest {
        // Seed the fake DAO's flow with one habit
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 1L),
                logId         = null,
                logDate       = null,
                isCompleted   = false,
                progressValue = 0
            )
        )
        advanceUntilIdle()

        viewModel.toggleHabitCompletion(habitId = 1L, isCompleted = true)

        val updated = viewModel.habits.value.firstOrNull { it.habit.id == 1L }
        assertNotNull(updated)
        assertTrue(updated!!.isCompleted ?: false)
    }

    @Test
    fun `toggleHabitCompletion inserts new log when none exists`() = runTest {
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 2L),
                logId         = null,
                logDate       = null,
                isCompleted   = false,
                progressValue = 0
            )
        )
        advanceUntilIdle()

        viewModel.toggleHabitCompletion(habitId = 2L, isCompleted = true)
        advanceUntilIdle()

        assertTrue(fakeDao.insertedLogs.any { it.habitId == 2L && it.isCompleted })
    }

    @Test
    fun `toggleHabitCompletion updates existing log when one exists`() = runTest {
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 3L),
                logId         = 10L,
                logDate       = System.currentTimeMillis(),
                isCompleted   = false,
                progressValue = 0
            )
        )
        advanceUntilIdle()

        viewModel.toggleHabitCompletion(habitId = 3L, isCompleted = true)
        advanceUntilIdle()

        assertTrue(fakeDao.updatedLogs.any { it.id == 10L && it.isCompleted })
    }

    // ── incrementProgress ─────────────────────────────────────────────────────

    @Test
    fun `incrementProgress adds one to current progress`() = runTest {
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 4L, targetValue = 5),
                logId         = null,
                logDate       = null,
                isCompleted   = false,
                progressValue = 2
            )
        )
        advanceUntilIdle()

        viewModel.incrementProgress(habitId = 4L)

        val updated = viewModel.habits.value.firstOrNull { it.habit.id == 4L }
        assertEquals(3, updated?.progressValue)
    }

    @Test
    fun `incrementProgress marks complete when target is reached`() = runTest {
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 5L, targetValue = 3),
                logId         = null,
                logDate       = null,
                isCompleted   = false,
                progressValue = 2
            )
        )
        advanceUntilIdle()

        viewModel.incrementProgress(habitId = 5L) // 2 + 1 = 3 = target

        val updated = viewModel.habits.value.firstOrNull { it.habit.id == 5L }
        assertTrue(updated?.isCompleted ?: false)
    }

    @Test
    fun `incrementProgress does not mark complete when below target`() = runTest {
        fakeDao.seedHabit(
            HabitWithLog(
                habit         = makeHabit(id = 6L, targetValue = 10),
                logId         = null,
                logDate       = null,
                isCompleted   = false,
                progressValue = 0
            )
        )
        advanceUntilIdle()

        viewModel.incrementProgress(habitId = 6L)

        val updated = viewModel.habits.value.firstOrNull { it.habit.id == 6L }
        assertFalse(updated?.isCompleted ?: true)
    }

    // ── Grouping ──────────────────────────────────────────────────────────────

    @Test
    fun `groupedHabits separates habits by timeOfDay`() = runTest {
        fakeDao.seedHabit(HabitWithLog(makeHabit(id = 7L, timeOfDay = "MORNING"),   null, null, false, 0))
        fakeDao.seedHabit(HabitWithLog(makeHabit(id = 8L, timeOfDay = "EVENING"),   null, null, false, 0))
        fakeDao.seedHabit(HabitWithLog(makeHabit(id = 9L, timeOfDay = "ANYTIME"),   null, null, false, 0))
        advanceUntilIdle()

        val grouped = viewModel.groupedHabits.value
        assertTrue(grouped.containsKey("MORNING"))
        assertTrue(grouped.containsKey("EVENING"))
        assertTrue(grouped.containsKey("ANYTIME"))
        assertEquals(1, grouped["MORNING"]?.size)
        assertEquals(1, grouped["EVENING"]?.size)
    }

    @Test
    fun `habits with blank timeOfDay are grouped as ANYTIME`() = runTest {
        fakeDao.seedHabit(HabitWithLog(makeHabit(id = 10L, timeOfDay = ""), null, null, false, 0))
        advanceUntilIdle()

        assertTrue(viewModel.groupedHabits.value.containsKey("ANYTIME"))
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun makeHabit(
        id: Long = 0L,
        title: String = "Test Habit",
        timeOfDay: String = "ANYTIME",
        targetValue: Int = 0
    ) = HabitEntity(
        id               = id,
        title            = title,
        description      = "",
        category         = "General",
        targetDaysPerWeek = 7,
        reminderTime     = "",
        categoryColor    = 0xFF6366F1L,
        timeOfDay        = timeOfDay,
        targetValue      = targetValue,
        unit             = "",
        triggerContext   = ""
    )
}

// ── Fake DAO ──────────────────────────────────────────────────────────────────

/**
 * In-memory [HabitDao] implementation for unit tests.
 * Captures inserted/updated records for assertion and exposes a [MutableStateFlow]
 * that can be seeded with [HabitWithLog] items to drive [HomeViewModel] state.
 */
class FakeHabitDao : HabitDao {

    val insertedHabits = mutableListOf<HabitEntity>()
    val insertedLogs   = mutableListOf<HabitLogEntity>()
    val updatedLogs    = mutableListOf<HabitLogEntity>()

    private val _habitsFlow  = MutableStateFlow<List<HabitWithLog>>(emptyList())
    private var nextHabitId  = 100L
    private var nextLogId    = 200L

    fun seedHabit(habitWithLog: HabitWithLog) {
        _habitsFlow.value = _habitsFlow.value + habitWithLog
    }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        val id = nextHabitId++
        insertedHabits.add(habit.copy(id = id))
        return id
    }

    override suspend fun updateHabit(habit: HabitEntity) { /* not exercised in these tests */ }

    override suspend fun deleteHabit(habit: HabitEntity) { /* not exercised */ }

    override suspend fun insertHabitLog(log: HabitLogEntity): Long {
        val id = nextLogId++
        insertedLogs.add(log.copy(id = id))
        return id
    }

    override suspend fun updateHabitLog(log: HabitLogEntity) {
        updatedLogs.add(log)
    }

    override fun getHabitsForDate(dayStartUtc: Long): Flow<List<HabitWithLog>> =
        _habitsFlow.asStateFlow()

    override fun getHabitLogsInRange(startUtc: Long, endUtc: Long): Flow<List<HabitLogEntity>> =
        MutableStateFlow(emptyList())

    override suspend fun getHabitLogsBetween(startUtc: Long, endUtc: Long): List<HabitLogEntity> = emptyList()

    override suspend fun getHabitById(id: Long): HabitEntity? = null

    override suspend fun deleteLogsForHabit(habitId: Long) {}

    override suspend fun getHabitCategories(): List<HabitCategoryRow> = emptyList()

    override suspend fun getHabitsForReschedule(): List<HabitEntity> = emptyList()

    override suspend fun getHabitsByTrigger(trigger: String): List<HabitEntity> = emptyList()

    override suspend fun getLatestHabitLogForDate(habitId: Long, dayStartUtc: Long): HabitLogEntity? =
        insertedLogs
            .asReversed()
            .firstOrNull { it.habitId == habitId && it.date == dayStartUtc }

    override suspend fun deleteDuplicateLogsForDate(habitId: Long, dayStartUtc: Long): Int {
        val matches = insertedLogs.withIndex()
            .filter { (_, log) -> log.habitId == habitId && log.date == dayStartUtc }
        if (matches.size <= 1) return 0

        val keepIndex = matches.maxByOrNull { it.value.id }?.index ?: return 0
        var deleted = 0
        for (index in matches.asReversed().map { it.index }) {
            if (index != keepIndex) {
                insertedLogs.removeAt(index)
                deleted++
            }
        }
        return deleted
    }

    override suspend fun deleteHabitById(id: Long) {}

    override suspend fun getHabitCount(): Int = insertedHabits.size

    override suspend fun getTotalCompletedCount(): Int = insertedLogs.count { it.isCompleted }

    override suspend fun getCompletedCountInRange(startUtc: Long, endUtc: Long): Int =
        insertedLogs.count { it.isCompleted && it.date in startUtc..endUtc }

    override suspend fun getDistinctCompletedDates(): List<Long> =
        insertedLogs.filter { it.isCompleted }.map { it.date }.distinct().sortedDescending()
}
