package com.prebot.forgepilot

import com.prebot.forgepilot.data.syncBase
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncUrlTest {
    @Test
    fun syncBaseBuildsLanBridgeUrl() {
        assertEquals("http://192.168.1.5:4097", syncBase("192.168.1.5:4096"))
        assertEquals("http://192.168.1.5:4097", syncBase("http://192.168.1.5:4096"))
        assertEquals("http://192.168.1.5:4097", syncBase("http://192.168.1.5:4096/"))
        assertEquals("http://mybox:4097", syncBase("http://mybox"))
    }

    @Test
    fun syncBasePreservesTunnelUrl() {
        assertEquals("https://abc.trycloudflare.com", syncBase("https://abc.trycloudflare.com"))
        assertEquals("https://abc.trycloudflare.com/services", syncBase("https://abc.trycloudflare.com/services"))
        assertEquals("https://abc.trycloudflare.com", syncBase("https://abc.trycloudflare.com/"))
    }

    @Test
    fun syncBaseEnforcesHttpsForPublicHost() {
        assertEquals("https://8.8.8.8:4097", syncBase("http://8.8.8.8:4096"))
    }

    @Test
    fun syncBaseDoesNotOverflowPort() {
        assertEquals("http://mybox:65535", syncBase("http://mybox:65535"))
    }
}
