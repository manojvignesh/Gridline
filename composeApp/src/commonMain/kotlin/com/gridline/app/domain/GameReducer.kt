package com.gridline.app.domain

import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.GeneratedPuzzle
import com.gridline.app.engine.HintResult
import com.gridline.app.engine.LogicalSolver

object GameReducer {
    private const val CLEAN_CELL_TOAST = "No mistakes in this cell."
    private const val CLEAN_ROW_TOAST = "No mistakes in this row."
    private const val CLEAN_COLUMN_TOAST = "No mistakes in this column."
    private const val CLEAN_BOX_TOAST = "No mistakes in this box."

    fun startNew(
        puzzle: GeneratedPuzzle,
        autoCandidates: Boolean = false,
    ): GameUiState = GameUiState(
        seed = puzzle.seed,
        difficulty = puzzle.difficulty,
        givens = puzzle.givens.toList(),
        solution = puzzle.solution.toList(),
        userEntries = List(BoardGeometry.CELL_COUNT) { 0 },
        candidates = List(BoardGeometry.CELL_COUNT) { 0 },
        errorFlags = List(BoardGeometry.CELL_COUNT) { false },
        autoCandidates = autoCandidates,
    )

    fun restore(
        puzzle: GeneratedPuzzle,
        active: ActiveGame,
        startBackgroundPaused: Boolean = false,
        autoCandidates: Boolean = false,
    ): GameUiState {
        val givens = puzzle.givens.toList()
        val solution = puzzle.solution.toList()
        val userEntries = List(BoardGeometry.CELL_COUNT) { idx ->
            if (givens[idx] != 0) 0 else active.userEntries[idx]
        }
        val candidates = List(BoardGeometry.CELL_COUNT) { idx ->
            if (givens[idx] != 0 || userEntries[idx] != 0) 0 else active.candidates[idx]
        }
        val errorFlags = List(BoardGeometry.CELL_COUNT) { idx ->
            if (givens[idx] != 0 || userEntries[idx] == 0) false else active.errorFlags[idx]
        }
        val autoCandidateExcluded = if (active.autoCandidateExcluded.size == BoardGeometry.CELL_COUNT) {
            List(BoardGeometry.CELL_COUNT) { idx ->
                if (givens[idx] != 0 || userEntries[idx] != 0) 0 else active.autoCandidateExcluded[idx]
            }
        } else {
            List(BoardGeometry.CELL_COUNT) { 0 }
        }
        val banner = if (isFullBoardWithErrors(givens, userEntries, solution)) {
            GameBanner.FullBoardWithErrors
        } else {
            null
        }
        return GameUiState(
            seed = puzzle.seed,
            difficulty = puzzle.difficulty,
            givens = givens,
            solution = solution,
            userEntries = userEntries,
            candidates = candidates,
            errorFlags = errorFlags,
            autoCandidates = autoCandidates,
            autoCandidateExcluded = autoCandidateExcluded,
            selectedIndex = active.selectedIndex?.takeIf { it in 0 until BoardGeometry.CELL_COUNT },
            hintCellIndex = active.hintCellIndex?.takeIf { it in 0 until BoardGeometry.CELL_COUNT },
            inputMode = active.inputMode,
            elapsedSeconds = active.elapsedSeconds.coerceAtLeast(0),
            hintsUsed = active.hintsUsed.coerceAtLeast(0),
            mistakesCount = active.mistakesCount.coerceAtLeast(0),
            backgroundPaused = startBackgroundPaused,
            banner = banner,
        )
    }

    fun selectCell(state: GameUiState, index: Int): GameUiState {
        if (state.completion != null || index !in 0 until BoardGeometry.CELL_COUNT) return state
        return state.copy(selectedIndex = index)
    }

    fun setInputMode(state: GameUiState, mode: InputMode): GameUiState =
        state.copy(inputMode = mode)

