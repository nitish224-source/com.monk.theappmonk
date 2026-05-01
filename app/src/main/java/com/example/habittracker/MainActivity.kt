package com.example.habittracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.preferences.ThemeOption
import com.example.habittracker.data.preferences.ThemePreferences
import com.example.habittracker.data.preferences.UserPreferencesManager
import com.example.habittracker.data.preferences.UserProfile
import com.example.habittracker.feature.calendar.CalendarViewModel
import com.example.habittracker.feature.calendar.CalendarViewModelFactory
import com.example.habittracker.feature.home.HomeViewModel
import com.example.habittracker.feature.home.HomeViewModelFactory
import com.example.habittracker.feature.stats.StatsRepository
import com.example.habittracker.feature.stats.StatsViewModel
import com.example.habittracker.feature.stats.StatsViewModelFactory
import com.example.habittracker.navigation.Screen
import com.example.habittracker.navigation.bottomNavItems
import com.example.habittracker.reminder.AlarmScheduler
import com.example.habittracker.reminder.CalendarSyncManager
import com.example.habittracker.ui.screens.AddHabitScreen
import com.example.habittracker.ui.screens.CalendarScreen
import com.example.habittracker.ui.screens.HabitSuggestionsScreen
import com.example.habittracker.ui.screens.HomeScreen
import com.example.habittracker.ui.screens.OnboardingScreen
import com.example.habittracker.ui.screens.SettingsScreen
import com.example.habittracker.ui.screens.StatisticsScreen
import com.example.habittracker.ui.screens.onboarding.OnboardingViewModel
import com.example.habittracker.ui.theme.HabitTrackerTheme
import com.example.habittracker.ui.theme.PrimaryIndigo
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            HabitTrackerTheme { HabitApp() }
        }
    }
}

