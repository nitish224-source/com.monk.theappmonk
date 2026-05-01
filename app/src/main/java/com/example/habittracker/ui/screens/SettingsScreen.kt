package com.example.habittracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.data.preferences.ThemeOption
import com.example.habittracker.data.preferences.UserPreferencesManager
import com.example.habittracker.feature.suggestions.HabitRecommendationEngine
import com.example.habittracker.ui.theme.AccentRose
import com.example.habittracker.ui.theme.PrimaryIndigo
import com.example.habittracker.ui.theme.SecondaryCyan

@Composable
fun SettingsScreen(
    themeOption: ThemeOption,
    onThemeSelected: (ThemeOption) -> Unit,
    userPreferencesManager: UserPreferencesManager
) {
    val userPrefs by userPreferencesManager.preferencesFlow.collectAsState(initial = null)
    var selected by remember(themeOption) { mutableStateOf(themeOption) }

    // Compute BMI if available
    val bmiText = remember(userPrefs) {
        val prefs = userPrefs ?: return@remember ""
        val h = prefs.height.toFloatOrNull() ?: return@remember ""
        val w = prefs.weight.toFloatOrNull() ?: return@remember ""
        if (h <= 0) return@remember ""
        val bmi = HabitRecommendationEngine.computeBmi(h, w)
        val cat = HabitRecommendationEngine.bmiCategory(bmi)
        "%.1f • %s".format(bmi, cat)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                // ── Page title ──────────────────────────────────────────
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp, end = 20.dp)
                )
            }

            // ── Profile card ────────────────────────────────────────────
            item {
                userPrefs?.let { prefs ->
                    ProfileCard(
                        name = prefs.name,
                        location = prefs.location,
                        height = prefs.height,
                        weight = prefs.weight,
                        bmiText = bmiText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // ── Health summary ──────────────────────────────────────────
            item {
                userPrefs?.let { prefs ->
                    if (prefs.chronicDiseases.isNotBlank() && !prefs.chronicDiseases.lowercase().contains("none")) {
                        HealthSummaryCard(
                            diseases = prefs.chronicDiseases,
                            medicationTime = prefs.medicationTime,
                            smokes = prefs.smokes,
                            drinksAlcohol = prefs.drinksAlcohol,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // ── Appearance ──────────────────────────────────────────────
            item {
                SettingsSection(
                    title = "Appearance",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ThemeOption.entries.forEach { option ->
                            ThemeRow(
                                option = option,
                                selected = selected == option,
                                onSelect = {
                                    selected = option
                                    onThemeSelected(option)
                                }
                            )
                        }
                    }
                }
            }

            // ── About ────────────────────────────────────────────────────
            item {
                SettingsSection(
                    title = "About",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = PrimaryIndigo, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Habit Tracker", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "Personalised habits based on your health profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun ProfileCard(
    name: String,
    location: String,
    height: String,
    weight: String,
    bmiText: String,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.linearGradient(listOf(PrimaryIndigo, SecondaryCyan))
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        name.ifBlank { "Your Profile" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    if (location.isNotBlank()) {
                        Text(location, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
        if (height.isNotBlank() || weight.isNotBlank() || bmiText.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (height.isNotBlank()) {
                    MetricItem(label = "Height", value = "${height} cm", icon = Icons.Outlined.MonitorWeight)
                }
                if (weight.isNotBlank()) {
                    MetricItem(label = "Weight", value = "${weight} kg", icon = Icons.Outlined.MonitorWeight)
                }
                if (bmiText.isNotBlank()) {
                    MetricItem(label = "BMI", value = bmiText.split("•").firstOrNull()?.trim() ?: bmiText, icon = Icons.Outlined.MonitorWeight)
                }
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryIndigo)
    }
}

@Composable
private fun HealthSummaryCard(
    diseases: String,
    medicationTime: String,
    smokes: Boolean,
    drinksAlcohol: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AccentRose.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Health Profile", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AccentRose)
            diseases.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { d ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(6.dp).background(AccentRose, CircleShape))
                    Text(d, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (medicationTime.isNotBlank()) {
                Text("Medication at $medicationTime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val lifestyle = listOfNotNull(
                if (smokes) "Smoker" else null,
                if (drinksAlcohol) "Drinks Alcohol" else null
            )
            if (lifestyle.isNotEmpty()) {
                Text(lifestyle.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryIndigo
            )
            content()
        }
    }
}

@Composable
private fun ThemeRow(option: ThemeOption, selected: Boolean, onSelect: () -> Unit) {
    val (label, subtitle, icon) = when (option) {
        ThemeOption.System -> Triple("Match System", "Follow device setting", Icons.Outlined.Brightness4)
        ThemeOption.Light -> Triple("Light", "Bright mode", Icons.Outlined.LightMode)
        ThemeOption.Dark -> Triple("Dark (True Black)", "AMOLED power-saving", Icons.Outlined.DarkMode)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) PrimaryIndigo else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(selectedColor = PrimaryIndigo)
        )
    }
}
