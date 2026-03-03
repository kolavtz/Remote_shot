package com.remoteshot.server

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.remoteshot.MainActivity
import com.remoteshot.NOTIFICATION_CHANNEL_ID
import com.remoteshot.R
import com.remoteshot.utils.NetworkUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

private const val TAG = "ServerService"
private const val NOTIF_ID = 1001

/**
 * Foreground service that:
 *  1. Starts the [CameraServer] (NanoHTTPD) on port 8080.
 *  2. Sends UDP discovery broadcasts every 2 s.
 *  3. Owns the [CameraController] and [MjpegStreamer] lifecycle.
 */
@AndroidEntryPoint
class ServerService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): ServerService = this@ServerService
    }

    private val binder = LocalBinder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var cameraController: CameraController
        private set

    private var httpServer: CameraServer? = null
    private var udpJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        cameraController = CameraController(applicationContext)
        val mjpeg = cameraController.mjpegStreamer
        httpServer = CameraServer(cameraController, mjpeg)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())
        startHttpServer()
        startUdpBroadcast()
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onDestroy() {
        scope.cancel()
        httpServer?.shutdown()
        cameraController.shutdown()
        Log.d(TAG, "ServerService destroyed")
        super.onDestroy()
    }

    // ──────────────────────────────────────────────────────────────────────────

    private fun startHttpServer() {
        try {
            httpServer?.start(/* timeout= */ 5000)
            Log.d(TAG, "HTTP server started on :${NetworkUtils.HTTP_PORT}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start HTTP server", e)
        }
    }

    private fun startUdpBroadcast() {
        udpJob = scope.launch {
            val deviceName = android.os.Build.MODEL
            val socket = DatagramSocket().apply { broadcast = true }
            val broadcastAddr = InetAddress.getByName("255.255.255.255")
            try {
                while (true) {
                    val ip = NetworkUtils.getLocalIpAddress(applicationContext) ?: "unknown"
                    val message = "${NetworkUtils.DISCOVERY_MAGIC}:$ip:${NetworkUtils.HTTP_PORT}:$deviceName"
                    val bytes = message.toByteArray(Charsets.UTF_8)
                    val packet = DatagramPacket(bytes, bytes.size, broadcastAddr, NetworkUtils.UDP_DISCOVERY_PORT)
                    socket.send(packet)
                    Log.v(TAG, "UDP broadcast: $message")
                    delay(NetworkUtils.UDP_BROADCAST_INTERVAL_MS)
                }
            } finally {
                socket.close()
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title_server))
            .setContentText(getString(R.string.notification_text_server))
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
