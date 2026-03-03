package com.remoteshot.utils

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val IS_SERVER_MODE = booleanPreferencesKey("is_server_mode")
    }

    /** True → Server mode; False → Client mode */
    val isServerMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[IS_SERVER_MODE] ?: true  // default to server mode
    }

    suspend fun setServerMode(isServer: Boolean) {
        dataStore.edit { prefs ->
            prefs[IS_SERVER_MODE] = isServer
        }
    }
}
