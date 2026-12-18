package com.plainsuite.plaintimer.ui.settings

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.components.PlainLogoMark
import com.plainsuite.plaintimer.ui.components.PlainSwitch
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetManualMode: (Boolean) -> Unit,
    onSetStartFeedbackEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header with Back button + "Settings" matching Plain Notes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = PlainSpacing.pageMargin,
                    vertical = PlainSpacing.gutterMd,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(PlainRadius.md)
                    .clickable(role = Role.Button, onClick = onNavigateBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PlainIcons.Back,
                    contentDescription = "Back",
                    tint = colors.mutedText,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = "Settings",
                style = typography.headlineMd,
                color = colors.onBackground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = PlainSpacing.pageMargin,
                    vertical = PlainSpacing.gutterSm,
                ),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterLg),
        ) {
            // About Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PlainRadius.lg)
                    .background(colors.surface)
                    .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
                    .padding(PlainSpacing.gutterMd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
            ) {
                PlainLogoMark(size = 44.dp)
                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs)) {
                    Text(
                        text = "Plain Timer",
                        style = typography.titleSm,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "v0.1.0 · Plain Suite",
                        style = typography.monoSm,
                        color = colors.mutedText,
                    )
                }
            }

            // Preferences Section
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                // Theme Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainRadius.lg)
                        .background(colors.surface)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
                        .padding(
                            horizontal = PlainSpacing.gutterMd,
                            vertical = PlainSpacing.gutterMd - 2.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Theme",
                        style = typography.titleSm,
                        color = colors.onSurface,
                    )

                    Row(
                        modifier = Modifier
                            .clip(PlainRadius.full)
                            .background(colors.background)
                            .border(PlainSpacing.hairline, colors.border, PlainRadius.full)
                            .padding(PlainSpacing.gutterXs),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
                    ) {
                        ThemePolarityPill(
                            label = "Dark",
                            selected = uiState.isDarkTheme,
                            onClick = { onSetDarkTheme(true) },
                        )
                        ThemePolarityPill(
                            label = "Light",
                            selected = !uiState.isDarkTheme,
                            onClick = { onSetDarkTheme(false) },
                        )
                    }
                }

                // Manual Timer Mode Row
                SettingsToggleRow(
                    title = "Show Manual Play Button",
                    subtitle = "Control the timer with a play/pause button instead of flipping your phone face down.",
                    checked = uiState.manualMode,
                    onCheckedChange = onSetManualMode,
                )

                // Start Feedback Row
                SettingsToggleRow(
                    title = "Sound & Vibrate on Flip",
                    subtitle = "Play a subtle chime and haptic pulse when a session starts face down.",
                    checked = uiState.startFeedbackEnabled,
                    onCheckedChange = onSetStartFeedbackEnabled,
                )
            }

            Spacer(modifier = Modifier.height(PlainSpacing.gutterLg))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PlainRadius.lg)
            .background(colors.surface)
            .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(PlainSpacing.gutterMd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
        ) {
            Text(
                text = title,
                style = typography.titleSm,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                style = typography.labelSm,
                color = colors.mutedText,
            )
        }

        PlainSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun ThemePolarityPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Box(
        modifier = Modifier
            .clip(PlainRadius.full)
            .background(if (selected) colors.surface else Color.Transparent)
            .then(
                if (selected) Modifier.border(PlainSpacing.hairline, colors.primary, PlainRadius.full)
                else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = PlainSpacing.gutterMd, vertical = PlainSpacing.gutterXs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = if (selected) colors.onSurface else colors.mutedText,
        )
    }
}
