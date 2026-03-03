package com.remoteshot.ui.home

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "remoteshot_prefs")
private val IS_SERVER_MODE = booleanPreferencesKey("is_server_mode")

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    /** True = Server mode, False = Client mode */
    val isServerMode = context.dataStore.data
        .map { prefs -> prefs[IS_SERVER_MODE] ?: true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setServerMode(enabled: Boolean) {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[IS_SERVER_MODE] = enabled
            }
        }
    }
}