    fun enterDigit(
        state: GameUiState,
        digit: Int,
        settings: Settings,
        history: List<CompletedPuzzle>,
        nowMs: Long,
        nextId: () -> String,
    ): GameUiState {
        if (state.completion != null || digit !in 1..9) return state
        val idx = state.selectedIndex ?: return state
        if (state.givens[idx] != 0) return state

        return when (state.inputMode) {
            InputMode.CANDIDATE -> toggleCandidate(state, idx, digit)
            InputMode.NORMAL -> enterNormalDigit(state, idx, digit, settings, history, nowMs, nextId)
        }
    }

    fun erase(state: GameUiState): GameUiState {
        if (state.completion != null) return state
        val idx = state.selectedIndex ?: return state
        if (state.givens[idx] != 0) return state

        val prevVal = state.userEntries[idx]
        val prevCand = state.candidates[idx]
        val prevAutoExcluded = state.autoCandidateExcluded[idx]
        val prevErr = state.errorFlags[idx]

        if (prevVal == 0) {
            if (state.autoCandidates) {
                if (prevAutoExcluded == 0) return state
                val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply { this[idx] = 0 }
                val delta = UndoDelta(
                    cellIndex = idx,
                    prevValue = 0,
                    nextValue = 0,
                    prevCandidates = prevCand,
                    nextCandidates = prevCand,
                    prevAutoExcluded = prevAutoExcluded,
                    nextAutoExcluded = 0,
                    prevError = prevErr,
                    nextError = prevErr,
                )
                return state.copy(
                    autoCandidateExcluded = nextAutoExcluded,
                    hintCellIndex = null,
                    banner = null,
                    undoStack = state.undoStack + delta,
                    redoStack = emptyList(),
                )
            }
            if (prevCand == 0 && !prevErr) return state
            val nextCandidates = state.candidates.toMutableList().apply { this[idx] = 0 }
            val nextErrors = state.errorFlags.toMutableList().apply { this[idx] = false }
            val delta = UndoDelta(
                cellIndex = idx,
                prevValue = 0,
                nextValue = 0,
                prevCandidates = prevCand,
                nextCandidates = 0,
                prevAutoExcluded = prevAutoExcluded,
                nextAutoExcluded = prevAutoExcluded,
                prevError = prevErr,
                nextError = false,
            )
            return state.copy(
                candidates = nextCandidates,
                errorFlags = nextErrors,
                hintCellIndex = null,
                banner = null,
                undoStack = state.undoStack + delta,
                redoStack = emptyList(),
            )
        }

        val nextEntries = state.userEntries.toMutableList().apply { this[idx] = 0 }
        val nextCandidates = state.candidates.toMutableList().apply { this[idx] = 0 }
        val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply { this[idx] = 0 }
        val nextErrors = state.errorFlags.toMutableList().apply { this[idx] = false }
        val delta = UndoDelta(
            cellIndex = idx,
            prevValue = prevVal,
            nextValue = 0,
            prevCandidates = prevCand,
            nextCandidates = 0,
            prevAutoExcluded = prevAutoExcluded,
            nextAutoExcluded = 0,
            prevError = prevErr,
            nextError = false,
        )
        return state.copy(
            userEntries = nextEntries,
            candidates = nextCandidates,
            autoCandidateExcluded = nextAutoExcluded,
            errorFlags = nextErrors,
            hintCellIndex = null,
            banner = null,
            undoStack = state.undoStack + delta,
            redoStack = emptyList(),
        )
    }

    fun undo(state: GameUiState): GameUiState {
        if (state.completion != null || state.undoStack.isEmpty()) return state
        val delta = state.undoStack.last()
        val nextEntries = state.userEntries.toMutableList().apply { this[delta.cellIndex] = delta.prevValue }
        val nextCandidates = state.candidates.toMutableList().apply { this[delta.cellIndex] = delta.prevCandidates }
        val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply {
            this[delta.cellIndex] = delta.prevAutoExcluded
        }
        val nextErrors = state.errorFlags.toMutableList().apply { this[delta.cellIndex] = delta.prevError }
        val banner = if (isFullBoardWithErrors(state.givens, nextEntries, state.solution)) {
            GameBanner.FullBoardWithErrors
        } else {
            null
        }
        return state.copy(
            userEntries = nextEntries,
            candidates = nextCandidates,
            autoCandidateExcluded = nextAutoExcluded,
            errorFlags = nextErrors,
            hintCellIndex = null,
            banner = banner,
            undoStack = state.undoStack.dropLast(1),
            redoStack = state.redoStack + delta,
        )
    }

