package com.prebot.forgepilot

import com.prebot.forgepilot.data.ConnectLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectLinkTest {
    @Test
    fun parsesOpenCodePairPayload() {
        val offer = ConnectLink.parse("""{"code":"abc-123","urls":["https://pc.example.test:4096","http://192.168.1.8:4096"]}""")
        assertEquals("abc-123", offer?.pairingCode)
        assertEquals(listOf("https://pc.example.test:4096", "http://192.168.1.8:4096"), offer?.pairingUrls)
        assertTrue(offer?.password.orEmpty().isEmpty())
    }

    @Test
    fun keepsLegacyForgePilotLinkSupport() {
        val offer = ConnectLink.parse("forgepilot://connect?n=desk&u=192.168.1.8:4096&p=secret")
        assertEquals("desk", offer?.name)
        assertEquals("secret", offer?.password)
        assertNull(offer?.pairingCode)
    }
}