@Composable
fun HabitApp() {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember { DatabaseProvider.get(context) }
    val themePreferences = remember { ThemePreferences(context) }
    val userPreferencesManager = remember { UserPreferencesManager(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val statsViewModel: StatsViewModel =
        viewModel(factory = StatsViewModelFactory(StatsRepository(db.habitDao())))
    val homeViewModel: HomeViewModel =
        viewModel(factory = HomeViewModelFactory(db.habitDao()))
    val calendarViewModel: CalendarViewModel =
        viewModel(factory = CalendarViewModelFactory(db.habitDao()))
    val onboardingViewModel: OnboardingViewModel = viewModel()
    val themeOption by themePreferences.themeFlow.collectAsState(initial = ThemeOption.System)
    val userPrefs by userPreferencesManager.preferencesFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    // Request notification permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted silently */ }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (userPrefs == null) {
        HabitTrackerTheme(themeOption = themeOption) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = PrimaryIndigo)
                }
            }
        }
        return
    }

    val startDestination = if (userPrefs!!.isFirstLaunch) Screen.Onboarding.route else Screen.Home.route

    HabitTrackerTheme(themeOption = themeOption) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = { HabitBottomBar(navController) }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.padding(innerPadding),
                    enterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(300)
                        ) + fadeIn(tween(300))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(300)
                        ) + fadeOut(tween(300))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(300)
                        ) + fadeIn(tween(300))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(300)
                        ) + fadeOut(tween(300))
                    }
                ) {
                    // ── Onboarding ────────────────────────────────────────
                    composable(Screen.Onboarding.route) {
                        OnboardingScreen(
                            viewModel = onboardingViewModel,
                            onComplete = { uiState ->
                                scope.launch {
                                    // Save profile
                                    userPreferencesManager.saveProfile(
                                        UserProfile(
                                            name = uiState.name,
                                            age = uiState.age,
                                            gender = uiState.gender,
                                            weight = uiState.weight,
                                            height = uiState.height,
                                            drinksAlcohol = uiState.drinksAlcohol ?: false,
                                            smokes = uiState.smokes ?: false,
                                            location = uiState.location,
                                            chronicDiseases = uiState.chronicDiseases,
                                            medicationTime = uiState.medicationTime
                                        )
                                    )
                                    // Generate rule-based suggestions
                                    onboardingViewModel.generateSuggestions()
                                    navController.navigate(Screen.HabitSuggestions.route)
                                }
                            }
                        )
                    }

                    // ── Habit Suggestions ─────────────────────────────────
                    composable(Screen.HabitSuggestions.route) {
                        val suggestions by onboardingViewModel.suggestions.collectAsState()
                        val selections by onboardingViewModel.selections.collectAsState()
                        HabitSuggestionsScreen(
                            suggestions = suggestions,
                            selections = selections,
                            onToggle = { idx, checked -> onboardingViewModel.updateSelection(idx, checked) },
                            onFinalize = { kept ->
                                scope.launch {
                                    val scheduler = AlarmScheduler(context)
                                    val scheduledIds = mutableListOf<Long>()
                                    val insertedIds = mutableListOf<Long>()
                                    kept.forEach { suggested ->
                                        val newId = db.habitDao().insertHabit(
                                            HabitEntity(
                                                title = suggested.title,
                                                description = "",
                                                category = suggested.category.ifBlank { "Wellness" },
                                                targetDaysPerWeek = 0,
                                                reminderTime = suggested.reminderTime,
                                                categoryColor = categoryColorForName(suggested.category),
                                                timeOfDay = suggested.timeOfDay,
                                                targetValue = suggested.targetValue,
                                                unit = suggested.unit,
                                                triggerContext = "ONBOARDING"
                                            )
                                        )
                                        insertedIds.add(newId)
                                        if (suggested.reminderTime.isNotBlank()) {
                                            runCatching {
                                                val time = java.time.LocalTime.parse(suggested.reminderTime)
                                                scheduler.scheduleDaily(newId, suggested.title, time)
                                                scheduledIds.add(newId)
                                            }
                                        }
                                    }
                                    userPreferencesManager.setFirstLaunchCompleted()
                                    if (scheduledIds.isNotEmpty()) {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Scheduled ${scheduledIds.size} daily reminder(s)",
                                            actionLabel = "Undo",
                                            duration = androidx.compose.material3.SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            scheduledIds.forEach { scheduler.cancel(it) }
                                            insertedIds.forEach {
                                                db.habitDao().deleteLogsForHabit(it)
                                                db.habitDao().deleteHabitById(it)
                                            }
                                            navController.navigate(Screen.HabitSuggestions.route) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                            return@launch
                                        }
                                    }
                                    navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } }
                                }
                            }
                        )
                    }

                    // ── Home ──────────────────────────────────────────────
                    composable(Screen.Home.route) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onDeleteHabit = { homeViewModel.deleteHabit(context, it) },
                            onEditHabit = { id -> navController.navigate("addHabit/$id") },
                            onAddHabit = { navController.navigate("addHabit/-1") }
                        )
                    }

                    // ── Statistics ────────────────────────────────────────
                    composable(Screen.Statistics.route) {
                        StatisticsScreen(viewModel = statsViewModel)
                    }

                    // ── Calendar ──────────────────────────────────────────
                    composable(Screen.Calendar.route) {
                        val habits by calendarViewModel.habits.collectAsState()
                        val selectedDate by calendarViewModel.selectedDate.collectAsState()
                        val streak by calendarViewModel.currentStreak.collectAsState()
                        val totalCompleted by calendarViewModel.totalCompleted.collectAsState()
                        val completionRate by calendarViewModel.completionRate.collectAsState()
                        CalendarScreen(
                            habits = habits,
                            onToggleCompleted = { habit, done ->
                                calendarViewModel.toggleHabit(habit.id, done, selectedDate)
                            },
                            onDateSelected = { calendarViewModel.setDate(it) },
                            currentStreak = streak,
                            totalCompleted = totalCompleted,
                            completionRate = completionRate
                        )
                    }

                    // ── Settings ──────────────────────────────────────────
                    composable(Screen.Settings.route) {
                        val settingsScope = rememberCoroutineScope()
                        SettingsScreen(
                            themeOption = themeOption,
                            onThemeSelected = { option ->
                                settingsScope.launch { themePreferences.setTheme(option) }
                            },
                            userPreferencesManager = userPreferencesManager
                        )
                    }

                    // ── Add / Edit Habit ──────────────────────────────────
                    composable(
                        Screen.AddHabit.route,
                        arguments = listOf(
                            navArgument("habitId") {
                                type = NavType.StringType
                            }
                        )
                    ) { backStackEntry ->
                        val argId = backStackEntry.arguments?.getString("habitId")?.toLongOrNull()?.takeIf { it > 0 }
                        val addScope = rememberCoroutineScope()
                        val calendarSyncManager = remember { CalendarSyncManager(context) }

                        val calendarPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestMultiplePermissions()
                        ) { grantResults ->
                            // calendar sync happens after permission grant
                        }

                        AddHabitScreen(
                            habitId = argId,
                            onBack = { navController.popBackStack() },
                            onSave = { hid, name, category, reminderText, _, color, timeOfDay, target, unit ->
                                addScope.launch {
                                    if (hid == null) {
                                        val newId = db.habitDao().insertHabit(
                                            HabitEntity(
                                                title = name,
                                                description = "",
                                                category = category,
                                                targetDaysPerWeek = 0,
                                                reminderTime = reminderText,
                                                categoryColor = color,
                                                timeOfDay = timeOfDay,
                                                targetValue = target,
                                                unit = unit,
                                                triggerContext = ""
                                            )
                                        )
                                        if (reminderText.isNotBlank()) {
                                            runCatching {
                                                val time = java.time.LocalTime.parse(reminderText)
                                                AlarmScheduler(context).scheduleDaily(newId, name, time)
                                            }
                                        }
                                        // Calendar sync
                                        if (reminderText.isNotBlank()) {
                                            if (calendarSyncManager.hasCalendarPermission()) {
                                                calendarSyncManager.addHabitEvent(name, reminderText, "Habit reminder")
                                            } else {
                                                calendarPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.READ_CALENDAR,
                                                        Manifest.permission.WRITE_CALENDAR
                                                    )
                                                )
                                            }
                                        }
                                    } else {
                                        db.habitDao().updateHabit(
                                            HabitEntity(
                                                id = hid,
                                                title = name,
                                                description = "",
                                                category = category,
                                                targetDaysPerWeek = 0,
                                                reminderTime = reminderText,
                                                categoryColor = color,
                                                timeOfDay = timeOfDay,
                                                targetValue = target,
                                                unit = unit,
                                                triggerContext = ""
                                            )
                                        )
                                    }
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun categoryColorForName(category: String): Long = when (category.lowercase()) {
    "health"      -> 0xFF6366F1
    "hydration"   -> 0xFF0EA5E9
    "fitness"     -> 0xFF10B981
    "nutrition"   -> 0xFFF59E0B
    "mindfulness" -> 0xFF8B5CF6
    "wellness"    -> 0xFFF43F5E
    "sleep"       -> 0xFF6366F1
    "learning"    -> 0xFF0284C7
    "skincare"    -> 0xFFEC4899
    else          -> 0xFF6366F1
}

@Composable
fun HabitBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom bar on onboarding / suggestions
    val hideRoutes = setOf(Screen.Onboarding.route, Screen.HabitSuggestions.route)
    if (currentRoute in hideRoutes) return

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        bottomNavItems.forEach { screen ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(screen.icon, contentDescription = screen.label) },
                label = { Text(screen.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryIndigo,
                    selectedTextColor = PrimaryIndigo,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = PrimaryIndigo.copy(alpha = 0.12f)
                )
            )
        }
    }
}
