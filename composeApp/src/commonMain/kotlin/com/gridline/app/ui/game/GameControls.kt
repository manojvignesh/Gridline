package com.gridline.app.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gridline.app.domain.InputMode
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.isDarkColorScheme
import com.gridline.app.ui.components.rememberHapticTick
import com.gridline.app.ui.components.tactilePress

@Composable
fun UtilityActionRow(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onErase: () -> Unit,
    onHint: () -> Unit,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticTick = rememberHapticTick()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        UtilityActionButton(
            icon = GridlineIcons.Undo,
            label = "Undo",
            enabled = canUndo,
            onClick = {
                hapticTick()
                onUndo()
            },
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Redo,
            label = "Redo",
            enabled = canRedo,
            onClick = {
                hapticTick()
                onRedo()
            },
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Erase,
            label = "Erase",
            enabled = true,
            onClick = {
                hapticTick()
                onErase()
            },
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Hint,
            label = "Hint",
            enabled = true,
            onClick = {
                hapticTick()
                onHint()
            },
            accentTint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.CheckCircle,
            label = "Check",
            enabled = true,
            onClick = {
                hapticTick()
                onCheck()
            },
            accentTint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UtilityActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val tint = accentTint ?: scheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .tactilePress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.94f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .clip(GridlineShapes.md)
            .background(ext.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), GridlineShapes.md)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = GridlineTypographyTokens.labelSm,
            color = if (enabled) scheme.onSurfaceVariant else scheme.outline,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
fun InputModeToggle(
    mode: InputMode,
    onModeChange: (InputMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val isDark = isDarkColorScheme()
    val density = LocalDensity.current
    val hapticTick = rememberHapticTick()

    val isCandidate = mode == InputMode.CANDIDATE
    val targetIndex = if (isCandidate) 1f else 0f
    val slideFraction by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = GridlineMotion.detentSpring(),
        label = "modeThumbSlide",
    )

    val normalBg = if (isDark) scheme.primaryContainer else scheme.primary
    val normalFg = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
    val candidateBg = if (isDark) scheme.secondaryContainer else ext.surfaceContainerLowest
    val candidateFg = if (isDark) scheme.onSecondaryContainer else scheme.primary

    val thumbBg by animateColorAsState(
        targetValue = if (isCandidate) candidateBg else normalBg,
        animationSpec = tween(durationMillis = 160, easing = GridlineMotion.DecelEasing),
        label = "modeThumbBg",
    )
    val dashAlpha by animateFloatAsState(
        targetValue = if (isCandidate) 1f else 0f,
        animationSpec = tween(durationMillis = 140, easing = GridlineMotion.DecelEasing),
        label = "modeDashAlpha",
    )
    val dashStroke = remember(density) {
        val strokePx = with(density) { 1.25.dp.toPx() }
        Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
        )
    }
    val dashColor = scheme.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(GridlineShapes.full)
            .background(ext.surfaceContainer)
            .padding(4.dp),
    ) {
        val gap = 4.dp
        val segmentWidth = (maxWidth - gap) / 2f
        val stepPx = with(density) { (segmentWidth + gap).toPx() }

        // Single sliding pill thumb
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = stepPx * slideFraction }
                .clip(GridlineShapes.full)
                .background(thumbBg)
                .drawWithContent {
                    drawContent()
                    if (dashAlpha > 0.01f) {
                        val inset = dashStroke.width / 2f
                        drawRoundRect(
                            color = dashColor.copy(alpha = dashAlpha),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - dashStroke.width, size.height - dashStroke.width),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            style = dashStroke,
                        )
                    }
                },
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModeSegmentLabel(
                label = "Normal",
                isSelected = !isCandidate,
                selectedFg = normalFg,
                onClick = {
                    if (mode != InputMode.NORMAL) {
                        hapticTick()
                        onModeChange(InputMode.NORMAL)
                    }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ModeSegmentLabel(
                label = "Candidate",
                isSelected = isCandidate,
                selectedFg = candidateFg,
                onClick = {
                    if (mode != InputMode.CANDIDATE) {
                        hapticTick()
                        onModeChange(InputMode.CANDIDATE)
                    }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ModeSegmentLabel(
    label: String,
    isSelected: Boolean,
    selectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val fg by animateColorAsState(
        targetValue = if (isSelected) selectedFg else scheme.onSurfaceVariant,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = GridlineMotion.DecelEasing),
        label = "modeSegmentFg",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(GridlineShapes.full)
            .semantics { selected = isSelected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = GridlineTypographyTokens.labelLg,
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun SudokuKeypad(
    mode: InputMode,
    digitCounts: IntArray,
    onDigitClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showRemainingCounts: Boolean = true,
) {
    val density = LocalDensity.current
    val dashStroke = remember(density) {
        val strokePx = with(density) { 1.4.dp.toPx() }
        Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            for (digit in 1..5) {
                val remaining = (9 - digitCounts.getOrElse(digit) { 0 }).coerceIn(0, 9)
                KeypadKey(
                    digit = digit,
                    mode = mode,
                    remainingCount = remaining,
                    showRemainingCounts = showRemainingCounts,
                    dashStroke = dashStroke,
                    onClick = { onDigitClick(digit) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            // Centered 4-key row keeping each key aligned to the exact width of row 1.
            Spacer(modifier = Modifier.weight(0.5f))
            for (digit in 6..9) {
                val remaining = (9 - digitCounts.getOrElse(digit) { 0 }).coerceIn(0, 9)
                KeypadKey(
                    digit = digit,
                    mode = mode,
                    remainingCount = remaining,
                    showRemainingCounts = showRemainingCounts,
                    dashStroke = dashStroke,
                    onClick = { onDigitClick(digit) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.weight(0.5f))
        }
    }
}

@Composable
private fun KeypadKey(
    digit: Int,
    mode: InputMode,
    remainingCount: Int,
    showRemainingCounts: Boolean,
    dashStroke: Stroke,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val isDark = isDarkColorScheme()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val isCandidate = mode == InputMode.CANDIDATE
    val isCompleted = remainingCount == 0
    val targetBg = when {
        isCandidate -> ext.surfaceContainerLow
        isDark -> ext.surfaceContainer
        else -> ext.surfaceContainerLowest
    }
    val targetFg = if (isCandidate) scheme.primary else scheme.onSurface
    val lipColor = if (isDark) scheme.outlineVariant else ext.surfaceContainerHighest
    val dashColor = scheme.outline

    val bg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = GridlineMotion.DecelEasing),
        label = "keyBg",
    )
    val fg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = GridlineMotion.DecelEasing),
        label = "keyFg",
    )
    val keyAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.44f else 1f,
        animationSpec = tween(durationMillis = 180, easing = GridlineMotion.DecelEasing),
        label = "keyAlpha",
    )

    val lipPx = remember(density) { with(density) { 2.dp.toPx() } }
    val candidatePressTyPx = remember(density) { with(density) { 1.dp.toPx() } }
    val faceTranslationY by animateFloatAsState(
        targetValue = when {
            !isCandidate && pressed -> lipPx
            isCandidate && pressed -> candidatePressTyPx
            else -> 0f
        },
        animationSpec = if (pressed) {
            tween(durationMillis = 45, easing = GridlineMotion.DecelEasing)
        } else {
            GridlineMotion.detentSpring()
        },
        label = "keyTy",
    )
    val keyScale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = if (pressed) {
            tween(durationMillis = 45, easing = GridlineMotion.DecelEasing)
        } else {
            GridlineMotion.detentSpring()
        },
        label = "keyScale",
    )

    val radiusPx = remember(density) { with(density) { 14.dp.toPx() } }
    val digitStyle = if (isCandidate) {
        GridlineTypographyTokens.monoMd.copy(
            fontSize = 18.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    } else {
        GridlineTypographyTokens.headlineMd.copy(
            fontSize = 21.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val remainingStyle = GridlineTypographyTokens.labelSm.copy(
        fontSize = 9.5.sp,
        lineHeight = 10.sp,
        fontFeatureSettings = "tnum",
    )

    // Fixed 56.dp outer height prevents any jump when switching Normal <-> Candidate.
    Box(
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                alpha = keyAlpha
                scaleX = keyScale
                scaleY = keyScale
            }
            .clip(GridlineShapes.lg)
            .background(if (!isCandidate) lipColor else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (isCandidate) {
                    if (isCompleted) "Candidate $digit, all placed" else "Candidate $digit"
                } else if (isCompleted) {
                    "Enter $digit, all placed"
                } else if (showRemainingCounts) {
                    "Enter $digit, $remainingCount left"
                } else {
                    "Enter $digit"
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(bottom = 2.dp)
                .graphicsLayer { translationY = faceTranslationY }
                .clip(GridlineShapes.lg)
                .background(bg)
                .then(
                    if (isCandidate) {
                        Modifier.drawWithContent {
                            drawContent()
                            val inset = dashStroke.width / 2f
                            drawRoundRect(
                                color = dashColor,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - dashStroke.width, size.height - dashStroke.width),
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = dashStroke,
                            )
                        }
                    } else {
                        Modifier.border(
                            width = 1.dp,
                            color = scheme.outlineVariant.copy(alpha = if (isDark) 0.7f else 0.9f),
                            shape = GridlineShapes.lg,
                        )
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isCandidate || !showRemainingCounts) {
                Text(
                    text = digit.toString(),
                    style = digitStyle,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = digit.toString(),
                        style = digitStyle,
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (!isCompleted) {
                        Text(
                            text = remainingCount.toString(),
                            style = remainingStyle,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.62f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
