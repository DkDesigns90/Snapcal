package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HealthRating
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircle
import com.example.ui.components.LiquidWaterDropOrb
import com.example.ui.components.SnapCalDrawableImage
import com.example.ui.components.TrafficLightBadge
import com.example.ui.theme.LocalSemanticPalette
import kotlinx.coroutines.delay

private const val SPLASH_DURATION_MS = 120L
private const val DEMO_SCENE_DURATION_MS = 3500L

private data class DemoScene(
    val title: String,
    val subtitle: String,
    val spokenText: String,
    val tagLabel: String,
    val emoji: String
)

private val DEMO_SCENES = listOf(
    DemoScene(
        title = "Snap your food",
        subtitle = "Point your camera. SnapCal spots every item on your plate.",
        spokenText = "Step one: Snap your food. Point your camera and SnapCal spots every item on your plate.",
        tagLabel = "1 • Scan",
        emoji = "📸"
    ),
    DemoScene(
        title = "Simple color answer",
        subtitle = "Green is good, yellow is small, red means eat a little.",
        spokenText = "Step two: Simple color answer. Green is good, yellow is small, red means eat a little.",
        tagLabel = "2 • Check",
        emoji = "🟢"
    ),
    DemoScene(
        title = "Personal tips & water",
        subtitle = "Get advice for your goal, track water cups, and see walk time.",
        spokenText = "Step three: Personal tips and water. Get advice for your goal, track water cups, and see walk time.",
        tagLabel = "3 • Guide",
        emoji = "💧"
    ),
    DemoScene(
        title = "Track & hear out loud",
        subtitle = "Follow your 7-day chart and tap any speaker to listen.",
        spokenText = "Step four: Track and hear out loud. Follow your seven day chart and tap any speaker to listen.",
        tagLabel = "4 • Listen",
        emoji = "🔊"
    )
)

/**
 * Fast, static branded splash screen with zero animation overhead.
 * Advances automatically after a short moment or immediately on tap.
 */
@Composable
fun SplashScreen(
    readyToAdvance: Boolean = true,
    onFinished: () -> Unit
) {
    val sem = LocalSemanticPalette.current
    var minDelayDone by remember { mutableStateOf(false) }
    var triggered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MS)
        minDelayDone = true
    }
    LaunchedEffect(minDelayDone, readyToAdvance) {
        if (minDelayDone && readyToAdvance && !triggered) {
            triggered = true
            onFinished()
        }
    }

    LiquidGlassBackdrop {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (readyToAdvance && !triggered) {
                        triggered = true
                        onFinished()
                    }
                }
                .testTag("splash_screen")
                .semantics { contentDescription = "SnapCal is starting" }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = sem.glassSurfaceStrong,
                    border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(132.dp)
                ) {
                    SnapCalDrawableImage(
                        drawableRes = R.drawable.snapcal_app_icon_1798695430907,
                        contentDescription = "SnapCal logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(30.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "SnapCal",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.78f else 0.92f),
                    border = BorderStroke(1.dp, sem.accentInk.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "Snap • See • Eat Smart",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = sem.accentInk,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }

            Text(
                text = "Tap to skip",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            )
        }
    }
}

/**
 * Fast, lightweight 4-step visual quick guide with zero animations.
 * Keeps auto-advance toggle, voice readout, navigation buttons, and Skip.
 */
