package com.gridline.app.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object GridlineShapes {
    val sm = RoundedCornerShape(6.dp)
    val default = RoundedCornerShape(10.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(14.dp)
    val xl = RoundedCornerShape(20.dp)
    val full = RoundedCornerShape(9999.dp)

    val MaterialShapes = Shapes(
        extraSmall = sm,
        small = default,
        medium = md,
        large = lg,
        extraLarge = xl,
    )
}

object GridlineSpacing {
    val gutterXs = 4.dp
    val gutterSm = 8.dp
    val gutterMd = 12.dp
    val gutterLg = 16.dp
    val gutterXl = 24.dp
    val section = 32.dp
    val pageMargin = 16.dp
}

object GridlineMotion {
    const val StateChangeMs = 110
    const val SurfaceEnterMs = 240
    const val SurfaceExitMs = 160
    const val RouteEnterMs = 240
    const val RouteExitMs = 160
    val DecelEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    fun <T> detentSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}
