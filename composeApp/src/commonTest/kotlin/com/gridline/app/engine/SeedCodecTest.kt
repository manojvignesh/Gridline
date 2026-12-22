package com.gridline.app.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeedCodecTest {
    @Test
    fun parseSeed_normalizesWhitespaceAndCase() {
        val parsed = SeedCodec.parseSeed("  m-8q3x7t \n")
        assertEquals(ParsedSeed("M-8Q3X7T", Difficulty.MEDIUM, "8Q3X7T"), parsed)
    }

    @Test
    fun parseSeed_acceptsTabsAndLowercaseAllDifficulties() {
        assertEquals(
            ParsedSeed("E-4M9K2P", Difficulty.EASY, "4M9K2P"),
            SeedCodec.parseSeed("\te-4m9k2p\r\n"),
        )
        assertEquals(
            ParsedSeed("H-7K2M9Q", Difficulty.HARD, "7K2M9Q"),
            SeedCodec.parseSeed(" h-7k2m9q "),
        )
    }

    @Test
    fun parseSeed_acceptsDigitsZeroAndOneForCompatibility() {
        val parsed = SeedCodec.parseSeed("E-01ABCD")
        assertNotNull(parsed)
        assertEquals("E-01ABCD", parsed.canonical)
        assertEquals(Difficulty.EASY, parsed.difficulty)
        assertEquals("01ABCD", parsed.payload)
    }

    @Test
    fun parseSeed_rejectsMalformedSeeds() {
        listOf(
            "",
            "   ",
            "E-123",
            "E-12345",
            "X-ABCDEF",
            "H-7K2M9Q!",
            "H7K2M9Q",
            "E-1234567",
            "E-ABC DEF",
            "E-AB_DEF",
            "E-AB-DEF",
            "m_8q3x7t",
            "E-äbcdef",
            "E-12345i\u00e9",
        ).forEach { raw ->
            assertNull(SeedCodec.parseSeed(raw), "Expected null for '$raw'")
        }
    }

    @Test
    fun hashToSeed_isDeterministicAndVersioned() {
        val a = SeedCodec.hashToSeed("H-7K2M9Q")
        val b = SeedCodec.hashToSeed("H-7K2M9Q")
        assertEquals(a, b)
        assertNotEquals(a, SeedCodec.hashToSeed("M-7K2M9Q"))
        assertNotEquals(a, SeedCodec.hashToSeed("H-7K2M9R"))
    }

    @Test
    fun generateCandidateSeed_usesUnambiguousAlphabet() {
        val prng = SplitMix64(42UL)
        repeat(50) {
            val seed = SeedCodec.generateCandidateSeed(Difficulty.HARD, prng)
            assertTrue(seed.startsWith("H-"))
            assertEquals(8, seed.length)
            assertTrue(seed.drop(2).all { it in SeedCodec.ALPHABET })
            assertTrue(seed.drop(2).none { it in "01IO" })
            assertNotNull(SeedCodec.parseSeed(seed))
        }
    }

    @Test
    fun splitMix64_sameSeedProducesSameSequenceAndValidPermutation() {
        val p1 = SplitMix64(123456UL)
        val p2 = SplitMix64(123456UL)
        repeat(20) {
            assertEquals(p1.nextULong(), p2.nextULong())
        }

        val arr = IntArray(81) { it }
        p1.shuffle(arr)
        assertEquals((0..80).toList(), arr.sorted())
        assertNotEquals((0..80).toList(), arr.toList())
    }

    @Test
    fun splitMix64_nextIntRespectsBounds() {
        val prng = SplitMix64(999UL)
        repeat(100) {
            val v = prng.nextInt(32)
            assertTrue(v in 0 until 32)
        }
        assertEquals(0, prng.nextInt(1))
    }

    @Test
    fun boardGeometry_hasExactPeerAndUnitCounts() {
        assertEquals(81, BoardGeometry.PEERS.size)
        assertEquals(27, BoardGeometry.UNITS.size)
        assertEquals(9, BoardGeometry.ROWS.size)
        assertEquals(9, BoardGeometry.COLS.size)
        assertEquals(9, BoardGeometry.BOXES.size)

        BoardGeometry.PEERS.forEachIndexed { idx, peers ->
            assertEquals(20, peers.size, "Cell $idx should have 20 peers")
            assertFalse(idx in peers, "Cell $idx should not be its own peer")
            assertEquals(20, peers.toSet().size, "Cell $idx peers must be distinct")
        }

        assertEquals(0, BoardGeometry.boxOf(BoardGeometry.indexOf(0, 0)))
        assertEquals(4, BoardGeometry.boxOf(BoardGeometry.indexOf(4, 4)))
        assertEquals(8, BoardGeometry.boxOf(BoardGeometry.indexOf(8, 8)))
        assertEquals(0b11_1111_1110, BoardGeometry.ALL_DIGITS_MASK)
    }
}
