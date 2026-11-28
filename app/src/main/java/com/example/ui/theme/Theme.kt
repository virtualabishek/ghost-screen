package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticStatusColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color
)

val LocalStatusColors = staticCompositionLocalOf {
    SemanticStatusColors(
        success = EmeraldShield,
        successContainer = EmeraldContainerDark,
        warning = AmberWarn,
        warningContainer = AmberContainerDark,
        danger = CrimsonAlert,
        dangerContainer = CrimsonContainerDark
    )
}

private val DarkColors = darkColorScheme(
    primary = CyanElectric,
    onPrimary = OnCyanDark,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = CyanElectric,
    secondary = EmeraldShield,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldShield,
    tertiary = AmberWarn,
    onTertiary = Color(0xFF2E1A00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberWarn,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = OnCrimsonDark,
    background = SlateObsidian,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle
)

private val LightColors = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    secondary = EmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = AmberLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = CrimsonLight,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = OnCrimsonContainerLight,
    background = LabBackground,
    onBackground = TextPrimaryLight,
    surface = LabSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LabSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = LabSurface,
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = LabSurfaceVariant,
    outline = LabOutline,
    outlineVariant = Color(0xFFE2E8F0)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GhostTouchBlockerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val statusColors = if (darkTheme) {
        SemanticStatusColors(
            success = EmeraldShield,
            successContainer = EmeraldContainerDark,
            warning = AmberWarn,
            warningContainer = AmberContainerDark,
            danger = CrimsonAlert,
            dangerContainer = CrimsonContainerDark
        )
    } else {
        SemanticStatusColors(
            success = EmeraldLight,
            successContainer = EmeraldContainerLight,
            warning = AmberLight,
            warningContainer = AmberContainerLight,
            danger = CrimsonLight,
            dangerContainer = CrimsonContainerLight
        )
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
