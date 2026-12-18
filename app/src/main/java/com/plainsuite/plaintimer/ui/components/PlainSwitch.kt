package com.plainsuite.plaintimer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainRadius
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun PlainSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors
    val animSpec = tween<androidx.compose.ui.graphics.Color>(
        durationMillis = PlainMotion.StateChangeMs,
        easing = PlainMotion.EaseOut,
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surface,
        animationSpec = animSpec,
        label = "switchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.onPrimary else colors.mutedText,
        animationSpec = animSpec,
        label = "switchThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(
            durationMillis = PlainMotion.StateChangeMs,
            easing = PlainMotion.EaseOut,
        ),
        label = "switchOffset",
    )

    val baseModifier = modifier
        .size(width = 44.dp, height = 24.dp)
        .clip(PlainRadius.full)
        .background(trackColor)
        .let { m ->
            if (checked) m else m.border(PlainSpacing.hairline, colors.border, PlainRadius.full)
        }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Switch,
            onClick = { onCheckedChange(!checked) },
        )
        .padding(4.dp)

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(PlainRadius.full)
                .background(thumbColor),
        )
    }
}
