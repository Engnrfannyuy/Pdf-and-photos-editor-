package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PastelLightColorScheme = lightColorScheme(
    primary = CocoaInk,
    onPrimary = PureWhiteSurface,
    primaryContainer = BlushPill,
    onPrimaryContainer = CocoaInk,
    secondary = BlushBorder,
    onSecondary = CocoaInk,
    secondaryContainer = BlushCanvas,
    onSecondaryContainer = EspressoText,
    tertiary = MintAccent,
    onTertiary = CocoaInk,
    background = CreamBackground,
    onBackground = CocoaInk,
    surface = PureWhiteSurface,
    onSurface = CocoaInk,
    surfaceVariant = BlushCanvas,
    onSurfaceVariant = WarmTaupe,
    outline = HairlineWarm,
    outlineVariant = SubtleDivider,
    error = HeartRose,
    onError = PureWhiteSurface,
)

private val PastelShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PastelStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PastelLightColorScheme,
        typography = PastelTypography,
        shapes = PastelShapes,
        content = content,
    )
}
