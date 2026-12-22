package com.gridline.app.data

import com.gridline.app.domain.ActiveGame
import com.gridline.app.domain.CompletedPuzzle
import com.gridline.app.domain.InputMode
import com.gridline.app.domain.Settings
import com.gridline.app.domain.ThemeMode
import com.gridline.app.engine.Difficulty
import com.gridline.app.platform.KeyValueStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeStorage : KeyValueStorage {
    private val map = mutableMapOf<String, String>()

    override fun read(key: String): String? = map[key]

    override fun write(key: String, value: String) {
        map[key] = value
    }

    override fun delete(key: String) {
        map.remove(key)
    }

    fun putRaw(key: String, raw: String) {
        map[key] = raw
    }
}

class GridlineRepositoryTest {

    @Test
    fun missingKeys_returnSafeDefaults() {
        val repo = GridlineRepository(FakeStorage())

        assertEquals(Settings(), repo.loadSettings())
        assertNull(repo.loadActiveGame())
        assertEquals(emptyList(), repo.loadHistory())
        assertEquals(emptySet(), repo.loadSeenSeeds())
    }

    @Test
    fun roundTripsAllFourJsonStores() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)

        val settings = Settings(
            highlightRow = false,
            highlightColumn = true,
            highlightBox = false,
            highlightIdentical = true,
            autoCheck = true,
            autoCandidates = true,
            showRemainingCounts = false,
            soundOnCompletion = false,
            hapticFeedback = true,
            themeMode = ThemeMode.DARK,
        )
        repo.saveSettings(settings)
        assertEquals(settings, repo.loadSettings())

        val activeGame = ActiveGame(
            seed = "M-8Q3X7T",
            difficulty = Difficulty.MEDIUM,
            userEntries = List(81) { if (it == 1) 4 else 0 },
            candidates = List(81) { if (it == 2) 0b1010 else 0 },
            errorFlags = List(81) { it == 1 },
            elapsedSeconds = 187,
            hintsUsed = 2,
            mistakesCount = 1,
            selectedIndex = 1,
            inputMode = InputMode.CANDIDATE,
            hintCellIndex = 5,
            updatedAtEpochMs = 1_766_400_000_000L,
            autoCandidateExcluded = List(81) { if (it == 4) 0b100 else 0 },
        )
        repo.saveActiveGame(activeGame)
        assertEquals(activeGame, repo.loadActiveGame())

        repo.clearActiveGame()
        assertNull(repo.loadActiveGame())

        val history = listOf(
            CompletedPuzzle(
                id = "c-1",
                seed = "E-4M9K2P",
                difficulty = Difficulty.EASY,
                elapsedSeconds = 215,
                completedAtEpochMs = 1_766_400_100_000L,
                hintsUsed = 0,
                mistakesCount = 0,
                isReplay = false,
            ),
            CompletedPuzzle(
                id = "c-2",
                seed = "E-4M9K2P",
                difficulty = Difficulty.EASY,
                elapsedSeconds = 178,
                completedAtEpochMs = 1_766_400_200_000L,
                hintsUsed = 1,
                mistakesCount = 2,
                isReplay = true,
            ),
        )
        repo.saveHistory(history)
        assertEquals(history, repo.loadHistory())

        val seenSeeds = setOf("E-4M9K2P", "M-8Q3X7T", "H-7K2M9Q")
        repo.saveSeenSeeds(seenSeeds)
        assertEquals(seenSeeds, repo.loadSeenSeeds())
    }

    @Test
    fun corruptAndTruncatedJson_recoversSafelyToDefaults() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)

        val corruptPayloads = listOf(
            "",
            "{truncated",
            "null",
            "{\"themeMode\":\"UNKNOWN_MODE\"}",
            "[{\"id\":\"broken\"",
            "12345",
        )

        for (raw in corruptPayloads) {
            storage.putRaw(GridlineRepository.SETTINGS_KEY, raw)
            storage.putRaw(GridlineRepository.ACTIVE_GAME_KEY, raw)
            storage.putRaw(GridlineRepository.HISTORY_KEY, raw)
            storage.putRaw(GridlineRepository.SEEN_SEEDS_KEY, raw)

            assertEquals(Settings(), repo.loadSettings(), "Failed settings fallback for: $raw")
            assertNull(repo.loadActiveGame(), "Failed activeGame fallback for: $raw")
            assertTrue(repo.loadHistory().isEmpty(), "Failed history fallback for: $raw")
            assertTrue(repo.loadSeenSeeds().isEmpty(), "Failed seenSeeds fallback for: $raw")
        }
    }

    @Test
    fun activeGameWithWrongBoardSizeOrInvalidSeed_returnsNull() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)

        val shortBoard = ActiveGame(
            seed = "E-4M9K2P",
            difficulty = Difficulty.EASY,
            userEntries = listOf(1, 2, 3),
            candidates = listOf(0, 0, 0),
            errorFlags = listOf(false, false, false),
            elapsedSeconds = 10,
            hintsUsed = 0,
            mistakesCount = 0,
            selectedIndex = 0,
            inputMode = InputMode.NORMAL,
            hintCellIndex = null,
            updatedAtEpochMs = 100L,
        )
        repo.saveActiveGame(shortBoard)
        assertNull(repo.loadActiveGame())

        val badSeed = ActiveGame(
            seed = "BAD-SEED",
            difficulty = Difficulty.EASY,
            userEntries = List(81) { 0 },
            candidates = List(81) { 0 },
            errorFlags = List(81) { false },
            elapsedSeconds = 10,
            hintsUsed = 0,
            mistakesCount = 0,
            selectedIndex = 0,
            inputMode = InputMode.NORMAL,
            hintCellIndex = null,
            updatedAtEpochMs = 100L,
        )
        repo.saveActiveGame(badSeed)
        assertNull(repo.loadActiveGame())

        val badExcludedSize = ActiveGame(
            seed = "E-4M9K2P",
            difficulty = Difficulty.EASY,
            userEntries = List(81) { 0 },
            candidates = List(81) { 0 },
            errorFlags = List(81) { false },
            elapsedSeconds = 10,
            hintsUsed = 0,
            mistakesCount = 0,
            selectedIndex = 0,
            inputMode = InputMode.NORMAL,
            hintCellIndex = null,
            updatedAtEpochMs = 100L,
            autoCandidateExcluded = listOf(1, 2, 3),
        )
        repo.saveActiveGame(badExcludedSize)
        assertNull(repo.loadActiveGame())
    }

    @Test
    fun legacySettingsWithAutoRemoveCandidates_decodesCleanly() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)
        storage.putRaw(
            GridlineRepository.SETTINGS_KEY,
            """{"highlightRow":false,"autoCheck":true,"autoRemoveCandidates":true,"themeMode":"DARK"}""",
        )

        val decoded = repo.loadSettings()
        assertEquals(false, decoded.highlightRow)
        assertEquals(true, decoded.autoCheck)
        assertEquals(false, decoded.autoCandidates)
        assertEquals(true, decoded.showRemainingCounts)
        assertEquals(ThemeMode.DARK, decoded.themeMode)
        assertEquals(true, decoded.highlightColumn)
    }

    @Test
    fun legacySettingsWithoutShowRemainingCounts_defaultsToTrueAndRoundTripsFalse() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)
        storage.putRaw(
            GridlineRepository.SETTINGS_KEY,
            """{"highlightRow":true,"autoCheck":false,"autoCandidates":true,"themeMode":"LIGHT"}""",
        )

        val decoded = repo.loadSettings()
        assertEquals(true, decoded.showRemainingCounts)

        val disabled = decoded.copy(showRemainingCounts = false)
        repo.saveSettings(disabled)
        assertEquals(false, repo.loadSettings().showRemainingCounts)
    }

    @Test
    fun legacyActiveGameWithAutoCandidatesKey_decodesSafelyWithoutDataLoss() {
        val storage = FakeStorage()
        val repo = GridlineRepository(storage)
        val entries = MutableList(81) { if (it == 3) 7 else 0 }.joinToString(",")
        val cands = MutableList(81) { if (it == 4) 0b101 else 0 }.joinToString(",")
        val falses = List(81) { false }.joinToString(",")
        val excluded = MutableList(81) { if (it == 5) 0b10 else 0 }.joinToString(",")
        storage.putRaw(
            GridlineRepository.ACTIVE_GAME_KEY,
            """{"seed":"E-4M9K2P","difficulty":"EASY","userEntries":[$entries],"candidates":[$cands],"errorFlags":[$falses],"elapsedSeconds":42,"hintsUsed":1,"mistakesCount":0,"selectedIndex":3,"inputMode":"CANDIDATE","hintCellIndex":null,"updatedAtEpochMs":1000,"autoCandidates":true,"autoCandidateExcluded":[$excluded]}""",
        )

        val decoded = repo.loadActiveGame()
        assertEquals("E-4M9K2P", decoded?.seed)
        assertEquals(7, decoded?.userEntries?.get(3))
        assertEquals(0b101, decoded?.candidates?.get(4))
        assertEquals(0b10, decoded?.autoCandidateExcluded?.get(5))
        assertEquals(42, decoded?.elapsedSeconds)
        assertEquals(1, decoded?.hintsUsed)
        assertEquals(InputMode.CANDIDATE, decoded?.inputMode)
    }
}
