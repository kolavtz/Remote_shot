package com.remoteshot

import com.remoteshot.utils.NetworkUtils
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for the static constants and non-Android helper logic in [NetworkUtils].
 * (getLocalIpAddress / getBroadcastAddress require an Android Context so are
 *  integration-tested on device rather than here.)
 */
class NetworkUtilsTest {

    @Test
    fun `HTTP_PORT is 8080`() {
        assertEquals(8080, NetworkUtils.HTTP_PORT)
    }

    @Test
    fun `UDP_DISCOVERY_PORT is 47777`() {
        assertEquals(47777, NetworkUtils.UDP_DISCOVERY_PORT)
    }

    @Test
    fun `DISCOVERY_MAGIC is correct string`() {
        assertEquals("REMOTESHOT_SERVER", NetworkUtils.DISCOVERY_MAGIC)
    }

    @Test
    fun `UDP broadcast interval is 2000 ms`() {
        assertEquals(2000L, NetworkUtils.UDP_BROADCAST_INTERVAL_MS)
    }
}
