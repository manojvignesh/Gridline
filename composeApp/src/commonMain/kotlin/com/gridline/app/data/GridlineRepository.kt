package com.gridline.app.data

import com.gridline.app.domain.ActiveGame
import com.gridline.app.domain.CompletedPuzzle
import com.gridline.app.domain.Settings
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.SeedCodec
import com.gridline.app.platform.KeyValueStorage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class GridlineRepository(private val storage: KeyValueStorage) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadSettings(): Settings {
        val raw = storage.read(SETTINGS_KEY) ?: return Settings()
        if (raw.isBlank()) return Settings()
        return decodeOrDefault(raw, Settings())
    }

    fun saveSettings(settings: Settings) {
        storage.write(SETTINGS_KEY, json.encodeToString(settings))
    }

    fun loadActiveGame(): ActiveGame? {
        val raw = storage.read(ACTIVE_GAME_KEY) ?: return null
        if (raw.isBlank()) return null
        val decoded = decodeOrDefault<ActiveGame?>(raw, null) ?: return null
        return if (isValidActiveGame(decoded)) decoded else null
    }

    fun saveActiveGame(activeGame: ActiveGame) {
        storage.write(ACTIVE_GAME_KEY, json.encodeToString(activeGame))
    }

    fun clearActiveGame() {
        storage.delete(ACTIVE_GAME_KEY)
    }

    fun loadHistory(): List<CompletedPuzzle> {
        val raw = storage.read(HISTORY_KEY) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return decodeOrDefault(raw, emptyList())
    }

    fun saveHistory(history: List<CompletedPuzzle>) {
        storage.write(HISTORY_KEY, json.encodeToString(history))
    }

    fun loadSeenSeeds(): Set<String> {
        val raw = storage.read(SEEN_SEEDS_KEY) ?: return emptySet()
        if (raw.isBlank()) return emptySet()
        return decodeOrDefault(raw, emptySet())
    }

    fun saveSeenSeeds(seeds: Set<String>) {
        storage.write(SEEN_SEEDS_KEY, json.encodeToString(seeds))
    }

    private inline fun <reified T> decodeOrDefault(raw: String, fallback: T): T = try {
        json.decodeFromString<T>(raw)
    } catch (_: SerializationException) {
        fallback
    } catch (_: IllegalArgumentException) {
        fallback
    }

    private fun isValidActiveGame(active: ActiveGame): Boolean =
        SeedCodec.parseSeed(active.seed) != null &&
            active.userEntries.size == BoardGeometry.CELL_COUNT &&
            active.candidates.size == BoardGeometry.CELL_COUNT &&
            active.errorFlags.size == BoardGeometry.CELL_COUNT &&
            (active.autoCandidateExcluded.isEmpty() || active.autoCandidateExcluded.size == BoardGeometry.CELL_COUNT) &&
            active.elapsedSeconds >= 0 &&
            active.hintsUsed >= 0 &&
            active.mistakesCount >= 0 &&
            (active.selectedIndex == null || active.selectedIndex in 0 until BoardGeometry.CELL_COUNT) &&
            (active.hintCellIndex == null || active.hintCellIndex in 0 until BoardGeometry.CELL_COUNT)

    companion object {
        const val SETTINGS_KEY = "settings.json"
        const val ACTIVE_GAME_KEY = "active_game.json"
        const val HISTORY_KEY = "history.json"
        const val SEEN_SEEDS_KEY = "seen_seeds.json"
    }
}
