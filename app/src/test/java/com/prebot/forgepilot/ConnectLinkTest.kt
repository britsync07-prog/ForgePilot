package com.prebot.forgepilot

import com.prebot.forgepilot.data.ConnectLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ConnectLinkTest {
    @Test
    fun openCodePairJson() {
        val offer = ConnectLink.parse("{\"code\":\"abc123\",\"urls\":[\"https://abc.trycloudflare.com\"]}")

        assertEquals(ConnectLink.Offer("OpenCode", "https://abc.trycloudflare.com", code = "abc123"), offer)
    }

    @Test
    fun openCodePairJsonAddsHttpForPrivateBareHost() {
        val offer = ConnectLink.parse("{\"code\":\"abc123\",\"urls\":[\"192.168.1.5:4096\"]}")

        assertEquals("http://192.168.1.5:4096", offer?.url)
    }

    @Test
    fun connectUrlWithPairingCode() {
        val offer = ConnectLink.parse("https://abc.trycloudflare.com/auth/connect/XYZ987")

        assertEquals("https://abc.trycloudflare.com", offer?.url)
        assertEquals("XYZ987", offer?.code)
    }

    @Test
    fun fullAppLink() {
        val offer = ConnectLink.parse("forgepilot://connect?n=Mac%20mini&u=192.168.1.5:4096&p=hunter2&s=ses_123")

        assertEquals("Mac mini", offer?.name)
        assertEquals("http://192.168.1.5:4096", offer?.url)
        assertEquals("hunter2", offer?.password)
        assertEquals("ses_123", offer?.session)
    }

    @Test
    fun appLinkNeedsUrl() {
        assertNull(ConnectLink.parse("forgepilot://connect"))
    }

    @Test
    fun rejectsGarbageAndWrongAppHost() {
        assertNull(ConnectLink.parse("hello there"))
        assertNull(ConnectLink.parse(""))
        assertNull(ConnectLink.parse("forgepilot://settings?u=x"))
    }

    @Test
    fun jsonCodeNeedsUsableUrl() {
        assertNull(ConnectLink.parse("{\"code\":\"abc123\",\"urls\":[]}"))
        assertNull(ConnectLink.parse("{\"code\":\"abc123\",\"urls\":[\"\"]}"))
    }
}
