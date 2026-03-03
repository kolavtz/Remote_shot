package com.remoteshot

import com.remoteshot.client.DiscoveryService
import com.remoteshot.utils.NetworkUtils
import org.junit.Assert.*
import org.junit.Test

class DiscoveryServiceTest {

    @Test
    fun `parseDiscoveryPacket returns ServerInfo for valid packet`() {
        val packet = "${NetworkUtils.DISCOVERY_MAGIC}:192.168.1.5:8080:Pixel 7"
        val result = DiscoveryService.parseDiscoveryPacket(packet)
        assertNotNull(result)
        assertEquals("192.168.1.5", result!!.ip)
        assertEquals(8080, result.port)
        assertEquals("Pixel 7", result.deviceName)
    }

    @Test
    fun `parseDiscoveryPacket returns null for wrong magic`() {
        val packet = "WRONGMAGIC:192.168.1.5:8080:Phone"
        val result = DiscoveryService.parseDiscoveryPacket(packet)
        assertNull(result)
    }

    @Test
    fun `parseDiscoveryPacket returns null for too-short packet`() {
        val result = DiscoveryService.parseDiscoveryPacket("REMOTESHOT_SERVER:only")
        assertNull(result)
    }

    @Test
    fun `parseDiscoveryPacket returns null for non-numeric port`() {
        val packet = "${NetworkUtils.DISCOVERY_MAGIC}:192.168.1.5:BADPORT:Phone"
        val result = DiscoveryService.parseDiscoveryPacket(packet)
        assertNull(result)
    }

    @Test
    fun `ServerInfo baseUrl is correctly formed`() {
        val info = DiscoveryService.parseDiscoveryPacket(
            "${NetworkUtils.DISCOVERY_MAGIC}:10.0.0.1:8080:TestPhone"
        )!!
        assertEquals("http://10.0.0.1:8080", info.baseUrl)
    }

    @Test
    fun `parseDiscoveryPacket handles device name with colons`() {
        // Device name itself contains a colon (edge case)
        val packet = "${NetworkUtils.DISCOVERY_MAGIC}:192.168.0.2:8080:Brand:Model"
        val result = DiscoveryService.parseDiscoveryPacket(packet)
        assertNotNull(result)
        assertEquals("Brand:Model", result!!.deviceName)
    }
}
