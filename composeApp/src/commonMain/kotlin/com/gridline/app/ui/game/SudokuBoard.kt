package com.gridline.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.BoardDerivation
import com.gridline.app.domain.GameUiState
import com.gridline.app.domain.Settings
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.isDarkColorScheme

/**
 * Pure geometry helper mapping pixel coordinates <-> cell indices identically
 * for both Canvas rendering and touch-down hit-testing.
 */
private class BoardGridMetrics(
    totalPx: Float,
    val outerPx: Float,
    val boxGapPx: Float,
    val hairlinePx: Float,
) {
    val cellSize: Float = ((totalPx - outerPx * 2f - boxGapPx * 2f - hairlinePx * 6f) / 9f).coerceAtLeast(0f)
    val offsets = FloatArray(9).apply {
        this[0] = outerPx
        for (i in 1..8) {
            val gap = if (i % 3 == 0) boxGapPx else hairlinePx
            this[i] = this[i - 1] + cellSize + gap
        }
    }

    fun cellIndexAt(x: Float, y: Float): Int? {
        if (x < 0f || y < 0f || cellSize <= 0f) return null
        val col = axisIndexAt(x)
        val row = axisIndexAt(y)
        return if (row in 0..8 && col in 0..8) BoardGeometry.indexOf(row, col) else null
    }

    private fun axisIndexAt(pos: Float): Int {
        for (i in 0..8) {
            val start = offsets[i]
            val end = if (i == 8) start + cellSize + outerPx else offsets[i + 1]
            if (pos < end) return i
        }
        return -1
    }
}

