package com.gridline.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun GridlineTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GridlineDarkColorScheme else GridlineLightColorScheme
    val extendedColors = if (darkTheme) GridlineDarkExtendedColors else GridlineLightExtendedColors
    val typographySet = rememberGridlineTypographySet()

    CompositionLocalProvider(
        LocalGridlineColors provides extendedColors,
        LocalGridlineTypography provides typographySet,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographySet.toMaterialTypography(),
            shapes = GridlineShapes.MaterialShapes,
            content = content,
        )
    }
}
