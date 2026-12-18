package com.plainsuite.plaintimer.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.plainsuite.plaintimer.ui.components.PlainLogoMark
import com.plainsuite.plaintimer.ui.theme.PlainSpacing
import com.plainsuite.plaintimer.ui.theme.PlainTheme

@Composable
fun BootSplashScreen(
    modifier: Modifier = Modifier,
) {
    val colors = PlainTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = PlainSpacing.pageMargin),
    ) {
        PlainLogoMark(
            size = 88.dp,
            modifier = Modifier.align(Alignment.Center),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = PlainSpacing.section),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.gutterXs),
        ) {
            Text(
                text = "Plain Timer",
                style = PlainTheme.typography.titleSm,
                color = colors.onBackground,
            )
            Text(
                text = "Plain Suite",
                style = PlainTheme.typography.labelSm,
                color = colors.mutedText,
            )
        }
    }
}
