package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EidosDarkColorScheme = darkColorScheme(
    primary = EidosCyan,
    onPrimary = EidosOnCyan,
    primaryContainer = EidosCyanContainer,
    onPrimaryContainer = EidosCyanGlow,
    secondary = EidosMint,
    onSecondary = EidosBgDeep,
    secondaryContainer = EidosMintContainer,
    onSecondaryContainer = EidosMint,
    tertiary = EidosAmber,
    onTertiary = EidosBgDeep,
    tertiaryContainer = EidosAmberContainer,
    onTertiaryContainer = EidosAmber,
    error = EidosCoral,
    onError = EidosBgDeep,
    errorContainer = EidosCoralContainer,
    onErrorContainer = EidosCoral,
    background = EidosBgDeep,
    onBackground = EidosTextPrimary,
    surface = EidosSurface,
    onSurface = EidosTextPrimary,
    surfaceVariant = EidosSurfaceElevated,
    onSurfaceVariant = EidosTextSecondary,
    outline = EidosOutline,
    outlineVariant = EidosOutlineSubtle
)

val EidosShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun EidosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EidosDarkColorScheme,
        typography = EidosTypography,
        shapes = EidosShapes,
        content = content
    )
}
