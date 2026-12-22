package com.gridline.app.ui.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import com.gridline.app.theme.GridlineMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.CompletedPuzzle
import com.gridline.app.domain.StatsCalculator
import com.gridline.app.engine.Difficulty
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.DifficultyBadge
import com.gridline.app.ui.components.GridlineDialog
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.PillSegmentedTabs
import com.gridline.app.ui.components.StatusBadge
import com.gridline.app.ui.components.TactilePrimaryButton
import com.gridline.app.ui.components.TactileSecondaryButton
import com.gridline.app.ui.components.TouchIconButton
import com.gridline.app.ui.components.tactilePress
import com.gridline.app.ui.game.formatElapsed
import com.gridline.app.ui.game.formatEpochDate

private enum class StatsFilter(val label: String, val difficulty: Difficulty?) {
    ALL("All", null),
    EASY("Easy", Difficulty.EASY),
    MEDIUM("Medium", Difficulty.MEDIUM),
    HARD("Hard", Difficulty.HARD),
}

@Composable
fun StatsScreen(
    history: List<CompletedPuzzle>,
    onBack: () -> Unit,
    onShareSeed: (String, Difficulty) -> Unit,
    onPlaySeedAgain: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    var filter by remember { mutableStateOf(StatsFilter.ALL) }
    var selectedRecord by remember { mutableStateOf<CompletedPuzzle?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = GridlineSpacing.pageMargin),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = GridlineSpacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterXs),
        ) {
            TouchIconButton(
                icon = GridlineIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            Text(
                text = "Stats & History",
                style = GridlineTypographyTokens.headlineMd,
                color = scheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))

        // Filter sliding pill tabs
        PillSegmentedTabs(
            options = StatsFilter.entries,
            selected = filter,
            label = { it.label },
            onSelect = { filter = it },
        )

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterLg))

        AnimatedContent(
            targetState = filter,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                (fadeIn(tween(200, easing = GridlineMotion.DecelEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = GridlineMotion.DecelEasing)))
                    .togetherWith(fadeOut(tween(130, easing = GridlineMotion.DecelEasing)))
            },
            label = "statsFilterContent",
        ) { activeFilter ->
            val stats = remember(history, activeFilter) {
                StatsCalculator.compute(history, activeFilter.difficulty)
            }
            val filteredHistory = remember(history, activeFilter) {
                history
                    .filter { activeFilter.difficulty == null || it.difficulty == activeFilter.difficulty }
                    .sortedByDescending { it.completedAtEpochMs }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 3 summary metric cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                ) {
                    SummaryMetricCard(
                        label = "Completed",
                        value = stats.completedCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMetricCard(
                        label = "Best Time",
                        value = stats.bestSeconds?.let(::formatElapsed) ?: "--:--",
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMetricCard(
                        label = "Average",
                        value = stats.averageSeconds?.let(::formatElapsed) ?: "--:--",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

                Text(
                    text = "History",
                    style = GridlineTypographyTokens.titleMd,
                    color = scheme.onBackground,
                )
                Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))

                if (filteredHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = GridlineShapes.xl,
                            color = ext.surfaceContainerLow,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(GridlineSpacing.gutterXl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No completed puzzles yet",
                                    style = GridlineTypographyTokens.titleMd,
                                    color = scheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
                                Text(
                                    text = "Finish a puzzle to start tracking your solve times.",
                                    style = GridlineTypographyTokens.bodyMd,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = GridlineSpacing.gutterXl),
                        verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                    ) {
                        items(items = filteredHistory, key = { it.id }) { record ->
                            HistoryRowCard(
                                record = record,
                                onClick = { selectedRecord = record },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }

    selectedRecord?.let { record ->
        HistoryActionDialog(
            record = record,
            onShareSeed = {
                selectedRecord = null
                onShareSeed(record.seed, record.difficulty)
            },
            onPlaySeedAgain = {
                selectedRecord = null
                onPlaySeedAgain(record.seed)
            },
            onDismiss = { selectedRecord = null },
        )
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current

    Surface(
        modifier = modifier,
        shape = GridlineShapes.xl,
        color = ext.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = GridlineTypographyTokens.headlineMd,
                color = scheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = GridlineTypographyTokens.labelSm,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HistoryRowCard(
    record: CompletedPuzzle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val summary = if (record.hintsUsed == 0 && record.mistakesCount == 0) {
        "Clean solve"
    } else {
        val h = if (record.hintsUsed == 1) "1 hint" else "${record.hintsUsed} hints"
        val m = if (record.mistakesCount == 1) "1 mistake" else "${record.mistakesCount} mistakes"
        "$h · $m"
    }

    // Seed code intentionally stays inside the row action dialog rather than inline.
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(interactionSource = interactionSource, pressedScale = 0.98f)
            .clip(GridlineShapes.xl)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            ),
        shape = GridlineShapes.xl,
        color = ext.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GridlineSpacing.gutterLg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterXs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DifficultyBadge(difficulty = record.difficulty)
                    if (record.isReplay) {
                        StatusBadge(
                            text = "Replay",
                            containerColor = ext.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = formatEpochDate(record.completedAtEpochMs),
                        style = GridlineTypographyTokens.labelSm,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = summary,
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatElapsed(record.elapsedSeconds),
                style = GridlineTypographyTokens.monoMd,
                color = scheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun HistoryActionDialog(
    record: CompletedPuzzle,
    onShareSeed: () -> Unit,
    onPlaySeedAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current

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
                DifficultyBadge(difficulty = record.difficulty)
                if (record.isReplay) {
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
                border = BorderStroke(1.dp, scheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(GridlineSpacing.gutterLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Seed code",
                        style = GridlineTypographyTokens.labelSm,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = record.seed,
                        style = GridlineTypographyTokens.headlineMd.copy(
                            fontFamily = GridlineTypographyTokens.monoMd.fontFamily,
                        ),
                        color = scheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Completed in ${formatElapsed(record.elapsedSeconds)} · ${formatEpochDate(record.completedAtEpochMs)}",
                        style = GridlineTypographyTokens.bodyMd,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            TactilePrimaryButton(
                text = "Play Seed Again",
                onClick = onPlaySeedAgain,
                leadingIcon = GridlineIcons.Play,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
            ) {
                TactileSecondaryButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TactileSecondaryButton(
                    text = "Share Seed",
                    onClick = onShareSeed,
                    leadingIcon = GridlineIcons.Share,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
