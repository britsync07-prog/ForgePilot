package com.prebot.forgepilot

import com.prebot.forgepilot.data.Devices
import org.junit.Assert.assertEquals
import org.junit.Test

class DevicesUrlTest {
    @Test
    fun normalizeAddsHttpAndDefaultPortToBarePrivateHost() {
        assertEquals("http://192.168.1.5:4096", Devices.normalize("192.168.1.5"))
    }

    @Test
    fun normalizePreservesExplicitPort() {
        assertEquals("http://192.168.1.5:5000", Devices.normalize("192.168.1.5:5000"))
    }

    @Test
    fun normalizePreservesHttpsTunnelWithoutDefaultPort() {
        assertEquals("https://abc.trycloudflare.com", Devices.normalize("https://abc.trycloudflare.com/"))
    }

    @Test
    fun normalizeAddsDefaultPortToHttpHost() {
        assertEquals("http://mybox:4096", Devices.normalize("http://mybox"))
    }

    @Test
    fun hostRemovesPathAndPort() {
        assertEquals("abc.trycloudflare.com", Devices.host("https://abc.trycloudflare.com/x/y"))
        assertEquals("192.168.1.5", Devices.host("http://192.168.1.5:4096"))
    }
}
