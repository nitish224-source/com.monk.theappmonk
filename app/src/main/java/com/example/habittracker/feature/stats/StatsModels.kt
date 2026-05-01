package com.example.habittracker.feature.stats

data class BarPoint(val label: String, val percent: Float)
data class PieSlice(val category: String, val count: Int, val color: Long)
data class StatsResult(val bar: List<BarPoint>, val pie: List<PieSlice>)
