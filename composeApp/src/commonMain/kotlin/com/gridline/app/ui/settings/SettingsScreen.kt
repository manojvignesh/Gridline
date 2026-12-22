package com.gridline.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gridline.app.domain.Settings
import com.gridline.app.domain.ThemeMode
import com.gridline.app.theme.GridlineShapes
import com.gridline.app.theme.GridlineSpacing
import com.gridline.app.theme.GridlineTypographyTokens
import com.gridline.app.theme.LocalGridlineColors
import com.gridline.app.ui.components.GridlineIcons
import com.gridline.app.ui.components.GridlineSwitchRow
import com.gridline.app.ui.components.PillSegmentedTabs
import com.gridline.app.ui.components.TouchIconButton

@Composable
fun SettingsScreen(
    settings: Settings,
    onUpdateSettings: (Settings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    appVersion: String = "0.2.1",
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                text = "Settings",
                style = GridlineTypographyTokens.headlineMd,
                color = scheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterMd))

        // Group 1: Board Highlights
        SectionLabel("Board Highlights")
        SettingsCard {
            GridlineSwitchRow(
                title = "Highlight Row",
                description = "Shade cells across the selected row.",
                checked = settings.highlightRow,
                onCheckedChange = { onUpdateSettings(settings.copy(highlightRow = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Highlight Column",
                description = "Shade cells down the selected column.",
                checked = settings.highlightColumn,
                onCheckedChange = { onUpdateSettings(settings.copy(highlightColumn = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Highlight 3×3 Box",
                description = "Shade cells within the selected 3×3 box.",
                checked = settings.highlightBox,
                onCheckedChange = { onUpdateSettings(settings.copy(highlightBox = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Highlight Identical Numbers",
                description = "Emphasize matching digits and candidates on the board.",
                checked = settings.highlightIdentical,
                onCheckedChange = { onUpdateSettings(settings.copy(highlightIdentical = it)) },
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

        // Group 2: Assist & Checking
        SectionLabel("Assist & Checking")
        SettingsCard {
            GridlineSwitchRow(
                title = "Auto-check Mistakes",
                description = "Flag incorrect Normal entries immediately as you play.",
                checked = settings.autoCheck,
                onCheckedChange = { onUpdateSettings(settings.copy(autoCheck = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Auto Candidates",
                description = "Show legal candidates and update them as you place digits.",
                checked = settings.autoCandidates,
                onCheckedChange = { onUpdateSettings(settings.copy(autoCandidates = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Show Remaining Count",
                description = "Show how many of each digit are left on the keypad.",
                checked = settings.showRemainingCounts,
                onCheckedChange = { onUpdateSettings(settings.copy(showRemainingCounts = it)) },
            )
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

        // Group 3: Feedback & Appearance
        SectionLabel("Feedback & Appearance")
        SettingsCard {
            GridlineSwitchRow(
                title = "Sound on Completion",
                description = "Play a calm chime when a puzzle is solved.",
                checked = settings.soundOnCompletion,
                onCheckedChange = { onUpdateSettings(settings.copy(soundOnCompletion = it)) },
            )
            SettingsDivider()
            GridlineSwitchRow(
                title = "Haptic Feedback",
                description = "Use subtle vibration on taps and completion.",
                checked = settings.hapticFeedback,
                onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedback = it)) },
            )
            SettingsDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GridlineSpacing.gutterLg, vertical = 14.dp),
            ) {
                Text(
                    text = "Theme",
                    style = GridlineTypographyTokens.titleMd,
                    color = scheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Choose Light, true-black Dark, or follow the system.",
                    style = GridlineTypographyTokens.bodyMd,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(GridlineSpacing.gutterMd))
                PillSegmentedTabs(
                    options = ThemeMode.entries,
                    selected = settings.themeMode,
                    label = { mode ->
                        when (mode) {
                            ThemeMode.SYSTEM -> "System"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                        }
                    },
                    onSelect = { mode -> onUpdateSettings(settings.copy(themeMode = mode)) },
                )
            }
        }

        Spacer(modifier = Modifier.height(GridlineSpacing.gutterXl))

        Text(
            text = "Gridline · v$appVersion",
            style = GridlineTypographyTokens.labelMd,
            color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = GridlineSpacing.section),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = GridlineTypographyTokens.labelLg,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(
            start = GridlineSpacing.gutterXs,
            bottom = GridlineSpacing.gutterSm,
        ),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GridlineShapes.xl,
        color = LocalGridlineColors.current.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = GridlineSpacing.gutterLg),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
