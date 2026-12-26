package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CleanWhite,
    primaryContainer = MintSurface,
    onPrimaryContainer = DeepGreen,
    secondary = DeepGreen,
    onSecondary = CleanWhite,
    secondaryContainer = ColorTokens.SecondaryContainerLight,
    onSecondaryContainer = InkDark,
    tertiary = UrgentAmber,
    onTertiary = CleanWhite,
    tertiaryContainer = UrgentAmberBg,
    onTertiaryContainer = InkDark,
    background = SoftMintBg,
    onBackground = InkDark,
    surface = CleanWhite,
    onSurface = InkDark,
    surfaceVariant = MintSurface,
    onSurfaceVariant = InkMuted,
    outline = WarmBorder,
    error = DisasterRed,
    onError = CleanWhite,
    errorContainer = DisasterRedBg,
    onErrorContainer = DisasterRed
)

private val DarkColorScheme = darkColorScheme(
    primary = LightMint,
    onPrimary = DarkBg,
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = InkLight,
    secondary = LightMint,
    onSecondary = DarkBg,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = InkLight,
    tertiary = UrgentAmber,
    onTertiary = CleanWhite,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = UrgentAmberBg,
    background = DarkBg,
    onBackground = InkLight,
    surface = DarkSurface,
    onSurface = InkLight,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = InkLightMuted,
    outline = DarkSurfaceVariant,
    error = DisasterRedBg,
    onError = DisasterRed
)

private object ColorTokens {
    val SecondaryContainerLight = androidx.compose.ui.graphics.Color(0xFFDDF0E4)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun NgoConnectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScaleFactor: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = createAppTypography(textScaleFactor)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = AppShapes,
        content = content
    )
}
