package com.plainsuite.plaintimer.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plaintimer.data.PreferencesRepository
import com.plainsuite.plaintimer.data.ThemeMode
import com.plainsuite.plaintimer.timer.DurationFormatter
import com.plainsuite.plaintimer.timer.TimerCoordinator
import com.plainsuite.plaintimer.timer.TimerPhase
import com.plainsuite.plaintimer.timer.TimerStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
    val formattedClock: String = "00:25:00",
    val durationPillLabel: String = "25 min",
    val totalDurationSeconds: Int = 25 * 60,
    val remainingMillis: Long = 25 * 60 * 1000L,
    val progress: Float = 1f,
    val status: TimerStatus = TimerStatus.Idle,
    val phase: TimerPhase = TimerPhase.Focus,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isManualMode: Boolean = false,
    val showIdleHint: Boolean = true,
    val showDurationPicker: Boolean = false,
)

class FocusViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val timerCoordinator: TimerCoordinator,
) : ViewModel() {

    private val showPicker = MutableStateFlow(false)

    val uiState: StateFlow<FocusUiState> = combine(
        timerCoordinator.timerState,
        preferencesRepository.settings,
        showPicker,
    ) { timer, settings, pickerOpen ->
        FocusUiState(
            formattedClock = DurationFormatter.formatClock(timer.remainingMillis),
            durationPillLabel = DurationFormatter.formatPillLabel(timer.totalDurationSeconds),
            totalDurationSeconds = timer.totalDurationSeconds,
            remainingMillis = timer.remainingMillis,
            progress = timer.progress,
            status = timer.status,
            phase = timer.phase,
            themeMode = settings.themeMode,
            isManualMode = settings.manualMode,
            showIdleHint = !settings.manualMode && timer.status == TimerStatus.Idle,
            showDurationPicker = pickerOpen && (timer.status == TimerStatus.Idle || timer.status == TimerStatus.Completed),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FocusUiState(),
    )

    fun toggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        viewModelScope.launch {
            preferencesRepository.setThemeMode(nextMode)
        }
    }

    fun openDurationPicker() {
        val status = uiState.value.status
        if (status == TimerStatus.Idle || status == TimerStatus.Completed) {
            showPicker.value = true
        }
    }

    fun closeDurationPicker() {
        showPicker.value = false
    }

    fun previewDuration(seconds: Int) {
        timerCoordinator.previewDuration(seconds)
    }

    fun applyDuration(seconds: Int) {
        timerCoordinator.updateDuration(seconds)
        showPicker.value = false
    }

    fun toggleManualPlayPause() {
        timerCoordinator.toggleManualPlayPause()
    }

    fun resumeFocus() {
        timerCoordinator.resumeFromOverlay()
    }

    fun endSession() {
        timerCoordinator.endSession()
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val timerCoordinator: TimerCoordinator,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FocusViewModel(preferencesRepository, timerCoordinator) as T
        }
    }
}
