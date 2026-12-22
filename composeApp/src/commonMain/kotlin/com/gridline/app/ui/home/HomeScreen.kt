package com.gridline.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.ActiveGame
import com.gridline.app.domain.CompletedPuzzle
import com.gridline.app.domain.StatsCalculator
import com.gridline.app.engine.BoardGeometry
import com.gridline.app.engine.Difficulty
import com.gridline.app.engine.SeedCodec
import com.gridline.app.theme.GridlineMotion
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.DifficultyBadge
import com.gridline.app.ui.components.GridlineDialog
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.GridlineLogoMark
import com.gridline.app.ui.components.TactilePrimaryButton
import com.gridline.app.ui.components.TactileSecondaryButton
import com.gridline.app.ui.components.TouchIconButton
import com.gridline.app.ui.components.tactilePress
import com.gridline.app.ui.game.formatElapsed

sealed interface PendingStartAction {
    data class NewDifficulty(val difficulty: Difficulty) : PendingStartAction
    data class LoadSeed(val canonicalSeed: String) : PendingStartAction
}

@Composable
fun HomeScreen(
    activeGame: ActiveGame?,
    activeGameFilledCount: Int,
    history: List<CompletedPuzzle>,
    isGenerating: Boolean,
    generatingDifficulty: Difficulty?,
    pendingReplaceAction: PendingStartAction?,
    onContinueGame: () -> Unit,
    onRequestNewDifficulty: (Difficulty) -> Unit,
    onRequestLoadSeed: (String) -> Unit,
    onConfirmReplace: () -> Unit,
    onDismissReplace: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val density = LocalDensity.current
    var showEnterSeedDialog by remember { mutableStateOf(false) }

    // Calm fast initial settle (<=220ms, never sluggish).
    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = GridlineMotion.DecelEasing),
        )
    }
    val settleOffsetPx = remember(density) { with(density) { 8.dp.toPx() } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = 0.2f + 0.8f * p
                translationY = settleOffsetPx * (1f - p)
            }
            .padding(horizontal = GridlineSpacing.pageMargin, vertical = GridlineSpacing.gutterXl),
    ) {
        // Brand header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
        ) {
            GridlineLogoMark(size = 46.dp)
            Column {
                Text(
                    text = "Gridline",
                    style = GridlineTypographyTokens.headlineLgMobile,
                    color = scheme.onBackground,
                )
                Text(
                    text = "Focused daily Sudoku",
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.section))

        // Conditional Game in progress card (hidden when no active game)
        if (activeGame != null) {
            val safeFilled = activeGameFilledCount.coerceIn(0, BoardGeometry.CELL_COUNT)
            val progress = safeFilled.toFloat() / BoardGeometry.CELL_COUNT.toFloat()

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = GridlineShapes.xl,
                color = ext.surfaceContainerLow,
                border = BorderStroke(1.dp, scheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(GridlineSpacing.gutterLg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Game in progress",
                                style = GridlineTypographyTokens.titleMd,
                                color = scheme.onSurface,
                            )
                            DifficultyBadge(difficulty = activeGame.difficulty)
                        }
                        Text(
                            text = formatElapsed(activeGame.elapsedSeconds),
                            style = GridlineTypographyTokens.monoMd,
                            color = scheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterMd))

                    Text(
                        text = "$safeFilled of 81 cells filled",
                        style = GridlineTypographyTokens.bodyMd,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(GridlineShapes.full)
                            .background(ext.surfaceContainerHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(8.dp)
                                .clip(GridlineShapes.full)
                                .background(scheme.primary),
                        )
                    }

                    Spacer(modifier = Modifier.height(GridlineSpacing.gutterLg))

                    TactilePrimaryButton(
                        text = "Continue",
                        onClick = onContinueGame,
                        enabled = !isGenerating,
                        leadingIcon = GridlineIcons.Play,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))
        }

        // New Game header + compact '#' Enter Seed button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "New Game",
                style = GridlineTypographyTokens.titleLg,
                color = scheme.onBackground,
            )
            TouchIconButton(
                icon = GridlineIcons.Hash,
                contentDescription = "Enter seed",
                onClick = { showEnterSeedDialog = true },
                enabled = !isGenerating,
                visualSize = 38.dp,
                containerColor = ext.surfaceContainerHigh,
                contentColor = scheme.onSurface,
                borderColor = scheme.outlineVariant,
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))

        // 3-column Easy / Medium / Hard cards (spinner renders cleanly inside the tapped card)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
        ) {
            DifficultyCard(
                difficulty = Difficulty.EASY,
                subtitle = "Singles",
                enabled = !isGenerating,
                isLoading = generatingDifficulty == Difficulty.EASY,
                onClick = { onRequestNewDifficulty(Difficulty.EASY) },
                modifier = Modifier.weight(1f),
            )
            DifficultyCard(
                difficulty = Difficulty.MEDIUM,
                subtitle = "Balanced",
                enabled = !isGenerating,
                isLoading = generatingDifficulty == Difficulty.MEDIUM,
                onClick = { onRequestNewDifficulty(Difficulty.MEDIUM) },
                modifier = Modifier.weight(1f),
            )
            DifficultyCard(
                difficulty = Difficulty.HARD,
                subtitle = "Deep logic",
                enabled = !isGenerating,
                isLoading = generatingDifficulty == Difficulty.HARD,
                onClick = { onRequestNewDifficulty(Difficulty.HARD) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

        // Bottom navigation cards
        Column(verticalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd)) {
            HomeNavCard(
                icon = GridlineIcons.Stats,
                title = "Stats & History",
                subtitle = "Times, counts, and saved seeds",
                onClick = onOpenStats,
            )
            HomeNavCard(
                icon = GridlineIcons.Settings,
                title = "Settings",
                subtitle = "Highlights, assists, sound, haptics, and theme",
                onClick = onOpenSettings,
            )
        }
    }

    if (showEnterSeedDialog) {
        EnterSeedDialog(
            history = history,
            onLoadSeed = { canonical ->
                showEnterSeedDialog = false
                onRequestLoadSeed(canonical)
            },
            onDismiss = { showEnterSeedDialog = false },
        )
    }

    if (pendingReplaceAction != null && activeGame != null) {
        ReplaceActiveGameDialog(
            activeGame = activeGame,
            onConfirmReplace = onConfirmReplace,
            onDismiss = onDismissReplace,
        )
    }
}

