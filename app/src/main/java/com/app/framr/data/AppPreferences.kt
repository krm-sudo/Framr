package com.app.framr.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "framr_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class GlassStyle(val label: String) {
    CLEAR("Clear"),
    BALANCED("Balanced"),
    FROSTED("Frosted")
}

enum class AppIconVariant(val aliasSuffix: String, val label: String) {
    LIGHT(".IconLight", "Light"),
    DARK(".IconDark", "Dark"),
    STONE(".IconStone", "Stone")
}

@Immutable
data class FramrSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val glassStyle: GlassStyle = GlassStyle.BALANCED,
    val iconVariant: AppIconVariant = AppIconVariant.LIGHT,
    val favorites: Set<String> = emptySet()
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val GLASS = stringPreferencesKey("glass_style")
        val ICON = stringPreferencesKey("icon_variant")
        val FAVORITES = stringSetPreferencesKey("favorites")
    }

    val settingsFlow: Flow<FramrSettings> = context.dataStore.data.map { prefs ->
        FramrSettings(
            themeMode = prefs[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            glassStyle = prefs[Keys.GLASS]?.let { runCatching { GlassStyle.valueOf(it) }.getOrNull() } ?: GlassStyle.BALANCED,
            iconVariant = prefs[Keys.ICON]?.let { runCatching { AppIconVariant.valueOf(it) }.getOrNull() } ?: AppIconVariant.LIGHT,
            favorites = prefs[Keys.FAVORITES] ?: emptySet()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setGlassStyle(style: GlassStyle) {
        context.dataStore.edit { it[Keys.GLASS] = style.name }
    }

    suspend fun setIconVariant(variant: AppIconVariant) {
        context.dataStore.edit { it[Keys.ICON] = variant.name }
    }

    suspend fun toggleFavorite(path: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            prefs[Keys.FAVORITES] = if (path in current) current - path else current + path
        }
    }
}
