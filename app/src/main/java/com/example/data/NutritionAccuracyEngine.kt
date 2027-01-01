package com.example.data

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Calibrates AI and recipe food calorie estimates using Atwater energy math
 * (Protein 4 kcal/g, Net Carbs 4 kcal/g, Fiber 2 kcal/g, Fat 9 kcal/g),
 * hidden cooking oil accounting (1 tsp = 40 kcal / 4.5g fat),
 * energy-density guardrails (kcal/100g), and ingredient-level summation.
 */
object NutritionAccuracyEngine {

    const val KCAL_PER_OIL_TSP = 40.0
    const val FAT_G_PER_OIL_TSP = 4.5

    data class CalibratedEnergy(
        val calories: Int,
        val proteinG: Double,
        val carbsG: Double,
        val fatG: Double,
        val fiberG: Double,
        val sugarG: Double,
        val estimatedGrams: Int,
        val hiddenOilTsp: Double,
        val accuracyBadge: String,
        val accuracyScore: Int,
        val calorieRangeLow: Int,
        val calorieRangeHigh: Int,
        val confidenceBoost: ScanConfidence
    )

    fun computeMacroCalories(
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double = 0.0
    ): Int {
        val netCarbs = (carbsG - fiberG).coerceAtLeast(0.0)
        val raw = (proteinG * 4.0) + (netCarbs * 4.0) + (fiberG * 2.0) + (fatG * 9.0)
        return raw.roundToInt().coerceIn(0, 5000)
    }

