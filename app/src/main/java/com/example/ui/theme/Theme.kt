package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val RoyalLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = BrandWhite,
    primaryContainer = LightPurple,
    onPrimaryContainer = DeepPurple,
    secondary = GoldAccent,
    onSecondary = PrimaryText,
    secondaryContainer = ChampagneGold,
    onSecondaryContainer = PrimaryText,
    tertiary = DeepPurple,
    onTertiary = BrandWhite,
    tertiaryContainer = SoftPink,
    onTertiaryContainer = PrimaryText,
    background = BrandBackground,
    onBackground = PrimaryText,
    surface = BrandWhite,
    onSurface = PrimaryText,
    surfaceVariant = LightPink,
    onSurfaceVariant = SecondaryText,
    outline = SubtleBorder,
    outlineVariant = LightPurple,
    error = ErrorCrimson,
    onError = BrandWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorCrimson
)

private val RoyalDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryPurple,
    onPrimary = DeepPurple,
    primaryContainer = DeepPurple,
    onPrimaryContainer = LightPurple,
    secondary = GoldAccent,
    onSecondary = PrimaryText,
    secondaryContainer = DarkGold,
    onSecondaryContainer = BrandWhite,
    tertiary = SoftPink,
    onTertiary = PrimaryText,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = SoftPink,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkSurfaceVariant,
    error = ErrorCrimson,
    onError = BrandWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorCrimson
)

@Composable
fun RoyalTableTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RoyalDarkColorScheme else RoyalLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RoyalShapes,
        content = content
    )
}
