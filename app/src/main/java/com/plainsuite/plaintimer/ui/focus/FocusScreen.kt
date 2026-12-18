package com.plainsuite.plaintimer.ui.focus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plainsuite.plaintimer.timer.TimerPhase
import com.plainsuite.plaintimer.timer.TimerStatus
import com.plainsuite.plaintimer.ui.components.DurationPickerModal
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDurationPicker: () -> Unit,
    onCloseDurationPicker: () -> Unit,
    onApplyDuration: (Int) -> Unit,
    onToggleManualPlayPause: () -> Unit,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val activeRingColor by animateColorAsState(
        targetValue = if (uiState.phase == TimerPhase.Focus) colors.primary else colors.secondary,
        animationSpec = tween(durationMillis = PlainMotion.StateChangeMs, easing = PlainMotion.EaseOut),
        label = "ringColor",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Bar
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
                text = "Timer",
                style = PlainTheme.typography.headlineMd,
                color = colors.onBackground,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(PlainRadius.md)
                        .background(colors.surface)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                        .clickable(role = Role.Button, onClick = onToggleTheme),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (uiState.isDarkTheme) PlainIcons.Sun else PlainIcons.Moon,
                        contentDescription = "Toggle light or dark theme",
                        tint = colors.mutedText,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(PlainRadius.md)
                        .background(colors.surface)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                        .clickable(role = Role.Button, onClick = onOpenSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PlainIcons.Settings,
                        contentDescription = "Settings",
                        tint = colors.mutedText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Center Hero: Ultra-Thin 288dp Circular Progress Ring
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = PlainSpacing.pageMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier.size(288.dp),
                contentAlignment = Alignment.Center,
            ) {
                val diameterPx = maxWidth
                val timerTextStyle = if (diameterPx < 250.dp) {
                    PlainTheme.typography.displayTimerMobile.copy(fontSize = 26.sp, lineHeight = 34.sp)
                } else {
                    PlainTheme.typography.displayTimerMobile
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 2.dp.toPx()
                    val inset = 6.dp.toPx()
                    val arcDiameter = size.minDimension - inset * 2f
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(arcDiameter, arcDiameter)

                    drawCircle(
                        color = colors.border,
                        radius = arcDiameter / 2f,
                        center = center,
                        style = Stroke(width = strokeWidth),
                    )

                    val sweep = 360f * uiState.progress.coerceIn(0f, 1f)
                    if (sweep > 0f) {
                        drawArc(
                            color = activeRingColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Text(
                    text = uiState.formattedClock,
                    style = timerTextStyle,
                    color = colors.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = PlainSpacing.gutterLg),
                )
            }

            Spacer(modifier = Modifier.height(PlainSpacing.gutterLg))

            if (uiState.isManualMode) {
                ManualTimerControls(
                    status = uiState.status,
                    onTogglePlayPause = onToggleManualPlayPause,
                    onReset = onResetSession,
                )
            } else {
                // Quiet idle hint shown only while idle before a session starts
                Text(
                    text = if (uiState.showIdleHint) "Place phone face down to start" else "",
                    style = PlainTheme.typography.bodyMd,
                    color = colors.mutedText,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bottom Duration Pill
        val canAdjust = uiState.status == TimerStatus.Idle || uiState.status == TimerStatus.Completed
        Box(
            modifier = Modifier
                .padding(horizontal = PlainSpacing.pageMargin)
                .padding(bottom = PlainSpacing.gutterXl),
        ) {
            Box(
                modifier = Modifier
                    .clip(PlainRadius.full)
                    .background(colors.surface)
                    .border(PlainSpacing.hairline, colors.border, PlainRadius.full)
                    .clickable(
                        enabled = canAdjust,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenDurationPicker,
                    )
                    .padding(horizontal = PlainSpacing.gutterLg, vertical = PlainSpacing.gutterSm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = uiState.durationPillLabel,
                    style = PlainTheme.typography.monoSm,
                    color = if (canAdjust) colors.onSurface else colors.mutedText,
                )
            }
        }
    }

    if (uiState.showDurationPicker) {
        DurationPickerModal(
            initialDurationSeconds = uiState.totalDurationSeconds,
            onApply = onApplyDuration,
            onDismiss = onCloseDurationPicker,
        )
    }
}

@Composable
private fun ManualTimerControls(
    status: TimerStatus,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = PlainTheme.colors
    val isRunning = status == TimerStatus.Running
    val isPaused = status == TimerStatus.Paused || status == TimerStatus.PausedByFlipUp
    val showReset = isRunning || isPaused

    Row(
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val primaryModifier = Modifier
            .height(44.dp)
            .clip(PlainRadius.md)
            .then(
                if (isRunning) {
                    Modifier
                        .background(colors.surface)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                } else {
                    Modifier.background(colors.actionSolid)
                },
            )
            .clickable(role = Role.Button, onClick = onTogglePlayPause)
            .padding(horizontal = 20.dp)

        Row(
            modifier = primaryModifier,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isRunning) PlainIcons.Pause else PlainIcons.Play,
                contentDescription = null,
                tint = if (isRunning) colors.onSurface else colors.onActionSolid,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = when {
                    isRunning -> "Pause"
                    isPaused -> "Resume"
                    else -> "Start"
                },
                style = PlainTheme.typography.labelMd,
                color = if (isRunning) colors.onSurface else colors.onActionSolid,
            )
        }

        if (showReset) {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(PlainRadius.md)
                    .background(colors.surface)
                    .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                    .clickable(role = Role.Button, onClick = onReset)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = PlainIcons.Reset,
                    contentDescription = null,
                    tint = colors.mutedText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Reset",
                    style = PlainTheme.typography.labelMd,
                    color = colors.mutedText,
                )
            }
        }
    }
}
