package com.example.habittracker.feature.stats

import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.entity.HabitLogEntity
import java.time.*
import java.time.temporal.ChronoField
import java.time.temporal.TemporalAdjusters

class StatsRepository(private val dao: HabitDao) {

    suspend fun loadStats(timeframe: Timeframe, clock: Clock = Clock.systemUTC()): StatsResult {
        val today = LocalDate.now(clock)
        val range = timeframeRange(today, timeframe)
        val logs = dao.getHabitLogsBetween(range.startEpoch, range.endEpoch)
        val categories = dao.getHabitCategories().associate { it.id to it }

        val bar = buildBarData(timeframe, range, logs)
        val pie = buildPieData(logs, categories)
        return StatsResult(bar = bar, pie = pie)
    }

    private fun buildBarData(
        timeframe: Timeframe,
        range: DateRange,
        logs: List<HabitLogEntity>
    ): List<BarPoint> {
        val buckets = timeframeBuckets(range, timeframe)
        val grouped = logs.groupBy { range.bucketKey(it.date, timeframe) }
        return buckets.map { bucketId ->
            val bucketLogs = grouped[bucketId].orEmpty()
            val total = bucketLogs.size
            val completed = bucketLogs.count { it.isCompleted }
            val percent = if (total == 0) 0f else (completed * 100f / total)
            BarPoint(label = range.bucketLabel(bucketId, timeframe), percent = percent)
        }
    }

    private fun buildPieData(
        logs: List<HabitLogEntity>,
        categories: Map<Long, com.example.habittracker.data.dao.HabitCategoryRow>
    ): List<PieSlice> {
        val completedWithCategory = logs.filter { it.isCompleted }.map { log ->
            val cat = categories[log.habitId]
            val name = cat?.category?.ifBlank { "Uncategorized" } ?: "Uncategorized"
            val color = cat?.categoryColor ?: 0xFF6366F1
            Triple(name, color, log)
        }
        return completedWithCategory
            .groupBy { it.first }
            .map { (categoryName, triples) ->
                val color = triples.first().second
                PieSlice(category = categoryName, count = triples.size, color = color)
            }
    }

    private fun timeframeRange(today: LocalDate, timeframe: Timeframe): DateRange {
        val zone = ZoneOffset.UTC
        val start = when (timeframe) {
            Timeframe.WEEK -> today.with(DayOfWeek.MONDAY)
            Timeframe.MONTH -> today.withDayOfMonth(1)
            Timeframe.QUARTER -> {
                val qStartMonth = ((today.monthValue - 1) / 3) * 3 + 1
                LocalDate.of(today.year, qStartMonth, 1)
            }
            Timeframe.YEAR -> LocalDate.of(today.year, 1, 1)
        }
        val end = when (timeframe) {
            Timeframe.WEEK -> start.plusDays(6)
            Timeframe.MONTH -> start.with(TemporalAdjusters.lastDayOfMonth())
            Timeframe.QUARTER -> start.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth())
            Timeframe.YEAR -> start.with(TemporalAdjusters.lastDayOfYear())
        }
        return DateRange(start, end, zone)
    }

    private fun timeframeBuckets(range: DateRange, timeframe: Timeframe): List<Int> = when (timeframe) {
        Timeframe.WEEK -> (0..6).toList()
        Timeframe.MONTH -> {
            val startWeek = range.start.get(ChronoField.ALIGNED_WEEK_OF_MONTH)
            val endWeek = range.end.get(ChronoField.ALIGNED_WEEK_OF_MONTH)
            (startWeek..endWeek).toList()
        }
        Timeframe.QUARTER -> listOf(0, 1, 2)
        Timeframe.YEAR -> (1..12).toList()
    }
}

data class DateRange(val start: LocalDate, val end: LocalDate, val zone: ZoneId) {
    val startEpoch: Long = start.atStartOfDay(zone).toInstant().toEpochMilli()
    val endEpoch: Long = end.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()

    fun bucketKey(epochMillis: Long, timeframe: Timeframe): Int {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        return when (timeframe) {
            Timeframe.WEEK -> date.dayOfWeek.ordinal // 0..6
            Timeframe.MONTH -> date.get(ChronoField.ALIGNED_WEEK_OF_MONTH)
            Timeframe.QUARTER -> date.month.value - start.month.value
            Timeframe.YEAR -> date.month.value // 1..12
        }
    }

    fun bucketLabel(bucket: Int, timeframe: Timeframe): String = when (timeframe) {
        Timeframe.WEEK -> DayOfWeek.of(bucket + 1).name.take(3)
        Timeframe.MONTH -> "W$bucket"
        Timeframe.QUARTER -> start.plusMonths(bucket.toLong()).month.name.take(3)
        Timeframe.YEAR -> Month.of(bucket).name.take(3)
    }
}
