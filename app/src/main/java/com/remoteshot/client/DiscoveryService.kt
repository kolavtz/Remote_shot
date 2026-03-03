package com.remoteshot.client

import android.util.Log
import com.remoteshot.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket

private const val TAG = "DiscoveryService"

data class ServerInfo(
    val ip: String,
    val port: Int,
    val deviceName: String
) {
    val baseUrl get() = "http://$ip:$port"
}

/**
 * Listens for UDP discovery packets from a [com.remoteshot.server.ServerService].
 *
 * Call [startListening] inside a coroutine to begin scanning.
 * The result is exposed via [discoveredServer].
 */
class DiscoveryService {

    private val _discoveredServer = MutableStateFlow<ServerInfo?>(null)
    val discoveredServer: StateFlow<ServerInfo?> = _discoveredServer

    @Volatile private var running = false
    private var socket: DatagramSocket? = null

    /**
     * Blocking call – must be called from a coroutine (IO dispatcher).
     * Returns as soon as the first valid server packet is received,
     * or when [stopListening] is called.
     */
    suspend fun startListening() = withContext(Dispatchers.IO) {
        running = true
        _discoveredServer.value = null

        try {
            socket = DatagramSocket(NetworkUtils.UDP_DISCOVERY_PORT).also { s ->
                s.soTimeout = 10_000 // 10 s timeout per recv; loop continues
            }
            val buf = ByteArray(512)
            Log.d(TAG, "Listening for UDP discovery on :${NetworkUtils.UDP_DISCOVERY_PORT}")
            while (running) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket!!.receive(packet)
                    val message = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val parsed = parseDiscoveryPacket(message)
                    if (parsed != null) {
                        Log.d(TAG, "Discovered server: $parsed")
                        _discoveredServer.value = parsed
                        running = false  // found one – stop
                    }
                } catch (_: java.net.SocketTimeoutException) {
                    // Loop again
                }
            }
        } catch (e: Exception) {
            if (running) Log.e(TAG, "Discovery error", e)
        } finally {
            socket?.close()
            socket = null
        }
    }

    fun stopListening() {
        running = false
        socket?.close()
    }

    companion object {
        /**
         * Parses a UDP packet in the format:
         * `REMOTESHOT_SERVER:<ip>:<port>:<deviceName>`
         */
        fun parseDiscoveryPacket(message: String): ServerInfo? {
            val parts = message.trim().split(":")
            if (parts.size < 4) return null
            if (parts[0] != NetworkUtils.DISCOVERY_MAGIC) return null
            return try {
                ServerInfo(
                    ip = parts[1],
                    port = parts[2].toInt(),
                    deviceName = parts.drop(3).joinToString(":")
                )
            } catch (_: NumberFormatException) {
                null
            }
        }
    }
}
