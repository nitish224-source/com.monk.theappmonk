package com.example.habittracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.ui.theme.PrimaryIndigo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val kPresetCategories = listOf(
    "Fitness", "Nutrition", "Hydration", "Mindfulness",
    "Health", "Learning", "Sleep", "Wellness", "Work", "Social"
)

private val kColorOptions = listOf(
    Color(0xFF6366F1.toInt()), // Indigo
    Color(0xFF10B981.toInt()), // Emerald
    Color(0xFF0EA5E9.toInt()), // Sky
    Color(0xFFF59E0B.toInt()), // Amber
    Color(0xFFF43F5E.toInt()), // Rose
    Color(0xFF8B5CF6.toInt()), // Violet
    Color(0xFF06B6D4.toInt()), // Cyan
    Color(0xFFEC4899.toInt()), // Pink
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddHabitScreen(
    habitId: Long? = null,
    onSave: (
        habitId: Long?, name: String, category: String, reminder: String,
        days: Set<DayOfWeekUi>, categoryColor: Long, timeOfDay: String, target: Int, unit: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var timeOfDay by remember { mutableStateOf("ANYTIME") }
    var targetValueText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(kColorOptions.first()) }
    var showTimePicker by remember { mutableStateOf(false) }
    var reminderSet by remember { mutableStateOf(false) }
    val timeState = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = true)
    val displayReminder = if (reminderSet) "%02d:%02d".format(timeState.hour, timeState.minute) else ""

    LaunchedEffect(habitId) {
        if (habitId != null) {
            val dao = com.example.habittracker.data.db.DatabaseProvider.get(context).habitDao()
            val habit = withContext(Dispatchers.IO) { dao.getHabitById(habitId) }
            if (habit != null) {
                name = habit.title
                category = habit.category
                timeOfDay = habit.timeOfDay
                targetValueText = if (habit.targetValue > 0) habit.targetValue.toString() else ""
                unit = habit.unit
                selectedColor = kColorOptions.firstOrNull { it.toArgb() == Color(habit.categoryColor.toInt()).toArgb() }
                    ?: Color(habit.categoryColor.toInt())
                if (habit.reminderTime.isNotBlank()) reminderSet = true
            }
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = { reminderSet = true; showTimePicker = false }) {
                    Text("Set", color = PrimaryIndigo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) }
        )
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ──────────────────────────────────────────────────
            TopAppBar(
                title = {
                    Text(
                        if (habitId == null) "New Habit" else "Edit Habit",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ── Habit name ───────────────────────────────────────────
                FormSection(title = "Habit Name") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("e.g. Drink 8 glasses of water") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = habitTextFieldColors()
                    )
                }

                // ── Category ─────────────────────────────────────────────
                FormSection(title = "Category") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            placeholder = { Text("Type or pick below") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = habitTextFieldColors()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            kPresetCategories.forEach { preset ->
                                FilterChip(
                                    selected = category.equals(preset, ignoreCase = true),
                                    onClick = { category = preset },
                                    label = { Text(preset, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryIndigo.copy(alpha = 0.15f),
                                        selectedLabelColor = PrimaryIndigo
                                    )
                                )
                            }
                        }
                    }
                }

                // ── Time of day ───────────────────────────────────────────
                FormSection(title = "Time of Day") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "MORNING" to "☀️ Morning",
                            "AFTERNOON" to "🌤 Afternoon",
                            "EVENING" to "🌙 Evening",
                            "ANYTIME" to "⭐ Anytime"
                        ).forEach { (slot, label) ->
                            FilterChip(
                                selected = timeOfDay == slot,
                                onClick = { timeOfDay = slot },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryIndigo.copy(alpha = 0.15f),
                                    selectedLabelColor = PrimaryIndigo
                                )
                            )
                        }
                    }
                }

                // ── Reminder ──────────────────────────────────────────────
                FormSection(title = "Daily Reminder") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                1.dp,
                                if (reminderSet) PrimaryIndigo.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { showTimePicker = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = if (reminderSet) PrimaryIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (reminderSet) displayReminder else "No reminder set",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (reminderSet) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (reminderSet) PrimaryIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!reminderSet) {
                                Text(
                                    "Tap to set a daily reminder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                        if (reminderSet) {
                            TextButton(onClick = { reminderSet = false }) {
                                Text("Clear", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // ── Target ────────────────────────────────────────────────
                FormSection(title = "Target (Optional)") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = targetValueText,
                            onValueChange = { targetValueText = it.filter { ch -> ch.isDigit() } },
                            placeholder = { Text("Amount") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = habitTextFieldColors()
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            placeholder = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = habitTextFieldColors()
                        )
                    }
                    Text(
                        "e.g. 8 glasses • 10 minutes • 3 sets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ── Colour picker ─────────────────────────────────────────
                FormSection(title = "Colour") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        kColorOptions.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selectedColor == c) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = c },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColor == c) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            // ── Save button ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = {
                        val targetVal = targetValueText.toIntOrNull() ?: 0
                        onSave(
                            habitId, name, category.ifBlank { "General" },
                            displayReminder,
                            emptySet(), selectedColor.toArgb().toLong(),
                            timeOfDay, targetVal, unit
                        )
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryIndigo,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        if (habitId == null) "Save Habit" else "Update Habit",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun habitTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryIndigo,
    cursorColor = PrimaryIndigo
)

enum class DayOfWeekUi(val short: String) {
    M("M"), T("T"), W("W"), TH("Th"), F("F"), S("S"), SU("Su");
}
