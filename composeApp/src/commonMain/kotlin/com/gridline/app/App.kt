package com.gridline.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.gridline.app.data.GridlineRepository
import com.gridline.app.domain.ActiveGame
import com.gridline.app.domain.AppRoute
import com.gridline.app.domain.GameReducer
import com.gridline.app.domain.GameUiState
import com.gridline.app.domain.ThemeMode
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.Difficulty
import com.gridline.app.engine.PuzzleGenerator
import com.gridline.app.platform.KeyValueStorage
import com.gridline.app.platform.PlatformSharer
import com.gridline.app.platform.PlatformSoundPlayer
import com.gridline.app.theme.GridlineTheme
import com.gridline.app.ui.game.GameScreen
import com.gridline.app.ui.home.HomeScreen
import com.gridline.app.ui.home.PendingStartAction
import com.gridline.app.ui.settings.SettingsScreen
import com.gridline.app.ui.stats.StatsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GridlineApp(
    storage: KeyValueStorage,
    sharer: PlatformSharer,
    soundPlayer: PlatformSoundPlayer,
    currentTimeEpochMs: () -> Long,
    onRegisterBackgroundHook: ((() -> Unit) -> Unit) = {},
    onRegisterBackHandler: ((() -> Boolean) -> Unit) = {},
    onDarkThemeChanged: (Boolean) -> Unit = {},
) {
    val repository = remember(storage) { GridlineRepository(storage) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var history by remember { mutableStateOf(repository.loadHistory()) }
    var seenSeeds by remember { mutableStateOf(repository.loadSeenSeeds()) }
    var activeGame by remember { mutableStateOf(repository.loadActiveGame()) }

    var route by remember { mutableStateOf(AppRoute.HOME) }
    var settingsReturnRoute by remember { mutableStateOf(AppRoute.HOME) }
    var gameState by remember { mutableStateOf<GameUiState?>(null) }

    var showCheckDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var pendingReplaceAction by remember { mutableStateOf<PendingStartAction?>(null) }
    var lastHandledCompletionId by remember { mutableStateOf<String?>(null) }
    var idCounter by remember { mutableLongStateOf(0L) }

    // Cache givens count off the main thread per seed so Home resume card never blocks UI or regenerates per tick.
    var cachedActiveSeed by remember { mutableStateOf<String?>(null) }
    var cachedActiveGivens by remember { mutableStateOf<IntArray?>(null) }
    val activeSeedForCache = activeGame?.seed
    LaunchedEffect(activeSeedForCache, gameState?.seed) {
        if (activeSeedForCache == null) {
            cachedActiveSeed = null
            cachedActiveGivens = null
            return@LaunchedEffect
        }
        val inMemory = gameState
        if (inMemory != null && inMemory.seed == activeSeedForCache) {
            cachedActiveSeed = activeSeedForCache
            cachedActiveGivens = inMemory.givens.toIntArray()
            return@LaunchedEffect
        }
        if (cachedActiveSeed != activeSeedForCache || cachedActiveGivens == null) {
            val givens = withContext(Dispatchers.Default) {
                PuzzleGenerator.generatePuzzle(activeSeedForCache).givens
            }
            cachedActiveSeed = activeSeedForCache
            cachedActiveGivens = givens
        }
    }
    val activeGameFilledCount = remember(activeGame, cachedActiveSeed, cachedActiveGivens) {
        val active = activeGame ?: return@remember 0
        val givens = if (cachedActiveSeed == active.seed) cachedActiveGivens else null
        var count = 0
        for (i in 0 until BoardGeometry.CELL_COUNT) {
            if ((givens != null && givens[i] != 0) || active.userEntries[i] != 0) count++
        }
        count
    }

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    SideEffect {
        onDarkThemeChanged(darkTheme)
    }

    fun updateSettings(next: com.gridline.app.domain.Settings) {
        val prev = settings
        settings = next
        repository.saveSettings(next)
        gameState = gameState?.let { GameReducer.applySettingsChange(it, prev, next) }
    }

    fun persistActiveSnapshot(state: GameUiState) {
        if (state.completion == null) {
            val snapshot = state.toActiveGame(currentTimeEpochMs())
            activeGame = snapshot
            repository.saveActiveGame(snapshot)
        }
    }

    fun startNewPuzzle(difficulty: Difficulty) {
        if (isGenerating) return
        val currentSeen = seenSeeds
        val entropy = currentTimeEpochMs().toULong() xor
            ((++idCounter).toULong() * 0x9E3779B97F4A7C15UL)
        isGenerating = true
        showCheckDialog = false
        showShareDialog = false
        scope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                PuzzleGenerator.generateNewPuzzle(difficulty, currentSeen, entropy)
            }
            val updatedSeen = seenSeeds + puzzle.seed
            seenSeeds = updatedSeen
            repository.saveSeenSeeds(updatedSeen)

            val fresh = GameReducer.startNew(puzzle)
            gameState = fresh
            persistActiveSnapshot(fresh)
            route = AppRoute.GAME
            isGenerating = false
        }
    }

    fun startSeedPuzzle(canonicalSeed: String) {
        if (isGenerating) return
        isGenerating = true
        showCheckDialog = false
        showShareDialog = false
        scope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                PuzzleGenerator.generatePuzzle(canonicalSeed)
            }
            val updatedSeen = seenSeeds + puzzle.seed
            seenSeeds = updatedSeen
            repository.saveSeenSeeds(updatedSeen)

            val fresh = GameReducer.startNew(puzzle)
            gameState = fresh
            persistActiveSnapshot(fresh)
            route = AppRoute.GAME
            isGenerating = false
        }
    }

    fun continueActiveGame() {
        val active = activeGame ?: return
        val current = gameState
        if (current != null && current.seed == active.seed && current.completion == null) {
            gameState = GameReducer.setManualPaused(current, false)
            route = AppRoute.GAME
            return
        }
        if (isGenerating) return
        isGenerating = true
        scope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                PuzzleGenerator.generatePuzzle(active.seed)
            }
            val restored = GameReducer.restore(
                puzzle = puzzle,
                active = active,
                startBackgroundPaused = false,
            )
            gameState = restored
            route = AppRoute.GAME
            isGenerating = false
        }
    }

    fun sharePuzzle(seed: String, difficulty: Difficulty) {
        sharer.shareText(
            text = "Try this ${difficulty.label} Gridline Sudoku puzzle: $seed",
            title = "Share Gridline Puzzle",
        )
    }

    fun setShareDialogOpen(open: Boolean) {
        showShareDialog = open
        gameState = gameState?.let { GameReducer.setModalPaused(it, open || showCheckDialog) }
    }

    fun setCheckDialogOpen(open: Boolean) {
        showCheckDialog = open
        gameState = gameState?.let { GameReducer.setModalPaused(it, open || showShareDialog) }
    }

    fun navigateToSettings(from: AppRoute) {
        settingsReturnRoute = from
        if (from == AppRoute.GAME) {
            gameState = gameState?.let { GameReducer.setSettingsPaused(it, true) }
        }
        route = AppRoute.SETTINGS
    }

    fun navigateBackFromSettings() {
        val target = settingsReturnRoute
        if (target == AppRoute.GAME) {
            gameState = gameState?.let { GameReducer.setSettingsPaused(it, false) }
        }
        route = target
    }

    fun navigateHomeFromGame() {
        showCheckDialog = false
        showShareDialog = false
        val current = gameState
        if (current != null && current.completion == null) {
            val paused = GameReducer.setModalPaused(current, false)
            persistActiveSnapshot(paused)
            gameState = paused
        } else {
            gameState = null
        }
        route = AppRoute.HOME
    }

    // Register background pause + immediate persistence hook (onPause/onStop on Android).
    // Also keeps callbacks fresh without stale closure state.
    val currentRouteState = rememberUpdatedState(route)
    val currentGameState = rememberUpdatedState(gameState)
    val currentShowShare = rememberUpdatedState(showShareDialog)
    val currentShowCheck = rememberUpdatedState(showCheckDialog)
    val currentSettingsReturn = rememberUpdatedState(settingsReturnRoute)

    DisposableEffect(Unit) {
        onRegisterBackgroundHook {
            val current = currentGameState.value
            if (current != null && current.completion == null && currentRouteState.value == AppRoute.GAME) {
                val paused = GameReducer.onBackground(current)
                gameState = paused
                val snapshot = paused.toActiveGame(currentTimeEpochMs())
                activeGame = snapshot
                repository.saveActiveGame(snapshot)
            } else if (current != null && current.completion == null) {
                val snapshot = current.toActiveGame(currentTimeEpochMs())
                activeGame = snapshot
                repository.saveActiveGame(snapshot)
            }
        }
        onRegisterBackHandler {
            when (currentRouteState.value) {
                AppRoute.SETTINGS -> {
                    val target = currentSettingsReturn.value
                    if (target == AppRoute.GAME) {
                        gameState = currentGameState.value?.let { GameReducer.setSettingsPaused(it, false) }
                    }
                    route = target
                    true
                }
                AppRoute.STATS -> {
                    route = AppRoute.HOME
                    true
                }
                AppRoute.GAME -> {
                    when {
                        currentShowShare.value -> {
                            showShareDialog = false
                            gameState = currentGameState.value?.let {
                                GameReducer.setModalPaused(it, currentShowCheck.value)
                            }
                            true
                        }
                        currentShowCheck.value -> {
                            showCheckDialog = false
                            gameState = currentGameState.value?.let {
                                GameReducer.setModalPaused(it, currentShowShare.value)
                            }
                            true
                        }
                        else -> {
                            showCheckDialog = false
                            showShareDialog = false
                            val current = currentGameState.value
                            if (current != null && current.completion == null) {
                                val paused = GameReducer.setModalPaused(current, false)
                                val snapshot = paused.toActiveGame(currentTimeEpochMs())
                                activeGame = snapshot
                                repository.saveActiveGame(snapshot)
                                gameState = paused
                            } else {
                                gameState = null
                            }
                            route = AppRoute.HOME
                            true
                        }
                    }
                }
                AppRoute.HOME -> false
            }
        }
        onDispose {}
    }

    // 1-second timer coroutine gated strictly on isTimerRunning (and only while on GAME route).
    val timerRunning = route == AppRoute.GAME && gameState?.isTimerRunning == true
    val activeSeed = gameState?.seed
    LaunchedEffect(timerRunning, activeSeed) {
        if (!timerRunning) return@LaunchedEffect
        while (isActive) {
            delay(1000L)
            gameState = gameState?.let(GameReducer::tickSecond)
        }
    }

    // Avoid Dispatchers.IO inside commonMain if building for non-JVM targets later.
    LaunchedEffect(gameState) {
        val current = gameState ?: return@LaunchedEffect
        val completion = current.completion
        if (completion != null) {
            if (lastHandledCompletionId != completion.record.id) {
                lastHandledCompletionId = completion.record.id
                val updatedHistory = listOf(completion.record) + history
                history = updatedHistory
                activeGame = null
                withContext(Dispatchers.Default) {
                    repository.saveHistory(updatedHistory)
                    repository.clearActiveGame()
                }
                if (settings.soundOnCompletion) {
                    soundPlayer.playCompletionChime()
                }
                if (settings.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        } else {
            val snapshot = current.toActiveGame(currentTimeEpochMs())
            activeGame = snapshot
            withContext(Dispatchers.Default) {
                repository.saveActiveGame(snapshot)
            }
        }
    }

    GridlineTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars),
            ) {
                when (route) {
                    AppRoute.HOME -> HomeScreen(
                        activeGame = activeGame,
                        activeGameFilledCount = activeGameFilledCount,
                        history = history,
                        isGenerating = isGenerating,
                        pendingReplaceAction = pendingReplaceAction,
                        onContinueGame = ::continueActiveGame,
                        onRequestNewDifficulty = { difficulty ->
                            if (activeGame != null) {
                                pendingReplaceAction = PendingStartAction.NewDifficulty(difficulty)
                            } else {
                                startNewPuzzle(difficulty)
                            }
                        },
                        onRequestLoadSeed = { canonical ->
                            if (activeGame != null) {
                                pendingReplaceAction = PendingStartAction.LoadSeed(canonical)
                            } else {
                                startSeedPuzzle(canonical)
                            }
                        },
                        onConfirmReplace = {
                            val pending = pendingReplaceAction
                            pendingReplaceAction = null
                            when (pending) {
                                is PendingStartAction.NewDifficulty -> startNewPuzzle(pending.difficulty)
                                is PendingStartAction.LoadSeed -> startSeedPuzzle(pending.canonicalSeed)
                                null -> Unit
                            }
                        },
                        onDismissReplace = { pendingReplaceAction = null },
                        onOpenStats = { route = AppRoute.STATS },
                        onOpenSettings = { navigateToSettings(AppRoute.HOME) },
                    )

                    AppRoute.GAME -> {
                        val current = gameState
                        if (current != null) {
                            GameScreen(
                                state = current,
                                settings = settings,
                                showCheckDialog = showCheckDialog,
                                showShareDialog = showShareDialog,
                                onBack = ::navigateHomeFromGame,
                                onOpenSettings = { navigateToSettings(AppRoute.GAME) },
                                onOpenShare = { setShareDialogOpen(true) },
                                onDismissShare = { setShareDialogOpen(false) },
                                onOpenCheck = { setCheckDialogOpen(true) },
                                onDismissCheck = { setCheckDialogOpen(false) },
                                onPauseToggle = {
                                    if (settings.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    gameState = GameReducer.setManualPaused(current, !current.manualPaused)
                                },
                                onResumeFromPause = {
                                    gameState = GameReducer.setManualPaused(current, false)
                                },
                                onCellClick = { idx ->
                                    gameState = GameReducer.selectCell(current, idx)
                                },
                                onDigitClick = { digit ->
                                    if (settings.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    val next = GameReducer.enterDigit(
                                        state = current,
                                        digit = digit,
                                        settings = settings,
                                        history = history,
                                        nowMs = currentTimeEpochMs(),
                                        nextId = {
                                            "${currentTimeEpochMs()}-${++idCounter}"
                                        },
                                    )
                                    gameState = next
                                },
                                onModeChange = { mode ->
                                    gameState = GameReducer.setInputMode(current, mode)
                                },
                                onAutoCandidatesChange = { enabled ->
                                    gameState = GameReducer.setAutoCandidates(current, enabled)
                                },
                                onUndo = {
                                    gameState = GameReducer.undo(current)
                                },
                                onRedo = {
                                    gameState = GameReducer.redo(current)
                                },
                                onErase = {
                                    gameState = GameReducer.erase(current)
                                },
                                onHint = {
                                    gameState = GameReducer.requestHint(current)
                                },
                                onManualCheck = { checkScope ->
                                    gameState = GameReducer.manualCheck(current, checkScope)
                                },
                                onDismissBanner = {
                                    gameState = GameReducer.dismissBanner(current)
                                },
                                onDismissToast = {
                                    gameState = GameReducer.dismissToast(current)
                                },
                                onShareSeed = ::sharePuzzle,
                                onNewPuzzleSameDifficulty = {
                                    startNewPuzzle(current.difficulty)
                                },
                            )
                        }
                    }

                    AppRoute.STATS -> StatsScreen(
                        history = history,
                        onBack = { route = AppRoute.HOME },
                        onShareSeed = ::sharePuzzle,
                        onPlaySeedAgain = { canonical ->
                            if (activeGame != null) {
                                pendingReplaceAction = PendingStartAction.LoadSeed(canonical)
                                route = AppRoute.HOME
                            } else {
                                startSeedPuzzle(canonical)
                            }
                        },
                    )

                    AppRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onUpdateSettings = ::updateSettings,
                        onBack = ::navigateBackFromSettings,
                    )
                }
            }
        }
    }
}
