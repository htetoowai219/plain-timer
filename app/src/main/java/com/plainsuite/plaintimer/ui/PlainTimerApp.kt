package com.plainsuite.plaintimer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.plainsuite.plaintimer.PlainTimerApplication
import com.plainsuite.plaintimer.timer.TimerStatus
import com.plainsuite.plaintimer.ui.audio.AudioScreen
import com.plainsuite.plaintimer.ui.audio.AudioViewModel
import com.plainsuite.plaintimer.ui.components.PlainBottomBar
import com.plainsuite.plaintimer.ui.components.PlainTab
import com.plainsuite.plaintimer.ui.focus.FocusScreen
import com.plainsuite.plaintimer.ui.focus.FocusViewModel
import com.plainsuite.plaintimer.ui.focus.InterruptionOverlay
import com.plainsuite.plaintimer.ui.splash.BootSplashScreen
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainTheme
import kotlinx.coroutines.delay

@Composable
fun PlainTimerApp(app: PlainTimerApplication) {
    val focusViewModel: FocusViewModel = viewModel(
        factory = FocusViewModel.Factory(app.preferencesRepository, app.timerCoordinator),
    )
    val audioViewModel: AudioViewModel = viewModel(
        factory = AudioViewModel.Factory(app.preferencesRepository, app.audioController),
    )

    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val audioState by audioViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = if (backStackEntry?.destination?.route == PlainTab.Audio.route) {
        PlainTab.Audio
    } else {
        PlainTab.Focus
    }

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(550L)
        showSplash = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = PlainTab.Focus.route,
                enterTransition = {
                    fadeIn(tween(PlainMotion.StateChangeMs, easing = PlainMotion.EaseOut))
                },
                exitTransition = {
                    fadeOut(tween(PlainMotion.StateChangeMs, easing = PlainMotion.EaseOut))
                },
                modifier = Modifier.weight(1f),
            ) {
                composable(PlainTab.Focus.route) {
                    FocusScreen(
                        uiState = focusState,
                        onToggleTheme = focusViewModel::toggleTheme,
                        onOpenDurationPicker = focusViewModel::openDurationPicker,
                        onCloseDurationPicker = focusViewModel::closeDurationPicker,
                        onApplyDuration = focusViewModel::applyDuration,
                    )
                }

                composable(PlainTab.Audio.route) {
                    AudioScreen(
                        uiState = audioState,
                        onToggleSync = audioViewModel::toggleSyncWithTimer,
                        onToggleAmbient = audioViewModel::toggleAmbientChannel,
                        onAmbientVolumeChange = audioViewModel::setAmbientVolume,
                        onYoutubeUrlChange = audioViewModel::updateYoutubeUrl,
                        onLoadYoutubeUrl = audioViewModel::loadYoutubeUrl,
                        onPreviousTrack = audioViewModel::previousYoutubeTrack,
                        onTogglePlayPause = audioViewModel::toggleYoutubePlayPause,
                        onNextTrack = audioViewModel::nextYoutubeTrack,
                        onYoutubeVolumeChange = audioViewModel::setYoutubeVolume,
                    )
                }
            }

            PlainBottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    if (tab != currentTab) {
                        navController.navigate(tab.route) {
                            popUpTo(PlainTab.Focus.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        }

        // Flip-Up Interruption Guard Overlay
        AnimatedVisibility(
            visible = focusState.status == TimerStatus.PausedByFlipUp,
            enter = fadeIn(tween(PlainMotion.SurfaceEnterMs, easing = PlainMotion.SurfaceEnterEasing)),
            exit = fadeOut(tween(PlainMotion.SurfaceExitMs, easing = PlainMotion.SurfaceExitEasing)),
        ) {
            InterruptionOverlay(
                onResumeFocus = focusViewModel::resumeFocus,
                onEndSession = focusViewModel::endSession,
            )
        }

        // Matching Compose Boot Splash transition
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(0)),
            exit = fadeOut(tween(PlainMotion.SurfaceExitMs, easing = PlainMotion.SurfaceExitEasing)),
        ) {
            BootSplashScreen()
        }
    }
}
