package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "localwire_preferences"
)

@Immutable
data class UserPreferences(
    val selectedMetroId: String = "nyc",
    val darkNewsroomEnabled: Boolean = false,
    val readerFontScaleIndex: Int = 1, // 0=Compact, 1=Standard, 2=Large, 3=XL
    val ttsSpeed: Float = 1.0f
) {
    val readerFontMultiplier: Float
        get() = when (readerFontScaleIndex) {
            0 -> 0.90f
            1 -> 1.00f
            2 -> 1.15f
            else -> 1.30f
        }
}

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val SELECTED_METRO_ID = stringPreferencesKey("selected_metro_id")
        val DARK_NEWSROOM = booleanPreferencesKey("dark_newsroom_enabled")
        val READER_FONT_SCALE = intPreferencesKey("reader_font_scale_index")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
    }

    val preferencesFlow: Flow<UserPreferences> =
        context.userPreferencesDataStore.data.map { prefs ->
            UserPreferences(
                selectedMetroId = prefs[Keys.SELECTED_METRO_ID] ?: "nyc",
                darkNewsroomEnabled = prefs[Keys.DARK_NEWSROOM] ?: false,
                readerFontScaleIndex = (prefs[Keys.READER_FONT_SCALE] ?: 1).coerceIn(0, 3),
                ttsSpeed = (prefs[Keys.TTS_SPEED] ?: 1.0f).coerceIn(0.8f, 1.75f)
            )
        }

    suspend fun setSelectedMetro(metroId: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SELECTED_METRO_ID] = metroId
        }
    }

    suspend fun setDarkNewsroom(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DARK_NEWSROOM] = enabled
        }
    }

    suspend fun setReaderFontScale(index: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.READER_FONT_SCALE] = index.coerceIn(0, 3)
        }
    }

    suspend fun setTtsSpeed(speed: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.TTS_SPEED] = speed.coerceIn(0.8f, 1.75f)
        }
    }
}
