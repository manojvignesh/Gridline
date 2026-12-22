package com.gridline.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gridline.app.engine.Difficulty
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors

val LocalHapticEnabled = staticCompositionLocalOf { true }

@Composable
fun rememberHapticTick(): () -> Unit {
    val enabled by rememberUpdatedState(LocalHapticEnabled.current)
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}

/**
 * Crisp tactile press animation using graphicsLayer only (zero relayout on press).
 */
@Composable
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    pressedTranslationY: Dp = 0.dp,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && enabled
    val density = LocalDensity.current
    val targetTy = remember(pressedTranslationY, density) {
        with(density) { pressedTranslationY.toPx() }
    }
    val scale by animateFloatAsState(
        targetValue = if (active) pressedScale else 1f,
        animationSpec = if (active) {
            tween(durationMillis = 50, easing = GridlineMotion.DecelEasing)
        } else {
            GridlineMotion.detentSpring()
        },
        label = "tactileScale",
    )
    val translationYPx by animateFloatAsState(
        targetValue = if (active) targetTy else 0f,
        animationSpec = if (active) {
            tween(durationMillis = 50, easing = GridlineMotion.DecelEasing)
        } else {
            GridlineMotion.detentSpring()
        },
        label = "tactileTy",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationY = translationYPx
    }
}

/**
 * Shared dialog wrapper with consistent fast fade + scale (0.94f -> 1f) entry.
 */
@Composable
fun GridlineDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200, easing = GridlineMotion.DecelEasing),
        )
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = progress.value
                    val scale = 0.94f + 0.06f * p
                    scaleX = scale
                    scaleY = scale
                    alpha = p
                },
            shape = GridlineShapes.xl,
            color = ext.surfaceContainerLow,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            content = content,
        )
    }
}

@Composable
internal fun isDarkColorScheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Lightweight, crisp Material-Outlined-style vector icons built in pure Compose
 * to keep APK size lean without bundling `material-icons-extended`.
 */
object GridlineIcons {
    val ArrowBack: ImageVector by lazy {
        outlinedIcon("ArrowBack") {
            moveTo(19f, 12f)
            lineTo(5f, 12f)
            moveTo(11f, 6f)
            lineTo(5f, 12f)
            lineTo(11f, 18f)
        }
    }

    val Pause: ImageVector by lazy {
        outlinedIcon("Pause") {
            moveTo(9f, 6.5f)
            lineTo(9f, 17.5f)
            moveTo(15f, 6.5f)
            lineTo(15f, 17.5f)
        }
    }

    val Play: ImageVector by lazy {
        outlinedIcon("Play") {
            moveTo(8f, 6f)
            lineTo(18f, 12f)
            lineTo(8f, 18f)
            close()
        }
    }

    val Share: ImageVector by lazy {
        outlinedIcon("Share") {
            moveTo(16f, 5f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, 4.4f, 0f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, -4.4f, 0f)
            moveTo(3.6f, 12f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, 4.4f, 0f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, -4.4f, 0f)
            moveTo(16f, 19f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, 4.4f, 0f)
            arcToRelative(2.2f, 2.2f, 0f, true, false, -4.4f, 0f)
            moveTo(7.7f, 10.9f)
            lineTo(16.2f, 6.1f)
            moveTo(7.7f, 13.1f)
            lineTo(16.2f, 17.9f)
        }
    }