@Composable
fun AppDemoScreen(
    isReplay: Boolean = false,
    onSpeakText: (String) -> Unit,
    onSkipOrDone: () -> Unit
) {
    BackHandler { onSkipOrDone() }

    val sem = LocalSemanticPalette.current
    var sceneIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var finished by remember { mutableStateOf(false) }

    val activeScene = DEMO_SCENES[sceneIndex]

    LaunchedEffect(sceneIndex, isPlaying, finished) {
        if (finished || !isPlaying) return@LaunchedEffect
        delay(DEMO_SCENE_DURATION_MS)
        if (sceneIndex < DEMO_SCENES.lastIndex) {
            sceneIndex += 1
        } else {
            finished = true
            isPlaying = false
        }
    }

    fun jumpToScene(nextIndex: Int) {
        sceneIndex = nextIndex.coerceIn(0, DEMO_SCENES.lastIndex)
        finished = false
    }

    LiquidGlassBackdrop {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Static step progress bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DEMO_SCENES.indices.forEach { idx ->
                        val active = idx <= sceneIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                )
                        )
                    }
                }

                // Header controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassCircle {
                        IconButton(
                            onClick = {
                                if (finished) {
                                    isPlaying = true
                                    jumpToScene(0)
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("demo_play_pause_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    finished -> Icons.Rounded.Replay
                                    isPlaying -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = when {
                                    finished -> "Replay demo"
                                    isPlaying -> "Pause demo"
                                    else -> "Play demo"
                                },
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReplay) "Quick App Demo" else "Welcome to SnapCal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${sceneIndex + 1} of ${DEMO_SCENES.size} • ${activeScene.tagLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.accentInk
                        )
                    }
                    LiquidGlassCircle(
                        tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.72f else 0.9f)
                    ) {
                        IconButton(
                            onClick = { onSpeakText(activeScene.spokenText) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("demo_speak_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Hear demo step",
                                tint = sem.accentInk
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        onClick = onSkipOrDone,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("skip_demo_button")
                            .semantics { contentDescription = "Skip demo video" }
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Instant Scene Card
                LiquidGlassCard(
                    shape = RoundedCornerShape(32.dp),
                    strong = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.95f)
                ) {
                    when (sceneIndex) {
                        0 -> DemoSceneScan()
                        1 -> DemoSceneColorAnswer()
                        2 -> DemoScenePersonalWater()
                        else -> DemoSceneChartVoice()
                    }
                }

                // Caption card
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "${activeScene.emoji} ${activeScene.title}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeScene.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { jumpToScene(sceneIndex - 1) },
                        enabled = sceneIndex > 0,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .widthIn(min = 104.dp)
                            .testTag("demo_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back", style = MaterialTheme.typography.titleSmall)
                    }

                    Button(
                        onClick = {
                            if (sceneIndex < DEMO_SCENES.lastIndex) {
                                jumpToScene(sceneIndex + 1)
                            } else {
                                onSkipOrDone()
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag(if (sceneIndex < DEMO_SCENES.lastIndex) "demo_next_button" else "demo_get_started_button")
                    ) {
                        val isLast = sceneIndex == DEMO_SCENES.lastIndex
                        Text(
                            text = if (isLast) {
                                if (isReplay) "Done" else "Start SnapCal"
                            } else {
                                "Next"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DemoSceneScan() {
    val sem = LocalSemanticPalette.current
    Box(modifier = Modifier.fillMaxSize()) {
        SnapCalDrawableImage(
            drawableRes = R.drawable.snapcal_scan_guide_1798695432602,
            contentDescription = "Sample meal photo being scanned",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.56f)
                        )
                    )
                )
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AI Food Scan",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            DemoFloatingPill(text = "🍗 Chicken • 185 cal", accent = sem.goodFg)
            DemoFloatingPill(text = "🍚 Rice • 210 cal", accent = sem.okFg)
            DemoFloatingPill(text = "🥗 Greens • 45 cal", accent = sem.goodFg)
        }
    }
}

@Composable
private fun DemoFloatingPill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.74f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.75f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DemoSceneColorAnswer() {
    val sem = LocalSemanticPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = sem.glassSurface,
            border = BorderStroke(1.5.dp, sem.goodFg.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrafficLightBadge(rating = HealthRating.GOOD, large = true)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Math verified",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = sem.accentInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = "440 cal",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                    color = sem.goodFg
                )
                Text(
                    text = "Rice & Chicken • ✊ 1 bowl",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DemoColorChip("🟢 Good", "Freely", sem.goodFg, sem.goodBg, Modifier.weight(1f))
            DemoColorChip("🟡 Small", "Medium", sem.okFg, sem.okBg, Modifier.weight(1f))
            DemoColorChip("🔴 Careful", "A little", sem.limitFg, sem.limitBg, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DemoColorChip(
    title: String,
    sub: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.5.dp, fg.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg)
            Text(text = sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DemoScenePersonalWater() {
    val sem = LocalSemanticPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        LiquidWaterDropOrb(progress = 0.75f, orbSize = 132.dp)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "6 / 8 Cups Water",
            style = MaterialTheme.typography.headlineMedium,
            color = sem.waterFg
        )
        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = sem.goodBg,
            border = BorderStroke(1.5.dp, sem.goodFg.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsWalk,
                    contentDescription = null,
                    tint = sem.goodFg,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Great match for your goal!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = sem.goodFg
                    )
                    Text(
                        text = "~28 min walk burns this meal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoSceneChartVoice() {
    val sem = LocalSemanticPalette.current
    val bars = remember { listOf(0.55f, 0.72f, 0.48f, 0.88f, 0.64f, 0.94f, 0.78f) }
    val days = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(66.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = sem.accentInk,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Speaks out loud in plain words",
            style = MaterialTheme.typography.labelLarge,
            color = sem.accentInk
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(sem.glassSurface)
                .border(1.dp, sem.glassBorderTop.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { idx, heightFrac ->
                val isPeak = idx == 5
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .fillMaxHeight(heightFrac)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    if (isPeak) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = days[idx],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
