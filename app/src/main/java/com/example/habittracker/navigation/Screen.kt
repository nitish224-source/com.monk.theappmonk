package com.example.habittracker.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Outlined.Home)
    object Statistics : Screen("stats", "Stats", Icons.Outlined.Leaderboard)
    object Calendar : Screen("calendar", "Calendar", Icons.Outlined.CalendarMonth)
    object Settings : Screen("settings", "Settings", Icons.Outlined.Settings)
    object AddHabit : Screen("addHabit/{habitId}", "Add Habit", Icons.Outlined.Add)
    object Onboarding : Screen("onboarding", "Onboarding", Icons.Outlined.Home)
    object HabitSuggestions : Screen("habitSuggestions", "Your Plan", Icons.Outlined.Home)
}

val bottomNavItems = listOf(Screen.Home, Screen.Statistics, Screen.Calendar, Screen.Settings)
