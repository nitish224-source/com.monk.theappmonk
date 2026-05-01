package com.example.habittracker.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class UserPreferences(
    val isFirstLaunch: Boolean = true,
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val weight: String = "",
    val height: String = "",
    val drinksAlcohol: Boolean = false,
    val smokes: Boolean = false,
    val location: String = "",
    val chronicDiseases: String = "",
    val medicationTime: String = ""
)

data class UserProfile(
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val weight: String = "",
    val height: String = "",
    val drinksAlcohol: Boolean = false,
    val smokes: Boolean = false,
    val location: String = "",
    val chronicDiseases: String = "",
    val medicationTime: String = ""
)

class UserPreferencesManager(private val context: Context) {

    val preferencesFlow: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        UserPreferences(
            isFirstLaunch = prefs[KEY_FIRST_LAUNCH] ?: true,
            name = prefs[KEY_NAME] ?: "",
            age = prefs[KEY_AGE] ?: "",
            gender = prefs[KEY_GENDER] ?: "",
            weight = prefs[KEY_WEIGHT] ?: "",
            height = prefs[KEY_HEIGHT] ?: "",
            drinksAlcohol = prefs[KEY_DRINKS_ALCOHOL] ?: false,
            smokes = prefs[KEY_SMOKES] ?: false,
            location = prefs[KEY_LOCATION] ?: "",
            chronicDiseases = prefs[KEY_CHRONIC_DISEASES] ?: "",
            medicationTime = prefs[KEY_MEDICATION_TIME] ?: ""
        )
    }

    suspend fun setFirstLaunchCompleted() {
        context.userPrefsDataStore.edit { prefs ->
            prefs[KEY_FIRST_LAUNCH] = false
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[KEY_NAME] = profile.name
            prefs[KEY_AGE] = profile.age
            prefs[KEY_GENDER] = profile.gender
            prefs[KEY_WEIGHT] = profile.weight
            prefs[KEY_HEIGHT] = profile.height
            prefs[KEY_DRINKS_ALCOHOL] = profile.drinksAlcohol
            prefs[KEY_SMOKES] = profile.smokes
            prefs[KEY_LOCATION] = profile.location
            prefs[KEY_CHRONIC_DISEASES] = profile.chronicDiseases
            prefs[KEY_MEDICATION_TIME] = profile.medicationTime
        }
    }

    companion object {
        private val Context.userPrefsDataStore by preferencesDataStore(name = "user_prefs")
        private val KEY_FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        private val KEY_NAME = stringPreferencesKey("name")
        private val KEY_AGE = stringPreferencesKey("age")
        private val KEY_GENDER = stringPreferencesKey("gender")
        private val KEY_WEIGHT = stringPreferencesKey("weight")
        private val KEY_HEIGHT = stringPreferencesKey("height")
        private val KEY_DRINKS_ALCOHOL = booleanPreferencesKey("drinks_alcohol")
        private val KEY_SMOKES = booleanPreferencesKey("smokes")
        private val KEY_LOCATION = stringPreferencesKey("location")
        private val KEY_CHRONIC_DISEASES = stringPreferencesKey("chronic_diseases")
        private val KEY_MEDICATION_TIME = stringPreferencesKey("medication_time")
    }
}
