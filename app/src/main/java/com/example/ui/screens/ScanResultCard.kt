package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.COOKING_OIL_OPTIONS
import com.example.data.FitVerdict
import com.example.data.HealthCalculator
import com.example.data.MealType
import com.example.data.NutritionAccuracyEngine
import com.example.data.ScanConfidence
import com.example.data.ScannedFoodResult
import com.example.data.UserProfile
import com.example.ui.components.CalorieBurnPlanCard
import com.example.ui.components.DiseaseSafetyCheckCard
import com.example.ui.components.HealthProtectionCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircle
import com.example.ui.components.MacroBarPill
import com.example.ui.components.MealTypeSelectorRow
import com.example.ui.components.PortionChipSelector
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.healthColorPair
import com.example.ui.theme.LocalSemanticPalette
import kotlin.math.roundToInt

@Composable
fun ScanResultCard(
    food: ScannedFoodResult,
    previewBitmap: Bitmap?,
    dailyProteinGoal: Long,
    dailyCarbsGoal: Long,
    dailyFatGoal: Long,
    onSpeak: (ScannedFoodResult, Double) -> Unit,
    onSave: (ScannedFoodResult, MealType, Double, String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    userProfile: UserProfile = UserProfile(),
    onLogWalkMinutes: ((Long) -> Unit)? = null,
    onOpenHealthProfile: (() -> Unit)? = null,
    onSpeakMessage: ((String) -> Unit)? = null
) {
    var portionMult by remember(food) { mutableDoubleStateOf(1.0) }
    var portionLabel by remember(food) { mutableStateOf(food.portionLabel) }
    var selectedMealType by remember(food) { mutableStateOf(MealType.guessForCurrentHour()) }
    var selectedOilIndex by remember(food) { mutableIntStateOf(1) } // Default "Normal"
    var calorieNudge by remember(food) { mutableIntStateOf(0) }
    var isFav by remember(food) { mutableStateOf(false) }
    var itemMultipliers by remember(food) {
        mutableStateOf(List(food.items.size) { 1.0 })
    }
    val hasIngredientEdits = remember(itemMultipliers) {
        itemMultipliers.any { it != 1.0 }
    }

    val ingredientAdjustedFood = remember(food, itemMultipliers, hasIngredientEdits) {
        if (!hasIngredientEdits || food.items.isEmpty()) food
        else NutritionAccuracyEngine.recomputeFromIngredients(food, itemMultipliers)
    }

    val oilOption = COOKING_OIL_OPTIONS[selectedOilIndex]
    val oilAdjustedFood = remember(ingredientAdjustedFood, oilOption) {
        val nextKcal = (ingredientAdjustedFood.calories + oilOption.kcalDelta).coerceAtLeast(10)
        val spread = if (ingredientAdjustedFood.accuracyScore >= 88) 0.06 else 0.10
        ingredientAdjustedFood.copy(
            calories = nextKcal,
            fatG = (ingredientAdjustedFood.fatG + oilOption.fatDeltaG).coerceAtLeast(0.0),
            calorieRangeLow = (nextKcal * (1.0 - spread)).roundToInt().coerceAtLeast(0),
            calorieRangeHigh = (nextKcal * (1.0 + spread)).roundToInt().coerceAtMost(5000)
        )
    }
    val adjustedBaseFood = remember(oilAdjustedFood, calorieNudge) {
        if (calorieNudge == 0) oilAdjustedFood
        else NutritionAccuracyEngine.scaleFoodToCalories(
            oilAdjustedFood,
            (oilAdjustedFood.calories + calorieNudge).coerceAtLeast(10)
        )
    }

    val totalCalories = (adjustedBaseFood.calories * portionMult).roundToInt()
    val totalGrams = (adjustedBaseFood.estimatedGrams * portionMult).roundToInt()
    val rangeLowScaled = (adjustedBaseFood.calorieRangeLow * portionMult).roundToInt()
    val rangeHighScaled = (adjustedBaseFood.calorieRangeHigh * portionMult).roundToInt()
    val portionFood = remember(adjustedBaseFood, portionMult, totalCalories) {
        adjustedBaseFood.copy(
            calories = totalCalories,
            proteinG = adjustedBaseFood.proteinG * portionMult,
            carbsG = adjustedBaseFood.carbsG * portionMult,
            fatG = adjustedBaseFood.fatG * portionMult,
            fiberG = adjustedBaseFood.fiberG * portionMult,
            sugarG = adjustedBaseFood.sugarG * portionMult
        )
    }
    val userWeightKg = userProfile.currentWeightKg ?: 70.0
    val burnPlan = remember(totalCalories, userWeightKg) {
        HealthCalculator.buildBurnPlan(totalCalories, userWeightKg)
    }
    val unhealthyCalories = remember(portionFood) {
        HealthCalculator.estimateUnhealthyCalories(portionFood)
    }
    val protectTips = remember(portionFood, userProfile) {
        HealthCalculator.buildHealthProtectionTips(portionFood, userProfile)
    }
    val diseaseChecks = remember(portionFood, userProfile) {
        HealthCalculator.evaluateDiseaseSafety(portionFood, userProfile)
    }
    val (fg, bg) = healthColorPair(food.healthRating)
    val sem = LocalSemanticPalette.current

    LiquidGlassCard(
        shape = RoundedCornerShape(32.dp),
        strong = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Traffic Light Banner + Confidence + Audio + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TrafficLightBadge(rating = food.healthRating, large = true)
                Spacer(modifier = Modifier.width(8.dp))
                ConfidenceBadge(confidence = food.confidence)
                Spacer(modifier = Modifier.weight(1f))
                LiquidGlassCircle(tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.72f else 0.88f)) {
                    IconButton(
                        onClick = { onSpeak(adjustedBaseFood, portionMult) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_scan_result_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Hear food result",
                            tint = sem.accentInk
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_scan_result_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close result")
                }
            }

            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = food.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(22.dp))
                )
            }

            // Food Title + Grams + Big Calorie Number
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                ) {
                    Text(text = food.foodEmoji, fontSize = 30.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val gramSuffix = if (totalGrams > 0) " • ~${totalGrams}g" else ""
                    Text(
                        text = "$portionLabel$gramSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (food.cookingNote.isNotBlank()) {
                        Text(
                            text = food.cookingNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = fg
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = "$totalCalories calories"
                    }
                ) {
                    Text(
                        text = "$totalCalories",
                        style = MaterialTheme.typography.displayMedium,
                        color = fg
                    )
                    Text(
                        text = "cal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Accuracy Score, Expected Calorie Range & Hidden Oil Summary Strip
            if (food.accuracyScore > 0 || (rangeLowScaled > 0 && rangeHighScaled > rangeLowScaled) || food.hiddenOilTsp > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("recipe_accuracy_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (food.accuracyScore > 0) {
                        val accFg = if (food.accuracyScore >= 85) sem.goodFg else sem.okFg
                        val accBg = if (food.accuracyScore >= 85) sem.goodBg else sem.okBg
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accBg,
                            border = BorderStroke(1.dp, accFg.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "✓ ${food.accuracyScore}% verified",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (rangeLowScaled > 0 && rangeHighScaled > rangeLowScaled) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (sem.isDark) 0.7f else 0.9f)
                        ) {
                            Text(
                                text = "Range $rangeLowScaled–$rangeHighScaled cal",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (food.hiddenOilTsp >= 0.4) {
                        val oilText = if (food.hiddenOilTsp % 1.0 == 0.0) {
                            "~${food.hiddenOilTsp.toInt()} tsp oil"
                        } else {
                            "~${"%.1f".format(food.hiddenOilTsp)} tsp oil"
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = sem.okBg,
                            border = BorderStroke(1.dp, sem.okFg.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = oilText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sem.okFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Inline fine-tune row (±25 cal) for exact accuracy when weighing food or checking labels
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (sem.isDark) 0.5f else 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fine-tune amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (calorieNudge == 0) {
                                "Tap - or + if plate is smaller or bigger"
                            } else {
                                val sign = if (calorieNudge > 0) "+" else ""
                                "Adjusted ${sign}$calorieNudge base cal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (calorieNudge == 0) MaterialTheme.colorScheme.onSurfaceVariant else sem.accentInk
                        )
                    }
                    IconButton(
                        onClick = { calorieNudge = (calorieNudge - 25).coerceAtLeast(-(oilAdjustedFood.calories - 20).coerceAtLeast(0)) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .testTag("fine_tune_kcal_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Subtract 25 calories",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { calorieNudge = (calorieNudge + 25).coerceAtMost(1000) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("fine_tune_kcal_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add 25 calories",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Personalized Post-Scan Suggestion Banner (tailored to user health profile)
            PersonalizedScanSuggestionBanner(
                food = portionFood,
                totalCalories = totalCalories,
                userWeightKg = userWeightKg,
                onSpeakSuggestion = {
                    val msg = buildString {
                        append(food.personalVerdict.spokenPrefix).append(" ")
                        if (food.personalSuggestion.isNotBlank()) append(food.personalSuggestion).append(" ")
                        if (food.conditionAlerts.isNotEmpty()) append(food.conditionAlerts.joinToString(". ")).append(". ")
                        if (food.potentialIssues.isNotEmpty()) append("Watch out: ").append(food.potentialIssues.joinToString(". ")).append(" ")
                        if (food.skinHairBenefit.isNotBlank()) append("Skin and hair: ").append(food.skinHairBenefit).append(" ")
                        if (food.lifestyleTip.isNotBlank()) append(food.lifestyleTip).append(" ")
                        val walk = HealthCalculator.estimateWalkMinutesForCalories(totalCalories, userWeightKg)
                        append("About $walk minutes of brisk walking burns this meal.")
                    }
                    if (onSpeakMessage != null) onSpeakMessage(msg)
                    else onSpeak(adjustedBaseFood.copy(personalSuggestion = msg), portionMult)
                }
            )

            // Per-Disease Pre-Existing Condition Safety Check
            DiseaseSafetyCheckCard(
                items = diseaseChecks,
                onEditHealthProfile = onOpenHealthProfile
            )

            // How to Burn These Calories (weight-scaled exercises + one-tap walk log)
            CalorieBurnPlanCard(
                totalCalories = totalCalories,
                unhealthyCalories = unhealthyCalories,
                activities = burnPlan,
                exerciseSuggestion = adjustedBaseFood.exerciseSuggestion,
                onSpeakBurnPlan = {
                    val summary = buildString {
                        append("To burn $totalCalories calories from ${food.name}: ")
                        append(burnPlan.joinToString(", ") { "${it.minutes} minutes of ${it.label}" })
                        append(".")
                    }
                    if (onSpeakMessage != null) onSpeakMessage(summary)
                    else onSpeak(adjustedBaseFood.copy(personalSuggestion = summary), portionMult)
                },
                onLogWalkMinutes = onLogWalkMinutes
            )

            // How to Protect Your Health When Eating This Food
            HealthProtectionCard(
                tips = protectTips,
                onSpeakTips = {
                    val msg = "How to protect your health after eating ${food.name}: " + protectTips.joinToString(" ")
                    if (onSpeakMessage != null) onSpeakMessage(msg)
                    else onSpeak(adjustedBaseFood.copy(personalSuggestion = msg), portionMult)
                }
            )

            // Macro Bars (Adaptive Dark/Light colors)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroBarPill(
                    emoji = "💪",
                    label = "Strong",
                    currentG = adjustedBaseFood.proteinG * portionMult,
                    goalG = dailyProteinGoal,
                    color = sem.protein,
                    modifier = Modifier.weight(1f)
                )
                MacroBarPill(
                    emoji = "⚡",
                    label = "Energy",
                    currentG = adjustedBaseFood.carbsG * portionMult,
                    goalG = dailyCarbsGoal,
                    color = sem.carbs,
                    modifier = Modifier.weight(1f)
                )
                MacroBarPill(
                    emoji = "💧",
                    label = "Oil",
                    currentG = adjustedBaseFood.fatG * portionMult,
                    goalG = dailyFatGoal,
                    color = sem.fat,
                    modifier = Modifier.weight(1f)
                )
            }

            // Interactive Ingredient Breakdown — adjust any single item for exact recipe accuracy
            if (food.items.isNotEmpty()) {
                Surface(
                    color = sem.glassSurface.copy(alpha = if (sem.isDark) 0.55f else 0.72f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recipe_ingredients_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = sem.accentInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "On your plate (tap -/+ to adjust)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (hasIngredientEdits) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Reset all ingredients to normal amount"
                                        }
                                        .clickable { itemMultipliers = List(food.items.size) { 1.0 } }
                                        .testTag("reset_ingredients_button")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        food.items.forEachIndexed { idx, baseItem ->
                            val itemMult = itemMultipliers.getOrElse(idx) { 1.0 }
                            val scaledKcal = (baseItem.calories * itemMult * portionMult).roundToInt()
                            val scaledG = (baseItem.estimatedGrams * itemMult * portionMult).roundToInt()
                            val isSkipped = itemMult <= 0.0
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = baseItem.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSkipped) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    val meta = buildString {
                                        if (isSkipped) {
                                            append("Skipped")
                                        } else {
                                            if (scaledG > 0) append("~${scaledG}g")
                                            if (baseItem.cookingMethod.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append(baseItem.cookingMethod)
                                            }
                                            append(" • $scaledKcal cal")
                                        }
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSkipped) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            sem.accentInk
                                        },
                                        fontWeight = if (isSkipped) FontWeight.Normal else FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val next = (itemMult - 0.5).coerceAtLeast(0.0)
                                        itemMultipliers = itemMultipliers.toMutableList().apply { this[idx] = next }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("ingredient_minus_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Less ${baseItem.name}",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                val multLabel = when (itemMult) {
                                    0.0 -> "0×"
                                    0.5 -> "½×"
                                    1.0 -> "1×"
                                    1.5 -> "1½×"
                                    2.0 -> "2×"
                                    2.5 -> "2½×"
                                    else -> "${itemMult.toInt()}×"
                                }
                                Text(
                                    text = multLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (itemMult == 1.0) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        sem.accentInk
                                    },
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val next = (itemMult + 0.5).coerceAtMost(3.0)
                                        itemMultipliers = itemMultipliers.toMutableList().apply { this[idx] = next }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("ingredient_plus_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "More ${baseItem.name}",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // One-Tap Oil / Cooking Adjuster (huge real-world calorie accuracy boost!)
            Text(
                text = "Cooking style",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                COOKING_OIL_OPTIONS.forEachIndexed { index, opt ->
                    val selected = selectedOilIndex == index
                    val chipBg = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        sem.glassSurface
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = chipBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.secondary else sem.glassBorderTop.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .semantics(mergeDescendants = true) {
                                this.selected = selected
                                role = Role.RadioButton
                                contentDescription = "${opt.label} cooking oil"
                            }
                            .clickable { selectedOilIndex = index }
                            .testTag("oil_${opt.label.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = "${opt.emoji} ${opt.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center
                            )
                            val deltaText = when {
                                opt.kcalDelta < 0 -> "${opt.spoonHint} • ${opt.kcalDelta} cal"
                                opt.kcalDelta > 0 -> "${opt.spoonHint} • +${opt.kcalDelta} cal"
                                else -> opt.spoonHint.ifBlank { "As shown" }
                            }
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Simple Tip Box
            if (food.simpleTip.isNotBlank() || food.healthySwap.isNotBlank()) {
                Surface(
                    color = bg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (food.simpleTip.isNotBlank()) {
                                Text(
                                    text = food.simpleTip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (food.healthySwap.isNotBlank()) {
                                Text(
                                    text = "Tip: ${food.healthySwap}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Portion Size Selector
            Text(
                text = "How much did you eat?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            PortionChipSelector(
                selectedMultiplier = portionMult,
                onSelect = { mult, label ->
                    portionMult = mult
                    portionLabel = if (mult == 1.0) food.portionLabel else "$label (${food.portionLabel})"
                }
            )

            // Meal Time Selector
            Text(
                text = "Which meal?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            MealTypeSelectorRow(
                selected = selectedMealType,
                onSelect = { selectedMealType = it }
            )

            // Favorite Toggle + Save CTA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isFav) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        sem.glassSurface
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .semantics {
                            role = Role.Checkbox
                            contentDescription = "Save as favorite"
                            stateDescription = if (isFav) "Saved to favorites" else "Not saved"
                        }
                        .clickable { isFav = !isFav }
                        .testTag("favorite_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFav) {
                                sem.accentInk
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Button(
                    onClick = { onSave(adjustedBaseFood, selectedMealType, portionMult, portionLabel, isFav) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("save_scanned_meal_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save $totalCalories cal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: ScanConfidence) {
    val sem = LocalSemanticPalette.current
    val fg = when (confidence) {
        ScanConfidence.HIGH -> sem.goodFg
        ScanConfidence.MEDIUM -> sem.okFg
        ScanConfidence.LOW -> sem.limitFg
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Scan confidence: ${confidence.label}"
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (idx < confidence.dots) fg else fg.copy(alpha = 0.22f))
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = confidence.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PersonalizedScanSuggestionBanner(
    food: ScannedFoodResult,
    totalCalories: Int,
    userWeightKg: Double,
    onSpeakSuggestion: () -> Unit
) {
    val sem = LocalSemanticPalette.current
    val (fg, bg) = when (food.personalVerdict) {
        FitVerdict.GREAT -> sem.goodFg to sem.goodBg
        FitVerdict.MODERATE -> sem.okFg to sem.okBg
        FitVerdict.CAREFUL -> sem.limitFg to sem.limitBg
    }
    val walkMin = HealthCalculator.estimateWalkMinutesForCalories(totalCalories, userWeightKg)
    val suggestionText = food.personalSuggestion.ifBlank { food.simpleTip }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bg.copy(alpha = if (sem.isDark) 0.72f else 0.92f),
        border = BorderStroke(1.5.dp, fg.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_suggestion_banner")
            .semantics(mergeDescendants = false) {
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${food.personalVerdict.emoji} ${food.personalVerdict.label} For You",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                    if (suggestionText.isNotBlank()) {
                        Text(
                            text = suggestionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = onSpeakSuggestion,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("speak_personal_tip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Hear personal food suggestion",
                        tint = fg
                    )
                }
            }

            if (food.conditionAlerts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    food.conditionAlerts.forEach { alert ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.65f else 0.85f)
                        ) {
                            Text(
                                text = "⚠️ $alert",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            if (food.potentialIssues.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.55f else 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_potential_issues_box")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Possible problems to watch",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = sem.limitFg
                        )
                        food.potentialIssues.forEach { issue ->
                            Text(
                                text = "• $issue",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (food.skinHairBenefit.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = sem.goodBg.copy(alpha = if (sem.isDark) 0.45f else 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_skin_hair_benefit_box")
                ) {
                    Text(
                        text = "✨ Skin & Hair: ${food.skinHairBenefit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = sem.goodFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (food.lifestyleTip.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = sem.waterBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_lifestyle_tip_box")
                ) {
                    Text(
                        text = "🌿 Lifestyle: ${food.lifestyleTip}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = sem.waterInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (food.recipeNote.isNotBlank()) {
                Text(
                    text = "🍳 Recipe details: ${food.recipeNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("scan_recipe_note_text")
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.5f else 0.82f),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "About $walkMin minutes of walking burns this meal"
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = sem.accentInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "~$walkMin min walk to burn",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = "General wellness guidance, not medical advice.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
