package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val BravexoColorScheme = darkColorScheme(
    primary = BravexoIcePrimary,
    onPrimary = BravexoBgDeep,
    primaryContainer = BravexoSapphire,
    onPrimaryContainer = BravexoIceLight,
    secondary = BravexoIceLight,
    onSecondary = BravexoBgDeep,
    secondaryContainer = BravexoGlassFillElevated,
    onSecondaryContainer = BravexoTextPrimary,
    tertiary = BravexoBuyGreen,
    onTertiary = BravexoBgDeep,
    error = BravexoSellRose,
    onError = BravexoBgDeep,
    background = BravexoBgDeep,
    onBackground = BravexoTextPrimary,
    surface = BravexoBgSurface,
    onSurface = BravexoTextPrimary,
    surfaceVariant = BravexoGlassFill,
    onSurfaceVariant = BravexoTextSecondary,
    outline = BravexoGlassBorder,
    outlineVariant = BravexoGlassBorderBright
)

val BravexoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun BravexoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BravexoColorScheme,
        typography = BravexoTypography,
        shapes = BravexoShapes,
        content = content
    )
}
