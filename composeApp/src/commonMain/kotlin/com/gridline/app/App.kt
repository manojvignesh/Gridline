package com.gridline.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.gridline.app.ui.components.LocalHapticEnabled
import com.gridline.app.ui.game.GameScreen
import com.gridline.app.ui.home.HomeScreen
import com.gridline.app.ui.home.PendingStartAction
import com.gridline.app.ui.settings.SettingsScreen
import com.gridline.app.ui.stats.StatsScreen
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun AppRoute.transitionDepth(): Int = when (this) {
    AppRoute.HOME -> 0
    AppRoute.STATS -> 1
    AppRoute.GAME -> 1
    AppRoute.SETTINGS -> 2
}

@Composable
fun GridlineApp(
    storage: KeyValueStorage,
    sharer: PlatformSharer,
    soundPlayer: PlatformSoundPlayer,
    currentTimeEpochMs: () -> Long,
    ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
    appVersion: String = "0.1.0",
    onRegisterBackgroundHook: ((() -> Unit) -> Unit) = {},
    onRegisterBackHandler: ((() -> Boolean) -> Unit) = {},
    onDarkThemeChanged: (Boolean) -> Unit = {},
) {
    val repository = remember(storage) { GridlineRepository(storage) }
    val scope = rememberCoroutineScope()
    val ioScope = remember(ioDispatcher) { CoroutineScope(SupervisorJob() + ioDispatcher) }
    DisposableEffect(ioScope) {
        onDispose { ioScope.cancel() }
    }
    val haptic = LocalHapticFeedback.current

    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var history by remember { mutableStateOf(repository.loadHistory()) }
    var seenSeeds by remember { mutableStateOf(repository.loadSeenSeeds()) }
    var activeGame by remember { mutableStateOf(repository.loadActiveGame()) }

    var route by remember { mutableStateOf(AppRoute.HOME) }
    var settingsReturnRoute by remember { mutableStateOf(AppRoute.HOME) }
    var gameState by remember { mutableStateOf<GameUiState?>(null) }
    // Retained during GAME -> HOME exit transition so the screen never blinks blank mid-slide.
    var lastGameState by remember { mutableStateOf<GameUiState?>(null) }
    // Isolated timer state so 1s ticks NEVER recompose GameScreen or SudokuBoard.
    var timerSeconds by remember { mutableIntStateOf(0) }

    var showCheckDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var pendingReplaceAction by remember { mutableStateOf<PendingStartAction?>(null) }
    var lastHandledCompletionId by remember { mutableStateOf<String?>(null) }
    var idCounter by remember { mutableLongStateOf(0L) }
    val pendingSaveJob = remember { mutableStateOf<Job?>(null) }

    // Keep latest values accessible inside stable remember'd callbacks.
    val currentRouteState = rememberUpdatedState(route)
    val currentGameState = rememberUpdatedState(gameState)
    val currentSettingsState = rememberUpdatedState(settings)
    val currentHistoryState = rememberUpdatedState(history)
    val currentTimerSecondsState = rememberUpdatedState(timerSeconds)
    val currentShowShare = rememberUpdatedState(showShareDialog)
    val currentShowCheck = rememberUpdatedState(showCheckDialog)
    val currentSettingsReturn = rememberUpdatedState(settingsReturnRoute)

    // Keep lastGameState populated whenever gameState is non-null.
    if (gameState != null && lastGameState !== gameState) {
        lastGameState = gameState
    }

    // Cache givens count off the main thread ONLY while on HOME route so Game ticks/taps never touch it.
    var cachedActiveSeed by remember { mutableStateOf<String?>(null) }
    var cachedActiveGivens by remember { mutableStateOf<IntArray?>(null) }
    val activeSeedForHomeCache = if (route == AppRoute.HOME) activeGame?.seed else null
    LaunchedEffect(activeSeedForHomeCache) {
        if (activeSeedForHomeCache == null) return@LaunchedEffect
        val inMemory = currentGameState.value
        if (inMemory != null && inMemory.seed == activeSeedForHomeCache) {
            cachedActiveSeed = activeSeedForHomeCache
            cachedActiveGivens = inMemory.givens.toIntArray()
            return@LaunchedEffect
        }
        if (cachedActiveSeed != activeSeedForHomeCache || cachedActiveGivens == null) {
            val givens = withContext(Dispatchers.Default) {
                PuzzleGenerator.generatePuzzle(activeSeedForHomeCache).givens
            }
            cachedActiveSeed = activeSeedForHomeCache
            cachedActiveGivens = givens
        }
    }
    val activeGameFilledCount = remember(route, activeGame, cachedActiveSeed, cachedActiveGivens) {
        if (route != AppRoute.HOME) return@remember 0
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

    val syncTimerIntoState = remember {
        { state: GameUiState ->
            val t = currentTimerSecondsState.value
            if (state.elapsedSeconds == t) state else state.copy(elapsedSeconds = t)
        }
    }

    val flushActiveSnapshotNow = remember(repository, ioScope, currentTimeEpochMs) {
        { state: GameUiState ->
            if (state.completion == null) {
                pendingSaveJob.value?.cancel()
                pendingSaveJob.value = null
                val synced = syncTimerIntoState(state)
                val snapshot = synced.toActiveGame(currentTimeEpochMs())
                activeGame = snapshot
                ioScope.launch {
                    repository.saveActiveGame(snapshot)
                }
            }
        }
    }

    fun updateSettings(next: com.gridline.app.domain.Settings) {
        val prev = settings
        settings = next
        ioScope.launch { repository.saveSettings(next) }
        gameState = gameState?.let { GameReducer.applySettingsChange(it, prev, next) }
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
            ioScope.launch { repository.saveSeenSeeds(updatedSeen) }

            val fresh = GameReducer.startNew(puzzle)
            timerSeconds = fresh.elapsedSeconds
            lastGameState = fresh
            gameState = fresh
            flushActiveSnapshotNow(fresh)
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
            ioScope.launch { repository.saveSeenSeeds(updatedSeen) }

            val fresh = GameReducer.startNew(puzzle)
            timerSeconds = fresh.elapsedSeconds
            lastGameState = fresh
            gameState = fresh
            flushActiveSnapshotNow(fresh)
            route = AppRoute.GAME
            isGenerating = false
        }
    }

    fun continueActiveGame() {
        val active = activeGame ?: return
        val current = gameState
        if (current != null && current.seed == active.seed && current.completion == null) {
            val resumed = GameReducer.setManualPaused(syncTimerIntoState(current), false)
            timerSeconds = resumed.elapsedSeconds
            lastGameState = resumed
            gameState = resumed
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
            timerSeconds = restored.elapsedSeconds
            lastGameState = restored
            gameState = restored
            route = AppRoute.GAME
            isGenerating = false
        }
    }

    val sharePuzzle = remember(sharer) {
        { seed: String, difficulty: Difficulty ->
            sharer.shareText(
                text = "Try this ${difficulty.label} Gridline Sudoku puzzle: $seed",
                title = "Share Gridline Puzzle",
            )
        }
    }

    val setShareDialogOpen = remember {
        { open: Boolean ->
            showShareDialog = open
            val current = currentGameState.value
            if (current != null) {
                gameState = GameReducer.setModalPaused(syncTimerIntoState(current), open || currentShowCheck.value)
            }
        }
    }

    val setCheckDialogOpen = remember {
        { open: Boolean ->
            showCheckDialog = open
            val current = currentGameState.value
            if (current != null) {
                gameState = GameReducer.setModalPaused(syncTimerIntoState(current), open || currentShowShare.value)
            }
        }
    }

    val navigateToSettings = remember {
        { from: AppRoute ->
            settingsReturnRoute = from
            if (from == AppRoute.GAME) {
                val current = currentGameState.value
                if (current != null) {
                    val paused = GameReducer.setSettingsPaused(syncTimerIntoState(current), true)
                    gameState = paused
                    flushActiveSnapshotNow(paused)
                }
            }
            route = AppRoute.SETTINGS
        }
    }

    val navigateBackFromSettings = remember {
        {
            val target = currentSettingsReturn.value
            if (target == AppRoute.GAME) {
                val current = currentGameState.value
                if (current != null) {
                    gameState = GameReducer.setSettingsPaused(syncTimerIntoState(current), false)
                }
            }
            route = target
        }
    }

    val navigateHomeFromGame = remember {
        {
            showCheckDialog = false
            showShareDialog = false
            val current = currentGameState.value
            if (current != null && current.completion == null) {
                val paused = GameReducer.setModalPaused(syncTimerIntoState(current), false)
                flushActiveSnapshotNow(paused)
                lastGameState = paused
                gameState = paused
            } else {
                // Keep lastGameState intact during GAME -> HOME exit slide animation.
                gameState = null
            }
            route = AppRoute.HOME
        }
    }

    // Stable GameScreen callbacks (never capture gameState directly inside lambdas).
    val onGameBack = remember { { navigateHomeFromGame() } }
    val onGameOpenSettings = remember { { navigateToSettings(AppRoute.GAME) } }
    val onGameOpenShare = remember { { setShareDialogOpen(true) } }
    val onGameDismissShare = remember { { setShareDialogOpen(false) } }
    val onGameOpenCheck = remember { { setCheckDialogOpen(true) } }
    val onGameDismissCheck = remember { { setCheckDialogOpen(false) } }
    val onGamePauseToggle = remember(haptic) {
        {
            val current = currentGameState.value
            if (current != null) {
                if (currentSettingsState.value.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val toggled = GameReducer.setManualPaused(syncTimerIntoState(current), !current.manualPaused)
                gameState = toggled
                if (toggled.manualPaused) {
                    flushActiveSnapshotNow(toggled)
                }
            }
        }
    }
    val onGameResumeFromPause = remember {
        {
            val current = currentGameState.value
            if (current != null) {
                gameState = GameReducer.setManualPaused(syncTimerIntoState(current), false)
            }
        }
    }
    val onGameCellClick = remember(haptic) {
        { idx: Int ->
            val current = currentGameState.value
            if (current != null && current.selectedIndex != idx) {
                if (currentSettingsState.value.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                gameState = GameReducer.selectCell(current, idx)
            }
        }
    }
    val onGameDigitClick = remember(haptic, currentTimeEpochMs) {
        { digit: Int ->
            val current = currentGameState.value
            if (current != null) {
                val activeSettings = currentSettingsState.value
                if (activeSettings.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val synced = syncTimerIntoState(current)
                gameState = GameReducer.enterDigit(
                    state = synced,
                    digit = digit,
                    settings = activeSettings,
                    history = currentHistoryState.value,
                    nowMs = currentTimeEpochMs(),
                    nextId = { "${currentTimeEpochMs()}-${++idCounter}" },
                )
            }
        }
    }
    val onGameModeChange = remember {
        { mode: com.gridline.app.domain.InputMode ->
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.setInputMode(current, mode)
        }
    }
    val onGameAutoCandidatesChange = remember {
        { enabled: Boolean ->
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.setAutoCandidates(current, enabled)
        }
    }
    val onGameUndo = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.undo(current)
        }
    }
    val onGameRedo = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.redo(current)
        }
    }
    val onGameErase = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.erase(current)
        }
    }
    val onGameHint = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.requestHint(current)
        }
    }
    val onGameManualCheck = remember {
        { scopeChoice: com.gridline.app.domain.CheckScope ->
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.manualCheck(current, scopeChoice)
        }
    }
    val onGameDismissBanner = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.dismissBanner(current)
        }
    }
    val onGameDismissToast = remember {
        {
            val current = currentGameState.value
            if (current != null) gameState = GameReducer.dismissToast(current)
        }
    }
    val elapsedSecondsProvider = remember { { currentTimerSecondsState.value } }

    // Register background pause + immediate persistence hook (onPause/onStop on Android).
    DisposableEffect(Unit) {
        onRegisterBackgroundHook {
            val current = currentGameState.value
            if (current != null && current.completion == null && currentRouteState.value == AppRoute.GAME) {
                val paused = GameReducer.onBackground(syncTimerIntoState(current))
                gameState = paused
                flushActiveSnapshotNow(paused)
            } else if (current != null && current.completion == null) {
                flushActiveSnapshotNow(current)
            }
        }
        onRegisterBackHandler {
            when (currentRouteState.value) {
                AppRoute.SETTINGS -> {
                    navigateBackFromSettings()
                    true
                }
                AppRoute.STATS -> {
                    route = AppRoute.HOME
                    true
                }
                AppRoute.GAME -> {
                    when {
                        currentShowShare.value -> {
                            setShareDialogOpen(false)
                            true
                        }
                        currentShowCheck.value -> {
                            setCheckDialogOpen(false)
                            true
                        }
                        else -> {
                            navigateHomeFromGame()
                            true
                        }
                    }
                }
                AppRoute.HOME -> false
            }
        }
        onDispose {}
    }

    // 1-second timer coroutine gated strictly on isTimerRunning (mutates isolated timerSeconds only!).
    val timerRunning = route == AppRoute.GAME && gameState?.isTimerRunning == true
    val activeSeed = gameState?.seed
    LaunchedEffect(timerRunning, activeSeed) {
        if (!timerRunning) return@LaunchedEffect
        while (isActive) {
            delay(1000L)
            timerSeconds += 1
        }
    }

    // Immediate persistence on completion (no debounce).
    val completion = gameState?.completion
    LaunchedEffect(completion) {
        val currentCompletion = completion ?: return@LaunchedEffect
        if (lastHandledCompletionId != currentCompletion.record.id) {
            lastHandledCompletionId = currentCompletion.record.id
            pendingSaveJob.value?.cancel()
            pendingSaveJob.value = null
            val updatedHistory = listOf(currentCompletion.record) + history
            history = updatedHistory
            activeGame = null
            ioScope.launch {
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
    }

    // Debounced persistence (500ms) ONLY on durable board content changes
    // (NOT on selectCell and NOT on 1s timer ticks!).
    val persistenceKey = remember(gameState) {
        val current = gameState
        if (current != null && current.completion == null) current.persistenceContentKey() else null
    }
    LaunchedEffect(persistenceKey) {
        val key = persistenceKey ?: return@LaunchedEffect
        pendingSaveJob.value?.cancel()
        val job = ioScope.launch {
            delay(500L)
            val latest = currentGameState.value ?: return@launch
            if (latest.completion == null && latest.seed == key.seed) {
                val snapshot = syncTimerIntoState(latest).toActiveGame(currentTimeEpochMs())
                repository.saveActiveGame(snapshot)
            }
        }
        pendingSaveJob.value = job
    }

    GridlineTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalHapticEnabled provides settings.hapticFeedback) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars),
                ) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            val forward = targetState.transitionDepth() >= initialState.transitionDepth()
                            val enterOffset = if (forward) { w: Int -> w / 10 } else { w: Int -> -w / 10 }
                            val exitOffset = if (forward) { w: Int -> -w / 10 } else { w: Int -> w / 10 }
                            (slideInHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                initialOffsetX = enterOffset,
                            ) + fadeIn(tween(220, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                                        targetOffsetX = exitOffset,
                                    ) + fadeOut(tween(150, easing = FastOutSlowInEasing)),
                                )
                        },
                        label = "routeTransition",
                    ) { targetRoute ->
                        when (targetRoute) {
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
                                // Use lastGameState during GAME -> HOME exit slide so screen never blinks blank.
                                val current = gameState ?: lastGameState
                                if (current != null) {
                                    GameScreen(
                                        state = current,
                                        settings = settings,
                                        showCheckDialog = showCheckDialog,
                                        showShareDialog = showShareDialog,
                                        onBack = onGameBack,
                                        onOpenSettings = onGameOpenSettings,
                                        onOpenShare = onGameOpenShare,
                                        onDismissShare = onGameDismissShare,
                                        onOpenCheck = onGameOpenCheck,
                                        onDismissCheck = onGameDismissCheck,
                                        onPauseToggle = onGamePauseToggle,
                                        onResumeFromPause = onGameResumeFromPause,
                                        onCellClick = onGameCellClick,
                                        onDigitClick = onGameDigitClick,
                                        onModeChange = onGameModeChange,
                                        onAutoCandidatesChange = onGameAutoCandidatesChange,
                                        onUndo = onGameUndo,
                                        onRedo = onGameRedo,
                                        onErase = onGameErase,
                                        onHint = onGameHint,
                                        onManualCheck = onGameManualCheck,
                                        onDismissBanner = onGameDismissBanner,
                                        onDismissToast = onGameDismissToast,
                                        onShareSeed = sharePuzzle,
                                        onNewPuzzleSameDifficulty = {
                                            currentGameState.value?.let { startNewPuzzle(it.difficulty) }
                                        },
                                        elapsedSecondsProvider = elapsedSecondsProvider,
                                    )
                                }
                            }

                            AppRoute.STATS -> StatsScreen(
                                history = history,
                                onBack = { route = AppRoute.HOME },
                                onShareSeed = sharePuzzle,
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
                                onBack = navigateBackFromSettings,
                                appVersion = appVersion,
                            )
                        }
                    }
                }
            }
        }
    }
}
