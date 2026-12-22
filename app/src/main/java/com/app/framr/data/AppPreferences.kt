package com.app.framr.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "framr_settings")

enum class AppLanguage(val code: String, val nativeLabel: String) {
    INDONESIAN("id", "Indonesia"),
    ENGLISH("en", "English")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class AppIconVariant(val aliasSuffix: String, val label: String) {
    LIGHT(".IconLight", "Light"),
    DARK(".IconDark", "Dark"),
    STONE(".IconStone", "Stone")
}

enum class AppLockType {
    NONE,
    DEVICE_CREDENTIAL,
    CUSTOM_PIN
}

enum class ScrollDateMode(val label: String, val shortLabel: String) {
    MONTH_YEAR("Bulan & Tahun", "Bln / Thn"),
    FULL_DATE("Tanggal Lengkap", "Tanggal"),
    OFF("Nonaktif", "Mati")
}

@Immutable
data class FramrSettings(
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val darknessLevel: Float = 1.0f,
    val liquidGlassEnabled: Boolean = true,
    val reduceDynamicBlur: Boolean = false,
    val reduceAnimation: Boolean = false,
    val highRefreshRate: Boolean = false,
    val gridColumns: Int = 3,
    val iconVariant: AppIconVariant = AppIconVariant.LIGHT,
    val scrollDateMode: ScrollDateMode = ScrollDateMode.MONTH_YEAR,
    val videoSeekSeconds: Int = 10,
    val favorites: Set<String> = emptySet(),
    val pinnedAlbums: Set<String> = emptySet(),
    val appLockType: AppLockType = AppLockType.NONE,
    val appLockPinHash: String = "",
    val appLockBiometricForPin: Boolean = true,
    val profileName: String = "",
    val profileAvatarPath: String = "",
    val profileAvatarVersion: Long = 0L,
    val frDropStandbyEnabled: Boolean = false,
    val frDropStandbyMinutes: Int = 10
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME = stringPreferencesKey("theme_mode")
        val DARKNESS_LEVEL = floatPreferencesKey("darkness_level")
        val LIQUID_GLASS = booleanPreferencesKey("liquid_glass_enabled")
        val REDUCE_BLUR = booleanPreferencesKey("reduce_dynamic_blur")
        val REDUCE_ANIM = booleanPreferencesKey("reduce_animation")
        val HIGH_REFRESH_RATE = booleanPreferencesKey("high_refresh_rate")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON = stringPreferencesKey("icon_variant")
        val SCROLL_DATE_MODE = stringPreferencesKey("scroll_date_mode")
        val VIDEO_SEEK_SECONDS = intPreferencesKey("video_seek_seconds")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val PINNED_ALBUMS = stringSetPreferencesKey("pinned_albums")
        val APP_LOCK_TYPE = stringPreferencesKey("app_lock_type")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val APP_LOCK_BIOMETRIC_FOR_PIN = booleanPreferencesKey("app_lock_biometric_for_pin")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val PROFILE_AVATAR_VERSION = longPreferencesKey("profile_avatar_version")
        val FRDROP_STANDBY = booleanPreferencesKey("frdrop_standby_enabled")
        val FRDROP_STANDBY_MINUTES = intPreferencesKey("frdrop_standby_minutes")
    }

