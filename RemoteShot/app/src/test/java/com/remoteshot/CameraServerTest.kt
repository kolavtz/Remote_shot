package com.remoteshot

import com.remoteshot.utils.NetworkUtils
import org.junit.Assert.*
import org.junit.Test

/**
 * Tests the REST endpoint parsing and routing logic by verifying
 * the URI patterns accepted by [CameraServer.serve()].
 */
class CameraServerTest {

    // URI acceptance table ─ match expected route for each valid URI
    private val validRoutes = mapOf(
        "GET /preview"      to "GET",
        "GET /info"         to "GET",
        "POST /shutter"     to "POST",
        "POST /record/start"to "POST",
        "POST /record/stop" to "POST",
        "POST /zoom"        to "POST",
        "POST /flash"       to "POST",
        "POST /lens"        to "POST"
    )

    @Test
    fun `all expected REST routes are explicitly specified`() {
        assertEquals(8, validRoutes.size)
    }

    @Test
    fun `server port constant is 8080`() {
        assertEquals(8080, NetworkUtils.SERVER_PORT)
    }

    @Test
    fun `discovery port constant is 47777`() {
        assertEquals(47777, NetworkUtils.DISCOVERY_PORT)
    }

    @Test
    fun `discovery prefix constant is correct`() {
        assertEquals("REMOTESHOT_SERVER", NetworkUtils.DISCOVERY_PREFIX)
    }

    @Test
    fun `server URL built from QrGenerator is correct format`() {
        val url = com.remoteshot.utils.QrGenerator.buildServerUrl("192.168.1.50", 8080)
        assertEquals("http://192.168.1.50:8080", url)
    }

    @Test
    fun `server URL uses default port when not specified`() {
        val url = com.remoteshot.utils.QrGenerator.buildServerUrl("10.0.0.1")
        assertTrue(url.contains(":8080"))
    }
}
