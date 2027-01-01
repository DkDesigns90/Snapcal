package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snapCalDataStore by preferencesDataStore(name = "snapcal_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun safeParse(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class AppPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasSeenIntroDemo: Boolean = false,
    val batterySaverMode: Boolean = false
)

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val seenIntroDemoKey = booleanPreferencesKey("has_seen_intro_demo")
    private val batterySaverKey = booleanPreferencesKey("battery_saver_mode")

    /** Combined single emission for fast startup with only one root recomposition. */
    val appPrefs: Flow<AppPrefs> = context.snapCalDataStore.data.map { prefs ->
        AppPrefs(
            themeMode = ThemeMode.safeParse(prefs[themeKey]),
            hasSeenIntroDemo = prefs[seenIntroDemoKey] ?: false,
            batterySaverMode = prefs[batterySaverKey] ?: false
        )
    }

    val themeMode: Flow<ThemeMode> = appPrefs.map { it.themeMode }
    val hasSeenIntroDemo: Flow<Boolean> = appPrefs.map { it.hasSeenIntroDemo }
    val batterySaverMode: Flow<Boolean> = appPrefs.map { it.batterySaverMode }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.snapCalDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setHasSeenIntroDemo(seen: Boolean) {
        context.snapCalDataStore.edit { prefs ->
            prefs[seenIntroDemoKey] = seen
        }
    }

    suspend fun setBatterySaverMode(enabled: Boolean) {
        context.snapCalDataStore.edit { prefs ->
            prefs[batterySaverKey] = enabled
        }
    }
}
