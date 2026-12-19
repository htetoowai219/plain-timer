package com.plainsuite.plaintimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme
import kotlinx.coroutines.launch

@Composable
fun DurationPickerModal(
    initialDurationSeconds: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PlainTheme.colors
    val safeInitial = initialDurationSeconds.coerceIn(5, 3 * 3600)
    var selectedHours by remember { mutableIntStateOf(safeInitial / 3600) }
    var selectedMinutes by remember { mutableIntStateOf((safeInitial % 3600) / 60) }
    var selectedSeconds by remember { mutableIntStateOf(safeInitial % 60) }

    val totalSelected = (selectedHours * 3600 + selectedMinutes * 60 + selectedSeconds).coerceAtMost(3 * 3600)
    val canApply = totalSelected > 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.95f))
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
                    .widthIn(max = 384.dp)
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
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterLg),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Set Duration",
                        style = PlainTheme.typography.headlineMd,
                        color = colors.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(PlainRadius.md)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = PlainIcons.Close,
                            contentDescription = "Close",
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // 3-Column Vertical Scroll-Snap Wheel (HH : MM : SS)
                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                    ) {
                        listOf("HH", "MM", "SS").forEach { unit ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = unit,
                                    style = PlainTheme.typography.labelSm,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Centered 44dp hairline selection band
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(PlainSpacing.hairline)
                                    .background(colors.border),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(PlainSpacing.hairline)
                                    .background(colors.border),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm),
                        ) {
                            WheelColumn(
                                maxValue = 3,
                                initialValue = selectedHours,
                                onValueChanged = { selectedHours = it },
                                modifier = Modifier.weight(1f),
                            )
                            WheelColumn(
                                maxValue = 59,
                                initialValue = selectedMinutes,
                                onValueChanged = { selectedMinutes = it },
                                modifier = Modifier.weight(1f),
                            )
                            WheelColumn(
                                maxValue = 59,
                                initialValue = selectedSeconds,
                                onValueChanged = { selectedSeconds = it },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PlainRadius.md)
                            .background(
                                if (canApply) colors.actionSolid else colors.actionSolid.copy(alpha = 0.4f),
                            )
                            .clickable(enabled = canApply) {
                                onApply(totalSelected.coerceAtLeast(1))
                            }
                            .padding(vertical = PlainSpacing.gutterMd, horizontal = PlainSpacing.gutterLg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Apply",
                            style = PlainTheme.typography.labelMd,
                            color = colors.onActionSolid,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PlainRadius.md)
                            .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = PlainSpacing.gutterMd, horizontal = PlainSpacing.gutterLg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Cancel",
                            style = PlainTheme.typography.labelMd,
                            color = colors.mutedText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelColumn(
    maxValue: Int,
    initialValue: Int,
    onValueChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val itemHeight = 44.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialValue.coerceIn(0, maxValue))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                listState.firstVisibleItemIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: listState.firstVisibleItemIndex
            }
        }
    }

    LaunchedEffect(centeredIndex) {
        onValueChanged(centeredIndex.coerceIn(0, maxValue))
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = 66.dp),
        modifier = modifier.height(176.dp),
    ) {
        items(count = maxValue + 1) { value ->
            val isSelected = value == centeredIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch {
                            listState.animateScrollToItem(value)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = value.toString().padStart(2, '0'),
                    style = PlainTheme.typography.monoWheel,
                    color = if (isSelected) colors.onSurface else colors.mutedText,
                )
            }
        }
    }
}
