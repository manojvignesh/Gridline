package com.gridline.app.domain

import androidx.compose.runtime.Immutable
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.Difficulty

@Immutable
sealed interface GameBanner {
    val message: String

    data object HintBoardHasErrors : GameBanner {
        override val message: String = "Fix an incorrect entry first, or use Check to find it."
    }

    data object FullBoardWithErrors : GameBanner {
        override val message: String =
            "Every cell is filled, but something isn't right. Use Check to find it."
    }
}

@Immutable
data class UndoDelta(
    val cellIndex: Int,
    val prevValue: Int,
    val nextValue: Int,
    val prevCandidates: Int,
    val nextCandidates: Int,
    val prevAutoExcluded: Int,
    val nextAutoExcluded: Int,
    val prevError: Boolean,
    val nextError: Boolean,
)

@Immutable
data class CompletionSummary(
    val record: CompletedPuzzle,
    val isPersonalBest: Boolean,
)

@Immutable
data class GameUiState(
    val seed: String,
    val difficulty: Difficulty,
    val givens: List<Int>,
    val solution: List<Int>,
    val userEntries: List<Int>,
    val candidates: List<Int>,
    val errorFlags: List<Boolean>,
    val autoCandidates: Boolean = false,
    val autoCandidateExcluded: List<Int> = List(BoardGeometry.CELL_COUNT) { 0 },
    val selectedIndex: Int? = null,
    val hintCellIndex: Int? = null,
    val inputMode: InputMode = InputMode.NORMAL,
    val elapsedSeconds: Int = 0,
    val hintsUsed: Int = 0,
    val mistakesCount: Int = 0,
    val manualPaused: Boolean = false,
    val modalPaused: Boolean = false,
    val settingsPaused: Boolean = false,
    val backgroundPaused: Boolean = false,
    val banner: GameBanner? = null,
    val toastMessage: String? = null,
    val undoStack: List<UndoDelta> = emptyList(),
    val redoStack: List<UndoDelta> = emptyList(),
    val completion: CompletionSummary? = null,
) {
    val isTimerRunning: Boolean
        get() = completion == null &&
            !manualPaused &&
            !modalPaused &&
            !settingsPaused &&
            !backgroundPaused

    val showOpaquePauseOverlay: Boolean
        get() = completion == null && (manualPaused || backgroundPaused)

    val filledCellsCount: Int
        get() {
            var count = 0
            for (i in 0 until BoardGeometry.CELL_COUNT) {
                if (effectiveValueAt(i) != 0) count++
            }
            return count
        }

    val completedDigits: Set<Int>
        get() {
            val counts = IntArray(10)
            for (i in 0 until BoardGeometry.CELL_COUNT) {
                val value = effectiveValueAt(i)
                if (value in 1..9) {
                    counts[value]++
                }
            }
            val result = mutableSetOf<Int>()
            for (digit in 1..9) {
                if (counts[digit] == BoardGeometry.SIZE) {
                    result.add(digit)
                }
            }
            return result
        }

    val canCheckSelectedCell: Boolean
        get() {
            val idx = selectedIndex ?: return false
            return givens[idx] == 0 && userEntries[idx] != 0
        }

    fun effectiveValueAt(index: Int): Int =
        if (givens[index] != 0) givens[index] else userEntries[index]

    fun displayedCandidates(index: Int): Int {
        if (givens[index] != 0 || userEntries[index] != 0) return 0
        if (!autoCandidates) return candidates[index]
        var blocked = 0
        val peers = BoardGeometry.PEERS[index]
        for (i in peers.indices) {
            val v = effectiveValueAt(peers[i])
            if (v in 1..9) blocked = blocked or BoardGeometry.digitBit(v)
        }
        val legal = BoardGeometry.ALL_DIGITS_MASK and blocked.inv()
        return legal and autoCandidateExcluded[index].inv()
    }

    fun toActiveGame(nowMs: Long): ActiveGame = ActiveGame(
        seed = seed,
        difficulty = difficulty,
        userEntries = userEntries,
        candidates = candidates,
        errorFlags = errorFlags,
        elapsedSeconds = elapsedSeconds,
        hintsUsed = hintsUsed,
        mistakesCount = mistakesCount,
        selectedIndex = selectedIndex,
        inputMode = inputMode,
        hintCellIndex = hintCellIndex,
        updatedAtEpochMs = nowMs,
        autoCandidateExcluded = autoCandidateExcluded,
    )

    fun persistenceContentKey(): ActiveGamePersistenceKey = ActiveGamePersistenceKey(
        seed = seed,
        userEntries = userEntries,
        candidates = candidates,
        errorFlags = errorFlags,
        hintsUsed = hintsUsed,
        mistakesCount = mistakesCount,
        inputMode = inputMode,
        hintCellIndex = hintCellIndex,
        autoCandidateExcluded = autoCandidateExcluded,
        manualPaused = manualPaused,
    )
}

/**
 * Subset of [GameUiState] representing durable board changes worth persisting
 * (intentionally excludes high-frequency fields like `selectedIndex` and `elapsedSeconds`).
 */
data class ActiveGamePersistenceKey(
    val seed: String,
    val userEntries: List<Int>,
    val candidates: List<Int>,
    val errorFlags: List<Boolean>,
    val hintsUsed: Int,
    val mistakesCount: Int,
    val inputMode: InputMode,
    val hintCellIndex: Int?,
    val autoCandidateExcluded: List<Int>,
    val manualPaused: Boolean,
)

/**
 * Pure precomputed board arrays so rendering never rescans peers 81x per tap/tick.
 */
object BoardDerivation {
    fun effectiveValues(givens: List<Int>, userEntries: List<Int>): IntArray =
        IntArray(BoardGeometry.CELL_COUNT) { idx ->
            val g = givens[idx]
            if (g != 0) g else userEntries[idx]
        }

    fun effectiveCandidates(
        givens: List<Int>,
        userEntries: List<Int>,
        candidates: List<Int>,
        autoCandidates: Boolean,
        autoCandidateExcluded: List<Int>,
        effectiveValues: IntArray = effectiveValues(givens, userEntries),
    ): IntArray = IntArray(BoardGeometry.CELL_COUNT) { idx ->
        if (givens[idx] != 0 || userEntries[idx] != 0) {
            0
        } else if (!autoCandidates) {
            candidates[idx]
        } else {
            var blocked = 0
            val peers = BoardGeometry.PEERS[idx]
            for (i in peers.indices) {
                val v = effectiveValues[peers[i]]
                if (v in 1..9) blocked = blocked or BoardGeometry.digitBit(v)
            }
            val legal = BoardGeometry.ALL_DIGITS_MASK and blocked.inv()
            legal and autoCandidateExcluded[idx].inv()
        }
    }

    fun filledCellsCount(effectiveValues: IntArray): Int {
        var count = 0
        for (i in effectiveValues.indices) {
            if (effectiveValues[i] != 0) count++
        }
        return count
    }

    fun digitCounts(effectiveValues: IntArray): IntArray {
        val counts = IntArray(10)
        for (i in effectiveValues.indices) {
            val v = effectiveValues[i]
            if (v in 1..9) counts[v]++
        }
        return counts
    }

    fun completedDigits(effectiveValues: IntArray): Set<Int> {
        val counts = digitCounts(effectiveValues)
        val result = mutableSetOf<Int>()
        for (digit in 1..9) {
            if (counts[digit] == BoardGeometry.SIZE) {
                result.add(digit)
            }
        }
        return result
    }
}
