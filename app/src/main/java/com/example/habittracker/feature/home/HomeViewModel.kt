package com.example.habittracker.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.dao.HabitWithLog
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import com.example.habittracker.reminder.AlarmScheduler
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class HomeViewModel(
    private val dao: HabitDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _habits = MutableStateFlow<List<HabitWithLog>>(emptyList())
    val habits: StateFlow<List<HabitWithLog>> = _habits

    private val _groupedHabits = MutableStateFlow<Map<String, List<HabitWithLog>>>(emptyMap())
    val groupedHabits: StateFlow<Map<String, List<HabitWithLog>>> = _groupedHabits

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    // Tracks the active Flow collector job so it can be cancelled before starting a new one.
    // Without this, every date change launches a new collector that NEVER stops — leading to
    // dozens of concurrent DB readers that exhaust the connection pool and freeze the UI.
    private var loadJob: Job? = null

    private fun dayStartUtc(date: LocalDate): Long = date
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    init {
        refreshForDate(_selectedDate.value)
    }

    fun setDate(date: LocalDate) {
        _selectedDate.value = date
        refreshForDate(date)
    }

    private fun refreshForDate(date: LocalDate) {
        loadJob?.cancel()                          // stop the previous collector
        loadJob = viewModelScope.launch(ioDispatcher) {
            try {
                val dayMillis = dayStartUtc(date)
                dao.getHabitsForDate(dayMillis).collectLatest { list ->
                    _habits.value = list
                    _groupedHabits.value = list.groupBy { it.habit.timeOfDay.ifBlank { "ANYTIME" } }
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load habits", e)
            }
        }
    }

    fun toggleHabitCompletion(habitId: Long, isCompleted: Boolean) {
        val existing = _habits.value.firstOrNull { it.habit.id == habitId }
        val existingLog = existing?.logId
        val dateMillis = dayStartUtc(_selectedDate.value)

        // Optimistic UI update
        _habits.value = _habits.value.map {
            if (it.habit.id == habitId) it.copy(isCompleted = isCompleted) else it
        }
        _groupedHabits.value = _habits.value.groupBy { it.habit.timeOfDay.ifBlank { "ANYTIME" } }

        viewModelScope.launch(ioDispatcher) {
            if (existingLog != null) {
                dao.updateHabitLog(
                    HabitLogEntity(
                        id = existingLog,
                        habitId = habitId,
                        date = dateMillis,
                        isCompleted = isCompleted,
                        progressValue = existing?.progressValue ?: 0
                    )
                )
            } else {
                dao.insertHabitLog(
                    HabitLogEntity(
                        habitId = habitId,
                        date = dateMillis,
                        isCompleted = isCompleted,
                        progressValue = existing?.progressValue ?: 0
                    )
                )
            }
        }
    }

    fun quickAddHabit(title: String, category: String = "General", categoryColor: Long = 0xFF6366F1) {
        if (title.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            dao.insertHabit(
                HabitEntity(
                    title = title.trim(),
                    description = "",
                    category = category,
                    targetDaysPerWeek = 0,
                    reminderTime = "",
                    categoryColor = categoryColor,
                    timeOfDay = "ANYTIME",
                    targetValue = 0,
                    unit = "",
                    triggerContext = ""
                )
            )
        }
    }

    fun incrementProgress(habitId: Long, amount: Int = 1) {
        val currentDate = _selectedDate.value
        val dayMillis = dayStartUtc(currentDate)
        val habit = _habits.value.firstOrNull { it.habit.id == habitId } ?: return
        val existingLogId = habit.logId
        val newProgress = (habit.progressValue ?: 0) + amount
        val isComplete = habit.habit.targetValue > 0 && newProgress >= habit.habit.targetValue

        // Optimistic UI update
        _habits.value = _habits.value.map {
            if (it.habit.id == habitId) it.copy(
                progressValue = newProgress,
                isCompleted = if (habit.habit.targetValue > 0) isComplete else it.isCompleted
            ) else it
        }
        _groupedHabits.value = _habits.value.groupBy { it.habit.timeOfDay.ifBlank { "ANYTIME" } }

        viewModelScope.launch(ioDispatcher) {
            val log = HabitLogEntity(
                id = existingLogId ?: 0,
                habitId = habitId,
                date = dayMillis,
                isCompleted = if (habit.habit.targetValue > 0) isComplete else habit.isCompleted ?: false,
                progressValue = newProgress
            )
            if (existingLogId != null) dao.updateHabitLog(log) else dao.insertHabitLog(log)
        }
    }

    fun deleteHabit(context: Context, habit: HabitEntity) {
        viewModelScope.launch(ioDispatcher) {
            try {
                AlarmScheduler(context).cancel(habit.id)
                dao.deleteHabit(habit)
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Delete failed", e)
            }
        }
    }
}
