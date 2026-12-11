package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AlRedLineExtendedColors(
    val crimsonPrimary: Color = RedLineCrimson,
    val crimsonBright: Color = RedLineCrimsonBright,
    val redLineGold: Color = RedLineGold,
    val medalSilver: Color = MedalSilver,
    val medalBronze: Color = MedalBronze,
    val identityVerified: Color = VerifiedIdentityBlue,
    val success: Color = VerifiedEmerald,
    val onSuccess: Color = OnVerifiedEmerald,
    val surfaceLowest: Color = SurfaceLowest,
    val surfaceLow: Color = SurfaceLow,
    val surfaceBase: Color = SurfaceBase,
    val surfaceHigh: Color = SurfaceHigh,
    val surfaceHighest: Color = SurfaceHighest
)

val LocalAlRedLineColors = staticCompositionLocalOf { AlRedLineExtendedColors() }

private val AlRedLineDarkColorScheme = darkColorScheme(
    primary = RedLineCrimson,
    onPrimary = OnRedLineCrimson,
    primaryContainer = RedLineCrimsonContainer,
    onPrimaryContainer = OnRedLineCrimsonContainer,
    secondary = MetallicGrey,
    onSecondary = OnMetallicGrey,
    secondaryContainer = MetallicGreyContainer,
    onSecondaryContainer = OnMetallicGreyContainer,
    tertiary = OrbitalGold,
    onTertiary = OnOrbitalGold,
    tertiaryContainer = OrbitalGoldContainer,
    onTertiaryContainer = OnOrbitalGoldContainer,
    background = ObsidianBackground,
    onBackground = OnObsidian,
    surface = ObsidianBackground,
    onSurface = OnObsidian,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = OnObsidianVariant,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceBase,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineCrimsonMuted,
    outlineVariant = OutlineHairline,
    error = RedLineCrimsonBright,
    onError = OnRedLineCrimson,
    scrim = ScrimBlack
)

private val AlRedLineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun AlRedLineTheme(
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAlRedLineColors provides AlRedLineExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = AlRedLineDarkColorScheme,
            typography = buildAlRedLineTypography(isArabic = isArabic),
            shapes = AlRedLineShapes,
            content = content
        )
    }
}

// Keep template alias so any pre-existing preview/test imports remain compatible
@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    AlRedLineTheme(isArabic = true, content = content)
}
