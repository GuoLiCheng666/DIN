package com.din.fitness.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "din_preferences")

data class CloudSession(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val token: String? = null,
    val username: String? = null,
    val nickname: String? = null
) {
    val isLoggedIn: Boolean get() = !token.isNullOrBlank()

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080"
    }
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val PRIVACY_ACCEPTED = booleanPreferencesKey("privacy_accepted")
        val GENTLE_REMINDER = booleanPreferencesKey("gentle_reminder")
        val SERVER_URL = stringPreferencesKey("cloud_server_url")
        val AUTH_TOKEN = stringPreferencesKey("cloud_auth_token")
        val CLOUD_USERNAME = stringPreferencesKey("cloud_username")
        val CLOUD_NICKNAME = stringPreferencesKey("cloud_nickname")
    }

    val privacyAccepted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRIVACY_ACCEPTED] ?: false
    }

    val gentleReminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.GENTLE_REMINDER] ?: true
    }

    val cloudSession: Flow<CloudSession> = context.dataStore.data.map { prefs ->
        CloudSession(
            serverUrl = prefs[Keys.SERVER_URL]?.ifBlank { CloudSession.DEFAULT_SERVER_URL }
                ?: CloudSession.DEFAULT_SERVER_URL,
            token = prefs[Keys.AUTH_TOKEN]?.takeIf { it.isNotBlank() },
            username = prefs[Keys.CLOUD_USERNAME]?.takeIf { it.isNotBlank() },
            nickname = prefs[Keys.CLOUD_NICKNAME]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun getCloudSessionOnce(): CloudSession = cloudSession.first()

    suspend fun acceptPrivacy() {
        context.dataStore.edit { it[Keys.PRIVACY_ACCEPTED] = true }
    }

    suspend fun setGentleReminder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GENTLE_REMINDER] = enabled }
    }

    suspend fun updateServerUrl(url: String) {
        val clean = url.trim().ifBlank { CloudSession.DEFAULT_SERVER_URL }
        context.dataStore.edit { it[Keys.SERVER_URL] = clean }
    }

    suspend fun saveCloudLogin(serverUrl: String, token: String, username: String, nickname: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = serverUrl.trim().ifBlank { CloudSession.DEFAULT_SERVER_URL }
            prefs[Keys.AUTH_TOKEN] = token
            prefs[Keys.CLOUD_USERNAME] = username
            prefs[Keys.CLOUD_NICKNAME] = nickname
        }
    }

    suspend fun clearCloudLogin() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.CLOUD_USERNAME)
            prefs.remove(Keys.CLOUD_NICKNAME)
        }
    }
}
