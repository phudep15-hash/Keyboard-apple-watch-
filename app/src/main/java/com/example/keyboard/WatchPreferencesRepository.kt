package com.example.keyboard

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class WatchInputMode(val labelVi: String) {
    KEYBOARD("Phím"),
    DRAW("Vẽ chữ"),
    VOICE("Mic")
}

enum class VoiceLanguageOption(val label: String, val localeTag: String) {
    BILINGUAL("Việt + Anh", "vi-VN"),
    VIETNAMESE("Tiếng Việt", "vi-VN"),
    ENGLISH("English", "en-US")
}

enum class DrawGranularity(val label: String) {
    WORD("Nguyên chữ"),
    CHAR("Từng chữ")
}

data class WatchKeyboardPrefs(
    val lastMode: WatchInputMode = WatchInputMode.KEYBOARD,
    val telexEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val voiceLanguage: VoiceLanguageOption = VoiceLanguageOption.BILINGUAL,
    val drawGranularity: DrawGranularity = DrawGranularity.WORD
)

private val Context.watchPrefsDataStore by preferencesDataStore(name = "watchkey_prefs")

class WatchPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_MODE = stringPreferencesKey("last_mode")
        val TELEX_ENABLED = booleanPreferencesKey("telex_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val VOICE_LANG = stringPreferencesKey("voice_lang")
        val DRAW_GRANULARITY = stringPreferencesKey("draw_granularity")
    }

    val prefsFlow: Flow<WatchKeyboardPrefs> = context.watchPrefsDataStore.data.map { prefs ->
        WatchKeyboardPrefs(
            lastMode = prefs[Keys.LAST_MODE]?.let { name ->
                WatchInputMode.entries.firstOrNull { it.name == name }
            } ?: WatchInputMode.KEYBOARD,
            telexEnabled = prefs[Keys.TELEX_ENABLED] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            voiceLanguage = prefs[Keys.VOICE_LANG]?.let { name ->
                VoiceLanguageOption.entries.firstOrNull { it.name == name }
            } ?: VoiceLanguageOption.BILINGUAL,
            drawGranularity = prefs[Keys.DRAW_GRANULARITY]?.let { name ->
                DrawGranularity.entries.firstOrNull { it.name == name }
            } ?: DrawGranularity.WORD
        )
    }

    suspend fun setLastMode(mode: WatchInputMode) {
        context.watchPrefsDataStore.edit { it[Keys.LAST_MODE] = mode.name }
    }

    suspend fun setTelexEnabled(enabled: Boolean) {
        context.watchPrefsDataStore.edit { it[Keys.TELEX_ENABLED] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.watchPrefsDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setVoiceLanguage(option: VoiceLanguageOption) {
        context.watchPrefsDataStore.edit { it[Keys.VOICE_LANG] = option.name }
    }

    suspend fun setDrawGranularity(granularity: DrawGranularity) {
        context.watchPrefsDataStore.edit { it[Keys.DRAW_GRANULARITY] = granularity.name }
    }
}
