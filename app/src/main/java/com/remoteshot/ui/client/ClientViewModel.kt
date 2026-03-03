package com.remoteshot.ui.client

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remoteshot.client.CameraHttpClient
import com.remoteshot.client.DiscoveryService
import com.remoteshot.client.MjpegDecoder
import com.remoteshot.client.ServerInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ConnectionStatus { IDLE, SCANNING, CONNECTED, ERROR }

data class ClientUiState(
    val status: ConnectionStatus = ConnectionStatus.IDLE,
    val serverInfo: ServerInfo? = null,
    val previewFrame: Bitmap? = null,
    val isRecording: Boolean = false,
    val zoomLevel: Float = 1f,
    val flashMode: String = "off",
    val lensFacing: String = "back",
    val errorMessage: String? = null
)

@HiltViewModel
class ClientViewModel @Inject constructor(
    private val httpClient: CameraHttpClient,
    private val discoveryService: DiscoveryService,
    private val mjpegDecoder: MjpegDecoder
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientUiState())
    val uiState: StateFlow<ClientUiState> = _uiState

    private var previewJob: Job? = null
    private var discoveryJob: Job? = null

    // ──────────────────────────────────────────────────────────────────────────
    // Discovery
    // ──────────────────────────────────────────────────────────────────────────

    fun startAutoDiscover() {
        discoveryJob?.cancel()
        _uiState.value = _uiState.value.copy(status = ConnectionStatus.SCANNING, errorMessage = null)
        discoveryJob = viewModelScope.launch {
            discoveryService.startListening()
            discoveryService.discoveredServer.collectLatest { server ->
                if (server != null) {
                    connectToServer(server)
                    discoveryJob?.cancel()
                }
            }
        }
    }

    fun cancelDiscovery() {
        discoveryService.stopListening()
        discoveryJob?.cancel()
        _uiState.value = _uiState.value.copy(status = ConnectionStatus.IDLE)
    }

    fun connectToServer(server: ServerInfo) {
        httpClient.connect(server)
        _uiState.value = _uiState.value.copy(
            status = ConnectionStatus.CONNECTED,
            serverInfo = server,
            errorMessage = null
        )
        startPreview(server)
    }

    fun disconnect() {
        previewJob?.cancel()
        mjpegDecoder.stop()
        httpClient.disconnect()
        _uiState.value = ClientUiState()
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Preview
    // ──────────────────────────────────────────────────────────────────────────

    private fun startPreview(server: ServerInfo) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            mjpegDecoder.frames("${server.baseUrl}/preview").collectLatest { bmp ->
                _uiState.value = _uiState.value.copy(previewFrame = bmp)
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Camera commands
    // ──────────────────────────────────────────────────────────────────────────

    fun shutter() = viewModelScope.launch {
        httpClient.shutter().onFailure { showError(it) }
    }

    fun toggleRecording() = viewModelScope.launch {
        if (_uiState.value.isRecording) {
            httpClient.recordStop().onSuccess {
                _uiState.value = _uiState.value.copy(isRecording = false)
            }.onFailure { showError(it) }
        } else {
            httpClient.recordStart().onSuccess {
                _uiState.value = _uiState.value.copy(isRecording = true)
            }.onFailure { showError(it) }
        }
    }

    fun setZoom(level: Float) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(zoomLevel = level)
        httpClient.setZoom(level).onFailure { showError(it) }
    }

    fun toggleFlash() = viewModelScope.launch {
        val next = when (_uiState.value.flashMode) {
            "off" -> "on"; "on" -> "auto"; else -> "off"
        }
        _uiState.value = _uiState.value.copy(flashMode = next)
        httpClient.setFlash(next).onFailure { showError(it) }
    }

    fun flipLens() = viewModelScope.launch {
        val next = if (_uiState.value.lensFacing == "back") "front" else "back"
        _uiState.value = _uiState.value.copy(lensFacing = next)
        httpClient.switchLens(next).onFailure { showError(it) }
    }

    private fun showError(t: Throwable) {
        _uiState.value = _uiState.value.copy(errorMessage = t.message ?: "Unknown error")
    }

    override fun onCleared() {
        super.onCleared()
        disconnect()
    }
}
