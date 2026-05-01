package com.example.habittracker.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import com.example.habittracker.feature.suggestions.HabitRecommendationEngine
import com.example.habittracker.feature.suggestions.RecommendationParams
import com.example.habittracker.feature.suggestions.SuggestedHabit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OnboardingUiState(
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val height: String = "",
    val weight: String = "",
    val location: String = "",
    val drinksAlcohol: Boolean? = null,
    val smokes: Boolean? = null,
    val chronicDiseases: String = "",
    val medicationTime: String = ""
)

class OnboardingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SuggestedHabit>>(emptyList())
    val suggestions: StateFlow<List<SuggestedHabit>> = _suggestions.asStateFlow()

    private val _selections = MutableStateFlow<List<Boolean>>(emptyList())
    val selections: StateFlow<List<Boolean>> = _selections.asStateFlow()

    fun setName(value: String) = _uiState.update { it.copy(name = value) }
    fun setAge(value: String) = _uiState.update { it.copy(age = value) }
    fun setGender(value: String) = _uiState.update { it.copy(gender = value) }
    fun setHeight(value: String) = _uiState.update { it.copy(height = value) }
    fun setWeight(value: String) = _uiState.update { it.copy(weight = value) }
    fun setLocation(value: String) = _uiState.update { it.copy(location = value) }
    fun setDrinksAlcohol(value: Boolean) = _uiState.update { it.copy(drinksAlcohol = value) }
    fun setSmokes(value: Boolean) = _uiState.update { it.copy(smokes = value) }
    fun setChronicDiseases(value: String) = _uiState.update { it.copy(chronicDiseases = value) }
    fun setMedicationTime(value: String) = _uiState.update { it.copy(medicationTime = value) }

    fun generateSuggestions(): List<SuggestedHabit> {
        val state = _uiState.value
        val diseases = state.chronicDiseases
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val params = RecommendationParams(
            heightCm = state.height.toFloatOrNull(),
            weightKg = state.weight.toFloatOrNull(),
            age = state.age.toIntOrNull(),
            gender = state.gender,
            chronicDiseases = diseases,
            location = state.location,
            drinksAlcohol = state.drinksAlcohol ?: false,
            smokes = state.smokes ?: false,
            medicationTime = state.medicationTime
        )
        val result = HabitRecommendationEngine.generate(params)
        _suggestions.value = result
        _selections.value = List(result.size) { true }
        return result
    }

    fun updateSelection(index: Int, checked: Boolean) {
        _selections.update { current ->
            if (index !in current.indices) current
            else current.toMutableList().also { it[index] = checked }
        }
    }

    fun bmiString(): String {
        val h = _uiState.value.height.toFloatOrNull() ?: return ""
        val w = _uiState.value.weight.toFloatOrNull() ?: return ""
        if (h <= 0) return ""
        val bmi = HabitRecommendationEngine.computeBmi(h, w)
        val cat = HabitRecommendationEngine.bmiCategory(bmi)
        return "BMI %.1f • %s".format(bmi, cat)
    }
}
