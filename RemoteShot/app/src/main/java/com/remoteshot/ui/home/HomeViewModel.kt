package com.remoteshot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remoteshot.utils.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val isServerMode: StateFlow<Boolean> = preferencesManager.isServerMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setMode(isServer: Boolean) {
        viewModelScope.launch {
            preferencesManager.setServerMode(isServer)
        }
    }
}
