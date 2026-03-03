package com.remoteshot.utils

import android.content.Context
import android.net.wifi.WifiManager
import java.net.InetAddress

object NetworkUtils {

    /**
     * Returns the device's local IPv4 address on the WiFi network,
     * or null if not connected to WiFi.
     */
    fun getLocalIpAddress(context: Context): String? {
        return try {
            val wm = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ip = wm.connectionInfo.ipAddress
            if (ip == 0) return null
            // Convert little-endian int to dotted-decimal string
            InetAddress.getByAddress(
                byteArrayOf(
                    (ip and 0xff).toByte(),
                    (ip shr 8 and 0xff).toByte(),
                    (ip shr 16 and 0xff).toByte(),
                    (ip shr 24 and 0xff).toByte()
                )
            ).hostAddress
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Computes the broadcast address from the local IP (replaces the host
     * portion with 255 for the given subnet – adequate for home /24 networks).
     */
    fun getBroadcastAddress(context: Context): String {
        val ip = getLocalIpAddress(context) ?: return "255.255.255.255"
        val parts = ip.split(".")
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.255"
        else "255.255.255.255"
    }

    const val HTTP_PORT = 8080
    const val UDP_DISCOVERY_PORT = 47777
    const val DISCOVERY_MAGIC = "REMOTESHOT_SERVER"
    const val UDP_BROADCAST_INTERVAL_MS = 2000L
}
