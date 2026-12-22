package com.gridline.app.domain

import androidx.compose.runtime.Immutable
import com.gridline.app.engine.Difficulty
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class InputMode {
    NORMAL,
    CANDIDATE,
}

@Serializable
enum class CheckScope {
    CELL,
    ROW,
    COLUMN,
    BOX,
}

@Serializable
enum class AppRoute {
    HOME,
    GAME,
    STATS,
    SETTINGS,
}

@Immutable
@Serializable
data class Settings(
    val highlightRow: Boolean = true,
    val highlightColumn: Boolean = true,
    val highlightBox: Boolean = true,
    val highlightIdentical: Boolean = true,
    val autoCheck: Boolean = false,
    val autoCandidates: Boolean = false,
    val showRemainingCounts: Boolean = true,
    val soundOnCompletion: Boolean = true,
    val hapticFeedback: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@Immutable
@Serializable
data class ActiveGame(
    val seed: String,
    val difficulty: Difficulty,
    val userEntries: List<Int>,
    val candidates: List<Int>,
    val errorFlags: List<Boolean>,
    val elapsedSeconds: Int,
    val hintsUsed: Int,
    val mistakesCount: Int,
    val selectedIndex: Int?,
    val inputMode: InputMode,
    val hintCellIndex: Int?,
    val updatedAtEpochMs: Long,
    val autoCandidateExcluded: List<Int> = emptyList(),
)

@Immutable
@Serializable
data class CompletedPuzzle(
    val id: String,
    val seed: String,
    val difficulty: Difficulty,
    val elapsedSeconds: Int,
    val completedAtEpochMs: Long,
    val hintsUsed: Int,
    val mistakesCount: Int,
    val isReplay: Boolean,
)

@Immutable
@Serializable
data class DifficultyStats(
    val completedCount: Int,
    val bestSeconds: Int?,
    val averageSeconds: Int?,
)
