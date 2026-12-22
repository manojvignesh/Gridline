package com.gridline.app.engine

object SudokuSolver {
    fun isValidBoard(board: IntArray): Boolean {
        if (board.size != BoardGeometry.CELL_COUNT) return false
        val rowMask = IntArray(BoardGeometry.SIZE)
        val colMask = IntArray(BoardGeometry.SIZE)
        val boxMask = IntArray(BoardGeometry.SIZE)

        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            val digit = board[idx]
            if (digit == 0) continue
            if (digit !in 1..9) return false

            val bit = BoardGeometry.digitBit(digit)
            val r = BoardGeometry.rowOf(idx)
            val c = BoardGeometry.colOf(idx)
            val b = BoardGeometry.boxOf(idx)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return false
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }
        return true
    }

    fun solveFirst(board: IntArray, prng: SplitMix64? = null): IntArray? {
        if (board.size != BoardGeometry.CELL_COUNT) return null
        val work = board.copyOf()
        val rowMask = IntArray(BoardGeometry.SIZE)
        val colMask = IntArray(BoardGeometry.SIZE)
        val boxMask = IntArray(BoardGeometry.SIZE)
        if (!initMasks(work, rowMask, colMask, boxMask)) return null

        val digitBuffers = if (prng != null) Array(BoardGeometry.CELL_COUNT) { IntArray(9) } else null
        return if (searchFirst(work, rowMask, colMask, boxMask, prng, digitBuffers, 0)) work else null
    }

    fun countSolutions(board: IntArray, limit: Int = 2): Int {
        if (limit <= 0) return 0
        if (board.size != BoardGeometry.CELL_COUNT) return 0
        val work = board.copyOf()
        val rowMask = IntArray(BoardGeometry.SIZE)
        val colMask = IntArray(BoardGeometry.SIZE)
        val boxMask = IntArray(BoardGeometry.SIZE)
        if (!initMasks(work, rowMask, colMask, boxMask)) return 0

        return searchCount(work, rowMask, colMask, boxMask, limit, 0)
    }

    private fun initMasks(
        board: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
    ): Boolean {
        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            val digit = board[idx]
            if (digit == 0) continue
            if (digit !in 1..9) return false

            val bit = BoardGeometry.digitBit(digit)
            val r = BoardGeometry.rowOf(idx)
            val c = BoardGeometry.colOf(idx)
            val b = BoardGeometry.boxOf(idx)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return false
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }
        return true
    }

    private fun selectBestCell(
        work: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
    ): Int {
        var bestIdx = -1
        var bestCount = 10

        for (idx in 0 until BoardGeometry.CELL_COUNT) {
            if (work[idx] != 0) continue
            val r = BoardGeometry.rowOf(idx)
            val c = BoardGeometry.colOf(idx)
            val b = BoardGeometry.boxOf(idx)
            val candidates = BoardGeometry.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
            val count = candidates.countOneBits()
            if (count == 0) return -2 // Dead end
            if (count < bestCount) {
                bestCount = count
                bestIdx = idx
                if (count == 1) return bestIdx
            }
        }
        return bestIdx
    }

    private fun searchFirst(
        work: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        prng: SplitMix64?,
        digitBuffers: Array<IntArray>?,
        depth: Int,
    ): Boolean {
        val idx = selectBestCell(work, rowMask, colMask, boxMask)
        if (idx == -1) return true // Solved
        if (idx == -2) return false // Contradiction

        val r = BoardGeometry.rowOf(idx)
        val c = BoardGeometry.colOf(idx)
        val b = BoardGeometry.boxOf(idx)
        var candidates = BoardGeometry.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()

        if (prng != null && digitBuffers != null) {
            val digits = digitBuffers[depth]
            var count = 0
            while (candidates != 0) {
                val digit = candidates.countTrailingZeroBits()
                digits[count++] = digit
                candidates = candidates and (candidates - 1)
            }
            for (i in count - 1 downTo 1) {
                val j = prng.nextInt(i + 1)
                val tmp = digits[i]
                digits[i] = digits[j]
                digits[j] = tmp
            }
            for (i in 0 until count) {
                val digit = digits[i]
                val bit = BoardGeometry.digitBit(digit)
                work[idx] = digit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (searchFirst(work, rowMask, colMask, boxMask, prng, digitBuffers, depth + 1)) {
                    return true
                }
                work[idx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
            }
            return false
        }

        while (candidates != 0) {
            val digit = candidates.countTrailingZeroBits()
            val bit = BoardGeometry.digitBit(digit)
            candidates = candidates and (candidates - 1)

            work[idx] = digit
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
            if (searchFirst(work, rowMask, colMask, boxMask, null, null, depth + 1)) {
                return true
            }
            work[idx] = 0
            rowMask[r] = rowMask[r] and bit.inv()
            colMask[c] = colMask[c] and bit.inv()
            boxMask[b] = boxMask[b] and bit.inv()
        }
        return false
    }

    private fun searchCount(
        work: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        limit: Int,
        foundSoFar: Int,
    ): Int {
        val idx = selectBestCell(work, rowMask, colMask, boxMask)
        if (idx == -1) return foundSoFar + 1
        if (idx == -2) return foundSoFar

        val r = BoardGeometry.rowOf(idx)
        val c = BoardGeometry.colOf(idx)
        val b = BoardGeometry.boxOf(idx)
        var candidates = BoardGeometry.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
        var found = foundSoFar

        while (candidates != 0 && found < limit) {
            val digit = candidates.countTrailingZeroBits()
            val bit = BoardGeometry.digitBit(digit)
            candidates = candidates and (candidates - 1)

            work[idx] = digit
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
            found = searchCount(work, rowMask, colMask, boxMask, limit, found)
            work[idx] = 0
            rowMask[r] = rowMask[r] and bit.inv()
            colMask[c] = colMask[c] and bit.inv()
            boxMask[b] = boxMask[b] and bit.inv()
        }
        return found
    }
}