    fun calibrate(
        rawCalories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        items: List<ScannedItemDetail>,
        reportedGrams: Int,
        reportedConfidence: ScanConfidence,
        sugarG: Double = 0.0,
        hiddenOilTsp: Double = 0.0
    ): CalibratedEnergy {
        val safeOilTsp = hiddenOilTsp.coerceIn(0.0, 20.0)
        val oilItemPresent = items.any {
            val n = it.name.lowercase()
            "oil" in n || "ghee" in n || "butter" in n || "mayo" in n || "dressing" in n
        }

        // Cross-check top-level macros against per-ingredient macros when provided
        val hasItemMacros = items.isNotEmpty() && items.any { it.proteinG > 0.0 || it.carbsG > 0.0 || it.fatG > 0.0 }
        val itemSumP = items.sumOf { it.proteinG }
        val itemSumC = items.sumOf { it.carbsG }
        val itemSumF = items.sumOf { it.fatG }

        val oilExtraFat = if (!oilItemPresent && safeOilTsp > 0.0) safeOilTsp * FAT_G_PER_OIL_TSP else 0.0
        val oilExtraKcal = if (!oilItemPresent && safeOilTsp > 0.0) (safeOilTsp * KCAL_PER_OIL_TSP).roundToInt() else 0

        val safeP = (if (hasItemMacros && abs(itemSumP - proteinG) > maxOf(4.0, proteinG * 0.25)) {
            (proteinG * 0.45) + (itemSumP * 0.55)
        } else {
            proteinG.coerceAtLeast(if (hasItemMacros) itemSumP * 0.85 else 0.0)
        }).coerceIn(0.0, 500.0)

        val safeC = (if (hasItemMacros && abs(itemSumC - carbsG) > maxOf(6.0, carbsG * 0.25)) {
            (carbsG * 0.45) + (itemSumC * 0.55)
        } else {
            carbsG.coerceAtLeast(if (hasItemMacros) itemSumC * 0.85 else 0.0)
        }).coerceIn(0.0, 500.0)

        val baseFat = if (hasItemMacros && abs(itemSumF - fatG) > maxOf(4.0, fatG * 0.25)) {
            (fatG * 0.45) + (itemSumF * 0.55)
        } else {
            fatG
        }
        val safeF = maxOf(baseFat, if (hasItemMacros) itemSumF + oilExtraFat else oilExtraFat).coerceIn(0.0, 500.0)
        val safeFiber = fiberG.coerceIn(0.0, safeC)
        val safeSugar = sugarG.coerceIn(0.0, safeC)

        val macroKcal = computeMacroCalories(safeP, safeC, safeF, safeFiber)
        val itemSumGrams = items.sumOf { it.estimatedGrams }
        val rawItemSumKcal = items.sumOf { it.calories }.coerceIn(0, 5000)
        val itemSumKcal = (rawItemSumKcal + oilExtraKcal).coerceIn(0, 5000)
        val totalGrams = if (reportedGrams > 0 && itemSumGrams > 0) {
            val gDiff = abs(reportedGrams - itemSumGrams).toDouble() / maxOf(reportedGrams, itemSumGrams).toDouble()
            if (gDiff <= 0.25) reportedGrams else ((reportedGrams + itemSumGrams) / 2.0).roundToInt()
        } else if (itemSumGrams > 0) {
            itemSumGrams
        } else {
            reportedGrams
        }
        val clampedGrams = totalGrams.coerceIn(0, 4000)

        val baseKcal: Int
        var badge: String
        var confidence: ScanConfidence
        var score: Int

        when {
            items.isNotEmpty() && itemSumKcal >= 15 && macroKcal >= 15 -> {
                val diffRatio = abs(itemSumKcal - macroKcal).toDouble() / maxOf(itemSumKcal, macroKcal).toDouble()
                when {
                    diffRatio <= 0.12 -> {
                        baseKcal = ((itemSumKcal * 0.65) + (macroKcal * 0.35)).roundToInt()
                        badge = "Math verified"
                        score = if (hasItemMacros) 95 else 91
                        confidence = ScanConfidence.HIGH
                    }
                    diffRatio <= 0.22 -> {
                        baseKcal = ((itemSumKcal * 0.60) + (macroKcal * 0.40)).roundToInt()
                        badge = "Math verified"
                        score = 86
                        confidence = if (reportedConfidence == ScanConfidence.LOW) ScanConfidence.MEDIUM else reportedConfidence
                    }
                    else -> {
                        baseKcal = ((itemSumKcal * 0.45) + (macroKcal * 0.55)).roundToInt()
                        badge = "Balanced check"
                        score = (78 - (diffRatio * 40).roundToInt()).coerceIn(52, 78)
                        confidence = if (diffRatio > 0.42) ScanConfidence.LOW else ScanConfidence.MEDIUM
                    }
                }
            }
            macroKcal >= 15 && rawCalories >= 15 -> {
                val diffRatio = abs(rawCalories - macroKcal).toDouble() / maxOf(rawCalories, macroKcal).toDouble()
                if (diffRatio <= 0.18) {
                    baseKcal = ((rawCalories * 0.60) + (macroKcal * 0.40)).roundToInt()
                    badge = "Math verified"
                    score = 84
                } else {
                    baseKcal = ((rawCalories * 0.40) + (macroKcal * 0.60)).roundToInt()
                    badge = "Macro calibrated"
                    score = 72
                }
                confidence = reportedConfidence
            }
            itemSumKcal >= 15 -> {
                baseKcal = itemSumKcal
                badge = "Item total"
                score = 74
                confidence = reportedConfidence
            }
            else -> {
                baseKcal = rawCalories.coerceIn(0, 5000)
                badge = "Estimate"
                score = 60
                confidence = reportedConfidence
            }
        }

        // Physical energy density guardrail (real foods range from ~15 kcal/100g to 900 kcal/100g pure oil)
        var finalKcal = baseKcal.coerceIn(0, 5000)
        if (clampedGrams >= 30 && finalKcal > 0) {
            val density = (finalKcal.toDouble() / clampedGrams.toDouble()) * 100.0
            if (density > 890.0) {
                // Physically impossible above pure fat (~884 kcal/100g)
                finalKcal = (clampedGrams * 7.2).roundToInt().coerceIn(0, 5000)
                badge = "Density fixed"
                score = (score - 12).coerceAtLeast(50)
                confidence = ScanConfidence.LOW
            } else if (density < 18.0 && finalKcal < 100 && safeF >= 2.0) {
                finalKcal = macroKcal.coerceAtLeast((clampedGrams * 0.35).roundToInt())
                badge = "Density fixed"
                score = (score - 8).coerceAtLeast(55)
            }
        }

        // Boost accuracy slightly when hidden cooking oil was explicitly accounted for
        if (safeOilTsp > 0.0 || oilItemPresent) {
            score = (score + 2).coerceAtMost(98)
        }
        // Slight penalty for single-shot low-confidence images
        if (reportedConfidence == ScanConfidence.LOW) {
            score = (score - 10).coerceAtLeast(48)
        }

        // Honest uncertainty band tighter for high-accuracy verified recipes
        val spreadRatio = when {
            score >= 90 -> 0.06
            score >= 80 -> 0.10
            score >= 68 -> 0.14
            else -> 0.20
        }
        val low = (finalKcal * (1.0 - spreadRatio)).roundToInt().coerceAtLeast(0)
        val high = (finalKcal * (1.0 + spreadRatio)).roundToInt().coerceAtMost(5000)

        return CalibratedEnergy(
            calories = finalKcal,
            proteinG = safeP,
            carbsG = safeC,
            fatG = safeF,
            fiberG = safeFiber,
            sugarG = safeSugar,
            estimatedGrams = clampedGrams,
            hiddenOilTsp = safeOilTsp,
            accuracyBadge = badge,
            accuracyScore = score.coerceIn(0, 98),
            calorieRangeLow = low,
            calorieRangeHigh = high,
            confidenceBoost = confidence
        )
    }

