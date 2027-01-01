package com.example

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.BiologicalSex
import com.example.data.DailyLog
import com.example.data.FavoriteFood
import com.example.data.FitVerdict
import com.example.data.GoalType
import com.example.data.HealthCalculator
import com.example.data.HealthRating
import com.example.data.HealthTag
import com.example.data.MealEntry
import com.example.data.MealImageCodec
import com.example.data.MealSource
import com.example.data.NutritionAccuracyEngine
import com.example.data.ScanConfidence
import com.example.data.ScannedFoodResult
import com.example.data.ScannedItemDetail
import com.example.data.SkinGoal
import com.example.data.HairGoal
import com.example.data.StressLevel
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.data.last7DateKeys
import com.example.data.todayDateKey
import com.example.ui.components.AiCoachHomeCard
import com.example.ui.components.CalorieProgressRing
import com.example.ui.components.HandPortionGuideCard
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.TrafficLightLegendStrip
import com.example.ui.screens.AppDemoScreen
import com.example.ui.screens.HealthProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ScanResultCard
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SnapCalTheme
import com.example.viewmodel.AiCoachUiState
import com.example.viewmodel.DayBarData
import com.example.viewmodel.ScanUiState
import com.example.viewmodel.SnapCalSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SnapCalAccessibilityAndImageTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun makeSampleBitmap(width: Int = 1200, height: Int = 900): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(64, 160, 96))
        return bmp
    }

    private fun makeSnapshot(
        meals: List<MealEntry> = emptyList(),
        favorites: List<FavoriteFood> = emptyList(),
        waterGlasses: Long = 3L
    ): SnapCalSnapshot {
        val today = todayDateKey()
        return SnapCalSnapshot(
            profile = UserProfile(
                userId = "test_uid",
                displayName = "Maya",
                dailyCalorieGoal = 2000L,
                dailyWaterGoal = 8L
            ),
            selectedDateKey = today,
            dayMeals = meals,
            dayLog = DailyLog(userId = "test_uid", dateKey = today, waterGlasses = waterGlasses, walkMinutes = 20L),
            last7Days = last7DateKeys(today).mapIndexed { idx, dk ->
                DayBarData(dk, calories = 1400L + idx * 100L, waterGlasses = 5L)
            },
            favorites = favorites,
            streakDays = 4,
            goodCount7d = 5,
            okCount7d = 2,
            limitCount7d = 1,
            avgWater7d = 5.0
        )
    }

    @Test
    fun mealImageCodec_scalesDownAndEncodesWithinFirestoreLimit() {
        val big = makeSampleBitmap(1200, 900)
        val scaledForScan = MealImageCodec.scaleDown(big, 768)
        assertTrue(maxOf(scaledForScan.width, scaledForScan.height) <= 768)

        val encoded = MealImageCodec.encodeThumbnail(big)
        assertNotNull(encoded)
        assertTrue(
            "Encoded thumbnail must fit Firestore rule cap",
            encoded!!.length <= MealImageCodec.MAX_BASE64_LENGTH
        )

        val decoded = MealImageCodec.decodeThumbnail(encoded)
        assertNotNull(decoded)
        assertTrue(maxOf(decoded!!.width, decoded.height) <= 320)

        assertNull(MealImageCodec.decodeThumbnail(null))
        assertNull(MealImageCodec.decodeThumbnail("   "))
        assertNull(MealImageCodec.decodeThumbnail("!!!not-valid-base64!!!"))
    }

    @Test
    fun coreComponents_exposeAccessibleDescriptions() {
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                CalorieProgressRing(eaten = 650, goal = 2000, simpleMode = true)
                TrafficLightBadge(rating = HealthRating.GOOD)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("650 of 2000 calories eaten. 1350 calories left today.")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Health rating: Good")
            .assertIsDisplayed()
    }

    @Test
    fun scanResultCard_accessibilityAndTouchTargets() {
        val food = ScannedFoodResult(
            name = "Rice & Chicken",
            calories = 480,
            proteinG = 32.0,
            carbsG = 54.0,
            fatG = 14.0,
            fiberG = 3.0,
            sugarG = 2.0,
            healthRating = HealthRating.GOOD,
            portionLabel = "1 plate",
            simpleTip = "Strong protein meal.",
            healthySwap = "Add fresh salad.",
            foodEmoji = "🍗",
            source = MealSource.SCAN,
            estimatedGrams = 340,
            confidence = ScanConfidence.HIGH,
            items = listOf(
                ScannedItemDetail("Grilled chicken", 150, 260, "grilled", proteinG = 28.0, carbsG = 0.0, fatG = 14.0),
                ScannedItemDetail("Steamed rice", 190, 220, "steamed", proteinG = 4.0, carbsG = 50.0, fatG = 0.5)
            ),
            potentialIssues = listOf("Moderate sodium in sauce"),
            skinHairBenefit = "Protein supports strong hair roots.",
            lifestyleTip = "Sip water and take a 10-min walk.",
            recipeNote = "Steamed rice, grilled chicken, light spices.",
            hiddenOilTsp = 1.5,
            accuracyScore = 94,
            calorieRangeLow = 450,
            calorieRangeHigh = 510
        )

        val profile = UserProfile(
            userId = "u_scan",
            currentWeightKg = 72.0,
            healthProfileCompleted = true,
            healthConditions = listOf(HealthTag.DIABETES.name, HealthTag.HIGH_BP.name)
        )
        var loggedWalk = 0L

        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.DARK) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ScanResultCard(
                        food = food,
                        previewBitmap = makeSampleBitmap(320, 240),
                        dailyProteinGoal = 90L,
                        dailyCarbsGoal = 220L,
                        dailyFatGoal = 65L,
                        onSpeak = { _, _ -> },
                        onSave = { _, _, _, _, _ -> },
                        onDismiss = {},
                        userProfile = profile,
                        onLogWalkMinutes = { loggedWalk += it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Scan confidence: Very sure").assertIsDisplayed()
        composeRule.onNodeWithTag("recipe_accuracy_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ingredient_minus_0")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ingredient_plus_1")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("reset_ingredients_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("oil_normal").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("oil_oily").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("oil_oily").assertIsSelected()

        composeRule.onNodeWithTag("favorite_toggle_button")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        val favState = composeRule.onNodeWithTag("favorite_toggle_button")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Saved to favorites", favState)

        composeRule.onNodeWithTag("disease_safety_check_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("calorie_burn_plan_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("log_burn_walk_10m_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(10L, loggedWalk)
        composeRule.onNodeWithTag("health_protection_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("scan_potential_issues_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("scan_skin_hair_benefit_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("scan_lifestyle_tip_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("scan_recipe_note_text").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("save_scanned_meal_button").performScrollTo().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("speak_scan_result_button").performScrollTo().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("close_scan_result_button").performScrollTo().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun homeScreen_rendersSavedMealPhotoAndAccessibleWaterCups() {
        val thumb = MealImageCodec.encodeThumbnail(makeSampleBitmap(320, 240))
        val meal = MealEntry(
            id = "m1",
            userId = "test_uid",
            name = "Dal Rice",
            calories = 380L,
            healthRating = HealthRating.GOOD.name,
            foodEmoji = "🍲",
            imageBase64 = thumb
        )
        var quickWater = 0L
        var quickWalk = 0L
        var askedAi = false
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    snapshot = makeSnapshot(meals = listOf(meal), waterGlasses = 2L),
                    isDarkTheme = false,
                    onToggleTheme = {},
                    onPrevDay = {},
                    onNextDay = {},
                    onOpenScan = {},
                    onAskAiCoach = { askedAi = true },
                    onSpeakText = {},
                    onSpeakDailySummary = {},
                    onSetWater = { quickWater = it },
                    onAdjustWalk = { quickWalk += it },
                    onUpdateMeal = { _, _, _, _, _, _ -> },
                    onDeleteMeal = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("header_theme_toggle").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("quick_action_water").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(3L, quickWater)
        composeRule.onNodeWithTag("quick_action_walk").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(10L, quickWalk)
        composeRule.onNodeWithTag("quick_action_ai").assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(askedAi)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("water_quick_add_button"))
        composeRule.onNodeWithTag("water_quick_add_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("water_cup_1"))
        composeRule.onNodeWithTag("water_cup_1").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("water_cup_1").assertContentDescriptionContains("Water cup 1 of 8", substring = true)
        assertEquals(
            "Filled",
            composeRule.onNodeWithTag("water_cup_1").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        )
        assertEquals(
            "Empty",
            composeRule.onNodeWithTag("water_cup_5").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        )
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("meal_filter_all"))
        composeRule.onNodeWithTag("meal_filter_all").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("meal_card_m1"))
        composeRule.onNodeWithContentDescription("Saved photo of Dal Rice", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("repeat_meal_m1").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun scanScreen_idleAndAnalyzingAccessibility() {
        var typedFoodSubmitted = ""
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                ScanScreen(
                    snapshot = makeSnapshot(),
                    scanState = ScanUiState.Idle,
                    onBitmapCaptured = {},
                    onVoiceCaptured = { typedFoodSubmitted = it },
                    onPresetSelected = {},
                    onFavoriteSelected = {},
                    onSpeakFood = { _, _ -> },
                    onSaveMeal = { _, _, _, _, _ -> },
                    onDismissResult = {},
                    onNotify = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("take_photo_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("pick_photo_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("speak_food_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("preset_search_input"))
        composeRule.onNodeWithTag("preset_search_input").assertIsDisplayed().performTextInput("2 chapati dal")
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("type_check_food_button"))
        composeRule.onNodeWithTag("type_check_food_button").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals("2 chapati dal", typedFoodSubmitted)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("preset_filter_good"))
        composeRule.onNodeWithTag("preset_filter_good").assertHeightIsAtLeast(48.dp).performClick()
    }

    @Test
    fun progressScreen_chartHasAccessibleDescription() {
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.DARK) {
                ProgressScreen(snapshot = makeSnapshot(), onSpeakText = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("share_week_button").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("weekly_calorie_chart")
            .assertContentDescriptionContains("7 day calorie chart", substring = true)
        composeRule.onNodeWithTag("chart_day_0")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_day_6").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("water_weekly_chart"))
        composeRule.onNodeWithTag("water_weekly_chart")
            .assertContentDescriptionContains("7 day water chart", substring = true)
    }

    @Test
    fun yellowAndCoolPalette_meetsWcagContrast() {
        fun luminance(c: androidx.compose.ui.graphics.Color): Double {
            fun ch(v: Float): Double = if (v <= 0.03928f) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
            return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
        }
        fun contrast(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Double {
            val l1 = maxOf(luminance(fg), luminance(bg))
            val l2 = minOf(luminance(fg), luminance(bg))
            return (l1 + 0.05) / (l2 + 0.05)
        }

        fun blend(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color {
            val a = fg.alpha
            return androidx.compose.ui.graphics.Color(
                red = fg.red * a + bg.red * (1f - a),
                green = fg.green * a + bg.green * (1f - a),
                blue = fg.blue * a + bg.blue * (1f - a),
                alpha = 1f
            )
        }

        // Light mode pairs (60-30-10 cool ice slate + golden yellow)
        assertTrue("Light onPrimary on yellow primary", contrast(com.example.ui.theme.InkDark, com.example.ui.theme.LeafGreen) >= 4.5)
        assertTrue("Light accentInk on white", contrast(com.example.ui.theme.LeafGreenDark, com.example.ui.theme.WarmCardWhite) >= 4.5)
        assertTrue("Light accentInk on canvas", contrast(com.example.ui.theme.LeafGreenDark, com.example.ui.theme.CreamCanvas) >= 4.5)
        assertTrue("Light onPrimaryContainer", contrast(com.example.ui.theme.OnLeafGreenContainer, com.example.ui.theme.LeafGreenContainer) >= 4.5)
        assertTrue("Light muted ink on white", contrast(com.example.ui.theme.InkMuted, com.example.ui.theme.WarmCardWhite) >= 4.5)
        assertTrue("Light water blue on white", contrast(com.example.ui.theme.WaterBlue, com.example.ui.theme.WarmCardWhite) >= 4.5)
        assertTrue("Light water deep on water container", contrast(com.example.ui.theme.WaterBlueDeep, com.example.ui.theme.WaterBlueContainer) >= 4.5)
        assertTrue("Light white on water blue solid", contrast(androidx.compose.ui.graphics.Color.White, com.example.ui.theme.WaterBlue) >= 4.5)
        assertTrue("Light traffic good fg on bg", contrast(com.example.ui.theme.TrafficGoodLight, com.example.ui.theme.TrafficGoodBgLight) >= 4.5)
        assertTrue("Light traffic ok fg on bg", contrast(com.example.ui.theme.TrafficOkLight, com.example.ui.theme.TrafficOkBgLight) >= 4.5)
        assertTrue("Light traffic limit fg on bg", contrast(com.example.ui.theme.TrafficLimitLight, com.example.ui.theme.TrafficLimitBgLight) >= 4.5)
        assertTrue("Light carbs macro on white", contrast(com.example.ui.theme.MacroCarbsLight, com.example.ui.theme.WarmCardWhite) >= 4.5)

        // Dark mode pairs (60-30-10 cool midnight slate + luminous yellow)
        assertTrue("Dark onPrimary on yellow primary", contrast(com.example.ui.theme.DarkCanvas, com.example.ui.theme.DarkLeafGreen) >= 4.5)
        assertTrue("Dark yellow accentInk on card", contrast(com.example.ui.theme.DarkLeafGreen, com.example.ui.theme.DarkSurface) >= 4.5)
        assertTrue("Dark onPrimaryContainer", contrast(com.example.ui.theme.DarkLeafGreen, com.example.ui.theme.DarkLeafContainer) >= 4.5)
        assertTrue("Dark muted ink on card", contrast(com.example.ui.theme.DarkInkMuted, com.example.ui.theme.DarkSurface) >= 4.5)
        assertTrue("Dark muted ink on surfaceVariant", contrast(com.example.ui.theme.DarkInkMuted, com.example.ui.theme.DarkSurfaceVariant) >= 4.5)
        assertTrue("Dark water blue on card", contrast(com.example.ui.theme.DarkWaterBlue, com.example.ui.theme.DarkSurface) >= 4.5)
        assertTrue("Dark water ink on water container", contrast(com.example.ui.theme.DarkWaterInk, com.example.ui.theme.DarkWaterContainer) >= 4.5)
        assertTrue("Dark onWaterSolid on water blue", contrast(com.example.ui.theme.OnWaterBlueContainer, com.example.ui.theme.DarkWaterBlue) >= 4.5)

        val goodDarkBg = blend(com.example.ui.theme.TrafficGoodBgDark, com.example.ui.theme.DarkSurface)
        val okDarkBg = blend(com.example.ui.theme.TrafficOkBgDark, com.example.ui.theme.DarkSurface)
        val limitDarkBg = blend(com.example.ui.theme.TrafficLimitBgDark, com.example.ui.theme.DarkSurface)
        assertTrue("Dark traffic good fg on bg", contrast(com.example.ui.theme.TrafficGoodDark, goodDarkBg) >= 4.5)
        assertTrue("Dark traffic ok fg on bg", contrast(com.example.ui.theme.TrafficOkDark, okDarkBg) >= 4.5)
        assertTrue("Dark traffic limit fg on bg", contrast(com.example.ui.theme.TrafficLimitDark, limitDarkBg) >= 4.5)
        assertTrue("Dark onSurface on good bg", contrast(com.example.ui.theme.DarkInkLight, goodDarkBg) >= 4.5)
        assertTrue("Dark onSurface on ok bg", contrast(com.example.ui.theme.DarkInkLight, okDarkBg) >= 4.5)
        assertTrue("Dark onSurface on limit bg", contrast(com.example.ui.theme.DarkInkLight, limitDarkBg) >= 4.5)
    }

    @Test
    fun healthCalculator_burnPlanAndDiseaseSafetyChecks() {
        val heavyProfile = UserProfile(
            userId = "u_burn",
            currentWeightKg = 80.0,
            healthProfileCompleted = true,
            healthConditions = listOf(HealthTag.DIABETES.name, HealthTag.HIGH_BP.name, HealthTag.ACIDITY.name)
        )
        val friedSweetFood = ScannedFoodResult(
            name = "Spicy Fried Donut",
            calories = 520,
            proteinG = 5.0,
            carbsG = 56.0,
            fatG = 28.0,
            fiberG = 1.0,
            sugarG = 24.0,
            healthRating = HealthRating.LIMIT,
            portionLabel = "1 piece",
            simpleTip = "Deep fried and sweet.",
            healthySwap = "Baked oats or fruit.",
            foodEmoji = "🍩",
            source = MealSource.SCAN
        )
        val unhealthyKcal = HealthCalculator.estimateUnhealthyCalories(friedSweetFood)
        assertTrue("Fried sugary meal should report meaningful excess calories", unhealthyKcal >= 100)

        val plan = HealthCalculator.buildBurnPlan(friedSweetFood.calories, 80.0)
        assertEquals(4, plan.size)
        assertTrue("Every exercise should have positive minutes", plan.all { it.minutes > 0 })

        val heavierWalk = HealthCalculator.estimateWalkMinutesForCalories(400, 90.0)
        val lighterWalk = HealthCalculator.estimateWalkMinutesForCalories(400, 55.0)
        assertTrue("Heavier person burns 400 cal faster than lighter person", heavierWalk < lighterWalk)

        val walkBurn30m = HealthCalculator.estimateCaloriesBurnedForWalk(30L, 70.0)
        assertTrue("30 min brisk walk at 70 kg should burn ~120-160 cal", walkBurn30m in 120L..160L)
        assertEquals(0L, HealthCalculator.estimateCaloriesBurnedForWalk(0L, 70.0))

        val tips = HealthCalculator.buildHealthProtectionTips(friedSweetFood, heavyProfile)
        assertTrue("Should generate health protection tips", tips.size >= 2)

        val safetyRisky = HealthCalculator.evaluateDiseaseSafety(friedSweetFood, heavyProfile)
        assertEquals(3, safetyRisky.size)
        assertEquals(
            FitVerdict.CAREFUL,
            safetyRisky.first { it.conditionLabel == "Diabetes" }.verdict
        )
        assertEquals(
            FitVerdict.CAREFUL,
            safetyRisky.first { it.conditionLabel == "Acidity" }.verdict
        )

        val cleanMeal = ScannedFoodResult(
            name = "Steamed Veg Salad",
            calories = 180,
            proteinG = 8.0,
            carbsG = 22.0,
            fatG = 4.0,
            fiberG = 6.0,
            sugarG = 3.0,
            healthRating = HealthRating.GOOD,
            portionLabel = "1 bowl",
            simpleTip = "Fresh greens.",
            healthySwap = "",
            foodEmoji = "🥗",
            source = MealSource.SCAN
        )
        val safetyClean = HealthCalculator.evaluateDiseaseSafety(cleanMeal, heavyProfile)
        assertTrue(
            "Clean meal should have at least one Safe verdict",
            safetyClean.any { it.verdict == FitVerdict.GREAT }
        )
    }

    @Test
    fun settingsScreen_themeSelectionAndFavoritePhoto() {
        val thumb = MealImageCodec.encodeThumbnail(makeSampleBitmap(320, 240))
        val fav = FavoriteFood(
            id = "f1",
            userId = "test_uid",
            name = "Fruit Bowl",
            calories = 160L,
            healthRating = HealthRating.GOOD.name,
            foodEmoji = "🥗",
            imageBase64 = thumb
        )
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    snapshot = makeSnapshot(favorites = listOf(fav)),
                    userEmail = "test@example.com",
                    themeMode = ThemeMode.DARK,
                    onSelectThemeMode = {},
                    onSpeakText = {},
                    onToggleVoice = {},
                    onToggleSimpleMode = {},
                    onSelectGoal = {},
                    onChangeCalorieGoal = {},
                    onChangeWaterGoal = {},
                    onChangeCurrentWeight = {},
                    onChangeTargetWeight = {},
                    onDeleteFavorite = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_dark").assertIsSelected().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("theme_light").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("theme_system").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("toggle_battery_saver"))
        composeRule.onNodeWithTag("toggle_battery_saver").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("watch_demo_button"))
        composeRule.onNodeWithTag("watch_demo_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("delete_fav_f1"))
        composeRule.onNodeWithTag("delete_fav_f1").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Saved photo of Fruit Bowl", useUnmergedTree = true).assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("sign_out_button"))
        composeRule.onNodeWithTag("sign_out_button").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun healthCalculator_computesTargetsAndConditionAlerts() {
        val loseTargets = HealthCalculator.computeTargets(
            ageYears = 30,
            heightCm = 170,
            weightKg = 78.0,
            sex = BiologicalSex.MALE,
            activity = ActivityLevel.LIGHT,
            goal = GoalType.LOSE,
            healthTags = listOf(HealthTag.DIABETES)
        )
        val gainTargets = HealthCalculator.computeTargets(
            ageYears = 30,
            heightCm = 170,
            weightKg = 78.0,
            sex = BiologicalSex.MALE,
            activity = ActivityLevel.LIGHT,
            goal = GoalType.GAIN,
            healthTags = emptyList()
        )
        assertTrue("Lose calories should be lower than Gain", loseTargets.dailyCalories < gainTargets.dailyCalories)
        assertTrue("Water cups within sane bounds", loseTargets.dailyWaterCups in 6L..12L)

        val profile = UserProfile(
            userId = "u1",
            dailyCalorieGoal = 1600L,
            healthProfileCompleted = true,
            healthConditions = listOf(HealthTag.DIABETES.name, HealthTag.VEG.name, HealthTag.ACIDITY.name),
            skinGoals = listOf(SkinGoal.ACNE_OILY.name),
            hairGoals = listOf(HairGoal.DANDRUFF.name),
            sleepHours = 5.5,
            stressLevel = StressLevel.HIGH.name
        )
        val sugaryChicken = ScannedFoodResult(
            name = "Sweet Spicy Chicken",
            calories = 520,
            proteinG = 22.0,
            carbsG = 58.0,
            fatG = 18.0,
            fiberG = 1.0,
            sugarG = 24.0,
            healthRating = HealthRating.LIMIT,
            portionLabel = "1 plate",
            simpleTip = "Heavy sauce.",
            healthySwap = "Try dal soup.",
            foodEmoji = "🍗",
            source = MealSource.QUICK
        )
        val evaluated = HealthCalculator.buildInstantLocalSuggestion(sugaryChicken, profile, remainingCalories = 400L)
        assertEquals(FitVerdict.CAREFUL, evaluated.personalVerdict)
        assertTrue("Should flag health warnings", evaluated.conditionAlerts.isNotEmpty())
        assertTrue("Should list potential disease/skin/hair issues", evaluated.potentialIssues.isNotEmpty())
        assertTrue("Should provide skin & hair benefit line", evaluated.skinHairBenefit.isNotBlank())
        assertTrue("Should provide lifestyle tip", evaluated.lifestyleTip.isNotBlank())
        assertTrue("Should provide recipe summary", evaluated.recipeNote.isNotBlank())
        assertTrue("Should estimate positive walk minutes", evaluated.aiBurnWalkMin > 0)
    }

    @Test
    fun healthProfileScreen_stepsAndAccessibility() {
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                HealthProfileScreen(
                    existingProfile = UserProfile(userId = "u1"),
                    isEditing = false,
                    isSaving = false,
                    onSpeakText = {},
                    onSave = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onSkipOrClose = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("speak_health_step_button").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("health_sex_female").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag("health_skip_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("health_primary_button").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_act_active").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag("health_primary_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_tag_diabetes").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()
        val stateDesc = composeRule.onNodeWithTag("health_tag_diabetes")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Selected", stateDesc)
        composeRule.onNodeWithTag("health_primary_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_skin_acne_oily").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag("health_hair_hair_fall").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag("health_stress_low").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    }

    @Test
    fun aiCoachHomeCard_andPersonalScanBanner_accessibility() {
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.DARK) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AiCoachHomeCard(
                        profile = UserProfile(userId = "u1", healthProfileCompleted = false),
                        coachState = AiCoachUiState.Idle,
                        onAskAi = {},
                        onOpenHealthProfile = {},
                        onSpeakText = {}
                    )
                    AiCoachHomeCard(
                        profile = UserProfile(
                            userId = "u1",
                            healthProfileCompleted = true,
                            aiHealthSummary = "Drink 8 cups of water and pick fresh fruit."
                        ),
                        coachState = AiCoachUiState.Idle,
                        onAskAi = {},
                        onOpenHealthProfile = {},
                        onSpeakText = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("complete_health_profile_cta").performScrollTo().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("ai_suggest_meal_button").performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun nutritionAccuracyEngine_calibratesAndScalesMacros() {
        // 30g P (120) + 40g C net of 5g fiber (140 + 10) + 10g F (90) = 360 kcal
        val macroKcal = NutritionAccuracyEngine.computeMacroCalories(
            proteinG = 30.0,
            carbsG = 40.0,
            fatG = 10.0,
            fiberG = 5.0
        )
        assertEquals(360, macroKcal)

        // When item sum agrees tightly with macros, badge should be "Math verified"
        val verified = NutritionAccuracyEngine.calibrate(
            rawCalories = 370,
            proteinG = 30.0,
            carbsG = 40.0,
            fatG = 10.0,
            fiberG = 5.0,
            items = listOf(ScannedItemDetail("Rice bowl", 250, 365, "steamed")),
            reportedGrams = 250,
            reportedConfidence = ScanConfidence.HIGH
        )
        assertEquals("Math verified", verified.accuracyBadge)
        assertTrue(verified.calories in 355..375)

        // When item sum diverges widely from macros, engine reconciles cleanly
        val reconciled = NutritionAccuracyEngine.calibrate(
            rawCalories = 600,
            proteinG = 20.0,
            carbsG = 30.0,
            fatG = 10.0,
            fiberG = 0.0,
            items = listOf(ScannedItemDetail("Small snack", 120, 520, "fried")),
            reportedGrams = 120,
            reportedConfidence = ScanConfidence.HIGH
        )
        assertEquals("Balanced check", reconciled.accuracyBadge)
        assertTrue("Reconciled kcal should sit between 290 and 520", reconciled.calories in 290..520)

        // Scaling a food item upward scales macros, grams, and walk time proportionally
        val base = ScannedFoodResult(
            name = "Dal",
            calories = 200,
            proteinG = 10.0,
            carbsG = 30.0,
            fatG = 4.0,
            fiberG = 6.0,
            sugarG = 2.0,
            healthRating = HealthRating.GOOD,
            portionLabel = "1 bowl",
            simpleTip = "Healthy.",
            healthySwap = "",
            foodEmoji = "🍲",
            source = MealSource.QUICK,
            estimatedGrams = 200
        )
        val scaled = NutritionAccuracyEngine.scaleFoodToCalories(base, 300)
        assertEquals(300, scaled.calories)
        assertEquals(15.0, scaled.proteinG, 0.05)
        assertEquals(45.0, scaled.carbsG, 0.05)
        assertEquals(6.0, scaled.fatG, 0.05)
        assertEquals(300, scaled.estimatedGrams)
        assertTrue(scaled.aiBurnWalkMin > 0)

        // Hidden cooking oil (2 tsp = 80 kcal, 9g fat) must be accounted for when not listed as an item
        val withHiddenOil = NutritionAccuracyEngine.calibrate(
            rawCalories = 320,
            proteinG = 12.0,
            carbsG = 40.0,
            fatG = 6.0,
            fiberG = 2.0,
            items = listOf(
                ScannedItemDetail("Dal curry", 180, 160, "sauteed", proteinG = 9.0, carbsG = 24.0, fatG = 3.0),
                ScannedItemDetail("Chapati", 80, 160, "cooked", proteinG = 5.0, carbsG = 30.0, fatG = 2.0)
            ),
            reportedGrams = 260,
            reportedConfidence = ScanConfidence.HIGH,
            hiddenOilTsp = 2.0
        )
        assertTrue("Hidden oil should add fat & calories", withHiddenOil.fatG >= 14.0)
        assertTrue("Accuracy score should be high when items match", withHiddenOil.accuracyScore >= 85)
        assertTrue("Uncertainty range should surround calibrated calories", withHiddenOil.calorieRangeLow <= withHiddenOil.calories && withHiddenOil.calorieRangeHigh >= withHiddenOil.calories)

        // Physically impossible density (> 890 kcal/100g) must be fixed automatically
        val impossibleDensity = NutritionAccuracyEngine.calibrate(
            rawCalories = 1800,
            proteinG = 2.0,
            carbsG = 10.0,
            fatG = 190.0,
            fiberG = 0.0,
            items = listOf(ScannedItemDetail("Mystery snack", 100, 1800, "fried")),
            reportedGrams = 100,
            reportedConfidence = ScanConfidence.MEDIUM
        )
        assertEquals("Density fixed", impossibleDensity.accuracyBadge)
        assertTrue("Fixed kcal should be <= 900 for 100g food", impossibleDensity.calories <= 900)

        // Live per-ingredient recomputation updates calories, macros & grams accurately
        val meal = ScannedFoodResult(
            name = "Egg Rice",
            calories = 370,
            proteinG = 16.0,
            carbsG = 45.0,
            fatG = 12.0,
            fiberG = 1.0,
            sugarG = 1.0,
            healthRating = HealthRating.GOOD,
            portionLabel = "1 plate",
            simpleTip = "Balanced.",
            healthySwap = "",
            foodEmoji = "🍳",
            source = MealSource.SCAN,
            estimatedGrams = 260,
            items = listOf(
                ScannedItemDetail("Rice", 160, 210, "steamed", proteinG = 4.0, carbsG = 44.0, fatG = 1.0),
                ScannedItemDetail("Boiled eggs", 100, 160, "boiled", proteinG = 12.0, carbsG = 1.0, fatG = 11.0)
            )
        )
        val halfRiceDoubleEgg = NutritionAccuracyEngine.recomputeFromIngredients(meal, listOf(0.5, 2.0))
        assertEquals(425, halfRiceDoubleEgg.calories)
        assertEquals(280, halfRiceDoubleEgg.estimatedGrams)
        assertEquals(26.0, halfRiceDoubleEgg.proteinG, 0.1)
    }

    @Test
    fun simpleVisualGuides_andFineTuneButtons_meetAccessibility() {
        var lastSpoken = ""
        val sampleFood = ScannedFoodResult(
            name = "Oats Bowl",
            calories = 300,
            proteinG = 12.0,
            carbsG = 48.0,
            fatG = 6.0,
            fiberG = 6.0,
            sugarG = 4.0,
            healthRating = HealthRating.GOOD,
            portionLabel = "1 bowl",
            simpleTip = "Great breakfast.",
            healthySwap = "",
            foodEmoji = "🥣",
            source = MealSource.SCAN,
            estimatedGrams = 250,
            confidence = ScanConfidence.HIGH
        )
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TrafficLightLegendStrip(onSpeakText = { lastSpoken = it })
                    HandPortionGuideCard(onSpeakText = { lastSpoken = it })
                    ScanResultCard(
                        food = sampleFood,
                        previewBitmap = null,
                        dailyProteinGoal = 80L,
                        dailyCarbsGoal = 220L,
                        dailyFatGoal = 60L,
                        onSpeak = { _, _ -> },
                        onSave = { _, _, _, _, _ -> },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("guide_good").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(lastSpoken.contains("Green"))
        composeRule.onNodeWithTag("guide_ok").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(lastSpoken.contains("Yellow"))
        composeRule.onNodeWithTag("guide_limit").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(lastSpoken.contains("Red"))

        composeRule.onNodeWithTag("speak_hand_guide_button")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(lastSpoken.contains("hand guide"))

        composeRule.onNodeWithTag("fine_tune_kcal_minus")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("fine_tune_kcal_plus")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
    }

    @Test
    fun splashScreen_rendersAndSkipsOnTap() {
        var finished = false
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.LIGHT) {
                SplashScreen(
                    readyToAdvance = true,
                    onFinished = { finished = true }
                )
            }
        }
        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed().performClick()
        assertTrue("Tapping splash screen should advance immediately", finished)
    }

    @Test
    fun appDemoScreen_accessibilitySkipAndSceneNavigation() {
        var skipped = false
        var spoken = ""
        composeRule.setContent {
            SnapCalTheme(themeMode = ThemeMode.DARK) {
                AppDemoScreen(
                    isReplay = false,
                    onSpeakText = { spoken = it },
                    onSkipOrDone = { skipped = true }
                )
            }
        }
        composeRule.onNodeWithTag("demo_play_pause_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick() // pause timer so assertions are deterministic
        composeRule.onNodeWithTag("demo_speak_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue("Voice button should speak demo step", spoken.contains("Snap your food"))

        composeRule.onNodeWithTag("skip_demo_button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsDisplayed()

        // Step through all 4 scenes to final Start button
        repeat(3) {
            composeRule.onNodeWithTag("demo_next_button")
                .performScrollTo()
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeRule.onNodeWithTag("demo_play_pause_button").performClick()
        }
        composeRule.onNodeWithTag("demo_prev_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("demo_get_started_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)

        // Verify Skip button immediately dismisses demo
        composeRule.onNodeWithTag("skip_demo_button")
            .performScrollTo()
            .performClick()
        assertTrue("Skip button should exit demo", skipped)
    }
}