    val Settings: ImageVector by lazy {
        outlinedIcon("Settings") {
            // Clean classic gear outline (center hole + notched 8-tooth outer profile)
            moveTo(12f, 9f)
            arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
            arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
            moveTo(10.3f, 3.5f)
            lineTo(13.7f, 3.5f)
            lineTo(14.3f, 5.9f)
            lineTo(16.1f, 6.7f)
            lineTo(18.2f, 5.4f)
            lineTo(20.6f, 7.8f)
            lineTo(19.3f, 9.9f)
            lineTo(20.1f, 11.7f)
            lineTo(20.5f, 12f)
            lineTo(20.5f, 13.7f)
            lineTo(18.1f, 14.3f)
            lineTo(17.3f, 16.1f)
            lineTo(18.6f, 18.2f)
            lineTo(16.2f, 20.6f)
            lineTo(14.1f, 19.3f)
            lineTo(12.3f, 20.1f)
            lineTo(12f, 20.5f)
            lineTo(10.3f, 20.5f)
            lineTo(9.7f, 18.1f)
            lineTo(7.9f, 17.3f)
            lineTo(5.8f, 18.6f)
            lineTo(3.4f, 16.2f)
            lineTo(4.7f, 14.1f)
            lineTo(3.9f, 12.3f)
            lineTo(3.5f, 12f)
            lineTo(3.5f, 10.3f)
            lineTo(5.9f, 9.7f)
            lineTo(6.7f, 7.9f)
            lineTo(5.4f, 5.8f)
            lineTo(7.8f, 3.4f)
            lineTo(9.9f, 4.7f)
            close()
        }
    }

    val Hash: ImageVector by lazy {
        outlinedIcon("Hash") {
            moveTo(5f, 9f)
            lineTo(19f, 9f)
            moveTo(5f, 15f)
            lineTo(19f, 15f)
            moveTo(10f, 4.5f)
            lineTo(8.5f, 19.5f)
            moveTo(15.5f, 4.5f)
            lineTo(14f, 19.5f)
        }
    }

    val Undo: ImageVector by lazy {
        outlinedIcon("Undo") {
            moveTo(9f, 14f)
            lineTo(4.5f, 9.5f)
            lineTo(9f, 5f)
            moveTo(4.5f, 9.5f)
            lineTo(14f, 9.5f)
            arcToRelative(5f, 5f, 0f, false, true, 0f, 10f)
            lineTo(11f, 19.5f)
        }
    }

    val Redo: ImageVector by lazy {
        outlinedIcon("Redo") {
            moveTo(15f, 14f)
            lineTo(19.5f, 9.5f)
            lineTo(15f, 5f)
            moveTo(19.5f, 9.5f)
            lineTo(10f, 9.5f)
            arcToRelative(5f, 5f, 0f, false, false, 0f, 10f)
            lineTo(13f, 19.5f)
        }
    }

    val Erase: ImageVector by lazy {
        outlinedIcon("Erase") {
            moveTo(16.8f, 5.2f)
            lineTo(19.8f, 8.2f)
            arcToRelative(1.4f, 1.4f, 0f, false, true, 0f, 2f)
            lineTo(10.5f, 19.5f)
            lineTo(6.5f, 19.5f)
            lineTo(4.2f, 17.2f)
            arcToRelative(1.4f, 1.4f, 0f, false, true, 0f, -2f)
            lineTo(14.8f, 5.2f)
            arcToRelative(1.4f, 1.4f, 0f, false, true, 2f, 0f)
            close()
            moveTo(10.5f, 19.5f)
            lineTo(20f, 19.5f)
            moveTo(9f, 11f)
            lineTo(14f, 16f)
        }
    }

    val Hint: ImageVector by lazy {
        outlinedIcon("Hint") {
            moveTo(9.5f, 16.5f)
            lineTo(9.5f, 15.2f)
            arcToRelative(6f, 6f, 0f, true, true, 5f, 0f)
            lineTo(14.5f, 16.5f)
            moveTo(9.5f, 17.5f)
            lineTo(14.5f, 17.5f)
            moveTo(10.5f, 20f)
            lineTo(13.5f, 20f)
        }
    }

