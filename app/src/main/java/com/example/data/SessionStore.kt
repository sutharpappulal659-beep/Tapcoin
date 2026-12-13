package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "tapcoin_session")

class SessionStore(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_EMAIL = stringPreferencesKey("active_user_email")
    }

    val activeUserEmail: Flow<String?> = context.sessionDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[Keys.ACTIVE_USER_EMAIL]?.takeIf { it.isNotBlank() } }

    suspend fun setActiveUserEmail(email: String?) {
        runCatching {
            context.sessionDataStore.edit { prefs ->
                if (email.isNullOrBlank()) {
                    prefs.remove(Keys.ACTIVE_USER_EMAIL)
                } else {
                    prefs[Keys.ACTIVE_USER_EMAIL] = email
                }
            }
        }
    }
}
