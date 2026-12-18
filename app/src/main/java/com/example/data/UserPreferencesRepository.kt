package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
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
    val fontScaleMultiplier: Float = 1.20f,
    val recentDrawnIds: List<Int> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val isBackgroundMusicEnabled: Boolean = true,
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
        val BACKGROUND_MUSIC_ENABLED = booleanPreferencesKey("background_music_enabled")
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
                fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1.20f).coerceIn(0.9f, 1.45f),
                recentDrawnIds = recentList,
                themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
                isBackgroundMusicEnabled = prefs[Keys.BACKGROUND_MUSIC_ENABLED] ?: true,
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

    suspend fun setBackgroundMusicEnabled(enabled: Boolean) {
        context.falDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_MUSIC_ENABLED] = enabled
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

    suspend fun readCurrentPreferences(): UserLocalPreferences {
        val prefs = context.falDataStore.data.first()
        return mapPreferences(prefs)
    }

    suspend fun restorePreferences(
        restored: UserLocalPreferences,
        mergeFavorites: Boolean = true,
    ) {
        context.falDataStore.edit { prefs ->
            val targetFavorites = if (mergeFavorites) {
                val existing = prefs[Keys.FAVORITE_IDS]
                    .orEmpty()
                    .mapNotNull { it.toIntOrNull() }
                    .toSet()
                (existing + restored.favoriteGhazalIds).map { it.toString() }.toSet()
            } else {
                restored.favoriteGhazalIds.map { it.toString() }.toSet()
            }
            prefs[Keys.FAVORITE_IDS] = targetFavorites
            prefs[Keys.THEME_MODE] = restored.themeMode.id
            prefs[Keys.FONT_SCALE] = restored.fontScaleMultiplier.coerceIn(0.9f, 1.45f)
            prefs[Keys.BACKGROUND_MUSIC_ENABLED] = restored.isBackgroundMusicEnabled

            val existingRecent = prefs[Keys.RECENT_DRAWN_IDS]
                .orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
            val mergedRecent = (restored.recentDrawnIds + existingRecent)
                .distinct()
                .takeLast(25)
            if (mergedRecent.isNotEmpty()) {
                prefs[Keys.RECENT_DRAWN_IDS] = mergedRecent.joinToString(",")
            }

            if (restored.optionalGeminiApiKey.isNotBlank()) {
                prefs[Keys.OPTIONAL_GEMINI_KEY] = restored.optionalGeminiApiKey.trim()
            }
        }
    }

    private fun mapPreferences(prefs: Preferences): UserLocalPreferences {
        val favSet = prefs[Keys.FAVORITE_IDS]
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        val recentList = prefs[Keys.RECENT_DRAWN_IDS]
            .orEmpty()
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
        return UserLocalPreferences(
            favoriteGhazalIds = favSet,
            optionalGeminiApiKey = prefs[Keys.OPTIONAL_GEMINI_KEY].orEmpty().trim(),
            fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1.20f).coerceIn(0.9f, 1.45f),
            recentDrawnIds = recentList,
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            isBackgroundMusicEnabled = prefs[Keys.BACKGROUND_MUSIC_ENABLED] ?: true,
        )
    }

    companion object {
        const val BACKUP_MANIFEST_FILE_NAME = "fal_hafez_app_backup.json"
        const val CURRENT_BACKUP_VERSION = 1

        fun serializeBackupManifestJson(
            prefs: UserLocalPreferences,
            audioCount: Int,
            audioTotalBytes: Long,
            createdAtMillis: Long = System.currentTimeMillis(),
        ): String {
            val prefsObj = org.json.JSONObject().apply {
                put("favoriteGhazalIds", org.json.JSONArray(prefs.favoriteGhazalIds.sorted()))
                put("recentDrawnIds", org.json.JSONArray(prefs.recentDrawnIds))
                put("themeMode", prefs.themeMode.id)
                put("fontScaleMultiplier", prefs.fontScaleMultiplier.toDouble())
                put("isBackgroundMusicEnabled", prefs.isBackgroundMusicEnabled)
                if (prefs.optionalGeminiApiKey.isNotBlank()) {
                    put("optionalGeminiApiKey", prefs.optionalGeminiApiKey)
                }
            }
            return org.json.JSONObject().apply {
                put("backupVersion", CURRENT_BACKUP_VERSION)
                put("appId", "com.aistudio.falhafez.krmzpq")
                put("createdAtMillis", createdAtMillis)
                put("audioCount", audioCount)
                put("audioTotalBytes", audioTotalBytes)
                put("preferences", prefsObj)
            }.toString(2)
        }

        fun parseBackupManifestJson(rawJson: String): AppBackupManifest? = runCatching {
            val root = org.json.JSONObject(rawJson)
            val prefsObj = root.optJSONObject("preferences") ?: return@runCatching null

            val favArray = prefsObj.optJSONArray("favoriteGhazalIds")
            val favorites = buildSet {
                if (favArray != null) {
                    for (i in 0 until favArray.length()) {
                        val id = favArray.optInt(i, -1)
                        if (id > 0) add(id)
                    }
                }
            }

            val recentArray = prefsObj.optJSONArray("recentDrawnIds")
            val recent = buildList {
                if (recentArray != null) {
                    for (i in 0 until recentArray.length()) {
                        val id = recentArray.optInt(i, -1)
                        if (id > 0) add(id)
                    }
                }
            }

            val scale = prefsObj.optDouble("fontScaleMultiplier", 1.0)
                .toFloat()
                .takeIf { it.isFinite() }
                ?.coerceIn(0.9f, 1.45f)
                ?: 1.0f

            AppBackupManifest(
                backupVersion = root.optInt("backupVersion", CURRENT_BACKUP_VERSION),
                appId = root.optString("appId", ""),
                createdAtMillis = root.optLong("createdAtMillis", 0L),
                audioCount = root.optInt("audioCount", 0),
                audioTotalBytes = root.optLong("audioTotalBytes", 0L),
                preferences = UserLocalPreferences(
                    favoriteGhazalIds = favorites,
                    optionalGeminiApiKey = prefsObj.optString("optionalGeminiApiKey", "").trim(),
                    fontScaleMultiplier = scale,
                    recentDrawnIds = recent,
                    themeMode = AppThemeMode.fromId(prefsObj.optString("themeMode", AppThemeMode.SYSTEM.id)),
                    isBackgroundMusicEnabled = prefsObj.optBoolean("isBackgroundMusicEnabled", true),
                ),
            )
        }.getOrNull()
    }
}

data class AppBackupManifest(
    val backupVersion: Int,
    val appId: String,
    val createdAtMillis: Long,
    val audioCount: Int,
    val audioTotalBytes: Long,
    val preferences: UserLocalPreferences,
)

