package com.example.habittracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.feature.stats.BarPoint
import com.example.habittracker.feature.stats.PieSlice
import com.example.habittracker.feature.stats.PredictiveInsightsEngine
import com.example.habittracker.feature.stats.StatsViewModel
import com.example.habittracker.feature.stats.Timeframe
import com.example.habittracker.ui.theme.AccentRose
import com.example.habittracker.ui.theme.PrimaryIndigo
import com.example.habittracker.ui.theme.SecondaryCyan
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.component.lineComponent
import com.patrykandpatrick.vico.compose.component.textComponent
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StatisticsScreen(viewModel: StatsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val insightEngine = remember { PredictiveInsightsEngine(DatabaseProvider.get(context).habitDao()) }
    var insight by remember { mutableStateOf<String?>(null) }
    val bestCompletion by remember(state.bar) {
        derivedStateOf { state.bar.maxOfOrNull { it.percent } ?: 0f }
    }
    val avgCompletion by remember(state.bar) {
        derivedStateOf {
            if (state.bar.isNotEmpty()) state.bar.map { it.percent }.average().toInt() else 0
        }
    }

    LaunchedEffect(Unit) {
        insight = insightEngine.dangerDay()
            ?.let { "You often struggle on $it — try scheduling lighter habits then." }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Page title ────────────────────────────────────────────────
            Text(
                "Statistics & Insights",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp)
            )

            // ── Metric cards ──────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    icon = Icons.Outlined.EmojiEvents,
                    label = "Best Day",
                    value = "$bestCompletion%",
                    gradient = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Outlined.AutoGraph,
                    label = "Avg Completion",
                    value = "$avgCompletion%",
                    gradient = Brush.linearGradient(listOf(PrimaryIndigo, AccentRose)),
                    modifier = Modifier.weight(1f)
                )
            }

            // ── Insight card ──────────────────────────────────────────────
            AnimatedVisibility(visible = insight != null, enter = scaleIn(spring(stiffness = Spring.StiffnessLow))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PrimaryIndigo.copy(alpha = 0.15f), AccentRose.copy(alpha = 0.15f))
                            )
                        )
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(PrimaryIndigo.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = PrimaryIndigo,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        insight ?: "",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    )
                }
            }

            // ── Timeframe chips ───────────────────────────────────────────
            TimeframeChips(selected = state.timeframe, onSelect = { viewModel.load(it) })

            // ── Charts ────────────────────────────────────────────────────
            if (state.loading) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    LinearProgressIndicator(
                        color = PrimaryIndigo,
                        strokeCap = StrokeCap.Round
                    )
                }
            } else {
                BarChartCard(state.bar)
                PieChartCard(state.pie)
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun TimeframeChips(selected: Timeframe, onSelect: (Timeframe) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Timeframe.entries.forEach { tf ->
                val isSelected = tf == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) PrimaryIndigo else Color.Transparent)
                        .clickable { onSelect(tf) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tf.name.lowercase().replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    gradient: Brush,
    modifier: Modifier = Modifier
) {
    val animatedValueTarget = value.dropLast(1).toFloatOrNull() ?: 0f
    val animatedValue by animateFloatAsState(
        targetValue = animatedValueTarget,
        animationSpec = tween(1200),
        label = "statAnimation"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
            .drawBehind {
                drawCircle(
                    color = Color.White.copy(alpha = 0.1f),
                    radius = size.width * 0.4f,
                    center = Offset(size.width * 0.9f, size.height * 0.1f)
                )
            }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Text(
                "${animatedValue.toInt()}%",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun BarChartCard(points: List<BarPoint>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(32.dp).background(PrimaryIndigo.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = PrimaryIndigo, modifier = Modifier.size(18.dp))
                }
                Text(
                    "Completion %",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(24.dp))

            if (points.isEmpty()) {
                EmptyChartState("No data available for this period")
                return@Column
            }

            val modelProducer = remember { ChartEntryModelProducer() }
            LaunchedEffect(points) {
                modelProducer.setEntries(
                    points.mapIndexed { i, p -> FloatEntry(i.toFloat(), p.percent.toFloat()) }
                )
            }

            var tooltip by remember { mutableStateOf<Pair<String, Offset>?>(null) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isEmpty()) return@detectTapGestures
                            val barSpace = size.width.toFloat() / (points.size * 1.6f)
                            var found = false
                            points.forEachIndexed { idx, point ->
                                val x = barSpace * (1 + idx * 1.6f)
                                val barH = size.height * 0.75f * (point.percent / 100f).coerceIn(0f, 1f)
                                val top = size.height - barH
                                if (offset.x in x..(x + barSpace)) {
                                    tooltip = "%.0f%%".format(point.percent) to offset
                                    found = true
                                }
                            }
                            if (!found) tooltip = null
                        }
                    }
            ) {
                Chart(
                    chart = columnChart(
                        columns = listOf(lineComponent(color = PrimaryIndigo, thickness = 18.dp, shape = com.patrykandpatrick.vico.core.component.shape.Shapes.roundedCornerShape(allPercent = 50)))
                    ),
                    modifier = Modifier.fillMaxSize(),
                    chartModelProducer = modelProducer,
                    startAxis = rememberStartAxis(
                        label = textComponent(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        guideline = lineComponent(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                            thickness = 1.dp,
                            shape = com.patrykandpatrick.vico.core.component.shape.Shapes.pillShape
                        )
                    ),
                    bottomAxis = rememberBottomAxis(
                        valueFormatter = { value, _ -> points.getOrNull(value.toInt())?.label ?: "" },
                        label = textComponent(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        guideline = null
                    )
                )
                
                tooltip?.let { (text, offsetPx) ->
                    val density = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .offset(
                                x = with(density) { offsetPx.x.toDp() } - 24.dp,
                                y = with(density) { offsetPx.y.toDp() } - 44.dp
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.onSurface)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.surface)
                    }
                }
            }
        }
    }
}

