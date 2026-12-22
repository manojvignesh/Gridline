package com.gridline.app.engine

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class PuzzleGeneratorTest {
    private fun IntArray.toDigitsString(): String =
        CharArray(size) { ('0' + this[it]) }.concatToString()

    @Test
    fun generatePuzzle_isDeterministicAcrossRepeatedCalls() {
        listOf("E-4M9K2P", "M-8Q3X7T", "H-7K2M9Q").forEach { seed ->
            val a = PuzzleGenerator.generatePuzzle(seed)
            val b = PuzzleGenerator.generatePuzzle(seed)
            assertEquals(a.seed, b.seed)
            assertEquals(a.difficulty, b.difficulty)
            assertContentEquals(a.givens, b.givens)
            assertContentEquals(a.solution, b.solution)
        }
    }

    @Test
    fun generatePuzzle_normalizesSeedAndRejectsMalformed() {
        val normalized = PuzzleGenerator.generatePuzzle("  h-7k2m9q \n")
        val canonical = PuzzleGenerator.generatePuzzle("H-7K2M9Q")
        assertEquals("H-7K2M9Q", normalized.seed)
        assertEquals(Difficulty.HARD, normalized.difficulty)
        assertContentEquals(canonical.givens, normalized.givens)
        assertContentEquals(canonical.solution, normalized.solution)

        assertFailsWith<IllegalArgumentException> {
            PuzzleGenerator.generatePuzzle("X-BAD!")
        }
    }

    @Test
    fun generatePuzzle_uniqueSolutionAndTimingAcrossTenSeedsPerDifficulty() {
        val seedsByTier = mapOf(
            Difficulty.EASY to listOf(
                "E-4M9K2P", "E-2A3B4C", "E-5D6E7F", "E-8G9H2J", "E-3K4M5N",
                "E-6P7Q8R", "E-9S2T3U", "E-4V5W6X", "E-7Y8Z2A", "E-3B4C5D",
            ),
            Difficulty.MEDIUM to listOf(
                "M-8Q3X7T", "M-2A3B4C", "M-5D6E7F", "M-8G9H2J", "M-3K4M5N",
                "M-6P7Q8R", "M-9S2T3U", "M-4V5W6X", "M-7Y8Z2A", "M-3B4C5D",
            ),
            Difficulty.HARD to listOf(
                "H-7K2M9Q", "H-2A3B4C", "H-5D6E7F", "H-8G9H2J", "H-3K4M5N",
                "H-6P7Q8R", "H-9S2T3U", "H-4V5W6X", "H-7Y8Z2A", "H-3B4C5D",
            ),
        )

        seedsByTier.forEach { (tier, seeds) ->
            val timesMs = mutableListOf<Long>()
            val clueCounts = mutableListOf<Int>()
            val exactMatches = mutableListOf<Boolean>()
            val maxTechCounts = linkedMapOf<String, Int>()

            seeds.forEach { seed ->
                val start = TimeSource.Monotonic.markNow()
                val puzzle = PuzzleGenerator.generatePuzzle(seed)
                timesMs.add(start.elapsedNow().inWholeMilliseconds)

                assertEquals(tier, puzzle.difficulty)
                assertEquals(seed, puzzle.seed)
                assertEquals(81, puzzle.givens.size)
                assertEquals(81, puzzle.solution.size)
                assertTrue(SudokuSolver.isValidBoard(puzzle.solution), "Invalid solution for $seed")
                assertTrue(puzzle.solution.all { it in 1..9 }, "Incomplete solution for $seed")
                for (i in 0 until 81) {
                    if (puzzle.givens[i] != 0) {
                        assertEquals(puzzle.solution[i], puzzle.givens[i], "Given mismatch at $i for $seed")
                    }
                }
                assertEquals(1, SudokuSolver.countSolutions(puzzle.givens, 2), "Non-unique puzzle for $seed")

                val clues = puzzle.givens.count { it != 0 }
                clueCounts.add(clues)
                val grade = LogicalSolver.grade(puzzle.givens)
                exactMatches.add(grade.solved && grade.difficulty == tier)
                val key = "${grade.difficulty}/${grade.maxTechnique}/solved=${grade.solved}"
                maxTechCounts[key] = (maxTechCounts[key] ?: 0) + 1
            }

            val sortedTimes = timesMs.sorted()
            val median = sortedTimes[sortedTimes.size / 2]
            val avg = timesMs.average()
            val max = sortedTimes.last()
            val minClues = clueCounts.min()
            val maxClues = clueCounts.max()
            val exactCount = exactMatches.count { it }
            println(
                "[TIMING] $tier: median=${median}ms avg=${avg}ms max=${max}ms " +
                    "clues=${minClues}..${maxClues} exact=${exactCount}/${seeds.size} grades=$maxTechCounts",
            )
            assertTrue(median < 250L, "$tier median generation time ${median}ms >= 250ms")
        }
    }

    @Test
    fun generateNewPuzzle_skipsSeenSeeds() {
        val entropy = 123456789UL
        val first = PuzzleGenerator.generateNewPuzzle(Difficulty.EASY, emptySet(), entropy)
        val second = PuzzleGenerator.generateNewPuzzle(Difficulty.EASY, setOf(first.seed), entropy)

        assertFalse(second.seed == first.seed)
        assertEquals(Difficulty.EASY, second.difficulty)
        assertEquals(1, SudokuSolver.countSolutions(second.givens, 2))
    }

    @Test
    fun goldenSeeds_matchFrozenV1Output() {
        val e = PuzzleGenerator.generatePuzzle("E-4M9K2P")
        assertEquals(Difficulty.EASY, e.difficulty)
        assertEquals(
            "000500100900701002126040807602004008040208060700600204304090621200106003001003000",
            e.givens.toDigitsString(),
        )
        assertEquals(
            "437582196985761342126349857612974538543218769798635214354897621279156483861423975",
            e.solution.toDigitsString(),
        )
        assertEquals(GradeResult(true, Technique.NAKED_SINGLE, Difficulty.EASY), LogicalSolver.grade(e.givens))

        val m = PuzzleGenerator.generatePuzzle("M-8Q3X7T")
        assertEquals(Difficulty.MEDIUM, m.difficulty)
        assertEquals(
            "700005840508400000000000029230806015000000000950207068370000000000008604085900007",
            m.givens.toDigitsString(),
        )
        assertEquals(
            "719625843528439176463781529237896415846153792951247368374562981192378654685914237",
            m.solution.toDigitsString(),
        )
        assertEquals(GradeResult(true, Technique.HIDDEN_PAIR, Difficulty.MEDIUM), LogicalSolver.grade(m.givens))

        val h = PuzzleGenerator.generatePuzzle("H-7K2M9Q")
        assertEquals(Difficulty.HARD, h.difficulty)
        assertEquals(
            "010800005700000403000003020000018090090206010080950000060300000209000008500001040",
            h.givens.toDigitsString(),
        )
        assertEquals(
            "913824675752169483846573921327418596495236817681957234164382759239745168578691342",
            h.solution.toDigitsString(),
        )
        assertEquals(GradeResult(true, Technique.HIDDEN_TRIPLE, Difficulty.HARD), LogicalSolver.grade(h.givens))
    }
}
