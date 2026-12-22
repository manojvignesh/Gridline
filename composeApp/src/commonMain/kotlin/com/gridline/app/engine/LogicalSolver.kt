package com.gridline.app.engine

enum class Technique {
    NAKED_SINGLE,
    HIDDEN_SINGLE,
    LOCKED_CANDIDATES,
    NAKED_PAIR,
    HIDDEN_PAIR,
    NAKED_TRIPLE,
    HIDDEN_TRIPLE,
    X_WING,
}

data class GradeResult(
    val solved: Boolean,
    val maxTechnique: Technique?,
    val difficulty: Difficulty?,
)

sealed interface HintResult {
    data object BoardHasErrors : HintResult
    data class HighlightCell(val index: Int) : HintResult
}

object LogicalSolver {
    fun computeLegalCandidates(board: IntArray): IntArray {
        val candidates = IntArray(BoardGeometry.CELL_COUNT)
        val rowMask = IntArray(BoardGeometry.SIZE)
        val colMask = IntArray(BoardGeometry.SIZE)
        val boxMask = IntArray(BoardGeometry.SIZE)

        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            val digit = board[idx]
            if (digit in 1..9) {
                val bit = BoardGeometry.digitBit(digit)
                rowMask[BoardGeometry.rowOf(idx)] = rowMask[BoardGeometry.rowOf(idx)] or bit
                colMask[BoardGeometry.colOf(idx)] = colMask[BoardGeometry.colOf(idx)] or bit
                boxMask[BoardGeometry.boxOf(idx)] = boxMask[BoardGeometry.boxOf(idx)] or bit
            }
        }

        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (board[idx] == 0) {
                val r = BoardGeometry.rowOf(idx)
                val c = BoardGeometry.colOf(idx)
                val b = BoardGeometry.boxOf(idx)
                candidates[idx] = BoardGeometry.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
            }
        }
        return candidates
    }

    fun grade(givens: IntArray): GradeResult {
        if (!SudokuSolver.isValidBoard(givens)) {
            return GradeResult(solved = false, maxTechnique = null, difficulty = null)
        }

        val work = givens.copyOf()
        val candidates = computeLegalCandidates(work)
        var maxTechnique: Technique? = null

        while (true) {
            if (hasContradiction(work, candidates)) {
                return GradeResult(solved = false, maxTechnique = maxTechnique, difficulty = null)
            }

            val nakedSingle = findNakedSingle(work, candidates)
            if (nakedSingle != -1) {
                val digit = candidates[nakedSingle].countTrailingZeroBits()
                placeDigit(work, candidates, nakedSingle, digit)
                maxTechnique = maxOfTechnique(maxTechnique, Technique.NAKED_SINGLE)
                continue
            }

            val hiddenSingle = findHiddenSingle(work, candidates)
            if (hiddenSingle != null) {
                placeDigit(work, candidates, hiddenSingle.first, hiddenSingle.second)
                maxTechnique = maxOfTechnique(maxTechnique, Technique.HIDDEN_SINGLE)
                continue
            }

            if (applyLockedCandidates(candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.LOCKED_CANDIDATES)
                continue
            }

            if (applyNakedPairs(work, candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.NAKED_PAIR)
                continue
            }

            if (applyHiddenPairs(work, candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.HIDDEN_PAIR)
                continue
            }

            if (applyNakedTriples(work, candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.NAKED_TRIPLE)
                continue
            }

            if (applyHiddenTriples(work, candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.HIDDEN_TRIPLE)
                continue
            }

            if (applyXWing(candidates)) {
                maxTechnique = maxOfTechnique(maxTechnique, Technique.X_WING)
                continue
            }

            break
        }

        val solved = isComplete(work)
        val difficulty = if (solved && maxTechnique != null) {
            difficultyFor(maxTechnique)
        } else {
            null
        }
        return GradeResult(solved = solved, maxTechnique = maxTechnique, difficulty = difficulty)
    }

    fun findHint(currentBoard: IntArray, solution: IntArray): HintResult {
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            val value = currentBoard[idx]
            if (value != 0 && value != solution[idx]) {
                return HintResult.BoardHasErrors
            }
        }

        val work = currentBoard.copyOf()
        val candidates = computeLegalCandidates(work)

        while (true) {
            if (hasContradiction(work, candidates)) {
                break
            }

            val nakedSingle = findNakedSingle(work, candidates)
            if (nakedSingle != -1) {
                return HintResult.HighlightCell(nakedSingle)
            }

            val hiddenSingle = findHiddenSingle(work, candidates)
            if (hiddenSingle != null) {
                return HintResult.HighlightCell(hiddenSingle.first)
            }

            if (applyLockedCandidates(candidates)) continue
            if (applyNakedPairs(work, candidates)) continue
            if (applyHiddenPairs(work, candidates)) continue
            if (applyNakedTriples(work, candidates)) continue
            if (applyHiddenTriples(work, candidates)) continue
            if (applyXWing(candidates)) continue
            break
        }

        // Deterministic fallback: empty cell with fewest remaining legal candidates (lowest index tie-break).
        var bestIdx = -1
        var bestCount = 10
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (currentBoard[idx] != 0) continue
            val count = candidates[idx].countOneBits()
            if (count in 1 until bestCount) {
                bestCount = count
                bestIdx = idx
            }
        }

        if (bestIdx == -1) {
            val rawCandidates = computeLegalCandidates(currentBoard)
            for (idx in 0 until BoardGeometry.CELL_COUNT) {
                if (currentBoard[idx] != 0) continue
                val count = rawCandidates[idx].countOneBits()
                if (count < bestCount) {
                    bestCount = count
                    bestIdx = idx
                }
            }
        }

        require(bestIdx != -1) { "Board has no empty cells for hint" }
        return HintResult.HighlightCell(bestIdx)
    }

    private fun difficultyFor(maxTechnique: Technique): Difficulty = when (maxTechnique) {
        Technique.NAKED_SINGLE,
        Technique.HIDDEN_SINGLE,
        -> Difficulty.EASY

        Technique.LOCKED_CANDIDATES,
        Technique.NAKED_PAIR,
        Technique.HIDDEN_PAIR,
        -> Difficulty.MEDIUM

        Technique.NAKED_TRIPLE,
        Technique.HIDDEN_TRIPLE,
        Technique.X_WING,
        -> Difficulty.HARD
    }

    private fun maxOfTechnique(current: Technique?, next: Technique): Technique =
        if (current == null || next.ordinal > current.ordinal) next else current

    private fun isComplete(board: IntArray): Boolean {
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (board[idx] == 0) return false
        }
        return SudokuSolver.isValidBoard(board)
    }

    private fun hasContradiction(work: IntArray, candidates: IntArray): Boolean {
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (work[idx] == 0 && candidates[idx] == 0) return true
        }
        return false
    }

    private fun placeDigit(work: IntArray, candidates: IntArray, index: Int, digit: Int) {
        work[index] = digit
        candidates[index] = 0
        val clearBit = BoardGeometry.digitBit(digit).inv()
        val peers = BoardGeometry.PEERS[index]
        for (i in peers.indices) {
            val peer = peers[i]
            candidates[peer] = candidates[peer] and clearBit
        }
    }

    private fun findNakedSingle(work: IntArray, candidates: IntArray): Int {
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (work[idx] == 0 && candidates[idx].countOneBits() == 1) {
                return idx
            }
        }
        return -1
    }

    private fun findHiddenSingle(work: IntArray, candidates: IntArray): Pair<Int, Int>? {
        for (u in 0 until BoardGeometry.UNITS.size) {
            val unit = BoardGeometry.UNITS[u]
            var placedMask = 0
            for (i in 0 until BoardGeometry.SIZE) {
                val v = work[unit[i]]
                if (v != 0) placedMask = placedMask or BoardGeometry.digitBit(v)
            }
            for (digit in 1..9) {
                val bit = BoardGeometry.digitBit(digit)
                if ((placedMask and bit) != 0) continue

                var target = -1
                var count = 0
                for (i in 0 until BoardGeometry.SIZE) {
                    val idx = unit[i]
                    if ((candidates[idx] and bit) != 0) {
                        target = idx
                        count++
                        if (count > 1) break
                    }
                }
                if (count == 1) return target to digit
            }
        }
        return null
    }

    private fun applyLockedCandidates(candidates: IntArray): Boolean {
        var changed = false

        // Pointing: within each box, if a digit lies in a single row or column, remove it elsewhere in that line.
        for (b in 0 until BoardGeometry.SIZE) {
            val box = BoardGeometry.BOXES[b]
            for (digit in 1..9) {
                val bit = BoardGeometry.digitBit(digit)
                var rowBits = 0
                var colBits = 0
                var count = 0
                for (i in 0 until BoardGeometry.SIZE) {
                    val idx = box[i]
                    if ((candidates[idx] and bit) != 0) {
                        rowBits = rowBits or (1 shl BoardGeometry.rowOf(idx))
                        colBits = colBits or (1 shl BoardGeometry.colOf(idx))
                        count++
                    }
                }
                if (count < 2) continue

                val clearBit = bit.inv()
                if (rowBits.countOneBits() == 1) {
                    val row = rowBits.countTrailingZeroBits()
                    val rowCells = BoardGeometry.ROWS[row]
                    for (i in 0 until BoardGeometry.SIZE) {
                        val idx = rowCells[i]
                        if (BoardGeometry.boxOf(idx) != b && (candidates[idx] and bit) != 0) {
                            candidates[idx] = candidates[idx] and clearBit
                            changed = true
                        }
                    }
                }
                if (colBits.countOneBits() == 1) {
                    val col = colBits.countTrailingZeroBits()
                    val colCells = BoardGeometry.COLS[col]
                    for (i in 0 until BoardGeometry.SIZE) {
                        val idx = colCells[i]
                        if (BoardGeometry.boxOf(idx) != b && (candidates[idx] and bit) != 0) {
                            candidates[idx] = candidates[idx] and clearBit
                            changed = true
                        }
                    }
                }
            }
        }
        if (changed) return true

        // Claiming: within each row/col, if a digit lies in a single box, remove it elsewhere in that box.
        for (r in 0 until BoardGeometry.SIZE) {
            val rowCells = BoardGeometry.ROWS[r]
            for (digit in 1..9) {
                val bit = BoardGeometry.digitBit(digit)
                var boxBits = 0
                var count = 0
                for (i in 0 until BoardGeometry.SIZE) {
                    val idx = rowCells[i]
                    if ((candidates[idx] and bit) != 0) {
                        boxBits = boxBits or (1 shl BoardGeometry.boxOf(idx))
                        count++
                    }
                }
                if (count >= 2 && boxBits.countOneBits() == 1) {
                    val box = boxBits.countTrailingZeroBits()
                    val boxCells = BoardGeometry.BOXES[box]
                    val clearBit = bit.inv()
                    for (i in 0 until BoardGeometry.SIZE) {
                        val idx = boxCells[i]
                        if (BoardGeometry.rowOf(idx) != r && (candidates[idx] and bit) != 0) {
                            candidates[idx] = candidates[idx] and clearBit
                            changed = true
                        }
                    }
                }
            }
        }
        if (changed) return true

        for (c in 0 until BoardGeometry.SIZE) {
            val colCells = BoardGeometry.COLS[c]
            for (digit in 1..9) {
                val bit = BoardGeometry.digitBit(digit)
                var boxBits = 0
                var count = 0
                for (i in 0 until BoardGeometry.SIZE) {
                    val idx = colCells[i]
                    if ((candidates[idx] and bit) != 0) {
                        boxBits = boxBits or (1 shl BoardGeometry.boxOf(idx))
                        count++
                    }
                }
                if (count >= 2 && boxBits.countOneBits() == 1) {
                    val box = boxBits.countTrailingZeroBits()
                    val boxCells = BoardGeometry.BOXES[box]
                    val clearBit = bit.inv()
                    for (i in 0 until BoardGeometry.SIZE) {
                        val idx = boxCells[i]
                        if (BoardGeometry.colOf(idx) != c && (candidates[idx] and bit) != 0) {
                            candidates[idx] = candidates[idx] and clearBit
                            changed = true
                        }
                    }
                }
            }
        }
        return changed
    }

    private fun applyNakedPairs(work: IntArray, candidates: IntArray): Boolean {
        var changed = false
        for (u in 0 until BoardGeometry.UNITS.size) {
            val unit = BoardGeometry.UNITS[u]
            for (i in 0 until BoardGeometry.SIZE - 1) {
                val idxA = unit[i]
                if (work[idxA] != 0) continue
                val mask = candidates[idxA]
                if (mask.countOneBits() != 2) continue

                for (j in i + 1 until BoardGeometry.SIZE) {
                    val idxB = unit[j]
                    if (work[idxB] != 0 || candidates[idxB] != mask) continue

                    val clearMask = mask.inv()
                    for (k in 0 until BoardGeometry.SIZE) {
                        val other = unit[k]
                        if (other != idxA && other != idxB && (candidates[other] and mask) != 0) {
                            candidates[other] = candidates[other] and clearMask
                            changed = true
                        }
                    }
                }
            }
        }
        return changed
    }

    private fun applyHiddenPairs(work: IntArray, candidates: IntArray): Boolean {
        var changed = false
        val digitPositions = IntArray(10)

        for (u in 0 until BoardGeometry.UNITS.size) {
            val unit = BoardGeometry.UNITS[u]
            digitPositions.fill(0)
            for (i in 0 until BoardGeometry.SIZE) {
                val idx = unit[i]
                if (work[idx] != 0) continue
                var mask = candidates[idx]
                while (mask != 0) {
                    val digit = mask.countTrailingZeroBits()
                    digitPositions[digit] = digitPositions[digit] or (1 shl i)
                    mask = mask and (mask - 1)
                }
            }

            for (d1 in 1..8) {
                val pos1 = digitPositions[d1]
                if (pos1.countOneBits() != 2) continue
                for (d2 in d1 + 1..9) {
                    if (digitPositions[d2] != pos1) continue
                    val keepMask = BoardGeometry.digitBit(d1) or BoardGeometry.digitBit(d2)
                    var posBits = pos1
                    while (posBits != 0) {
                        val unitPos = posBits.countTrailingZeroBits()
                        val idx = unit[unitPos]
                        val nextMask = candidates[idx] and keepMask
                        if (nextMask != candidates[idx]) {
                            candidates[idx] = nextMask
                            changed = true
                        }
                        posBits = posBits and (posBits - 1)
                    }
                }
            }
        }
        return changed
    }

    private fun applyNakedTriples(work: IntArray, candidates: IntArray): Boolean {
        var changed = false
        val eligible = IntArray(BoardGeometry.SIZE)

        for (u in 0 until BoardGeometry.UNITS.size) {
            val unit = BoardGeometry.UNITS[u]
            var count = 0
            for (i in 0 until BoardGeometry.SIZE) {
                val idx = unit[i]
                if (work[idx] == 0) {
                    val bits = candidates[idx].countOneBits()
                    if (bits in 2..3) {
                        eligible[count++] = idx
                    }
                }
            }
            if (count < 3) continue

            for (i in 0 until count - 2) {
                val a = eligible[i]
                val m1 = candidates[a]
                for (j in i + 1 until count - 1) {
                    val b = eligible[j]
                    val m12 = m1 or candidates[b]
                    if (m12.countOneBits() > 3) continue
                    for (k in j + 1 until count) {
                        val c = eligible[k]
                        val union = m12 or candidates[c]
                        if (union.countOneBits() != 3) continue

                        val clearMask = union.inv()
                        for (m in 0 until BoardGeometry.SIZE) {
                            val other = unit[m]
                            if (other != a && other != b && other != c && (candidates[other] and union) != 0) {
                                candidates[other] = candidates[other] and clearMask
                                changed = true
                            }
                        }
                    }
                }
            }
        }
        return changed
    }

    private fun applyHiddenTriples(work: IntArray, candidates: IntArray): Boolean {
        var changed = false
        val digitPositions = IntArray(10)
        val eligibleDigits = IntArray(9)

        for (u in 0 until BoardGeometry.UNITS.size) {
            val unit = BoardGeometry.UNITS[u]
            digitPositions.fill(0)
            for (i in 0 until BoardGeometry.SIZE) {
                val idx = unit[i]
                if (work[idx] != 0) continue
                var mask = candidates[idx]
                while (mask != 0) {
                    val digit = mask.countTrailingZeroBits()
                    digitPositions[digit] = digitPositions[digit] or (1 shl i)
                    mask = mask and (mask - 1)
                }
            }

            var count = 0
            for (d in 1..9) {
                if (digitPositions[d].countOneBits() in 2..3) {
                    eligibleDigits[count++] = d
                }
            }
            if (count < 3) continue

            for (i in 0 until count - 2) {
                val d1 = eligibleDigits[i]
                val p1 = digitPositions[d1]
                for (j in i + 1 until count - 1) {
                    val d2 = eligibleDigits[j]
                    val p12 = p1 or digitPositions[d2]
                    if (p12.countOneBits() > 3) continue
                    for (k in j + 1 until count) {
                        val d3 = eligibleDigits[k]
                        val unionPos = p12 or digitPositions[d3]
                        if (unionPos.countOneBits() != 3) continue

                        val keepMask = BoardGeometry.digitBit(d1) or
                            BoardGeometry.digitBit(d2) or
                            BoardGeometry.digitBit(d3)
                        var posBits = unionPos
                        while (posBits != 0) {
                            val unitPos = posBits.countTrailingZeroBits()
                            val idx = unit[unitPos]
                            val nextMask = candidates[idx] and keepMask
                            if (nextMask != candidates[idx]) {
                                candidates[idx] = nextMask
                                changed = true
                            }
                            posBits = posBits and (posBits - 1)
                        }
                    }
                }
            }
        }
        return changed
    }

    private fun applyXWing(candidates: IntArray): Boolean {
        var changed = false
        val lineMasks = IntArray(BoardGeometry.SIZE)

        for (digit in 1..9) {
            val bit = BoardGeometry.digitBit(digit)
            val clearBit = bit.inv()

            // Row-based X-Wing
            lineMasks.fill(0)
            for (r in 0 until BoardGeometry.SIZE) {
                var colMask = 0
                for (c in 0 until BoardGeometry.SIZE) {
                    if ((candidates[BoardGeometry.indexOf(r, c)] and bit) != 0) {
                        colMask = colMask or (1 shl c)
                    }
                }
                if (colMask.countOneBits() == 2) {
                    lineMasks[r] = colMask
                }
            }
            for (r1 in 0 until BoardGeometry.SIZE - 1) {
                val cols = lineMasks[r1]
                if (cols == 0) continue
                for (r2 in r1 + 1 until BoardGeometry.SIZE) {
                    if (lineMasks[r2] != cols) continue
                    var colBits = cols
                    while (colBits != 0) {
                        val c = colBits.countTrailingZeroBits()
                        colBits = colBits and (colBits - 1)
                        for (r in 0 until BoardGeometry.SIZE) {
                            if (r == r1 || r == r2) continue
                            val idx = BoardGeometry.indexOf(r, c)
                            if ((candidates[idx] and bit) != 0) {
                                candidates[idx] = candidates[idx] and clearBit
                                changed = true
                            }
                        }
                    }
                }
            }

            // Column-based X-Wing
            lineMasks.fill(0)
            for (c in 0 until BoardGeometry.SIZE) {
                var rowMask = 0
                for (r in 0 until BoardGeometry.SIZE) {
                    if ((candidates[BoardGeometry.indexOf(r, c)] and bit) != 0) {
                        rowMask = rowMask or (1 shl r)
                    }
                }
                if (rowMask.countOneBits() == 2) {
                    lineMasks[c] = rowMask
                }
            }
            for (c1 in 0 until BoardGeometry.SIZE - 1) {
                val rows = lineMasks[c1]
                if (rows == 0) continue
                for (c2 in c1 + 1 until BoardGeometry.SIZE) {
                    if (lineMasks[c2] != rows) continue
                    var rowBits = rows
                    while (rowBits != 0) {
                        val r = rowBits.countTrailingZeroBits()
                        rowBits = rowBits and (rowBits - 1)
                        for (c in 0 until BoardGeometry.SIZE) {
                            if (c == c1 || c == c2) continue
                            val idx = BoardGeometry.indexOf(r, c)
                            if ((candidates[idx] and bit) != 0) {
                                candidates[idx] = candidates[idx] and clearBit
                                changed = true
                            }
                        }
                    }
                }
            }
        }
        return changed
    }
}