@Composable
private fun PieChartCard(slices: List<PieSlice>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(32.dp).background(SecondaryCyan.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                }
                Text(
                    "Completions By Category",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(24.dp))

            if (slices.isEmpty()) {
                EmptyChartState("No completions in this period yet")
                return@Column
            }

            val total = slices.sumOf { it.count }.coerceAtLeast(1)
            val measurer = rememberTextMeasurer()
            var selectedIndex by remember { mutableStateOf(-1) }
            val animatedSweep by animateFloatAsState(1f, animationSpec = tween(1000, delayMillis = 100), label = "sweep")
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .pointerInput(slices) {
                        detectTapGestures { offset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            val angle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0 + 90.0) % 360.0
                            val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble())
                            val radius = min(size.width, size.height) / 2f * 0.9f
                            val innerRadius = radius * 0.5f
                            
                            if (distance in innerRadius..radius) {
                                var start = 0.0
                                slices.forEachIndexed { idx, slice ->
                                    val sweep = slice.count.toFloat() / total * 360f * animatedSweep
                                    if (angle >= start && angle <= start + sweep) {
                                        selectedIndex = if (selectedIndex == idx) -1 else idx
                                    }
                                    start += sweep
                                }
                            } else {
                                selectedIndex = -1
                            }
                        }
                    }
            ) {
                val diameter = min(size.width, size.height)
                val baseRadius = diameter / 2f * 0.85f
                val strokeWidth = diameter * 0.18f
                val center = Offset(size.width / 2f, size.height / 2f)
                var startAngle = -90f
                val gap = if (slices.size > 1) 2f else 0f
                
                slices.forEachIndexed { idx, slice ->
                    val sweep = slice.count.toFloat() / total * 360f * animatedSweep
                    val actualSweep = if (sweep > gap) sweep - gap else sweep
                    val isSelected = idx == selectedIndex
                    val currentStroke = if (isSelected) strokeWidth * 1.25f else strokeWidth
                    
                    drawArc(
                        color = Color(slice.color),
                        startAngle = startAngle,
                        sweepAngle = actualSweep,
                        useCenter = false,
                        topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                        size = Size(baseRadius * 2, baseRadius * 2),
                        style = Stroke(width = currentStroke, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
                
                // Draw inner text
                val textStyle = TextStyle(
                    color = onSurfaceColor,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                
                val centerText = if (selectedIndex != -1) {
                    val pct = slices[selectedIndex].count * 100f / total
                    "%.1f%%".format(pct)
                } else {
                    total.toString()
                }
                
                val labelText = if (selectedIndex != -1) {
                    slices[selectedIndex].category
                } else {
                    "Total"
                }

                val mainMeas = measurer.measure(AnnotatedString(centerText), style = textStyle)
                val subtitleMeas = measurer.measure(
                    AnnotatedString(labelText),
                    style = TextStyle(color = onSurfaceVariantColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
                
                drawText(mainMeas, topLeft = Offset(center.x - mainMeas.size.width / 2f, center.y - mainMeas.size.height / 2f - 10.dp.toPx()))
                drawText(subtitleMeas, topLeft = Offset(center.x - subtitleMeas.size.width / 2f, center.y + mainMeas.size.height / 2f - 20.dp.toPx()))
            }

            // Legend
            Spacer(Modifier.height(24.dp))
            slices.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    row.forEachIndexed { idx, slice ->
                        val indexInList = slices.indexOf(slice)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selectedIndex == indexInList) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                .clickable { selectedIndex = if (selectedIndex == indexInList) -1 else indexInList }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Color(slice.color), CircleShape)
                            )
                            Text(
                                slice.category,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${slice.count * 100 / total}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChartState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
