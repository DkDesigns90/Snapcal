package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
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
import com.example.data.ActivityLevel
import com.example.data.BiologicalSex
import com.example.data.GoalType
import com.example.data.HairGoal
import com.example.data.HealthCalculator
import com.example.data.HealthTag
import com.example.data.SkinGoal
import com.example.data.StressLevel
import com.example.data.UserProfile
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircle
import com.example.ui.components.StepperControlRow
import com.example.ui.theme.LocalSemanticPalette
import java.util.Locale
import kotlin.math.roundToInt

private val STEP_TITLES = listOf(
    "Tell us about you",
    "Your body & daily move",
    "Health & diet care",
    "Skin, hair & daily habits"
)

private val STEP_SUBTITLES = listOf(
    "Helps us pick your safe daily food target.",
    "We make easy calorie and water goals for you.",
    "So we can warn if a scanned food may cause issues.",
    "Get tailored skin care, hair care & lifestyle tips."
)

private val SPOKEN_GUIDES = listOf(
    "Step 1. Choose man, woman, or other. Set your age and height.",
    "Step 2. Set your weight, goal weight, daily walking level, and your main goal.",
    "Step 3. Tap any health or disease needs like low sugar, thyroid, acidity, or veg only.",
    "Step 4. Pick any skin care or hair care goals, your sleep hours, and stress level. Then tap Save to get your full plan."
)

private data class MultiChoiceItem<T>(
    val value: T,
    val emoji: String,
    val label: String,
    val description: String,
    val tag: String
)

private fun <T> toggleMultiChoice(current: List<T>, picked: T, noneValue: T): List<T> {
    if (picked == noneValue) return listOf(noneValue)
    val next = current.filter { it != noneValue }.toMutableList()
    if (picked in next) next.remove(picked) else next.add(picked)
    return if (next.isEmpty()) listOf(noneValue) else next
}

