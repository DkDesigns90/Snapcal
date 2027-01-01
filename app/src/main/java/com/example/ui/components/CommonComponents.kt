package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HealthRating
import com.example.data.MealEntry
import com.example.data.MealImageCodec
import com.example.data.MealType
import com.example.data.PORTION_OPTIONS
import com.example.ui.theme.LocalSemanticPalette
import kotlin.math.roundToLong

@Composable
fun SnapCalDrawableImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Image(
        painter = painterResource(drawableRes),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun MealThumbnailBox(
    imageBase64: String?,
    emoji: String,
    foodName: String,
    backgroundColor: Color,
    boxSize: Dp = 52.dp,
    cornerRadius: Dp = 16.dp,
    emojiSize: TextUnit = 26.sp,
    modifier: Modifier = Modifier
) {
    val cached = remember(imageBase64) { MealImageCodec.getCachedThumbnail(imageBase64) }
    val bitmap by produceState(initialValue = cached, key1 = imageBase64) {
        if (value == null && !imageBase64.isNullOrBlank()) {
            value = MealImageCodec.decodeThumbnailAsync(imageBase64)
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Saved photo of $foodName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(text = emoji, fontSize = emojiSize)
        }
    }
}

@Composable
fun healthColorPair(rating: HealthRating): Pair<Color, Color> {
    val sem = LocalSemanticPalette.current
    return when (rating) {
        HealthRating.GOOD -> sem.goodFg to sem.goodBg
        HealthRating.OK -> sem.okFg to sem.okBg
        HealthRating.LIMIT -> sem.limitFg to sem.limitBg
    }
}

@Composable
fun TrafficLightBadge(
    rating: HealthRating,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val (fg, bg) = healthColorPair(rating)
    val icon = when (rating) {
        HealthRating.GOOD -> Icons.Rounded.SentimentSatisfied
        HealthRating.OK -> Icons.Rounded.SentimentNeutral
        HealthRating.LIMIT -> Icons.Rounded.Warning
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Health rating: ${rating.label}"
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (large) 8.dp else 5.dp),
            modifier = Modifier.padding(
                horizontal = if (large) 16.dp else 10.dp,
                vertical = if (large) 8.dp else 5.dp
            )
        ) {
            Box(
                modifier = Modifier
                    .size(if (large) 12.dp else 8.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (large) 22.dp else 16.dp)
            )
            Text(
                text = rating.label,
                color = fg,
                style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CalorieProgressRing(
    eaten: Long,
    goal: Long,
    modifier: Modifier = Modifier,
    ringSize: Dp = 200.dp,
    simpleMode: Boolean = true
) {
    val safeGoal = goal.coerceAtLeast(1L)
    val rawProgress = (eaten.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val isOver = eaten > safeGoal
    val isNear = eaten >= (safeGoal * 0.85f) && !isOver

    val sem = LocalSemanticPalette.current
    val arcColor = when {
        isOver -> sem.limitFg
        isNear -> sem.okFg
        else -> MaterialTheme.colorScheme.primary
    }
    val trackColor = if (sem.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    }
    val remaining = safeGoal - eaten
    val displayValue = (if (remaining >= 0) remaining else -remaining).toInt()

    val ringSummary = if (remaining >= 0) {
        "$eaten of $safeGoal calories eaten. $remaining calories left today."
    } else {
        "$eaten of $safeGoal calories eaten. ${-remaining} calories over goal."
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(ringSize)
            .semantics(mergeDescendants = true) {
                contentDescription = ringSummary
            }
    ) {
        // Inner translucent dewdrop sphere
        Box(
            modifier = Modifier
                .size(ringSize * 0.68f)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (sem.isDark) 0.10f else 0.72f),
                            sem.waterBg.copy(alpha = if (sem.isDark) 0.16f else 0.42f)
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(sem.glassBorderTop, sem.glassBorderBottom))
                    ),
                    CircleShape
                )
        )

        Canvas(modifier = Modifier.size(ringSize)) {
            val strokeWidth = 22.dp.toPx()
            val inset = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Soft full glass track
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            // Filled solid high-contrast arc
            if (rawProgress > 0.005f) {
                drawArc(
                    color = arcColor,
                    startAngle = 135f,
                    sweepAngle = 270f * rawProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = when {
                    isOver -> "⚠️"
                    isNear -> "👍"
                    else -> "💧"
                },
                fontSize = if (simpleMode) 26.sp else 22.sp
            )
            Text(
                text = if (remaining >= 0) "$displayValue" else "+$displayValue",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                color = if (isOver) sem.limitFg else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (remaining >= 0) "left today" else "over goal",
                style = MaterialTheme.typography.labelLarge,
                color = if (isOver) sem.limitFg else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = sem.glassSurfaceStrong,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "$eaten / $safeGoal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun MacroBarPill(
    emoji: String,
    label: String,
    currentG: Double,
    goalG: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    val progress = (currentG / goalG.coerceAtLeast(1L).toDouble()).toFloat().coerceIn(0f, 1f)
    Surface(
        color = sem.glassSurface.copy(alpha = if (sem.isDark) 0.50f else 0.72f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label: ${currentG.roundToLong()} of $goalG grams"
        }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = emoji, fontSize = 15.sp)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
            Text(
                text = "${currentG.roundToLong()} / ${goalG}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PortionChipSelector(
    selectedMultiplier: Double,
    onSelect: (Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PORTION_OPTIONS.forEach { opt ->
            val selected = kotlin.math.abs(selectedMultiplier - opt.multiplier) < 0.05
            val chipBg = if (selected) MaterialTheme.colorScheme.primary else sem.glassSurface
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = chipBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) Color.White.copy(alpha = 0.45f) else sem.glassBorderTop.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .semantics(mergeDescendants = true) {
                        this.selected = selected
                        role = Role.RadioButton
                        contentDescription = "${opt.label} portion, ${opt.handHint}"
                    }
                    .clickable { onSelect(opt.multiplier, opt.label) }
                    .testTag("portion_${opt.label.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Text(
                        text = opt.handHint,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun MealTypeSelectorRow(
    selected: MealType,
    onSelect: (MealType) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MealType.entries.forEach { type ->
            val isSelected = selected == type
            val chipBg = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else sem.glassSurface
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = chipBg,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.secondary else sem.glassBorderTop.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .semantics(mergeDescendants = true) {
                        this.selected = isSelected
                        role = Role.RadioButton
                        contentDescription = "${type.label} meal"
                    }
                    .clickable { onSelect(type) }
                    .testTag("meal_type_${type.name.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Text(text = type.emoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StepperControlRow(
    emoji: String,
    title: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    testTagPrefix: String
) {
    val sem = LocalSemanticPalette.current
    Surface(
        color = sem.glassSurface.copy(alpha = if (sem.isDark) 0.52f else 0.70f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(text = emoji, fontSize = 24.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(sem.glassSurfaceStrong)
                    .border(1.dp, sem.glassBorderTop.copy(alpha = 0.7f), CircleShape)
                    .testTag("${testTagPrefix}_minus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $title",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("${testTagPrefix}_plus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $title",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
fun EditMealDialog(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Long, String, Double) -> Unit,
    onDelete: () -> Unit
) {
    var selectedType by remember(meal.id) { mutableStateOf(meal.mealTypeEnum()) }
    var portionMult by remember(meal.id) { mutableDoubleStateOf(meal.portionMultiplier.coerceIn(0.5, 2.0)) }
    val baseCalories = remember(meal.id) {
        if (meal.portionMultiplier > 0.05) (meal.calories / meal.portionMultiplier).roundToLong() else meal.calories
    }
    var adjustedCalories by remember(meal.id) { mutableLongStateOf(meal.calories) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MealThumbnailBox(
                    imageBase64 = meal.imageBase64,
                    emoji = meal.foodEmoji,
                    foodName = meal.name,
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    boxSize = 44.dp,
                    cornerRadius = 12.dp,
                    emojiSize = 22.sp
                )
                Text(text = meal.name, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "$adjustedCalories cal",
                    style = MaterialTheme.typography.displayMedium,
                    color = LocalSemanticPalette.current.accentInk,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                PortionChipSelector(
                    selectedMultiplier = portionMult,
                    onSelect = { mult, _ ->
                        portionMult = mult
                        adjustedCalories = (baseCalories * mult).roundToLong().coerceIn(0L, 5000L)
                    }
                )
                MealTypeSelectorRow(
                    selected = selectedType,
                    onSelect = { selectedType = it }
                )
                StepperControlRow(
                    emoji = "🔥",
                    title = "Calories",
                    valueText = "$adjustedCalories",
                    onDecrease = { adjustedCalories = (adjustedCalories - 25L).coerceAtLeast(0L) },
                    onIncrease = { adjustedCalories = (adjustedCalories + 25L).coerceAtMost(5000L) },
                    testTagPrefix = "edit_meal_kcal"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val label = PORTION_OPTIONS.firstOrNull { kotlin.math.abs(it.multiplier - portionMult) < 0.05 }?.label
                        ?: meal.portionLabel
                    onSave(selectedType, meal.name, adjustedCalories, label, portionMult)
                },
                modifier = Modifier.testTag("save_meal_edit_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_meal_button")
                ) {
                    Text("Delete", color = LocalSemanticPalette.current.limitFg)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_meal_edit_button")
                ) {
                    Text("Close")
                }
            }
        }
    )
}
