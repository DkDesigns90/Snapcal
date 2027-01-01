package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLevel
import com.example.data.AiHealthAdvice
import com.example.data.BiologicalSex
import com.example.data.DailyLog
import com.example.data.FavoriteFood
import com.example.data.FoodAiScanner
import com.example.data.GoalType
import com.example.data.HealthCalculator
import com.example.data.HealthRating
import com.example.data.HealthTag
import com.example.data.MealEntry
import com.example.data.MealImageCodec
import com.example.data.MealSource
import com.example.data.MealType
import com.example.data.NutritionRepository
import com.example.data.QuickFoodPreset
import com.example.data.ScannedFoodResult
import com.example.data.SkinGoal
import com.example.data.HairGoal
import com.example.data.StressLevel
import com.example.data.UserProfile
import com.example.data.last7DateKeys
import com.example.data.shiftDateKey
import com.example.data.todayDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(val message: String) : ScanUiState
    data class ResultReady(val result: ScannedFoodResult, val previewBitmap: Bitmap? = null) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Loading : AiCoachUiState
    data class Ready(val advice: AiHealthAdvice) : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

data class DayBarData(
    val dateKey: String,
    val calories: Long,
    val waterGlasses: Long
)

data class SnapCalSnapshot(
    val profile: UserProfile,
    val selectedDateKey: String,
    val dayMeals: List<MealEntry>,
    val dayLog: DailyLog,
    val last7Days: List<DayBarData>,
    val favorites: List<FavoriteFood>,
    val streakDays: Int,
    val goodCount7d: Int,
    val okCount7d: Int,
    val limitCount7d: Int,
    val avgWater7d: Double,
    val profileLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val eatenCalories: Long get() = dayMeals.sumOf { it.calories }
    val proteinG: Double get() = dayMeals.sumOf { it.proteinG }
    val carbsG: Double get() = dayMeals.sumOf { it.carbsG }
    val fatG: Double get() = dayMeals.sumOf { it.fatG }
    val remainingCalories: Long get() = profile.dailyCalorieGoal - eatenCalories
}

private const val TAG = "SnapCalVM"
private const val STOP_TIMEOUT_MS = 5000L

