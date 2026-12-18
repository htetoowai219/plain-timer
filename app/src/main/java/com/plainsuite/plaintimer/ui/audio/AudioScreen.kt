package com.plainsuite.plaintimer.ui.audio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.audio.AmbientChannel
import com.plainsuite.plaintimer.timer.DurationFormatter
import com.plainsuite.plaintimer.ui.components.PlainSlider
import com.plainsuite.plaintimer.ui.components.PlainSwitch
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun AudioScreen(
    uiState: AudioUiState,
    onToggleSync: (Boolean) -> Unit,
    onToggleAmbient: (AmbientChannel) -> Unit,
    onAmbientVolumeChange: (AmbientChannel, Float) -> Unit,
    onYoutubeUrlChange: (String) -> Unit,
    onLoadYoutubeUrl: () -> Unit,
    onPreviousTrack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onYoutubeVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(scrollState),
    ) {
        // Header: Audio + Sync with Timer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = PlainSpacing.pageMargin,
                    end = PlainSpacing.pageMargin,
                    top = PlainSpacing.gutterLg,
                    bottom = PlainSpacing.gutterMd,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Audio",
                style = PlainTheme.typography.headlineMd,
                color = colors.onBackground,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onToggleSync(!uiState.syncWithTimer) },
                ),
            ) {
                Text(
                    text = "Sync with Timer",
                    style = PlainTheme.typography.labelSm,
                    color = colors.mutedText,
                )
                PlainSwitch(
                    checked = uiState.syncWithTimer,
                    onCheckedChange = onToggleSync,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlainSpacing.pageMargin, vertical = PlainSpacing.gutterMd),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterLg),
        ) {
            // Section 1 — Track 1: Ambient Sounds (2x2 Grid)
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                Text(
                    text = "Ambient Sounds",
                    style = PlainTheme.typography.labelSm,
                    color = colors.mutedText,
                )

                val cards = uiState.ambientCards
                val rows = cards.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
                        ) {
                            rowItems.forEach { card ->
                                AmbientChannelCard(
                                    card = card,
                                    onToggle = { onToggleAmbient(card.channel) },
                                    onVolumeChange = { onAmbientVolumeChange(card.channel, it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Section 2 — Track 2: YouTube Playlist
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                Text(
                    text = "YouTube Playlist",
                    style = PlainTheme.typography.labelSm,
                    color = colors.mutedText,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainRadius.lg)
                        .background(colors.surface)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
                        .padding(PlainSpacing.gutterMd),
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
                ) {
                    // URL Input + Load Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(PlainRadius.md)
                                .background(colors.background)
                                .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                                .padding(
                                    horizontal = PlainSpacing.gutterMd,
                                    vertical = PlainSpacing.gutterSm + 2.dp,
                                ),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (uiState.youtube.urlInput.isEmpty()) {
                                Text(
                                    text = "Paste YouTube playlist link...",
                                    style = PlainTheme.typography.bodyMd,
                                    color = colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = uiState.youtube.urlInput,
                                onValueChange = onYoutubeUrlChange,
                                singleLine = true,
                                textStyle = PlainTheme.typography.bodyMd.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(onGo = { onLoadYoutubeUrl() }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(PlainRadius.md)
                                .background(colors.background)
                                .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                                .clickable(enabled = !uiState.youtube.isLoading, onClick = onLoadYoutubeUrl)
                                .padding(
                                    horizontal = PlainSpacing.gutterMd,
                                    vertical = PlainSpacing.gutterSm + 2.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (uiState.youtube.isLoading) "..." else "Load",
                                style = PlainTheme.typography.labelMd,
                                color = colors.onSurface,
                            )
                        }
                    }

                    if (!uiState.youtube.errorMessage.isNullOrBlank()) {
                        Text(
                            text = uiState.youtube.errorMessage,
                            style = PlainTheme.typography.labelSm,
                            color = colors.warning,
                        )
                    }

                    // Hairline divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PlainSpacing.hairline)
                            .background(colors.border),
                    )

                    // Compact Audio-Only Player Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = PlainSpacing.gutterSm),
                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
                        ) {
                            Text(
                                text = uiState.youtube.currentTitle,
                                style = PlainTheme.typography.titleSm,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val posStr = DurationFormatter.formatTrackTime(uiState.youtube.positionMs)
                            val durStr = DurationFormatter.formatTrackTime(uiState.youtube.durationMs)
                            Text(
                                text = "$posStr / $durStr",
                                style = PlainTheme.typography.monoSm,
                                color = colors.mutedText,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(PlainRadius.md)
                                    .clickable(enabled = uiState.youtube.hasTracks, onClick = onPreviousTrack),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PlainIcons.SkipPrevious,
                                    contentDescription = "Previous track",
                                    tint = if (uiState.youtube.hasTracks) colors.mutedText else colors.border,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(PlainRadius.md)
                                    .background(colors.background)
                                    .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                                    .clickable(enabled = uiState.youtube.hasTracks, onClick = onTogglePlayPause),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (uiState.youtube.isPlaying) PlainIcons.Pause else PlainIcons.Play,
                                    contentDescription = if (uiState.youtube.isPlaying) "Pause" else "Play",
                                    tint = if (uiState.youtube.hasTracks) colors.onSurface else colors.mutedText,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(PlainRadius.md)
                                    .clickable(enabled = uiState.youtube.hasTracks, onClick = onNextTrack),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PlainIcons.SkipNext,
                                    contentDescription = "Next track",
                                    tint = if (uiState.youtube.hasTracks) colors.mutedText else colors.border,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Independent Track 2 Volume Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = PlainIcons.Volume,
                            contentDescription = "Playlist volume",
                            tint = colors.mutedText,
                            modifier = Modifier.size(16.dp),
                        )
                        PlainSlider(
                            value = uiState.youtube.volume,
                            onValueChange = onYoutubeVolumeChange,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientChannelCard(
    card: AmbientCardUi,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val animSpec = tween<androidx.compose.ui.graphics.Color>(
        durationMillis = PlainMotion.StateChangeMs,
        easing = PlainMotion.EaseOut,
    )

    val borderColor by animateColorAsState(
        targetValue = if (card.enabled) colors.primary else colors.border,
        animationSpec = animSpec,
        label = "ambientBorder",
    )
    val iconColor by animateColorAsState(
        targetValue = if (card.enabled) colors.primary else colors.mutedText,
        animationSpec = animSpec,
        label = "ambientIcon",
    )

    Column(
        modifier = modifier
            .clip(PlainRadius.lg)
            .background(colors.surface)
            .border(PlainSpacing.hairline, borderColor, PlainRadius.lg)
            .padding(PlainSpacing.gutterMd),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle,
                ),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ambientIcon(card.channel),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = card.channel.label,
                style = PlainTheme.typography.titleSm,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.gutterMd))

        PlainSlider(
            value = card.volume,
            onValueChange = onVolumeChange,
            enabled = card.enabled,
        )
    }
}

private fun ambientIcon(channel: AmbientChannel): ImageVector = when (channel) {
    AmbientChannel.RAIN -> PlainIcons.Rain
    AmbientChannel.BROWN_NOISE -> PlainIcons.BrownNoise
    AmbientChannel.CAFE -> PlainIcons.Cafe
    AmbientChannel.WIND -> PlainIcons.Wind
}
