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
import com.plainsuite.plaintimer.ui.settings.SettingsScreen
import com.plainsuite.plaintimer.ui.settings.SettingsViewModel
import com.plainsuite.plaintimer.ui.splash.BootSplashScreen
import com.plainsuite.plaintimer.ui.theme.PlainMotion
import com.plainsuite.plaintimer.ui.theme.PlainTheme
import kotlinx.coroutines.delay

private const val ROUTE_SETTINGS = "settings"

@Composable
fun PlainTimerApp(app: PlainTimerApplication) {
    val focusViewModel: FocusViewModel = viewModel(
        factory = FocusViewModel.Factory(app.preferencesRepository, app.timerCoordinator),
    )
    val audioViewModel: AudioViewModel = viewModel(
        factory = AudioViewModel.Factory(app.preferencesRepository, app.audioController),
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(app.preferencesRepository),
    )

    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val audioState by audioViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null ||
        currentRoute == PlainTab.Focus.route ||
        currentRoute == PlainTab.Audio.route
    val currentTab = if (currentRoute == PlainTab.Audio.route) {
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
                        onOpenSettings = {
                            navController.navigate(ROUTE_SETTINGS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenDurationPicker = focusViewModel::openDurationPicker,
                        onCloseDurationPicker = focusViewModel::closeDurationPicker,
                        onPreviewDuration = focusViewModel::previewDuration,
                        onApplyDuration = focusViewModel::applyDuration,
                        onToggleManualPlayPause = focusViewModel::toggleManualPlayPause,
                        onResetSession = focusViewModel::endSession,
                    )
                }

                composable(PlainTab.Audio.route) {
                    AudioScreen(
                        uiState = audioState,
                        onToggleSync = audioViewModel::toggleSyncWithTimer,
                        onToggleAmbient = audioViewModel::toggleAmbientTrack,
                        onAmbientVolumeChange = audioViewModel::setAmbientVolume,
                        onImportAmbient = audioViewModel::importAmbientTrack,
                        onRenameAmbient = audioViewModel::renameAmbientTrack,
                        onDeleteAmbient = audioViewModel::deleteAmbientTrack,
                        onYoutubeUrlChange = audioViewModel::updateYoutubeUrl,
                        onLoadYoutubeUrl = audioViewModel::loadYoutubeUrl,
                        onPreviousTrack = audioViewModel::previousYoutubeTrack,
                        onTogglePlayPause = audioViewModel::toggleYoutubePlayPause,
                        onNextTrack = audioViewModel::nextYoutubeTrack,
                        onYoutubeVolumeChange = audioViewModel::setYoutubeVolume,
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        uiState = settingsState,
                        onNavigateBack = { navController.popBackStack() },
                        onSetThemeMode = settingsViewModel::setThemeMode,
                        onSetManualMode = settingsViewModel::setManualMode,
                        onSetStartFeedbackEnabled = settingsViewModel::setStartFeedbackEnabled,
                    )
                }
            }

            if (showBottomBar) {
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
        }

        // Flip-Up Interruption Guard Overlay (hidden in manual mode)
        AnimatedVisibility(
            visible = !focusState.isManualMode && focusState.status == TimerStatus.PausedByFlipUp,
            enter = fadeIn(tween(PlainMotion.SurfaceEnterMs, easing = PlainMotion.SurfaceEnterEasing)),
            exit = fadeOut(tween(PlainMotion.SurfaceExitMs, easing = PlainMotion.SurfaceExitEasing)),
        ) {
            InterruptionOverlay(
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
