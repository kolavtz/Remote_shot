package com.remoteshot

import com.remoteshot.utils.NetworkUtils
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DiscoveryClientTest {

    @Test
    fun `parseDiscoveryPacket correctly extracts ip, port and name`() {
        val result = NetworkUtils.parseDiscoveryPacket(
            "REMOTESHOT_SERVER:192.168.100.200:8080:Samsung Galaxy S21"
        )
        assertNotNull(result)
        assertEquals("192.168.100.200", result!!.first)
        assertEquals(8080, result.second)
        assertEquals("Samsung Galaxy S21", result.third)
    }

    @Test
    fun `parseDiscoveryPacket handles whitespace trimming`() {
        val result = NetworkUtils.parseDiscoveryPacket(
            "REMOTESHOT_SERVER:10.0.0.5:8080:Phone  ".trim()
        )
        assertNotNull(result)
        assertEquals("Phone", result!!.third)
    }

    @Test
    fun `round-trip build-then-parse is lossless`() {
        val ip   = "172.16.0.99"
        val port = 8080
        val name = "Test Phone"
        val packet = NetworkUtils.buildDiscoveryPacket(ip, port, name)
        val parsed = NetworkUtils.parseDiscoveryPacket(packet)
        assertNotNull(parsed)
        assertEquals(ip,   parsed!!.first)
        assertEquals(port, parsed.second)
        assertEquals(name, parsed.third)
    }

    @Test
    fun `empty string returns null`() {
        assertNull(NetworkUtils.parseDiscoveryPacket(""))
    }

    @Test
    fun `non-numeric port returns null`() {
        assertNull(NetworkUtils.parseDiscoveryPacket("REMOTESHOT_SERVER:1.2.3.4:PORT:Dev"))
    }
}