@Composable
fun SudokuBoard(
    state: GameUiState,
    settings: Settings,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val isDark = isDarkColorScheme()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val currentOnCellClick by rememberUpdatedState(onCellClick)

    // Precompute derived board arrays once per content change (never 81x per tap/tick).
    val effectiveValues = remember(state.givens, state.userEntries) {
        BoardDerivation.effectiveValues(state.givens, state.userEntries)
    }
    val effectiveCandidates = remember(
        state.givens,
        state.userEntries,
        state.candidates,
        state.autoCandidates,
        state.autoCandidateExcluded,
        effectiveValues,
    ) {
        BoardDerivation.effectiveCandidates(
            givens = state.givens,
            userEntries = state.userEntries,
            candidates = state.candidates,
            autoCandidates = state.autoCandidates,
            autoCandidateExcluded = state.autoCandidateExcluded,
            effectiveValues = effectiveValues,
        )
    }

    // Memoize accessibility labels once per board content/error/hint change.
    val accessibilityLabels = remember(
        effectiveValues,
        effectiveCandidates,
        state.givens,
        state.errorFlags,
        state.hintCellIndex,
    ) {
        Array(BoardGeometry.CELL_COUNT) { idx ->
            val row = BoardGeometry.rowOf(idx)
            val col = BoardGeometry.colOf(idx)
            val value = effectiveValues[idx]
            val isGiven = state.givens[idx] != 0
            val isError = state.errorFlags[idx]
            val isHint = state.hintCellIndex == idx
            val mask = effectiveCandidates[idx]
            buildString {
                append("Row ${row + 1}, Column ${col + 1}, ")
                when {
                    value != 0 && isGiven -> append("given $value")
                    value != 0 && isError -> append("$value, incorrect")
                    value != 0 -> append("$value")
                    mask != 0 -> {
                        append("candidates ")
                        var first = true
                        for (d in 1..9) {
                            if ((mask and BoardGeometry.digitBit(d)) != 0) {
                                if (!first) append(", ")
                                append(d)
                                first = false
                            }
                        }
                    }
                    else -> append("empty")
                }
                if (isHint) append(", hinted")
            }
        }
    }

    // Hoist colors once.
    val boxGapColor = if (isDark) scheme.outline else scheme.onSurface
    val hairlineColor = scheme.outlineVariant
    val errorBg = scheme.errorContainer
    val errorFg = scheme.onErrorContainer
    val hintBg = scheme.tertiaryContainer
    val hintFg = scheme.onTertiaryContainer
    val selectedBg = if (isDark) scheme.primaryContainer else scheme.primary
    val selectedFg = if (isDark) scheme.onPrimaryContainer else scheme.onPrimary
    val identicalBg = if (isDark) scheme.secondaryContainer else scheme.primaryContainer
    val identicalFg = if (isDark) scheme.onSecondaryContainer else scheme.onPrimaryContainer
    val peerBg = ext.surfaceContainerHigh
    val defaultBg = ext.surfaceContainerLowest
    val givenFg = scheme.onSurface
    val normalFg = scheme.primary
    val candidateDefaultFg = scheme.onSurfaceVariant
    val candidateMatchPrimaryFg = scheme.primary
    val errorDotColor = scheme.error
    val selectedInsetColor = scheme.primary

    // Hoist & cache TextLayoutResults for digits 1..9 (given, normal, candidate regular, candidate bold match).
    val givenBaseStyle = GridlineTypographyTokens.gridDigit
    val normalBaseStyle = GridlineTypographyTokens.gridNormalDigit
    val candidateBaseStyle = GridlineTypographyTokens.gridCandidate

    val givenLayouts = remember(textMeasurer, givenBaseStyle, density) {
        val style = givenBaseStyle.copy(lineHeightStyle = TightLineHeightStyle)
        Array(9) { i -> textMeasurer.measure((i + 1).toString(), style = style, maxLines = 1, softWrap = false) }
    }
    val normalLayouts = remember(textMeasurer, normalBaseStyle, density) {
        val style = normalBaseStyle.copy(lineHeightStyle = TightLineHeightStyle)
        Array(9) { i -> textMeasurer.measure((i + 1).toString(), style = style, maxLines = 1, softWrap = false) }
    }
    val candidateRegularLayouts = remember(textMeasurer, candidateBaseStyle, density) {
        val style = candidateBaseStyle.copy(
            fontWeight = FontWeight.Medium,
            lineHeightStyle = TightLineHeightStyle,
        )
        Array(9) { i -> textMeasurer.measure((i + 1).toString(), style = style, maxLines = 1, softWrap = false) }
    }
    val candidateMatchLayouts = remember(textMeasurer, candidateBaseStyle, density) {
        val style = candidateBaseStyle.copy(
            fontWeight = FontWeight.Bold,
            lineHeightStyle = TightLineHeightStyle,
        )
        Array(9) { i -> textMeasurer.measure((i + 1).toString(), style = style, maxLines = 1, softWrap = false) }
    }

    // Hoist stroke / dimension px values once per density change.
    val dims = remember(density) {
        with(density) {
            object {
                val outerPx = 2.dp.toPx()
                val boxGapPx = 2.dp.toPx()
                val hairlinePx = 1.dp.toPx()
                val errorDotRadius = 3.5.dp.toPx()
                val errorDotInset = 3.dp.toPx()
                val selectedInsetPad = 3.dp.toPx()
                val selectedInsetStrokeWidth = 2.dp.toPx()
                val selectedInsetCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val selectedInsetStroke = Stroke(width = 2.dp.toPx())
                val candidatePad = 2.dp.toPx()
            }
        }
    }

    val selectedIdx = state.selectedIndex
    val selectedRow = selectedIdx?.let(BoardGeometry::rowOf)
    val selectedCol = selectedIdx?.let(BoardGeometry::colOf)
    val selectedBox = selectedIdx?.let(BoardGeometry::boxOf)
    val selectedValue = if (selectedIdx != null) effectiveValues[selectedIdx] else 0
    val highlightIdenticalValue = if (settings.highlightIdentical) selectedValue else 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(GridlineShapes.sm)
            .pointerInput(dims) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val metrics = BoardGridMetrics(
                        totalPx = size.width.toFloat(),
                        outerPx = dims.outerPx,
                        boxGapPx = dims.boxGapPx,
                        hairlinePx = dims.hairlinePx,
                    )
                    metrics.cellIndexAt(down.position.x, down.position.y)?.let { idx ->
                        currentOnCellClick(idx)
                    }
                }
            },
    ) {
        // Single-Canvas board: fills, grid lines, box borders, main digits, candidates, error dots, selected ring.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val metrics = BoardGridMetrics(
                totalPx = side,
                outerPx = dims.outerPx,
                boxGapPx = dims.boxGapPx,
                hairlinePx = dims.hairlinePx,
            )
            val cellSize = metrics.cellSize
            val offsets = metrics.offsets

            // Draw outer border + 3x3 box divider background in one fill.
            drawRect(color = boxGapColor, topLeft = Offset.Zero, size = Size(side, side))

            // Draw 1.dp hairline background inside each 3x3 box (9 rects instead of 40 Spacers).
            val boxSpan = cellSize * 3f + dims.hairlinePx * 2f
            for (br in 0..2) {
                val top = offsets[br * 3]
                for (bc in 0..2) {
                    drawRect(
                        color = hairlineColor,
                        topLeft = Offset(offsets[bc * 3], top),
                        size = Size(boxSpan, boxSpan),
                    )
                }
            }

            val cellSizeObj = Size(cellSize, cellSize)
            val candAreaSize = (cellSize - dims.candidatePad * 2f).coerceAtLeast(0f)
            val candSlot = candAreaSize / 3f

            for (idx in 0 until BoardGeometry.CELL_COUNT) {
                val row = BoardGeometry.rowOf(idx)
                val col = BoardGeometry.colOf(idx)
                val cellLeft = offsets[col]
                val cellTop = offsets[row]

                val isGiven = state.givens[idx] != 0
                val value = effectiveValues[idx]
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

                // Visual highlight precedence (spec §5.3):
                // Error > Hint > Selected > Identical > Peer > Default
                val bgColor = when {
                    isError -> errorBg
                    isHint -> hintBg
                    isSelected -> selectedBg
                    isIdentical -> identicalBg
                    isPeer -> peerBg
                    else -> defaultBg
                }
                drawRect(
                    color = bgColor,
                    topLeft = Offset(cellLeft, cellTop),
                    size = cellSizeObj,
                )

                if (value != 0) {
                    val fgColor = when {
                        isError -> errorFg
                        isHint -> hintFg
                        isSelected -> selectedFg
                        isIdentical -> identicalFg
                        isGiven -> givenFg
                        else -> normalFg
                    }
                    val layout = if (isGiven) givenLayouts[value - 1] else normalLayouts[value - 1]
                    drawText(
                        textLayoutResult = layout,
                        color = fgColor,
                        topLeft = Offset(
                            cellLeft + (cellSize - layout.size.width) * 0.5f,
                            cellTop + (cellSize - layout.size.height) * 0.5f,
                        ),
                    )
                } else {
                    val mask = effectiveCandidates[idx]
                    if (mask != 0) {
                        val baseCandidateColor = when {
                            isError -> errorFg
                            isHint -> hintFg
                            isSelected -> selectedFg
                            else -> candidateDefaultFg
                        }
                        val matchCandidateColor = when {
                            isSelected && !isError && !isHint -> selectedFg
                            else -> candidateMatchPrimaryFg
                        }
                        val gridLeft = cellLeft + dims.candidatePad
                        val gridTop = cellTop + dims.candidatePad
                        for (d in 1..9) {
                            if ((mask and BoardGeometry.digitBit(d)) != 0) {
                                val isMatch = highlightIdenticalValue != 0 && d == highlightIdenticalValue
                                val layout = if (isMatch) candidateMatchLayouts[d - 1] else candidateRegularLayouts[d - 1]
                                val cr = (d - 1) / 3
                                val cc = (d - 1) % 3
                                drawText(
                                    textLayoutResult = layout,
                                    color = if (isMatch) matchCandidateColor else baseCandidateColor,
                                    topLeft = Offset(
                                        gridLeft + cc * candSlot + (candSlot - layout.size.width) * 0.5f,
                                        gridTop + cr * candSlot + (candSlot - layout.size.height) * 0.5f,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Floating inset border when Error or Hint overlaps with Selected.
                if (isSelected && (isError || isHint)) {
                    val halfStroke = dims.selectedInsetStrokeWidth * 0.5f
                    val inset = dims.selectedInsetPad + halfStroke
                    val inner = (cellSize - inset * 2f).coerceAtLeast(0f)
                    drawRoundRect(
                        color = selectedInsetColor,
                        topLeft = Offset(cellLeft + inset, cellTop + inset),
                        size = Size(inner, inner),
                        cornerRadius = dims.selectedInsetCorner,
                        style = dims.selectedInsetStroke,
                    )
                }

                // Error corner indicator: 7.dp circular dot at top-right (3.dp inset).
                if (isError) {
                    val r = dims.errorDotRadius
                    drawCircle(
                        color = errorDotColor,
                        radius = r,
                        center = Offset(
                            cellLeft + cellSize - dims.errorDotInset - r,
                            cellTop + dims.errorDotInset + r,
                        ),
                    )
                }
            }
        }

        // Pure semantics overlay for TalkBack focus & activation (no draw, no clickable/ripple overhead).
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..8) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    for (col in 0..8) {
                        val idx = BoardGeometry.indexOf(row, col)
                        val isSelected = selectedIdx == idx
                        val label = accessibilityLabels[idx]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    role = Role.Button
                                    contentDescription = label
                                    selected = isSelected
                                    onClick {
                                        currentOnCellClick(idx)
                                        true
                                    }
                                },
                        )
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
