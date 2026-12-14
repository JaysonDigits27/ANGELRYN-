package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AngelrynLightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = PureWhite,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = LavenderAccent,
    onSecondary = PureWhite,
    secondaryContainer = LavenderContainer,
    onSecondaryContainer = OnLavenderContainer,
    tertiary = LiteraryGold,
    onTertiary = PureWhite,
    background = SoftWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = CardSurfaceLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtleLight,
    error = RosePoetry,
    onError = PureWhite
)

private val AngelrynDarkColorScheme = darkColorScheme(
    primary = LavenderSoft,
    onPrimary = DeepNavy,
    primaryContainer = DeepNavyLighter,
    onPrimaryContainer = PureWhite,
    secondary = LavenderAccent,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFF2E2656),
    onSecondaryContainer = LavenderContainer,
    tertiary = LiteraryGold,
    onTertiary = DeepNavy,
    background = NightIndigoBg,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceElevated,
    onSurfaceVariant = NightTextSecondary,
    outline = NightOutline,
    error = RosePoetry,
    onError = PureWhite
)

val AngelrynShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AngelrynTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AngelrynDarkColorScheme else AngelrynLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AngelrynTypography,
        shapes = AngelrynShapes,
        content = content
    )
}
