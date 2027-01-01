package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiHealthAdvice
import com.example.data.AiMealIdea
import com.example.data.UserProfile
import com.example.ui.theme.LocalSemanticPalette
import com.example.viewmodel.AiCoachUiState

@Composable
fun AiCoachHomeCard(
    profile: UserProfile,
    coachState: AiCoachUiState,
    onAskAi: () -> Unit,
    onOpenHealthProfile: () -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    LiquidGlassCard(
        shape = RoundedCornerShape(30.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = sem.accentInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Food Helper",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (profile.healthProfileCompleted) {
                            "Tips made for your health"
                        } else {
                            "Add health info for smarter tips"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val speakableText = when (coachState) {
                    is AiCoachUiState.Ready -> buildString {
                        append(coachState.advice.headline).append(". ")
                        append(coachState.advice.dailyTip).append(" ")
                        if (coachState.advice.mealIdeas.isNotEmpty()) {
                            append("Next meal ideas: ")
                            append(coachState.advice.mealIdeas.joinToString(", ") { "${it.title}, about ${it.estimatedKcal} calories" })
                        }
                    }
                    else -> profile.aiHealthSummary ?: "Tap Ask AI to get meal suggestions for your health."
                }
                LiquidGlassCircle {
                    IconButton(
                        onClick = { onSpeakText(speakableText) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_ai_coach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Hear AI suggestion",
                            tint = sem.accentInk
                        )
                    }
                }
            }

            if (!profile.healthProfileCompleted) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.55f else 0.72f),
                    border = BorderStroke(1.dp, sem.accentInk.copy(alpha = 0.35f)),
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
                            text = "Tell us age, weight & health needs once for smart food warnings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = onOpenHealthProfile,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("complete_health_profile_cta")
                ) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set Up Health Profile", fontWeight = FontWeight.Bold)
                }
            } else {
                when (val state = coachState) {
                    AiCoachUiState.Idle -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!profile.aiHealthSummary.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = sem.glassSurface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = profile.aiHealthSummary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = onAskAi,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("ai_suggest_meal_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("What should I eat next?", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        AiCoachUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite }
                            ) {
                                LiquidScanPulseOrb(orbSize = 54.dp)
                                Column {
                                    Text(
                                        text = "Thinking for your health...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Checking your calories & food rules",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is AiCoachUiState.Error -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = sem.limitBg,
                                    border = BorderStroke(1.dp, sem.limitFg.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = sem.limitFg)
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sem.limitFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onAskAi,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_coach_retry_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Try Again")
                                }
                            }
                        }

                    is AiCoachUiState.Ready -> {
                        AiCoachAdviceContent(
                            advice = state.advice,
                            onRefresh = onAskAi
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCoachAdviceContent(
    advice: AiHealthAdvice,
    onRefresh: () -> Unit
) {
    val sem = LocalSemanticPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (advice.headline.isNotBlank()) {
            Text(
                text = advice.headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = sem.accentInk
            )
        }
        if (advice.dailyTip.isNotBlank()) {
            Text(
                text = advice.dailyTip,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (advice.waterTip.isNotBlank()) {
                MiniCoachPill(
                    icon = Icons.Rounded.WaterDrop,
                    text = advice.waterTip,
                    tint = sem.waterFg,
                    modifier = Modifier.weight(1f)
                )
            }
            if (advice.walkTip.isNotBlank()) {
                MiniCoachPill(
                    icon = Icons.Rounded.DirectionsWalk,
                    text = advice.walkTip,
                    tint = sem.accentInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (advice.avoidTip.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sem.okBg.copy(alpha = if (sem.isDark) 0.55f else 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Limit: ${advice.avoidTip}",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.okFg,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (advice.mealIdeas.isNotEmpty()) {
            Text(
                text = "Best Next Meals",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            advice.mealIdeas.forEach { idea ->
                MealIdeaRow(idea = idea)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "General wellness tips, not medical advice.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_suggest_refresh_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MiniCoachPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = sem.glassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MealIdeaRow(idea: AiMealIdea) {
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = sem.glassSurfaceStrong,
        border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${idea.title}, about ${idea.estimatedKcal} calories, ${idea.portionHint}. ${idea.whyGood}"
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(text = idea.emoji, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = idea.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${idea.portionHint} • ${idea.whyGood}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${idea.estimatedKcal} cal",
                style = MaterialTheme.typography.labelLarge,
                color = sem.accentInk
            )
        }
    }
}
