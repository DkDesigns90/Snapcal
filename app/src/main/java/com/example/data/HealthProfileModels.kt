package com.example.data

import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class BiologicalSex(val label: String, val emoji: String) {
    MALE("Man", "👨"),
    FEMALE("Woman", "👩"),
    OTHER("Other", "🧑");

    companion object {
        fun safeParse(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ActivityLevel(
    val label: String,
    val emoji: String,
    val subtitle: String,
    val multiplier: Double
) {
    LOW("Mostly Sit", "🪑", "Little walking", 1.2),
    LIGHT("Light Walk", "🚶", "1-3 days active", 1.375),
    ACTIVE("Active", "🏃", "Daily walk/work", 1.55),
    VERY_ACTIVE("Very Active", "💪", "Heavy work/sport", 1.725);

    companion object {
        fun safeParse(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class HealthTag(val label: String, val emoji: String, val ruleHint: String) {
    NONE("No Limits", "✅", "No special food limits"),
    DIABETES("Low Sugar", "🩸", "Keep sugar and white rice low"),
    HIGH_BP("Low Salt", "❤️", "Keep salt and pickles low"),
    CHOLESTEROL("Low Oil", "🫀", "Limit fried and oily foods"),
    HEART_CARE("Heart Care", "💓", "Prefer fresh, low-fat foods"),
    THYROID("Thyroid", "🦋", "Keep whole protein, iron & balanced iodine"),
    KIDNEY_CARE("Kidney Care", "💧", "Watch excess salt and heavy protein"),
    LIVER_CARE("Liver Care", "🌿", "Avoid fried oil, sugar drinks & heavy fats"),
    ACIDITY("Acidity", "🔥", "Limit very spicy, oily & sour foods"),
    PCOS("PCOS Care", "🌸", "Prefer high fiber, protein & low sugar"),
    VEG("Veg Only", "🥬", "No meat, chicken, or fish"),
    GLUTEN_FREE("No Gluten", "🌾", "Avoid wheat, bread, and pasta"),
    NUT_ALLERGY("No Nuts", "🥜", "Avoid peanuts and tree nuts"),
    DAIRY_FREE("No Milk", "🥛", "Avoid milk, cheese, butter");

    companion object {
        fun safeParseList(raw: List<String>?): List<HealthTag> {
            if (raw.isNullOrEmpty()) return emptyList()
            return raw.mapNotNull { key -> entries.firstOrNull { it.name == key } }.distinct()
        }
    }
}

enum class SkinGoal(val label: String, val emoji: String, val ruleHint: String) {
    NONE("No Issue", "✨", "Keep skin hydrated with fresh food"),
    ACNE_OILY("Acne / Oily", "🫧", "Limit sugar, deep-fried oil, and excess dairy"),
    DRY_SKIN("Dry Skin", "💧", "Favor healthy fats, fruits, and water"),
    GLOW_AGING("Natural Glow", "🌟", "Eat colorful fruits, greens, and vitamin C"),
    SENSITIVE_ECZEMA("Sensitive", "🌿", "Avoid very spicy or processed snacks"),
    DARK_SPOTS("Even Tone", "🍊", "Prefer citrus, leafy greens, and water");

    companion object {
        fun safeParseList(raw: List<String>?): List<SkinGoal> {
            if (raw.isNullOrEmpty()) return emptyList()
            return raw.mapNotNull { key -> entries.firstOrNull { it.name == key } }.distinct()
        }
    }
}

enum class HairGoal(val label: String, val emoji: String, val ruleHint: String) {
    NONE("No Issue", "💁", "Eat balanced protein and greens"),
    HAIR_FALL("Hair Fall", "🪮", "Boost iron, protein, eggs, and lentils"),
    DANDRUFF("Dandruff", "❄️", "Limit excess sugar and oily fried food"),
    DRY_FRIZZY("Dry Hair", "💧", "Include nuts, seeds, fish, and water"),
    THINNING_GROWTH("Thin Hair", "🌱", "Prioritize daily protein and leafy greens"),
    EARLY_GRAYING("Early Gray", "🍃", "Include antioxidants, beans, and greens");

    companion object {
        fun safeParseList(raw: List<String>?): List<HairGoal> {
            if (raw.isNullOrEmpty()) return emptyList()
            return raw.mapNotNull { key -> entries.firstOrNull { it.name == key } }.distinct()
        }
    }
}

enum class StressLevel(val label: String, val emoji: String) {
    LOW("Calm", "😌"),
    MEDIUM("Some", "🙂"),
    HIGH("High", "😣");

    companion object {
        fun safeParse(raw: String?): StressLevel =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: MEDIUM
    }
}

enum class FitVerdict(val label: String, val emoji: String, val spokenPrefix: String) {
    GREAT("Good For You", "✅", "Good choice for your goal."),
    MODERATE("Eat Small", "⚖️", "Okay in a small amount."),
    CAREFUL("Be Careful", "⚠️", "Be careful with this food.");

    companion object {
        fun safeParse(raw: String?): FitVerdict =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: MODERATE
    }
}

data class PersonalizedTargets(
    val dailyCalories: Long,
    val dailyProteinG: Long,
    val dailyCarbsG: Long,
    val dailyFatG: Long,
    val dailyWaterCups: Long
)

data class AiMealIdea(
    val title: String,
    val emoji: String,
    val estimatedKcal: Int,
    val whyGood: String,
    val portionHint: String
)

data class AiHealthAdvice(
    val headline: String,
    val dailyTip: String,
    val waterTip: String,
    val walkTip: String,
    val avoidTip: String,
    val mealIdeas: List<AiMealIdea> = emptyList()
)

object HealthCalculator {
    fun computeTargets(
        ageYears: Int,
        heightCm: Int,
        weightKg: Double,
        sex: BiologicalSex,
        activity: ActivityLevel,
        goal: GoalType,
        healthTags: List<HealthTag>
    ): PersonalizedTargets {
        val safeAge = ageYears.coerceIn(12, 110)
        val safeHeight = heightCm.coerceIn(110, 240)
        val safeWeight = weightKg.coerceIn(25.0, 300.0)

        // Mifflin-St Jeor BMR
        val sexOffset = when (sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER -> -78.0
        }
        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + sexOffset
        val tdee = bmr * activity.multiplier
        val goalAdjusted = when (goal) {
            GoalType.LOSE -> tdee - 400.0
            GoalType.KEEP -> tdee
            GoalType.GAIN -> tdee + 300.0
        }
        val minFloor = if (sex == BiologicalSex.MALE) 1400L else 1200L
        val dailyKcal = ((goalAdjusted / 50.0).roundToLong() * 50L).coerceIn(minFloor, 4500L)

        val isLowSugar = HealthTag.DIABETES in healthTags
        val isLowOil = HealthTag.CHOLESTEROL in healthTags || HealthTag.HEART_CARE in healthTags

        val proteinRatio = if (goal == GoalType.GAIN) 0.25 else if (isLowSugar) 0.26 else 0.22
        val fatRatio = if (isLowOil) 0.22 else 0.28
        val carbsRatio = (1.0 - proteinRatio - fatRatio).coerceIn(0.35, 0.58)

        val proteinG = ((dailyKcal * proteinRatio) / 4.0).roundToLong().coerceIn(40L, 300L)
        val carbsG = ((dailyKcal * carbsRatio) / 4.0).roundToLong().coerceIn(60L, 500L)
        val fatG = ((dailyKcal * fatRatio) / 9.0).roundToLong().coerceIn(25L, 180L)

        // ~30 ml water per kg, 250 ml per cup, plus extra for high activity
        val extraCup = if (activity == ActivityLevel.ACTIVE || activity == ActivityLevel.VERY_ACTIVE) 1.0 else 0.0
        val waterCups = ((safeWeight * 30.0 / 250.0) + extraCup).roundToLong().coerceIn(6L, 12L)

        return PersonalizedTargets(
            dailyCalories = dailyKcal,
            dailyProteinG = proteinG,
            dailyCarbsG = carbsG,
            dailyFatG = fatG,
            dailyWaterCups = waterCups
        )
    }

    fun estimateWalkMinutesForCalories(calories: Int, weightKg: Double = 70.0): Int {
        // MET 3.8 brisk walk: kcal/min = MET * 3.5 * weightKg / 200
        val safeWeight = weightKg.coerceIn(35.0, 200.0)
        val kcalPerMin = (3.8 * 3.5 * safeWeight) / 200.0
        return (calories.coerceAtLeast(0) / kcalPerMin).roundToInt().coerceIn(0, 300)
    }

    fun estimateCaloriesBurnedForWalk(minutes: Long, weightKg: Double = 70.0): Long {
        if (minutes <= 0L) return 0L
        val safeWeight = weightKg.coerceIn(35.0, 200.0)
        val kcalPerMin = (3.8 * 3.5 * safeWeight) / 200.0
        return (minutes * kcalPerMin).roundToLong().coerceAtLeast(0L)
    }

    /**
     * Estimates calories coming from excess sugar/fat or heavily processed/fried food
     * so users can see how much "extra" energy to burn off or balance out.
     */
    fun estimateUnhealthyCalories(food: ScannedFoodResult): Int {
        if (food.calories <= 0) return 0
        val sugarExcessG = (food.sugarG - 10.0).coerceAtLeast(0.0)
        val fatExcessG = (food.fatG - 12.0).coerceAtLeast(0.0)
        val sugarFatExcess = (sugarExcessG * 4.0 + fatExcessG * 9.0).roundToInt()
        val floor = when (food.healthRating) {
            HealthRating.LIMIT -> (food.calories * 0.55).roundToInt()
            HealthRating.OK -> (food.calories * 0.25).roundToInt()
            HealthRating.GOOD -> 0
        }
        return maxOf(sugarFatExcess, floor).coerceIn(0, food.calories)
    }

    /**
     * Builds 4 zero-guesswork exercise options scaled to the exact calorie amount and body weight.
     */
    fun buildBurnPlan(calories: Int, weightKg: Double = 70.0): List<BurnActivity> {
        val safeKcal = calories.coerceAtLeast(0)
        val safeWeight = weightKg.coerceIn(35.0, 200.0)
        fun minutesForMet(met: Double): Int {
            val kcalPerMin = (met * 3.5 * safeWeight) / 200.0
            return if (safeKcal == 0) 0 else (safeKcal / kcalPerMin).roundToInt().coerceIn(1, 240)
        }
        val walkMin = minutesForMet(3.8)
        val jogMin = minutesForMet(7.0)
        val cycleMin = minutesForMet(6.0)
        val homeMin = minutesForMet(6.5)
        val approxSteps = (walkMin * 100 / 50) * 50
        val sets = ((homeMin + 3) / 4).coerceIn(1, 8)
        return listOf(
            BurnActivity("🚶", "Brisk Walk", walkMin, "~$approxSteps steps"),
            BurnActivity("🏃", "Light Jog", jogMin, "Steady pace"),
            BurnActivity("🚴", "Cycle / Stairs", cycleMin, "Moderate speed"),
            BurnActivity("🤸", "Home Moves", homeMin, "$sets sets squats & jacks")
        )
    }

    /**
     * Actionable "protect your health" tips for ANY food — healthy or unhealthy.
     */
    fun buildHealthProtectionTips(food: ScannedFoodResult, profile: UserProfile): List<String> {
        val tips = mutableListOf<String>()
        val nameLower = food.name.lowercase()
        val cookLower = food.cookingNote.lowercase()
        val isFriedOrOily = "fried" in cookLower || "oily" in cookLower || "fry" in nameLower || food.fatG >= 15.0
        val isHighSugar = food.sugarG >= 12.0 || listOf("sweet", "cake", "soda", "juice", "cookie", "ice cream", "tea", "chocolate").any { it in nameLower }
        val isSalty = listOf("pickle", "chips", "soup", "noodle", "burger", "pizza", "papad", "fries").any { it in nameLower }
        val isSpicy = listOf("spicy", "chilli", "curry", "masala", "pepper").any { it in nameLower }
        val tags = HealthTag.safeParseList(profile.healthConditions)

        if (isHighSugar) {
            tips.add("Eat salad or protein first to slow the sugar spike.")
            tips.add("Take a 10–15 min easy walk right after eating.")
        }
        if (isFriedOrOily) {
            tips.add("Blot extra oil with a clean tissue and sip warm water.")
            tips.add("Keep your next meal light with greens, dal, or fruit.")
        }
        if (isSalty) {
            tips.add("Drink 2 extra glasses of water today to balance salt.")
        }
        if (isSpicy || HealthTag.ACIDITY in tags) {
            tips.add("Stay upright for 2 hours after eating and avoid lying down.")
        }
        if (food.calories >= 450) {
            tips.add("Eat slowly and pause halfway — stop when comfortably full.")
        }
        if (tips.isEmpty()) {
            tips.add("Drink a glass of plain water and chew slowly for easy digestion.")
            tips.add("Pair with a short 10-minute walk to boost energy.")
        }
        return (food.protectHealthTips + tips).map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)
    }

    /**
     * Checks EVERY pre-existing disease/condition/diet tag saved in the user's profile
     * and returns a clear Safe / Eat Small / Avoid verdict with a plain-language reason.
     */
    fun evaluateDiseaseSafety(food: ScannedFoodResult, profile: UserProfile): List<DiseaseSafetyItem> {
        val tags = HealthTag.safeParseList(profile.healthConditions).filter { it != HealthTag.NONE }
        if (tags.isEmpty()) return emptyList()

        val nameLower = food.name.lowercase()
        val cookLower = food.cookingNote.lowercase()
        val recipeLower = food.recipeNote.lowercase()
        val combined = "$nameLower $cookLower $recipeLower"

        val isFriedOrOily = "fried" in combined || "oily" in combined || "fry" in combined || food.fatG >= 15.0
        val isHighSugar = food.sugarG >= 12.0 || listOf("sweet", "cake", "soda", "juice", "cookie", "ice cream", "sugar").any { it in combined }
        val isHighCarb = food.carbsG >= 45.0
        val isSalty = listOf("pickle", "chips", "soup", "noodle", "burger", "pizza", "papad", "fries", "salt").any { it in combined }
        val isSpicy = listOf("spicy", "chilli", "masala", "pepper", "hot").any { it in combined }
        val isDairy = listOf("milk", "cheese", "butter", "cream", "yogurt", "paneer", "ghee").any { it in combined }
        val isMeatOrFish = listOf("chicken", "beef", "pork", "fish", "mutton", "shrimp", "meat", "bacon").any { it in combined }
        val isGluten = listOf("bread", "flatbread", "roti", "wheat", "pasta", "noodle", "cake", "burger", "pizza").any { it in combined }
        val isNut = listOf("nut", "peanut", "almond", "cashew", "walnut").any { it in combined }

        return tags.map { tag ->
            when (tag) {
                HealthTag.DIABETES -> when {
                    isHighSugar -> DiseaseSafetyItem(tag.emoji, "Diabetes", FitVerdict.CAREFUL, "High sugar — avoid or take 1–2 small bites with walk.")
                    isHighCarb -> DiseaseSafetyItem(tag.emoji, "Diabetes", FitVerdict.MODERATE, "High carbs — take half portion with veggies & protein.")
                    else -> DiseaseSafetyItem(tag.emoji, "Diabetes", FitVerdict.GREAT, "Low sugar & gentle carbs — safe choice.")
                }
                HealthTag.HIGH_BP -> when {
                    isSalty -> DiseaseSafetyItem(tag.emoji, "High BP", FitVerdict.CAREFUL, "Likely high salt — limit portion and drink extra water.")
                    food.healthRating == HealthRating.LIMIT -> DiseaseSafetyItem(tag.emoji, "High BP", FitVerdict.MODERATE, "Processed/heavy meal — watch hidden salt.")
                    else -> DiseaseSafetyItem(tag.emoji, "High BP", FitVerdict.GREAT, "Looks gentle on blood pressure — safe to eat.")
                }
                HealthTag.CHOLESTEROL -> when {
                    isFriedOrOily -> DiseaseSafetyItem(tag.emoji, "Cholesterol", FitVerdict.CAREFUL, "High oil/fat — keep portion small and blot oil.")
                    food.fatG >= 10.0 -> DiseaseSafetyItem(tag.emoji, "Cholesterol", FitVerdict.MODERATE, "Moderate fat — balance with fiber-rich salad.")
                    else -> DiseaseSafetyItem(tag.emoji, "Cholesterol", FitVerdict.GREAT, "Light on oil & fat — safe choice.")
                }
                HealthTag.HEART_CARE -> when {
                    isFriedOrOily || (isSalty && isHighSugar) -> DiseaseSafetyItem(tag.emoji, "Heart Care", FitVerdict.CAREFUL, "Heavy oil/salt — avoid frequent intake.")
                    isSalty || food.fatG >= 10.0 -> DiseaseSafetyItem(tag.emoji, "Heart Care", FitVerdict.MODERATE, "Keep portion small and pair with greens.")
                    else -> DiseaseSafetyItem(tag.emoji, "Heart Care", FitVerdict.GREAT, "Heart-friendly meal — safe to enjoy.")
                }
                HealthTag.THYROID -> when {
                    isHighSugar -> DiseaseSafetyItem(tag.emoji, "Thyroid", FitVerdict.MODERATE, "Sugar spike may worsen tiredness — keep small.")
                    isFriedOrOily -> DiseaseSafetyItem(tag.emoji, "Thyroid", FitVerdict.MODERATE, "Heavy fried food may slow energy — pair with protein.")
                    else -> DiseaseSafetyItem(tag.emoji, "Thyroid", FitVerdict.GREAT, "Balanced choice for thyroid wellness.")
                }
                HealthTag.KIDNEY_CARE -> when {
                    isSalty || food.proteinG >= 30.0 -> DiseaseSafetyItem(tag.emoji, "Kidney Care", FitVerdict.CAREFUL, "High salt or heavy protein — keep serving small.")
                    food.proteinG >= 20.0 -> DiseaseSafetyItem(tag.emoji, "Kidney Care", FitVerdict.MODERATE, "Moderate protein — check with daily limits.")
                    else -> DiseaseSafetyItem(tag.emoji, "Kidney Care", FitVerdict.GREAT, "Light salt & protein — generally gentle.")
                }
                HealthTag.LIVER_CARE -> when {
                    isFriedOrOily || isHighSugar -> DiseaseSafetyItem(tag.emoji, "Liver Care", FitVerdict.CAREFUL, "Oil or sugar adds liver load — limit strictly.")
                    food.calories >= 500 -> DiseaseSafetyItem(tag.emoji, "Liver Care", FitVerdict.MODERATE, "Heavy meal — take half now and save rest.")
                    else -> DiseaseSafetyItem(tag.emoji, "Liver Care", FitVerdict.GREAT, "Clean choice that is gentle on your liver.")
                }
                HealthTag.ACIDITY -> when {
                    isSpicy || isFriedOrOily -> DiseaseSafetyItem(tag.emoji, "Acidity", FitVerdict.CAREFUL, "Spicy/oily food may cause burning or reflux.")
                    "tea" in combined || "coffee" in combined -> DiseaseSafetyItem(tag.emoji, "Acidity", FitVerdict.MODERATE, "Avoid on an empty stomach; drink water first.")
                    else -> DiseaseSafetyItem(tag.emoji, "Acidity", FitVerdict.GREAT, "Mild and stomach-friendly — safe to eat.")
                }
                HealthTag.PCOS -> when {
                    isHighSugar -> DiseaseSafetyItem(tag.emoji, "PCOS Care", FitVerdict.CAREFUL, "High sugar can spike insulin — avoid or walk after.")
                    isHighCarb -> DiseaseSafetyItem(tag.emoji, "PCOS Care", FitVerdict.MODERATE, "Pair carbs with dal, egg, or salad.")
                    else -> DiseaseSafetyItem(tag.emoji, "PCOS Care", FitVerdict.GREAT, "Supports steady energy & hormone balance.")
                }
                HealthTag.VEG -> if (isMeatOrFish) {
                    DiseaseSafetyItem(tag.emoji, "Veg Only", FitVerdict.CAREFUL, "May contain meat or fish — skip or swap.")
                } else {
                    DiseaseSafetyItem(tag.emoji, "Veg Only", FitVerdict.GREAT, "Matches your vegetarian food choice.")
                }
                HealthTag.GLUTEN_FREE -> if (isGluten) {
                    DiseaseSafetyItem(tag.emoji, "No Gluten", FitVerdict.CAREFUL, "Likely contains wheat/gluten — avoid.")
                } else {
                    DiseaseSafetyItem(tag.emoji, "No Gluten", FitVerdict.GREAT, "No obvious wheat/gluten found.")
                }
                HealthTag.NUT_ALLERGY -> if (isNut) {
                    DiseaseSafetyItem(tag.emoji, "No Nuts", FitVerdict.CAREFUL, "Allergy warning — may contain nuts.")
                } else {
                    DiseaseSafetyItem(tag.emoji, "No Nuts", FitVerdict.GREAT, "Check sauce/garnish; no obvious nuts seen.")
                }
                HealthTag.DAIRY_FREE -> if (isDairy) {
                    DiseaseSafetyItem(tag.emoji, "No Milk", FitVerdict.CAREFUL, "Contains milk, cheese, butter, or ghee.")
                } else {
                    DiseaseSafetyItem(tag.emoji, "No Milk", FitVerdict.GREAT, "No obvious dairy seen — safe check.")
                }
                HealthTag.NONE -> DiseaseSafetyItem(tag.emoji, tag.label, FitVerdict.GREAT, "No limits set.")
            }
        }
    }

    fun buildInstantLocalSuggestion(
        food: ScannedFoodResult,
        profile: UserProfile,
        remainingCalories: Long
    ): ScannedFoodResult {
        val tags = HealthTag.safeParseList(profile.healthConditions)
        val skinGoals = SkinGoal.safeParseList(profile.skinGoals)
        val hairGoals = HairGoal.safeParseList(profile.hairGoals)
        val alerts = mutableListOf<String>()
        val issues = mutableListOf<String>()
        var verdict = when (food.healthRating) {
            HealthRating.GOOD -> FitVerdict.GREAT
            HealthRating.OK -> FitVerdict.MODERATE
            HealthRating.LIMIT -> FitVerdict.CAREFUL
        }

        val nameLower = food.name.lowercase()
        val cookLower = food.cookingNote.lowercase()
        val isFriedOrOily = "fried" in cookLower || "oily" in cookLower || food.fatG >= 15.0
        val isHighSugar = food.sugarG >= 12.0 || "sweet" in nameLower || "cake" in nameLower || "soda" in nameLower || "juice" in nameLower
        val isDairy = listOf("milk", "cheese", "butter", "cream", "yogurt", "paneer", "ghee").any { it in nameLower }
        val isSalty = listOf("pickle", "chips", "soup", "noodle", "burger", "pizza", "papad").any { it in nameLower }

        val diseaseChecks = evaluateDiseaseSafety(food, profile)
        diseaseChecks.forEach { check ->
            if (check.verdict == FitVerdict.CAREFUL) {
                alerts.add("${check.conditionLabel}: ${check.reason}")
                issues.add("${check.conditionLabel}: ${check.reason}")
                verdict = FitVerdict.CAREFUL
            } else if (check.verdict == FitVerdict.MODERATE) {
                alerts.add("${check.conditionLabel}: Eat small")
                issues.add("${check.conditionLabel}: ${check.reason}")
                if (verdict == FitVerdict.GREAT) verdict = FitVerdict.MODERATE
            }
        }

        if (HealthTag.THYROID in tags && isHighSugar) {
            issues.add("High sugar can cause sluggish energy.")
        }

        // Skin & hair wellness checks
        if (SkinGoal.ACNE_OILY in skinGoals && (isHighSugar || isFriedOrOily || isDairy)) {
            issues.add("Skin: Excess sugar, oil, or dairy may trigger breakouts.")
        }
        if (HairGoal.DANDRUFF in hairGoals && (isHighSugar || isFriedOrOily)) {
            issues.add("Hair: High sugar/oil can worsen oily scalp.")
        }
        if (SkinGoal.SENSITIVE_ECZEMA in skinGoals && (isFriedOrOily || "spicy" in nameLower)) {
            issues.add("Skin: Heavy spice or fried food may irritate sensitive skin.")
        }

        if (food.calories > remainingCalories && remainingCalories >= 0) {
            alerts.add("Over left today (${remainingCalories} cal left)")
            issues.add("Exceeds your remaining daily calorie goal.")
            if (verdict == FitVerdict.GREAT) verdict = FitVerdict.MODERATE
        }

        val skinHairBenefit = when {
            food.proteinG >= 12.0 -> "Protein supports stronger hair roots and skin repair."
            food.fiberG >= 4.0 || listOf("apple", "salad", "banana", "lentil", "oat").any { it in nameLower } ->
                "Fiber and vitamins help clearer, glowing skin."
            "fish" in nameLower || "nut" in nameLower ->
                "Healthy fats help keep skin soft and hair shiny."
            else -> if (food.healthRating == HealthRating.GOOD) "Whole food supports healthy skin and hair." else "Drink extra water to balance skin hydration."
        }

        val sleepNote = profile.sleepHours?.let {
            if (it < 6.5) "Aim for 7-8 hrs sleep tonight for better skin & energy." else null
        }
        val stressNote = if (StressLevel.safeParse(profile.stressLevel) == StressLevel.HIGH) {
            "Take 3 slow breaths and eat calmly to lower stress."
        } else null

        val lifestyleTip = when {
            stressNote != null -> stressNote
            sleepNote != null -> sleepNote
            isHighSugar -> "Drink 1 cup of water and take a 10-min walk after eating."
            isFriedOrOily -> "Eat fresh greens next meal and sip warm water."
            else -> "Walk 10 minutes after meals and sip water every hour."
        }

        val tip = when {
            alerts.isNotEmpty() -> "${alerts.first()}. Try a smaller half portion."
            profile.goalEnum() == GoalType.LOSE && food.calories >= 450 -> "Heavy for weight loss. Pair with salad."
            profile.goalEnum() == GoalType.GAIN && food.proteinG >= 18.0 -> "Great strength meal for building up!"
            food.healthRating == HealthRating.GOOD -> "Matches your daily goal well. Enjoy!"
            else -> food.simpleTip.ifBlank { "Eat slowly and drink water." }
        }

        val recipeSummary = food.recipeNote.ifBlank {
            val parts = mutableListOf<String>()
            if (food.portionLabel.isNotBlank()) parts.add(food.portionLabel)
            if (food.proteinG >= 8) parts.add("protein-rich")
            if (food.fiberG >= 4) parts.add("high fiber")
            if (food.sugarG >= 12) parts.add("high sugar")
            if (food.fatG >= 15) parts.add("higher oil/fat")
            if (isSalty) parts.add("higher salt")
            parts.joinToString(" • ")
        }

        val userWeight = profile.currentWeightKg ?: 70.0
        val walkMin = estimateWalkMinutesForCalories(food.calories, userWeight)
        val protectTips = buildHealthProtectionTips(food, profile)
        val burnPlan = buildBurnPlan(food.calories, userWeight)
        val exerciseTip = if (food.healthRating == HealthRating.LIMIT) {
            "Try ${burnPlan[0].minutes} min brisk walk or ${burnPlan[3].minutes} min home moves to burn this off."
        } else {
            "A quick 10–15 min walk after eating helps digestion and energy."
        }

        return food.copy(
            personalVerdict = verdict,
            personalSuggestion = tip,
            conditionAlerts = alerts.distinct().take(3),
            potentialIssues = issues.distinct().take(4),
            skinHairBenefit = skinHairBenefit,
            lifestyleTip = lifestyleTip,
            recipeNote = recipeSummary,
            aiBurnWalkMin = walkMin,
            protectHealthTips = protectTips,
            exerciseSuggestion = food.exerciseSuggestion.ifBlank { exerciseTip }
        )
    }

    fun formatProfileContextForAi(profile: UserProfile, remainingCalories: Long, eatenProteinG: Double): String {
        val tags = HealthTag.safeParseList(profile.healthConditions)
            .filter { it != HealthTag.NONE }
            .joinToString(", ") { "${it.label} (${it.ruleHint})" }
            .ifBlank { "No special diseases" }
        val skins = SkinGoal.safeParseList(profile.skinGoals)
            .filter { it != SkinGoal.NONE }
            .joinToString(", ") { "${it.label} (${it.ruleHint})" }
            .ifBlank { "No special skin issues" }
        val hairs = HairGoal.safeParseList(profile.hairGoals)
            .filter { it != HairGoal.NONE }
            .joinToString(", ") { "${it.label} (${it.ruleHint})" }
            .ifBlank { "No special hair issues" }
        val sexLabel = BiologicalSex.safeParse(profile.biologicalSex).label
        val actLabel = ActivityLevel.safeParse(profile.activityLevel).label
        val stressLabel = StressLevel.safeParse(profile.stressLevel).label
        val sleep = profile.sleepHours?.let { String.format(java.util.Locale.US, "%.1fh", it) } ?: "not set"
        val age = profile.ageYears?.toString() ?: "not set"
        val height = profile.heightCm?.let { "${it}cm" } ?: "not set"
        val curW = profile.currentWeightKg?.let { "${it.roundToInt()}kg" } ?: "not set"
        val tgtW = profile.targetWeightKg?.let { "${it.roundToInt()}kg" } ?: "not set"
        val proteinLeft = (profile.dailyProteinGoal - eatenProteinG.roundToInt()).coerceAtLeast(0)
        return "User wellness profile: $sexLabel, age $age, height $height, weight $curW (target $tgtW), " +
            "activity $actLabel, sleep $sleep, stress $stressLabel, goal ${profile.goalEnum().label}, " +
            "daily target ${profile.dailyCalorieGoal} kcal, remaining today $remainingCalories kcal, protein needed $proteinLeft g. " +
            "Disease/diet care: $tags. Skin care: $skins. Hair care: $hairs."
    }
}
