package com.example.habittracker.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habittracker.ui.screens.onboarding.OnboardingUiState
import com.example.habittracker.ui.screens.onboarding.OnboardingViewModel
import com.example.habittracker.ui.theme.AccentRose
import com.example.habittracker.ui.theme.PrimaryIndigo
import com.example.habittracker.ui.theme.SecondaryCyan

private val TOTAL_STEPS = 5

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = viewModel(),
    onComplete: (OnboardingUiState) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var step by rememberSaveable { mutableStateOf(0) }
    val progressAnim by animateFloatAsState(
        targetValue = (step + 1f) / TOTAL_STEPS,
        animationSpec = tween(400),
        label = "progress"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top progress bar ──────────────────────────────────────────
            LinearProgressIndicator(
                progress = { progressAnim },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = PrimaryIndigo,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // ── Step indicators ──────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(TOTAL_STEPS) { i ->
                    val active = i == step
                    val done = i < step
                    val color = when {
                        done -> PrimaryIndigo
                        active -> PrimaryIndigo
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .weight(1f)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            // ── Step content (animated) ───────────────────────────────────
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    slideInHorizontally(tween(300)) { dir * it } + fadeIn(tween(300)) togetherWith
                    slideOutHorizontally(tween(300)) { -dir * it } + fadeOut(tween(300))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "stepContent"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Spacer(Modifier.height(8.dp))
                    when (currentStep) {
                        0 -> StepWelcome(state, viewModel)
                        1 -> StepPhysical(state, viewModel)
                        2 -> StepLocation(state, viewModel)
                        3 -> StepLifestyle(state, viewModel)
                        4 -> StepHealth(state, viewModel)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            // ── Navigation buttons ─────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step-- },
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                CircleShape
                            )
                    ) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }

                val isLast = step == TOTAL_STEPS - 1
                Button(
                    onClick = {
                        if (isLast) onComplete(state)
                        else step++
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryIndigo,
                        contentColor = Color.White
                    )
                ) {
                    if (isLast) {
                        Icon(Icons.Outlined.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Build My Plan", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    } else {
                        Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeader(icon: ImageVector, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(
                    Brush.linearGradient(listOf(PrimaryIndigo, SecondaryCyan)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StepWelcome(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    StepHeader(
        icon = Icons.Outlined.Person,
        title = "Welcome! What's your name?",
        subtitle = "Let's personalize your wellness journey."
    )
    OnboardingTextField(
        value = state.name,
        onValueChange = viewModel::setName,
        label = "Your name",
        placeholder = "e.g. Alex"
    )
    InfoCard("Your name helps us greet you and personalize habit titles.")
}

@Composable
private fun StepPhysical(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    StepHeader(
        icon = Icons.Outlined.MonitorWeight,
        title = "Your body metrics",
        subtitle = "We use these details to calculate BMI and suggest age-appropriate habits."
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OnboardingTextField(
            modifier = Modifier.weight(1f),
            value = state.age,
            onValueChange = viewModel::setAge,
            label = "Age",
            placeholder = "years",
            keyboardType = KeyboardType.Number
        )
        OnboardingTextField(
            modifier = Modifier.weight(1f),
            value = state.height,
            onValueChange = viewModel::setHeight,
            label = "Height",
            placeholder = "cm",
            keyboardType = KeyboardType.Number
        )
        OnboardingTextField(
            modifier = Modifier.weight(1f),
            value = state.weight,
            onValueChange = viewModel::setWeight,
            label = "Weight",
            placeholder = "kg",
            keyboardType = KeyboardType.Number
        )
    }
    Text(
        "Gender",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("Male", "Female", "Other").forEach { g ->
            ToggleButton(
                label = g,
                active = state.gender == g,
                onClick = { viewModel.setGender(g) },
                modifier = Modifier.weight(1f)
            )
        }
    }
    val bmiText = viewModel.bmiString()
    AnimatedVisibility(visible = bmiText.isNotBlank(), enter = fadeIn() + expandVertically()) {
        BmiChip(bmiText)
    }
}

@Composable
private fun BmiChip(text: String) {
    val (bmiVal, cat) = text.split("•").map { it.trim() }.let {
        Pair(it.getOrElse(0) { "" }, it.getOrElse(1) { "" })
    }
    val color = when {
        cat.contains("Under") -> Color(0xFF0EA5E9)
        cat.contains("Normal") -> Color(0xFF10B981)
        cat.contains("Over") -> Color(0xFFF59E0B)
        cat.contains("Obese") -> AccentRose
        else -> PrimaryIndigo
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Your BMI", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(bmiVal, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Text(cat, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun StepLocation(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    StepHeader(
        icon = Icons.Outlined.LocationOn,
        title = "Where do you live?",
        subtitle = "Climate affects hydration needs, UV exposure and exercise habits."
    )
    OnboardingTextField(
        value = state.location,
        onValueChange = viewModel::setLocation,
        label = "City or region",
        placeholder = "e.g. Dubai, Mumbai, Toronto, London"
    )
    val hints = listOf("Hot / Tropical", "Cold / Nordic", "Humid / Coastal", "Temperate")
    FlowRowHints(hints, state.location) { viewModel.setLocation(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowHints(items: List<String>, current: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { hint ->
            FilterChip(
                selected = current.equals(hint, ignoreCase = true),
                onClick = { onSelect(hint) },
                label = { Text(hint) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryIndigo.copy(alpha = 0.18f),
                    selectedLabelColor = PrimaryIndigo
                )
            )
        }
    }
}

@Composable
private fun StepLifestyle(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    StepHeader(
        icon = Icons.Outlined.FavoriteBorder,
        title = "Lifestyle habits",
        subtitle = "Honest answers help us suggest better replacement habits."
    )
    ToggleQuestion(
        question = "Do you occasionally drink alcohol?",
        selected = state.drinksAlcohol,
        onSelect = viewModel::setDrinksAlcohol
    )
    ToggleQuestion(
        question = "Do you currently smoke?",
        selected = state.smokes,
        onSelect = viewModel::setSmokes
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StepHealth(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    StepHeader(
        icon = Icons.Outlined.FavoriteBorder,
        title = "Health conditions",
        subtitle = "We'll tailor habits specifically around your health needs."
    )

    val commonConditions = listOf("Diabetes", "Hypertension", "Asthma", "Heart Disease", "None")
    val selected = remember { mutableStateListOf<String>() }
    var otherText by rememberSaveable { mutableStateOf("") }
    var showTimePicker by remember { mutableStateOf(false) }
    val timeState = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = true)

    LaunchedEffect(state.chronicDiseases) {
        selected.clear()
        if (state.chronicDiseases.isNotBlank()) {
            selected.addAll(state.chronicDiseases.split(",").map { it.trim() }.filter { it.isNotEmpty() })
        }
    }

    fun push() {
        val combined = (selected + if (otherText.isNotBlank()) listOf(otherText) else emptyList())
            .joinToString(",")
        viewModel.setChronicDiseases(combined)
    }

    Text("Select all that apply:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        commonConditions.forEach { label ->
            val isSelected = selected.contains(label)
            FilterChip(
                selected = isSelected,
                onClick = {
                    if (label == "None") {
                        selected.clear()
                        selected.add("None")
                    } else {
                        selected.remove("None")
                        if (isSelected) selected.remove(label) else selected.add(label)
                    }
                    push()
                },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryIndigo.copy(alpha = 0.18f),
                    selectedLabelColor = PrimaryIndigo
                )
            )
        }
    }

    OnboardingTextField(
        value = otherText,
        onValueChange = { otherText = it; push() },
        label = "Other condition (optional)",
        placeholder = "Type here"
    )

    val needsMed = state.chronicDiseases.isNotBlank() && !state.chronicDiseases.lowercase().contains("none")
    AnimatedVisibility(visible = needsMed, enter = fadeIn() + expandVertically()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("When do you take your medication?", style = MaterialTheme.typography.titleSmall)
            AssistChip(
                onClick = { showTimePicker = true },
                label = {
                    Text(
                        if (state.medicationTime.isBlank()) "Set reminder time" else state.medicationTime,
                        fontWeight = if (state.medicationTime.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            )
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = "%02d:%02d".format(timeState.hour, timeState.minute)
                    viewModel.setMedicationTime(formatted)
                    showTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = timeState) }
        )
    }
}

@Composable
private fun ToggleQuestion(
    question: String,
    selected: Boolean?,
    onSelect: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(question, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ToggleButton(label = "Yes", active = selected == true, onClick = { onSelect(true) }, modifier = Modifier.weight(1f))
            ToggleButton(label = "No", active = selected == false, onClick = { onSelect(false) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ToggleButton(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val borderColor = if (active) PrimaryIndigo else MaterialTheme.colorScheme.outline
    val bgColor = if (active) PrimaryIndigo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) PrimaryIndigo else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun OnboardingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryIndigo,
            cursorColor = PrimaryIndigo
        )
    )
}

@Composable
private fun InfoCard(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start
        )
    }
}
