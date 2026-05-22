package dev.triliumnova.android.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.triliumnova.android.data.model.LanguagePreference
import dev.triliumnova.android.data.model.ThemePreference
import dev.triliumnova.android.data.model.TriliumSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.triliumDataStore: DataStore<Preferences> by preferencesDataStore("trilium_nova")

class PreferencesStore(context: Context) {
    private val dataStore = context.triliumDataStore
    private val tokenCipher = TokenCipher()

    val session: Flow<TriliumSession> = dataStore.data.map { preferences ->
        TriliumSession(
            serverUrl = preferences[SERVER_URL].orEmpty(),
            token = preferences[TOKEN].orEmpty().let { encrypted ->
                runCatching { tokenCipher.decrypt(encrypted) }.getOrDefault("")
            },
            appVersion = preferences[APP_VERSION].orEmpty(),
        )
    }

    val themePreference: Flow<ThemePreference> = dataStore.data.map { preferences ->
        runCatching { ThemePreference.valueOf(preferences[THEME].orEmpty()) }
            .getOrDefault(ThemePreference.System)
    }

    val languagePreference: Flow<LanguagePreference> = dataStore.data.map { preferences ->
        runCatching { LanguagePreference.valueOf(preferences[LANGUAGE].orEmpty()) }
            .getOrDefault(LanguagePreference.System)
    }

    suspend fun saveSession(serverUrl: String, token: String, appVersion: String) {
        dataStore.edit { preferences ->
            preferences[SERVER_URL] = normalizeServerUrl(serverUrl)
            preferences[TOKEN] = tokenCipher.encrypt(token.trim())
            preferences[APP_VERSION] = appVersion
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(SERVER_URL)
            preferences.remove(TOKEN)
            preferences.remove(APP_VERSION)
        }
    }

    suspend fun saveThemePreference(themePreference: ThemePreference) {
        dataStore.edit { preferences ->
            preferences[THEME] = themePreference.name
        }
    }

    suspend fun saveLanguagePreference(languagePreference: LanguagePreference) {
        dataStore.edit { preferences ->
            preferences[LANGUAGE] = languagePreference.name
        }
    }

    private fun normalizeServerUrl(serverUrl: String): String {
        val trimmed = serverUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/etapi")) {
            trimmed.removeSuffix("/etapi")
        } else {
            trimmed
        }
    }

    private companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("token")
        val APP_VERSION = stringPreferencesKey("app_version")
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
    }
}
