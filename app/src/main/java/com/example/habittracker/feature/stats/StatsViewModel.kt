package com.example.habittracker.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import android.util.Log

data class StatsUiState(
    val timeframe: Timeframe = Timeframe.WEEK,
    val bar: List<BarPoint> = emptyList(),
    val pie: List<PieSlice> = emptyList(),
    val loading: Boolean = false
)

class StatsViewModel(private val repo: StatsRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(StatsUiState(loading = true))
    val uiState: StateFlow<StatsUiState> = _uiState

    // Cancel any in-flight load before starting a new one, so rapid timeframe
    // changes don't pile up concurrent DB queries that thrash the connection pool.
    private var loadJob: Job? = null

    fun load(timeframe: Timeframe) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                _uiState.value = _uiState.value.copy(timeframe = timeframe, loading = true)
                val stats = repo.loadStats(timeframe)
                _uiState.value = StatsUiState(
                    timeframe = timeframe,
                    bar = stats.bar,
                    pie = stats.pie,
                    loading = false
                )
            } catch (e: Exception) {
                Log.e("StatsViewModel", "Failed to load stats for $timeframe", e)
                _uiState.value = _uiState.value.copy(loading = false)
            }
        }
    }

    init {
        load(Timeframe.WEEK)
    }
}