    val settingsFlow: Flow<FramrSettings> = context.dataStore.data.map { prefs ->
        FramrSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.INDONESIAN,
            themeMode = prefs[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            darknessLevel = (prefs[Keys.DARKNESS_LEVEL] ?: 1.0f).coerceIn(0f, 1f),
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS] ?: true,
            reduceDynamicBlur = prefs[Keys.REDUCE_BLUR] ?: false,
            reduceAnimation = prefs[Keys.REDUCE_ANIM] ?: false,
            highRefreshRate = prefs[Keys.HIGH_REFRESH_RATE] ?: false,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 6),
            iconVariant = prefs[Keys.ICON]?.let { runCatching { AppIconVariant.valueOf(it) }.getOrNull() } ?: AppIconVariant.LIGHT,
            scrollDateMode = prefs[Keys.SCROLL_DATE_MODE]?.let { runCatching { ScrollDateMode.valueOf(it) }.getOrNull() } ?: ScrollDateMode.MONTH_YEAR,
            videoSeekSeconds = (prefs[Keys.VIDEO_SEEK_SECONDS] ?: 10).coerceIn(3, 30),
            favorites = prefs[Keys.FAVORITES] ?: emptySet(),
            pinnedAlbums = prefs[Keys.PINNED_ALBUMS] ?: emptySet(),
            appLockType = prefs[Keys.APP_LOCK_TYPE]?.let { runCatching { AppLockType.valueOf(it) }.getOrNull() } ?: AppLockType.NONE,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            appLockBiometricForPin = prefs[Keys.APP_LOCK_BIOMETRIC_FOR_PIN] ?: true,
            profileName = prefs[Keys.PROFILE_NAME] ?: "",
            profileAvatarPath = prefs[Keys.PROFILE_AVATAR_PATH] ?: "",
            profileAvatarVersion = prefs[Keys.PROFILE_AVATAR_VERSION] ?: 0L,
            frDropStandbyEnabled = prefs[Keys.FRDROP_STANDBY] ?: false,
            frDropStandbyMinutes = (prefs[Keys.FRDROP_STANDBY_MINUTES] ?: 10).coerceIn(5, 15)
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setDarknessLevel(level: Float) {
        context.dataStore.edit { it[Keys.DARKNESS_LEVEL] = level.coerceIn(0f, 1f) }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIQUID_GLASS] = enabled }
    }

    suspend fun setReduceDynamicBlur(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_BLUR] = enabled }
    }

    suspend fun setReduceAnimation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_ANIM] = enabled }
    }

    suspend fun setHighRefreshRate(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_REFRESH_RATE] = enabled }
    }

    suspend fun setGridColumns(columns: Int) {
        context.dataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(2, 6) }
    }

    suspend fun setIconVariant(variant: AppIconVariant) {
        context.dataStore.edit { it[Keys.ICON] = variant.name }
    }

    suspend fun setScrollDateMode(mode: ScrollDateMode) {
        context.dataStore.edit { it[Keys.SCROLL_DATE_MODE] = mode.name }
    }

    suspend fun setVideoSeekSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.VIDEO_SEEK_SECONDS] = seconds.coerceIn(3, 30) }
    }

    suspend fun toggleFavorite(path: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            prefs[Keys.FAVORITES] = if (path in current) current - path else current + path
        }
    }

    /** Returns true if items were added to favorites, false if removed. */
    suspend fun toggleFavoritesBatch(paths: Collection<String>): Boolean {
        var added = true
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            val allFav = paths.isNotEmpty() && paths.all { it in current }
            if (allFav) {
                prefs[Keys.FAVORITES] = current - paths.toSet()
                added = false
            } else {
                prefs[Keys.FAVORITES] = current + paths
                added = true
            }
        }
        return added
    }

    suspend fun togglePinnedAlbum(name: String): Boolean {
        var pinned = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_ALBUMS] ?: emptySet()
            if (name in current) {
                prefs[Keys.PINNED_ALBUMS] = current - name
                pinned = false
            } else {
                prefs[Keys.PINNED_ALBUMS] = current + name
                pinned = true
            }
        }
        return pinned
    }

    /** Resets visual & behavior settings back to defaults while preserving Favorites. */
    suspend fun resetToDefaults() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.THEME)
            prefs.remove(Keys.DARKNESS_LEVEL)
            prefs.remove(Keys.LIQUID_GLASS)
            prefs.remove(Keys.REDUCE_BLUR)
            prefs.remove(Keys.REDUCE_ANIM)
            prefs.remove(Keys.GRID_COLUMNS)
            prefs.remove(Keys.ICON)
            prefs.remove(Keys.SCROLL_DATE_MODE)
            prefs.remove(Keys.VIDEO_SEEK_SECONDS)
        }
    }

    suspend fun setAppLockType(type: AppLockType) {
        context.dataStore.edit { it[Keys.APP_LOCK_TYPE] = type.name }
    }

    suspend fun setAppLockPinHash(hash: String) {
        context.dataStore.edit { it[Keys.APP_LOCK_PIN_HASH] = hash }
    }

    suspend fun setAppLockBiometricForPin(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_BIOMETRIC_FOR_PIN] = enabled }
    }

    suspend fun setProfileName(name: String) {
        context.dataStore.edit { it[Keys.PROFILE_NAME] = name.trim() }
    }

    suspend fun setProfileAvatar(path: String, version: Long) {
        context.dataStore.edit {
            it[Keys.PROFILE_AVATAR_PATH] = path
            it[Keys.PROFILE_AVATAR_VERSION] = version
        }
    }

    suspend fun setFrDropStandbyEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FRDROP_STANDBY] = enabled }
    }

    suspend fun setFrDropStandbyMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.FRDROP_STANDBY_MINUTES] = minutes.coerceIn(5, 15) }
    }
}
