package com.example.habittracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.feature.home.HomeViewModel
import com.example.habittracker.ui.theme.AccentRose
import com.example.habittracker.ui.theme.PrimaryIndigo
import com.example.habittracker.ui.theme.SecondaryCyan
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val sectionOrder = listOf("MORNING", "AFTERNOON", "EVENING", "ANYTIME")

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onDeleteHabit: (HabitEntity) -> Unit,
    onEditHabit: (Long) -> Unit,
    onAddHabit: () -> Unit = {}
) {
    val grouped by viewModel.groupedHabits.collectAsState()
    val allHabits by viewModel.habits.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    var quickTitle by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val totalCount = allHabits.size
    val doneCount = allHabits.count { it.isCompleted == true }
    val completionPct = if (totalCount > 0) (doneCount * 100f / totalCount).toInt() else 0

    val today = LocalDate.now()
    val quotes = remember {
        listOf(
            "Small wins build big momentum.",
            "Discipline beats motivation.",
            "One step today beats zero tomorrow.",
            "Progress is progress, no matter how small.",
            "Consistency compounds like interest.",
            "Your future self is watching.",
            "Momentum over mood.",
            "Keep the chain unbroken.",
            "Done is better than perfect.",
            "Invest in your routines."
        )
    }
    val todayQuote = quotes[(today.toEpochDay() % quotes.size).toInt()]

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // ── Greeting header ──────────────────────────────────────────
            item {
                HomeHeader(
                    date = selectedDate,
                    completionPct = completionPct,
                    doneCount = doneCount,
                    totalCount = totalCount,
                    quote = todayQuote
                )
            }

            // ── Date strip ───────────────────────────────────────────────
            item {
                DateStrip(
                    selectedDate = selectedDate,
                    onSelect = { viewModel.setDate(it) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // ── Quick add bar ─────────────────────────────────────────────
            item {
                QuickAddBar(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    onAdd = {
                        if (quickTitle.isNotBlank()) {
                            viewModel.quickAddHabit(quickTitle)
                            quickTitle = ""
                        }
                    },
                    onFullAdd = onAddHabit,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (grouped.isEmpty()) {
                item {
                    EmptyHabitsState(modifier = Modifier.padding(32.dp))
                }
            } else {
                sectionOrder.forEach { section ->
                    val habits = grouped[section].orEmpty()
                    if (habits.isNotEmpty()) {
                        stickyHeader {
                            SectionHeader(section)
                        }
                        items(habits, key = { it.habit.id }) { habitWithLog ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = {
                                    if (it != SwipeToDismissBoxValue.Settled) {
                                        onDeleteHabit(habitWithLog.habit)
                                    }
                                    true
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.error),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.padding(end = 20.dp)
                                        )
                                    }
                                }
                            ) {
                                HabitCard(
                                    title = habitWithLog.habit.title,
                                    category = habitWithLog.habit.category.ifBlank { "General" },
                                    categoryColor = habitWithLog.habit.categoryColor,
                                    progress = habitWithLog.progressValue ?: 0,
                                    target = habitWithLog.habit.targetValue,
                                    unit = habitWithLog.habit.unit,
                                    isCompleted = habitWithLog.isCompleted ?: false,
                                    onIncrement = { viewModel.incrementProgress(habitWithLog.habit.id) },
                                    onToggleComplete = {
                                        val current = habitWithLog.isCompleted ?: false
                                        viewModel.toggleHabitCompletion(habitWithLog.habit.id, !current)
                                    },
                                    onEdit = { onEditHabit(habitWithLog.habit.id) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun HomeHeader(
    date: LocalDate,
    completionPct: Int,
    doneCount: Int,
    totalCount: Int,
    quote: String
) {
    val progressAnim by animateFloatAsState(
        targetValue = completionPct / 100f,
        animationSpec = tween(800),
        label = "headerProgress"
    )
    val headerGradient = Brush.linearGradient(
        listOf(PrimaryIndigo.copy(alpha = 0.15f), SecondaryCyan.copy(alpha = 0.08f), MaterialTheme.colorScheme.background)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerGradient)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Date + greeting
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    date.format(dateFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Today's Habits",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            // Completion circle
            CompletionRing(pct = progressAnim, done = doneCount, total = totalCount)
        }

        // Progress bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinearProgressIndicator(
                progress = { progressAnim },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = when {
                    completionPct >= 80 -> Color(0xFF10B981)
                    completionPct >= 40 -> PrimaryIndigo
                    else -> AccentRose
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "$doneCount of $totalCount done",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "$completionPct%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryIndigo
                )
            }
        }

        // Quote
        Text(
            "\u201c$quote\u201d",
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        )
    }
}

@Composable
private fun CompletionRing(pct: Float, done: Int, total: Int) {
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            val radius = (size.minDimension - stroke) / 2f
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            // Track
            drawCircle(
                color = PrimaryIndigo.copy(alpha = 0.15f),
                radius = radius,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
            // Progress arc
            drawArc(
                brush = Brush.sweepGradient(listOf(PrimaryIndigo, SecondaryCyan, PrimaryIndigo)),
                startAngle = -90f,
                sweepAngle = 360f * pct,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = StrokeCap.Round
                )
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$done",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryIndigo
            )
            Text(
                "/$total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DateStrip(selectedDate: LocalDate, onSelect: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val days = (-3..3).map { selectedDate.plusDays(it.toLong()) }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(days) { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val bgColor = when {
                isSelected -> PrimaryIndigo
                isToday -> PrimaryIndigo.copy(alpha = 0.15f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .clickable { onSelect(date) }
                    .padding(vertical = 10.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    date.dayOfWeek.name.take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.White.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (isToday && !isSelected) {
                    Box(modifier = Modifier.size(4.dp).background(PrimaryIndigo, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun QuickAddBar(
    value: String,
    onValueChange: (String) -> Unit,
    onAdd: () -> Unit,
    onFullAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text("Quick-add a habit…", style = MaterialTheme.typography.bodyMedium) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryIndigo,
                cursorColor = PrimaryIndigo
            ),
            trailingIcon = if (value.isNotBlank()) {
                {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Filled.Check, contentDescription = "Add", tint = PrimaryIndigo)
                    }
                }
            } else null
        )
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(PrimaryIndigo, AccentRose)))
                .clickable(onClick = onFullAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Habit", tint = Color.White)
        }
    }
}

@Composable
private fun SectionHeader(section: String) {
    val (emoji, label) = when (section) {
        "MORNING"   -> "☀️" to "Morning"
        "AFTERNOON" -> "🌤" to "Afternoon"
        "EVENING"   -> "🌙" to "Evening"
        else        -> "⭐" to "Anytime"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(emoji, fontSize = 16.sp)
        Text(
            label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitCard(
    title: String,
    category: String,
    categoryColor: Long,
    progress: Int,
    target: Int,
    unit: String,
    isCompleted: Boolean,
    onIncrement: () -> Unit,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit
) {
    // Guard against legacy habits whose color was saved as Color.value (internal ULong) instead of
    // toArgb(). Those values have 0 in the low 32 bits, producing transparent black when read back
    // via Color(Int). Fall back to the default indigo so text is always visible.
    val colorArgb = categoryColor.toInt()
    val accent = if (colorArgb == 0) Color(0xFF6366F1.toInt()) else Color(colorArgb)
    val safeTarget = if (target > 0) target else 1
    val progressRatio by animateFloatAsState(
        targetValue = if (isCompleted && target == 0) 1f
                      else (progress.toFloat() / safeTarget).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 200f),
        label = "progress"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.7f else 1f,
        animationSpec = tween(250),
        label = "alpha"
    )
    val completedColor = Color(0xFF10B981)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isCompleted) 0.dp else 2.dp,
        tonalElevation = 1.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left accent bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(
                        if (isCompleted) completedColor else accent,
                        RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Title row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            category,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.copy(alpha = 0.8f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onToggleComplete, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Outlined.CheckCircle
                                              else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isCompleted) "Mark incomplete" else "Mark complete",
                                tint = if (isCompleted) completedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Progress bar
                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = if (isCompleted) completedColor else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                // Progress label + increment button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            target > 0 -> "$progress / $target ${unit.ifBlank { "" }}"
                            isCompleted -> "Completed"
                            else -> "Tap to complete"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (target > 0 && !isCompleted) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.15f))
                                .border(1.dp, accent.copy(alpha = 0.4f), CircleShape)
                                .clickable(onClick = onIncrement),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "Increment",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (isCompleted) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = completedColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🌱", fontSize = 48.sp, textAlign = TextAlign.Center)
        Text(
            "No habits yet",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center
        )
        Text(
            "Add your first habit using the bar above\nor tap + to create a detailed one.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
