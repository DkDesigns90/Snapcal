package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class NutritionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: error("Please sign in with Google first.")
        check(uid == expectedUserId) { "Account changed; please retry." }
        return uid
    }

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, userId: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeAllMeals(userId: String): Flow<List<MealEntry>> {
        val path = "users/$userId/meals"
        return db.collection("users").document(userId).collection("meals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MealEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> {
        val path = "users/$userId/dailyLogs"
        return db.collection("users").document(userId).collection("dailyLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteFood>> {
        val path = "users/$userId/favorites"
        return db.collection("users").document(userId).collection("favorites")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FavoriteFood::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    suspend fun ensureProfileExists(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Friend").take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyCalorieGoal" to 2000L,
                    "dailyWaterGoal" to 8L,
                    "dailyProteinGoal" to 90L,
                    "dailyCarbsGoal" to 220L,
                    "dailyFatGoal" to 65L,
                    "voiceReadoutEnabled" to true,
                    "simpleModeEnabled" to true,
                    "preferredGoal" to GoalType.KEEP.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        dailyCalorieGoal: Long,
        dailyWaterGoal: Long,
        dailyProteinGoal: Long,
        dailyCarbsGoal: Long,
        dailyFatGoal: Long,
        voiceReadoutEnabled: Boolean,
        simpleModeEnabled: Boolean,
        preferredGoal: GoalType,
        currentWeightKg: Double? = null,
        targetWeightKg: Double? = null,
        healthProfileCompleted: Boolean? = null,
        ageYears: Long? = null,
        heightCm: Long? = null,
        biologicalSex: String? = null,
        activityLevel: String? = null,
        healthConditions: List<String>? = null,
        skinGoals: List<String>? = null,
        hairGoals: List<String>? = null,
        sleepHours: Double? = null,
        stressLevel: String? = null,
        aiHealthSummary: String? = null,
        aiLifestylePlan: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim().ifBlank { "Friend" }.take(60)
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "dailyCalorieGoal" to dailyCalorieGoal.coerceIn(800L, 6000L),
                "dailyWaterGoal" to dailyWaterGoal.coerceIn(1L, 20L),
                "dailyProteinGoal" to dailyProteinGoal.coerceIn(20L, 400L),
                "dailyCarbsGoal" to dailyCarbsGoal.coerceIn(20L, 600L),
                "dailyFatGoal" to dailyFatGoal.coerceIn(15L, 250L),
                "voiceReadoutEnabled" to voiceReadoutEnabled,
                "simpleModeEnabled" to simpleModeEnabled,
                "preferredGoal" to preferredGoal.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentWeightKg != null) {
                updates["currentWeightKg"] = currentWeightKg.coerceIn(20.0, 350.0)
            }
            if (targetWeightKg != null) {
                updates["targetWeightKg"] = targetWeightKg.coerceIn(20.0, 350.0)
            }
            if (healthProfileCompleted != null) {
                updates["healthProfileCompleted"] = healthProfileCompleted
            }
            if (ageYears != null) {
                updates["ageYears"] = ageYears.coerceIn(10L, 120L)
            }
            if (heightCm != null) {
                updates["heightCm"] = heightCm.coerceIn(100L, 250L)
            }
            if (biologicalSex != null && biologicalSex in listOf("MALE", "FEMALE", "OTHER")) {
                updates["biologicalSex"] = biologicalSex
            }
            if (activityLevel != null && activityLevel in listOf("LOW", "LIGHT", "ACTIVE", "VERY_ACTIVE")) {
                updates["activityLevel"] = activityLevel
            }
            if (healthConditions != null) {
                updates["healthConditions"] = healthConditions.distinct().take(16)
            }
            if (skinGoals != null) {
                updates["skinGoals"] = skinGoals.distinct().take(8)
            }
            if (hairGoals != null) {
                updates["hairGoals"] = hairGoals.distinct().take(8)
            }
            if (sleepHours != null) {
                updates["sleepHours"] = sleepHours.coerceIn(2.0, 16.0)
            }
            if (stressLevel != null && stressLevel in listOf("LOW", "MEDIUM", "HIGH")) {
                updates["stressLevel"] = stressLevel
            }
            if (aiHealthSummary != null) {
                updates["aiHealthSummary"] = aiHealthSummary.trim().take(400)
            }
            if (aiLifestylePlan != null) {
                updates["aiLifestylePlan"] = aiLifestylePlan.trim().take(500)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAiHealthSummary(userId: String, summary: String, lifestylePlan: String? = null): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>(
                "aiHealthSummary" to summary.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!lifestylePlan.isNullOrBlank()) {
                updates["aiLifestylePlan"] = lifestylePlan.trim().take(500)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMeal(
        userId: String,
        dateKey: String,
        mealType: MealType,
        scanned: ScannedFoodResult,
        portionMultiplier: Double,
        portionLabel: String
    ): Result<Unit> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path
            val safeMult = portionMultiplier.coerceIn(0.25, 5.0)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "dateKey" to dateKey,
                "mealType" to mealType.name,
                "name" to scanned.name.trim().ifBlank { "Food" }.take(120),
                "simpleTip" to scanned.simpleTip.trim().take(300),
                "calories" to (scanned.calories * safeMult).roundToLong().coerceIn(0L, 5000L),
                "proteinG" to (scanned.proteinG * safeMult).coerceIn(0.0, 500.0),
                "carbsG" to (scanned.carbsG * safeMult).coerceIn(0.0, 500.0),
                "fatG" to (scanned.fatG * safeMult).coerceIn(0.0, 500.0),
                "fiberG" to (scanned.fiberG * safeMult).coerceIn(0.0, 200.0),
                "sugarG" to (scanned.sugarG * safeMult).coerceIn(0.0, 300.0),
                "healthRating" to scanned.healthRating.name,
                "portionLabel" to portionLabel.trim().take(80),
                "portionMultiplier" to safeMult,
                "source" to scanned.source.name,
                "foodEmoji" to scanned.foodEmoji.trim().ifBlank { "🍽️" }.take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safeImg = scanned.imageBase64?.takeIf { it.isNotBlank() && it.length <= MealImageCodec.MAX_BASE64_LENGTH }
            if (safeImg != null) {
                payload["imageBase64"] = safeImg
            }
            payload["safetyVerdict"] = scanned.personalVerdict.name
            val safeIssues = scanned.potentialIssues.map { it.trim().take(160) }.filter { it.isNotEmpty() }.take(5)
            if (safeIssues.isNotEmpty()) {
                payload["potentialIssues"] = safeIssues
            }
            val safeSkinHair = scanned.skinHairBenefit.trim().take(240)
            if (safeSkinHair.isNotEmpty()) {
                payload["skinHairBenefit"] = safeSkinHair
            }
            val safeLifestyle = scanned.lifestyleTip.trim().take(240)
            if (safeLifestyle.isNotEmpty()) {
                payload["lifestyleTip"] = safeLifestyle
            }
            val safeRecipe = scanned.recipeNote.trim().take(300)
            if (safeRecipe.isNotEmpty()) {
                payload["recipeNote"] = safeRecipe
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeal(
        userId: String,
        mealId: String,
        mealType: MealType,
        name: String,
        calories: Long,
        portionLabel: String,
        portionMultiplier: Double
    ): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID required" }
            val updates = mapOf(
                "mealType" to mealType.name,
                "name" to name.trim().ifBlank { "Food" }.take(120),
                "calories" to calories.coerceIn(0L, 5000L),
                "portionLabel" to portionLabel.trim().take(80),
                "portionMultiplier" to portionMultiplier.coerceIn(0.25, 5.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("meals").document(mealId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID required" }
            db.collection("users").document(uid).collection("meals").document(mealId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDailyWaterAndWalk(
        userId: String,
        dateKey: String,
        waterGlasses: Long,
        walkMinutes: Long,
        isNewDay: Boolean = false
    ): Result<Unit> {
        val docPath = "users/$userId/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("dailyLogs").document(dateKey)
            val safeWater = waterGlasses.coerceIn(0L, 30L)
            val safeWalk = walkMinutes.coerceIn(0L, 600L)
            val fullPayload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "waterGlasses" to safeWater,
                "walkMinutes" to safeWalk,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNewDay) {
                docRef.set(fullPayload).await()
            } else {
                try {
                    docRef.update(
                        mapOf(
                            "waterGlasses" to safeWater,
                            "walkMinutes" to safeWalk,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(fullPayload).await()
                    } else {
                        throw e
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addFavorite(
        userId: String,
        scanned: ScannedFoodResult
    ): Result<Unit> {
        var docPath = "users/$userId/favorites"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("favorites").document()
            docPath = docRef.path
            val favPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to scanned.name.trim().ifBlank { "Food" }.take(120),
                "calories" to scanned.calories.toLong().coerceIn(0L, 5000L),
                "proteinG" to scanned.proteinG.coerceIn(0.0, 500.0),
                "carbsG" to scanned.carbsG.coerceIn(0.0, 500.0),
                "fatG" to scanned.fatG.coerceIn(0.0, 500.0),
                "healthRating" to scanned.healthRating.name,
                "portionLabel" to scanned.portionLabel.trim().take(80),
                "foodEmoji" to scanned.foodEmoji.trim().ifBlank { "🍲" }.take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safeFavImg = scanned.imageBase64?.takeIf { it.isNotBlank() && it.length <= MealImageCodec.MAX_BASE64_LENGTH }
            if (safeFavImg != null) {
                favPayload["imageBase64"] = safeFavImg
            }
            docRef.set(favPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFavorite(userId: String, favId: String): Result<Unit> {
        val docPath = "users/$userId/favorites/$favId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("favorites").document(favId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
