package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HealthCalculator
import com.example.data.HealthRating
import com.example.data.MealEntry
import com.example.data.MealType
import com.example.data.friendlyDateLabel
import com.example.data.todayDateKey
import com.example.ui.components.AiCoachHomeCard
import com.example.ui.components.CalorieProgressRing
import com.example.ui.components.EditMealDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircle
import com.example.ui.components.LiquidWaterDropOrb
import com.example.ui.components.MacroBarPill
import com.example.ui.components.MealThumbnailBox
import com.example.ui.components.SnapCalDrawableImage
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.TrafficLightLegendStrip
import com.example.ui.components.healthColorPair
import com.example.ui.theme.LocalSemanticPalette
import com.example.viewmodel.AiCoachUiState
import com.example.viewmodel.SnapCalSnapshot

@Composable
fun HomeScreen(
    snapshot: SnapCalSnapshot,
    coachState: AiCoachUiState = AiCoachUiState.Idle,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenScan: () -> Unit,
    onAskAiCoach: () -> Unit = {},
    onOpenHealthProfile: () -> Unit = {},
    onSpeakText: (String) -> Unit,
    onSpeakDailySummary: () -> Unit,
    onSetWater: (Long) -> Unit,
    onAdjustWalk: (Long) -> Unit,
    onUpdateMeal: (String, MealType, String, Long, String, Double) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    onRepeatMeal: (MealEntry) -> Unit = {}
) {
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }
    var selectedMealFilter by remember { mutableStateOf<MealType?>(null) }
    val isToday = snapshot.selectedDateKey == todayDateKey()
    val haptics = LocalHapticFeedback.current
    val filteredMeals = remember(snapshot.dayMeals, selectedMealFilter) {
        if (selectedMealFilter == null) snapshot.dayMeals
        else snapshot.dayMeals.filter { it.mealTypeEnum() == selectedMealFilter }
    }

    val userWeightKg = snapshot.profile.currentWeightKg ?: 70.0
    val walkBurnedKcal = remember(snapshot.dayLog.walkMinutes, userWeightKg) {
        HealthCalculator.estimateCaloriesBurnedForWalk(snapshot.dayLog.walkMinutes, userWeightKg)
    }
    val goodMealsCount = remember(snapshot.dayMeals) {
        snapshot.dayMeals.count { it.healthEnum() == HealthRating.GOOD }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DayHeaderRow(
                dateLabel = friendlyDateLabel(snapshot.selectedDateKey),
                streakDays = snapshot.streakDays,
                canGoNext = !isToday,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onSpeakDailySummary = onSpeakDailySummary
            )
        }

        item {
            DailyCalorieHeroCard(
                snapshot = snapshot,
                walkBurnedKcal = walkBurnedKcal,
                goodMealsCount = goodMealsCount,
                onOpenScan = onOpenScan,
                onAddWater = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSetWater((snapshot.dayLog.waterGlasses + 1L).coerceAtMost(30L))
                },
                onAddWalk = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAdjustWalk(10L)
                },
                onAskAi = onAskAiCoach
            )
        }

        item {
            TrafficLightLegendStrip(
                onSpeakText = onSpeakText
            )
        }

        item {
            AiCoachHomeCard(
                profile = snapshot.profile,
                coachState = coachState,
                onAskAi = onAskAiCoach,
                onOpenHealthProfile = onOpenHealthProfile,
                onSpeakText = onSpeakText
            )
        }

        item {
            WaterTrackerCard(
                glasses = snapshot.dayLog.waterGlasses,
                goal = snapshot.profile.dailyWaterGoal,
                onSetWater = onSetWater
            )
        }

        item {
            WalkMinutesCard(
                minutes = snapshot.dayLog.walkMinutes,
                burnedCalories = walkBurnedKcal,
                onAdjust = onAdjustWalk
            )
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = "Meals (${snapshot.dayMeals.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                if (snapshot.dayMeals.isNotEmpty()) {
                    Text(
                        text = "${filteredMeals.sumOf { it.calories }} cal shown",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalSemanticPalette.current.accentInk
                    )
                }
            }
        }

        if (snapshot.dayMeals.isNotEmpty()) {
            item {
                MealFilterRow(
                    meals = snapshot.dayMeals,
                    selected = selectedMealFilter,
                    onSelect = { selectedMealFilter = it }
                )
            }
        }

        if (snapshot.dayMeals.isEmpty()) {
            item { EmptyMealsCard() }
        } else if (filteredMeals.isEmpty()) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No meals in this time yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        } else {
            itemsIndexed(filteredMeals, key = { _, meal -> meal.id }) { _, meal ->
                MealLogCard(
                    meal = meal,
                    onSpeak = {
                        onSpeakText("${meal.name}. ${meal.calories} calories. ${meal.healthEnum().spokenLabel}.")
                    },
                    onRepeat = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRepeatMeal(meal)
                    },
                    onEdit = { editingMeal = meal }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingMeal?.let { meal ->
        EditMealDialog(
            meal = meal,
            onDismiss = { editingMeal = null },
            onSave = { type, name, kcal, label, mult ->
                onUpdateMeal(meal.id, type, name, kcal, label, mult)
                editingMeal = null
            },
            onDelete = {
                onDeleteMeal(meal)
                editingMeal = null
            }
        )
    }
}

@Composable
private fun DayHeaderRow(
    dateLabel: String,
    streakDays: Int,
    canGoNext: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSpeakDailySummary: () -> Unit
) {
    val sem = LocalSemanticPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        LiquidGlassCircle {
            IconButton(
                onClick = onPrevDay,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_day_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            if (streakDays > 0) {
                Text(
                    text = "🔥 $streakDays day streak",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        LiquidGlassCircle {
            IconButton(
                onClick = onNextDay,
                enabled = canGoNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_day_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        LiquidGlassCircle {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("header_theme_toggle")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        LiquidGlassCircle(tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.78f else 0.92f)) {
            IconButton(
                onClick = onSpeakDailySummary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("speak_summary_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = "Hear summary",
                    tint = sem.accentInk
                )
            }
        }
    }
}

@Composable
private fun DailyCalorieHeroCard(
    snapshot: SnapCalSnapshot,
    walkBurnedKcal: Long,
    goodMealsCount: Int,
    onOpenScan: () -> Unit,
    onAddWater: () -> Unit,
    onAddWalk: () -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val simple = snapshot.profile.simpleModeEnabled
    val sem = LocalSemanticPalette.current
    val netCalories = (snapshot.eatenCalories - walkBurnedKcal).coerceAtLeast(0L)
    LiquidGlassCard(
        shape = RoundedCornerShape(32.dp),
        strong = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            CalorieProgressRing(
                eaten = snapshot.eatenCalories,
                goal = snapshot.profile.dailyCalorieGoal,
                ringSize = 204.dp,
                simpleMode = simple
            )
            if (walkBurnedKcal > 0L || goodMealsCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (walkBurnedKcal > 0L) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = sem.okBg,
                            border = BorderStroke(1.dp, sem.okFg.copy(alpha = 0.35f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = sem.okFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "-$walkBurnedKcal walk • Net $netCalories",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = sem.okFg
                                )
                            }
                        }
                    }
                    if (goodMealsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = sem.goodBg,
                            border = BorderStroke(1.dp, sem.goodFg.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "🟢 $goodMealsCount good today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = sem.goodFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroBarPill(
                    emoji = "💪",
                    label = if (simple) "Strong" else "Protein",
                    currentG = snapshot.proteinG,
                    goalG = snapshot.profile.dailyProteinGoal,
                    color = sem.protein,
                    modifier = Modifier.weight(1f)
                )
                MacroBarPill(
                    emoji = "⚡",
                    label = if (simple) "Energy" else "Carbs",
                    currentG = snapshot.carbsG,
                    goalG = snapshot.profile.dailyCarbsGoal,
                    color = sem.carbs,
                    modifier = Modifier.weight(1f)
                )
                MacroBarPill(
                    emoji = "💧",
                    label = if (simple) "Oil" else "Fat",
                    currentG = snapshot.fatG,
                    goalG = snapshot.profile.dailyFatGoal,
                    color = sem.fat,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Smart plain-language daily guidance strip
            val remaining = snapshot.remainingCalories
            val smartTip = when {
                snapshot.dayMeals.isEmpty() -> "Ready for your first meal today"
                remaining < 0 -> "Try a ${((-remaining) / 5L).coerceIn(10L, 45L)} min walk to balance today"
                remaining <= 200 -> "Almost at your goal — keep next snack light"
                snapshot.proteinG >= snapshot.profile.dailyProteinGoal * 0.8 -> "Strong protein today! Keep it up"
                else -> "About ${(remaining / 2L).coerceAtLeast(150L)} cal budget for next meals"
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.55f else 0.78f),
                border = BorderStroke(1.dp, sem.accentInk.copy(alpha = 0.22f))
            ) {
                Text(
                    text = smartTip,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = sem.accentInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            // Clean 10% single-accent Scan CTA
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .border(
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        RoundedCornerShape(22.dp)
                    )
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = "Scan Food"
                    }
                    .clickable(onClick = onOpenScan)
                    .testTag("home_scan_food_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Scan Food",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            // One-tap everyday quick actions without scrolling
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickHomeActionPill(
                    icon = Icons.Rounded.WaterDrop,
                    label = "+1 Water",
                    fg = sem.waterInk,
                    bg = sem.waterBg,
                    contentDesc = "Quick add 1 cup of water",
                    tag = "quick_action_water",
                    onClick = onAddWater,
                    modifier = Modifier.weight(1f)
                )
                QuickHomeActionPill(
                    icon = Icons.Rounded.DirectionsWalk,
                    label = "+10m Walk",
                    fg = sem.goodFg,
                    bg = sem.goodBg,
                    contentDesc = "Quick add 10 minutes of walking",
                    tag = "quick_action_walk",
                    onClick = onAddWalk,
                    modifier = Modifier.weight(1f)
                )
                QuickHomeActionPill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "AI Idea",
                    fg = sem.accentInk,
                    bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.72f else 0.9f),
                    contentDesc = "Get a simple meal idea for your health",
                    tag = "quick_action_ai",
                    onClick = onAskAi,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickHomeActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    fg: Color,
    bg: Color,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = contentDesc
            }
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WaterTrackerCard(
    glasses: Long,
    goal: Long,
    onSetWater: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    val haptics = LocalHapticFeedback.current
    val safeGoal = goal.coerceAtLeast(1L)
    val progress = (glasses.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

    LiquidGlassCard(
        shape = RoundedCornerShape(30.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidWaterDropOrb(
                    progress = progress,
                    orbSize = 86.dp
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Water",
                        style = MaterialTheme.typography.labelLarge,
                        color = sem.waterFg
                    )
                    Text(
                        text = "$glasses / $goal Cups",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (glasses >= safeGoal) "Goal reached!" else "Tap a cup to fill",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = sem.waterBg,
                    border = BorderStroke(1.dp, sem.waterFg.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Add 1 cup of water"
                        }
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSetWater((glasses + 1L).coerceAtMost(30L))
                        }
                        .testTag("water_quick_add_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = sem.waterInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "1 Cup",
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.waterInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val goalCups = goal.toInt().coerceIn(4, 12)
                for (cup in 1..goalCups) {
                    val filled = cup <= glasses
                    val cupColor = if (filled) {
                        sem.waterFg
                    } else {
                        sem.waterBg.copy(alpha = if (sem.isDark) 0.55f else 0.78f)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cupColor,
                        border = BorderStroke(
                            1.dp,
                            if (filled) Color.White.copy(alpha = 0.5f) else sem.waterFg.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Water cup $cup of $goalCups"
                                stateDescription = if (filled) "Filled" else "Empty"
                            }
                            .clickable {
                                val next = if (filled && cup.toLong() == glasses) cup - 1L else cup.toLong()
                                onSetWater(next)
                            }
                            .testTag("water_cup_$cup")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (filled) "💧" else "$cup",
                                fontSize = if (filled) 20.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (filled) sem.onWaterSolid else sem.waterInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkMinutesCard(
    minutes: Long,
    burnedCalories: Long,
    onAdjust: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    val dailyWalkGoal = 30L
    val progress = (minutes.toFloat() / dailyWalkGoal.toFloat()).coerceIn(0f, 1f)
    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (minutes >= dailyWalkGoal) sem.goodBg else MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = if (minutes >= dailyWalkGoal) sem.goodFg else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Walk Time",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$minutes min",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (burnedCalories > 0L) {
                            "~$burnedCalories cal burned • Goal $dailyWalkGoal min"
                        } else {
                            "Goal: $dailyWalkGoal min walk daily"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (minutes >= dailyWalkGoal) sem.goodFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (minutes >= dailyWalkGoal) FontWeight.Bold else FontWeight.Normal
                    )
                }
                IconButton(
                    onClick = { onAdjust(-10L) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, sem.glassBorderBottom.copy(alpha = 0.5f), CircleShape)
                        .testTag("walk_minus_button")
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "Minus 10 minutes",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { onAdjust(10L) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("walk_plus_button")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Plus 10 minutes",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = if (minutes >= dailyWalkGoal) sem.goodFg else sem.accentInk,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun EmptyMealsCard(modifier: Modifier = Modifier) {
    LiquidGlassCard(
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            SnapCalDrawableImage(
                drawableRes = R.drawable.snapcal_empty_plate_1798695432793,
                contentDescription = "Empty plate ready for your meal",
                modifier = Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(26.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No food yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap Scan Food to take a photo of your food.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MealFilterRow(
    meals: List<MealEntry>,
    selected: MealType?,
    onSelect: (MealType?) -> Unit
) {
    val sem = LocalSemanticPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allSelected = selected == null
        Surface(
            shape = RoundedCornerShape(50),
            color = if (allSelected) MaterialTheme.colorScheme.primary else sem.glassSurface,
            border = BorderStroke(1.dp, if (allSelected) Color.Transparent else sem.glassBorderTop.copy(alpha = 0.6f)),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .semantics(mergeDescendants = true) {
                    this.selected = allSelected
                    role = Role.RadioButton
                    contentDescription = "All meals, ${meals.size}"
                }
                .clickable { onSelect(null) }
                .testTag("meal_filter_all")
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "All (${meals.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (allSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        MealType.entries.forEach { type ->
            val count = meals.count { it.mealTypeEnum() == type }
            val isSel = selected == type
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSel) MaterialTheme.colorScheme.primary else sem.glassSurface,
                border = BorderStroke(1.dp, if (isSel) Color.Transparent else sem.glassBorderTop.copy(alpha = 0.6f)),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .semantics(mergeDescendants = true) {
                        this.selected = isSel
                        role = Role.RadioButton
                        contentDescription = "${type.label}, $count meals"
                    }
                    .clickable { onSelect(type) }
                    .testTag("meal_filter_${type.name.lowercase()}")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(
                        text = if (count > 0) "${type.emoji} ${type.label} ($count)" else "${type.emoji} ${type.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MealLogCard(
    meal: MealEntry,
    onSpeak: () -> Unit,
    onRepeat: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rating = meal.healthEnum()
    val (_, bg) = healthColorPair(rating)
    val sem = LocalSemanticPalette.current
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("meal_card_${meal.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                MealThumbnailBox(
                    imageBase64 = meal.imageBase64,
                    emoji = meal.foodEmoji,
                    foodName = meal.name,
                    backgroundColor = bg,
                    boxSize = 56.dp,
                    cornerRadius = 16.dp,
                    emojiSize = 26.sp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrafficLightBadge(rating = rating)
                        Text(
                            text = "${meal.mealTypeEnum().emoji} ${meal.portionLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${meal.calories}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = sem.accentInk
                    )
                    Text(
                        text = "cal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRepeat,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("repeat_meal_${meal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = "Log ${meal.name} again",
                        tint = sem.goodFg,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Hear ${meal.name}",
                        tint = sem.accentInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${meal.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
