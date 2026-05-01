package com.example.habittracker.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BedtimeOff
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.feature.suggestions.SuggestedHabit
import com.example.habittracker.ui.theme.AccentRose
import com.example.habittracker.ui.theme.PrimaryIndigo
import com.example.habittracker.ui.theme.SecondaryCyan

private val categoryGradients = mapOf(
    "Health"      to listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
    "Hydration"   to listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8)),
    "Fitness"     to listOf(Color(0xFF10B981), Color(0xFF34D399)),
    "Nutrition"   to listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)),
    "Mindfulness" to listOf(Color(0xFF8B5CF6), Color(0xFFA78BFA)),
    "Wellness"    to listOf(Color(0xFFF43F5E), Color(0xFFFB7185)),
    "Sleep"       to listOf(Color(0xFF6366F1), Color(0xFF06B6D4)),
    "Learning"    to listOf(Color(0xFF0EA5E9), Color(0xFF6366F1)),
    "Skincare"    to listOf(Color(0xFFF59E0B), Color(0xFFF43F5E)),
)

private fun categoryColor(cat: String): List<Color> =
    categoryGradients[cat] ?: listOf(PrimaryIndigo, SecondaryCyan)

private fun habitIcon(icon: String): ImageVector = when (icon) {
    "medication" -> Icons.Outlined.Medication
    "health"     -> Icons.Outlined.Spa
    "water"      -> Icons.Outlined.LocalDrink
    "fitness"    -> Icons.Outlined.FitnessCenter
    "walk"       -> Icons.Outlined.DirectionsWalk
    "yoga"       -> Icons.Outlined.SelfImprovement
    "nutrition"  -> Icons.Outlined.RestaurantMenu
    "breathe"    -> Icons.Outlined.Psychology
    "mindfulness"-> Icons.Outlined.SelfImprovement
    "wellness"   -> Icons.Outlined.Spa
    "book"       -> Icons.Outlined.Book
    "sleep"      -> Icons.Outlined.BedtimeOff
    "skincare"   -> Icons.Outlined.WbSunny
    "energy"     -> Icons.Outlined.Bolt
    else         -> Icons.Outlined.Spa
}

@Composable
fun HabitSuggestionsScreen(
    suggestions: List<SuggestedHabit>,
    selections: List<Boolean>,
    onToggle: (Int, Boolean) -> Unit,
    onFinalize: (List<SuggestedHabit>) -> Unit
) {
    val localSelections = remember(suggestions, selections) {
        mutableStateListOf<Boolean>().apply {
            addAll(selections.ifEmpty { List(suggestions.size) { true } })
        }
    }

    LaunchedEffect(selections, suggestions) {
        localSelections.clear()
        localSelections.addAll(selections.ifEmpty { List(suggestions.size) { true } })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PrimaryIndigo.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Your Personalised Plan",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
                "Based on your profile we've crafted ${suggestions.size} habits. Uncheck any you'd like to skip.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF10B981), CircleShape)
                )
                Text(
                    "${localSelections.count { it }} selected",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // ── List ──────────────────────────────────────────────────────────
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(suggestions) { index, habit ->
                SuggestionCard(
                    habit = habit,
                    selected = localSelections.getOrElse(index) { true },
                    onToggle = { checked ->
                        if (index in localSelections.indices) {
                            localSelections[index] = checked
                            onToggle(index, checked)
                        }
                    }
                )
            }
        }

        // ── CTA Button ────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp, top = 8.dp)
        ) {
            Button(
                onClick = {
                    val kept = suggestions.filterIndexed { idx, _ ->
                        localSelections.getOrElse(idx) { true }
                    }
                    onFinalize(kept)
                },
                enabled = localSelections.any { it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryIndigo,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text("Start My Journey", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    habit: SuggestedHabit,
    selected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = categoryColor(habit.category)
    val accent = colors.first()
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.08f)
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        animationSpec = spring(),
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.35f)
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        animationSpec = spring(),
        label = "cardBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable { onToggle(!selected) }
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Category icon
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Brush.linearGradient(colors), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = habitIcon(habit.icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        // Content
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(habit.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryPill(habit.category, accent)
                if (habit.targetValue > 0) {
                    Text(
                        "${habit.targetValue} ${habit.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (habit.reminderTime.isNotBlank()) {
                    Text(
                        "· ${habit.reminderTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (habit.reason.isNotBlank()) {
                Text(
                    habit.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        }

        // Toggle circle
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant)
                .border(2.dp, if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                .clip(CircleShape)
                .then(
                    Modifier.padding(0.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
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

@Composable
private fun CategoryPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
