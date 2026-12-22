package com.gridline.app.engine

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SudokuSolverTest {
    private fun parseBoard(text: String): IntArray {
        require(text.length == 81)
        return IntArray(81) { i -> text[i] - '0' }
    }

    // Classic unique puzzle (solvable logically)
    private val knownPuzzle = parseBoard(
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

    private val knownSolution = parseBoard(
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
    fun isValidBoard_acceptsValidAndRejectsConflicts() {
        assertTrue(SudokuSolver.isValidBoard(knownPuzzle))
        assertTrue(SudokuSolver.isValidBoard(knownSolution))
        assertTrue(SudokuSolver.isValidBoard(IntArray(81)))

        val rowDup = knownPuzzle.copyOf()
        rowDup[2] = 5
        assertFalse(SudokuSolver.isValidBoard(rowDup))

        val colDup = knownPuzzle.copyOf()
        colDup[9 * 2] = 5
        assertFalse(SudokuSolver.isValidBoard(colDup))

        val boxDup = knownPuzzle.copyOf()
        boxDup[10] = 5
        assertFalse(SudokuSolver.isValidBoard(boxDup))

        val outOfRange = IntArray(81)
        outOfRange[0] = 10
        assertFalse(SudokuSolver.isValidBoard(outOfRange))
    }

    @Test
    fun solveFirst_solvesKnownPuzzle() {
        val solved = SudokuSolver.solveFirst(knownPuzzle)
        assertNotNull(solved)
        assertContentEquals(knownSolution, solved)
        assertTrue(SudokuSolver.isValidBoard(solved))
        assertTrue(solved.all { it in 1..9 })
    }

    @Test
    fun solveFirst_withPrngGeneratesDeterministicCompleteGrids() {
        val a = SudokuSolver.solveFirst(IntArray(81), SplitMix64(42UL))
        val b = SudokuSolver.solveFirst(IntArray(81), SplitMix64(42UL))
        val c = SudokuSolver.solveFirst(IntArray(81), SplitMix64(43UL))

        assertNotNull(a)
        assertNotNull(b)
        assertNotNull(c)
        assertContentEquals(a, b)
        assertNotEquals(a.toList(), c.toList())
        assertTrue(a.all { it in 1..9 })
        assertTrue(SudokuSolver.isValidBoard(a))
        assertTrue(SudokuSolver.isValidBoard(c))
    }

    @Test
    fun solveFirst_returnsNullForUnsolvableBoard() {
        val impossible = knownPuzzle.copyOf()
        // Row 0 already has 5 and 7; cell (0,2) has box {5,3,6,9,8}, row {5,7}, col {8} -> force invalid 5
        impossible[2] = 5
        assertNull(SudokuSolver.solveFirst(impossible))
    }

    @Test
    fun countSolutions_distinguishesUniqueMultipleAndZero() {
        assertEquals(1, SudokuSolver.countSolutions(knownPuzzle, 2))
        assertEquals(2, SudokuSolver.countSolutions(IntArray(81), 2))

        val ambiguous = knownPuzzle.copyOf()
        // Removing enough clues yields multiple solutions
        for (i in 0 until 27) {
            ambiguous[i] = 0
        }
        assertEquals(2, SudokuSolver.countSolutions(ambiguous, 2))

        val contradictory = knownPuzzle.copyOf()
        contradictory[2] = 5
        assertEquals(0, SudokuSolver.countSolutions(contradictory, 2))
    }
}