class SnapCalViewModel(
    private val repository: NutritionRepository,
    private val aiScanner: FoodAiScanner,
    val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _undoPromptEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val undoPromptEvent: SharedFlow<String> = _undoPromptEvent.asSharedFlow()

    private val _speakEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val speakEvent: SharedFlow<String> = _speakEvent.asSharedFlow()

    private var lastDeletedMeal: MealEntry? = null

    private val _coachState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val coachState: StateFlow<AiCoachUiState> = _coachState.asStateFlow()

    private val _isSavingHealthProfile = MutableStateFlow(false)
    val isSavingHealthProfile: StateFlow<Boolean> = _isSavingHealthProfile.asStateFlow()

    private val _profileLoaded = MutableStateFlow(false)
    private val _streamError = MutableStateFlow<String?>(null)

    private fun unwrapFirestoreError(error: Throwable, label: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error ($label)", root)
        return root.message ?: "Connection issue while loading $label"
    }

    private val ensureProfileStarted = AtomicBoolean(false)

    private val profileFlow: StateFlow<UserProfile> = repository.observeProfile(currentUserId)
        .onEach { existing ->
            _profileLoaded.value = true
            if (existing == null && ensureProfileStarted.compareAndSet(false, true)) {
                viewModelScope.launch {
                    val res = repository.ensureProfileExists(currentUserId, initialDisplayName)
                    res.onFailure {
                        ensureProfileStarted.set(false)
                        _toastEvent.tryEmit(it.localizedMessage ?: "Could not load your goals.")
                    }
                }
            }
        }
        .map { it ?: UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Friend") }
        .catch { err ->
            _streamError.value = unwrapFirestoreError(err, "profile")
            _profileLoaded.value = true
            emit(UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Friend"))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Friend")
        )

    private val mealsFlow: StateFlow<List<MealEntry>> = repository.observeAllMeals(currentUserId)
        .catch { err ->
            _streamError.value = unwrapFirestoreError(err, "meals")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val dailyLogsFlow: StateFlow<List<DailyLog>> = repository.observeDailyLogs(currentUserId)
        .catch { err ->
            _streamError.value = unwrapFirestoreError(err, "daily logs")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val favoritesFlow: StateFlow<List<FavoriteFood>> = repository.observeFavorites(currentUserId)
        .catch { err ->
            _streamError.value = unwrapFirestoreError(err, "favorites")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val dashboardState: StateFlow<SnapCalSnapshot> = combine(
        profileFlow,
        _selectedDateKey,
        mealsFlow,
        dailyLogsFlow,
        favoritesFlow
    ) { profile, dateKey, allMeals, allLogs, favorites ->
        val todayKey = todayDateKey()
        val mealsByDate = allMeals.groupBy { it.dateKey }
        val logsByDate = allLogs.associateBy { it.dateKey }

        val dayMeals = mealsByDate[dateKey]
            ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
            .orEmpty()

        val dayLog = logsByDate[dateKey]
            ?: DailyLog(userId = currentUserId, dateKey = dateKey)

        val weekKeys = last7DateKeys(todayKey)
        val weekBars = weekKeys.map { dk ->
            val kcal = mealsByDate[dk]?.sumOf { it.calories } ?: 0L
            val water = logsByDate[dk]?.waterGlasses ?: 0L
            DayBarData(dateKey = dk, calories = kcal, waterGlasses = water)
        }

        var goodCount = 0
        var okCount = 0
        var limitCount = 0
        for (dk in weekKeys) {
            val dayList = mealsByDate[dk] ?: continue
            for (meal in dayList) {
                when (meal.healthEnum()) {
                    HealthRating.GOOD -> goodCount++
                    HealthRating.OK -> okCount++
                    HealthRating.LIMIT -> limitCount++
                }
            }
        }

        val loggedDays = mealsByDate.keys
        var streak = 0
        var cursor = todayKey
        while (cursor in loggedDays && streak < 365) {
            streak++
            cursor = shiftDateKey(cursor, -1)
        }
        if (streak == 0) {
            cursor = shiftDateKey(todayKey, -1)
            while (cursor in loggedDays && streak < 365) {
                streak++
                cursor = shiftDateKey(cursor, -1)
            }
        }

        var activeWaterSum = 0L
        var activeWaterCount = 0
        for (bar in weekBars) {
            if (bar.waterGlasses > 0L) {
                activeWaterSum += bar.waterGlasses
                activeWaterCount++
            }
        }
        val avgWater = if (activeWaterCount == 0) 0.0 else activeWaterSum.toDouble() / activeWaterCount

        SnapCalSnapshot(
            profile = profile,
            selectedDateKey = dateKey,
            dayMeals = dayMeals,
            dayLog = dayLog,
            last7Days = weekBars,
            favorites = favorites.sortedByDescending { it.createdAt?.seconds ?: 0L },
            streakDays = streak,
            goodCount7d = goodCount,
            okCount7d = okCount,
            limitCount7d = limitCount,
            avgWater7d = avgWater,
            profileLoaded = _profileLoaded.value,
            errorMessage = _streamError.value
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            SnapCalSnapshot(
                profile = UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Friend"),
                selectedDateKey = todayDateKey(),
                dayMeals = emptyList(),
                dayLog = DailyLog(userId = currentUserId, dateKey = todayDateKey()),
                last7Days = last7DateKeys(todayDateKey()).map { DayBarData(it, 0L, 0L) },
                favorites = emptyList(),
                streakDays = 0,
                goodCount7d = 0,
                okCount7d = 0,
                limitCount7d = 0,
                avgWater7d = 0.0,
                isLoading = true
            )
        )

    fun clearError() {
        _streamError.value = null
    }

    fun goToPreviousDay() {
        _selectedDateKey.value = shiftDateKey(_selectedDateKey.value, -1)
    }

    fun goToNextDay() {
        val next = shiftDateKey(_selectedDateKey.value, 1)
        if (next <= todayDateKey()) {
            _selectedDateKey.value = next
        }
    }

    fun scanFoodBitmap(bitmap: Bitmap, batterySaver: Boolean = false) {
        viewModelScope.launch {
            val snap = dashboardState.value
            _scanState.value = ScanUiState.Analyzing("Preparing photo...")
            val thumbDeferred = async { MealImageCodec.encodeThumbnailAsync(bitmap) }
            val result = aiScanner.analyzeFoodImage(
                bitmap = bitmap,
                profile = snap.profile,
                remainingCalories = snap.remainingCalories,
                eatenProteinG = snap.proteinG,
                batterySaver = batterySaver
            ) { stage ->
                if (_scanState.value is ScanUiState.Analyzing) {
                    _scanState.value = ScanUiState.Analyzing(stage)
                }
            }
            result.fold(
                onSuccess = { food ->
                    val encodedThumb = thumbDeferred.await()
                    val foodWithImage = food.copy(imageBase64 = encodedThumb)
                    _scanState.value = ScanUiState.ResultReady(foodWithImage, previewBitmap = bitmap)
                    if (dashboardState.value.profile.voiceReadoutEnabled) {
                        _speakEvent.tryEmit(buildSpokenFoodMessage(foodWithImage, 1.0))
                    }
                },
                onFailure = { err ->
                    thumbDeferred.cancel()
                    _scanState.value = ScanUiState.Error(err.localizedMessage ?: "Could not scan photo.")
                }
            )
        }
    }

    fun analyzeSpokenMeal(spokenText: String) {
        viewModelScope.launch {
            val snap = dashboardState.value
            _scanState.value = ScanUiState.Analyzing("Checking \"$spokenText\"...")
            val result = aiScanner.analyzeSpokenMeal(
                spokenText = spokenText,
                profile = snap.profile,
                remainingCalories = snap.remainingCalories,
                eatenProteinG = snap.proteinG
            ) { stage ->
                if (_scanState.value is ScanUiState.Analyzing) {
                    _scanState.value = ScanUiState.Analyzing(stage)
                }
            }
            result.fold(
                onSuccess = { food ->
                    _scanState.value = ScanUiState.ResultReady(food, previewBitmap = null)
                    if (dashboardState.value.profile.voiceReadoutEnabled) {
                        _speakEvent.tryEmit(buildSpokenFoodMessage(food, 1.0))
                    }
                },
                onFailure = { err ->
                    _scanState.value = ScanUiState.Error(err.localizedMessage ?: "Could not check meal.")
                }
            )
        }
    }

    fun selectPresetFood(preset: QuickFoodPreset) {
        val snap = dashboardState.value
        val base = ScannedFoodResult(
            name = preset.name,
            calories = preset.calories,
            proteinG = preset.proteinG,
            carbsG = preset.carbsG,
            fatG = preset.fatG,
            fiberG = preset.fiberG,
            sugarG = preset.sugarG,
            healthRating = preset.healthRating,
            portionLabel = preset.portionLabel,
            simpleTip = preset.simpleTip,
            healthySwap = "Drink a glass of water.",
            foodEmoji = preset.emoji,
            source = MealSource.QUICK
        )
        val result = HealthCalculator.buildInstantLocalSuggestion(base, snap.profile, snap.remainingCalories)
        _scanState.value = ScanUiState.ResultReady(result)
        if (snap.profile.voiceReadoutEnabled) {
            _speakEvent.tryEmit(buildSpokenFoodMessage(result, 1.0))
        }
    }

    fun selectFavoriteFood(fav: FavoriteFood) {
        val snap = dashboardState.value
        val base = ScannedFoodResult(
            name = fav.name,
            calories = fav.calories.toInt(),
            proteinG = fav.proteinG,
            carbsG = fav.carbsG,
            fatG = fav.fatG,
            fiberG = 0.0,
            sugarG = 0.0,
            healthRating = fav.healthEnum(),
            portionLabel = fav.portionLabel,
            simpleTip = "Saved favorite food.",
            healthySwap = "Drink water with your meal.",
            foodEmoji = fav.foodEmoji,
            source = MealSource.QUICK,
            imageBase64 = fav.imageBase64
        )
        val result = HealthCalculator.buildInstantLocalSuggestion(base, snap.profile, snap.remainingCalories)
        val decodedPreview = MealImageCodec.decodeThumbnail(fav.imageBase64)
        _scanState.value = ScanUiState.ResultReady(result, previewBitmap = decodedPreview)
    }

    fun dismissScanResult() {
        _scanState.value = ScanUiState.Idle
    }

    fun saveScannedMeal(
        result: ScannedFoodResult,
        mealType: MealType,
        portionMultiplier: Double,
        portionLabel: String,
        saveAsFavorite: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.addMeal(
                userId = currentUserId,
                dateKey = _selectedDateKey.value,
                mealType = mealType,
                scanned = result,
                portionMultiplier = portionMultiplier,
                portionLabel = portionLabel
            )
            if (res.isSuccess) {
                if (saveAsFavorite) {
                    repository.addFavorite(currentUserId, result)
                }
                val kcal = (result.calories * portionMultiplier).toInt()
                _toastEvent.tryEmit("Saved ${result.foodEmoji} ${result.name} ($kcal cal)")
                if (dashboardState.value.profile.voiceReadoutEnabled) {
                    _speakEvent.tryEmit("Saved ${result.name}, $kcal calories.")
                }
                _scanState.value = ScanUiState.Idle
                onSaved()
            } else {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not save meal.")
            }
        }
    }

    fun updateExistingMeal(
        mealId: String,
        mealType: MealType,
        name: String,
        calories: Long,
        portionLabel: String,
        portionMultiplier: Double
    ) {
        viewModelScope.launch {
            val res = repository.updateMeal(
                userId = currentUserId,
                mealId = mealId,
                mealType = mealType,
                name = name,
                calories = calories,
                portionLabel = portionLabel,
                portionMultiplier = portionMultiplier
            )
            if (res.isSuccess) {
                _toastEvent.tryEmit("Meal updated")
            } else {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed.")
            }
        }
    }

    fun deleteMeal(meal: MealEntry) {
        viewModelScope.launch {
            val res = repository.deleteMeal(currentUserId, meal.id)
            if (res.isSuccess) {
                lastDeletedMeal = meal
                _undoPromptEvent.tryEmit("Removed ${meal.name}")
            } else {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not remove meal.")
            }
        }
    }

    fun undoLastDelete() {
        val meal = lastDeletedMeal ?: return
        lastDeletedMeal = null
        viewModelScope.launch {
            val res = repository.addMeal(
                userId = currentUserId,
                dateKey = meal.dateKey,
                mealType = meal.mealTypeEnum(),
                scanned = meal.toScannedResult(),
                portionMultiplier = 1.0,
                portionLabel = meal.portionLabel
            )
            if (res.isSuccess) {
                _toastEvent.tryEmit("Restored ${meal.name}")
            } else {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not restore meal.")
            }
        }
    }

    fun repeatMeal(meal: MealEntry) {
        viewModelScope.launch {
            val targetDate = dashboardState.value.selectedDateKey
            val res = repository.addMeal(
                userId = currentUserId,
                dateKey = targetDate,
                mealType = MealType.guessForCurrentHour(),
                scanned = meal.toScannedResult(),
                portionMultiplier = 1.0,
                portionLabel = meal.portionLabel
            )
            if (res.isSuccess) {
                _toastEvent.tryEmit("Added ${meal.foodEmoji} ${meal.name} again (${meal.calories} cal)")
                if (dashboardState.value.profile.voiceReadoutEnabled) {
                    _speakEvent.tryEmit("Added ${meal.name} again, ${meal.calories} calories.")
                }
            } else {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not repeat meal.")
            }
        }
    }

    fun setWaterGlasses(glasses: Long) {
        val current = dashboardState.value
        val clamped = glasses.coerceIn(0L, 30L)
        val isNewDay = current.dayLog.createdAt == null
        viewModelScope.launch {
            val res = repository.setDailyWaterAndWalk(
                userId = currentUserId,
                dateKey = current.selectedDateKey,
                waterGlasses = clamped,
                walkMinutes = current.dayLog.walkMinutes,
                isNewDay = isNewDay
            )
            if (res.isSuccess && current.profile.voiceReadoutEnabled && clamped > current.dayLog.waterGlasses) {
                _speakEvent.tryEmit("$clamped glasses of water today.")
            } else if (res.isFailure) {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not update water.")
            }
        }
    }

    fun adjustWalkMinutes(delta: Long) {
        val current = dashboardState.value
        val updated = (current.dayLog.walkMinutes + delta).coerceIn(0L, 600L)
        val isNewDay = current.dayLog.createdAt == null
        viewModelScope.launch {
            val res = repository.setDailyWaterAndWalk(
                userId = currentUserId,
                dateKey = current.selectedDateKey,
                waterGlasses = current.dayLog.waterGlasses,
                walkMinutes = updated,
                isNewDay = isNewDay
            )
            if (res.isFailure) {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not update walk time.")
            }
        }
    }

    fun saveProfileGoals(
        displayName: String = dashboardState.value.profile.displayName,
        dailyCalorieGoal: Long = dashboardState.value.profile.dailyCalorieGoal,
        dailyWaterGoal: Long = dashboardState.value.profile.dailyWaterGoal,
        dailyProteinGoal: Long = dashboardState.value.profile.dailyProteinGoal,
        dailyCarbsGoal: Long = dashboardState.value.profile.dailyCarbsGoal,
        dailyFatGoal: Long = dashboardState.value.profile.dailyFatGoal,
        voiceReadoutEnabled: Boolean = dashboardState.value.profile.voiceReadoutEnabled,
        simpleModeEnabled: Boolean = dashboardState.value.profile.simpleModeEnabled,
        preferredGoal: GoalType = dashboardState.value.profile.goalEnum(),
        currentWeightKg: Double? = dashboardState.value.profile.currentWeightKg,
        targetWeightKg: Double? = dashboardState.value.profile.targetWeightKg
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                dailyCalorieGoal = dailyCalorieGoal,
                dailyWaterGoal = dailyWaterGoal,
                dailyProteinGoal = dailyProteinGoal,
                dailyCarbsGoal = dailyCarbsGoal,
                dailyFatGoal = dailyFatGoal,
                voiceReadoutEnabled = voiceReadoutEnabled,
                simpleModeEnabled = simpleModeEnabled,
                preferredGoal = preferredGoal,
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg
            )
            if (res.isFailure) {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not save goals.")
            }
        }
    }

    fun completeHealthProfile(
        ageYears: Int,
        heightCm: Int,
        currentWeightKg: Double,
        targetWeightKg: Double,
        sex: BiologicalSex,
        activity: ActivityLevel,
        goal: GoalType,
        healthTags: List<HealthTag>,
        skinGoals: List<SkinGoal> = emptyList(),
        hairGoals: List<HairGoal> = emptyList(),
        sleepHours: Double = 7.0,
        stressLevel: StressLevel = StressLevel.MEDIUM,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSavingHealthProfile.value = true
            try {
                val cur = dashboardState.value.profile
                val targets = HealthCalculator.computeTargets(
                    ageYears = ageYears,
                    heightCm = heightCm,
                    weightKg = currentWeightKg,
                    sex = sex,
                    activity = activity,
                    goal = goal,
                    healthTags = healthTags
                )
                val tagNames = healthTags.map { it.name }.distinct().take(16)
                val skinNames = skinGoals.map { it.name }.distinct().take(8)
                val hairNames = hairGoals.map { it.name }.distinct().take(8)
                val safeSleep = sleepHours.coerceIn(2.0, 16.0)
                val saveRes = repository.updateProfile(
                    userId = currentUserId,
                    displayName = cur.displayName,
                    dailyCalorieGoal = targets.dailyCalories,
                    dailyWaterGoal = targets.dailyWaterCups,
                    dailyProteinGoal = targets.dailyProteinG,
                    dailyCarbsGoal = targets.dailyCarbsG,
                    dailyFatGoal = targets.dailyFatG,
                    voiceReadoutEnabled = cur.voiceReadoutEnabled,
                    simpleModeEnabled = cur.simpleModeEnabled,
                    preferredGoal = goal,
                    currentWeightKg = currentWeightKg,
                    targetWeightKg = targetWeightKg,
                    healthProfileCompleted = true,
                    ageYears = ageYears.toLong(),
                    heightCm = heightCm.toLong(),
                    biologicalSex = sex.name,
                    activityLevel = activity.name,
                    healthConditions = tagNames,
                    skinGoals = skinNames,
                    hairGoals = hairNames,
                    sleepHours = safeSleep,
                    stressLevel = stressLevel.name
                )
                if (saveRes.isFailure) {
                    _toastEvent.tryEmit(saveRes.exceptionOrNull()?.localizedMessage ?: "Could not save health info.")
                    return@launch
                }

                val updatedProfile = cur.copy(
                    dailyCalorieGoal = targets.dailyCalories,
                    dailyWaterGoal = targets.dailyWaterCups,
                    dailyProteinGoal = targets.dailyProteinG,
                    dailyCarbsGoal = targets.dailyCarbsG,
                    dailyFatGoal = targets.dailyFatG,
                    preferredGoal = goal.name,
                    currentWeightKg = currentWeightKg,
                    targetWeightKg = targetWeightKg,
                    healthProfileCompleted = true,
                    ageYears = ageYears.toLong(),
                    heightCm = heightCm.toLong(),
                    biologicalSex = sex.name,
                    activityLevel = activity.name,
                    healthConditions = tagNames,
                    skinGoals = skinNames,
                    hairGoals = hairNames,
                    sleepHours = safeSleep,
                    stressLevel = stressLevel.name
                )

                _toastEvent.tryEmit("Wellness plan saved: ${targets.dailyCalories} cal/day")
                if (cur.voiceReadoutEnabled) {
                    _speakEvent.tryEmit(
                        "Health, skin, and hair info saved. Daily goal is ${targets.dailyCalories} calories and ${targets.dailyWaterCups} cups of water."
                    )
                }
                _coachState.value = AiCoachUiState.Idle
                onDone()

                // Fetch real personalized AI summary (with lifestyle guidance) and persist to profile
                val aiRes = aiScanner.generateHealthProfileSummary(updatedProfile)
                aiRes.onSuccess { summary ->
                    repository.updateAiHealthSummary(
                        userId = currentUserId,
                        summary = summary,
                        lifestylePlan = summary
                    )
                }
            } finally {
                _isSavingHealthProfile.value = false
            }
        }
    }

    fun generateAiCoachPlan() {
        viewModelScope.launch {
            val snap = dashboardState.value
            _coachState.value = AiCoachUiState.Loading
            val res = aiScanner.generateHealthCoachPlan(
                profile = snap.profile,
                eatenCalories = snap.eatenCalories,
                remainingCalories = snap.remainingCalories,
                eatenProteinG = snap.proteinG,
                waterGlasses = snap.dayLog.waterGlasses,
                walkMinutes = snap.dayLog.walkMinutes,
                recentMealNames = snap.dayMeals.map { it.name }
            )
            res.fold(
                onSuccess = { advice ->
                    _coachState.value = AiCoachUiState.Ready(advice)
                    if (snap.profile.voiceReadoutEnabled) {
                        _speakEvent.tryEmit("${advice.headline}. ${advice.dailyTip}")
                    }
                },
                onFailure = { err ->
                    _coachState.value = AiCoachUiState.Error(
                        err.localizedMessage ?: "Could not load AI suggestions. Try again."
                    )
                }
            )
        }
    }

    fun removeFavorite(favId: String) {
        viewModelScope.launch {
            val res = repository.deleteFavorite(currentUserId, favId)
            if (res.isFailure) {
                _toastEvent.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not remove favorite.")
            }
        }
    }

    fun buildSpokenFoodMessage(food: ScannedFoodResult, multiplier: Double): String {
        val kcal = (food.calories * multiplier).toInt()
        val weightKg = dashboardState.value.profile.currentWeightKg ?: 70.0
        val walkMin = HealthCalculator.estimateWalkMinutesForCalories(kcal, weightKg)
        val advice = food.personalSuggestion.ifBlank { food.simpleTip }
        return "${food.name}. About $kcal calories. Brisk walk about $walkMin minutes to burn it. ${food.personalVerdict.spokenPrefix} $advice"
    }

    fun buildDailySummarySpeech(): String {
        val snap = dashboardState.value
        val remaining = snap.remainingCalories
        val statusPart = if (remaining >= 0) {
            "You have $remaining calories left."
        } else {
            "You are ${-remaining} calories over your goal."
        }
        return "You ate ${snap.eatenCalories} calories today. $statusPart You drank ${snap.dayLog.waterGlasses} glasses of water."
    }
}
