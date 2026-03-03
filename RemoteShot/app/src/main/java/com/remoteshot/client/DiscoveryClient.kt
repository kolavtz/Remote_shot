package com.remoteshot.client

import android.util.Log
import com.remoteshot.utils.NetworkUtils
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.util.concurrent.Executors

/**
 * Listens for UDP broadcast packets from RemoteShot servers on port 47777.
 * Parses the payload and invokes [onServerFound] with (ip, port, deviceName).
 */
class DiscoveryClient {

    private val TAG = "DiscoveryClient"
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var running = false
    private var socket: DatagramSocket? = null

    fun start(onServerFound: (ip: String, port: Int, name: String) -> Unit) {
        if (running) return
        running = true
        executor.execute {
            try {
                val sock = DatagramSocket(NetworkUtils.DISCOVERY_PORT).also { socket = it }
                sock.soTimeout = 3000  // 3 s receive timeout so we can check `running`
                val buf = ByteArray(512)
                val pkt = DatagramPacket(buf, buf.size)
                while (running) {
                    try {
                        sock.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length).trim()
                        val parsed = NetworkUtils.parseDiscoveryPacket(msg)
                        if (parsed != null) {
                            val (ip, port, name) = parsed
                            Log.i(TAG, "Found server: $name at $ip:$port")
                            onServerFound(ip, port, name)
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // just loop
                    }
                }
            } catch (e: Exception) {
                if (running) Log.e(TAG, "Discovery error", e)
            }
        }
    }

    fun stop() {
        running = false
        socket?.close()
    }
}
