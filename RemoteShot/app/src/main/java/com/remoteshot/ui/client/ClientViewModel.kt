package com.remoteshot.ui.client

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.remoteshot.client.*
import com.remoteshot.utils.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ConnectionState { IDLE, DISCOVERING, CONNECTED, ERROR }

data class ClientUiState(
    val connectionState : ConnectionState = ConnectionState.IDLE,
    val serverName      : String          = "",
    val serverUrl       : String          = "",
    val previewBitmap   : Bitmap?         = null,
    val isRecording     : Boolean         = false,
    val statusMessage   : String          = "Not connected",
    val zoomLevel       : Float           = 1f,
    val flashMode       : String          = "off",
    val useFrontCamera  : Boolean         = false
)

@HiltViewModel
class ClientViewModel @Inject constructor(
    private val application: Application
) : AndroidViewModel(application) {

    private val _uiState   = MutableStateFlow(ClientUiState())
    val uiState: StateFlow<ClientUiState> = _uiState.asStateFlow()

    private val httpClient      = CameraHttpClient()
    private val discoveryClient = DiscoveryClient()
    private val mjpegDecoder    = MjpegDecoder()

    // -----------------------------------------------------------------------
    // Discovery
    // -----------------------------------------------------------------------

    fun startDiscovery() {
        _uiState.value = _uiState.value.copy(
            connectionState = ConnectionState.DISCOVERING,
            statusMessage   = "Scanning for servers…"
        )
        discoveryClient.start { ip, port, name ->
            discoveryClient.stop()
            connectTo("http://$ip:$port", name)
        }
    }

    fun connectFromQr(url: String) {
        connectTo(url, "Remote Camera")
    }

    private fun connectTo(url: String, name: String) {
        httpClient.baseUrl = url
        viewModelScope.launch(Dispatchers.IO) {
            val info = httpClient.getInfo()
            val serverName = if (info != null) name else null
            withContext(Dispatchers.Main) {
                if (serverName != null) {
                    _uiState.value = _uiState.value.copy(
                        connectionState = ConnectionState.CONNECTED,
                        serverName      = name,
                        serverUrl       = url,
                        statusMessage   = "Connected to $name"
                    )
                    // Start foreground service
                    application.startService(Intent(application, ClientService::class.java))
                    startPreviewStream(url)
                } else {
                    _uiState.value = _uiState.value.copy(
                        connectionState = ConnectionState.ERROR,
                        statusMessage   = "Could not reach $url"
                    )
                }
            }
        }
    }

    private fun startPreviewStream(baseUrl: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val tempClient = CameraHttpClient().also { it.baseUrl = baseUrl }
            val response   = tempClient.openPreviewStream() ?: return@launch
            mjpegDecoder.start(response) { bmp ->
                _uiState.value = _uiState.value.copy(previewBitmap = bmp)
            }
        }
    }

    fun disconnect() {
        mjpegDecoder.stop()
        discoveryClient.stop()
        application.stopService(Intent(application, ClientService::class.java))
        _uiState.value = ClientUiState()
    }

    // -----------------------------------------------------------------------
    // Camera controls (all fire & forget on IO dispatcher)
    // -----------------------------------------------------------------------

    fun shutter() = viewModelScope.launch(Dispatchers.IO) { httpClient.shutter() }

    fun toggleRecording() {
        val wasRecording = _uiState.value.isRecording
        _uiState.value = _uiState.value.copy(isRecording = !wasRecording)
        viewModelScope.launch(Dispatchers.IO) {
            if (wasRecording) httpClient.recordStop() else httpClient.recordStart()
        }
    }

    fun setZoom(level: Float) {
        _uiState.value = _uiState.value.copy(zoomLevel = level)
        viewModelScope.launch(Dispatchers.IO) { httpClient.setZoom(level) }
    }

    fun cycleFlash() {
        val next = when (_uiState.value.flashMode) {
            "off"  -> "on"
            "on"   -> "auto"
            else   -> "off"
        }
        _uiState.value = _uiState.value.copy(flashMode = next)
        viewModelScope.launch(Dispatchers.IO) { httpClient.setFlash(next) }
    }

    fun flipLens() {
        val front = !_uiState.value.useFrontCamera
        _uiState.value = _uiState.value.copy(useFrontCamera = front)
        viewModelScope.launch(Dispatchers.IO) {
            httpClient.setLens(if (front) "front" else "back")
        }
    }

    override fun onCleared() {
        super.onCleared()
        mjpegDecoder.stop()
        discoveryClient.stop()
    }
}
