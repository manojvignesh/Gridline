package com.gridline.app.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GridlineExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
)

// Light palette tokens (spec §5.6)
val GridlineLightBackground = Color(0xFFF7F9FC)
val GridlineLightSurface = Color(0xFFF7F9FC)
val GridlineLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val GridlineLightSurfaceContainerLow = Color(0xFFF0F2FA)
val GridlineLightSurfaceContainer = Color(0xFFE8ECF6)
val GridlineLightSurfaceContainerHigh = Color(0xFFE0E4F0)
val GridlineLightSurfaceContainerHighest = Color(0xFFD6DBE9)
val GridlineLightOnSurface = Color(0xFF1A1B23)
val GridlineLightOnSurfaceVariant = Color(0xFF434655)
val GridlineLightPrimary = Color(0xFF0037B0)
val GridlineLightOnPrimary = Color(0xFFFFFFFF)
val GridlineLightPrimaryContainer = Color(0xFFDCE1FF)
val GridlineLightOnPrimaryContainer = Color(0xFF001551)
val GridlineLightSecondaryContainer = Color(0xFFE0E4F0)
val GridlineLightOnSecondaryContainer = Color(0xFF1A1B23)
val GridlineLightTertiary = Color(0xFF904D00)
val GridlineLightOnTertiary = Color(0xFFFFFFFF)
val GridlineLightTertiaryContainer = Color(0xFFFFEDE3)
val GridlineLightOnTertiaryContainer = Color(0xFF4D2600)
val GridlineLightError = Color(0xFFBA1A1A)
val GridlineLightOnError = Color(0xFFFFFFFF)
val GridlineLightErrorContainer = Color(0xFFFFDAD6)
val GridlineLightOnErrorContainer = Color(0xFF690005)
val GridlineLightSuccess = Color(0xFF146C2E)
val GridlineLightOnSuccess = Color(0xFFFFFFFF)
val GridlineLightSuccessContainer = Color(0xFFD7F5DD)
val GridlineLightOnSuccessContainer = Color(0xFF0A3818)
val GridlineLightOutline = Color(0xFF747686)
val GridlineLightOutlineVariant = Color(0xFFC4C5D7)

// AMOLED Dark palette tokens (spec §5.6)
val GridlineDarkBackground = Color(0xFF000000)
val GridlineDarkSurface = Color(0xFF000000)
val GridlineDarkSurfaceContainerLowest = Color(0xFF000000)
val GridlineDarkSurfaceContainerLow = Color(0xFF0B0C12)
val GridlineDarkSurfaceContainer = Color(0xFF141620)
val GridlineDarkSurfaceContainerHigh = Color(0xFF1E2230)
val GridlineDarkSurfaceContainerHighest = Color(0xFF282C3D)
val GridlineDarkOnSurface = Color(0xFFE2E1ED)
val GridlineDarkOnSurfaceVariant = Color(0xFFC4C5D7)
val GridlineDarkPrimary = Color(0xFFB7C4FF)
val GridlineDarkOnPrimary = Color(0xFF002682)
val GridlineDarkPrimaryContainer = Color(0xFF1D4ED8)
val GridlineDarkOnPrimaryContainer = Color(0xFFEFEFFF)
val GridlineDarkSecondaryContainer = Color(0xFF263262)
val GridlineDarkOnSecondaryContainer = Color(0xFFDCE1FF)
val GridlineDarkTertiary = Color(0xFFFFB77D)
val GridlineDarkOnTertiary = Color(0xFF4E2600)
val GridlineDarkTertiaryContainer = Color(0xFF6E3900)
val GridlineDarkOnTertiaryContainer = Color(0xFFFFDCC3)
val GridlineDarkError = Color(0xFFFFB4AB)
val GridlineDarkOnError = Color(0xFF690005)
val GridlineDarkErrorContainer = Color(0xFF93000A)
val GridlineDarkOnErrorContainer = Color(0xFFFFDAD6)
val GridlineDarkSuccess = Color(0xFF7DDC92)
val GridlineDarkOnSuccess = Color(0xFF003915)
val GridlineDarkSuccessContainer = Color(0xFF14532D)
val GridlineDarkOnSuccessContainer = Color(0xFFD7F5DD)
val GridlineDarkOutline = Color(0xFF686E85)
val GridlineDarkOutlineVariant = Color(0xFF2B2E3D)

