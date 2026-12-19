package com.plainsuite.plaintimer.ui.audio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.plainsuite.plaintimer.audio.AmbientTrack
import com.plainsuite.plaintimer.timer.DurationFormatter
import com.plainsuite.plaintimer.ui.components.PlainSlider
import com.plainsuite.plaintimer.ui.components.PlainSwitch
import com.plainsuite.plaintimer.ui.components.PlainTopBar
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

private const val FREESOUND_URL = "https://freesound.org"

private sealed interface AmbientGridItem {
    data class Track(val track: AmbientTrack) : AmbientGridItem
    data object AddButton : AmbientGridItem
}

@Composable
fun AudioScreen(
    uiState: AudioUiState,
    onToggleSync: (Boolean) -> Unit,
    onToggleAmbient: (String) -> Unit,
    onAmbientVolumeChange: (String, Float) -> Unit,
    onImportAmbient: (Uri) -> Unit,
    onRenameAmbient: (String, String) -> Unit,
    onDeleteAmbient: (String) -> Unit,
    onYoutubeUrlChange: (String) -> Unit,
    onLoadYoutubeUrl: () -> Unit,
    onPreviousTrack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onYoutubeVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var renamingTrack by remember { mutableStateOf<AmbientTrack?>(null) }
    var deletingTrack by remember { mutableStateOf<AmbientTrack?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportAmbient(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        PlainTopBar(
            title = "Audio",
            actions = {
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
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = PlainSpacing.gutterMd, vertical = PlainSpacing.gutterSm),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterLg),
        ) {
            // Section 1 — Track 1: Ambient Sounds (Built-in Rain + User Imports + Add Sound)
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                Text(
                    text = "Ambient Sounds",
                    style = PlainTheme.typography.labelSm,
                    color = colors.mutedText,
                )

                val gridItems: List<AmbientGridItem> = buildList {
                    uiState.ambientTracks.forEach { add(AmbientGridItem.Track(it)) }
                    add(AmbientGridItem.AddButton)
                }
                val rows = gridItems.chunked(2)

                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
                        ) {
                            rowItems.forEach { item ->
                                when (item) {
                                    is AmbientGridItem.Track -> AmbientTrackCard(
                                        track = item.track,
                                        onToggle = { onToggleAmbient(item.track.id) },
                                        onVolumeChange = { onAmbientVolumeChange(item.track.id, it) },
                                        onRenameClick = { renamingTrack = item.track },
                                        onDeleteClick = { deletingTrack = item.track },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )

                                    AmbientGridItem.AddButton -> AddSoundCard(
                                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (!uiState.ambientError.isNullOrBlank()) {
                    Text(
                        text = uiState.ambientError,
                        style = PlainTheme.typography.labelSm,
                        color = colors.warning,
                    )
                }

                // Quiet helper link to freesound.org
                Row(
                    modifier = Modifier
                        .padding(top = PlainSpacing.gutterXs)
                        .clip(PlainRadius.sm)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(FREESOUND_URL))
                                context.startActivity(intent)
                            }
                        }
                        .padding(vertical = PlainSpacing.gutterXs),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Find free ambient loops on freesound.org",
                        style = PlainTheme.typography.labelSm,
                        color = colors.mutedText,
                    )
                    Icon(
                        imageVector = PlainIcons.ExternalLink,
                        contentDescription = "Open freesound.org in browser",
                        tint = colors.mutedText,
                        modifier = Modifier.size(12.dp),
                    )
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

    renamingTrack?.let { track ->
        RenameAmbientDialog(
            initialTitle = track.title,
            onConfirm = { newTitle ->
                onRenameAmbient(track.id, newTitle)
                renamingTrack = null
            },
            onDismiss = { renamingTrack = null },
        )
    }

    deletingTrack?.let { track ->
        DeleteAmbientDialog(
            title = track.title,
            onConfirm = {
                onDeleteAmbient(track.id)
                deletingTrack = null
            },
            onDismiss = { deletingTrack = null },
        )
    }
}

@Composable
private fun AmbientTrackCard(
    track: AmbientTrack,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val animSpec = tween<Color>(
        durationMillis = PlainMotion.StateChangeMs,
        easing = PlainMotion.EaseOut,
    )

    val borderColor by animateColorAsState(
        targetValue = if (track.enabled && !track.isMissing) colors.primary else colors.border,
        animationSpec = animSpec,
        label = "ambientBorder",
    )
    val iconColor by animateColorAsState(
        targetValue = if (track.enabled && !track.isMissing) colors.primary else colors.mutedText,
        animationSpec = animSpec,
        label = "ambientIcon",
    )

    Column(
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(PlainRadius.lg)
            .background(colors.surface)
            .border(PlainSpacing.hairline, borderColor, PlainRadius.lg)
            .padding(PlainSpacing.gutterMd),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle,
                    ),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (track.isBuiltIn) PlainIcons.Rain else PlainIcons.MusicNote,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = track.title,
                    style = PlainTheme.typography.titleSm,
                    color = if (track.isMissing) colors.mutedText else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!track.isBuiltIn) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(PlainRadius.sm)
                            .clickable(onClick = onRenameClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PlainIcons.Edit,
                            contentDescription = "Rename ${track.title}",
                            tint = colors.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(PlainRadius.sm)
                            .clickable(onClick = onDeleteClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PlainIcons.Trash,
                            contentDescription = "Delete ${track.title}",
                            tint = colors.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        if (track.isMissing) {
            Text(
                text = if (track.isBuiltIn) "Audio file missing" else "File unavailable",
                style = PlainTheme.typography.labelSm,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = PlainSpacing.gutterXs),
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.gutterMd))

        PlainSlider(
            value = track.volume,
            onValueChange = onVolumeChange,
            enabled = track.enabled && !track.isMissing,
        )
    }
}

@Composable
private fun AddSoundCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val dashColor = colors.border

    Box(
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(PlainRadius.lg)
            .background(Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = PlainSpacing.hairline.toPx()
            val dashPx = 5.dp.toPx()
            val gapPx = 4.dp.toPx()
            val cornerPx = 16.dp.toPx()
            drawRoundRect(
                color = dashColor,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f),
                ),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
            modifier = Modifier.padding(PlainSpacing.gutterMd),
        ) {
            Icon(
                imageVector = PlainIcons.Plus,
                contentDescription = "Add custom ambient sound",
                tint = colors.mutedText,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "Add Sound",
                style = PlainTheme.typography.labelMd,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RenameAmbientDialog(
    initialTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PlainTheme.colors
    var text by remember(initialTitle) { mutableStateOf(initialTitle) }
    val canSave = text.trim().isNotEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.92f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = PlainSpacing.pageMargin),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(PlainRadius.lg)
                    .background(colors.surface)
                    .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(PlainSpacing.gutterLg),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
            ) {
                Text(
                    text = "Rename Sound",
                    style = PlainTheme.typography.headlineMd,
                    color = colors.onSurface,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainRadius.md)
                        .background(colors.background)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                        .padding(horizontal = PlainSpacing.gutterMd, vertical = 12.dp),
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = "Sound name",
                            style = PlainTheme.typography.bodyMd,
                            color = colors.mutedText,
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        textStyle = PlainTheme.typography.bodyMd.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSave) onConfirm(text.trim()) },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PlainRadius.md)
                            .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Cancel",
                            style = PlainTheme.typography.labelMd,
                            color = colors.mutedText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PlainRadius.md)
                            .background(if (canSave) colors.actionSolid else colors.actionSolid.copy(alpha = 0.4f))
                            .clickable(enabled = canSave) { onConfirm(text.trim()) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Save",
                            style = PlainTheme.typography.labelMd,
                            color = colors.onActionSolid,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteAmbientDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PlainTheme.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.92f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = PlainSpacing.pageMargin),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(PlainRadius.lg)
                    .background(colors.surface)
                    .border(PlainSpacing.hairline, colors.border, PlainRadius.lg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(PlainSpacing.gutterLg),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
            ) {
                Text(
                    text = "Remove Sound",
                    style = PlainTheme.typography.headlineMd,
                    color = colors.onSurface,
                )
                Text(
                    text = "Remove \"$title\" from your ambient sounds? The imported copy will be deleted.",
                    style = PlainTheme.typography.bodyMd,
                    color = colors.mutedText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PlainRadius.md)
                            .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Cancel",
                            style = PlainTheme.typography.labelMd,
                            color = colors.mutedText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PlainRadius.md)
                            .background(colors.actionSolid)
                            .clickable(onClick = onConfirm)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Remove",
                            style = PlainTheme.typography.labelMd,
                            color = colors.onActionSolid,
                        )
                    }
                }
            }
        }
    }
}