    fun redo(state: GameUiState): GameUiState {
        if (state.completion != null || state.redoStack.isEmpty()) return state
        val delta = state.redoStack.last()
        val nextEntries = state.userEntries.toMutableList().apply { this[delta.cellIndex] = delta.nextValue }
        val nextCandidates = state.candidates.toMutableList().apply { this[delta.cellIndex] = delta.nextCandidates }
        val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply {
            this[delta.cellIndex] = delta.nextAutoExcluded
        }
        val nextErrors = state.errorFlags.toMutableList().apply { this[delta.cellIndex] = delta.nextError }
        val banner = if (isFullBoardWithErrors(state.givens, nextEntries, state.solution)) {
            GameBanner.FullBoardWithErrors
        } else {
            null
        }
        return state.copy(
            userEntries = nextEntries,
            candidates = nextCandidates,
            autoCandidateExcluded = nextAutoExcluded,
            errorFlags = nextErrors,
            hintCellIndex = null,
            banner = banner,
            undoStack = state.undoStack + delta,
            redoStack = state.redoStack.dropLast(1),
        )
    }

    fun requestHint(state: GameUiState): GameUiState {
        if (state.completion != null) return state
        val currentBoard = IntArray(BoardGeometry.CELL_COUNT) { state.effectiveValueAt(it) }
        val solutionArray = state.solution.toIntArray()
        return when (val result = LogicalSolver.findHint(currentBoard, solutionArray)) {
            HintResult.BoardHasErrors -> state.copy(banner = GameBanner.HintBoardHasErrors)
            is HintResult.HighlightCell -> state.copy(
                hintCellIndex = result.index,
                selectedIndex = if (state.selectedIndex == result.index) null else state.selectedIndex,
                hintsUsed = state.hintsUsed + 1,
                banner = if (state.banner == GameBanner.HintBoardHasErrors) null else state.banner,
            )
        }
    }

    fun manualCheck(state: GameUiState, scope: CheckScope): GameUiState {
        if (state.completion != null) return state
        val idx = state.selectedIndex ?: return state
        val scopeIndices = when (scope) {
            CheckScope.CELL -> {
                if (state.givens[idx] != 0 || state.userEntries[idx] == 0) return state
                intArrayOf(idx)
            }
            CheckScope.ROW -> BoardGeometry.ROWS[BoardGeometry.rowOf(idx)]
            CheckScope.COLUMN -> BoardGeometry.COLS[BoardGeometry.colOf(idx)]
            CheckScope.BOX -> BoardGeometry.BOXES[BoardGeometry.boxOf(idx)]
        }

        val nextErrors = state.errorFlags.toMutableList()
        var wrongCount = 0
        var newlyFlagged = 0
        for (i in scopeIndices) {
            if (state.givens[i] == 0 && state.userEntries[i] != 0 && state.userEntries[i] != state.solution[i]) {
                wrongCount++
                if (!nextErrors[i]) {
                    nextErrors[i] = true
                    newlyFlagged++
                }
            }
        }

        if (wrongCount == 0) {
            val message = when (scope) {
                CheckScope.CELL -> CLEAN_CELL_TOAST
                CheckScope.ROW -> CLEAN_ROW_TOAST
                CheckScope.COLUMN -> CLEAN_COLUMN_TOAST
                CheckScope.BOX -> CLEAN_BOX_TOAST
            }
            return state.copy(toastMessage = message)
        }

        return state.copy(
            errorFlags = nextErrors,
            mistakesCount = state.mistakesCount + newlyFlagged,
        )
    }

