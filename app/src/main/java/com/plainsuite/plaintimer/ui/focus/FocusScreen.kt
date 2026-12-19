package com.plainsuite.plaintimer.ui.focus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plainsuite.plaintimer.timer.DialMath
import com.plainsuite.plaintimer.timer.TimerPhase
import com.plainsuite.plaintimer.timer.TimerStatus
import com.plainsuite.plaintimer.ui.components.DurationPickerModal
import com.plainsuite.plaintimer.ui.components.PlainIconButton
import com.plainsuite.plaintimer.ui.components.PlainTopBar
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme
import kotlin.math.hypot

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    onToggleTheme: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDurationPicker: () -> Unit,
    onCloseDurationPicker: () -> Unit,
    onPreviewDuration: (Int) -> Unit,
    onApplyDuration: (Int) -> Unit,
    onToggleManualPlayPause: () -> Unit,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val activeRingColor by animateColorAsState(
        targetValue = if (uiState.phase == TimerPhase.Focus) colors.primary else colors.secondary,
        animationSpec = tween(durationMillis = PlainMotion.StateChangeMs, easing = PlainMotion.EaseOut),
        label = "ringColor",
    )

    val canAdjust = uiState.status == TimerStatus.Idle || uiState.status == TimerStatus.Completed
    val isRunning = uiState.status == TimerStatus.Running

    val animatedRemainingMs by animateFloatAsState(
        targetValue = uiState.remainingMillis.toFloat(),
        animationSpec = if (isRunning) {
            tween(durationMillis = 200, easing = LinearEasing)
        } else {
            tween(durationMillis = 0)
        },
        label = "dialUnwindMs",
    )

    val displaySeconds = if (isRunning) {
        animatedRemainingMs / 1000f
    } else {
        uiState.remainingMillis / 1000f
    }
    val arcState = remember(displaySeconds) { DialMath.computeArcState(displaySeconds) }

    val currentCanAdjust by rememberUpdatedState(canAdjust)
    val currentTotalSeconds by rememberUpdatedState(uiState.totalDurationSeconds)
    val currentOnPreviewDuration by rememberUpdatedState(onPreviewDuration)
    val currentOnApplyDuration by rememberUpdatedState(onApplyDuration)

    var isDraggingDial by remember { mutableStateOf(false) }
    var cumulativeDegrees by remember { mutableFloatStateOf(0f) }
    var prevClockDegrees by remember { mutableFloatStateOf(0f) }
    var lastSnappedMinutes by remember { mutableIntStateOf(25) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        PlainTopBar(
            title = "Timer",
            actions = {
                PlainIconButton(
                    icon = if (colors.isDark) PlainIcons.Sun else PlainIcons.Moon,
                    contentDescription = "Toggle light or dark theme",
                    onClick = { onToggleTheme(colors.isDark) },
                )
                PlainIconButton(
                    icon = PlainIcons.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                )
            },
        )

        // Center Hero: Interactive 288dp Circular Progress Dial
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
                val diameterDp = maxWidth
                val timerTextStyle = if (diameterDp < 250.dp) {
                    PlainTheme.typography.displayTimerMobile.copy(fontSize = 26.sp, lineHeight = 34.sp)
                } else {
                    PlainTheme.typography.displayTimerMobile
                }

                val insetPx = with(density) { 10.dp.toPx() }
                val grabSlopPx = with(density) { 48.dp.toPx() }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    if (!currentCanAdjust) return@detectDragGestures
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val trackRadius = (minOf(size.width, size.height) - insetPx * 2f) / 2f
                                    val dx = startOffset.x - centerX
                                    val dy = startOffset.y - centerY
                                    val dist = hypot(dx, dy)

                                    if (dist in (trackRadius - grabSlopPx)..(trackRadius + grabSlopPx)) {
                                        isDraggingDial = true
                                        prevClockDegrees = DialMath.pointToClockDegrees(dx, dy)
                                        val initialDeg = DialMath.degreesFromSeconds(
                                            currentTotalSeconds.toFloat(),
                                        ).coerceIn(DialMath.MIN_DRAG_DEGREES, DialMath.MAX_DRAG_DEGREES)
                                        cumulativeDegrees = initialDeg
                                        lastSnappedMinutes = DialMath.snapDegreesToMinutes(initialDeg)
                                    } else {
                                        isDraggingDial = false
                                    }
                                },
                                onDragEnd = {
                                    if (isDraggingDial) {
                                        isDraggingDial = false
                                        currentOnApplyDuration(lastSnappedMinutes * 60)
                                    }
                                },
                                onDragCancel = {
                                    if (isDraggingDial) {
                                        isDraggingDial = false
                                        currentOnApplyDuration(lastSnappedMinutes * 60)
                                    }
                                },
                                onDrag = { change, _ ->
                                    if (!isDraggingDial || !currentCanAdjust) return@detectDragGestures
                                    change.consume()

                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val dx = change.position.x - centerX
                                    val dy = change.position.y - centerY
                                    if (hypot(dx, dy) < 8f) return@detectDragGestures

                                    val currentClockDeg = DialMath.pointToClockDegrees(dx, dy)
                                    val deltaDeg = DialMath.shortestSignedDeltaDegrees(
                                        previousDegrees = prevClockDegrees,
                                        currentDegrees = currentClockDeg,
                                    )
                                    prevClockDegrees = currentClockDeg
                                    cumulativeDegrees = DialMath.accumulateDegrees(cumulativeDegrees, deltaDeg)

                                    val snappedMinutes = DialMath.snapDegreesToMinutes(cumulativeDegrees)
                                    if (snappedMinutes != lastSnappedMinutes) {
                                        lastSnappedMinutes = snappedMinutes
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnPreviewDuration(snappedMinutes * 60)
                                    }
                                },
                            )
                        },
                ) {
                    val strokeWidth = 2.dp.toPx()
                    val dotRadius = 6.5.dp.toPx() // 13dp flat solid Matcha handle dot
                    val arcDiameter = size.minDimension - insetPx * 2f
                    val trackRadius = arcDiameter / 2f
                    val topLeft = Offset(
                        x = center.x - trackRadius,
                        y = center.y - trackRadius,
                    )
                    val arcSize = Size(arcDiameter, arcDiameter)

                    // Base hairline ring track
                    drawCircle(
                        color = colors.border,
                        radius = trackRadius,
                        center = center,
                        style = Stroke(width = strokeWidth),
                    )

                    // Multi-hour base full lap (flat translucent Matcha, zero gradients/shadows)
                    if (arcState.baseFullLap) {
                        drawCircle(
                            color = activeRingColor.copy(alpha = 0.28f),
                            radius = trackRadius,
                            center = center,
                            style = Stroke(width = strokeWidth),
                        )
                    }

                    // Active progress / overflow arc from 12 o'clock clockwise
                    if (arcState.activeSweepDegrees > 0f) {
                        drawArc(
                            color = activeRingColor,
                            startAngle = -90f,
                            sweepAngle = arcState.activeSweepDegrees,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }

                    // Solid flat Matcha handle dot on the circular track
                    val (ux, uy) = DialMath.clockDegreesToUnitOffset(arcState.handleClockDegrees)
                    val dotCenter = Offset(
                        x = center.x + ux * trackRadius,
                        y = center.y + uy * trackRadius,
                    )
                    drawCircle(
                        color = activeRingColor,
                        radius = dotRadius,
                        center = dotCenter,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
                    modifier = Modifier.padding(horizontal = PlainSpacing.gutterLg),
                ) {
                    Text(
                        text = uiState.formattedClock,
                        style = timerTextStyle,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )

                    if (arcState.overflowHours > 0) {
                        Text(
                            text = "+${arcState.overflowHours}h",
                            style = PlainTheme.typography.monoSm,
                            color = activeRingColor,
                            modifier = Modifier
                                .clip(PlainRadius.full)
                                .background(colors.surface)
                                .border(PlainSpacing.hairline, colors.border, PlainRadius.full)
                                .padding(horizontal = PlainSpacing.gutterSm, vertical = 2.dp),
                        )
                    }
                }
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
