package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BurnActivity
import com.example.data.DiseaseSafetyItem
import com.example.data.FitVerdict
import com.example.ui.theme.LocalSemanticPalette

/**
 * Displays exact exercise minutes needed to burn a scanned meal's calories,
 * with a one-tap action to log a 10-minute walk right away.
 */
@Composable
fun CalorieBurnPlanCard(
    totalCalories: Int,
    unhealthyCalories: Int,
    activities: List<BurnActivity>,
    exerciseSuggestion: String,
    onSpeakBurnPlan: () -> Unit,
    onLogWalkMinutes: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    val hasExcess = unhealthyCalories >= 40
    val headerBg = if (hasExcess) sem.okBg else sem.waterBg
    val headerFg = if (hasExcess) sem.okFg else sem.waterInk

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = sem.glassSurface,
        border = BorderStroke(1.dp, headerFg.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("calorie_burn_plan_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(headerBg)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = headerFg,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasExcess) "Burn Extra Calories" else "Burn This Food",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hasExcess) {
                            "~$unhealthyCalories extra cal (of $totalCalories total)"
                        } else {
                            "Easy moves to burn $totalCalories cal"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = headerFg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(
                    onClick = onSpeakBurnPlan,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("speak_burn_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Hear exercise burn plan",
                        tint = headerFg
                    )
                }
            }

            if (exerciseSuggestion.isNotBlank()) {
                Text(
                    text = exerciseSuggestion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            activities.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { act ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (sem.isDark) 0.7f else 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "${act.label}: about ${act.minutes} minutes, ${act.detail}"
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(text = act.emoji, fontSize = 20.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${act.minutes} min",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = act.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = act.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

            if (onLogWalkMinutes != null) {
                Button(
                    onClick = { onLogWalkMinutes(10L) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("log_burn_walk_10m_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log +10 min walk now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Simple checklist showing how to protect your health when eating ANY food.
 */
@Composable
fun HealthProtectionCard(
    tips: List<String>,
    onSpeakTips: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (tips.isEmpty()) return
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = sem.goodBg,
        border = BorderStroke(1.dp, sem.goodFg.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("health_protection_card")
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
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = sem.goodFg,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Protect Your Health",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = sem.goodFg,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onSpeakTips,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("speak_protect_tips_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Hear health protection tips",
                        tint = sem.goodFg
                    )
                }
            }
            tips.forEach { tip ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = sem.goodFg
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Per-disease safety verdict list so users with pre-existing conditions
 * immediately see Safe / Eat Small / Avoid for each condition they saved.
 */
@Composable
fun DiseaseSafetyCheckCard(
    items: List<DiseaseSafetyItem>,
    onEditHealthProfile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = sem.glassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("disease_safety_check_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    text = "Safe for Your Conditions?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = "Add any conditions (Diabetes, High BP, Heart, Thyroid, Acidity, or Allergies) to get instant Safe / Avoid checks on every meal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onEditHealthProfile != null) {
                    OutlinedButton(
                        onClick = onEditHealthProfile,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_conditions_from_scan_button")
                    ) {
                        Text(
                            text = "Add My Health Conditions",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                items.forEach { item ->
                    val (fg, bg, verdictLabel) = when (item.verdict) {
                        FitVerdict.GREAT -> Triple(sem.goodFg, sem.goodBg, "Safe")
                        FitVerdict.MODERATE -> Triple(sem.okFg, sem.okBg, "Small")
                        FitVerdict.CAREFUL -> Triple(sem.limitFg, sem.limitBg, "Avoid")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                contentDescription = "${item.conditionLabel}: $verdictLabel. ${item.reason}"
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Text(text = item.emoji, fontSize = 18.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.conditionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = verdictLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
