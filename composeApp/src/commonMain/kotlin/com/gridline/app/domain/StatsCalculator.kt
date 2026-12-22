package com.gridline.app.domain

import com.gridline.app.engine.Difficulty

object StatsCalculator {
    fun compute(history: List<CompletedPuzzle>, filter: Difficulty?): DifficultyStats {
        val eligible = history.filter { record ->
            !record.isReplay && (filter == null || record.difficulty == filter)
        }
        if (eligible.isEmpty()) {
            return DifficultyStats(
                completedCount = 0,
                bestSeconds = null,
                averageSeconds = null,
            )
        }

        val bestSeconds = eligible.minOf { it.elapsedSeconds }
        val totalSeconds = eligible.sumOf { it.elapsedSeconds.toLong() }
        val averageSeconds = (totalSeconds / eligible.size).toInt()
        return DifficultyStats(
            completedCount = eligible.size,
            bestSeconds = bestSeconds,
            averageSeconds = averageSeconds,
        )
    }

    fun isPersonalBest(
        history: List<CompletedPuzzle>,
        difficulty: Difficulty,
        elapsedSeconds: Int,
        isReplay: Boolean,
    ): Boolean {
        if (isReplay) return false
        val previousBest = history
            .asSequence()
            .filter { !it.isReplay && it.difficulty == difficulty }
            .minOfOrNull { it.elapsedSeconds }
        return previousBest == null || elapsedSeconds < previousBest
    }

    fun originalCompletionSeconds(history: List<CompletedPuzzle>, canonicalSeed: String): Int? =
        history
            .asSequence()
            .filter { !it.isReplay && it.seed == canonicalSeed }
            .minByOrNull { it.completedAtEpochMs }
            ?.elapsedSeconds

    fun hasNonReplayCompletion(history: List<CompletedPuzzle>, canonicalSeed: String): Boolean =
        history.any { !it.isReplay && it.seed == canonicalSeed }
}
