package com.plainsuite.plaintimer.ui.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.icons.PlainIcons
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun InterruptionOverlay(
    onResumeFocus: () -> Unit,
    onEndSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 0.95f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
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
                .padding(PlainSpacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterLg),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterMd),
            ) {
                Icon(
                    imageVector = PlainIcons.AlertTriangle,
                    contentDescription = null,
                    tint = colors.warning,
                    modifier = Modifier.size(24.dp),
                )

                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs)) {
                    Text(
                        text = "Session Paused",
                        style = PlainTheme.typography.headlineMd,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "Flip phone face down to resume, or end this session.",
                        style = PlainTheme.typography.bodyMd,
                        color = colors.mutedText,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterSm)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainRadius.md)
                        .background(colors.actionSolid)
                        .clickable(onClick = onResumeFocus)
                        .padding(vertical = PlainSpacing.gutterMd, horizontal = PlainSpacing.gutterLg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Resume Focus",
                        style = PlainTheme.typography.labelMd,
                        color = colors.onActionSolid,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainRadius.md)
                        .border(PlainSpacing.hairline, colors.border, PlainRadius.md)
                        .clickable(onClick = onEndSession)
                        .padding(vertical = PlainSpacing.gutterMd, horizontal = PlainSpacing.gutterLg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "End Session",
                        style = PlainTheme.typography.labelMd,
                        color = colors.mutedText,
                    )
                }
            }
        }
    }
}
