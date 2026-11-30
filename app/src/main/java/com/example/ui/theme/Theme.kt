package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ClinicalSage,
    onPrimary = Color.White,
    primaryContainer = PaleMintContainer,
    onPrimaryContainer = OnPaleMint,
    secondary = TherapeuticAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberSoftContainer,
    onSecondaryContainer = OnAmberSoft,
    tertiary = AnatomicalCrimson,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonSoftContainer,
    onTertiaryContainer = OnCrimsonSoft,
    background = AlabasterBackground,
    onBackground = DeepGraphite,
    surface = CeramicWhite,
    onSurface = DeepGraphite,
    surfaceVariant = SoftLinen,
    onSurfaceVariant = SoftSlate,
    surfaceContainerLowest = CeramicWhite,
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = SoftLinen,
    surfaceContainerHigh = WarmStoneContainer,
    outline = MutedAsh,
    outlineVariant = EditorialHairline,
    error = AnatomicalCrimson,
    onError = Color.White,
    errorContainer = CrimsonSoftContainer,
    onErrorContainer = OnCrimsonSoft
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSagePrimary,
    onPrimary = DarkOnSage,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = PaleMintContainer,
    secondary = Color(0xFFE6B172),
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = Color(0xFF472C0C),
    onSecondaryContainer = AmberSoftContainer,
    tertiary = DarkCrimson,
    onTertiary = Color(0xFF4D0B0C),
    tertiaryContainer = Color(0xFF5B1B1C),
    onTertiaryContainer = CrimsonSoftContainer,
    background = DarkCharcoalBg,
    onBackground = DarkOffWhite,
    surface = DarkSurfaceCard,
    onSurface = DarkOffWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = Color(0xFF5D6663),
    outlineVariant = DarkOutline,
    error = DarkCrimson,
    onError = Color(0xFF4D0B0C),
    errorContainer = Color(0xFF5B1B1C),
    onErrorContainer = CrimsonSoftContainer
)

val TreinosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TreinosMvTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // User chose Clinical & Welcoming light neutral posture; allow explicit dark override if needed
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = TreinosTypography,
        shapes = TreinosShapes,
        content = content
    )
}
