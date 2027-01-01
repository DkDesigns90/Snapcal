package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MealType(val label: String, val emoji: String) {
    BREAKFAST("Morning", "🌅"),
    LUNCH("Noon", "☀️"),
    DINNER("Night", "🌙"),
    SNACK("Snack", "🍎");

    companion object {
        fun safeParse(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: LUNCH

        fun guessForCurrentHour(): MealType {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when (hour) {
                in 5..10 -> BREAKFAST
                in 11..15 -> LUNCH
                in 16..22 -> DINNER
                else -> SNACK
            }
        }
    }
}

enum class HealthRating(val label: String, val emoji: String, val spokenLabel: String) {
    GOOD("Good", "😊", "Green, healthy food"),
    OK("Medium", "😐", "Yellow, eat medium amount"),
    LIMIT("Limit", "⚠️", "Red, eat a little");

    companion object {
        fun safeParse(raw: String?): HealthRating =
            entries.firstOrNull { it.name == raw } ?: OK
    }
}

enum class GoalType(val label: String, val subtitle: String, val emoji: String, val defaultKcal: Int) {
    LOSE("Lose", "Eat lighter", "⬇️", 1600),
    KEEP("Stay Fit", "Keep balance", "⚖️", 2000),
    GAIN("Build", "Eat stronger", "💪", 2500);

    companion object {
        fun safeParse(raw: String?): GoalType =
            entries.firstOrNull { it.name == raw } ?: KEEP
    }
}

enum class MealSource {
    SCAN, VOICE, QUICK;

    companion object {
        fun safeParse(raw: String?): MealSource =
            entries.firstOrNull { it.name == raw } ?: QUICK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Friend",
    val dailyCalorieGoal: Long = 2000L,
    val dailyWaterGoal: Long = 8L,
    val dailyProteinGoal: Long = 90L,
    val dailyCarbsGoal: Long = 220L,
    val dailyFatGoal: Long = 65L,
    val voiceReadoutEnabled: Boolean = true,
    val simpleModeEnabled: Boolean = true,
    val preferredGoal: String = GoalType.KEEP.name,
    val currentWeightKg: Double? = null,
    val targetWeightKg: Double? = null,
    val healthProfileCompleted: Boolean = false,
    val ageYears: Long? = null,
    val heightCm: Long? = null,
    val biologicalSex: String? = null,
    val activityLevel: String? = null,
    val healthConditions: List<String> = emptyList(),
    val skinGoals: List<String> = emptyList(),
    val hairGoals: List<String> = emptyList(),
    val sleepHours: Double? = null,
    val stressLevel: String? = null,
    val aiHealthSummary: String? = null,
    val aiLifestylePlan: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun goalEnum(): GoalType = GoalType.safeParse(preferredGoal)
    fun healthTags(): List<HealthTag> = HealthTag.safeParseList(healthConditions)
    fun skinGoalEnums(): List<SkinGoal> = SkinGoal.safeParseList(skinGoals)
    fun hairGoalEnums(): List<HairGoal> = HairGoal.safeParseList(hairGoals)
    fun stressLevelEnum(): StressLevel = StressLevel.safeParse(stressLevel)
}

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val mealType: String = MealType.LUNCH.name,
    val name: String = "",
    val simpleTip: String = "",
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val healthRating: String = HealthRating.OK.name,
    val portionLabel: String = "1 plate",
    val portionMultiplier: Double = 1.0,
    val source: String = MealSource.QUICK.name,
    val foodEmoji: String = "🍽️",
    val imageBase64: String? = null,
    val safetyVerdict: String? = null,
    val potentialIssues: List<String> = emptyList(),
    val skinHairBenefit: String? = null,
    val lifestyleTip: String? = null,
    val recipeNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mealTypeEnum(): MealType = MealType.safeParse(mealType)
    fun healthEnum(): HealthRating = HealthRating.safeParse(healthRating)
    fun sourceEnum(): MealSource = MealSource.safeParse(source)

    fun toScannedResult(): ScannedFoodResult = ScannedFoodResult(
        name = name,
        calories = calories.toInt().coerceIn(0, 5000),
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
        fiberG = fiberG,
        sugarG = sugarG,
        healthRating = healthEnum(),
        portionLabel = portionLabel,
        simpleTip = simpleTip,
        healthySwap = "",
        foodEmoji = foodEmoji,
        source = sourceEnum(),
        imageBase64 = imageBase64,
        personalVerdict = FitVerdict.safeParse(safetyVerdict),
        potentialIssues = potentialIssues,
        skinHairBenefit = skinHairBenefit.orEmpty(),
        lifestyleTip = lifestyleTip.orEmpty(),
        recipeNote = recipeNote.orEmpty()
    )
}

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val waterGlasses: Long = 0L,
    val walkMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteFood(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val healthRating: String = HealthRating.OK.name,
    val portionLabel: String = "1 serving",
    val foodEmoji: String = "🍲",
    val imageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun healthEnum(): HealthRating = HealthRating.safeParse(healthRating)
}

enum class ScanConfidence(val label: String, val dots: Int) {
    HIGH("Very sure", 3),
    MEDIUM("Good guess", 2),
    LOW("Check size", 1);

    companion object {
        fun safeParse(raw: String?): ScanConfidence =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: MEDIUM
    }
}

data class ScannedItemDetail(
    val name: String,
    val estimatedGrams: Int,
    val calories: Int,
    val cookingMethod: String,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0
)

data class CookingOilOption(
    val label: String,
    val emoji: String,
    val kcalDelta: Int,
    val fatDeltaG: Double,
    val spoonHint: String = ""
)

val COOKING_OIL_OPTIONS = listOf(
    CookingOilOption("Light", "🥗", -60, -6.5, "-1½ tsp"),
    CookingOilOption("Normal", "🍽️", 0, 0.0, "As shown"),
    CookingOilOption("Oily", "🍳", 120, 13.5, "+1 tbsp"),
)

data class BurnActivity(
    val emoji: String,
    val label: String,
    val minutes: Int,
    val detail: String
)

data class DiseaseSafetyItem(
    val emoji: String,
    val conditionLabel: String,
    val verdict: FitVerdict,
    val reason: String
)

data class ScannedFoodResult(
    val name: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val healthRating: HealthRating,
    val portionLabel: String,
    val simpleTip: String,
    val healthySwap: String,
    val foodEmoji: String,
    val source: MealSource,
    val estimatedGrams: Int = 0,
    val confidence: ScanConfidence = ScanConfidence.MEDIUM,
    val cookingNote: String = "",
    val items: List<ScannedItemDetail> = emptyList(),
    val imageBase64: String? = null,
    val personalVerdict: FitVerdict = FitVerdict.MODERATE,
    val personalSuggestion: String = "",
    val conditionAlerts: List<String> = emptyList(),
    val potentialIssues: List<String> = emptyList(),
    val skinHairBenefit: String = "",
    val lifestyleTip: String = "",
    val recipeNote: String = "",
    val aiBurnWalkMin: Int = 0,
    val protectHealthTips: List<String> = emptyList(),
    val exerciseSuggestion: String = "",
    val hiddenOilTsp: Double = 0.0,
    val accuracyScore: Int = 0,
    val calorieRangeLow: Int = 0,
    val calorieRangeHigh: Int = 0
)

data class PortionOption(val label: String, val handHint: String, val multiplier: Double)

val PORTION_OPTIONS = listOf(
    PortionOption("Half", "½", 0.5),
    PortionOption("Normal", "1×", 1.0),
    PortionOption("Big", "1½×", 1.5),
    PortionOption("Double", "2×", 2.0),
)

data class QuickFoodPreset(
    val name: String,
    val emoji: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val healthRating: HealthRating,
    val portionLabel: String,
    val simpleTip: String
)

val QUICK_FOOD_PRESETS = listOf(
    QuickFoodPreset("Apple", "🍎", 95, 0.5, 25.0, 0.3, 4.4, 19.0, HealthRating.GOOD, "1 fist", "Fresh fruit gives clean energy."),
    QuickFoodPreset("Banana", "🍌", 105, 1.3, 27.0, 0.4, 3.1, 14.0, HealthRating.GOOD, "1 medium", "Great quick energy before walking."),
    QuickFoodPreset("Boiled Eggs", "🥚", 155, 12.6, 1.1, 10.6, 0.0, 0.6, HealthRating.GOOD, "2 eggs", "Strong protein keeps you full."),
    QuickFoodPreset("Rice Bowl", "🍚", 240, 4.5, 53.0, 0.4, 0.8, 0.1, HealthRating.OK, "1 bowl (2 fists)", "Add greens and beans for balance."),
    QuickFoodPreset("Flatbread", "🫓", 180, 5.5, 34.0, 2.5, 3.5, 1.0, HealthRating.OK, "2 pieces", "Pair with vegetables or lentils."),
    QuickFoodPreset("Milk Glass", "🥛", 150, 8.0, 12.0, 8.0, 0.0, 12.0, HealthRating.GOOD, "1 cup", "Good for strong bones."),
    QuickFoodPreset("Chicken", "🍗", 260, 32.0, 0.0, 14.0, 0.0, 0.0, HealthRating.GOOD, "1 palm", "High protein for muscles."),
    QuickFoodPreset("Fish Plate", "🐟", 220, 28.0, 0.0, 11.0, 0.0, 0.0, HealthRating.GOOD, "1 palm", "Heart-healthy protein."),
    QuickFoodPreset("Lentils Dal", "🍲", 210, 12.0, 32.0, 3.8, 8.0, 2.0, HealthRating.GOOD, "1 cup", "Full of fiber and strength."),
    QuickFoodPreset("Fresh Salad", "🥗", 110, 3.0, 14.0, 5.0, 5.0, 4.0, HealthRating.GOOD, "2 fists", "Light and very healthy."),
    QuickFoodPreset("Sweet Tea", "☕", 110, 2.0, 18.0, 3.0, 0.0, 16.0, HealthRating.LIMIT, "1 cup", "Try less sugar next time."),
    QuickFoodPreset("Sweet Cake", "🍰", 360, 4.0, 48.0, 17.0, 1.0, 32.0, HealthRating.LIMIT, "1 slice", "Save sweets for small treats."),
    QuickFoodPreset("Oats Bowl", "🥣", 210, 7.0, 36.0, 4.0, 5.0, 2.0, HealthRating.GOOD, "1 bowl", "Keeps your stomach full for hours."),
    QuickFoodPreset("Plain Yogurt", "🫙", 120, 8.0, 9.0, 5.0, 0.0, 7.0, HealthRating.GOOD, "1 cup", "Cool and gentle for your stomach."),
    QuickFoodPreset("Mixed Nuts", "🥜", 170, 5.0, 6.0, 15.0, 2.5, 1.5, HealthRating.OK, "1 small handful", "Healthy fats; keep portion small."),
    QuickFoodPreset("Boiled Potato", "🥔", 130, 3.0, 30.0, 0.2, 3.0, 1.5, HealthRating.OK, "1 medium", "Better boiled than deep fried."),
    QuickFoodPreset("Fruit Juice", "🧃", 140, 1.0, 33.0, 0.2, 0.5, 29.0, HealthRating.LIMIT, "1 glass", "Whole fruit has more fiber."),
    QuickFoodPreset("Sweet Soda", "🥤", 150, 0.0, 39.0, 0.0, 0.0, 39.0, HealthRating.LIMIT, "1 can", "Water is a much healthier choice."),
)

fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun shiftDateKey(dateKey: String, daysDelta: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = try { sdf.parse(dateKey) } catch (_: Exception) { Date() } ?: Date()
    val cal = Calendar.getInstance().apply {
        time = parsed
        add(Calendar.DAY_OF_YEAR, daysDelta)
    }
    return sdf.format(cal.time)
}

fun last7DateKeys(anchorDateKey: String): List<String> =
    (-6..0).map { offset -> shiftDateKey(anchorDateKey, offset) }

fun friendlyDateLabel(dateKey: String): String {
    val today = todayDateKey()
    if (dateKey == today) return "Today"
    if (dateKey == shiftDateKey(today, -1)) return "Yesterday"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val out = SimpleDateFormat("EEE, MMM d", Locale.US)
    return try {
        val date = sdf.parse(dateKey)
        if (date != null) out.format(date) else dateKey
    } catch (_: Exception) {
        dateKey
    }
}

fun shortDayLabel(dateKey: String): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val out = SimpleDateFormat("EEE", Locale.US)
    return try {
        val date = sdf.parse(dateKey)
        if (date != null) out.format(date).take(2) else "?"
    } catch (_: Exception) {
        "?"
    }
}
