package com.gridline.app.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.BoardDerivation
import com.gridline.app.domain.CheckScope
import com.gridline.app.domain.CompletionSummary
import com.gridline.app.domain.GameUiState
import com.gridline.app.domain.InputMode
import com.gridline.app.domain.Settings
import com.gridline.app.engine.Difficulty
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.DifficultyBadge
import com.gridline.app.ui.components.GridlineDialog
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.GridlineLogoMark
import com.gridline.app.ui.components.StatusBadge
import com.gridline.app.ui.components.TactilePrimaryButton
import com.gridline.app.ui.components.TactileSecondaryButton
import com.gridline.app.ui.components.TouchIconButton
import com.gridline.app.ui.components.tactilePress
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    state: GameUiState,
    settings: Settings,
    showCheckDialog: Boolean,
    showShareDialog: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShare: () -> Unit,
    onDismissShare: () -> Unit,
    onOpenCheck: () -> Unit,
    onDismissCheck: () -> Unit,
    onPauseToggle: () -> Unit,
    onResumeFromPause: () -> Unit,
    onCellClick: (Int) -> Unit,
    onDigitClick: (Int) -> Unit,
    onModeChange: (InputMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onErase: () -> Unit,
    onHint: () -> Unit,
    onManualCheck: (CheckScope) -> Unit,
    onDismissBanner: () -> Unit,
    onDismissToast: () -> Unit,
    onShareSeed: (String, Difficulty) -> Unit,
    onNewPuzzleSameDifficulty: () -> Unit,
    modifier: Modifier = Modifier,
    elapsedSecondsProvider: () -> Int = { state.elapsedSeconds },
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current

    // Memoize derived board counts once per content change (never on selection or timer ticks).
    val effectiveValues = remember(state.givens, state.userEntries) {
        BoardDerivation.effectiveValues(state.givens, state.userEntries)
    }
    val digitCounts = remember(effectiveValues) {
        BoardDerivation.digitCounts(effectiveValues)
    }
    val filledCellsCount = remember(effectiveValues) {
        BoardDerivation.filledCellsCount(effectiveValues)
    }

    // Brief calm pause after solving cell #81 so the radial completion wave finishes before modal entry.
    var showCompletionModal by remember(state.completion?.record?.id) { mutableStateOf(false) }
    LaunchedEffect(state.completion?.record?.id) {
        if (state.completion != null) {
            delay(380L)
            showCompletionModal = true
        }
    }

    // Auto-dismiss clean-check toast after a calm interval.
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600L)
            onDismissToast()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boardSide = (maxWidth - GridlineSpacing.pageMargin * 2).coerceAtLeast(0.dp)
            // Minimum height needed without scrolling (cleaner after moving Auto candidates to Settings):
            // top bar (48) + board + utility (56) + toggle (48) + keypad (120) + spacing/padding (~62)
            val minNoScrollHeight = boardSide + 334.dp
            val needsScroll = maxHeight < minNoScrollHeight
            val sectionGap = if (maxHeight < boardSide + 368.dp) 10.dp else GridlineSpacing.gutterMd

            val contentModifier = Modifier
                .fillMaxSize()
                .then(if (needsScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = GridlineSpacing.pageMargin, vertical = GridlineSpacing.gutterSm)

            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(sectionGap),
            ) {
                // Top bar: Back, Difficulty title, Timer+Pause pill, Share, Settings (NO seed code)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        TouchIconButton(
                            icon = GridlineIcons.ArrowBack,
                            contentDescription = "Back to home",
                            onClick = onBack,
                        )
                        Text(
                            text = state.difficulty.label,
                            style = GridlineTypographyTokens.titleMd,
                            color = scheme.onBackground,
                            maxLines = 1,
                        )
                    }

                    // Isolated timer readout so 1s ticks NEVER recompose GameScreen or SudokuBoard.
                    TimerPausePill(
                        elapsedSecondsProvider = elapsedSecondsProvider,
                        onClick = onPauseToggle,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TouchIconButton(
                            icon = GridlineIcons.Share,
                            contentDescription = "Share puzzle",
                            onClick = onOpenShare,
                        )
                        TouchIconButton(
                            icon = GridlineIcons.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings,
                        )
                    }
                }

                if (!needsScroll) {
                    Spacer(modifier = Modifier.weight(0.4f))
                }

                // 9x9 Sudoku Board (single-Canvas renderer + instant touch-down selection)
                SudokuBoard(
                    state = state,
                    settings = settings,
                    onCellClick = onCellClick,
                )

                if (!needsScroll) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
                }

                // 5-button Utility Row
                UtilityActionRow(
                    canUndo = state.undoStack.isNotEmpty(),
                    canRedo = state.redoStack.isNotEmpty(),
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onErase = onErase,
                    onHint = onHint,
                    onCheck = onOpenCheck,
                )

                // Normal / Candidate sliding pill toggle (Auto candidates lives in Settings)
                InputModeToggle(
                    mode = state.inputMode,
                    onModeChange = onModeChange,
                )

                // 5 + 4 ergonomic Number Pad
                SudokuKeypad(
                    mode = state.inputMode,
                    digitCounts = digitCounts,
                    onDigitClick = onDigitClick,
                    showRemainingCounts = settings.showRemainingCounts,
                )

                Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
            }
        }

        // Overlay Banner & Toast (zero vertical shift on board or keypad)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    top = 60.dp,
                    start = GridlineSpacing.pageMargin,
                    end = GridlineSpacing.pageMargin,
                ),
            verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            AnimatedVisibility(
                visible = state.banner != null,
                enter = slideInVertically(
                    animationSpec = tween(GridlineMotion.SurfaceEnterMs, easing = FastOutSlowInEasing),
                    initialOffsetY = { -it / 2 },
                ) + fadeIn(tween(GridlineMotion.SurfaceEnterMs)),
                exit = slideOutVertically(
                    animationSpec = tween(GridlineMotion.SurfaceExitMs, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it / 2 },
                ) + fadeOut(tween(GridlineMotion.SurfaceExitMs)),
            ) {
                state.banner?.let { banner ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = GridlineShapes.md,
                        color = scheme.tertiaryContainer,
                        border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.35f)),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = GridlineIcons.Warning,
                                contentDescription = null,
                                tint = scheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = banner.message,
                                style = GridlineTypographyTokens.bodyMd,
                                color = scheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TouchIconButton(
                                icon = GridlineIcons.Close,
                                contentDescription = "Dismiss warning",
                                onClick = onDismissBanner,
                                visualSize = 32.dp,
                                iconSize = 16.dp,
                                contentColor = scheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = slideInVertically(
                    animationSpec = tween(GridlineMotion.SurfaceEnterMs, easing = FastOutSlowInEasing),
                    initialOffsetY = { -it / 2 },
                ) + fadeIn(tween(GridlineMotion.SurfaceEnterMs)),
                exit = slideOutVertically(
                    animationSpec = tween(GridlineMotion.SurfaceExitMs, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it / 2 },
                ) + fadeOut(tween(GridlineMotion.SurfaceExitMs)),
            ) {
                state.toastMessage?.let { toast ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(GridlineShapes.md)
                            .clickable(role = Role.Button, onClick = onDismissToast),
                        shape = GridlineShapes.md,
                        color = ext.successContainer,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = GridlineIcons.CheckCircle,
                                contentDescription = null,
                                tint = ext.onSuccessContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = toast,
                                style = GridlineTypographyTokens.bodyMd,
                                color = ext.onSuccessContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Opaque full-screen Pause overlay (100% solid background covering the entire board)
        AnimatedVisibility(
            visible = state.showOpaquePauseOverlay,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140, easing = FastOutSlowInEasing)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(GridlineSpacing.gutterXl),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                        ),
                        exit = scaleOut(
                            targetScale = 0.98f,
                            animationSpec = tween(140, easing = FastOutSlowInEasing),
                        ),
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterLg),
                ) {
                    GridlineLogoMark(size = 56.dp)
                    Text(
                        text = "Paused",
                        style = GridlineTypographyTokens.headlineLgMobile,
                        color = scheme.onBackground,
                    )
                    DifficultyBadge(difficulty = state.difficulty)
                    ElapsedTimerText(
                        elapsedSecondsProvider = elapsedSecondsProvider,
                        style = GridlineTypographyTokens.displayLgMobile,
                        color = scheme.primary,
                    )
                    Text(
                        text = "$filledCellsCount of 81 cells filled",
                        style = GridlineTypographyTokens.bodyMd,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
                    TactilePrimaryButton(
                        text = "Resume Puzzle",
                        onClick = onResumeFromPause,
                        leadingIcon = GridlineIcons.Play,
                        modifier = Modifier.fillMaxWidth(0.8f),
                    )
                }
            }
        }
    }

    if (showCheckDialog && state.completion == null) {
        ManualCheckDialog(
            canCheckCell = state.canCheckSelectedCell,
            hasSelection = state.selectedIndex != null,
            onCheckScope = { scope ->
                onDismissCheck()
                onManualCheck(scope)
            },
            onDismiss = onDismissCheck,
        )
    }

    if (showShareDialog) {
        SharePuzzleDialog(
            seed = state.seed,
            difficulty = state.difficulty,
            onShare = { onShareSeed(state.seed, state.difficulty) },
            onDismiss = onDismissShare,
        )
    }

    if (showCompletionModal) {
        state.completion?.let { completion ->
            PuzzleCompleteDialog(
                summary = completion,
                onShare = onOpenShare,
                onNewPuzzle = onNewPuzzleSameDifficulty,
                onBackToHome = onBack,
            )
        }
    }
}

