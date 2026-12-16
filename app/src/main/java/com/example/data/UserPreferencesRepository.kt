package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.falDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fal_hafez_local_prefs",
)

enum class AppThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

data class UserLocalPreferences(
    val favoriteGhazalIds: Set<Int> = emptySet(),
    val optionalGeminiApiKey: String = "",
    val fontScaleMultiplier: Float = 1.0f,
    val recentDrawnIds: List<Int> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
)

class UserPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ghazal_ids")
        val OPTIONAL_GEMINI_KEY = stringPreferencesKey("optional_gemini_api_key")
        val FONT_SCALE = floatPreferencesKey("reading_font_scale")
        val RECENT_DRAWN_IDS = stringPreferencesKey("recent_drawn_ghazal_ids")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
    }

    val preferencesFlow: Flow<UserLocalPreferences> = context.falDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val favSet = prefs[Keys.FAVORITE_IDS]
                .orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .toSet()
            val recentList = prefs[Keys.RECENT_DRAWN_IDS]
                .orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
            UserLocalPreferences(
                favoriteGhazalIds = favSet,
                optionalGeminiApiKey = prefs[Keys.OPTIONAL_GEMINI_KEY].orEmpty().trim(),
                fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.9f, 1.45f),
                recentDrawnIds = recentList,
                themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            )
        }

    suspend fun recordDrawnGhazal(ghazalId: Int, maxHistorySize: Int = 12) {
        context.falDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_DRAWN_IDS]
                .orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it != ghazalId }
                .toMutableList()
            current.add(ghazalId)
            val trimmed = current.takeLast(maxHistorySize)
            prefs[Keys.RECENT_DRAWN_IDS] = trimmed.joinToString(",")
        }
    }

    suspend fun toggleFavorite(ghazalId: Int): Boolean {
        var nowFavorite = false
        context.falDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS].orEmpty().toMutableSet()
            val idStr = ghazalId.toString()
            if (current.contains(idStr)) {
                current.remove(idStr)
                nowFavorite = false
            } else {
                current.add(idStr)
                nowFavorite = true
            }
            prefs[Keys.FAVORITE_IDS] = current
        }
        return nowFavorite
    }

    suspend fun saveOptionalGeminiApiKey(apiKey: String) {
        context.falDataStore.edit { prefs ->
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.OPTIONAL_GEMINI_KEY)
            } else {
                prefs[Keys.OPTIONAL_GEMINI_KEY] = trimmed
            }
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.falDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.falDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = scale.coerceIn(0.9f, 1.45f)
        }
    }

    suspend fun cycleFontScale(): Float {
        var nextScale = 1.0f
        context.falDataStore.edit { prefs ->
            val current = prefs[Keys.FONT_SCALE] ?: 1.0f
            nextScale = when {
                current < 1.10f -> 1.20f
                current < 1.30f -> 1.38f
                else -> 1.0f
            }
            prefs[Keys.FONT_SCALE] = nextScale
        }
        return nextScale
    }
}