@Composable
fun HealthProfileScreen(
    existingProfile: UserProfile,
    isEditing: Boolean,
    isSaving: Boolean,
    onSpeakText: (String) -> Unit,
    onSave: (
        ageYears: Int,
        heightCm: Int,
        currentWeightKg: Double,
        targetWeightKg: Double,
        sex: BiologicalSex,
        activity: ActivityLevel,
        goal: GoalType,
        healthTags: List<HealthTag>,
        skinGoals: List<SkinGoal>,
        hairGoals: List<HairGoal>,
        sleepHours: Double,
        stressLevel: StressLevel
    ) -> Unit,
    onSkipOrClose: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var ageYears by remember(existingProfile) { mutableIntStateOf((existingProfile.ageYears ?: 30L).toInt()) }
    var heightCm by remember(existingProfile) { mutableIntStateOf((existingProfile.heightCm ?: 168L).toInt()) }
    var currentWeight by remember(existingProfile) { mutableDoubleStateOf(existingProfile.currentWeightKg ?: 70.0) }
    var targetWeight by remember(existingProfile) { mutableDoubleStateOf(existingProfile.targetWeightKg ?: 65.0) }
    var sex by remember(existingProfile) { mutableStateOf(BiologicalSex.safeParse(existingProfile.biologicalSex)) }
    var activity by remember(existingProfile) { mutableStateOf(ActivityLevel.safeParse(existingProfile.activityLevel)) }
    var goal by remember(existingProfile) { mutableStateOf(existingProfile.goalEnum()) }
    var selectedTags by remember(existingProfile) {
        val initial = existingProfile.healthTags()
        mutableStateOf(if (initial.isEmpty()) listOf(HealthTag.NONE) else initial)
    }
    var selectedSkin by remember(existingProfile) {
        val initial = existingProfile.skinGoalEnums()
        mutableStateOf(if (initial.isEmpty()) listOf(SkinGoal.NONE) else initial)
    }
    var selectedHair by remember(existingProfile) {
        val initial = existingProfile.hairGoalEnums()
        mutableStateOf(if (initial.isEmpty()) listOf(HairGoal.NONE) else initial)
    }
    var sleepHours by remember(existingProfile) { mutableDoubleStateOf(existingProfile.sleepHours ?: 7.0) }
    var stressLevel by remember(existingProfile) { mutableStateOf(existingProfile.stressLevelEnum()) }

    val previewTargets = remember(ageYears, heightCm, currentWeight, sex, activity, goal, selectedTags) {
        HealthCalculator.computeTargets(
            ageYears = ageYears,
            heightCm = heightCm,
            weightKg = currentWeight,
            sex = sex,
            activity = activity,
            goal = goal,
            healthTags = selectedTags
        )
    }

    val sem = LocalSemanticPalette.current
    val progressFraction = (step + 1) / 4f

    BackHandler {
        if (step > 0) step-- else if (isEditing) onSkipOrClose()
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step > 0 || isEditing) {
                    LiquidGlassCircle {
                        IconButton(
                            onClick = { if (step > 0) step-- else onSkipOrClose() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("health_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (step > 0) "Previous step" else "Close health profile"
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Step ${step + 1} of 4",
                        style = MaterialTheme.typography.labelLarge,
                        color = sem.accentInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))

                LiquidGlassCircle(tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.78f else 0.92f)) {
                    IconButton(
                        onClick = { onSpeakText(SPOKEN_GUIDES[step]) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_health_step_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Hear step instructions",
                            tint = sem.accentInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = STEP_TITLES[step],
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = STEP_SUBTITLES[step],
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (step) {
                            0 -> StepBasicBody(
                                sex = sex,
                                ageYears = ageYears,
                                heightCm = heightCm,
                                onSelectSex = { sex = it },
                                onChangeAge = { ageYears = it },
                                onChangeHeight = { heightCm = it }
                            )

                            1 -> StepWeightAndGoal(
                                currentWeight = currentWeight,
                                targetWeight = targetWeight,
                                activity = activity,
                                goal = goal,
                                onChangeCurrentWeight = { currentWeight = it },
                                onChangeTargetWeight = { targetWeight = it },
                                onSelectActivity = { activity = it },
                                onSelectGoal = { goal = it }
                            )

                            2 -> StepHealthTags(
                                selectedTags = selectedTags,
                                onToggleTag = { selectedTags = toggleMultiChoice(selectedTags, it, HealthTag.NONE) }
                            )

                            else -> StepSkinHairLifestyle(
                                selectedSkin = selectedSkin,
                                selectedHair = selectedHair,
                                sleepHours = sleepHours,
                                stressLevel = stressLevel,
                                onToggleSkin = { selectedSkin = toggleMultiChoice(selectedSkin, it, SkinGoal.NONE) },
                                onToggleHair = { selectedHair = toggleMultiChoice(selectedHair, it, HairGoal.NONE) },
                                onChangeSleep = { sleepHours = it },
                                onSelectStress = { stressLevel = it }
                            )
                        }
                    }
                }

                item {
                    TargetPreviewCard(
                        dailyCalories = previewTargets.dailyCalories,
                        dailyWaterCups = previewTargets.dailyWaterCups,
                        dailyProteinG = previewTargets.dailyProteinG
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), RoundedCornerShape(22.dp))
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = if (step < 3) "Next step" else "Save wellness profile and get my plan"
                    }
                    .clickable(enabled = !isSaving) {
                        if (step < 3) {
                            step++
                        } else {
                            onSave(
                                ageYears,
                                heightCm,
                                currentWeight,
                                targetWeight,
                                sex,
                                activity,
                                goal,
                                selectedTags,
                                selectedSkin,
                                selectedHair,
                                sleepHours,
                                stressLevel
                            )
                        }
                    }
                    .testTag("health_primary_button")
            ) {
                if (isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Making your plan...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (step < 3) "Next" else "Save & Get My Plan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Icon(
                            imageVector = if (step < 3) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (!isEditing) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onSkipOrClose,
                        enabled = !isSaving,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("health_skip_button")
                    ) {
                        Text(
                            text = "Skip for now",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBasicBody(
    sex: BiologicalSex,
    ageYears: Int,
    heightCm: Int,
    onSelectSex: (BiologicalSex) -> Unit,
    onChangeAge: (Int) -> Unit,
    onChangeHeight: (Int) -> Unit
) {
    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "I am", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BiologicalSex.entries.forEach { opt ->
                    RadioTileCard(
                        emoji = opt.emoji,
                        label = opt.label,
                        isSelected = sex == opt,
                        contentDescription = opt.label,
                        testTag = "health_sex_${opt.name.lowercase()}",
                        minHeightDp = 84,
                        onClick = { onSelectSex(opt) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepperControlRow(
                emoji = "🎂",
                title = "Your Age",
                valueText = "$ageYears yrs",
                onDecrease = { onChangeAge((ageYears - 1).coerceAtLeast(15)) },
                onIncrease = { onChangeAge((ageYears + 1).coerceAtMost(95)) },
                testTagPrefix = "health_age"
            )
            StepperControlRow(
                emoji = "📏",
                title = "Your Height",
                valueText = "$heightCm cm",
                onDecrease = { onChangeHeight((heightCm - 2).coerceAtLeast(120)) },
                onIncrease = { onChangeHeight((heightCm + 2).coerceAtMost(220)) },
                testTagPrefix = "health_height"
            )
        }
    }
}

@Composable
private fun StepWeightAndGoal(
    currentWeight: Double,
    targetWeight: Double,
    activity: ActivityLevel,
    goal: GoalType,
    onChangeCurrentWeight: (Double) -> Unit,
    onChangeTargetWeight: (Double) -> Unit,
    onSelectActivity: (ActivityLevel) -> Unit,
    onSelectGoal: (GoalType) -> Unit
) {
    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepperControlRow(
                emoji = "⚖️",
                title = "Weight Now",
                valueText = "${currentWeight.roundToInt()} kg",
                onDecrease = { onChangeCurrentWeight((currentWeight - 1.0).coerceAtLeast(30.0)) },
                onIncrease = { onChangeCurrentWeight((currentWeight + 1.0).coerceAtMost(250.0)) },
                testTagPrefix = "health_weight"
            )
            StepperControlRow(
                emoji = "🎯",
                title = "Goal Weight",
                valueText = "${targetWeight.roundToInt()} kg",
                onDecrease = { onChangeTargetWeight((targetWeight - 1.0).coerceAtLeast(30.0)) },
                onIncrease = { onChangeTargetWeight((targetWeight + 1.0).coerceAtMost(250.0)) },
                testTagPrefix = "health_target_weight"
            )
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "How much do you move?", style = MaterialTheme.typography.titleMedium)
            ActivityLevel.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { opt ->
                        RadioTileCard(
                            emoji = opt.emoji,
                            label = opt.label,
                            subtitle = opt.subtitle,
                            inlineEmoji = true,
                            isSelected = activity == opt,
                            contentDescription = "${opt.label}: ${opt.subtitle}",
                            testTag = "health_act_${opt.name.lowercase()}",
                            minHeightDp = 76,
                            onClick = { onSelectActivity(opt) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Your main goal", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalType.entries.forEach { opt ->
                    RadioTileCard(
                        emoji = opt.emoji,
                        label = opt.label,
                        isSelected = goal == opt,
                        contentDescription = "${opt.label}: ${opt.subtitle}",
                        testTag = "health_goal_${opt.name.lowercase()}",
                        minHeightDp = 78,
                        onClick = { onSelectGoal(opt) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepHealthTags(
    selectedTags: List<HealthTag>,
    onToggleTag: (HealthTag) -> Unit
) {
    val sem = LocalSemanticPalette.current
    val items = remember {
        HealthTag.entries.map {
            MultiChoiceItem(it, it.emoji, it.label, "${it.label}: ${it.ruleHint}", "health_tag_${it.name.lowercase()}")
        }
    }

    MultiChoiceGridCard(
        title = "Tap all that match you",
        items = items,
        selectedItems = selectedTags,
        minHeightDp = 66,
        onToggle = onToggleTag
    )

    Surface(
        color = sem.glassSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = sem.accentInk,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "Tips are general food & wellness guidance, not medical advice. Saved privately in your account.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepSkinHairLifestyle(
    selectedSkin: List<SkinGoal>,
    selectedHair: List<HairGoal>,
    sleepHours: Double,
    stressLevel: StressLevel,
    onToggleSkin: (SkinGoal) -> Unit,
    onToggleHair: (HairGoal) -> Unit,
    onChangeSleep: (Double) -> Unit,
    onSelectStress: (StressLevel) -> Unit
) {
    val skinItems = remember {
        SkinGoal.entries.map {
            MultiChoiceItem(it, it.emoji, it.label, "${it.label}: ${it.ruleHint}", "health_skin_${it.name.lowercase()}")
        }
    }
    val hairItems = remember {
        HairGoal.entries.map {
            MultiChoiceItem(it, it.emoji, it.label, "${it.label}: ${it.ruleHint}", "health_hair_${it.name.lowercase()}")
        }
    }

    MultiChoiceGridCard(
        title = "Skin Care Goals",
        items = skinItems,
        selectedItems = selectedSkin,
        minHeightDp = 60,
        onToggle = onToggleSkin
    )

    MultiChoiceGridCard(
        title = "Hair Care Goals",
        items = hairItems,
        selectedItems = selectedHair,
        minHeightDp = 60,
        onToggle = onToggleHair
    )

    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepperControlRow(
                emoji = "😴",
                title = "Sleep Hours",
                valueText = String.format(Locale.US, "%.1f hrs", sleepHours),
                onDecrease = { onChangeSleep((sleepHours - 0.5).coerceAtLeast(3.0)) },
                onIncrease = { onChangeSleep((sleepHours + 0.5).coerceAtMost(12.0)) },
                testTagPrefix = "health_sleep"
            )
            Text(text = "Daily Stress", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StressLevel.entries.forEach { opt ->
                    RadioTileCard(
                        emoji = opt.emoji,
                        label = opt.label,
                        isSelected = stressLevel == opt,
                        contentDescription = "${opt.label} stress",
                        testTag = "health_stress_${opt.name.lowercase()}",
                        minHeightDp = 66,
                        onClick = { onSelectStress(opt) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioTileCard(
    emoji: String,
    label: String,
    isSelected: Boolean,
    contentDescription: String,
    testTag: String,
    minHeightDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    inlineEmoji: Boolean = false
) {
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else sem.glassSurface,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) sem.accentInk else sem.glassBorderTop.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .heightIn(min = minHeightDp.dp)
            .clip(RoundedCornerShape(20.dp))
            .semantics(mergeDescendants = true) {
                selected = isSelected
                role = Role.RadioButton
                this.contentDescription = contentDescription
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            if (inlineEmoji) {
                Text(
                    text = "$emoji $label",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(text = emoji, fontSize = 24.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun <T> MultiChoiceGridCard(
    title: String,
    items: List<MultiChoiceItem<T>>,
    selectedItems: List<T>,
    minHeightDp: Int,
    onToggle: (T) -> Unit
) {
    val sem = LocalSemanticPalette.current
    LiquidGlassCard(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            items.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item ->
                        val isSelected = item.value in selectedItems
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else sem.glassSurface,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) sem.accentInk else sem.glassBorderTop.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = minHeightDp.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .semantics(mergeDescendants = true) {
                                    role = Role.Checkbox
                                    contentDescription = item.description
                                    stateDescription = if (isSelected) "Selected" else "Not selected"
                                }
                                .clickable { onToggle(item.value) }
                                .testTag(item.tag)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(text = item.emoji, fontSize = 20.sp)
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = sem.accentInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetPreviewCard(
    dailyCalories: Long,
    dailyWaterCups: Long,
    dailyProteinG: Long
) {
    val sem = LocalSemanticPalette.current
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        tint = sem.waterBg.copy(alpha = if (sem.isDark) 0.35f else 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Your daily plan preview: $dailyCalories calories and $dailyWaterCups water cups"
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 14.dp)
        ) {
            PreviewMetric("$dailyCalories cal", "Daily Goal", sem.accentInk)
            PreviewMetric("$dailyWaterCups cups", "Water / Day", sem.waterFg)
            PreviewMetric("${dailyProteinG}g", "Strong", sem.protein)
        }
    }
}

@Composable
private fun PreviewMetric(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
