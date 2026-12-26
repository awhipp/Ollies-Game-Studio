package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = lightColorScheme(
    primary = ToySky,
    onPrimary = PaperWhite,
    primaryContainer = ToySkySoft,
    onPrimaryContainer = InkNavy,
    secondary = ToyCoral,
    onSecondary = PaperWhite,
    secondaryContainer = ToyCoralSoft,
    onSecondaryContainer = InkNavy,
    tertiary = ToyMeadow,
    onTertiary = PaperWhite,
    tertiaryContainer = ToyMeadowSoft,
    onTertiaryContainer = InkNavy,
    background = CreamBackground,
    onBackground = InkNavy,
    surface = WarmSandSurface,
    onSurface = InkNavy,
    surfaceVariant = WarmSandVariant,
    onSurfaceVariant = InkNavyMuted,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun OlliesStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content,
    )
}
