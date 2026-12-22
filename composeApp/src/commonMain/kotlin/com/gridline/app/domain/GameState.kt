package com.gridline.app.domain

import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.Difficulty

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

data class UndoDelta(
    val cellIndex: Int,
    val prevValue: Int,
    val nextValue: Int,
    val prevCandidates: Int,
    val nextCandidates: Int,
    val prevError: Boolean,
    val nextError: Boolean,
    val removedPeerCandidates: List<Pair<Int, Int>>,
)

data class CompletionSummary(
    val record: CompletedPuzzle,
    val isPersonalBest: Boolean,
)

data class GameUiState(
    val seed: String,
    val difficulty: Difficulty,
    val givens: List<Int>,
    val solution: List<Int>,
    val userEntries: List<Int>,
    val candidates: List<Int>,
    val errorFlags: List<Boolean>,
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
    )
}