    /**
     * Recomputes exact recipe calories, grams, and macros directly from user-adjusted
     * ingredient multipliers (e.g. skipped sauce = 0.0, half rice = 0.5, extra egg = 2.0).
     */
    fun recomputeFromIngredients(
        baseFood: ScannedFoodResult,
        itemMultipliers: List<Double>
    ): ScannedFoodResult {
        if (baseFood.items.isEmpty() || itemMultipliers.size != baseFood.items.size) return baseFood

        val origItemsKcal = baseFood.items.sumOf { it.calories }.coerceAtLeast(1)
        val origItemsGrams = baseFood.items.sumOf { it.estimatedGrams }
        // Preserve any implicit hidden-oil/sauce remainder not listed in items
        val nonItemKcal = (baseFood.calories - origItemsKcal).coerceAtLeast(0)
        val nonItemGrams = (baseFood.estimatedGrams - origItemsGrams).coerceAtLeast(0)

        val newItemsKcal = baseFood.items.indices.sumOf { i ->
            (baseFood.items[i].calories * itemMultipliers[i].coerceIn(0.0, 4.0)).roundToInt()
        }
        val newItemsGrams = baseFood.items.indices.sumOf { i ->
            (baseFood.items[i].estimatedGrams * itemMultipliers[i].coerceIn(0.0, 4.0)).roundToInt()
        }

        val scaleFactor = newItemsKcal.toDouble() / origItemsKcal.toDouble()
        val hasItemMacros = baseFood.items.any { it.proteinG > 0.0 || it.carbsG > 0.0 || it.fatG > 0.0 }

        val newP = if (hasItemMacros) {
            baseFood.items.indices.sumOf { i -> baseFood.items[i].proteinG * itemMultipliers[i].coerceIn(0.0, 4.0) }
        } else {
            baseFood.proteinG * scaleFactor
        }.coerceIn(0.0, 500.0)

        val newC = if (hasItemMacros) {
            baseFood.items.indices.sumOf { i -> baseFood.items[i].carbsG * itemMultipliers[i].coerceIn(0.0, 4.0) }
        } else {
            baseFood.carbsG * scaleFactor
        }.coerceIn(0.0, 500.0)

        val newF = if (hasItemMacros) {
            baseFood.items.indices.sumOf { i -> baseFood.items[i].fatG * itemMultipliers[i].coerceIn(0.0, 4.0) }
        } else {
            baseFood.fatG * scaleFactor
        }.coerceIn(0.0, 500.0)

        val newFiber = (baseFood.fiberG * scaleFactor).coerceIn(0.0, newC)
        val newSugar = (baseFood.sugarG * scaleFactor).coerceIn(0.0, newC)

        val newOilRemainder = (nonItemKcal * if (newItemsKcal == 0) 0.0 else scaleFactor.coerceAtMost(1.0)).roundToInt()
        val totalKcal = (newItemsKcal + newOilRemainder).coerceIn(0, 5000)
        val totalGrams = (newItemsGrams + (nonItemGrams * if (newItemsKcal == 0) 0.0 else scaleFactor.coerceAtMost(1.0)).roundToInt()).coerceIn(0, 4000)

        val updatedItems = baseFood.items.mapIndexed { i, item ->
            val m = itemMultipliers[i].coerceIn(0.0, 4.0)
            item.copy(
                estimatedGrams = (item.estimatedGrams * m).roundToInt(),
                calories = (item.calories * m).roundToInt(),
                proteinG = item.proteinG * m,
                carbsG = item.carbsG * m,
                fatG = item.fatG * m
            )
        }
        val spread = if (baseFood.accuracyScore >= 88) 0.06 else 0.10
        return baseFood.copy(
            calories = totalKcal,
            proteinG = newP,
            carbsG = newC,
            fatG = newF,
            fiberG = newFiber,
            sugarG = newSugar,
            estimatedGrams = totalGrams,
            items = updatedItems,
            calorieRangeLow = (totalKcal * (1.0 - spread)).roundToInt().coerceAtLeast(0),
            calorieRangeHigh = (totalKcal * (1.0 + spread)).roundToInt().coerceAtMost(5000),
            aiBurnWalkMin = HealthCalculator.estimateWalkMinutesForCalories(totalKcal)
        )
    }

    /**
     * Scales macros proportionally when the user nudges the total calories with -25/+25 buttons.
     */
    fun scaleFoodToCalories(food: ScannedFoodResult, targetBaseCalories: Int): ScannedFoodResult {
        val safeTarget = targetBaseCalories.coerceIn(10, 5000)
        val oldCal = food.calories.coerceAtLeast(1)
        val factor = safeTarget.toDouble() / oldCal.toDouble()
        val spread = if (food.accuracyScore >= 88) 0.06 else 0.10
        return food.copy(
            calories = safeTarget,
            proteinG = (food.proteinG * factor).coerceIn(0.0, 500.0),
            carbsG = (food.carbsG * factor).coerceIn(0.0, 500.0),
            fatG = (food.fatG * factor).coerceIn(0.0, 500.0),
            fiberG = (food.fiberG * factor).coerceIn(0.0, 200.0),
            sugarG = (food.sugarG * factor).coerceIn(0.0, 300.0),
            estimatedGrams = (food.estimatedGrams * factor).roundToInt().coerceIn(0, 4000),
            calorieRangeLow = (safeTarget * (1.0 - spread)).roundToInt().coerceAtLeast(0),
            calorieRangeHigh = (safeTarget * (1.0 + spread)).roundToInt().coerceAtMost(5000),
            aiBurnWalkMin = HealthCalculator.estimateWalkMinutesForCalories(safeTarget)
        )
    }
}
