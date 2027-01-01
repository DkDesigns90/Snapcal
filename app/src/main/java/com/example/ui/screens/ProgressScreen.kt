package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.shortDayLabel
import com.example.ui.components.HandPortionGuideCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircle
import com.example.ui.theme.LocalSemanticPalette
import com.example.viewmodel.DayBarData
import com.example.viewmodel.SnapCalSnapshot
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    snapshot: SnapCalSnapshot,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val avgKcal = remember(snapshot.last7Days) {
        val weekTotalKcal = snapshot.last7Days.sumOf { it.calories }
        val activeDays = snapshot.last7Days.count { it.calories > 0 }.coerceAtLeast(1)
        (weekTotalKcal / activeDays).toInt()
    }
    val weekReport = remember(snapshot, avgKcal) {
        "SnapCal Weekly Report\n" +
            "Average: $avgKcal cal/day\n" +
            "Streak: ${snapshot.streakDays} days\n" +
            "Water avg: ${String.format("%.1f", snapshot.avgWater7d)} cups/day\n" +
            "Meals: ${snapshot.goodCount7d} Good, ${snapshot.okCount7d} Medium, ${snapshot.limitCount7d} Limit"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Week",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Simple visual check",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val sem = LocalSemanticPalette.current
                LiquidGlassCircle {
                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "My SnapCal Week")
                                putExtra(Intent.EXTRA_TEXT, weekReport)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share weekly report"))
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("share_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share weekly report",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                LiquidGlassCircle(tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.72f else 0.88f)) {
                    IconButton(
                        onClick = {
                            onSpeakText(
                                "This week you averaged $avgKcal calories per day. " +
                                    "You logged ${snapshot.goodCount7d} green healthy meals, " +
                                    "${snapshot.okCount7d} yellow meals, and ${snapshot.limitCount7d} red meals. " +
                                    "Your streak is ${snapshot.streakDays} days."
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Hear week summary",
                            tint = sem.accentInk
                        )
                    }
                }
            }
        }

        // Streak & Avg Water Stat Pair
        item {
            val sem = LocalSemanticPalette.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryMetricCard(
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = sem.accentInk,
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    bigValue = "${snapshot.streakDays}",
                    label = "Day Streak",
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    icon = Icons.Rounded.WaterDrop,
                    iconTint = sem.waterFg,
                    badgeBg = sem.waterBg,
                    bigValue = String.format("%.1f", snapshot.avgWater7d),
                    label = "Avg Cups",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-Day Interactive Bar Chart
        item {
            var selectedDayIndex by remember(snapshot.last7Days) {
                mutableIntStateOf((snapshot.last7Days.size - 1).coerceAtLeast(0))
            }
            val selectedDay = snapshot.last7Days.getOrNull(selectedDayIndex)

            LiquidGlassCard(
                shape = RoundedCornerShape(30.dp),
                strong = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "7 Days Calories",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() }
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                LocalSemanticPalette.current.accentInk.copy(alpha = 0.18f)
                            )
                        ) {
                            Text(
                                text = "Avg $avgKcal",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    selectedDay?.let { current ->
                        val diff = current.calories - snapshot.profile.dailyCalorieGoal
                        val statusText = when {
                            current.calories == 0L -> "No meals logged"
                            diff > 0L -> "+$diff over goal"
                            else -> "${-diff} left under goal"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = shortDayLabel(current.dateKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "•  $statusText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${current.calories} cal",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LocalSemanticPalette.current.accentInk
                                )
                            }
                        }
                    }

                    WeeklyCalorieBars(
                        days = snapshot.last7Days,
                        goal = snapshot.profile.dailyCalorieGoal,
                        selectedIndex = selectedDayIndex,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val sem = LocalSemanticPalette.current
                        snapshot.last7Days.forEachIndexed { idx, day ->
                            val isSelected = idx == selectedDayIndex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Button
                                        contentDescription = "${shortDayLabel(day.dateKey)}, ${day.calories} calories"
                                    }
                                    .clickable { selectedDayIndex = idx }
                                    .testTag("chart_day_$idx")
                            ) {
                                Text(
                                    text = shortDayLabel(day.dateKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    val sem = LocalSemanticPalette.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        LegendDot(color = sem.goodFg, label = "On Goal")
                        LegendDot(color = sem.okFg, label = "Close")
                        LegendDot(color = sem.limitFg, label = "Over")
                    }
                }
            }
        }

        // Traffic Light Meal Count
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Food Color Count",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    val sem = LocalSemanticPalette.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrafficCountTile(
                            emoji = "😊",
                            label = "Good",
                            count = snapshot.goodCount7d,
                            fg = sem.goodFg,
                            bg = sem.goodBg,
                            modifier = Modifier.weight(1f)
                        )
                        TrafficCountTile(
                            emoji = "😐",
                            label = "Medium",
                            count = snapshot.okCount7d,
                            fg = sem.okFg,
                            bg = sem.okBg,
                            modifier = Modifier.weight(1f)
                        )
                        TrafficCountTile(
                            emoji = "⚠️",
                            label = "Limit",
                            count = snapshot.limitCount7d,
                            fg = sem.limitFg,
                            bg = sem.limitBg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 7-Day Water Cups Trend Card
        item {
            val sem = LocalSemanticPalette.current
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = sem.waterFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "7 Days Water",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() }
                        )
                        Text(
                            text = "Goal ${snapshot.profile.dailyWaterGoal} cups",
                            style = MaterialTheme.typography.labelMedium,
                            color = sem.waterFg
                        )
                    }
                    WeeklyWaterBars(
                        days = snapshot.last7Days,
                        waterGoal = snapshot.profile.dailyWaterGoal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        snapshot.last7Days.forEach { day ->
                            Text(
                                text = shortDayLabel(day.dateKey),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Interactive Tap-to-Hear Hand Portion Cheat Sheet
        item {
            HandPortionGuideCard(
                onSpeakText = onSpeakText
            )
        }

        // Weight Goal Card (if set)
        val curW = snapshot.profile.currentWeightKg
        val tgtW = snapshot.profile.targetWeightKg
        if (curW != null || tgtW != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(text = "⚖️", fontSize = 30.sp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Body Weight",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${curW?.roundToInt() ?: "--"} kg  →  ${tgtW?.roundToInt() ?: "--"} kg",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun WeeklyCalorieBars(
    days: List<DayBarData>,
    goal: Long,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    val safeGoal = goal.coerceAtLeast(1L).toFloat()
    val maxVal = maxOf(safeGoal * 1.25f, (days.maxOfOrNull { it.calories } ?: 0L).toFloat())
    val lineColor = MaterialTheme.colorScheme.outline
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val accentHighlight = MaterialTheme.colorScheme.primary

    val sem = LocalSemanticPalette.current
    val chartDescription = remember(days, goal) { rememberChartDescription(days, goal) }

    Canvas(
        modifier = modifier
            .testTag("weekly_calorie_chart")
            .semantics { contentDescription = chartDescription }
    ) {
        if (days.isEmpty()) return@Canvas
        val count = days.size
        val slotWidth = size.width / count
        val barWidth = slotWidth * 0.56f
        val topPad = 12.dp.toPx()
        val usableHeight = size.height - topPad
        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

        days.forEachIndexed { index, item ->
            val left = index * slotWidth + (slotWidth - barWidth) / 2f
            val isSelected = index == selectedIndex

            drawRoundRect(
                color = emptyBarColor.copy(alpha = if (isSelected) 0.85f else 0.45f),
                topLeft = Offset(left, topPad),
                size = Size(barWidth, usableHeight),
                cornerRadius = corner
            )
            if (item.calories > 0L) {
                val ratio = (item.calories.toFloat() / maxVal).coerceIn(0.05f, 1f)
                val barHeight = usableHeight * ratio
                val barColor = if (isSelected) {
                    accentHighlight
                } else when {
                    item.calories > goal -> sem.limitFg
                    item.calories >= (goal * 0.85f) -> sem.okFg
                    else -> sem.goodFg
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner
                )
            }
        }

        val goalY = size.height - (safeGoal / maxVal) * usableHeight
        drawLine(
            color = lineColor.copy(alpha = 0.9f),
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        )
    }
}

@Composable
private fun SummaryMetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    badgeBg: Color,
    bigValue: String,
    label: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(14.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = bigValue,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun rememberChartDescription(days: List<DayBarData>, goal: Long): String {
    if (days.isEmpty()) return "7 day calorie chart with no data yet."
    val summary = days.joinToString(", ") { "${shortDayLabel(it.dateKey)} ${it.calories} calories" }
    return "7 day calorie chart. Daily goal $goal calories. $summary."
}

@Composable
private fun TrafficCountTile(
    emoji: String,
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Text(text = emoji, fontSize = 24.sp)
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineMedium,
                color = fg,
                fontWeight = FontWeight.ExtraBold
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
private fun WeeklyWaterBars(
    days: List<DayBarData>,
    waterGoal: Long,
    modifier: Modifier = Modifier
) {
    val safeGoal = waterGoal.coerceAtLeast(1L).toFloat()
    val maxVal = maxOf(safeGoal * 1.15f, (days.maxOfOrNull { it.waterGlasses } ?: 0L).toFloat())
    val sem = LocalSemanticPalette.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val summary = remember(days, waterGoal) {
        val parts = days.joinToString(", ") { "${shortDayLabel(it.dateKey)} ${it.waterGlasses} cups" }
        "7 day water chart. Goal $waterGoal cups. $parts."
    }

    Canvas(
        modifier = modifier
            .testTag("water_weekly_chart")
            .semantics { contentDescription = summary }
    ) {
        if (days.isEmpty()) return@Canvas
        val count = days.size
        val slotW = size.width / count
        val barW = slotW * 0.48f
        val topPad = 8.dp.toPx()
        val usableH = size.height - topPad
        val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

        days.forEachIndexed { idx, day ->
            val left = idx * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = trackColor.copy(alpha = 0.55f),
                topLeft = Offset(left, topPad),
                size = Size(barW, usableH),
                cornerRadius = corner
            )
            if (day.waterGlasses > 0L) {
                val frac = (day.waterGlasses.toFloat() / maxVal).coerceIn(0.08f, 1f)
                val barH = usableH * frac
                val reached = day.waterGlasses >= waterGoal
                drawRoundRect(
                    color = if (reached) sem.waterFg else sem.waterFg.copy(alpha = 0.72f),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = corner
                )
            }
        }

        val goalY = size.height - (safeGoal / maxVal) * usableH
        drawLine(
            color = sem.waterFg.copy(alpha = 0.65f),
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