@Composable
private fun DifficultyCard(
    difficulty: Difficulty,
    subtitle: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val accentColor = when (difficulty) {
        Difficulty.EASY -> ext.success
        Difficulty.MEDIUM -> scheme.tertiary
        Difficulty.HARD -> scheme.error
    }

    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .tactilePress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.955f)
            .clip(GridlineShapes.xl)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            ),
        shape = GridlineShapes.xl,
        color = if (isLoading) ext.surfaceContainer else ext.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLoading) accentColor.copy(alpha = 0.65f) else scheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = accentColor,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(GridlineShapes.full)
                            .background(accentColor),
                    )
                }
            }
            Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
            Text(
                text = difficulty.label,
                style = GridlineTypographyTokens.titleMd,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isLoading) "Loading..." else subtitle,
                style = GridlineTypographyTokens.labelSm,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeNavCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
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
                .padding(GridlineSpacing.gutterLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterMd),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(GridlineShapes.md)
                    .background(ext.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = GridlineTypographyTokens.titleMd,
                    color = scheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = GridlineIcons.ChevronRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EnterSeedDialog(
    history: List<CompletedPuzzle>,
    onLoadSeed: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalGridlineColors.current
    var rawInput by remember { mutableStateOf("") }

    val parsed = remember(rawInput) { SeedCodec.parseSeed(rawInput) }
    val isBlank = rawInput.isBlank()
    val originalSeconds = remember(parsed, history) {
        parsed?.let { StatsCalculator.originalCompletionSeconds(history, it.canonical) }
    }

    val supportingColor: Color
    val supportingText: String
    when {
        isBlank -> {
            supportingColor = scheme.onSurfaceVariant
            supportingText = "Format: E-4M9K2P, M-8Q3X7T, or H-7K2M9Q"
        }
        parsed == null -> {
            supportingColor = scheme.error
            supportingText = "Enter E, M, or H, a hyphen, and 6 letters or digits."
        }
        originalSeconds != null -> {
            supportingColor = scheme.tertiary
            supportingText = "Already completed in ${formatElapsed(originalSeconds)} — you can still replay it."
        }
        else -> {
            supportingColor = ext.success
            supportingText = "Valid ${parsed.difficulty.label} seed ready to load."
        }
    }

    GridlineDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(GridlineSpacing.gutterXl)) {
                Text(
                    text = "Enter Seed",
                    style = GridlineTypographyTokens.headlineMd,
                    color = scheme.onSurface,
                )
                Spacer(modifier = Modifier.height(GridlineSpacing.gutterXs))
                Text(
                    text = "Play the exact same puzzle generated on any device.",
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(GridlineSpacing.gutterLg))

                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { next ->
                        val normalized = next
                            .replace("\n", "")
                            .replace("\r", "")
                            .uppercase()
                        if (normalized.trim().length <= 12) {
                            rawInput = normalized
                        }
                    },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "M-8Q3X7T",
                            style = GridlineTypographyTokens.monoMd,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    },
                    textStyle = GridlineTypographyTokens.monoMd.copy(color = scheme.onSurface),
                    isError = !isBlank && parsed == null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (parsed != null) onLoadSeed(parsed.canonical)
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant,
                        errorBorderColor = scheme.error,
                    ),
                    shape = GridlineShapes.md,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
                Text(
                    text = supportingText,
                    style = GridlineTypographyTokens.bodyMd,
                    color = supportingColor,
                )

                Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                ) {
                    TactileSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    TactilePrimaryButton(
                        text = "Load Puzzle",
                        onClick = { parsed?.let { onLoadSeed(it.canonical) } },
                        enabled = parsed != null,
                        modifier = Modifier.weight(1f),
                    )
                }
        }
    }
}

@Composable
private fun ReplaceActiveGameDialog(
    activeGame: ActiveGame,
    onConfirmReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    GridlineDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(GridlineSpacing.gutterXl)) {
                Text(
                    text = "Replace active game?",
                    style = GridlineTypographyTokens.headlineMd,
                    color = scheme.onSurface,
                )
                Spacer(modifier = Modifier.height(GridlineSpacing.gutterSm))
                Text(
                    text = "Starting a new puzzle will replace your current ${activeGame.difficulty.label} game (${formatElapsed(activeGame.elapsedSeconds)} elapsed).",
                    style = GridlineTypographyTokens.bodyLg,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GridlineSpacing.gutterSm),
                ) {
                    TactileSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    TactilePrimaryButton(
                        text = "Start New",
                        onClick = onConfirmReplace,
                        modifier = Modifier.weight(1f),
                    )
                }
        }
    }
}
