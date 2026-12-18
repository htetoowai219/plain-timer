package com.plainsuite.plaintimer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

enum class PlainTab(val route: String, val label: String) {
    Focus("focus", "Focus"),
    Audio("audio", "Audio"),
}

@Composable
fun PlainBottomBar(
    currentTab: PlainTab,
    onSelectTab: (PlainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navSurface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlainSpacing.hairline)
                .background(colors.border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            PlainTab.entries.forEach { tab ->
                val isSelected = tab == currentTab
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onSurface else colors.mutedText,
                    animationSpec = tween(
                        durationMillis = PlainMotion.StateChangeMs,
                        easing = PlainMotion.EaseOut,
                    ),
                    label = "tabColor",
                )
                val icon = when (tab) {
                    PlainTab.Focus -> PlainIcons.FocusTab
                    PlainTab.Audio -> PlainIcons.AudioTab
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(vertical = PlainSpacing.gutterMd),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = tab.label,
                        style = PlainTheme.typography.labelSm,
                        color = contentColor,
                    )
                }
            }
        }
    }
}
