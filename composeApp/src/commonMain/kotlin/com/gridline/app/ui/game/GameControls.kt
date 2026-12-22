package com.gridline.app.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        UtilityActionButton(
            icon = GridlineIcons.Undo,
            label = "Undo",
            enabled = canUndo,
            onClick = onUndo,
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Redo,
            label = "Redo",
            enabled = canRedo,
            onClick = onRedo,
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Erase,
            label = "Erase",
            enabled = true,
            onClick = onErase,
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.Hint,
            label = "Hint",
            enabled = true,
            onClick = onHint,
            accentTint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f),
        )
        UtilityActionButton(
            icon = GridlineIcons.CheckCircle,
            label = "Check",
            enabled = true,
            onClick = onCheck,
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

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .clip(GridlineShapes.md)
            .background(ext.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), GridlineShapes.md)
            .clickable(
                enabled = enabled,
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(GridlineShapes.full)
            .background(ext.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeSegment(
            label = "Normal",
            isSelected = mode == InputMode.NORMAL,
            selectedBg = if (isDark) scheme.primaryContainer else scheme.primary,
            selectedFg = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary,
            onClick = { onModeChange(InputMode.NORMAL) },
            modifier = Modifier.weight(1f),
        )
        ModeSegment(
            label = "Candidate",
            isSelected = mode == InputMode.CANDIDATE,
            selectedBg = if (isDark) scheme.secondaryContainer else ext.surfaceContainerLowest,
            selectedFg = if (isDark) scheme.onSecondaryContainer else scheme.primary,
            showDashedBorderWhenSelected = true,
            onClick = { onModeChange(InputMode.CANDIDATE) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeSegment(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDashedBorderWhenSelected: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (isSelected) selectedBg else Color.Transparent,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "modeSegmentBg",
    )
    val fg by animateColorAsState(
        targetValue = if (isSelected) selectedFg else scheme.onSurfaceVariant,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "modeSegmentFg",
    )
    val dashColor = scheme.primary

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(GridlineShapes.full)
            .background(bg)
            .then(
                if (isSelected && showDashedBorderWhenSelected) {
                    Modifier.drawWithContent {
                        drawContent()
                        val strokePx = 1.25.dp.toPx()
                        val inset = strokePx / 2f
                        drawRoundRect(
                            color = dashColor,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
                            ),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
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
    completedDigits: Set<Int>,
    onDigitClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            for (digit in 1..5) {
                KeypadKey(
                    digit = digit,
                    mode = mode,
                    isCompleted = digit in completedDigits,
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
                KeypadKey(
                    digit = digit,
                    mode = mode,
                    isCompleted = digit in completedDigits,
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
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val isDark = isDarkColorScheme()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val isCandidate = mode == InputMode.CANDIDATE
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
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "keyBg",
    )
    val fg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "keyFg",
    )

    val lipHeight = if (!isCandidate && !pressed) 2.dp else 0.dp
    val digitStyle = if (isCandidate) {
        GridlineTypographyTokens.monoMd.copy(
            fontSize = 18.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    } else {
        GridlineTypographyTokens.headlineMd.copy(
            fontSize = 22.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer { alpha = if (isCompleted) 0.6f else 1f }
            .clip(GridlineShapes.lg)
            .background(if (!isCandidate) lipColor else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = buildString {
                    append(if (isCandidate) "Candidate $digit" else "Enter $digit")
                    if (isCompleted) append(", all placed")
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight)
                .heightIn(min = 50.dp)
                .clip(GridlineShapes.lg)
                .background(bg)
                .then(
                    if (isCandidate) {
                        Modifier.drawWithContent {
                            drawContent()
                            val strokePx = 1.4.dp.toPx()
                            val inset = strokePx / 2f
                            val radiusPx = 14.dp.toPx()
                            drawRoundRect(
                                color = dashColor,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = Stroke(
                                    width = strokePx,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                                ),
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
            Text(
                text = digit.toString(),
                style = digitStyle,
                color = fg,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun AutoCandidatesCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(GridlineShapes.md)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = scheme.primary,
                checkmarkColor = scheme.onPrimary,
                uncheckedColor = scheme.outline,
            ),
        )
        Text(
            text = "Auto candidates",
            style = GridlineTypographyTokens.labelLg,
            color = if (checked) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