@Composable
private fun TimerPausePill(
    elapsedSecondsProvider: () -> Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .tactilePress(interactionSource = interactionSource, pressedScale = 0.94f)
            .clip(GridlineShapes.full)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(GridlineShapes.full)
                .background(ext.surfaceContainer)
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), GridlineShapes.full)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ElapsedTimerText(
                elapsedSecondsProvider = elapsedSecondsProvider,
                style = GridlineTypographyTokens.monoMd,
                color = scheme.onSurface,
            )
            Icon(
                imageVector = GridlineIcons.Pause,
                contentDescription = "Pause timer",
                tint = scheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ElapsedTimerText(
    elapsedSecondsProvider: () -> Int,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = formatElapsed(elapsedSecondsProvider()),
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun ManualCheckDialog(
    canCheckCell: Boolean,
    hasSelection: Boolean,
    onCheckScope: (CheckScope) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    GridlineDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(GridlineSpacing.gutterXl),
            verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            Text(
                text = "Check progress",
                style = GridlineTypographyTokens.headlineMd,
                color = scheme.onSurface,
            )
            Text(
                text = if (hasSelection) {
                    "Highlight any incorrect entries inside the chosen scope."
                } else {
                    "Select a cell on the board to check its cell, row, column, or box."
                },
                style = GridlineTypographyTokens.bodyMd,
                color = scheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
            TactileSecondaryButton(
                text = "Check Cell",
                enabled = canCheckCell,
                onClick = { onCheckScope(CheckScope.CELL) },
                modifier = Modifier.fillMaxWidth(),
            )
            TactileSecondaryButton(
                text = "Check Row",
                enabled = hasSelection,
                onClick = { onCheckScope(CheckScope.ROW) },
                modifier = Modifier.fillMaxWidth(),
            )
            TactileSecondaryButton(
                text = "Check Column",
                enabled = hasSelection,
                onClick = { onCheckScope(CheckScope.COLUMN) },
                modifier = Modifier.fillMaxWidth(),
            )
            TactileSecondaryButton(
                text = "Check 3×3 Box",
                enabled = hasSelection,
                onClick = { onCheckScope(CheckScope.BOX) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
            TactilePrimaryButton(
                text = "Close",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Seed-code-only Share Puzzle dialog (no deep link row in v1).
 */
@Composable
fun SharePuzzleDialog(
    seed: String,
    difficulty: Difficulty,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember(seed) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    GridlineDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(GridlineSpacing.gutterXl),
            verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Share puzzle",
                    style = GridlineTypographyTokens.headlineMd,
                    color = scheme.onSurface,
                )
                DifficultyBadge(difficulty = difficulty)
            }

            Text(
                text = "Share this seed code so another player gets the exact same board.",
                style = GridlineTypographyTokens.bodyMd,
                color = scheme.onSurfaceVariant,
            )

            // Seed code display box + Copy button (no puzzle link row in v1)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = GridlineShapes.lg,
                color = ext.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = GridlineSpacing.gutterLg, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Seed code",
                            style = GridlineTypographyTokens.labelSm,
                            color = scheme.onSurfaceVariant,
                        )
                        Text(
                            text = seed,
                            style = GridlineTypographyTokens.headlineMd.copy(
                                fontFamily = GridlineTypographyTokens.monoMd.fontFamily,
                            ),
                            color = scheme.onSurface,
                        )
                    }
                    TouchIconButton(
                        icon = if (copied) GridlineIcons.Check else GridlineIcons.Copy,
                        contentDescription = if (copied) "Copied" else "Copy seed code",
                        onClick = {
                            clipboard.setText(AnnotatedString(seed))
                            copied = true
                        },
                        visualSize = 40.dp,
                        containerColor = if (copied) ext.successContainer else ext.surfaceContainerLowest,
                        contentColor = if (copied) ext.onSuccessContainer else scheme.primary,
                        borderColor = if (copied) null else scheme.outlineVariant,
                    )
                }
            }

            // Reserved fixed-height slot so "Copied" fades in without any vertical jump.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = copied,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(150)),
                ) {
                    Text(
                        text = "Copied",
                        style = GridlineTypographyTokens.labelMd,
                        color = ext.success,
                        textAlign = TextAlign.End,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
            ) {
                TactileSecondaryButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TactilePrimaryButton(
                    text = "Share",
                    onClick = onShare,
                    leadingIcon = GridlineIcons.Share,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PuzzleCompleteDialog(
    summary: CompletionSummary,
    onShare: () -> Unit,
    onNewPuzzle: () -> Unit,
    onBackToHome: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val record = summary.record
    val hintsLabel = if (record.hintsUsed == 1) "1 hint" else "${record.hintsUsed} hints"
    val mistakesLabel = if (record.mistakesCount == 1) "1 mistake" else "${record.mistakesCount} mistakes"

    GridlineDialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier.padding(GridlineSpacing.gutterXl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
        ) {
            AnimatedCompletionCheck(
                circleColor = ext.successContainer,
                strokeColor = ext.success,
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = "Puzzle complete",
                style = GridlineTypographyTokens.headlineMd,
                color = scheme.onSurface,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DifficultyBadge(difficulty = record.difficulty)
                if (summary.isPersonalBest) {
                    StatusBadge(
                        text = "Personal best",
                        containerColor = ext.successContainer,
                        contentColor = ext.onSuccessContainer,
                    )
                } else if (record.isReplay) {
                    StatusBadge(
                        text = "Replay",
                        containerColor = ext.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = GridlineShapes.lg,
                color = ext.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = GridlineSpacing.gutterLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = formatElapsed(record.elapsedSeconds),
                        style = GridlineTypographyTokens.displayLgMobile,
                        color = scheme.primary,
                    )
                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
                    Text(
                        text = "$hintsLabel · $mistakesLabel",
                        style = GridlineTypographyTokens.bodyMd,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
            ) {
                TactileSecondaryButton(
                    text = "Share",
                    onClick = onShare,
                    leadingIcon = GridlineIcons.Share,
                    modifier = Modifier.weight(1f),
                )
                TactilePrimaryButton(
                    text = "New Puzzle",
                    onClick = onNewPuzzle,
                    modifier = Modifier.weight(1f),
                )
            }
            TactileSecondaryButton(
                text = "Back to Home",
                onClick = onBackToHome,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AnimatedCompletionCheck(
    circleColor: androidx.compose.ui.graphics.Color,
    strokeColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = GridlineMotion.DecelEasing),
        )
    }
    Canvas(modifier = modifier) {
        val side = size.minDimension
        val p = progress.value
        val circleScale = (p / 0.45f).coerceIn(0f, 1f)
        drawCircle(
            color = circleColor,
            radius = (side * 0.5f) * circleScale,
        )
        val checkT = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
        if (checkT > 0f) {
            val fullPath = Path().apply {
                moveTo(side * 0.30f, side * 0.52f)
                lineTo(side * 0.44f, side * 0.66f)
                lineTo(side * 0.71f, side * 0.37f)
            }
            val measure = PathMeasure().apply { setPath(fullPath, false) }
            val segment = Path()
            measure.getSegment(0f, measure.length * checkT, segment, true)
            drawPath(
                path = segment,
                color = strokeColor,
                style = Stroke(
                    width = side * 0.085f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
