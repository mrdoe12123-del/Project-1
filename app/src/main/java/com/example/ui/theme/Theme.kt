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

private val DarkColorScheme = darkColorScheme(
    primary = VibrantGold,
    onPrimary = DeepForest,
    primaryContainer = ForestGreen,
    onPrimaryContainer = GoldOnDark,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = StudioSurfaceElevated,
    onSecondaryContainer = OnStudioPrimary,
    tertiary = GoldOnDark,
    onTertiary = DeepForest,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = VibrantGold,
    background = StudioObsidian,
    onBackground = OnStudioPrimary,
    surface = StudioSurface,
    onSurface = OnStudioPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = OnStudioMuted,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = StudioBorder,
    outlineVariant = StudioBorder.copy(alpha = 0.6f),
    error = CoralError,
    onError = Color(0xFF3F0000)
)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F0D7),
    onPrimaryContainer = DeepForest,
    secondary = VibrantGold,
    onSecondary = DeepForest,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF422006),
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = LightSageBackground,
    onBackground = OnLightPrimary,
    surface = LightSurface,
    onSurface = OnLightPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = OnLightMuted,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.7f),
    error = CoralErrorDark,
    onError = Color.White
)

private val SoutheasternShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SoutheasternBlogTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SoutheasternTypography,
        shapes = SoutheasternShapes,
        content = content
    )
}