val GridlineLightColorScheme: ColorScheme = lightColorScheme(
    primary = GridlineLightPrimary,
    onPrimary = GridlineLightOnPrimary,
    primaryContainer = GridlineLightPrimaryContainer,
    onPrimaryContainer = GridlineLightOnPrimaryContainer,
    secondary = GridlineLightOnSurfaceVariant,
    onSecondary = GridlineLightOnPrimary,
    secondaryContainer = GridlineLightSecondaryContainer,
    onSecondaryContainer = GridlineLightOnSecondaryContainer,
    tertiary = GridlineLightTertiary,
    onTertiary = GridlineLightOnTertiary,
    tertiaryContainer = GridlineLightTertiaryContainer,
    onTertiaryContainer = GridlineLightOnTertiaryContainer,
    background = GridlineLightBackground,
    onBackground = GridlineLightOnSurface,
    surface = GridlineLightSurface,
    onSurface = GridlineLightOnSurface,
    surfaceVariant = GridlineLightSurfaceContainer,
    onSurfaceVariant = GridlineLightOnSurfaceVariant,
    surfaceContainerLowest = GridlineLightSurfaceContainerLowest,
    surfaceContainerLow = GridlineLightSurfaceContainerLow,
    surfaceContainer = GridlineLightSurfaceContainer,
    surfaceContainerHigh = GridlineLightSurfaceContainerHigh,
    surfaceContainerHighest = GridlineLightSurfaceContainerHighest,
    error = GridlineLightError,
    onError = GridlineLightOnError,
    errorContainer = GridlineLightErrorContainer,
    onErrorContainer = GridlineLightOnErrorContainer,
    outline = GridlineLightOutline,
    outlineVariant = GridlineLightOutlineVariant,
)

val GridlineDarkColorScheme: ColorScheme = darkColorScheme(
    primary = GridlineDarkPrimary,
    onPrimary = GridlineDarkOnPrimary,
    primaryContainer = GridlineDarkPrimaryContainer,
    onPrimaryContainer = GridlineDarkOnPrimaryContainer,
    secondary = GridlineDarkOnSurfaceVariant,
    onSecondary = GridlineDarkOnPrimary,
    secondaryContainer = GridlineDarkSecondaryContainer,
    onSecondaryContainer = GridlineDarkOnSecondaryContainer,
    tertiary = GridlineDarkTertiary,
    onTertiary = GridlineDarkOnTertiary,
    tertiaryContainer = GridlineDarkTertiaryContainer,
    onTertiaryContainer = GridlineDarkOnTertiaryContainer,
    background = GridlineDarkBackground,
    onBackground = GridlineDarkOnSurface,
    surface = GridlineDarkSurface,
    onSurface = GridlineDarkOnSurface,
    surfaceVariant = GridlineDarkSurfaceContainer,
    onSurfaceVariant = GridlineDarkOnSurfaceVariant,
    surfaceContainerLowest = GridlineDarkSurfaceContainerLowest,
    surfaceContainerLow = GridlineDarkSurfaceContainerLow,
    surfaceContainer = GridlineDarkSurfaceContainer,
    surfaceContainerHigh = GridlineDarkSurfaceContainerHigh,
    surfaceContainerHighest = GridlineDarkSurfaceContainerHighest,
    error = GridlineDarkError,
    onError = GridlineDarkOnError,
    errorContainer = GridlineDarkErrorContainer,
    onErrorContainer = GridlineDarkOnErrorContainer,
    outline = GridlineDarkOutline,
    outlineVariant = GridlineDarkOutlineVariant,
)

val GridlineLightExtendedColors = GridlineExtendedColors(
    success = GridlineLightSuccess,
    onSuccess = GridlineLightOnSuccess,
    successContainer = GridlineLightSuccessContainer,
    onSuccessContainer = GridlineLightOnSuccessContainer,
    surfaceContainerLowest = GridlineLightSurfaceContainerLowest,
    surfaceContainerLow = GridlineLightSurfaceContainerLow,
    surfaceContainer = GridlineLightSurfaceContainer,
    surfaceContainerHigh = GridlineLightSurfaceContainerHigh,
    surfaceContainerHighest = GridlineLightSurfaceContainerHighest,
)

val GridlineDarkExtendedColors = GridlineExtendedColors(
    success = GridlineDarkSuccess,
    onSuccess = GridlineDarkOnSuccess,
    successContainer = GridlineDarkSuccessContainer,
    onSuccessContainer = GridlineDarkOnSuccessContainer,
    surfaceContainerLowest = GridlineDarkSurfaceContainerLowest,
    surfaceContainerLow = GridlineDarkSurfaceContainerLow,
    surfaceContainer = GridlineDarkSurfaceContainer,
    surfaceContainerHigh = GridlineDarkSurfaceContainerHigh,
    surfaceContainerHighest = GridlineDarkSurfaceContainerHighest,
)

val LocalGridlineColors = staticCompositionLocalOf { GridlineLightExtendedColors }
