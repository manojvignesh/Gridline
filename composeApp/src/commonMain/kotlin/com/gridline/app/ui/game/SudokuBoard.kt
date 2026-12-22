package com.gridline.app.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.GameUiState
import com.gridline.app.domain.Settings
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.isDarkColorScheme

@Composable
fun SudokuBoard(
    state: GameUiState,
    settings: Settings,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkColorScheme()
    val boxGapColor = if (isDark) scheme.outline else scheme.onSurface
    val hairlineColor = scheme.outlineVariant

    val selectedIdx = state.selectedIndex
    val selectedRow = selectedIdx?.let(BoardGeometry::rowOf)
    val selectedCol = selectedIdx?.let(BoardGeometry::colOf)
    val selectedBox = selectedIdx?.let(BoardGeometry::boxOf)
    val selectedValue = selectedIdx?.let(state::effectiveValueAt) ?: 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(GridlineShapes.sm)
            .background(boxGapColor)
            .padding(2.dp),
    ) {
        for (boxRow in 0..2) {
            if (boxRow > 0) {
                Spacer(modifier = Modifier.height(2.dp))
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (boxCol in 0..2) {
                    if (boxCol > 0) {
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    // Each 3x3 box uses 1.dp cell hairlines between cells.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(hairlineColor),
                    ) {
                        for (innerRow in 0..2) {
                            if (innerRow > 0) {
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (innerCol in 0..2) {
                                    if (innerCol > 0) {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }
                                    val row = boxRow * 3 + innerRow
                                    val col = boxCol * 3 + innerCol
                                    val idx = BoardGeometry.indexOf(row, col)
                                    val isGiven = state.givens[idx] != 0
                                    val value = if (isGiven) state.givens[idx] else state.userEntries[idx]
                                    val isSelected = selectedIdx == idx
                                    val isError = state.errorFlags[idx]
                                    val isHint = state.hintCellIndex == idx
                                    val isIdentical = !isSelected &&
                                        settings.highlightIdentical &&
                                        selectedValue != 0 &&
                                        value == selectedValue
                                    val isPeer = !isSelected && selectedIdx != null && (
                                        (settings.highlightRow && row == selectedRow) ||
                                            (settings.highlightColumn && col == selectedCol) ||
                                            (settings.highlightBox && BoardGeometry.boxOf(idx) == selectedBox)
                                        )
                                    SudokuCell(
                                        row = row,
                                        col = col,
                                        value = value,
                                        isGiven = isGiven,
                                        candidateMask = if (value == 0) state.candidates[idx] else 0,
                                        selectedValue = if (settings.highlightIdentical) selectedValue else 0,
                                        isError = isError,
                                        isHint = isHint,
                                        isSelected = isSelected,
                                        isIdentical = isIdentical,
                                        isPeer = isPeer,
                                        onClick = { onCellClick(idx) },
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SudokuCell(
    row: Int,
    col: Int,
    value: Int,
    isGiven: Boolean,
    candidateMask: Int,
    selectedValue: Int,
    isError: Boolean,
    isHint: Boolean,
    isSelected: Boolean,
    isIdentical: Boolean,
    isPeer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val isDark = isDarkColorScheme()

    // Visual highlight precedence (spec §5.3):
    // Error > Hint > Selected > Identical > Peer > Default
    val targetBg = when {
        isError -> scheme.errorContainer
        isHint -> scheme.tertiaryContainer
        isSelected -> if (isDark) scheme.primaryContainer else scheme.primary
        isIdentical -> if (isDark) scheme.secondaryContainer else scheme.primaryContainer
        isPeer -> ext.surfaceContainerHigh
        else -> ext.surfaceContainerLowest
    }

    val targetTextColor = when {
        isError -> scheme.onErrorContainer
        isHint -> scheme.onTertiaryContainer
        isSelected -> if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
        isIdentical -> if (isDark) scheme.onSecondaryContainer else scheme.onPrimaryContainer
        isGiven -> scheme.onSurface
        else -> scheme.primary
    }

    val bg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "cellBg",
    )
    val textColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = tween(GridlineMotion.StateChangeMs, easing = FastOutSlowInEasing),
        label = "cellText",
    )

    val accessibilityLabel = buildString {
        append("Row ${row + 1}, Column ${col + 1}, ")
        when {
            value != 0 && isGiven -> append("given $value")
            value != 0 && isError -> append("$value, incorrect")
            value != 0 -> append("$value")
            candidateMask != 0 -> {
                val cands = (1..9).filter { (candidateMask and BoardGeometry.digitBit(it)) != 0 }
                append("candidates ${cands.joinToString(", ")}")
            }
            else -> append("empty")
        }
        if (isHint) append(", hinted")
    }

    Box(
        modifier = modifier
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = accessibilityLabel
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        // Content: Given (22.sp Bold) vs Normal (20.sp Medium) everywhere, or 3x3 candidates.
        if (value != 0) {
            val style = if (isGiven) {
                GridlineTypographyTokens.gridDigit
            } else {
                GridlineTypographyTokens.gridNormalDigit
            }
            Text(
                text = value.toString(),
                style = style.copy(lineHeightStyle = TightLineHeightStyle),
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
        } else if (candidateMask != 0) {
            CandidateMiniGrid(
                candidateMask = candidateMask,
                selectedValue = selectedValue,
                isError = isError,
                isHint = isHint,
                isSelected = isSelected,
            )
        }

        // Floating inset border when Error or Hint overlaps with Selected.
        if (isSelected && (isError || isHint)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 2.dp,
                        color = scheme.primary,
                        shape = RoundedCornerShape(4.dp),
                    ),
            )
        }

        // Error corner indicator: 7.dp circular dot at top-right (3.dp inset).
        // Hint intentionally draws NO corner icon so candidate '3' stays unobstructed.
        if (isError) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(scheme.error),
            )
        }
    }
}

@Composable
private fun CandidateMiniGrid(
    candidateMask: Int,
    selectedValue: Int,
    isError: Boolean,
    isHint: Boolean,
    isSelected: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkColorScheme()
    val baseCandidateColor = when {
        isError -> scheme.onErrorContainer
        isHint -> scheme.onTertiaryContainer
        isSelected -> if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
        else -> scheme.onSurfaceVariant
    }
    val matchingCandidateColor = when {
        isSelected && !isError && !isHint -> if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
        else -> scheme.primary
    }
    val baseStyle = GridlineTypographyTokens.gridCandidate.copy(lineHeightStyle = TightLineHeightStyle)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        for (r in 0..2) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (c in 0..2) {
                    val digit = r * 3 + c + 1
                    val present = (candidateMask and BoardGeometry.digitBit(digit)) != 0
                    val isMatch = present && selectedValue != 0 && digit == selectedValue
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (present) {
                            Text(
                                text = digit.toString(),
                                style = if (isMatch) {
                                    baseStyle.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    baseStyle.copy(fontWeight = FontWeight.Medium)
                                },
                                color = if (isMatch) matchingCandidateColor else baseCandidateColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

private val TightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)
