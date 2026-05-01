package com.example.habittracker.feature.stats

import com.example.habittracker.data.dao.HabitDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek

class PredictiveInsightsEngine(private val dao: HabitDao) {
    suspend fun dangerDay(): String? = withContext(Dispatchers.IO) {
        val now = java.time.LocalDate.now()
        val start = now.minusDays(30).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = now.atTime(23, 59).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val logs = dao.getHabitLogsBetween(start, end)
        if (logs.isEmpty()) return@withContext null
        val grouped = logs.groupBy {
            java.time.Instant.ofEpochMilli(it.date).atZone(java.time.ZoneId.systemDefault()).dayOfWeek
        }
        val rates = grouped.mapValues { (_, list) ->
            val completed = list.count { it.isCompleted }
            completed.toFloat() / list.size
        }
        val min = rates.minByOrNull { it.value } ?: return@withContext null
        min.key.name to min.value
        min.key.name
    }
}
