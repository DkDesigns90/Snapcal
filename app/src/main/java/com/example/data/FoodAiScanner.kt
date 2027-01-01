package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FoodAiScanner"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val INFERENCE_MAX_SIDE = 896
private const val INFERENCE_MAX_SIDE_BATTERY_SAVER = 640

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FoodAiScanner {

    private val itemDetailSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Single visible or recipe ingredient name"),
            "estimatedGrams" to Schema.integer(description = "Realistic cooked edible weight of this single ingredient in grams"),
            "calories" to Schema.integer(description = "Calories for this single ingredient only (matches P*4 + C*4 + F*9)"),
            "cookingMethod" to Schema.string(description = "Short label like 'grilled', 'boiled', 'fried', 'raw', 'steamed', 'sauteed', 'baked'"),
            "proteinG" to Schema.double(description = "Protein in grams for this ingredient"),
            "carbsG" to Schema.double(description = "Carbohydrates in grams for this ingredient"),
            "fatG" to Schema.double(description = "Fat in grams for this ingredient")
        )
    )

    private val foodSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Simple everyday food name, max 4 words"),
            "estimatedGrams" to Schema.integer(description = "Total estimated edible cooked weight in grams equal to sum of items"),
            "calories" to Schema.integer(description = "Total estimated kcal strictly equal to sum of component items plus hidden cooking oil/sauces"),
            "hiddenOilTsp" to Schema.double(description = "Estimated teaspoons of cooking oil, ghee, butter, mayo, or creamy dressing NOT listed separately (1 tsp = 40 kcal / 4.5g fat; 0 if raw/boiled/steamed dry)"),
            "proteinG" to Schema.double(description = "Total protein in grams equal to sum of items"),
            "carbsG" to Schema.double(description = "Total carbohydrates in grams equal to sum of items"),
            "fatG" to Schema.double(description = "Total fat in grams including hidden cooking oil"),
            "fiberG" to Schema.double(description = "Total fiber in grams"),
            "sugarG" to Schema.double(description = "Total sugar in grams"),
            "healthRating" to Schema.enumeration(
                values = listOf("GOOD", "OK", "LIMIT"),
                description = "GOOD for whole nutrient-dense food, OK for balanced moderate meal, LIMIT for deep-fried/sugary/heavy fat"
            ),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "HIGH if plate is clear and common food, MEDIUM if some hidden oil/sauce, LOW if blurry or heavily mixed"
            ),
            "cookingNote" to Schema.string(description = "Short note on oil/sauce/cooking method"),
            "portionLabel" to Schema.string(description = "Visual hand comparison like '1 bowl (2 fists)' or '1 palm'"),
            "simpleTip" to Schema.string(description = "Warm, easy-to-speak advice under 12 words using simple everyday words"),
            "healthySwap" to Schema.string(description = "Practical healthier swap or add-on under 10 words"),
            "foodEmoji" to Schema.string(description = "Single matching food emoji"),
            "personalVerdict" to Schema.enumeration(
                values = listOf("GREAT", "MODERATE", "CAREFUL"),
                description = "How well this food fits THIS user's personal health conditions, goal, and remaining calories"
            ),
            "personalSuggestion" to Schema.string(
                description = "Short warm personalized suggestion under 18 words using simple everyday words tailored to THIS user's health profile"
            ),
            "conditionAlerts" to Schema.array(
                items = Schema.string(),
                description = "0 to 2 very short alerts if this food clashes with the user's health conditions, allergy, diet, or remaining calories"
            ),
            "potentialIssues" to Schema.array(
                items = Schema.string(),
                description = "0 to 4 very short everyday-language risks showing which disease, skin, or hair problem this food may worsen (e.g. 'May spike sugar', 'Oil/sugar can trigger acne')"
            ),
            "skinHairBenefit" to Schema.string(
                description = "One short line (under 14 words) explaining how this food supports skin or hair wellness"
            ),
            "lifestyleTip" to Schema.string(
                description = "One short healthy lifestyle habit to follow with this meal (water, walk, sleep, stress)"
            ),
            "recipeNote" to Schema.string(
                description = "Concise detected recipe & hidden ingredient breakdown (oil, salt, sugar, dairy, spices, gluten, nuts)"
            ),
            "burnWalkMinutes" to Schema.integer(
                description = "Approximate brisk walking minutes to burn this meal's calories"
            ),
            "protectHealthTips" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 very short practical steps to protect your health when eating this specific food (even if unhealthy), e.g. 'Drink water after', 'Blot extra oil', 'Eat salad first', 'Wait 2 hrs before sleep'"
            ),
            "exerciseSuggestion" to Schema.string(
                description = "One short practical exercise plan under 14 words to burn unhealthy or extra calories from this food"
            ),
            "items" to Schema.array(
                items = itemDetailSchema,
                description = "Breakdown of every visible food item on the plate including visible sauces/oils (1 to 6 items)"
            )
        )
    )

    private val mealIdeaSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Simple everyday meal name, max 4 words"),
            "emoji" to Schema.string(description = "Single food emoji"),
            "estimatedKcal" to Schema.integer(description = "Realistic meal calories"),
            "whyGood" to Schema.string(description = "Short reason why good for THIS user, under 10 words"),
            "portionHint" to Schema.string(description = "Easy hand size like '1 bowl' or '1 palm'")
        )
    )

    private val coachSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Friendly encouraging headline under 8 words"),
            "dailyTip" to Schema.string(description = "One simple actionable food tip tailored to user's health profile, under 16 words"),
            "waterTip" to Schema.string(description = "Short water advice under 12 words"),
            "walkTip" to Schema.string(description = "Short walking advice under 12 words"),
            "avoidTip" to Schema.string(description = "One food type to limit today based on health needs, under 12 words"),
            "mealIdeas" to Schema.array(
                items = mealIdeaSchema,
                description = "Exactly 3 simple everyday next meal ideas fitting remaining calories and dietary rules"
            )
        )
    )

    private fun buildFoodConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = foodSchema
        temperature = 0.1f
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun buildCoachConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coachSchema
        temperature = 0.35f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun buildTextConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.35f
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryFoodModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildFoodConfig(ThinkingLevel.LOW))
    }
    private val fallbackFoodModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildFoodConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildCoachConfig(ThinkingLevel.MINIMAL))
    }
    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildCoachConfig(ThinkingLevel.LOW))
    }

    private val primarySummaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildTextConfig(ThinkingLevel.MINIMAL))
    }
    private val fallbackSummaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildTextConfig(ThinkingLevel.LOW))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> String
    ): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        profile: UserProfile,
        remainingCalories: Long,
        eatenProteinG: Double,
        batterySaver: Boolean = false,
        onStageChanged: (String) -> Unit = {}
    ): Result<ScannedFoodResult> {
        return try {
            onStageChanged("Preparing photo...")
            val maxSide = if (batterySaver) INFERENCE_MAX_SIDE_BATTERY_SAVER else INFERENCE_MAX_SIDE
            val scaledBitmap = withContext(Dispatchers.Default) {
                MealImageCodec.scaleDown(bitmap, maxSide)
            }
            onStageChanged("Checking recipe & safety...")
            val mealTimeHint = MealType.guessForCurrentHour().label
            val healthContext = HealthCalculator.formatProfileContextForAi(profile, remainingCalories, eatenProteinG)
            val prompt = content {
                image(scaledBitmap)
                text(
                    "High-precision registered dietitian & recipe calorie analyst inspecting this $mealTimeHint food photo. " +
                        "Step 1: Estimate plate/bowl size using visual cues (standard dinner plate 26cm, side plate 20cm, cup/katori 150–200ml, spoon 15ml). " +
                        "Step 2: Break the recipe down into EVERY ingredient in 'items' (include carbs, protein, vegetables, gravies, cheese, nuts, sauces, batter, dressing) with realistic COOKED edible grams, calories, proteinG, carbsG, fatG, and cookingMethod. " +
                        "Step 3: Explicitly estimate 'hiddenOilTsp' (teaspoons of cooking oil/ghee/butter absorbed during frying, tadka, sautéing, or creamy sauces; 1 tsp = 40 kcal / 4.5g fat). Put full ingredient/hidden-fat/salt/sugar/allergen breakdown in 'recipeNote'. " +
                        "Step 4: Double-check exact math: sum(items.grams) == estimatedGrams, sum(items.proteinG) == proteinG, sum(items.carbsG) == carbsG, sum(items.fatG) + hiddenOilTsp*4.5 ≈ fatG, and Atwater check (proteinG*4 + (carbsG-fiberG)*4 + fiberG*2 + fatG*9 ≈ calories). " +
                        "Step 5: Check safety specifically against EVERY pre-existing disease/condition, allergy, diet, skin goal, hair goal, sleep, and stress in THIS user's profile and state clearly if safe or not. " +
                        "Fill 'personalVerdict', 'personalSuggestion', 'conditionAlerts', 'potentialIssues', 'protectHealthTips', 'exerciseSuggestion', 'skinHairBenefit', 'lifestyleTip', and 'burnWalkMinutes'. " +
                        "$healthContext " +
                        "Use simple everyday words easy for everyone to understand. General wellness guidance only, not medical advice."
                )
            }
            var firstChunkReceived = false
            val jsonString = runWithFallback(primaryFoodModel, fallbackFoodModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        if (!firstChunkReceived) {
                            firstChunkReceived = true
                            onStageChanged("Building your suggestion...")
                        }
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Could not read food from photo. Try bright light."))
            }
            Result.success(parseFoodJson(jsonString, MealSource.SCAN, profile.currentWeightKg ?: 70.0))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Food photo scan timed out", e)
            Result.failure(Exception("Scanning took too long. Check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Food photo scan failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Could not scan food. Please try again."))
        }
    }

    suspend fun analyzeSpokenMeal(
        spokenText: String,
        profile: UserProfile,
        remainingCalories: Long,
        eatenProteinG: Double,
        onStageChanged: (String) -> Unit = {}
    ): Result<ScannedFoodResult> {
        return try {
            val clean = spokenText.trim()
            if (clean.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please speak what you ate first."))
            }
            onStageChanged("Checking \"$clean\" for you...")
            val healthContext = HealthCalculator.formatProfileContextForAi(profile, remainingCalories, eatenProteinG)
            val prompt =
                "High-precision registered dietitian & recipe nutrition calculation for: \"$clean\". " +
                    "Break down every ingredient/component in 'items' using standard cooked household weights (1 katori/bowl dal/curry ~180g, 1 cup cooked rice ~160g, 1 medium chapati/roti ~40g, 1 boiled egg ~50g, 1 tbsp oil/ghee ~14g / 120 kcal) with exact calories, proteinG, carbsG, fatG, and cookingMethod. " +
                    "Estimate 'hiddenOilTsp' (teaspoons of cooking oil/ghee/butter used in home/restaurant prep, 1 tsp = 40 kcal / 4.5g fat) and summarize hidden oil/salt/sugar/dairy/gluten/spices in 'recipeNote'. " +
                    "Double-check exact math: sum(items.grams) == estimatedGrams, sum(items.calories) + hiddenOilTsp*40 ≈ calories, and Atwater check (proteinG*4 + (carbsG-fiberG)*4 + fiberG*2 + fatG*9 ≈ calories). " +
                    "Check safety for EVERY pre-existing disease/condition, allergy, diet, skin goal, hair goal, sleep, and stress in THIS user's profile and state clearly if safe or not. " +
                    "Fill 'personalVerdict', 'personalSuggestion', 'conditionAlerts', 'potentialIssues', 'protectHealthTips', 'exerciseSuggestion', 'skinHairBenefit', 'lifestyleTip', and 'burnWalkMinutes'. " +
                    "$healthContext " +
                    "Use simple everyday words; general wellness guidance only, not medical advice."

            var firstChunkReceived = false
            val jsonString = runWithFallback(primaryFoodModel, fallbackFoodModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        if (!firstChunkReceived) {
                            firstChunkReceived = true
                            onStageChanged("Building your suggestion...")
                        }
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Could not understand that meal. Please try again."))
            }
            Result.success(parseFoodJson(jsonString, MealSource.VOICE, profile.currentWeightKg ?: 70.0))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice meal scan timed out", e)
            Result.failure(Exception("Taking too long. Check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice meal scan failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Could not check that food. Try again."))
        }
    }

    suspend fun generateHealthProfileSummary(profile: UserProfile): Result<String> {
        return try {
            val healthContext = HealthCalculator.formatProfileContextForAi(
                profile = profile,
                remainingCalories = profile.dailyCalorieGoal,
                eatenProteinG = 0.0
            )
            val prompt =
                "Write a warm, very simple 2-sentence daily food & wellness tip (under 220 characters total, no markdown, no bullets) " +
                    "for someone who may not read complex words. Mention one clear habit matching their health needs and goal. " +
                    "Non-medical general wellness only. $healthContext"

            val summary = runWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }.trim().replace("\n", " ").take(380)

            if (summary.isBlank()) {
                Result.failure(IllegalStateException("Empty AI summary."))
            } else {
                Result.success(summary)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Health summary timed out", e)
            Result.failure(Exception("AI tip timed out. You can refresh it anytime."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Health summary failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Could not generate your health tip."))
        }
    }

    suspend fun generateHealthCoachPlan(
        profile: UserProfile,
        eatenCalories: Long,
        remainingCalories: Long,
        eatenProteinG: Double,
        waterGlasses: Long,
        walkMinutes: Long,
        recentMealNames: List<String>
    ): Result<AiHealthAdvice> {
        return try {
            val healthContext = HealthCalculator.formatProfileContextForAi(profile, remainingCalories, eatenProteinG)
            val mealsStr = recentMealNames.take(5).joinToString(", ").ifBlank { "none logged yet" }
            val prompt =
                "Friendly wellness nutrition coach speaking in very simple everyday English (easy for all literacy levels). " +
                    "$healthContext Today eaten: $eatenCalories kcal ($mealsStr), water: $waterGlasses/${profile.dailyWaterGoal} cups, " +
                    "walk: $walkMinutes minutes. Give a warm headline, one dailyTip, waterTip, walkTip, avoidTip, " +
                    "and exactly 3 affordable everyday home-style next meal ideas that strictly obey their health needs, allergies, " +
                    "diet (e.g., Veg Only = zero meat/fish), and fit remaining calories (~$remainingCalories kcal). " +
                    "General wellness guidance only, not medical advice."

            val jsonString = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI coach returned an empty response."))
            }
            Result.success(parseCoachJson(jsonString))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI coach timed out", e)
            Result.failure(Exception("AI coach took too long. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI coach failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Could not load AI suggestion."))
        }
    }

    private fun parseFoodJson(jsonString: String, source: MealSource, userWeightKg: Double = 70.0): ScannedFoodResult {
        val json = JSONObject(jsonString)
        val parsedItems = mutableListOf<ScannedItemDetail>()
        val itemsArr = json.optJSONArray("items")
        if (itemsArr != null) {
            for (i in 0 until minOf(itemsArr.length(), 10)) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val itemName = obj.optString("name", "").trim()
                if (itemName.isNotEmpty()) {
                    parsedItems.add(
                        ScannedItemDetail(
                            name = itemName,
                            estimatedGrams = obj.optInt("estimatedGrams", 0).coerceIn(0, 2000),
                            calories = obj.optInt("calories", 0).coerceIn(0, 3000),
                            cookingMethod = obj.optString("cookingMethod", "").trim(),
                            proteinG = obj.optDouble("proteinG", 0.0).coerceIn(0.0, 250.0),
                            carbsG = obj.optDouble("carbsG", 0.0).coerceIn(0.0, 350.0),
                            fatG = obj.optDouble("fatG", 0.0).coerceIn(0.0, 200.0)
                        )
                    )
                }
            }
        }

        val rawKcal = json.optInt("calories", 200).coerceIn(0, 5000)
        val rawProtein = json.optDouble("proteinG", 0.0)
        val rawCarbs = json.optDouble("carbsG", 0.0)
        val rawFat = json.optDouble("fatG", 0.0)
        val rawFiber = json.optDouble("fiberG", 0.0)
        val rawSugar = json.optDouble("sugarG", 0.0)
        val rawHiddenOilTsp = json.optDouble("hiddenOilTsp", 0.0)
        val rawGrams = json.optInt("estimatedGrams", 0)
        val rawConfidence = ScanConfidence.safeParse(json.optString("confidence", "MEDIUM"))

        val calibrated = NutritionAccuracyEngine.calibrate(
            rawCalories = rawKcal,
            proteinG = rawProtein,
            carbsG = rawCarbs,
            fatG = rawFat,
            fiberG = rawFiber,
            items = parsedItems,
            reportedGrams = rawGrams,
            reportedConfidence = rawConfidence,
            sugarG = rawSugar,
            hiddenOilTsp = rawHiddenOilTsp
        )

        val alertsList = mutableListOf<String>()
        val alertsArr = json.optJSONArray("conditionAlerts")
        if (alertsArr != null) {
            for (i in 0 until minOf(alertsArr.length(), 3)) {
                val a = alertsArr.optString(i, "").trim()
                if (a.isNotEmpty()) alertsList.add(a)
            }
        }

        val issuesList = mutableListOf<String>()
        val issuesArr = json.optJSONArray("potentialIssues")
        if (issuesArr != null) {
            for (i in 0 until minOf(issuesArr.length(), 5)) {
                val item = issuesArr.optString(i, "").trim()
                if (item.isNotEmpty()) issuesList.add(item)
            }
        }

        val protectList = mutableListOf<String>()
        val protectArr = json.optJSONArray("protectHealthTips")
        if (protectArr != null) {
            for (i in 0 until minOf(protectArr.length(), 4)) {
                val tip = protectArr.optString(i, "").trim()
                if (tip.isNotEmpty()) protectList.add(tip)
            }
        }

        val walkMin = json.optInt("burnWalkMinutes", 0).takeIf { it > 0 }
            ?: HealthCalculator.estimateWalkMinutesForCalories(calibrated.calories, userWeightKg)

        return ScannedFoodResult(
            name = json.optString("name", "Food").trim().ifBlank { "Food" },
            calories = calibrated.calories,
            proteinG = calibrated.proteinG,
            carbsG = calibrated.carbsG,
            fatG = calibrated.fatG,
            fiberG = calibrated.fiberG,
            sugarG = calibrated.sugarG,
            healthRating = HealthRating.safeParse(json.optString("healthRating", "OK")),
            portionLabel = json.optString("portionLabel", "1 plate").trim().ifBlank { "1 plate" },
            simpleTip = json.optString("simpleTip", "Enjoy your meal slowly.").trim(),
            healthySwap = json.optString("healthySwap", "Drink water with your meal.").trim(),
            foodEmoji = json.optString("foodEmoji", "🍽️").trim().ifBlank { "🍽️" },
            source = source,
            estimatedGrams = calibrated.estimatedGrams,
            confidence = calibrated.confidenceBoost,
            cookingNote = listOf(json.optString("cookingNote", "").trim(), calibrated.accuracyBadge)
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            items = parsedItems,
            personalVerdict = FitVerdict.safeParse(json.optString("personalVerdict", "MODERATE")),
            personalSuggestion = json.optString("personalSuggestion", "").trim(),
            conditionAlerts = alertsList,
            potentialIssues = issuesList,
            skinHairBenefit = json.optString("skinHairBenefit", "").trim(),
            lifestyleTip = json.optString("lifestyleTip", "").trim(),
            recipeNote = json.optString("recipeNote", "").trim(),
            aiBurnWalkMin = walkMin.coerceIn(0, 300),
            protectHealthTips = protectList,
            exerciseSuggestion = json.optString("exerciseSuggestion", "").trim(),
            hiddenOilTsp = calibrated.hiddenOilTsp,
            accuracyScore = calibrated.accuracyScore,
            calorieRangeLow = calibrated.calorieRangeLow,
            calorieRangeHigh = calibrated.calorieRangeHigh
        )
    }

    private fun parseCoachJson(jsonString: String): AiHealthAdvice {
        val json = JSONObject(jsonString)
        val ideas = mutableListOf<AiMealIdea>()
        val ideasArr = json.optJSONArray("mealIdeas")
        if (ideasArr != null) {
            for (i in 0 until minOf(ideasArr.length(), 4)) {
                val obj = ideasArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isNotEmpty()) {
                    ideas.add(
                        AiMealIdea(
                            title = title,
                            emoji = obj.optString("emoji", "🥗").trim().ifBlank { "🥗" },
                            estimatedKcal = obj.optInt("estimatedKcal", 250).coerceIn(20, 2000),
                            whyGood = obj.optString("whyGood", "Fits your goal").trim(),
                            portionHint = obj.optString("portionHint", "1 bowl").trim()
                        )
                    )
                }
            }
        }
        return AiHealthAdvice(
            headline = json.optString("headline", "Your Smart Plan").trim(),
            dailyTip = json.optString("dailyTip", "").trim(),
            waterTip = json.optString("waterTip", "").trim(),
            walkTip = json.optString("walkTip", "").trim(),
            avoidTip = json.optString("avoidTip", "").trim(),
            mealIdeas = ideas
        )
    }
}
