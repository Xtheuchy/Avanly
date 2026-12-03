package com.theuchy.avanly.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.ThemeMode
import com.theuchy.avanly.domain.model.UserPreferences
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.avanlyPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "avanly_user_preferences"
)

class DataStoreUserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    constructor(context: Context) : this(context.applicationContext.avanlyPreferencesDataStore)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
    }

    override val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: ThemeMode.LIGHT,
                accentColor = prefs[Keys.ACCENT_COLOR]
                    ?.let { name -> AccentColorOption.entries.firstOrNull { it.name == name } }
                    ?: AccentColorOption.RED,
                iconStyle = prefs[Keys.ICON_STYLE]
                    ?.let { name -> IconStyle.entries.firstOrNull { it.name == name } }
                    ?: IconStyle.MODERN,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 15
            )
        }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    override suspend fun setAccentColor(accentColor: AccentColorOption) {
        dataStore.edit { it[Keys.ACCENT_COLOR] = accentColor.name }
    }

    override suspend fun setIconStyle(iconStyle: IconStyle) {
        dataStore.edit { it[Keys.ICON_STYLE] = iconStyle.name }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        dataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes.coerceIn(5, 1440) }
    }
}
