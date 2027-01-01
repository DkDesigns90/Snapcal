package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSemanticPalette

/**
 * Color-coded tap-to-hear legend so users who prefer pictures over reading
 * immediately understand every green, yellow, and red food badge.
 */
@Composable
fun TrafficLightLegendStrip(
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LegendPill(
            dotEmoji = "🟢",
            title = "Good",
            subtitle = "Eat freely",
            fg = sem.goodFg,
            bg = sem.goodBg,
            spoken = "Green means Good. You can eat this freely.",
            tag = "guide_good",
            onSpeakText = onSpeakText,
            modifier = Modifier.weight(1f)
        )
        LegendPill(
            dotEmoji = "🟡",
            title = "Small",
            subtitle = "Medium size",
            fg = sem.okFg,
            bg = sem.okBg,
            spoken = "Yellow means Small. Eat a medium amount.",
            tag = "guide_ok",
            onSpeakText = onSpeakText,
            modifier = Modifier.weight(1f)
        )
        LegendPill(
            dotEmoji = "🔴",
            title = "Careful",
            subtitle = "Eat little",
            fg = sem.limitFg,
            bg = sem.limitBg,
            spoken = "Red means Careful. Eat only a little bit.",
            tag = "guide_limit",
            onSpeakText = onSpeakText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LegendPill(
    dotEmoji: String,
    title: String,
    subtitle: String,
    fg: Color,
    bg: Color,
    spoken: String,
    tag: String,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(20.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$title: $subtitle. Tap to hear."
            }
            .clickable { onSpeakText(spoken) }
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(text = dotEmoji, fontSize = 15.sp)
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Simple visual hand-size portion guide with audio playback so anyone can
 * judge plate portions accurately without a kitchen scale.
 */
@Composable
fun HandPortionGuideCard(
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Easy hand guide",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Check plate size with your hand",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiquidGlassCircle(
                    tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.72f else 0.9f)
                ) {
                    IconButton(
                        onClick = {
                            onSpeakText("Easy hand guide. One fist is one bowl of rice or curry. One palm is your protein size. One thumb is one spoon of oil.")
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_hand_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Hear hand portion guide",
                            tint = sem.accentInk
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HandGuideTile(
                    emoji = "✊",
                    title = "Fist",
                    subtitle = "1 bowl",
                    spoken = "One fist is about one bowl of rice or curry.",
                    onSpeakText = onSpeakText,
                    modifier = Modifier.weight(1f)
                )
                HandGuideTile(
                    emoji = "✋",
                    title = "Palm",
                    subtitle = "Protein",
                    spoken = "One flat palm is a good serving of egg, fish, dal, or meat.",
                    onSpeakText = onSpeakText,
                    modifier = Modifier.weight(1f)
                )
                HandGuideTile(
                    emoji = "👍",
                    title = "Thumb",
                    subtitle = "Oil",
                    spoken = "One thumb tip is about one spoon of cooking oil or butter.",
                    onSpeakText = onSpeakText,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HandGuideTile(
    emoji: String,
    title: String,
    subtitle: String,
    spoken: String,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (sem.isDark) 0.55f else 0.75f),
        border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.5f)),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$title equals $subtitle. Tap to hear."
            }
            .clickable { onSpeakText(spoken) }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.6f else 0.9f))
            ) {
                Text(text = emoji, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