    val Check: ImageVector by lazy {
        outlinedIcon("Check") {
            moveTo(5f, 12.5f)
            lineTo(9.5f, 17f)
            lineTo(19f, 7.5f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        outlinedIcon("CheckCircle") {
            moveTo(12f, 3.5f)
            arcToRelative(8.5f, 8.5f, 0f, true, false, 0f, 17f)
            arcToRelative(8.5f, 8.5f, 0f, true, false, 0f, -17f)
            moveTo(8.3f, 12.2f)
            lineTo(10.9f, 14.8f)
            lineTo(15.9f, 9.6f)
        }
    }

    val Copy: ImageVector by lazy {
        outlinedIcon("Copy") {
            moveTo(9f, 9f)
            lineTo(18f, 9f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(19.5f, 18.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(10.5f, 20f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            close()
            moveTo(6f, 15f)
            lineTo(5.5f, 15f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(4f, 5.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            lineTo(13.5f, 4f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(15f, 6f)
        }
    }

    val Close: ImageVector by lazy {
        outlinedIcon("Close") {
            moveTo(6.5f, 6.5f)
            lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f)
            lineTo(6.5f, 17.5f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlinedIcon("ChevronRight") {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }

    val Stats: ImageVector by lazy {
        outlinedIcon("Stats") {
            moveTo(5.5f, 19.5f)
            lineTo(5.5f, 12.5f)
            moveTo(12f, 19.5f)
            lineTo(12f, 5.5f)
            moveTo(18.5f, 19.5f)
            lineTo(18.5f, 9.5f)
            moveTo(3.5f, 19.5f)
            lineTo(20.5f, 19.5f)
        }
    }

    val Warning: ImageVector by lazy {
        outlinedIcon("Warning") {
            moveTo(12f, 4f)
            lineTo(20.5f, 19f)
            lineTo(3.5f, 19f)
            close()
            moveTo(12f, 10f)
            lineTo(12f, 13.8f)
            moveTo(12f, 16.5f)
            lineTo(12f, 16.6f)
        }
    }

    private fun outlinedIcon(
        name: String,
        builder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = builder,
    ).build()
}

@Composable
fun TactilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val isDark = isDarkColorScheme()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val faceColor = if (isDark) scheme.primaryContainer else scheme.primary
    val contentColor = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
    val lipColor = if (isDark) Color(0xFF103092) else Color(0xFF002476)
    val lipPx = remember(density) { with(density) { 2.dp.toPx() } }
    val faceTranslationY by animateFloatAsState(
        targetValue = if (pressed || !enabled) lipPx else 0f,
        animationSpec = tween(durationMillis = 55, easing = FastOutSlowInEasing),
        label = "primaryBtnTy",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = tween(durationMillis = 55, easing = FastOutSlowInEasing),
        label = "primaryBtnScale",
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.45f
                scaleX = scale
                scaleY = scale
            }
            .clip(GridlineShapes.lg)
            .background(if (enabled) lipColor else faceColor)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp)
                .graphicsLayer { translationY = faceTranslationY }
                .heightIn(min = 46.dp)
                .clip(GridlineShapes.lg)
                .background(faceColor)
                .padding(horizontal = GridlineSpacing.gutterLg, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(GridlineSpacing.gutterSm))
            }
            Text(
                text = text,
                style = GridlineTypographyTokens.labelLg,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TactileSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .tactilePress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.975f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(GridlineShapes.lg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            ),
        shape = GridlineShapes.lg,
        color = ext.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GridlineSpacing.gutterLg, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = scheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(GridlineSpacing.gutterSm))
            }
            Text(
                text = text,
                style = GridlineTypographyTokens.labelLg,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Wraps a compact visual icon chrome (36–40.dp) inside a guaranteed >= 48×48.dp hit target.
 */
@Composable
fun TouchIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visualSize: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    containerColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isTransparent = containerColor == Color.Transparent && borderColor == null
    val indication = if (isTransparent) {
        ripple(bounded = false, radius = 24.dp)
    } else {
        ripple()
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .tactilePress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.92f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .then(if (isTransparent) Modifier else Modifier.clip(GridlineShapes.md))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(GridlineShapes.md)
                .background(containerColor)
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.dp, borderColor, GridlineShapes.md)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun <T> PillSegmentedTabs(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalGridlineColors.current
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkColorScheme()
    val density = LocalDensity.current
    val hapticTick = rememberHapticTick()

    val selectedIndex = remember(options, selected) { options.indexOf(selected).coerceAtLeast(0) }
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = GridlineMotion.detentSpring(),
        label = "pillThumbSlide",
    )
    val thumbBg = if (isDark) scheme.primaryContainer else ext.surfaceContainerLowest
    val selectedFg = if (isDark) scheme.onPrimaryContainer else scheme.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(GridlineShapes.full)
            .background(ext.surfaceContainer)
            .padding(4.dp),
    ) {
        val count = options.size.coerceAtLeast(1)
        val gap = 4.dp
        val segmentWidth = (maxWidth - gap * (count - 1)) / count
        val stepPx = with(density) { (segmentWidth + gap).toPx() }

        // Single sliding pill thumb
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = stepPx * animatedIndex }
                .clip(GridlineShapes.full)
                .background(thumbBg)
                .then(
                    if (!isDark) {
                        Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.6f), GridlineShapes.full)
                    } else {
                        Modifier
                    },
                ),
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val fg by animateColorAsState(
                    targetValue = if (isSelected) selectedFg else scheme.onSurfaceVariant,
                    animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
                    label = "pillTabFg",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(GridlineShapes.full)
                        .semantics { this.selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (!isSelected) {
                                hapticTick()
                                onSelect(option)
                            }
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = GridlineTypographyTokens.labelLg,
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun GridlineSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkColorScheme()
    val hapticTick = rememberHapticTick()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { next ->
                    hapticTick()
                    onCheckedChange(next)
                },
            )
            .padding(horizontal = GridlineSpacing.gutterLg, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GridlineTypographyTokens.titleMd,
                color = scheme.onSurface,
            )
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary,
                checkedTrackColor = if (isDark) scheme.primaryContainer else scheme.primary,
                uncheckedThumbColor = scheme.outline,
                uncheckedTrackColor = LocalGridlineColors.current.surfaceContainerHigh,
                uncheckedBorderColor = scheme.outlineVariant,
            ),
        )
    }
}

@Composable
fun DifficultyBadge(
    difficulty: Difficulty,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val (bg, fg) = when (difficulty) {
        Difficulty.EASY -> ext.successContainer to ext.onSuccessContainer
        Difficulty.MEDIUM -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        Difficulty.HARD -> scheme.errorContainer to scheme.onErrorContainer
    }
    StatusBadge(
        text = difficulty.label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier,
    )
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(GridlineShapes.full)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = GridlineTypographyTokens.labelSm,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Crisp geometric 3×3 Cobalt brand mark drawn on Compose Canvas.
 */
@Composable
fun GridlineLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val isDark = isDarkColorScheme()
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (isDark) scheme.primaryContainer else scheme.primary
    val cellFill = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
    val subtleFill = cellFill.copy(alpha = 0.28f)
    val accentFill = if (isDark) scheme.primary else Color(0xFFDCE1FF)

    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension
        val corner = side * 0.24f
        drawRoundRect(
            color = containerColor,
            topLeft = Offset.Zero,
            size = Size(side, side),
            cornerRadius = CornerRadius(corner, corner),
        )
        val pad = side * 0.20f
        val gap = side * 0.055f
        val cell = (side - pad * 2f - gap * 2f) / 3f
        val cellCorner = cell * 0.22f
        for (r in 0..2) {
            for (c in 0..2) {
                val color = when {
                    r == 1 && c == 1 -> accentFill
                    (r == 0 && c == 0) || (r == 0 && c == 2) || (r == 2 && c == 1) -> cellFill
                    else -> subtleFill
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(pad + c * (cell + gap), pad + r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(cellCorner, cellCorner),
                )
            }
        }
    }
}
