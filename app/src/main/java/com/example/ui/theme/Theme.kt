package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SmartXDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = OnGold,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = TextPrimary,
    tertiary = InfoSky,
    onTertiary = VoidNavy,
    tertiaryContainer = InfoContainer,
    onTertiaryContainer = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = SurfaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = SurfaceNavy,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = HighNavy,
    outline = BorderNavy,
    outlineVariant = SubtleBorderNavy,
    error = ErrorCrimson,
    onError = TextPrimary,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

val SmartXShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BaqeerSmartXTheme(
    content: @Composable () -> Unit
) {
    // Intentionally locked to the signature luxury dark navy & royal gold fintech theme
    MaterialTheme(
        colorScheme = SmartXDarkColorScheme,
        typography = AppTypography,
        shapes = SmartXShapes,
        content = content
    )
}
