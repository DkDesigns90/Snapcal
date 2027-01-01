package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityLevel
import com.example.data.BiologicalSex
import com.example.data.FavoriteFood
import com.example.data.GoalType
import com.example.data.ThemeMode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MealThumbnailBox
import com.example.ui.components.StepperControlRow
import com.example.ui.components.TrafficLightBadge
import com.example.ui.theme.LocalSemanticPalette
import com.example.viewmodel.SnapCalSnapshot
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    snapshot: SnapCalSnapshot,
    userEmail: String?,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleSimpleMode: (Boolean) -> Unit,
    batterySaverMode: Boolean = false,
    onToggleBatterySaver: (Boolean) -> Unit = {},
    onSelectGoal: (GoalType) -> Unit,
    onChangeCalorieGoal: (Long) -> Unit,
    onChangeWaterGoal: (Long) -> Unit,
    onChangeCurrentWeight: (Double) -> Unit,
    onChangeTargetWeight: (Double) -> Unit,
    onEditHealthProfile: () -> Unit = {},
    onWatchDemo: () -> Unit = {},
    onDeleteFavorite: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val profile = snapshot.profile
    val curWeight = profile.currentWeightKg ?: 70.0
    val tgtWeight = profile.targetWeightKg ?: 65.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                strong = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = profile.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // My Health Profile Card
        item {
            val sem = LocalSemanticPalette.current
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = sem.accentInk,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "My Health Profile",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (profile.healthProfileCompleted) {
                        val sexLabel = BiologicalSex.safeParse(profile.biologicalSex).label
                        val actLabel = ActivityLevel.safeParse(profile.activityLevel).label
                        val ageStr = profile.ageYears?.let { "$it yrs" } ?: "—"
                        val heightStr = profile.heightCm?.let { "${it} cm" } ?: "—"
                        val tagsText = profile.healthTags()
                            .joinToString(" • ") { "${it.emoji} ${it.label}" }
                            .ifBlank { "✅ No Limits" }
                        val skinText = profile.skinGoalEnums()
                            .filter { it.name != "NONE" }
                            .joinToString(" • ") { "${it.emoji} ${it.label}" }
                        val hairText = profile.hairGoalEnums()
                            .filter { it.name != "NONE" }
                            .joinToString(" • ") { "${it.emoji} ${it.label}" }
                        val sleepStr = profile.sleepHours?.let {
                            String.format(java.util.Locale.US, "😴 %.1fh sleep", it)
                        }
                        val stressStr = profile.stressLevel?.let {
                            val s = profile.stressLevelEnum()
                            "${s.emoji} ${s.label} stress"
                        }
                        Text(
                            text = "$sexLabel • $ageStr • $heightStr • $actLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tagsText,
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.accentInk
                        )
                        if (skinText.isNotBlank() || hairText.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    skinText.takeIf { it.isNotBlank() }?.let { "Skin: $it" },
                                    hairText.takeIf { it.isNotBlank() }?.let { "Hair: $it" }
                                ).joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (sleepStr != null || stressStr != null) {
                            Text(
                                text = listOfNotNull(sleepStr, stressStr).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!profile.aiHealthSummary.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = sem.glassSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = profile.aiHealthSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Add your age, height, weight & health needs so AI gives smarter food tips.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onEditHealthProfile,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_health_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = sem.accentInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile.healthProfileCompleted) "Update Health Info" else "Set Up Health Info",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Modern Look / Theme Mode Card
        item {
            val sem = LocalSemanticPalette.current
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "App Look",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val options = listOf(
                            Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, "Auto"),
                            Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, "Light"),
                            Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, "Dark")
                        )
                        options.forEach { (mode, icon, label) ->
                            val selected = themeMode == mode
                            val pillColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                sem.glassSurface
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = pillColor,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) sem.accentInk else sem.glassBorderTop.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .semantics(mergeDescendants = true) {
                                        this.selected = selected
                                        role = Role.RadioButton
                                        contentDescription = "$label theme"
                                    }
                                    .clickable { onSelectThemeMode(mode) }
                                    .testTag("theme_${mode.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            sem.accentInk
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Easy Help Toggles
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Easy Help",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )

                    ToggleRowCard(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Speak Out Loud",
                        subtitle = "Read calories and colors",
                        checked = profile.voiceReadoutEnabled,
                        onCheckedChange = { enabled ->
                            onToggleVoice(enabled)
                            if (enabled) onSpeakText("Voice help is turned on.")
                        },
                        testTag = "toggle_voice_readout"
                    )

                    ToggleRowCard(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Simple Mode",
                        subtitle = "Easy words & big icons",
                        checked = profile.simpleModeEnabled,
                        onCheckedChange = onToggleSimpleMode,
                        testTag = "toggle_simple_mode"
                    )

                    ToggleRowCard(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Battery Saver",
                        subtitle = "Calm motion & smaller fast scans",
                        checked = batterySaverMode,
                        onCheckedChange = onToggleBatterySaver,
                        testTag = "toggle_battery_saver"
                    )

                    OutlinedButton(
                        onClick = onWatchDemo,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("watch_demo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = LocalSemanticPalette.current.accentInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Watch App Demo",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Visual Goal Picker
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "My Goal",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoalType.entries.forEach { goal ->
                            val selected = profile.goalEnum() == goal
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = if (selected) BorderStroke(2.dp, LocalSemanticPalette.current.accentInk) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .semantics(mergeDescendants = true) {
                                        this.selected = selected
                                        role = Role.RadioButton
                                        contentDescription = "${goal.label}: ${goal.subtitle}"
                                    }
                                    .clickable { onSelectGoal(goal) }
                                    .testTag("goal_${goal.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp)
                                ) {
                                    Text(text = goal.emoji, fontSize = 26.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = goal.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = goal.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Target Steppers
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Targets",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )

                    StepperControlRow(
                        emoji = "🔥",
                        title = "Calories / Day",
                        valueText = "${profile.dailyCalorieGoal}",
                        onDecrease = { onChangeCalorieGoal((profile.dailyCalorieGoal - 100L).coerceAtLeast(1000L)) },
                        onIncrease = { onChangeCalorieGoal((profile.dailyCalorieGoal + 100L).coerceAtMost(5000L)) },
                        testTagPrefix = "goal_kcal"
                    )

                    StepperControlRow(
                        emoji = "💧",
                        title = "Water Cups",
                        valueText = "${profile.dailyWaterGoal} cups",
                        onDecrease = { onChangeWaterGoal((profile.dailyWaterGoal - 1L).coerceAtLeast(4L)) },
                        onIncrease = { onChangeWaterGoal((profile.dailyWaterGoal + 1L).coerceAtMost(12L)) },
                        testTagPrefix = "goal_water"
                    )

                    StepperControlRow(
                        emoji = "⚖️",
                        title = "Current Weight",
                        valueText = "${curWeight.roundToInt()} kg",
                        onDecrease = { onChangeCurrentWeight((curWeight - 1.0).coerceAtLeast(25.0)) },
                        onIncrease = { onChangeCurrentWeight((curWeight + 1.0).coerceAtMost(300.0)) },
                        testTagPrefix = "current_weight"
                    )

                    StepperControlRow(
                        emoji = "🎯",
                        title = "Goal Weight",
                        valueText = "${tgtWeight.roundToInt()} kg",
                        onDecrease = { onChangeTargetWeight((tgtWeight - 1.0).coerceAtLeast(25.0)) },
                        onIncrease = { onChangeTargetWeight((tgtWeight + 1.0).coerceAtMost(300.0)) },
                        testTagPrefix = "target_weight"
                    )
                }
            }
        }

        // Saved Favorites Manager
        if (snapshot.favorites.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Saved Favorites",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
            items(snapshot.favorites, key = { it.id }) { fav ->
                FavoriteRowCard(fav = fav, onDelete = { onDeleteFavorite(fav.id) })
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sign_out_button")
            ) {
                val limitColor = LocalSemanticPalette.current.limitFg
                Icon(
                    Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = limitColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge,
                    color = limitColor
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ToggleRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            )
        }
    }
}

@Composable
private fun FavoriteRowCard(
    fav: FavoriteFood,
    onDelete: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            MealThumbnailBox(
                imageBase64 = fav.imageBase64,
                emoji = fav.foodEmoji,
                foodName = fav.name,
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                boxSize = 48.dp,
                cornerRadius = 14.dp,
                emojiSize = 24.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fav.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrafficLightBadge(rating = fav.healthEnum())
                    Text(
                        text = "${fav.calories} cal",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalSemanticPalette.current.accentInk
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_fav_${fav.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${fav.name}",
                    tint = LocalSemanticPalette.current.limitFg
                )
            }
        }
    }
}
