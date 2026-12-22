package com.gridline.app.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.BoardDerivation
import com.gridline.app.domain.GameUiState
import com.gridline.app.domain.Settings
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.isDarkColorScheme
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Cached glyph layout + optical ink-center offset so digits 1..9 sit dead-center
 * inside cells and 3×3 candidate slots with zero text measurement during transitions.
 */
@Immutable
class CachedGlyph(
    val layout: TextLayoutResult,
    val centerXOffset: Float,
    val centerYOffset: Float,
)

@Immutable
class BoardTextCache(
    val given: Array<CachedGlyph>,
    val normal: Array<CachedGlyph>,
    val candidateRegular: Array<CachedGlyph>,
    val candidateMatch: Array<CachedGlyph>,
)

val LocalBoardTextCache = staticCompositionLocalOf<BoardTextCache?> { null }

@Composable
fun rememberBoardTextCache(): BoardTextCache {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val givenBaseStyle = GridlineTypographyTokens.gridDigit
    val normalBaseStyle = GridlineTypographyTokens.gridNormalDigit
    val candidateBaseStyle = GridlineTypographyTokens.gridCandidate

    return remember(textMeasurer, density, givenBaseStyle, normalBaseStyle, candidateBaseStyle) {
        fun buildGlyphs(style: androidx.compose.ui.text.TextStyle): Array<CachedGlyph> =
            Array(9) { i ->
                val layout = textMeasurer.measure(
                    text = (i + 1).toString(),
                    style = style,
                    maxLines = 1,
                    softWrap = false,
                )
                val bbox = if (layout.layoutInput.text.isNotEmpty()) {
                    layout.getBoundingBox(0)
                } else {
                    null
                }
                val inkCenterX = if (bbox != null && bbox.width > 0f) {
                    (bbox.left + bbox.right) * 0.5f
                } else {
                    layout.size.width * 0.5f
                }
                val inkCenterY = if (bbox != null && bbox.height > 0f) {
                    (bbox.top + bbox.bottom) * 0.5f
                } else {
                    layout.size.height * 0.5f
                }
                CachedGlyph(
                    layout = layout,
                    centerXOffset = inkCenterX,
                    centerYOffset = inkCenterY,
                )
            }

        BoardTextCache(
            given = buildGlyphs(givenBaseStyle.copy(lineHeightStyle = TightLineHeightStyle)),
            normal = buildGlyphs(normalBaseStyle.copy(lineHeightStyle = TightLineHeightStyle)),
            candidateRegular = buildGlyphs(
                candidateBaseStyle.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeightStyle = TightLineHeightStyle,
                ),
            ),
            candidateMatch = buildGlyphs(
                candidateBaseStyle.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeightStyle = TightLineHeightStyle,
                ),
            ),
        )
    }
}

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

private enum class ShimmerUnitKind { ROW, COL, BOX }

private data class ShimmerUnit(val kind: ShimmerUnitKind, val index: Int)

/**
 * Checks conflict-free completed units (digits 1..9 with zero duplicates and zero error flags).
 * Intentionally ignores `solution` so Auto-check OFF never leaks correctness.
 */
