package com.remoteshot

import com.remoteshot.utils.NetworkUtils
import org.junit.Assert.*
import org.junit.Test

class NetworkUtilsTest {

    @Test
    fun `parseDiscoveryPacket returns correct values for well-formed packet`() {
        val result = NetworkUtils.parseDiscoveryPacket(
            "REMOTESHOT_SERVER:192.168.1.5:8080:Pixel 6"
        )
        assertNotNull(result)
        assertEquals("192.168.1.5", result!!.first)
        assertEquals(8080, result.second)
        assertEquals("Pixel 6", result.third)
    }

    @Test
    fun `parseDiscoveryPacket handles device names containing colons`() {
        // e.g. "OnePlus:Nord"
        val result = NetworkUtils.parseDiscoveryPacket(
            "REMOTESHOT_SERVER:10.0.0.1:8080:OnePlus:Nord"
        )
        assertNotNull(result)
        assertEquals("OnePlus:Nord", result!!.third)
    }

    @Test
    fun `parseDiscoveryPacket returns null for wrong prefix`() {
        val result = NetworkUtils.parseDiscoveryPacket("OTHER_APP:192.168.1.5:8080:Phone")
        assertNull(result)
    }

    @Test
    fun `parseDiscoveryPacket returns null for too-few segments`() {
        val result = NetworkUtils.parseDiscoveryPacket("REMOTESHOT_SERVER:192.168.1.5")
        assertNull(result)
    }

    @Test
    fun `parseDiscoveryPacket returns null when port is not a number`() {
        val result = NetworkUtils.parseDiscoveryPacket("REMOTESHOT_SERVER:192.168.1.5:abc:Phone")
        assertNull(result)
    }

    @Test
    fun `buildDiscoveryPacket produces parseable packet`() {
        val packet = NetworkUtils.buildDiscoveryPacket("192.168.0.10", 8080, "Test Device")
        val parsed = NetworkUtils.parseDiscoveryPacket(packet)
        assertNotNull(parsed)
        assertEquals("192.168.0.10", parsed!!.first)
        assertEquals(8080, parsed.second)
        assertEquals("Test Device", parsed.third)
    }
}