    fun applySettingsChange(state: GameUiState, old: Settings, new: Settings): GameUiState {
        if (state.completion != null) return state
        val nextAutoCandidates = new.autoCandidates
        if (!old.autoCheck && new.autoCheck) {
            val nextErrors = state.errorFlags.toMutableList()
            var newlyFlagged = 0
            for (i in 0 until BoardGeometry.CELL_COUNT) {
                if (state.givens[i] == 0 && state.userEntries[i] != 0 && state.userEntries[i] != state.solution[i]) {
                    if (!nextErrors[i]) {
                        nextErrors[i] = true
                        newlyFlagged++
                    }
                }
            }
            return state.copy(
                errorFlags = nextErrors,
                mistakesCount = state.mistakesCount + newlyFlagged,
                autoCandidates = nextAutoCandidates,
            )
        }
        if (state.autoCandidates != nextAutoCandidates) {
            return state.copy(autoCandidates = nextAutoCandidates)
        }
        return state
    }

    fun tickSecond(state: GameUiState): GameUiState {
        if (!state.isTimerRunning) return state
        return state.copy(elapsedSeconds = state.elapsedSeconds + 1)
    }

    fun setManualPaused(state: GameUiState, paused: Boolean): GameUiState {
        if (state.completion != null) return state
        return if (paused) {
            state.copy(manualPaused = true)
        } else {
            state.copy(manualPaused = false, backgroundPaused = false)
        }
    }

    fun setModalPaused(state: GameUiState, paused: Boolean): GameUiState {
        if (state.completion != null) return state
        return state.copy(modalPaused = paused)
    }

    fun setSettingsPaused(state: GameUiState, paused: Boolean): GameUiState {
        if (state.completion != null) return state
        return state.copy(settingsPaused = paused)
    }

    fun onBackground(state: GameUiState): GameUiState {
        if (state.completion != null) return state
        return state.copy(backgroundPaused = true)
    }

    fun dismissBanner(state: GameUiState): GameUiState = state.copy(banner = null)

    fun dismissToast(state: GameUiState): GameUiState = state.copy(toastMessage = null)

    private fun toggleCandidate(state: GameUiState, idx: Int, digit: Int): GameUiState {
        if (state.userEntries[idx] != 0) return state
        val bit = BoardGeometry.digitBit(digit)
        if (state.autoCandidates) {
            val prevExcluded = state.autoCandidateExcluded[idx]
            val nextExcluded = prevExcluded xor bit
            val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply {
                this[idx] = nextExcluded
            }
            val delta = UndoDelta(
                cellIndex = idx,
                prevValue = 0,
                nextValue = 0,
                prevCandidates = state.candidates[idx],
                nextCandidates = state.candidates[idx],
                prevAutoExcluded = prevExcluded,
                nextAutoExcluded = nextExcluded,
                prevError = state.errorFlags[idx],
                nextError = state.errorFlags[idx],
            )
            return state.copy(
                autoCandidateExcluded = nextAutoExcluded,
                undoStack = state.undoStack + delta,
                redoStack = emptyList(),
            )
        }
        val prevCand = state.candidates[idx]
        val nextCand = prevCand xor bit
        val nextCandidates = state.candidates.toMutableList().apply { this[idx] = nextCand }
        val delta = UndoDelta(
            cellIndex = idx,
            prevValue = 0,
            nextValue = 0,
            prevCandidates = prevCand,
            nextCandidates = nextCand,
            prevAutoExcluded = state.autoCandidateExcluded[idx],
            nextAutoExcluded = state.autoCandidateExcluded[idx],
            prevError = state.errorFlags[idx],
            nextError = state.errorFlags[idx],
        )
        return state.copy(
            candidates = nextCandidates,
            undoStack = state.undoStack + delta,
            redoStack = emptyList(),
        )
    }

