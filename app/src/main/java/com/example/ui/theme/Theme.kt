package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ReactorCyan,
    onPrimary = DeepOnCyan,
    primaryContainer = ReactorCyanContainer,
    onPrimaryContainer = ReactorCyanSoft,
    secondary = ElectricBlue,
    onSecondary = IceWhite,
    secondaryContainer = ElectricBlueContainer,
    onSecondaryContainer = IceSecondary,
    tertiary = MintOnline,
    onTertiary = DeepOnCyan,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = MintOnline,
    background = DeepSpace,
    onBackground = IceWhite,
    surface = MidnightNavy,
    onSurface = IceWhite,
    surfaceVariant = CyberPanel,
    onSurfaceVariant = IceSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = CyberPanel,
    surfaceContainerHigh = CyberPanelElevated,
    surfaceContainerHighest = CyberPanelHighlight,
    outline = HudBorder,
    outlineVariant = HudBorderBright,
    error = CoralAlert,
    onError = IceWhite,
    errorContainer = CoralContainer,
    onErrorContainer = CoralAlert
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
