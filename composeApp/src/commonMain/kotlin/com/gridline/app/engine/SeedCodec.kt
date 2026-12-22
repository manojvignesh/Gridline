package com.gridline.app.engine

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val prefix: Char, val label: String) {
    EASY('E', "Easy"),
    MEDIUM('M', "Medium"),
    HARD('H', "Hard"),
}

data class ParsedSeed(
    val canonical: String,
    val difficulty: Difficulty,
    val payload: String,
)

object SeedCodec {
    const val VERSION = "v1"
    const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val PAYLOAD_LENGTH = 6
    private const val FNV_OFFSET_BASIS = 0xCBF29CE484222325UL
    private const val FNV_PRIME = 0x100000001B3UL

    fun parseSeed(raw: String): ParsedSeed? {
        val trimmed = raw.trim()
        if (trimmed.length != PAYLOAD_LENGTH + 2 || trimmed[1] != '-') return null

        val canonical = buildString(trimmed.length) {
            for (i in trimmed.indices) {
                val ch = trimmed[i]
                append(if (ch in 'a'..'z') (ch - 32) else ch)
            }
        }

        val difficulty = when (canonical[0]) {
            Difficulty.EASY.prefix -> Difficulty.EASY
            Difficulty.MEDIUM.prefix -> Difficulty.MEDIUM
            Difficulty.HARD.prefix -> Difficulty.HARD
            else -> return null
        }

        val payload = canonical.substring(2)
        for (i in payload.indices) {
            val ch = payload[i]
            val valid = ch in 'A'..'Z' || ch in '0'..'9'
            if (!valid) return null
        }

        return ParsedSeed(
            canonical = canonical,
            difficulty = difficulty,
            payload = payload,
        )
    }

    /**
     * FNV-1a 64-bit hash over `"v1:<canonicalSeed>"` ASCII bytes.
     */
    fun hashToSeed(canonicalSeed: String): ULong {
        val input = "$VERSION:$canonicalSeed"
        var hash = FNV_OFFSET_BASIS
        for (i in input.indices) {
            hash = hash xor input[i].code.toULong()
            hash *= FNV_PRIME
        }
        return hash
    }

    fun generateCandidateSeed(difficulty: Difficulty, prng: SplitMix64): String {
        val chars = CharArray(PAYLOAD_LENGTH + 2)
        chars[0] = difficulty.prefix
        chars[1] = '-'
        for (i in 0 until PAYLOAD_LENGTH) {
            chars[i + 2] = ALPHABET[prng.nextInt(ALPHABET.length)]
        }
        return chars.concatToString()
    }
}
