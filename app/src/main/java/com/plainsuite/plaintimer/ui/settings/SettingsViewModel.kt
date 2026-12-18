package com.plainsuite.plaintimer.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plaintimer.data.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isDarkTheme: Boolean = true,
    val manualMode: Boolean = false,
    val startFeedbackEnabled: Boolean = true,
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = preferencesRepository.settings
        .map { settings ->
            SettingsUiState(
                isDarkTheme = settings.isDarkTheme,
                manualMode = settings.manualMode,
                startFeedbackEnabled = settings.startFeedbackEnabled,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsUiState(),
        )

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(isDark)
        }
    }

    fun setManualMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setManualMode(enabled)
        }
    }

    fun setStartFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setStartFeedbackEnabled(enabled)
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository) as T
        }
    }
}
