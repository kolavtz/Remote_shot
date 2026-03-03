package com.remoteshot.server

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import com.remoteshot.MainActivity
import com.remoteshot.R
import com.remoteshot.utils.NetworkUtils
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

/**
 * Foreground Service that:
 *  1. Starts the CameraX pipeline (via [CameraController]).
 *  2. Opens the NanoHTTPD HTTP server ([CameraServer]) on port 8080.
 *  3. Broadcasts UDP discovery packets every 2 s on port 47777.
 *
 * Runs as a LifecycleService so CameraX can bind to its lifecycle.
 */
class ServerService : LifecycleService() {

    private val TAG = "ServerService"
    private val CHANNEL_ID     = "remoteshot_service"
    private val NOTIFICATION_ID = 1001

    private var cameraController: CameraController? = null
    private var cameraServer: CameraServer? = null
    private var discoveryExecutor = Executors.newSingleThreadExecutor()
    private var discoverySocket: DatagramSocket? = null
    @Volatile private var discoveryRunning = false

    companion object {
        var isRunning = false
            private set
        var serverIp: String? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Starting…"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val ip = NetworkUtils.getLocalIpAddress(this) ?: "0.0.0.0"
        serverIp = ip

        // Init camera
        val controller = CameraController(this).also { cameraController = it }
        val deviceName = Build.MODEL

        // Init HTTP server
        val server = CameraServer(
            port        = NetworkUtils.SERVER_PORT,
            controller  = controller,
            deviceName  = deviceName,
            onShutter       = { capturePhoto() },
            onRecordStart   = { startRecording() },
            onRecordStop    = { stopRecording() },
            onZoom          = { level -> controller.setZoom(level) },
            onFlash         = { mode  -> controller.setFlash(mode) },
            onLens          = { facing -> controller.setFacing(facing == "front", this) }
        ).also { cameraServer = it }

        controller.onFrameAvailable = { jpeg -> server.pushFrame(jpeg) }
        controller.startCamera(this)
        server.start()

        // Start UDP discovery
        startUdpDiscovery(ip, deviceName)
        updateNotification("Running on $ip:${NetworkUtils.SERVER_PORT}")
        Log.i(TAG, "Server started on $ip:${NetworkUtils.SERVER_PORT}")
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        serverIp  = null
        discoveryRunning = false
        discoverySocket?.close()
        cameraServer?.stop()
        cameraController?.stopCamera()
        Log.i(TAG, "Server stopped")
    }

    // -----------------------------------------------------------------------
    // Camera actions
    // -----------------------------------------------------------------------

    private fun capturePhoto() {
        val file = createOutputFile("jpg")
        cameraController?.takePhoto(
            outputFile = file,
            onSaved    = { f -> scanToGallery(f) },
            onError    = { e -> Log.e(TAG, "Photo capture failed", e) }
        )
    }

    @androidx.annotation.RequiresApi(26)
    private fun startRecording() {
        val file = createOutputFile("mp4")
        cameraController?.startRecording(
            outputFile  = file,
            onFinalized = { f -> scanToGallery(f) },
            onError     = { e -> Log.e(TAG, "Recording failed", e) }
        )
    }

    private fun stopRecording() {
        cameraController?.stopRecording()
    }

    private fun createOutputFile(ext: String): File {
        val dir = getExternalFilesDir(null) ?: filesDir
        val ts  = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(dir, "RS_${ts}.$ext")
    }

    private fun scanToGallery(file: File) {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.scanFile(this, file).also { Log.d(TAG, "Scanned to gallery: ${file.path}") }
            null
        } else {
            android.net.Uri.fromFile(file)
        }
        uri?.let {
            sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, it))
        }
    }

    // -----------------------------------------------------------------------
    // UDP Discovery
    // -----------------------------------------------------------------------

    private fun startUdpDiscovery(ip: String, deviceName: String) {
        discoveryRunning = true
        val packet = NetworkUtils.buildDiscoveryPacket(ip, NetworkUtils.SERVER_PORT, deviceName)
        val wifiLock = (getSystemService(Context.WIFI_SERVICE) as WifiManager)
            .createMulticastLock("remoteshot")
        wifiLock.acquire()

        discoveryExecutor.execute {
            try {
                val socket = DatagramSocket().also {
                    it.broadcast = true
                    discoverySocket = it
                }
                val data    = packet.toByteArray()
                val address = InetAddress.getByName("255.255.255.255")
                val udpPkt  = DatagramPacket(data, data.size, address, NetworkUtils.DISCOVERY_PORT)
                while (discoveryRunning) {
                    try {
                        socket.send(udpPkt)
                    } catch (e: Exception) { /* ignore send errors */ }
                    Thread.sleep(2000)
                }
            } catch (e: Exception) {
                Log.e(TAG, "UDP discovery error", e)
            } finally {
                wifiLock.release()
            }
        }
    }

    // -----------------------------------------------------------------------
    // Notification
    // -----------------------------------------------------------------------

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "RemoteShot Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "RemoteShot camera server" }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    private fun buildNotification(status: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("RemoteShot – Server Running")
            .setContentText(status)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun updateNotification(status: String) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(status))
    }
}