private fun conflictFreeCompletedUnits(
    effectiveValues: IntArray,
    errorFlags: List<Boolean>,
): Set<ShimmerUnit> {
    val result = mutableSetOf<ShimmerUnit>()
    fun isComplete(indices: IntArray): Boolean {
        var mask = 0
        for (idx in indices) {
            val v = effectiveValues[idx]
            if (v !in 1..9 || errorFlags[idx]) return false
            mask = mask or BoardGeometry.digitBit(v)
        }
        return mask == BoardGeometry.ALL_DIGITS_MASK
    }
    for (r in 0..8) if (isComplete(BoardGeometry.ROWS[r])) result.add(ShimmerUnit(ShimmerUnitKind.ROW, r))
    for (c in 0..8) if (isComplete(BoardGeometry.COLS[c])) result.add(ShimmerUnit(ShimmerUnitKind.COL, c))
    for (b in 0..8) if (isComplete(BoardGeometry.BOXES[b])) result.add(ShimmerUnit(ShimmerUnitKind.BOX, b))
    return result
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
    // Prefer pre-warmed cache from GridlineApp root so frame 1 of HOME -> GAME does 0 measurements.
    val textCache = LocalBoardTextCache.current ?: rememberBoardTextCache()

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

    // --- Micro-interaction state (pure Canvas, zero extra layout nodes) ---
    var popCellIndex by remember(state.seed) { mutableIntStateOf(-1) }
    val popProgress = remember(state.seed) { Animatable(1f) }

    var shakeCells by remember(state.seed) { mutableStateOf(emptySet<Int>()) }
    val shakeProgress = remember(state.seed) { Animatable(1f) }

    var shimmerUnits by remember(state.seed) { mutableStateOf(emptySet<ShimmerUnit>()) }
    val shimmerProgress = remember(state.seed) { Animatable(1f) }

    var waveOriginIndex by remember(state.seed) { mutableIntStateOf(40) }
    val waveProgress = remember(state.seed) { Animatable(0f) }

    var prevEntries by remember(state.seed) { mutableStateOf(state.userEntries) }
    var prevErrors by remember(state.seed) { mutableStateOf(state.errorFlags) }
    var prevCompletedUnits by remember(state.seed) {
        mutableStateOf(conflictFreeCompletedUnits(effectiveValues, state.errorFlags))
    }
    var prevHasCompletion by remember(state.seed) { mutableStateOf(state.completion != null) }

    LaunchedEffect(state.seed, state.userEntries, state.errorFlags, state.completion) {
        var placedIdx = -1
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            val nextV = state.userEntries[i]
            if (nextV != 0 && nextV != prevEntries[i]) {
                placedIdx = i
                break
            }
        }

        val newlyFlagged = mutableSetOf<Int>()
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            if (state.errorFlags[i] && !prevErrors[i]) {
                newlyFlagged.add(i)
            }
        }

        val currentUnits = conflictFreeCompletedUnits(effectiveValues, state.errorFlags)
        val newlyCompletedUnits = currentUnits - prevCompletedUnits

        val justCompleted = state.completion != null && !prevHasCompletion

        prevEntries = state.userEntries
        prevErrors = state.errorFlags
        prevCompletedUnits = currentUnits
        prevHasCompletion = state.completion != null

        if (placedIdx >= 0) {
            popCellIndex = placedIdx
            waveOriginIndex = placedIdx
            launch {
                popProgress.snapTo(0f)
                popProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 155, easing = GridlineMotion.DecelEasing),
                )
            }
        }

        if (newlyFlagged.isNotEmpty()) {
            shakeCells = newlyFlagged
            launch {
                shakeProgress.snapTo(0f)
                shakeProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 210, easing = GridlineMotion.DecelEasing),
                )
                shakeCells = emptySet()
            }
        }

        if (newlyCompletedUnits.isNotEmpty() && !justCompleted) {
            shimmerUnits = newlyCompletedUnits
            launch {
                shimmerProgress.snapTo(0f)
                shimmerProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = GridlineMotion.DecelEasing),
                )
                shimmerUnits = emptySet()
            }
        }

        if (justCompleted) {
            launch {
                waveProgress.snapTo(0f)
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = GridlineMotion.DecelEasing),
                )
            }
        }
    }

    // Hoist colors once.
    val boxGapColor = if (isDark) scheme.outline else scheme.onSurface
    val hairlineColor = scheme.outlineVariant
    val errorBg = scheme.errorContainer
    val errorSelectedBg = lerp(scheme.errorContainer, scheme.error, if (isDark) 0.18f else 0.10f)
    val errorFg = scheme.onErrorContainer
    val hintBg = scheme.tertiaryContainer
    val hintSelectedBg = lerp(scheme.tertiaryContainer, scheme.tertiary, if (isDark) 0.24f else 0.15f)
    val hintFg = scheme.onTertiaryContainer
    val hintFocusStrokeColor = scheme.tertiary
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
    val shimmerColor = if (isDark) scheme.primary.copy(alpha = 0.22f) else scheme.primary.copy(alpha = 0.16f)
    val waveColor = if (isDark) ext.success.copy(alpha = 0.26f) else scheme.primary.copy(alpha = 0.20f)

    // Hoist stroke / dimension px values once per density change.
    val dims = remember(density) {
        with(density) {
            object {
                val outerPx = 2.dp.toPx()
                val boxGapPx = 2.dp.toPx()
                val hairlinePx = 1.dp.toPx()
                val errorDotRadius = 3.dp.toPx()
                val errorDotInset = 4.dp.toPx()
                val focusStrokeWidth = 2.2.dp.toPx()
                val focusStroke = Stroke(width = 2.2.dp.toPx())
                val candidatePad = 2.5.dp.toPx()
                val shakeAmplitude = 3.5.dp.toPx()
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
            val popP = popProgress.value
            val shakeP = shakeProgress.value
            val shimmerP = shimmerProgress.value
            val waveP = waveProgress.value

            // Pass 1: cell fills
            for (idx in 0 until BoardGeometry.CELL_COUNT) {
                val row = BoardGeometry.rowOf(idx)
                val col = BoardGeometry.colOf(idx)
                val cellLeft = offsets[col]
                val cellTop = offsets[row]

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

                // Visual highlight precedence: Error > Hint > Selected > Identical > Peer > Default
                // When Error or Hint overlaps Selected, blend to a richer focused tint (no detached box).
                val bgColor = when {
                    isError && isSelected -> errorSelectedBg
                    isError -> errorBg
                    isHint && isSelected -> hintSelectedBg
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
            }

            // Pass 2: calm unit-completion shimmer sweep (purely visual, translucent band)
            if (shimmerUnits.isNotEmpty() && shimmerP < 1f) {
                val alphaFade = sin(shimmerP * PI).toFloat().coerceIn(0f, 1f)
                val bandColor = shimmerColor.copy(alpha = shimmerColor.alpha * alphaFade)
                val rowSpan = cellSize * 9f + dims.hairlinePx * 6f + dims.boxGapPx * 2f
                shimmerUnits.forEach { unit ->
                    when (unit.kind) {
                        ShimmerUnitKind.ROW -> {
                            val top = offsets[unit.index]
                            clipRect(offsets[0], top, offsets[0] + rowSpan, top + cellSize) {
                                val sweepX = offsets[0] - rowSpan * 0.3f + rowSpan * 1.6f * shimmerP
                                val bandW = rowSpan * 0.42f
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, bandColor, Color.Transparent),
                                        startX = sweepX - bandW * 0.5f,
                                        endX = sweepX + bandW * 0.5f,
                                    ),
                                    topLeft = Offset(offsets[0], top),
                                    size = Size(rowSpan, cellSize),
                                )
                            }
                        }
                        ShimmerUnitKind.COL -> {
                            val left = offsets[unit.index]
                            clipRect(left, offsets[0], left + cellSize, offsets[0] + rowSpan) {
                                val sweepY = offsets[0] - rowSpan * 0.3f + rowSpan * 1.6f * shimmerP
                                val bandH = rowSpan * 0.42f
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, bandColor, Color.Transparent),
                                        startY = sweepY - bandH * 0.5f,
                                        endY = sweepY + bandH * 0.5f,
                                    ),
                                    topLeft = Offset(left, offsets[0]),
                                    size = Size(cellSize, rowSpan),
                                )
                            }
                        }
                        ShimmerUnitKind.BOX -> {
                            val br = unit.index / 3
                            val bc = unit.index % 3
                            val left = offsets[bc * 3]
                            val top = offsets[br * 3]
                            drawRect(
                                color = bandColor,
                                topLeft = Offset(left, top),
                                size = Size(boxSpan, boxSpan),
                            )
                        }
                    }
                }
            }

            // Pass 3: completion radial wave ring expanding gently across the grid
            if (waveP > 0f && waveP < 1f) {
                val originRow = BoardGeometry.rowOf(waveOriginIndex)
                val originCol = BoardGeometry.colOf(waveOriginIndex)
                val ox = offsets[originCol] + cellSize * 0.5f
                val oy = offsets[originRow] + cellSize * 0.5f
                val maxRadius = hypot(side.toDouble(), side.toDouble()).toFloat() * 0.92f
                val currentRadius = maxRadius * waveP
                val outerRadius = (currentRadius + side * 0.14f).coerceAtLeast(1f)
                val innerStop = ((currentRadius - side * 0.14f) / outerRadius).coerceIn(0f, 0.98f)
                val peakStop = (currentRadius / outerRadius).coerceIn(innerStop, 0.99f)
                val alpha = (1f - waveP) * (1f - waveP * 0.25f)
                clipRect(0f, 0f, side, side) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                innerStop to Color.Transparent,
                                peakStop to waveColor.copy(alpha = waveColor.alpha * alpha),
                                1f to Color.Transparent,
                            ),
                            center = Offset(ox, oy),
                            radius = outerRadius,
                        ),
                        radius = outerRadius,
                        center = Offset(ox, oy),
                    )
                }
            }

            // Pass 4: digits, candidates, and error corner dots
            for (idx in 0 until BoardGeometry.CELL_COUNT) {
                val row = BoardGeometry.rowOf(idx)
                val col = BoardGeometry.colOf(idx)
                val cellLeft = offsets[col]
                val cellTop = offsets[row]
                val cellCenterX = cellLeft + cellSize * 0.5f
                val cellCenterY = cellTop + cellSize * 0.5f

                val isGiven = state.givens[idx] != 0
                val value = effectiveValues[idx]
                val isSelected = selectedIdx == idx
                val isError = state.errorFlags[idx]
                val isHint = state.hintCellIndex == idx
                val isIdentical = !isSelected &&
                    settings.highlightIdentical &&
                    selectedValue != 0 &&
                    value == selectedValue

                if (value != 0) {
                    val fgColor = when {
                        isError -> errorFg
                        isHint -> hintFg
                        isSelected -> selectedFg
                        isIdentical -> identicalFg
                        isGiven -> givenFg
                        else -> normalFg
                    }
                    val glyph = if (isGiven) textCache.given[value - 1] else textCache.normal[value - 1]
                    val drawTopLeft = Offset(
                        cellCenterX - glyph.centerXOffset,
                        cellCenterY - glyph.centerYOffset,
                    )

                    val isPopping = idx == popCellIndex && popP < 1f
                    val isShaking = idx in shakeCells && shakeP < 1f
                    if (isPopping || isShaking) {
                        val scale = if (isPopping) 1f + 0.22f * (1f - popP) else 1f
                        val dx = if (isShaking) {
                            dims.shakeAmplitude * sin(shakeP * PI * 4.0).toFloat() * (1f - shakeP)
                        } else {
                            0f
                        }
                        withTransform({
                            if (dx != 0f) translate(left = dx, top = 0f)
                            if (scale != 1f) scale(scale, scale, pivot = Offset(cellCenterX, cellCenterY))
                        }) {
                            drawText(
                                textLayoutResult = glyph.layout,
                                color = fgColor,
                                topLeft = drawTopLeft,
                            )
                        }
                    } else {
                        drawText(
                            textLayoutResult = glyph.layout,
                            color = fgColor,
                            topLeft = drawTopLeft,
                        )
                    }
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
                                val glyph = if (isMatch) {
                                    textCache.candidateMatch[d - 1]
                                } else {
                                    textCache.candidateRegular[d - 1]
                                }
                                val cr = (d - 1) / 3
                                val cc = (d - 1) % 3
                                val slotCenterX = gridLeft + cc * candSlot + candSlot * 0.5f
                                val slotCenterY = gridTop + cr * candSlot + candSlot * 0.5f
                                drawText(
                                    textLayoutResult = glyph.layout,
                                    color = if (isMatch) matchCandidateColor else baseCandidateColor,
                                    topLeft = Offset(
                                        slotCenterX - glyph.centerXOffset,
                                        slotCenterY - glyph.centerYOffset,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Error corner indicator: crisp dot at top-right.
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

            // Pass 5: cell-flush perimeter focus ring when Error or Hint overlaps Selected.
            // Hugs exact cell edges (zero detached gap, zero obstruction of digits or candidates).
            if (selectedIdx != null) {
                val isError = state.errorFlags[selectedIdx]
                val isHint = state.hintCellIndex == selectedIdx
                if (isError || isHint) {
                    val row = BoardGeometry.rowOf(selectedIdx)
                    val col = BoardGeometry.colOf(selectedIdx)
                    val cellLeft = offsets[col]
                    val cellTop = offsets[row]
                    val half = dims.focusStrokeWidth * 0.5f
                    val inner = (cellSize - dims.focusStrokeWidth).coerceAtLeast(0f)
                    drawRect(
                        color = if (isError) errorDotColor else hintFocusStrokeColor,
                        topLeft = Offset(cellLeft + half, cellTop + half),
                        size = Size(inner, inner),
                        style = dims.focusStroke,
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
