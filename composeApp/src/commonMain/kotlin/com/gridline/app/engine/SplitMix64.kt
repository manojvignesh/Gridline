package com.gridline.app.engine

/**
 * Pure Kotlin deterministic SplitMix64 PRNG using explicit 64-bit unsigned integer arithmetic.
 */
class SplitMix64(seed: ULong) {
    private var state: ULong = seed

    fun nextULong(): ULong {
        state += 0x9E3779B97F4A7C15UL
        var z = state
        z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
        z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
        return z xor (z shr 31)
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        val uBound = bound.toULong()
        // Reject values in the incomplete final bucket to avoid modulo bias.
        val threshold = (0UL - uBound) % uBound
        while (true) {
            val r = nextULong()
            if (r >= threshold) {
                return (r % uBound).toInt()
            }
        }
    }

    fun shuffle(values: IntArray) {
        for (i in values.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = values[i]
            values[i] = values[j]
            values[j] = tmp
        }
    }
}
