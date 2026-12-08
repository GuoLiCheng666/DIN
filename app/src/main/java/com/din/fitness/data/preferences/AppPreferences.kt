package com.din.fitness.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "din_preferences")

class AppPreferences(private val context: Context) {
    private object Keys {
        val PRIVACY_ACCEPTED = booleanPreferencesKey("privacy_accepted")
        val GENTLE_REMINDER = booleanPreferencesKey("gentle_reminder")
    }

    val privacyAccepted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRIVACY_ACCEPTED] ?: false
    }

    val gentleReminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.GENTLE_REMINDER] ?: true
    }

    suspend fun acceptPrivacy() {
        context.dataStore.edit { it[Keys.PRIVACY_ACCEPTED] = true }
    }

    suspend fun setGentleReminder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GENTLE_REMINDER] = enabled }
    }
}
