package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ShamilaDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color(0xFF140024),
    primaryContainer = DeepAmethyst,
    onPrimaryContainer = BrightOrchid,
    secondary = PlasmaCyan,
    onSecondary = Color(0xFF001F2E),
    secondaryContainer = DeepCyan,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = RoseSpark,
    onTertiary = Color(0xFF2D0016),
    tertiaryContainer = DeepRose,
    onTertiaryContainer = Color(0xFFFBCFE8),
    background = VoidBlack,
    onBackground = CyberLavender,
    surface = DeepObsidian,
    onSurface = CyberLavender,
    surfaceVariant = RoyalPlum,
    onSurfaceVariant = MutedLilac,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = RoyalPlum,
    surfaceContainerHigh = ElevatedIris,
    surfaceContainerHighest = Color(0xFF2E2048),
    outline = CosmicOutline,
    outlineVariant = SubtleOutline,
    error = CrimsonAlert,
    onError = Color(0xFF2C0004),
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFFFECACA)
)

val ShamilaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ShamilaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShamilaDarkColorScheme,
        typography = ShamilaTypography,
        shapes = ShamilaShapes,
        content = content
    )
}
