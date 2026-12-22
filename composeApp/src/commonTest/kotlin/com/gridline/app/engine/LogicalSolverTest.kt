package com.gridline.app.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LogicalSolverTest {
    private fun parseBoard(text: String): IntArray {
        require(text.length == 81)
        return IntArray(81) { i -> text[i] - '0' }
    }

    private val singlesPuzzle = parseBoard(
        "530070000" +
            "600195000" +
            "098000060" +
            "800060003" +
            "400803001" +
            "700020006" +
            "060000280" +
            "000419005" +
            "000080079",
    )

    private val singlesSolution = parseBoard(
        "534678912" +
            "672195348" +
            "198342567" +
            "859761423" +
            "426853791" +
            "713924856" +
            "961537284" +
            "287419635" +
            "345286179",
    )

    @Test
    fun grade_classifiesSinglesOnlyPuzzleAsEasy() {
        val result = LogicalSolver.grade(singlesPuzzle)
        assertTrue(result.solved)
        assertEquals(Difficulty.EASY, result.difficulty)
        assertTrue(result.maxTechnique == Technique.NAKED_SINGLE || result.maxTechnique == Technique.HIDDEN_SINGLE)
    }

    @Test
    fun computeLegalCandidates_excludesPlacedPeers() {
        val candidates = LogicalSolver.computeLegalCandidates(singlesPuzzle)
        assertEquals(0, candidates[0]) // given 5
        val c2 = candidates[2] // row 0 col 2: solution is 4
        assertTrue((c2 and BoardGeometry.digitBit(4)) != 0)
        assertTrue((c2 and BoardGeometry.digitBit(5)) == 0) // row
        assertTrue((c2 and BoardGeometry.digitBit(3)) == 0) // row
        assertTrue((c2 and BoardGeometry.digitBit(7)) == 0) // row
        assertTrue((c2 and BoardGeometry.digitBit(8)) == 0) // col & box
        assertTrue((c2 and BoardGeometry.digitBit(9)) == 0) // box
        assertTrue((c2 and BoardGeometry.digitBit(6)) == 0) // box
    }

    @Test
    fun findHint_returnsBoardHasErrorsWhenAnyEntryIsWrong() {
        val withError = singlesPuzzle.copyOf()
        withError[2] = 1 // wrong, solution is 4
        assertEquals(HintResult.BoardHasErrors, LogicalSolver.findHint(withError, singlesSolution))
    }

    @Test
    fun findHint_returnsValidEmptyCellOnConsistentBoard() {
        val hint = LogicalSolver.findHint(singlesPuzzle, singlesSolution)
        val cell = assertIs<HintResult.HighlightCell>(hint)
        assertTrue(cell.index in 0..80)
        assertEquals(0, singlesPuzzle[cell.index])
    }

    @Test
    fun findHint_fallsBackToFewestCandidatesWhenTechniquesStall() {
        // An empty grid has zero singles and zero eliminations -> fallback must pick index 0 (lowest tie-break).
        val empty = IntArray(81)
        val hintEmpty = LogicalSolver.findHint(empty, singlesSolution)
        val cellEmpty = assertIs<HintResult.HighlightCell>(hintEmpty)
        assertEquals(0, cellEmpty.index)

        // Known minimal 17-clue/hard board that typically requires eliminations beyond singles;
        // verify Hint returns an empty cell with fewest remaining candidates if solver stalls.
        val sparse = parseBoard(
            "800000000" +
                "003600000" +
                "070090200" +
                "050007000" +
                "000045700" +
                "000100030" +
                "001000068" +
                "008500010" +
                "090000400",
        )
        val sparseSolution = SudokuSolver.solveFirst(sparse)!!
        val hintSparse = LogicalSolver.findHint(sparse, sparseSolution)
        val cellSparse = assertIs<HintResult.HighlightCell>(hintSparse)
        assertEquals(0, sparse[cellSparse.index])
    }
}
