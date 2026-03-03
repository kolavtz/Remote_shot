package com.remoteshot.ui.server

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remoteshot.server.CameraController
import com.remoteshot.server.CameraState
import com.remoteshot.server.ServerService
import com.remoteshot.utils.NetworkUtils
import com.remoteshot.utils.QrGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerUiState(
    val isRunning: Boolean = false,
    val ipAddress: String = "",
    val qrContent: String = "",
    val cameraState: CameraState = CameraState()
)

private const val TAG = "ServerViewModel"

@HiltViewModel
class ServerViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServerUiState())
    val uiState: StateFlow<ServerUiState> = _uiState

    // Exposed so ServerScreen can reactively observe service availability
    private val _cameraController = MutableStateFlow<CameraController?>(null)
    val cameraController: StateFlow<CameraController?> = _cameraController

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val service = (binder as ServerService.LocalBinder).getService()
            serviceRef = service
            val ip = NetworkUtils.getLocalIpAddress(context) ?: "unknown"
            val url = "http://$ip:${NetworkUtils.HTTP_PORT}"
            _uiState.value = _uiState.value.copy(
                isRunning = true,
                ipAddress = ip,
                qrContent = url
            )
            _cameraController.value = service.cameraController
            // Observe camera state changes
            viewModelScope.launch {
                service.cameraController.state.collectLatest { camState ->
                    _uiState.value = _uiState.value.copy(cameraState = camState)
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            serviceRef = null
            _cameraController.value = null
            _uiState.value = _uiState.value.copy(isRunning = false)
        }
    }

    fun startServer(lifecycleOwner: androidx.lifecycle.LifecycleOwner) {
        val intent = Intent(context, ServerService::class.java)
        context.startForegroundService(intent)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun stopServer() {
        try {
            context.unbindService(serviceConnection)
        } catch (_: IllegalArgumentException) {}
        val intent = Intent(context, ServerService::class.java)
        context.stopService(intent)
        serviceRef = null
        _cameraController.value = null
        _uiState.value = ServerUiState()
    }

    override fun onCleared() {
        super.onCleared()
        try { context.unbindService(serviceConnection) } catch (_: Exception) {}
    }
}
