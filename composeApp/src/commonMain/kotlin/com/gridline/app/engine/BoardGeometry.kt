package com.gridline.app.engine

object BoardGeometry {
    const val SIZE = 9
    const val CELL_COUNT = 81
    const val ALL_DIGITS_MASK: Int = 0b11_1111_1110 // bits 1..9

    fun rowOf(index: Int): Int = index / SIZE
    fun colOf(index: Int): Int = index % SIZE
    fun boxOf(index: Int): Int = (rowOf(index) / 3) * 3 + (colOf(index) / 3)
    fun indexOf(row: Int, col: Int): Int = row * SIZE + col
    fun digitBit(digit: Int): Int = 1 shl digit

    val ROWS: Array<IntArray> = Array(SIZE) { r ->
        IntArray(SIZE) { c -> indexOf(r, c) }
    }

    val COLS: Array<IntArray> = Array(SIZE) { c ->
        IntArray(SIZE) { r -> indexOf(r, c) }
    }

    val BOXES: Array<IntArray> = Array(SIZE) { b ->
        val startRow = (b / 3) * 3
        val startCol = (b % 3) * 3
        IntArray(SIZE) { offset ->
            indexOf(startRow + offset / 3, startCol + offset % 3)
        }
    }

    val UNITS: Array<IntArray> = Array(27) { u ->
        when {
            u < 9 -> ROWS[u]
            u < 18 -> COLS[u - 9]
            else -> BOXES[u - 18]
        }
    }

    val PEERS: Array<IntArray> = Array(CELL_COUNT) { idx ->
        val r = rowOf(idx)
        val c = colOf(idx)
        val b = boxOf(idx)
        val seen = BooleanArray(CELL_COUNT)
        val peers = IntArray(20)
        var count = 0

        for (i in 0 until SIZE) {
            val peer = ROWS[r][i]
            if (peer != idx && !seen[peer]) {
                seen[peer] = true
                peers[count++] = peer
            }
        }
        for (i in 0 until SIZE) {
            val peer = COLS[c][i]
            if (peer != idx && !seen[peer]) {
                seen[peer] = true
                peers[count++] = peer
            }
        }
        for (i in 0 until SIZE) {
            val peer = BOXES[b][i]
            if (peer != idx && !seen[peer]) {
                seen[peer] = true
                peers[count++] = peer
            }
        }
        peers
    }
}
