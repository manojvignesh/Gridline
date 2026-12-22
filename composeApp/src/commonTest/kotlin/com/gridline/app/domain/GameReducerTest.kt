package com.gridline.app.domain

import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.Difficulty
import com.gridline.app.engine.GeneratedPuzzle
import com.gridline.app.engine.LogicalSolver
import com.gridline.app.engine.PuzzleGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameReducerTest {

    private val samplePuzzle: GeneratedPuzzle = PuzzleGenerator.generatePuzzle("E-4M9K2P")

    private fun firstEmptyIndex(puzzle: GeneratedPuzzle = samplePuzzle): Int =
        puzzle.givens.indexOfFirst { it == 0 }

    private fun firstGivenIndex(puzzle: GeneratedPuzzle = samplePuzzle): Int =
        puzzle.givens.indexOfFirst { it != 0 }

    private fun wrongDigitFor(index: Int, puzzle: GeneratedPuzzle = samplePuzzle): Int =
        if (puzzle.solution[index] == 9) 1 else puzzle.solution[index] + 1

    private fun emptyIndices(puzzle: GeneratedPuzzle = samplePuzzle): List<Int> =
        puzzle.givens.indices.filter { puzzle.givens[it] == 0 }

    private fun fillAllExcept(
        puzzle: GeneratedPuzzle,
        leaveEmpty: Set<Int>,
        overrideValues: Map<Int, Int> = emptyMap(),
    ): GameUiState {
        val entries = MutableList(81) { idx ->
            when {
                puzzle.givens[idx] != 0 -> 0
                idx in leaveEmpty -> 0
                idx in overrideValues -> overrideValues.getValue(idx)
                else -> puzzle.solution[idx]
            }
        }
        return GameReducer.startNew(puzzle).copy(userEntries = entries)
    }

    @Test
    fun normalMode_togglesSameDigitReplacesDifferentClearsCandidatesAndIgnoresGivens() {
        val emptyIdx = firstEmptyIndex()
        val givenIdx = firstGivenIndex()
        val settings = Settings(autoCheck = false)

        // Given cell is immutable.
        var state = GameReducer.selectCell(GameReducer.startNew(samplePuzzle), givenIdx)
        state = GameReducer.enterDigit(state, 5, settings, emptyList(), 100L) { "id-1" }
        assertEquals(0, state.userEntries[givenIdx])
        assertTrue(state.undoStack.isEmpty())

        // Add candidates first on empty cell, then enter Normal digit -> clears candidates.
        state = GameReducer.selectCell(state, emptyIdx)
        state = GameReducer.setInputMode(state, InputMode.CANDIDATE)
        state = GameReducer.enterDigit(state, 1, settings, emptyList(), 101L) { "id-1" }
        state = GameReducer.enterDigit(state, 2, settings, emptyList(), 102L) { "id-2" }
        assertEquals(BoardGeometry.digitBit(1) or BoardGeometry.digitBit(2), state.candidates[emptyIdx])

        state = GameReducer.setInputMode(state, InputMode.NORMAL)
        val firstDigit = samplePuzzle.solution[emptyIdx]
        state = GameReducer.enterDigit(state, firstDigit, settings, emptyList(), 103L) { "id-3" }
        assertEquals(firstDigit, state.userEntries[emptyIdx])
        assertEquals(0, state.candidates[emptyIdx])

        // Replace with a different digit.
        val otherDigit = wrongDigitFor(emptyIdx)
        state = GameReducer.enterDigit(state, otherDigit, settings, emptyList(), 104L) { "id-4" }
        assertEquals(otherDigit, state.userEntries[emptyIdx])

        // Tapping same digit toggles it off to 0.
        state = GameReducer.enterDigit(state, otherDigit, settings, emptyList(), 105L) { "id-5" }
        assertEquals(0, state.userEntries[emptyIdx])
    }

    @Test
    fun candidateMode_togglesBitsOnEmptyEditableAndIgnoresGivenOrNormalCells() {
        val emptyIdx = firstEmptyIndex()
        val givenIdx = firstGivenIndex()
        val settings = Settings(autoCheck = false)

        var state = GameReducer.startNew(samplePuzzle)
        state = GameReducer.setInputMode(state, InputMode.CANDIDATE)

        // Toggle on/off on empty editable cell.
        state = GameReducer.selectCell(state, emptyIdx)
        state = GameReducer.enterDigit(state, 3, settings, emptyList(), 100L) { "id-1" }
        assertEquals(BoardGeometry.digitBit(3), state.candidates[emptyIdx])
        state = GameReducer.enterDigit(state, 7, settings, emptyList(), 101L) { "id-2" }
        assertEquals(BoardGeometry.digitBit(3) or BoardGeometry.digitBit(7), state.candidates[emptyIdx])
        state = GameReducer.enterDigit(state, 3, settings, emptyList(), 102L) { "id-3" }
        assertEquals(BoardGeometry.digitBit(7), state.candidates[emptyIdx])

        // Ignored on Given cell.
        state = GameReducer.selectCell(state, givenIdx)
        val beforeGiven = state
        state = GameReducer.enterDigit(state, 4, settings, emptyList(), 103L) { "id-4" }
        assertEquals(beforeGiven, state)

        // Ignored on Normal-filled cell.
        state = GameReducer.selectCell(state, emptyIdx)
        state = GameReducer.setInputMode(state, InputMode.NORMAL)
        state = GameReducer.enterDigit(state, 5, settings, emptyList(), 104L) { "id-5" }
        state = GameReducer.setInputMode(state, InputMode.CANDIDATE)
        val afterNormal = state
        state = GameReducer.enterDigit(state, 6, settings, emptyList(), 105L) { "id-6" }
        assertEquals(afterNormal, state)
    }

    @Test
    fun erase_clearsNormalOrCandidatesAndIgnoresGivens() {
        val emptyIdx = firstEmptyIndex()
        val givenIdx = firstGivenIndex()
        val settings = Settings(autoCheck = true)

        var state = GameReducer.startNew(samplePuzzle)
        state = GameReducer.selectCell(state, emptyIdx)
        state = GameReducer.enterDigit(state, wrongDigitFor(emptyIdx), settings, emptyList(), 100L) { "id-1" }
        assertTrue(state.errorFlags[emptyIdx])

        state = GameReducer.erase(state)
        assertEquals(0, state.userEntries[emptyIdx])
        assertFalse(state.errorFlags[emptyIdx])

        // Erase clears candidates too.
        state = GameReducer.setInputMode(state, InputMode.CANDIDATE)
        state = GameReducer.enterDigit(state, 2, settings, emptyList(), 101L) { "id-2" }
        assertTrue(state.candidates[emptyIdx] != 0)
        state = GameReducer.erase(state)
        assertEquals(0, state.candidates[emptyIdx])

        // Erase on Given is a no-op.
        state = GameReducer.selectCell(state, givenIdx)
        val before = state
        state = GameReducer.erase(state)
        assertEquals(before, state)
    }

    @Test
    fun manualMode_neverRemovesPeerCandidatesOnNormalEntry() {
        val emptyIdx = firstEmptyIndex()
        val correct = samplePuzzle.solution[emptyIdx]
        val wrong = wrongDigitFor(emptyIdx)
        val peers = BoardGeometry.PEERS[emptyIdx].filter { samplePuzzle.givens[it] == 0 }
        assertTrue(peers.isNotEmpty())

        fun seededWithCandidates(digit: Int): GameUiState {
            val cands = MutableList(81) { 0 }
            val bit = BoardGeometry.digitBit(digit)
            peers.forEach { cands[it] = bit }
            return GameReducer.startNew(samplePuzzle).copy(
                candidates = cands,
                selectedIndex = emptyIdx,
                autoCandidates = false,
            )
        }

        // Auto-check ON + correct entry -> manual peer candidates remain intact.
        val onCorrect = GameReducer.enterDigit(
            seededWithCandidates(correct),
            correct,
            Settings(autoCheck = true),
            emptyList(),
            100L,
        ) { "id-1" }
        peers.forEach { assertEquals(BoardGeometry.digitBit(correct), onCorrect.candidates[it]) }
        peers.forEach { assertEquals(BoardGeometry.digitBit(correct), onCorrect.displayedCandidates(it)) }
        assertFalse(onCorrect.errorFlags[emptyIdx])
        assertEquals(0, onCorrect.mistakesCount)

        // Auto-check ON + wrong entry -> flags error, manual peer candidates remain intact.
        val onWrong = GameReducer.enterDigit(
            seededWithCandidates(wrong),
            wrong,
            Settings(autoCheck = true),
            emptyList(),
            100L,
        ) { "id-2" }
        peers.forEach { assertEquals(BoardGeometry.digitBit(wrong), onWrong.candidates[it]) }
        assertTrue(onWrong.errorFlags[emptyIdx])
        assertEquals(1, onWrong.mistakesCount)

        // Auto-check OFF + correct entry -> manual peer candidates remain intact.
        val offCorrect = GameReducer.enterDigit(
            seededWithCandidates(correct),
            correct,
            Settings(autoCheck = false),
            emptyList(),
            100L,
        ) { "id-3" }
        peers.forEach { assertEquals(BoardGeometry.digitBit(correct), offCorrect.candidates[it]) }

        // Auto-check OFF + wrong entry -> manual peer candidates remain intact.
        val offWrong = GameReducer.enterDigit(
            seededWithCandidates(wrong),
            wrong,
            Settings(autoCheck = false),
            emptyList(),
            100L,
        ) { "id-4" }
        peers.forEach { assertEquals(BoardGeometry.digitBit(wrong), offWrong.candidates[it]) }
        assertFalse(offWrong.errorFlags[emptyIdx])
        assertEquals(0, offWrong.mistakesCount)
    }

    @Test
    fun autoCandidates_computesLegalCandidatesAndUpdatesLiveWithoutLeakingCorrectness() {
        val start = GameReducer.startNew(samplePuzzle)
        val autoOn = GameReducer.applySettingsChange(start, Settings(autoCandidates = false), Settings(autoCandidates = true))
        assertTrue(autoOn.autoCandidates)

        val initialLegal = LogicalSolver.computeLegalCandidates(samplePuzzle.givens)
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            assertEquals(initialLegal[i], autoOn.displayedCandidates(i), "Mismatch at cell $i")
        }

        // Find an empty cell and a wrong digit that is currently a legal candidate in that cell.
        val target = emptyIndices().first { idx ->
            val wrongCandidates = (1..9).filter { d ->
                d != samplePuzzle.solution[idx] && (initialLegal[idx] and BoardGeometry.digitBit(d)) != 0
            }
            wrongCandidates.isNotEmpty()
        }
        val wrong = (1..9).first { d ->
            d != samplePuzzle.solution[target] && (initialLegal[target] and BoardGeometry.digitBit(d)) != 0
        }
        val wrongBit = BoardGeometry.digitBit(wrong)
        val affectedPeers = BoardGeometry.PEERS[target].filter { peer ->
            samplePuzzle.givens[peer] == 0 && (initialLegal[peer] and wrongBit) != 0
        }
        assertTrue(affectedPeers.isNotEmpty())

        // Placing a wrong Normal digit with Auto-check OFF still removes it from peers (never leaks correctness).
        val afterWrong = GameReducer.enterDigit(
            GameReducer.selectCell(autoOn, target),
            wrong,
            Settings(autoCheck = false),
            emptyList(),
            100L,
        ) { "id-1" }
        assertFalse(afterWrong.errorFlags[target])
        assertEquals(0, afterWrong.displayedCandidates(target))
        affectedPeers.forEach { peer ->
            assertEquals(0, afterWrong.displayedCandidates(peer) and wrongBit)
        }

        // Erasing restores the peer auto-candidates automatically.
        val afterErase = GameReducer.erase(afterWrong)
        affectedPeers.forEach { peer ->
            assertEquals(initialLegal[peer], afterErase.displayedCandidates(peer))
        }
        assertEquals(initialLegal[target], afterErase.displayedCandidates(target))

        // Undoing the erase removes them again; undoing the entry restores them again.
        val afterUndoErase = GameReducer.undo(afterErase)
        affectedPeers.forEach { peer ->
            assertEquals(0, afterUndoErase.displayedCandidates(peer) and wrongBit)
        }
        val afterUndoEntry = GameReducer.undo(afterUndoErase)
        affectedPeers.forEach { peer ->
            assertEquals(initialLegal[peer], afterUndoEntry.displayedCandidates(peer))
        }
    }

    @Test
    fun togglingAutoCandidatesOnAndOff_preservesManualCandidates() {
        val empties = emptyIndices()
        val cellA = empties[0]
        val cellB = empties[1]
        val settings = Settings(autoCheck = false)

        var state = GameReducer.startNew(samplePuzzle)
        state = GameReducer.setInputMode(state, InputMode.CANDIDATE)
        state = GameReducer.selectCell(state, cellA)
        state = GameReducer.enterDigit(state, 1, settings, emptyList(), 100L) { "id-1" }
        state = GameReducer.enterDigit(state, 5, settings, emptyList(), 101L) { "id-2" }
        state = GameReducer.selectCell(state, cellB)
        state = GameReducer.enterDigit(state, 9, settings, emptyList(), 102L) { "id-3" }

        val originalManual = state.candidates
        val expectedAutoA = LogicalSolver.computeLegalCandidates(samplePuzzle.givens)[cellA]

        // Toggle auto candidates ON via Settings -> displays auto candidates without modifying manual notes.
        val autoOn = GameReducer.applySettingsChange(state, Settings(autoCandidates = false), Settings(autoCandidates = true))
        assertEquals(originalManual, autoOn.candidates)
        assertEquals(expectedAutoA, autoOn.displayedCandidates(cellA))

        // Enter a Normal digit in another cell while auto candidates is ON.
        val cellC = empties.first { it != cellA && it != cellB }
        val afterMove = GameReducer.enterDigit(
            autoOn.copy(selectedIndex = cellC, inputMode = InputMode.NORMAL),
            samplePuzzle.solution[cellC],
            settings.copy(autoCandidates = true),
            emptyList(),
            103L,
        ) { "id-4" }
        assertEquals(originalManual, afterMove.candidates)

        // Toggle back OFF via Settings -> exact original manual notes restored.
        val autoOff = GameReducer.applySettingsChange(afterMove, Settings(autoCandidates = true), Settings(autoCandidates = false))
        assertEquals(originalManual, autoOff.candidates)
        assertEquals(originalManual[cellA], autoOff.displayedCandidates(cellA))
        assertEquals(originalManual[cellB], autoOff.displayedCandidates(cellB))
    }

    @Test
    fun autoCandidates_candidateModeExcludesAndRestoresWithUndoRedoAndErase() {
        val initialLegal = LogicalSolver.computeLegalCandidates(samplePuzzle.givens)
        val target = emptyIndices().first { initialLegal[it].countOneBits() >= 2 }
        val legalDigits = (1..9).filter { (initialLegal[target] and BoardGeometry.digitBit(it)) != 0 }
        val digitA = legalDigits[0]
        val digitB = legalDigits[1]
        val bitA = BoardGeometry.digitBit(digitA)
        val bitB = BoardGeometry.digitBit(digitB)
        val manualMask = BoardGeometry.digitBit(if (digitA == 1) 2 else 1)

        val settings = Settings(autoCheck = false)
        var state = GameReducer.startNew(samplePuzzle).copy(
            candidates = MutableList(81) { if (it == target) manualMask else 0 },
            autoCandidates = true,
            inputMode = InputMode.CANDIDATE,
            selectedIndex = target,
        )

        // Erase on empty cell with no exclusions is a no-op and does not wipe manual notes.
        val eraseNoOp = GameReducer.erase(state)
        assertEquals(state, eraseNoOp)
        assertEquals(manualMask, eraseNoOp.candidates[target])

        // Exclude digitA via Candidate mode tap.
        state = GameReducer.enterDigit(state, digitA, settings, emptyList(), 100L) { "id-1" }
        assertEquals(bitA, state.autoCandidateExcluded[target])
        assertEquals(initialLegal[target] and bitA.inv(), state.displayedCandidates(target))
        assertEquals(manualMask, state.candidates[target])

        // Undo restores digitA; Redo excludes it again.
        val undone = GameReducer.undo(state)
        assertEquals(0, undone.autoCandidateExcluded[target])
        assertEquals(initialLegal[target], undone.displayedCandidates(target))
        val redone = GameReducer.redo(undone)
        assertEquals(bitA, redone.autoCandidateExcluded[target])
        assertEquals(initialLegal[target] and bitA.inv(), redone.displayedCandidates(target))

        // Tapping digitA again restores it.
        val restoredByToggle = GameReducer.enterDigit(redone, digitA, settings, emptyList(), 101L) { "id-2" }
        assertEquals(0, restoredByToggle.autoCandidateExcluded[target])
        assertEquals(initialLegal[target], restoredByToggle.displayedCandidates(target))

        // Exclude digitA and digitB, then Erase resets autoCandidateExcluded without wiping manual notes.
        var excludedBoth = GameReducer.enterDigit(redone, digitB, settings, emptyList(), 102L) { "id-3" }
        assertEquals(bitA or bitB, excludedBoth.autoCandidateExcluded[target])
        excludedBoth = GameReducer.erase(excludedBoth)
        assertEquals(0, excludedBoth.autoCandidateExcluded[target])
        assertEquals(initialLegal[target], excludedBoth.displayedCandidates(target))
        assertEquals(manualMask, excludedBoth.candidates[target])

        // Undo of erase restores both exclusions.
        val undoErase = GameReducer.undo(excludedBoth)
        assertEquals(bitA or bitB, undoErase.autoCandidateExcluded[target])
    }

    @Test
    fun togglingAutoCheckOnMidGame_flagsExistingWrongDigitsOnce_andOffRetainsFlags() {
        val empties = emptyIndices()
        val wrong1 = empties[0]
        val wrong2 = empties[1]
        val correct1 = empties[2]
        val off = Settings(autoCheck = false)
        val on = Settings(autoCheck = true)

        var state = GameReducer.startNew(samplePuzzle)
        state = GameReducer.selectCell(state, wrong1)
        state = GameReducer.enterDigit(state, wrongDigitFor(wrong1), off, emptyList(), 100L) { "id-1" }
        state = GameReducer.selectCell(state, wrong2)
        state = GameReducer.enterDigit(state, wrongDigitFor(wrong2), off, emptyList(), 101L) { "id-2" }
        state = GameReducer.selectCell(state, correct1)
        state = GameReducer.enterDigit(state, samplePuzzle.solution[correct1], off, emptyList(), 102L) { "id-3" }
        assertEquals(0, state.mistakesCount)
        assertFalse(state.errorFlags[wrong1])
        assertFalse(state.errorFlags[wrong2])

        // Toggle Auto-check ON -> immediately flags both wrong Normal digits.
        state = GameReducer.applySettingsChange(state, old = off, new = on)
        assertTrue(state.errorFlags[wrong1])
        assertTrue(state.errorFlags[wrong2])
        assertFalse(state.errorFlags[correct1])
        assertEquals(2, state.mistakesCount)

        // Toggle Auto-check OFF -> keeps already-flagged errors.
        state = GameReducer.applySettingsChange(state, old = on, new = off)
        assertTrue(state.errorFlags[wrong1])
        assertTrue(state.errorFlags[wrong2])
        assertEquals(2, state.mistakesCount)

        // Toggling Auto-check ON again does NOT double-count already-flagged errors.
        state = GameReducer.applySettingsChange(state, old = off, new = on)
        assertEquals(2, state.mistakesCount)
    }

    @Test
    fun undoRedo_restoresValueCandidateAutoExcludedAndErrorFlag() {
        val target = firstEmptyIndex()
        val correct = samplePuzzle.solution[target]
        val wrong = wrongDigitFor(target)
        val bit = BoardGeometry.digitBit(correct)
        val extraBit = BoardGeometry.digitBit(if (correct == 1) 2 else 1)

        val peer = BoardGeometry.PEERS[target].first { samplePuzzle.givens[it] == 0 }
        val initialCandidates = MutableList(81) { if (it == peer) bit or extraBit else 0 }
        val initialExcluded = MutableList(81) { if (it == target) extraBit else 0 }
        val initialEntries = MutableList(81) { if (it == target) wrong else 0 }
        val initialErrors = MutableList(81) { it == target }

        val before = GameReducer.startNew(samplePuzzle).copy(
            userEntries = initialEntries,
            candidates = initialCandidates,
            autoCandidateExcluded = initialExcluded,
            errorFlags = initialErrors,
            selectedIndex = target,
            mistakesCount = 1,
        )

        val settings = Settings(autoCheck = true)
        val afterMove = GameReducer.enterDigit(before, correct, settings, emptyList(), 200L) { "id-1" }

        assertEquals(correct, afterMove.userEntries[target])
        assertFalse(afterMove.errorFlags[target])
        assertEquals(0, afterMove.autoCandidateExcluded[target])
        // Peer manual candidates are untouched.
        assertEquals(bit or extraBit, afterMove.candidates[peer])

        // Undo restores previous wrong value, error flag, and autoExcluded bit.
        val undone = GameReducer.undo(afterMove)
        assertEquals(wrong, undone.userEntries[target])
        assertTrue(undone.errorFlags[target])
        assertEquals(extraBit, undone.autoCandidateExcluded[target])
        assertEquals(bit or extraBit, undone.candidates[peer])
        assertEquals(1, undone.redoStack.size)

        // Redo re-applies identically.
        val redone = GameReducer.redo(undone)
        assertEquals(correct, redone.userEntries[target])
        assertFalse(redone.errorFlags[target])
        assertEquals(0, redone.autoCandidateExcluded[target])
        assertTrue(redone.redoStack.isEmpty())

        // New mutation clears redoStack.
        val undoneAgain = GameReducer.undo(redone)
        assertEquals(1, undoneAgain.redoStack.size)
        val mutated = GameReducer.erase(undoneAgain)
        assertTrue(mutated.redoStack.isEmpty())
    }

    @Test
    fun manualCheck_checksOnlyScope_doesNotDoubleCount_andEmitsCleanToasts() {
        val empties = emptyIndices()
        val cellA = empties[0]
        val rA = BoardGeometry.rowOf(cellA)
        val cA = BoardGeometry.colOf(cellA)
        val bA = BoardGeometry.boxOf(cellA)

        val sameRow = empties.first { it != cellA && BoardGeometry.rowOf(it) == rA }
        val sameCol = empties.first { it != cellA && it != sameRow && BoardGeometry.colOf(it) == cA }
        val outside = empties.first {
            BoardGeometry.rowOf(it) != rA && BoardGeometry.colOf(it) != cA && BoardGeometry.boxOf(it) != bA
        }

        val entries = MutableList(81) { 0 }
        entries[cellA] = wrongDigitFor(cellA)
        entries[sameRow] = samplePuzzle.solution[sameRow]
        entries[sameCol] = samplePuzzle.solution[sameCol]
        entries[outside] = wrongDigitFor(outside)

        var state = GameReducer.startNew(samplePuzzle).copy(
            userEntries = entries,
            selectedIndex = cellA,
        )

        // Check Row flags cellA only (not outside).
        state = GameReducer.manualCheck(state, CheckScope.ROW)
        assertTrue(state.errorFlags[cellA])
        assertFalse(state.errorFlags[outside])
        assertEquals(1, state.mistakesCount)
        assertNull(state.toastMessage)

        // Repeated Manual Check does NOT double-count already-flagged error.
        state = GameReducer.manualCheck(state, CheckScope.CELL)
        assertEquals(1, state.mistakesCount)
        state = GameReducer.manualCheck(state, CheckScope.BOX)
        assertEquals(1, state.mistakesCount)
        state = GameReducer.manualCheck(state, CheckScope.COLUMN)
        assertEquals(1, state.mistakesCount)

        // Clean toasts for all 4 scopes.
        val cleanState = GameReducer.startNew(samplePuzzle).copy(
            userEntries = MutableList(81) { if (it == sameRow) samplePuzzle.solution[sameRow] else 0 },
            selectedIndex = sameRow,
        )
        assertEquals("No mistakes in this cell.", GameReducer.manualCheck(cleanState, CheckScope.CELL).toastMessage)
        assertEquals("No mistakes in this row.", GameReducer.manualCheck(cleanState, CheckScope.ROW).toastMessage)
        assertEquals("No mistakes in this column.", GameReducer.manualCheck(cleanState, CheckScope.COLUMN).toastMessage)
        assertEquals("No mistakes in this box.", GameReducer.manualCheck(cleanState, CheckScope.BOX).toastMessage)
    }

    @Test
    fun hint_warnsOnErrors_doesNotAutoSelect_andClearsOnlyOnValidTriggers() {
        val emptyIdx = firstEmptyIndex()
        val otherEmpty = emptyIndices()[1]
        val off = Settings(autoCheck = false)

        // When an error exists: warning banner, no hint cell, hintsUsed unchanged.
        var errState = GameReducer.selectCell(GameReducer.startNew(samplePuzzle), emptyIdx)
        errState = GameReducer.enterDigit(errState, wrongDigitFor(emptyIdx), off, emptyList(), 100L) { "id-1" }
        val warned = GameReducer.requestHint(errState)
        assertEquals(GameBanner.HintBoardHasErrors, warned.banner)
        assertEquals(
            "Fix an incorrect entry first, or use Check to find it.",
            warned.banner?.message,
        )
        assertNull(warned.hintCellIndex)
        assertEquals(0, warned.hintsUsed)

        // Valid board: find which cell hint will pick, pre-select it to verify hint clears selection.
        val cleanStart = GameReducer.startNew(samplePuzzle)
        val hinted = GameReducer.requestHint(cleanStart)
        val hintIdx = assertNotNull(hinted.hintCellIndex)
        assertEquals(1, hinted.hintsUsed)

        val preselected = GameReducer.requestHint(cleanStart.copy(selectedIndex = hintIdx))
        assertEquals(hintIdx, preselected.hintCellIndex)
        assertNull(preselected.selectedIndex)
        assertEquals(1, preselected.hintsUsed)

        // Tapping another cell leaves hint visible.
        val tappedOther = GameReducer.selectCell(preselected, if (hintIdx == otherEmpty) emptyIdx else otherEmpty)
        assertEquals(hintIdx, tappedOther.hintCellIndex)

        // Toggling a candidate leaves hint visible.
        val toggledCand = GameReducer.enterDigit(
            tappedOther.copy(inputMode = InputMode.CANDIDATE),
            1,
            off,
            emptyList(),
            105L,
        ) { "id-c" }
        assertEquals(hintIdx, toggledCand.hintCellIndex)

        // Entering a Normal digit in the hinted cell clears hint.
        val filledHint = GameReducer.enterDigit(
            preselected.copy(selectedIndex = hintIdx, inputMode = InputMode.NORMAL),
            samplePuzzle.solution[hintIdx],
            off,
            emptyList(),
            110L,
        ) { "id-f" }
        assertNull(filledHint.hintCellIndex)

        // Undo clears hint.
        val hintAfterMove = GameReducer.requestHint(
            GameReducer.enterDigit(
                GameReducer.selectCell(cleanStart, emptyIdx),
                samplePuzzle.solution[emptyIdx],
                off,
                emptyList(),
                120L,
            ) { "id-u" },
        )
        assertNotNull(hintAfterMove.hintCellIndex)
        assertNull(GameReducer.undo(hintAfterMove).hintCellIndex)

        // Redo clears hint.
        val undone = GameReducer.undo(hintAfterMove)
        val hintBeforeRedo = GameReducer.requestHint(undone)
        assertNotNull(hintBeforeRedo.hintCellIndex)
        assertNull(GameReducer.redo(hintBeforeRedo).hintCellIndex)

        // Erase clears hint.
        val withEntry = GameReducer.enterDigit(
            GameReducer.selectCell(cleanStart, emptyIdx),
            samplePuzzle.solution[emptyIdx],
            off,
            emptyList(),
            130L,
        ) { "id-e" }
        val hintBeforeErase = GameReducer.requestHint(withEntry)
        assertNotNull(hintBeforeErase.hintCellIndex)
        assertNull(GameReducer.erase(hintBeforeErase.copy(selectedIndex = emptyIdx)).hintCellIndex)
    }

    @Test
    fun fullBoardWithErrors_showsBannerAndClearsOnEditOrErase() {
        val last = firstEmptyIndex()
        val off = Settings(autoCheck = false)

        val almostFull = fillAllExcept(samplePuzzle, leaveEmpty = setOf(last))
        val fullWithError = GameReducer.enterDigit(
            almostFull.copy(selectedIndex = last),
            wrongDigitFor(last),
            off,
            emptyList(),
            100L,
        ) { "id-1" }

        assertEquals(81, fullWithError.filledCellsCount)
        assertNull(fullWithError.completion)
        assertEquals(GameBanner.FullBoardWithErrors, fullWithError.banner)
        assertEquals(
            "Every cell is filled, but something isn't right. Use Check to find it.",
            fullWithError.banner?.message,
        )

        // Erasing clears banner.
        val erased = GameReducer.erase(fullWithError)
        assertNull(erased.banner)

        // Editing (toggling off) also clears banner.
        val edited = GameReducer.enterDigit(fullWithError, wrongDigitFor(last), off, emptyList(), 101L) { "id-2" }
        assertNull(edited.banner)
    }

    @Test
    fun completion_stopsTimerAndComputesReplayAndPersonalBest() {
        val last = firstEmptyIndex()
        val off = Settings(autoCheck = false)
        val almostFull = fillAllExcept(samplePuzzle, leaveEmpty = setOf(last)).copy(
            selectedIndex = last,
            elapsedSeconds = 240,
            hintsUsed = 1,
        )

        // First completion for this difficulty -> non-replay + personal best.
        val firstWin = GameReducer.enterDigit(
            almostFull,
            samplePuzzle.solution[last],
            off,
            history = emptyList(),
            nowMs = 1_000L,
        ) { "win-1" }

        val firstSummary = assertNotNull(firstWin.completion)
        assertFalse(firstSummary.record.isReplay)
        assertTrue(firstSummary.isPersonalBest)
        assertEquals(240, firstSummary.record.elapsedSeconds)
        assertEquals(1, firstSummary.record.hintsUsed)
        assertFalse(firstWin.isTimerRunning)
        assertEquals(240, GameReducer.tickSecond(firstWin).elapsedSeconds)

        // Replaying the same seed faster -> isReplay = true, isPersonalBest = false.
        val replayWin = GameReducer.enterDigit(
            almostFull.copy(elapsedSeconds = 120),
            samplePuzzle.solution[last],
            off,
            history = listOf(firstSummary.record),
            nowMs = 2_000L,
        ) { "win-2" }

        val replaySummary = assertNotNull(replayWin.completion)
        assertTrue(replaySummary.record.isReplay)
        assertFalse(replaySummary.isPersonalBest)

        // Completing a different seed slower than 240 -> non-replay, NOT personal best.
        val otherPuzzle = PuzzleGenerator.generatePuzzle("E-2A3B4C")
        val otherLast = firstEmptyIndex(otherPuzzle)
        val otherAlmostFull = fillAllExcept(otherPuzzle, leaveEmpty = setOf(otherLast)).copy(
            selectedIndex = otherLast,
            elapsedSeconds = 300,
        )
        val slowerWin = GameReducer.enterDigit(
            otherAlmostFull,
            otherPuzzle.solution[otherLast],
            off,
            history = listOf(firstSummary.record, replaySummary.record),
            nowMs = 3_000L,
        ) { "win-3" }
        val slowerSummary = assertNotNull(slowerWin.completion)
        assertFalse(slowerSummary.record.isReplay)
        assertFalse(slowerSummary.isPersonalBest)
    }

    @Test
    fun pauseFlags_controlTimerAndOpaqueOverlayCorrectly() {
        var state = GameReducer.startNew(samplePuzzle)
        assertTrue(state.isTimerRunning)
        assertFalse(state.showOpaquePauseOverlay)

        // Modal pause stops timer without opaque overlay.
        state = GameReducer.setModalPaused(state, true)
        assertFalse(state.isTimerRunning)
        assertFalse(state.showOpaquePauseOverlay)
        assertEquals(0, GameReducer.tickSecond(state).elapsedSeconds)
        state = GameReducer.setModalPaused(state, false)
        assertTrue(state.isTimerRunning)

        // Settings pause stops timer without opaque overlay.
        state = GameReducer.setSettingsPaused(state, true)
        assertFalse(state.isTimerRunning)
        assertFalse(state.showOpaquePauseOverlay)
        state = GameReducer.setSettingsPaused(state, false)
        assertTrue(state.isTimerRunning)

        // Opening Settings while manually paused keeps manual pause on return.
        state = GameReducer.setManualPaused(state, true)
        assertTrue(state.showOpaquePauseOverlay)
        state = GameReducer.setSettingsPaused(state, true)
        state = GameReducer.setSettingsPaused(state, false)
        assertTrue(state.manualPaused)
        assertTrue(state.showOpaquePauseOverlay)
        assertFalse(state.isTimerRunning)

        // Background pause stops timer and shows opaque overlay.
        state = GameReducer.setManualPaused(state, false)
        assertTrue(state.isTimerRunning)
        state = GameReducer.onBackground(state)
        assertTrue(state.backgroundPaused)
        assertTrue(state.showOpaquePauseOverlay)
        assertFalse(state.isTimerRunning)
        assertEquals(0, GameReducer.tickSecond(state).elapsedSeconds)

        // Explicit resume clears background pause as well.
        state = GameReducer.setManualPaused(state, false)
        assertFalse(state.backgroundPaused)
        assertFalse(state.showOpaquePauseOverlay)
        assertTrue(state.isTimerRunning)
        assertEquals(1, GameReducer.tickSecond(state).elapsedSeconds)
    }

    @Test
    fun computedProperties_completedDigitsCanCheckSelectedCellAndToActiveGame() {
        val full = fillAllExcept(samplePuzzle, leaveEmpty = emptySet())
        assertEquals(81, full.filledCellsCount)
        assertEquals((1..9).toSet(), full.completedDigits)

        val emptyIdx = firstEmptyIndex()
        val givenIdx = firstGivenIndex()
        val state = GameReducer.startNew(samplePuzzle)
        assertFalse(state.canCheckSelectedCell)
        assertFalse(GameReducer.selectCell(state, givenIdx).canCheckSelectedCell)
        assertFalse(GameReducer.selectCell(state, emptyIdx).canCheckSelectedCell)
        val withDigit = GameReducer.enterDigit(
            GameReducer.selectCell(state, emptyIdx),
            samplePuzzle.solution[emptyIdx],
            Settings(autoCheck = false),
            emptyList(),
            500L,
        ) { "id-1" }
        assertTrue(withDigit.canCheckSelectedCell)

        val active = withDigit.toActiveGame(nowMs = 999L)
        assertEquals(samplePuzzle.seed, active.seed)
        assertEquals(Difficulty.EASY, active.difficulty)
        assertEquals(samplePuzzle.solution[emptyIdx], active.userEntries[emptyIdx])
        assertEquals(999L, active.updatedAtEpochMs)

        val restored = GameReducer.restore(samplePuzzle, active, startBackgroundPaused = true)
        assertTrue(restored.backgroundPaused)
        assertTrue(restored.showOpaquePauseOverlay)
        assertFalse(restored.isTimerRunning)
        assertEquals(active.userEntries, restored.userEntries)
    }

    @Test
    fun autoCandidates_exclusionsPersistedThroughToActiveGameAndSettingAppliedOnRestore() {
        val emptyIdx = firstEmptyIndex()
        val excludedBit = BoardGeometry.digitBit(3)
        val state = GameReducer.startNew(samplePuzzle, autoCandidates = true).copy(
            autoCandidateExcluded = List(81) { if (it == emptyIdx) excludedBit else 0 },
        )

        val active = state.toActiveGame(nowMs = 1234L)
        assertEquals(excludedBit, active.autoCandidateExcluded[emptyIdx])

        // Restore with Settings.autoCandidates = true preserves autoCandidates and exclusions.
        val restoredOn = GameReducer.restore(samplePuzzle, active, autoCandidates = true)
        assertTrue(restoredOn.autoCandidates)
        assertEquals(excludedBit, restoredOn.autoCandidateExcluded[emptyIdx])

        // Restore with Settings.autoCandidates = false respects Settings while keeping exclusions intact.
        val restoredOff = GameReducer.restore(samplePuzzle, active, autoCandidates = false)
        assertFalse(restoredOff.autoCandidates)
        assertEquals(excludedBit, restoredOff.autoCandidateExcluded[emptyIdx])

        // Legacy snapshot with empty autoCandidateExcluded restores cleanly to zeros.
        val legacyActive = active.copy(autoCandidateExcluded = emptyList())
        val restoredLegacy = GameReducer.restore(samplePuzzle, legacyActive, autoCandidates = false)
        assertFalse(restoredLegacy.autoCandidates)
        assertEquals(List(81) { 0 }, restoredLegacy.autoCandidateExcluded)
    }
}
