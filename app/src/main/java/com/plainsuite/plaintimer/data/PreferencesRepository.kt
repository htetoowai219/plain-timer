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
import com.plainsuite.plaintimer.audio.AmbientTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.plainDataStore: DataStore<Preferences> by preferencesDataStore(name = "plain_timer_prefs")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class PlainTimerSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val durationSeconds: Int = 25 * 60,
    val manualMode: Boolean = false,
    val startFeedbackEnabled: Boolean = true,
    val syncWithTimer: Boolean = true,
    val rainEnabled: Boolean = true,
    val rainVolume: Float = AmbientTrack.DEFAULT_RAIN_VOLUME,
    val customAmbientTracks: List<AmbientTrack> = emptyList(),
    val youtubeUrl: String = "",
    val youtubeVolume: Float = 0.45f,
) {
    val ambientTracks: List<AmbientTrack>
        get() = buildList {
            add(AmbientTrack.builtInRain(enabled = rainEnabled, volume = rainVolume))
            addAll(customAmbientTracks)
        }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DURATION_SECONDS = intPreferencesKey("duration_seconds")
        val MANUAL_MODE = booleanPreferencesKey("manual_mode")
        val START_FEEDBACK_ENABLED = booleanPreferencesKey("start_feedback_enabled")
        val SYNC_WITH_TIMER = booleanPreferencesKey("sync_with_timer")
        val RAIN_ENABLED = booleanPreferencesKey("ambient_enabled_rain")
        val RAIN_VOLUME = floatPreferencesKey("ambient_volume_rain")
        val CUSTOM_AMBIENT_TRACKS = stringPreferencesKey("custom_ambient_tracks")
        val YOUTUBE_URL = stringPreferencesKey("youtube_url")
        val YOUTUBE_VOLUME = floatPreferencesKey("youtube_volume")
    }

    val settings: Flow<PlainTimerSettings> = context.plainDataStore.data.map { prefs ->
        val defaults = PlainTimerSettings()
        PlainTimerSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            durationSeconds = (prefs[Keys.DURATION_SECONDS] ?: defaults.durationSeconds).coerceAtLeast(1),
            manualMode = prefs[Keys.MANUAL_MODE] ?: defaults.manualMode,
            startFeedbackEnabled = prefs[Keys.START_FEEDBACK_ENABLED] ?: defaults.startFeedbackEnabled,
            syncWithTimer = prefs[Keys.SYNC_WITH_TIMER] ?: defaults.syncWithTimer,
            rainEnabled = prefs[Keys.RAIN_ENABLED] ?: defaults.rainEnabled,
            rainVolume = (prefs[Keys.RAIN_VOLUME] ?: defaults.rainVolume).coerceIn(0f, 1f),
            customAmbientTracks = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS]),
            youtubeUrl = prefs[Keys.YOUTUBE_URL] ?: defaults.youtubeUrl,
            youtubeVolume = (prefs[Keys.YOUTUBE_VOLUME] ?: defaults.youtubeVolume).coerceIn(0f, 1f),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.plainDataStore.edit { it[Keys.THEME_MODE] = mode.key }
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

    suspend fun setAmbientEnabled(trackId: String, enabled: Boolean) {
        context.plainDataStore.edit { prefs ->
            if (trackId == AmbientTrack.BUILTIN_RAIN_ID) {
                prefs[Keys.RAIN_ENABLED] = enabled
            } else {
                val updated = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS]).map { track ->
                    if (track.id == trackId) track.copy(enabled = enabled) else track
                }
                prefs[Keys.CUSTOM_AMBIENT_TRACKS] = encodeCustomTracks(updated)
            }
        }
    }

    suspend fun setAmbientVolume(trackId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        context.plainDataStore.edit { prefs ->
            if (trackId == AmbientTrack.BUILTIN_RAIN_ID) {
                prefs[Keys.RAIN_VOLUME] = clamped
            } else {
                val updated = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS]).map { track ->
                    if (track.id == trackId) track.copy(volume = clamped) else track
                }
                prefs[Keys.CUSTOM_AMBIENT_TRACKS] = encodeCustomTracks(updated)
            }
        }
    }

    suspend fun addCustomAmbientTrack(track: AmbientTrack) {
        context.plainDataStore.edit { prefs ->
            val current = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS])
            val updated = current + track.copy(isBuiltIn = false, volume = track.volume.coerceIn(0f, 1f))
            prefs[Keys.CUSTOM_AMBIENT_TRACKS] = encodeCustomTracks(updated)
        }
    }

    suspend fun renameCustomAmbientTrack(trackId: String, newTitle: String) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isEmpty()) return
        context.plainDataStore.edit { prefs ->
            val updated = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS]).map { track ->
                if (track.id == trackId) track.copy(title = cleanTitle) else track
            }
            prefs[Keys.CUSTOM_AMBIENT_TRACKS] = encodeCustomTracks(updated)
        }
    }

    suspend fun removeCustomAmbientTrack(trackId: String): AmbientTrack? {
        var removed: AmbientTrack? = null
        context.plainDataStore.edit { prefs ->
            val current = decodeCustomTracks(prefs[Keys.CUSTOM_AMBIENT_TRACKS])
            removed = current.firstOrNull { it.id == trackId }
            val updated = current.filterNot { it.id == trackId }
            prefs[Keys.CUSTOM_AMBIENT_TRACKS] = encodeCustomTracks(updated)
        }
        return removed
    }

    suspend fun setYoutubeUrl(url: String) {
        context.plainDataStore.edit { it[Keys.YOUTUBE_URL] = url }
    }

    suspend fun setYoutubeVolume(volume: Float) {
        context.plainDataStore.edit { it[Keys.YOUTUBE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    private fun decodeCustomTracks(raw: String?): List<AmbientTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() } ?: "Custom Sound"
                    val filePath = obj.optString("filePath").takeIf { it.isNotBlank() } ?: continue
                    val volume = obj.optDouble("volume", AmbientTrack.DEFAULT_VOLUME.toDouble())
                        .toFloat()
                        .coerceIn(0f, 1f)
                    val enabled = obj.optBoolean("enabled", false)
                    add(
                        AmbientTrack(
                            id = id,
                            title = title,
                            isBuiltIn = false,
                            filePath = filePath,
                            enabled = enabled,
                            volume = volume,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCustomTracks(tracks: List<AmbientTrack>): String {
        val array = JSONArray()
        tracks.forEach { track ->
            val obj = JSONObject().apply {
                put("id", track.id)
                put("title", track.title)
                put("filePath", track.filePath.orEmpty())
                put("volume", track.volume.toDouble())
                put("enabled", track.enabled)
            }
            array.put(obj)
        }
        return array.toString()
    }
}
