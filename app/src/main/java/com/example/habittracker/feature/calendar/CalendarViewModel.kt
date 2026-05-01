package com.example.habittracker.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.entity.HabitLogEntity
import com.example.habittracker.ui.screens.HabitDayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.util.Log
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CalendarViewModel(private val dao: HabitDao) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _habits = MutableStateFlow<List<HabitDayItem>>(emptyList())
    val habits: StateFlow<List<HabitDayItem>> = _habits.asStateFlow()

    private val _currentStreak = MutableStateFlow(0)
    val currentStreak: StateFlow<Int> = _currentStreak.asStateFlow()

    private val _totalCompleted = MutableStateFlow(0)
    val totalCompleted: StateFlow<Int> = _totalCompleted.asStateFlow()

    private val _completionRate = MutableStateFlow(0)
    val completionRate: StateFlow<Int> = _completionRate.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadForDate(_selectedDate.value)
        computeStats()
    }

    fun setDate(date: LocalDate) {
        _selectedDate.value = date
        loadForDate(date)
    }

    fun toggleHabit(habitId: Long, completed: Boolean, date: LocalDate) {
        val dayMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val logId = _habits.value.firstOrNull { it.id == habitId }?.logId

        // Optimistic UI update
        _habits.update { current ->
            current.map { if (it.id == habitId) it.copy(isCompleted = completed) else it }
        }

        // Persist in background, then refresh stats
        viewModelScope.launch(Dispatchers.IO) {
            if (logId != null) {
                dao.updateHabitLog(
                    HabitLogEntity(
                        id = logId,
                        habitId = habitId,
                        date = dayMillis,
                        isCompleted = completed
                    )
                )
            } else {
                dao.insertHabitLog(
                    HabitLogEntity(
                        habitId = habitId,
                        date = dayMillis,
                        isCompleted = completed
                    )
                )
            }
        }
    }

    private fun loadForDate(date: LocalDate) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val dayMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                dao.getHabitsForDate(dayMillis).collectLatest { list ->
                    _habits.value = list.map {
                        HabitDayItem(
                            id = it.habit.id,
                            title = it.habit.title,
                            isCompleted = it.isCompleted ?: false,
                            logId = it.logId
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("CalendarViewModel", "Failed to load date $date", e)
            }
        }
    }

    private fun computeStats() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // ── Streak ──
                val completedDates = dao.getDistinctCompletedDates()
                    .map { millis ->
                        Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    .sortedDescending()

                var streak = 0
                var expected = LocalDate.now()
                // If today isn't done yet, allow streak to be measured from yesterday
                if (completedDates.isNotEmpty() && completedDates.first() == expected.minusDays(1)) {
                    expected = expected.minusDays(1)
                }
                for (date in completedDates) {
                    if (date == expected) {
                        streak++
                        expected = expected.minusDays(1)
                    } else if (date < expected) {
                        break
                    }
                }
                _currentStreak.value = streak

                // ── Total completed (ever) ──
                _totalCompleted.value = dao.getTotalCompletedCount()

                // ── Rate: completed days / 30 days × 100 ──
                val zone = ZoneId.systemDefault()
                val endMillis = LocalDate.now()
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                val startMillis = LocalDate.now().minusDays(29)
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                val completionsIn30 = dao.getCompletedCountInRange(startMillis, endMillis)
                val habitCount = dao.getHabitCount()
                _completionRate.value = if (habitCount > 0)
                    (completionsIn30 * 100 / (habitCount * 30)).coerceIn(0, 100)
                else 0
            } catch (e: Exception) {
                Log.e("CalendarViewModel", "Stats computation failed", e)
            }
        }
    }
}
