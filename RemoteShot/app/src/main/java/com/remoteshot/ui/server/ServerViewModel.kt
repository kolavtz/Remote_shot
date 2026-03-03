package com.remoteshot.ui.server

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.remoteshot.server.ServerService
import com.remoteshot.utils.NetworkUtils
import com.remoteshot.utils.QrGenerator
import android.graphics.Bitmap
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerUiState(
    val isRunning: Boolean    = false,
    val ipAddress: String     = "",
    val port: Int             = 8080,
    val qrBitmap: Bitmap?     = null,
    val statusMessage: String = "Server stopped"
)

@HiltViewModel
class ServerViewModel @Inject constructor(
    private val application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ServerUiState())
    val uiState: StateFlow<ServerUiState> = _uiState.asStateFlow()

    init { syncState() }

    fun startServer() {
        val intent = Intent(application, ServerService::class.java)
        application.startForegroundService(intent)
        viewModelScope.launch {
            delay(500)  // let service start
            syncState()
        }
    }

    fun stopServer() {
        application.stopService(Intent(application, ServerService::class.java))
        viewModelScope.launch {
            delay(200)
            _uiState.value = ServerUiState()
        }
    }

    private fun syncState() {
        viewModelScope.launch {
            val running = ServerService.isRunning
            val ip      = NetworkUtils.getLocalIpAddress(application) ?: ""
            val qr      = if (ip.isNotEmpty() && running)
                QrGenerator.generate(QrGenerator.buildServerUrl(ip), 512) else null
            _uiState.value = ServerUiState(
                isRunning     = running,
                ipAddress     = ip,
                port          = NetworkUtils.SERVER_PORT,
                qrBitmap      = qr,
                statusMessage = if (running) "Running on $ip:${NetworkUtils.SERVER_PORT}" else "Server stopped"
            )
        }
    }
}