    private fun enterNormalDigit(
        state: GameUiState,
        idx: Int,
        digit: Int,
        settings: Settings,
        history: List<CompletedPuzzle>,
        nowMs: Long,
        nextId: () -> String,
    ): GameUiState {
        val prevVal = state.userEntries[idx]
        val prevCand = state.candidates[idx]
        val prevAutoExcluded = state.autoCandidateExcluded[idx]
        val prevErr = state.errorFlags[idx]
        val nextVal = if (prevVal == digit) 0 else digit
        val nextCand = if (nextVal != 0) 0 else prevCand
        val nextAutoExcludedVal = if (nextVal != 0) 0 else prevAutoExcluded

        val isWrong = nextVal != 0 && nextVal != state.solution[idx]
        val nextErr = nextVal != 0 && settings.autoCheck && isWrong
        val addedMistakes = if (nextErr) 1 else 0

        val nextEntries = state.userEntries.toMutableList().apply { this[idx] = nextVal }
        val nextCandidates = state.candidates.toMutableList().apply { this[idx] = nextCand }
        val nextAutoExcluded = state.autoCandidateExcluded.toMutableList().apply {
            this[idx] = nextAutoExcludedVal
        }
        val nextErrors = state.errorFlags.toMutableList().apply { this[idx] = nextErr }

        val delta = UndoDelta(
            cellIndex = idx,
            prevValue = prevVal,
            nextValue = nextVal,
            prevCandidates = prevCand,
            nextCandidates = nextCand,
            prevAutoExcluded = prevAutoExcluded,
            nextAutoExcluded = nextAutoExcludedVal,
            prevError = prevErr,
            nextError = nextErr,
        )

        val nextMistakesCount = state.mistakesCount + addedMistakes
        var nextHint = if (idx == state.hintCellIndex && nextVal != 0) null else state.hintCellIndex

        val isFull = isBoardFull(state.givens, nextEntries)
        val allMatch = isFull && boardMatchesSolution(state.givens, nextEntries, state.solution)

        val completion: CompletionSummary?
        val banner: GameBanner?
        if (allMatch) {
            val isReplay = StatsCalculator.hasNonReplayCompletion(history, state.seed)
            val isPersonalBest = StatsCalculator.isPersonalBest(
                history = history,
                difficulty = state.difficulty,
                elapsedSeconds = state.elapsedSeconds,
                isReplay = isReplay,
            )
            val record = CompletedPuzzle(
                id = nextId(),
                seed = state.seed,
                difficulty = state.difficulty,
                elapsedSeconds = state.elapsedSeconds,
                completedAtEpochMs = nowMs,
                hintsUsed = state.hintsUsed,
                mistakesCount = nextMistakesCount,
                isReplay = isReplay,
            )
            completion = CompletionSummary(record = record, isPersonalBest = isPersonalBest)
            banner = null
            nextHint = null
        } else if (isFull) {
            completion = null
            banner = GameBanner.FullBoardWithErrors
        } else {
            completion = null
            banner = null
        }

        return state.copy(
            userEntries = nextEntries,
            candidates = nextCandidates,
            autoCandidateExcluded = nextAutoExcluded,
            errorFlags = nextErrors,
            hintCellIndex = nextHint,
            mistakesCount = nextMistakesCount,
            banner = banner,
            undoStack = state.undoStack + delta,
            redoStack = emptyList(),
            completion = completion,
        )
    }

    private fun isBoardFull(givens: List<Int>, userEntries: List<Int>): Boolean {
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            if (givens[i] == 0 && userEntries[i] == 0) return false
        }
        return true
    }

    private fun boardMatchesSolution(
        givens: List<Int>,
        userEntries: List<Int>,
        solution: List<Int>,
    ): Boolean {
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            val value = if (givens[i] != 0) givens[i] else userEntries[i]
            if (value != solution[i]) return false
        }
        return true
    }

    private fun isFullBoardWithErrors(
        givens: List<Int>,
        userEntries: List<Int>,
        solution: List<Int>,
    ): Boolean = isBoardFull(givens, userEntries) && !boardMatchesSolution(givens, userEntries, solution)
}
