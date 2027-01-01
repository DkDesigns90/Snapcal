package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSemanticPalette

val LocalBatterySaver = staticCompositionLocalOf { false }

/** Static cached ambient background with zero runtime frame overhead. */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val sem = LocalSemanticPalette.current
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cA = Offset(w * 0.18f, h * 0.12f)
                val rA = w * 0.85f
                val brushA = Brush.radialGradient(
                    colors = listOf(sem.auroraA.copy(alpha = if (sem.isDark) 0.10f else 0.12f), Color.Transparent),
                    center = cA,
                    radius = rA
                )
                val cB = Offset(w * 0.88f, h * 0.42f)
                val rB = w * 0.90f
                val brushB = Brush.radialGradient(
                    colors = listOf(sem.auroraB.copy(alpha = if (sem.isDark) 0.08f else 0.14f), Color.Transparent),
                    center = cB,
                    radius = rB
                )
                onDrawBehind {
                    drawCircle(brush = brushA, radius = rA, center = cA)
                    drawCircle(brush = brushB, radius = rB, center = cB)
                }
            },
        content = content
    )
}

/** Clean translucent surface card optimized for instant layout and crisp readability. */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color? = null,
    strong: Boolean = false,
    accentBorder: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val sem = LocalSemanticPalette.current
    val fillColor = when {
        tint != null -> tint.copy(alpha = if (sem.isDark) 0.34f else 0.72f)
        strong -> sem.glassSurfaceStrong
        else -> sem.glassSurface
    }
    val borderColor = accentBorder?.copy(alpha = 0.45f) ?: sem.glassBorderTop.copy(alpha = 0.75f)
    val shadowMod = if (!sem.isDark) {
        modifier.shadow(
            elevation = 4.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.04f),
            spotColor = Color.Black.copy(alpha = 0.05f)
        )
    } else {
        modifier
    }

    Box(
        modifier = shadowMod
            .clip(shape)
            .background(fillColor)
            .border(BorderStroke(1.dp, borderColor), shape),
        content = content
    )
}

/** Circular icon container with soft border. */
@Composable
fun LiquidGlassCircle(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val sem = LocalSemanticPalette.current
    val fill = tint ?: sem.glassSurfaceStrong
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(fill)
            .border(BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.75f)), CircleShape),
        content = content
    )
}

/** Fast static water-fill meter orb (no continuous animation loop). */
@Composable
fun LiquidWaterDropOrb(
    progress: Float,
    modifier: Modifier = Modifier,
    orbSize: Dp = 92.dp
) {
    val sem = LocalSemanticPalette.current
    val fill = progress.coerceIn(0f, 1f)
    val circlePath = remember { Path() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .background(sem.waterBg.copy(alpha = if (sem.isDark) 0.55f else 0.72f))
            .border(BorderStroke(1.5.dp, sem.waterFg.copy(alpha = 0.5f)), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            circlePath.reset()
            circlePath.addOval(Rect(0f, 0f, w, h))
            clipPath(circlePath) {
                val topY = h * (1f - fill)
                if (fill > 0f) {
                    drawRect(
                        color = sem.waterFg,
                        topLeft = Offset(0f, topY),
                        size = Size(w, h - topY)
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = w * 0.08f,
                    center = Offset(w * 0.28f, h * 0.22f)
                )
            }
        }
        Text(
            text = "${(fill * 100).toInt()}%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (fill > 0.48f) sem.onWaterSolid else sem.waterInk
        )
    }
}

/** Static indicator badge shown while scanning food. */
@Composable
fun LiquidScanPulseOrb(
    modifier: Modifier = Modifier,
    orbSize: Dp = 84.dp
) {
    val sem = LocalSemanticPalette.current
    val primary = MaterialTheme.colorScheme.primary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .background(primary.copy(alpha = 0.22f))
            .border(BorderStroke(2.dp, sem.accentInk.copy(alpha = 0.5f)), CircleShape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize * 0.72f)
                .clip(CircleShape)
                .background(primary)
        ) {
            Text(text = "🔍", fontSize = 26.sp)
        }
    }
}

data class LiquidNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/** Fast floating bottom navigation capsule with instant tab switching. */
@Composable
fun FloatingLiquidNavBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticPalette.current
    val pillShape = CircleShape

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = pillShape,
            color = sem.glassSurfaceStrong,
            shadowElevation = if (sem.isDark) 0.dp else 10.dp,
            border = BorderStroke(1.dp, sem.glassBorderTop.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val tabWidth = maxWidth / items.size.coerceAtLeast(1)

                Box(
                    modifier = Modifier
                        .offset(x = tabWidth * selectedIndex)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            BorderStroke(1.dp, sem.accentInk.copy(alpha = if (sem.isDark) 0.35f else 0.22f)),
                            CircleShape
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val contentColor = if (isSelected) sem.accentInk else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .semantics(mergeDescendants = true) {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .clickable { onSelect(index) }
                                .testTag(item.testTag)
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
