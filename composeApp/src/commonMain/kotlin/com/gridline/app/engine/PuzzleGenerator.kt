package com.gridline.app.engine

data class GeneratedPuzzle(
    val seed: String,
    val difficulty: Difficulty,
    val givens: IntArray,
    val solution: IntArray,
)

object PuzzleGenerator {
    private const val MAX_NEW_SEED_ATTEMPTS = 10_000

    private data class TierConfig(
        val minClues: Int,
        val maxClues: Int,
        val maxAttempts: Int,
    )

    private fun configFor(difficulty: Difficulty): TierConfig = when (difficulty) {
        Difficulty.EASY -> TierConfig(minClues = 36, maxClues = 44, maxAttempts = 30)
        Difficulty.MEDIUM -> TierConfig(minClues = 30, maxClues = 36, maxAttempts = 100)
        Difficulty.HARD -> TierConfig(minClues = 24, maxClues = 31, maxAttempts = 120)
    }

    fun generatePuzzle(rawSeed: String): GeneratedPuzzle {
        val parsed = SeedCodec.parseSeed(rawSeed)
            ?: throw IllegalArgumentException("Invalid seed format: '$rawSeed'")

        val prng = SplitMix64(SeedCodec.hashToSeed(parsed.canonical))
        val config = configFor(parsed.difficulty)
        val order = IntArray(41) { it } // Indices 0..40 paired with 80 - i for 180-degree symmetry.

        var bestPuzzle: GeneratedPuzzle? = null
        var bestScore = Int.MIN_VALUE

        for (attempt in 0 until config.maxAttempts) {
            val solution = SudokuSolver.solveFirst(IntArray(BoardGeometry.CELL_COUNT), prng) ?: continue
            val givens = solution.copyOf()
            var clueCount = BoardGeometry.CELL_COUNT

            // Easy targets a varied clue count inside its band; Medium/Hard carve down toward minClues
            // and grade each unique board inside the band so exact tier hits arrive quickly.
            val targetClues = if (parsed.difficulty == Difficulty.EASY) {
                config.minClues + prng.nextInt(config.maxClues - config.minClues + 1)
            } else {
                config.minClues
            }
            prng.shuffle(order)

            var lastGradedClues = -1
            fun evaluateCurrent(): GeneratedPuzzle? {
                if (clueCount !in config.minClues..config.maxClues || clueCount == lastGradedClues) return null
                lastGradedClues = clueCount
                val grade = LogicalSolver.grade(givens)
                val snapshot = GeneratedPuzzle(
                    seed = parsed.canonical,
                    difficulty = parsed.difficulty,
                    givens = givens.copyOf(),
                    solution = solution,
                )
                if (grade.solved && grade.difficulty == parsed.difficulty) {
                    return snapshot
                }
                val score = scoreCandidate(parsed.difficulty, grade, clueCount, config)
                if (score > bestScore) {
                    bestScore = score
                    bestPuzzle = snapshot
                }
                return null
            }

            for (i in order.indices) {
                if (clueCount <= targetClues) break
                val a = order[i]
                val b = (BoardGeometry.CELL_COUNT - 1) - a
                if (givens[a] == 0) continue

                val savedA = givens[a]
                val savedB = givens[b]
                if (a == b) {
                    givens[a] = 0
                    if (SudokuSolver.countSolutions(givens, 2) == 1) {
                        clueCount -= 1
                    } else {
                        givens[a] = savedA
                        continue
                    }
                } else {
                    if (clueCount - 2 < config.minClues) continue
                    givens[a] = 0
                    givens[b] = 0
                    if (SudokuSolver.countSolutions(givens, 2) == 1) {
                        clueCount -= 2
                    } else {
                        givens[a] = savedA
                        givens[b] = savedB
                        continue
                    }
                }

                if (parsed.difficulty != Difficulty.EASY) {
                    evaluateCurrent()?.let { return it }
                }
            }

            // Polish with single-cell removal if symmetric carving stopped above targetClues.
            if (clueCount > targetClues && (parsed.difficulty != Difficulty.EASY || clueCount > config.maxClues)) {
                val singles = IntArray(BoardGeometry.CELL_COUNT) { it }
                prng.shuffle(singles)
                for (i in singles.indices) {
                    if (clueCount <= targetClues) break
                    val idx = singles[i]
                    if (givens[idx] == 0) continue
                    val saved = givens[idx]
                    givens[idx] = 0
                    if (SudokuSolver.countSolutions(givens, 2) == 1) {
                        clueCount -= 1
                        if (parsed.difficulty != Difficulty.EASY) {
                            evaluateCurrent()?.let { return it }
                        }
                    } else {
                        givens[idx] = saved
                    }
                }
            }

            evaluateCurrent()?.let { return it }
        }

        return bestPuzzle
            ?: throw IllegalStateException("Failed to generate puzzle for seed ${parsed.canonical}")
    }

    fun generateNewPuzzle(
        difficulty: Difficulty,
        seenSeeds: Set<String>,
        entropy: ULong,
    ): GeneratedPuzzle {
        val prng = SplitMix64(entropy)
        var lastCandidate: String? = null

        repeat(MAX_NEW_SEED_ATTEMPTS) {
            val seed = SeedCodec.generateCandidateSeed(difficulty, prng)
            lastCandidate = seed
            if (seed !in seenSeeds) {
                return generatePuzzle(seed)
            }
        }

        // Deterministic fallback if all draws collided with seenSeeds.
        return generatePuzzle(lastCandidate ?: SeedCodec.generateCandidateSeed(difficulty, prng))
    }

    private fun scoreCandidate(
        target: Difficulty,
        grade: GradeResult,
        clueCount: Int,
        config: TierConfig,
    ): Int {
        var score = 0
        if (grade.solved && grade.difficulty == target) {
            score += 10_000
        } else if (target == Difficulty.HARD && !grade.solved) {
            // Unique puzzle requiring techniques beyond X-Wing is still a genuine Hard board.
            score += 8_000
        } else if (grade.solved && grade.difficulty != null) {
            val distance = kotlin.math.abs(grade.difficulty.ordinal - target.ordinal)
            score += (3 - distance) * 1_000
            if (grade.maxTechnique != null) {
                score += grade.maxTechnique.ordinal * 25
            }
        }

        val midClues = (config.minClues + config.maxClues) / 2
        if (clueCount in config.minClues..config.maxClues) {
            score += 500
        }
        score -= kotlin.math.abs(clueCount - midClues) * 10
        return score
    }
}
