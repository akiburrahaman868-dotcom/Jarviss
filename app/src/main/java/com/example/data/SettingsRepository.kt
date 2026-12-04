package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val VOICE_LANG = stringPreferencesKey("voice_language_code")
        val REPLY_LANG = stringPreferencesKey("reply_language_code")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val SHOW_FLOATING_HUD = booleanPreferencesKey("show_floating_hud")
    }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            voiceLanguageCode = prefs[Keys.VOICE_LANG] ?: VoiceLanguage.BENGALI_BD.code,
            replyLanguageCode = prefs[Keys.REPLY_LANG] ?: "auto",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.98f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            showFloatingHud = prefs[Keys.SHOW_FLOATING_HUD] ?: true
        )
    }

    suspend fun updateVoiceLanguage(code: String) {
        context.jarvisDataStore.edit { it[Keys.VOICE_LANG] = code }
    }

    suspend fun updateReplyLanguage(code: String) {
        context.jarvisDataStore.edit { it[Keys.REPLY_LANG] = code }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun updateSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateShowFloatingHud(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SHOW_FLOATING_HUD] = enabled }
    }
}
