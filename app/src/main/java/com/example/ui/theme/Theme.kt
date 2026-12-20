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

private val PrsaDarkColorScheme = darkColorScheme(
    primary = PrsaCobaltLight,
    onPrimary = Color.White,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = IssueEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0A3D22),
    onSecondaryContainer = Color(0xFFAAF2C8),
    tertiary = ReceiveAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4D2B00),
    onTertiaryContainer = Color(0xFFFFDCB0),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF233256),
    error = Color(0xFFFF897D),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF7D1B1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val PrsaLightColorScheme = lightColorScheme(
    primary = PrsaCobalt,
    onPrimary = Color.White,
    primaryContainer = PrsaIceTint,
    onPrimaryContainer = PrsaCobaltDeep,
    secondary = IssueEmerald,
    onSecondary = Color.White,
    secondaryContainer = IssueEmeraldContainer,
    onSecondaryContainer = IssueEmeraldOnContainer,
    tertiary = ReceiveAmber,
    onTertiary = Color.White,
    tertiaryContainer = ReceiveAmberContainer,
    onTertiaryContainer = ReceiveAmberOnContainer,
    background = PrsaSkySurface,
    onBackground = LightOnSurface,
    surface = PrsaCardWhite,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = PrsaCardWhite,
    surfaceContainerLow = Color(0xFFF6F8FF),
    surfaceContainer = PrsaSkySurface,
    surfaceContainerHigh = PrsaIceTint,
    outline = PrsaSlateBorder,
    outlineVariant = Color(0xFFE0E7FA),
    error = LowStockRed,
    onError = Color.White,
    errorContainer = LowStockContainer,
    onErrorContainer = LowStockOnContainer
)

val PrsaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PrsaStoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PrsaDarkColorScheme else PrsaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PrsaTypography,
        shapes = PrsaShapes,
        content = content
    )
}
