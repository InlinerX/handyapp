package de.myhub.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import de.myhub.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "myhub_settings")

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentIndex: Int = 0,
    val userName: String = "",
)

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val accentKey = intPreferencesKey("accent_index")
    private val nameKey = stringPreferencesKey("user_name")

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[themeKey] ?: "") }.getOrDefault(ThemeMode.DARK),
            accentIndex = p[accentKey] ?: 0,
            userName = p[nameKey] ?: "",
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[themeKey] = mode.name }
    suspend fun setAccent(index: Int) = context.dataStore.edit { it[accentKey] = index }
    suspend fun setUserName(name: String) = context.dataStore.edit { it[nameKey] = name.trim() }
    suspend fun resetAll() = context.dataStore.edit { it.clear() }
}
