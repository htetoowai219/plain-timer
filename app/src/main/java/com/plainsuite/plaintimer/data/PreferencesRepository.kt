package com.plainsuite.plaintimer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.plainsuite.plaintimer.audio.AmbientChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.plainDataStore: DataStore<Preferences> by preferencesDataStore(name = "plain_timer_prefs")

data class PlainTimerSettings(
    val isDarkTheme: Boolean = true,
    val durationSeconds: Int = 25 * 60,
    val manualMode: Boolean = false,
    val startFeedbackEnabled: Boolean = true,
    val syncWithTimer: Boolean = true,
    val ambientEnabled: Map<AmbientChannel, Boolean> = mapOf(
        AmbientChannel.RAIN to true,
        AmbientChannel.BROWN_NOISE to false,
        AmbientChannel.CAFE to false,
        AmbientChannel.WIND to false,
    ),
    val ambientVolumes: Map<AmbientChannel, Float> = mapOf(
        AmbientChannel.RAIN to 0.65f,
        AmbientChannel.BROWN_NOISE to 0.40f,
        AmbientChannel.CAFE to 0.30f,
        AmbientChannel.WIND to 0.50f,
    ),
    val youtubeUrl: String = "",
    val youtubeVolume: Float = 0.45f,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val DURATION_SECONDS = intPreferencesKey("duration_seconds")
        val MANUAL_MODE = booleanPreferencesKey("manual_mode")
        val START_FEEDBACK_ENABLED = booleanPreferencesKey("start_feedback_enabled")
        val SYNC_WITH_TIMER = booleanPreferencesKey("sync_with_timer")
        val YOUTUBE_URL = stringPreferencesKey("youtube_url")
        val YOUTUBE_VOLUME = floatPreferencesKey("youtube_volume")

        fun ambientEnabled(channel: AmbientChannel) =
            booleanPreferencesKey("ambient_enabled_${channel.key}")

        fun ambientVolume(channel: AmbientChannel) =
            floatPreferencesKey("ambient_volume_${channel.key}")
    }

    val settings: Flow<PlainTimerSettings> = context.plainDataStore.data.map { prefs ->
        val defaults = PlainTimerSettings()
        PlainTimerSettings(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: defaults.isDarkTheme,
            durationSeconds = (prefs[Keys.DURATION_SECONDS] ?: defaults.durationSeconds).coerceAtLeast(1),
            manualMode = prefs[Keys.MANUAL_MODE] ?: defaults.manualMode,
            startFeedbackEnabled = prefs[Keys.START_FEEDBACK_ENABLED] ?: defaults.startFeedbackEnabled,
            syncWithTimer = prefs[Keys.SYNC_WITH_TIMER] ?: defaults.syncWithTimer,
            ambientEnabled = AmbientChannel.entries.associateWith { ch ->
                prefs[Keys.ambientEnabled(ch)] ?: (defaults.ambientEnabled[ch] ?: false)
            },
            ambientVolumes = AmbientChannel.entries.associateWith { ch ->
                (prefs[Keys.ambientVolume(ch)] ?: (defaults.ambientVolumes[ch] ?: 0.5f)).coerceIn(0f, 1f)
            },
            youtubeUrl = prefs[Keys.YOUTUBE_URL] ?: defaults.youtubeUrl,
            youtubeVolume = (prefs[Keys.YOUTUBE_VOLUME] ?: defaults.youtubeVolume).coerceIn(0f, 1f),
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.plainDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setDurationSeconds(seconds: Int) {
        context.plainDataStore.edit { it[Keys.DURATION_SECONDS] = seconds.coerceAtLeast(1) }
    }

    suspend fun setManualMode(enabled: Boolean) {
        context.plainDataStore.edit { it[Keys.MANUAL_MODE] = enabled }
    }

    suspend fun setStartFeedbackEnabled(enabled: Boolean) {
        context.plainDataStore.edit { it[Keys.START_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setSyncWithTimer(sync: Boolean) {
        context.plainDataStore.edit { it[Keys.SYNC_WITH_TIMER] = sync }
    }

    suspend fun setAmbientEnabled(channel: AmbientChannel, enabled: Boolean) {
        context.plainDataStore.edit { it[Keys.ambientEnabled(channel)] = enabled }
    }

    suspend fun setAmbientVolume(channel: AmbientChannel, volume: Float) {
        context.plainDataStore.edit { it[Keys.ambientVolume(channel)] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setYoutubeUrl(url: String) {
        context.plainDataStore.edit { it[Keys.YOUTUBE_URL] = url }
    }

    suspend fun setYoutubeVolume(volume: Float) {
        context.plainDataStore.edit { it[Keys.YOUTUBE_VOLUME] = volume.coerceIn(0f, 1f) }
    }
}
