package com.plainsuite.plaintimer

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plaintimer.data.PlainTimerSettings
import com.plainsuite.plaintimer.data.ThemeMode
import com.plainsuite.plaintimer.timer.TimerStatus
import com.plainsuite.plaintimer.ui.PlainTimerApp
import com.plainsuite.plaintimer.ui.theme.PlainTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        val app = application as PlainTimerApplication

        setContent {
            val settings by app.preferencesRepository.settings.collectAsStateWithLifecycle(
                initialValue = PlainTimerSettings(),
            )
            val systemDark = isSystemInDarkTheme()
            val resolvedDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(resolvedDark) {
                val style = if (resolvedDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            PlainTheme(themeMode = settings.themeMode) {
                PlainTimerApp(app = app)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val app = application as PlainTimerApplication
        app.sensorEngine.startMonitoring()
    }

    override fun onStop() {
        super.onStop()
        val app = application as PlainTimerApplication
        val status = app.timerCoordinator.timerState.value.status
        val keepSensorsAlive = !app.timerCoordinator.isManualMode &&
            (status == TimerStatus.Running || status == TimerStatus.PausedByFlipUp)
        // Keep sensors alive while a face-down session is active or paused by flip-up so
        // flipping face-up / face-down continues working even when the screen turns off.
        if (!keepSensorsAlive) {
            app.sensorEngine.stopMonitoring()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
