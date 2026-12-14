package com.prebot.forgepilot

import com.prebot.forgepilot.data.Net
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetTest {
    @Test
    fun privateHosts() {
        listOf("127.0.0.1", "localhost", "::1", "10.1.2.3", "172.16.0.1", "172.31.255.254", "192.168.1.5", "169.254.9.9", "printer.local", "nas")
            .forEach { assertTrue(it, Net.isPrivate(it)) }
        listOf("172.15.0.1", "172.32.0.1", "8.8.8.8", "example.com", "abc.trycloudflare.com", "github.com")
            .forEach { assertFalse(it, Net.isPrivate(it)) }
    }

    @Test
    fun schemesAndEnforcement() {
        assertEquals("http", Net.schemeFor("192.168.1.5"))
        assertEquals("http://192.168.1.5:4096", Net.normalize("192.168.1.5:4096"))
        assertEquals("http://mybox:8080", Net.normalize("mybox:8080"))
        assertEquals("https://api.example.com/v1", Net.normalize("api.example.com/v1"))
        assertFalse(Net.allows("http://8.8.8.8/x"))
        assertEquals("https://8.8.8.8/x", Net.enforce("http://8.8.8.8/x"))
        assertEquals("https://abc.trycloudflare.com", Net.enforce("https://abc.trycloudflare.com"))
        assertEquals("http://[::1]:4096", Net.normalize("[::1]:4096"))
    }
}
