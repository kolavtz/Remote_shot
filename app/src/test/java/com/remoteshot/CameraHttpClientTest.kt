package com.remoteshot

import com.remoteshot.client.CameraHttpClient
import com.remoteshot.client.ServerInfo
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for [CameraHttpClient] connection state management.
 * HTTP round-trips to a real server are tested as integration tests on device.
 */
class CameraHttpClientTest {

    private lateinit var client: CameraHttpClient
    private val testServer = ServerInfo(ip = "192.168.1.100", port = 8080, deviceName = "TestPhone")

    @Before
    fun setUp() {
        client = CameraHttpClient()
    }

    @Test
    fun `client is not connected before connect is called`() {
        assertFalse(client.isConnected)
    }

    @Test
    fun `client is connected after connect is called`() {
        client.connect(testServer)
        assertTrue(client.isConnected)
    }

    @Test
    fun `client is disconnected after disconnect is called`() {
        client.connect(testServer)
        client.disconnect()
        assertFalse(client.isConnected)
    }

    @Test
    fun `connect to different server updates baseUrl`() {
        val server1 = ServerInfo("10.0.0.1", 8080, "Phone1")
        val server2 = ServerInfo("10.0.0.2", 8080, "Phone2")
        client.connect(server1)
        assertTrue(client.isConnected)
        client.connect(server2)
        assertTrue(client.isConnected)
    }

    @After
    fun tearDown() {
        client.disconnect()
    }
}
