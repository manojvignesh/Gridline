package com.gridline.app.domain

import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.PuzzleGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class BoardDerivationTest {
    @Test
    fun effectiveCandidatesMatchesGameUiStateDisplayedCandidatesManualAndAuto() {
        val puzzle = PuzzleGenerator.generatePuzzle("E-4M9K2P")
        val base = GameReducer.startNew(puzzle)
        val emptyIdx = (0 until BoardGeometry.CELL_COUNT).first { base.givens[it] == 0 }

        // Manual candidates mode
        val withManual = base.copy(
            candidates = base.candidates.toMutableList().apply {
                this[emptyIdx] = BoardGeometry.digitBit(2) or BoardGeometry.digitBit(5)
            },
        )
        val manualDerived = BoardDerivation.effectiveCandidates(
            givens = withManual.givens,
            userEntries = withManual.userEntries,
            candidates = withManual.candidates,
            autoCandidates = withManual.autoCandidates,
            autoCandidateExcluded = withManual.autoCandidateExcluded,
        )
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            assertEquals(withManual.displayedCandidates(i), manualDerived[i], "Manual mismatch at $i")
        }

        // Auto candidates mode with exclusions
        val withAuto = withManual.copy(
            autoCandidates = true,
            autoCandidateExcluded = withManual.autoCandidateExcluded.toMutableList().apply {
                this[emptyIdx] = BoardGeometry.ALL_DIGITS_MASK
            },
        )
        val autoDerived = BoardDerivation.effectiveCandidates(
            givens = withAuto.givens,
            userEntries = withAuto.userEntries,
            candidates = withAuto.candidates,
            autoCandidates = withAuto.autoCandidates,
            autoCandidateExcluded = withAuto.autoCandidateExcluded,
        )
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            assertEquals(withAuto.displayedCandidates(i), autoDerived[i], "Auto mismatch at $i")
        }
        assertEquals(0, autoDerived[emptyIdx])
    }

    @Test
    fun filledCountAndCompletedDigitsMatchGameUiState() {
        val puzzle = PuzzleGenerator.generatePuzzle("M-8Q3X7T")
        val state = GameReducer.startNew(puzzle).copy(
            userEntries = List(BoardGeometry.CELL_COUNT) { idx ->
                if (puzzle.givens[idx] == 0 && puzzle.solution[idx] == 1) 1 else 0
            },
        )
        val effectiveValues = BoardDerivation.effectiveValues(state.givens, state.userEntries)
        assertEquals(state.filledCellsCount, BoardDerivation.filledCellsCount(effectiveValues))
        assertEquals(state.completedDigits, BoardDerivation.completedDigits(effectiveValues))
        assertEquals(9, BoardDerivation.digitCounts(effectiveValues)[1])
        assertTrue(1 in BoardDerivation.completedDigits(effectiveValues))
    }

    @Test
    fun persistenceContentKeyIgnoresSelectionAndTimerTicks() {
        val puzzle = PuzzleGenerator.generatePuzzle("E-4M9K2P")
        val state = GameReducer.startNew(puzzle)
        val selectedAndTicked = state.copy(selectedIndex = 42, elapsedSeconds = 123)

        assertEquals(state.persistenceContentKey(), selectedAndTicked.persistenceContentKey())

        val withEntry = state.copy(
            userEntries = state.userEntries.toMutableList().apply {
                val emptyIdx = (0 until BoardGeometry.CELL_COUNT).first { state.givens[it] == 0 }
                this[emptyIdx] = 5
            },
        )
        assertNotEquals(state.persistenceContentKey(), withEntry.persistenceContentKey())
    }
}
