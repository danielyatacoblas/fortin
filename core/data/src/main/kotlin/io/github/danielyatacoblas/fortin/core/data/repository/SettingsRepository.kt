package io.github.danielyatacoblas.fortin.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Non-sensitive preferences. Never store amounts or keys here: this file is not encrypted. */
data class AppSettings(
    val lockTimeoutSeconds: Int = DEFAULT_LOCK_TIMEOUT_SECONDS,
    val shakeToHide: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You colors from the wallpaper (Android 12+). Off by default: the brand look comes first. */
    val dynamicColor: Boolean = false,
) {
    companion object {
        const val DEFAULT_LOCK_TIMEOUT_SECONDS = 30
        val LOCK_TIMEOUT_OPTIONS = listOf(0, 30, 60, 300)
    }
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setLockTimeout(seconds: Int)
    suspend fun setShakeToHide(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
}

class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.data.map { prefs ->
        AppSettings(
            lockTimeoutSeconds = prefs[LOCK_TIMEOUT] ?: AppSettings.DEFAULT_LOCK_TIMEOUT_SECONDS,
            shakeToHide = prefs[SHAKE] ?: true,
            themeMode =
            prefs[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[DYNAMIC_COLOR] ?: false,
        )
    }

    override suspend fun setLockTimeout(seconds: Int) {
        require(seconds >= 0)
        store.edit { it[LOCK_TIMEOUT] = seconds }
    }

    override suspend fun setShakeToHide(enabled: Boolean) {
        store.edit { it[SHAKE] = enabled }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[THEME] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        store.edit { it[DYNAMIC_COLOR] = enabled }
    }

    private companion object {
        val LOCK_TIMEOUT = intPreferencesKey("lock_timeout_seconds")
        val SHAKE = booleanPreferencesKey("shake_to_hide")
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }
}
