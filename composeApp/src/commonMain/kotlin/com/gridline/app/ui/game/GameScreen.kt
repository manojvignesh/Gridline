package com.gridline.app.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.GridlineLogoMark
import com.gridline.app.ui.components.StatusBadge
import com.gridline.app.ui.components.TactilePrimaryButton
import com.gridline.app.ui.components.TactileSecondaryButton
import com.gridline.app.ui.components.TouchIconButton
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
    onAutoCandidatesChange: (Boolean) -> Unit,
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
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current

    // Auto-dismiss clean-check toast after a calm interval.
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600L)
            onDismissToast()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GridlineSpacing.pageMargin, vertical = GridlineSpacing.gutterSm),
            verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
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

                // Tappable Timer + Pause pill (>= 48.dp touch target)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(GridlineShapes.full)
                        .clickable(
                            role = Role.Button,
                            onClick = onPauseToggle,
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
                        Text(
                            text = formatElapsed(state.elapsedSeconds),
                            style = GridlineTypographyTokens.monoMd,
                            color = scheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = GridlineIcons.Pause,
                            contentDescription = "Pause timer",
                            tint = scheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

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

            // 9x9 Sudoku Board
            SudokuBoard(
                state = state,
                settings = settings,
                onCellClick = onCellClick,
            )

            // Inline warning banner (HintBoardHasErrors / FullBoardWithErrors)
            AnimatedVisibility(
                visible = state.banner != null,
                enter = fadeIn(tween(GridlineMotion.SurfaceEnterMs)),
                exit = fadeOut(tween(GridlineMotion.SurfaceExitMs)),
            ) {
                state.banner?.let { banner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(GridlineShapes.md)
                            .background(scheme.tertiaryContainer)
                            .border(1.dp, scheme.tertiary.copy(alpha = 0.35f), GridlineShapes.md)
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

            // Clean-check toast pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(tween(GridlineMotion.SurfaceEnterMs)),
                exit = fadeOut(tween(GridlineMotion.SurfaceExitMs)),
            ) {
                state.toastMessage?.let { toast ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(GridlineShapes.md)
                            .background(ext.successContainer)
                            .clickable(role = Role.Button, onClick = onDismissToast)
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

            Spacer(modifier = Modifier.weight(1f, fill = true))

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

            // Normal / Candidate pill toggle + Auto candidates checkbox
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                InputModeToggle(
                    mode = state.inputMode,
                    onModeChange = onModeChange,
                )
                AutoCandidatesCheckbox(
                    checked = state.autoCandidates,
                    onCheckedChange = onAutoCandidatesChange,
                )
            }

            // 5 + 4 ergonomic Number Pad
            SudokuKeypad(
                mode = state.inputMode,
                completedDigits = state.completedDigits,
                onDigitClick = onDigitClick,
            )

            Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
        }

        // Opaque full-screen Pause overlay (100% solid background covering the entire board)
        AnimatedVisibility(
            visible = state.showOpaquePauseOverlay,
            enter = fadeIn(tween(GridlineMotion.SurfaceEnterMs)),
            exit = fadeOut(tween(GridlineMotion.SurfaceExitMs)),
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
                    Text(
                        text = formatElapsed(state.elapsedSeconds),
                        style = GridlineTypographyTokens.displayLgMobile,
                        color = scheme.primary,
                    )
                    Text(
                        text = "${state.filledCellsCount} of 81 cells filled",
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

    state.completion?.let { completion ->
        PuzzleCompleteDialog(
            summary = completion,
            onShare = onOpenShare,
            onNewPuzzle = onNewPuzzleSameDifficulty,
            onBackToHome = onBack,
        )
    }
}

@Composable
private fun ManualCheckDialog(
    canCheckCell: Boolean,
    hasSelection: Boolean,
    onCheckScope: (CheckScope) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = GridlineShapes.xl,
            color = ext.surfaceContainerLow,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = GridlineShapes.xl,
            color = ext.surfaceContainerLow,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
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

                if (copied) {
                    Text(
                        text = "Copied",
                        style = GridlineTypographyTokens.labelMd,
                        color = ext.success,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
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

    Dialog(onDismissRequest = {}) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = GridlineShapes.xl,
            color = ext.surfaceContainerLow,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(GridlineSpacing.gutterXl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
            ) {
                Icon(
                    imageVector = GridlineIcons.CheckCircle,
                    contentDescription = null,
                    tint = ext.success,
                    modifier = Modifier.size(40.dp),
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
}
