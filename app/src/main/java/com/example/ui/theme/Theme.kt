package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

@Immutable
data class SemanticPalette(
    val goodFg: Color,
    val goodBg: Color,
    val okFg: Color,
    val okBg: Color,
    val limitFg: Color,
    val limitBg: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val waterFg: Color,
    val waterDeep: Color,
    val waterBg: Color,
    val waterInk: Color,
    val onWaterSolid: Color,
    val accentInk: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val auroraA: Color,
    val auroraB: Color,
    val auroraC: Color,
    val isDark: Boolean
)

private val LightSemanticPalette = SemanticPalette(
    goodFg = TrafficGoodLight,
    goodBg = TrafficGoodBgLight,
    okFg = TrafficOkLight,
    okBg = TrafficOkBgLight,
    limitFg = TrafficLimitLight,
    limitBg = TrafficLimitBgLight,
    protein = MacroProteinLight,
    carbs = MacroCarbsLight,
    fat = MacroFatLight,
    waterFg = WaterBlue,
    waterDeep = WaterBlueDeep,
    waterBg = WaterBlueContainer,
    waterInk = WaterBlueDeep,
    onWaterSolid = Color.White,
    accentInk = LeafGreenDark,
    glassSurface = GlassSurfaceLight,
    glassSurfaceStrong = GlassSurfaceStrongLight,
    glassBorderTop = GlassBorderTopLight,
    glassBorderBottom = GlassBorderBottomLight,
    auroraA = AuroraMintLight,
    auroraB = AuroraSkyLight,
    auroraC = AuroraPeachLight,
    isDark = false
)

private val DarkSemanticPalette = SemanticPalette(
    goodFg = TrafficGoodDark,
    goodBg = TrafficGoodBgDark,
    okFg = TrafficOkDark,
    okBg = TrafficOkBgDark,
    limitFg = TrafficLimitDark,
    limitBg = TrafficLimitBgDark,
    protein = MacroProteinDark,
    carbs = MacroCarbsDark,
    fat = MacroFatDark,
    waterFg = DarkWaterBlue,
    waterDeep = DarkWaterInk,
    waterBg = DarkWaterContainer,
    waterInk = DarkWaterInk,
    onWaterSolid = OnWaterBlueContainer,
    accentInk = DarkLeafGreen,
    glassSurface = GlassSurfaceDark,
    glassSurfaceStrong = GlassSurfaceStrongDark,
    glassBorderTop = GlassBorderTopDark,
    glassBorderBottom = GlassBorderBottomDark,
    auroraA = AuroraMintDark,
    auroraB = AuroraSkyDark,
    auroraC = AuroraVioletDark,
    isDark = true
)

val LocalSemanticPalette = staticCompositionLocalOf { LightSemanticPalette }

private val LightColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = InkDark,
    primaryContainer = LeafGreenContainer,
    onPrimaryContainer = OnLeafGreenContainer,
    secondary = SunAmber,
    onSecondary = Color.White,
    secondaryContainer = SunAmberContainer,
    onSecondaryContainer = OnSunAmberContainer,
    tertiary = WaterBlue,
    onTertiary = Color.White,
    tertiaryContainer = WaterBlueContainer,
    onTertiaryContainer = OnWaterBlueContainer,
    background = CreamCanvas,
    onBackground = InkDark,
    surface = WarmCardWhite,
    onSurface = InkDark,
    surfaceVariant = SoftOatSurface,
    onSurfaceVariant = InkMuted,
    outline = SoftSandOutline,
    outlineVariant = SoftOatSurface,
    error = TrafficLimitLight,
    onError = Color.White,
    errorContainer = TrafficLimitBgLight,
    onErrorContainer = TrafficLimitLight,
)

private val DarkColors = darkColorScheme(
    primary = DarkLeafGreen,
    onPrimary = DarkCanvas,
    primaryContainer = DarkLeafContainer,
    onPrimaryContainer = DarkLeafGreen,
    secondary = DarkSunAmber,
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = DarkSunContainer,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = DarkWaterBlue,
    onTertiary = Color(0xFF022638),
    tertiaryContainer = DarkWaterContainer,
    onTertiaryContainer = WaterBlueContainer,
    background = DarkCanvas,
    onBackground = DarkInkLight,
    surface = DarkSurface,
    onSurface = DarkInkLight,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = TrafficLimitDark,
    onError = Color(0xFF420C16),
    errorContainer = TrafficLimitBgDark,
    onErrorContainer = TrafficLimitDark,
)

val SnapCalShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SnapCalTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    val colorScheme = if (useDark) DarkColors else LightColors
    val semanticPalette = if (useDark) DarkSemanticPalette else LightSemanticPalette

    CompositionLocalProvider(LocalSemanticPalette provides semanticPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SnapCalTypography,
            shapes = SnapCalShapes,
            content = content
        )
    }
}
