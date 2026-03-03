package com.remoteshot.utils

import android.content.Context
import android.net.wifi.WifiManager
import java.net.InetAddress

object NetworkUtils {

    /**
     * Returns the device's WiFi IP address as a dotted-decimal string,
     * or null if WiFi is not connected.
     */
    fun getLocalIpAddress(context: Context): String? {
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return null
        val ipInt = wifiManager.connectionInfo.ipAddress
        if (ipInt == 0) return null
        return InetAddress.getByAddress(
            byteArrayOf(
                (ipInt and 0xFF).toByte(),
                (ipInt shr 8 and 0xFF).toByte(),
                (ipInt shr 16 and 0xFF).toByte(),
                (ipInt shr 24 and 0xFF).toByte()
            )
        ).hostAddress
    }

    /**
     * Returns the broadcast address for the current WiFi network.
     * Falls back to 255.255.255.255 if it cannot be determined.
     */
    fun getBroadcastAddress(context: Context): String {
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return "255.255.255.255"
        val dhcpInfo = wifiManager.dhcpInfo ?: return "255.255.255.255"
        val broadcast = (dhcpInfo.ipAddress and dhcpInfo.netmask) or dhcpInfo.netmask.inv()
        return InetAddress.getByAddress(
            byteArrayOf(
                (broadcast and 0xFF).toByte(),
                (broadcast shr 8 and 0xFF).toByte(),
                (broadcast shr 16 and 0xFF).toByte(),
                (broadcast shr 24 and 0xFF).toByte()
            )
        ).hostAddress ?: "255.255.255.255"
    }

    const val DISCOVERY_PORT = 47777
    const val SERVER_PORT    = 8080
    const val DISCOVERY_PREFIX = "REMOTESHOT_SERVER"

    /**
     * Parses a UDP discovery packet of the form:
     *   REMOTESHOT_SERVER:<ip>:<port>:<deviceName>
     * Returns a Triple(ip, port, deviceName) or null if malformed.
     */
    fun parseDiscoveryPacket(packet: String): Triple<String, Int, String>? {
        val parts = packet.split(":")
        if (parts.size < 4) return null
        if (parts[0] != DISCOVERY_PREFIX) return null
        val ip   = parts[1]
        val port = parts[2].toIntOrNull() ?: return null
        val name = parts.drop(3).joinToString(":")
        return Triple(ip, port, name)
    }

    /**
     * Builds a UDP discovery broadcast payload.
     */
    fun buildDiscoveryPacket(ip: String, port: Int, deviceName: String): String =
        "$DISCOVERY_PREFIX:$ip:$port:$deviceName"
}
