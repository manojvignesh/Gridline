package com.gridline.app.domain

import com.gridline.app.engine.Difficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatsCalculatorTest {

    private fun record(
        id: String,
        seed: String,
        difficulty: Difficulty,
        elapsedSeconds: Int,
        completedAtEpochMs: Long,
        hintsUsed: Int = 0,
        mistakesCount: Int = 0,
        isReplay: Boolean = false,
    ): CompletedPuzzle = CompletedPuzzle(
        id = id,
        seed = seed,
        difficulty = difficulty,
        elapsedSeconds = elapsedSeconds,
        completedAtEpochMs = completedAtEpochMs,
        hintsUsed = hintsUsed,
        mistakesCount = mistakesCount,
        isReplay = isReplay,
    )

    @Test
    fun compute_emptyOrReplaysOnlyReturnsEmptyStats() {
        assertEquals(
            DifficultyStats(completedCount = 0, bestSeconds = null, averageSeconds = null),
            StatsCalculator.compute(emptyList(), filter = null),
        )

        val replaysOnly = listOf(
            record("1", "E-4M9K2P", Difficulty.EASY, 120, 1000L, isReplay = true),
            record("2", "E-4M9K2P", Difficulty.EASY, 95, 2000L, isReplay = true),
        )
        assertEquals(
            DifficultyStats(completedCount = 0, bestSeconds = null, averageSeconds = null),
            StatsCalculator.compute(replaysOnly, filter = Difficulty.EASY),
        )
        assertEquals(
            DifficultyStats(completedCount = 0, bestSeconds = null, averageSeconds = null),
            StatsCalculator.compute(replaysOnly, filter = null),
        )
    }

    @Test
    fun compute_excludesReplaysFromCountBestAndAverage() {
        val history = listOf(
            record("1", "E-111111", Difficulty.EASY, 300, 1000L, isReplay = false),
            record("2", "E-222222", Difficulty.EASY, 180, 2000L, isReplay = false),
            record("3", "E-111111", Difficulty.EASY, 60, 3000L, isReplay = true),
            record("4", "M-333333", Difficulty.MEDIUM, 420, 4000L, isReplay = false),
            record("5", "M-333333", Difficulty.MEDIUM, 100, 5000L, isReplay = true),
        )

        assertEquals(
            DifficultyStats(completedCount = 2, bestSeconds = 180, averageSeconds = 240),
            StatsCalculator.compute(history, filter = Difficulty.EASY),
        )
        assertEquals(
            DifficultyStats(completedCount = 1, bestSeconds = 420, averageSeconds = 420),
            StatsCalculator.compute(history, filter = Difficulty.MEDIUM),
        )
        assertEquals(
            DifficultyStats(completedCount = 0, bestSeconds = null, averageSeconds = null),
            StatsCalculator.compute(history, filter = Difficulty.HARD),
        )
        assertEquals(
            DifficultyStats(completedCount = 3, bestSeconds = 180, averageSeconds = 300),
            StatsCalculator.compute(history, filter = null),
        )
    }

    @Test
    fun isPersonalBest_checksStrictImprovementAndExcludesReplays() {
        // First non-replay completion in difficulty is always a personal best.
        assertTrue(
            StatsCalculator.isPersonalBest(
                history = emptyList(),
                difficulty = Difficulty.MEDIUM,
                elapsedSeconds = 500,
                isReplay = false,
            ),
        )

        val history = listOf(
            record("1", "M-111111", Difficulty.MEDIUM, 400, 1000L, isReplay = false),
            record("2", "M-111111", Difficulty.MEDIUM, 120, 2000L, isReplay = true),
            record("3", "E-222222", Difficulty.EASY, 90, 3000L, isReplay = false),
        )

        // Faster than non-replay best (400), even though replay was 120.
        assertTrue(StatsCalculator.isPersonalBest(history, Difficulty.MEDIUM, 399, isReplay = false))
        // Equal to non-replay best is not strictly better.
        assertFalse(StatsCalculator.isPersonalBest(history, Difficulty.MEDIUM, 400, isReplay = false))
        // Slower than non-replay best.
        assertFalse(StatsCalculator.isPersonalBest(history, Difficulty.MEDIUM, 450, isReplay = false))
        // Replays are never personal bests.
        assertFalse(StatsCalculator.isPersonalBest(history, Difficulty.MEDIUM, 50, isReplay = true))
        assertFalse(StatsCalculator.isPersonalBest(history, Difficulty.HARD, 10, isReplay = true))
        // First non-replay in another difficulty is a personal best.
        assertTrue(StatsCalculator.isPersonalBest(history, Difficulty.HARD, 900, isReplay = false))
    }

    @Test
    fun originalCompletionSeconds_returnsNonReplayTimeEvenWithFasterLaterReplays() {
        val history = listOf(
            record("3", "H-7K2M9Q", Difficulty.HARD, 250, 3000L, isReplay = true),
            record("2", "H-7K2M9Q", Difficulty.HARD, 310, 2000L, isReplay = true),
            record("1", "H-7K2M9Q", Difficulty.HARD, 640, 1000L, isReplay = false),
            record("4", "E-4M9K2P", Difficulty.EASY, 200, 4000L, isReplay = true),
        )

        assertEquals(640, StatsCalculator.originalCompletionSeconds(history, "H-7K2M9Q"))
        assertTrue(StatsCalculator.hasNonReplayCompletion(history, "H-7K2M9Q"))

        assertNull(StatsCalculator.originalCompletionSeconds(history, "E-4M9K2P"))
        assertFalse(StatsCalculator.hasNonReplayCompletion(history, "E-4M9K2P"))

        assertNull(StatsCalculator.originalCompletionSeconds(history, "M-8Q3X7T"))
        assertFalse(StatsCalculator.hasNonReplayCompletion(history, "M-8Q3X7T"))
    }
}
