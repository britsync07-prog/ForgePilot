package com.prebot.forgepilot

import com.prebot.forgepilot.data.ConnectLink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PairingStateTest {
    @Before
    fun setUp() {
        ConnectLink.pending = null
    }

    @After
    fun tearDown() {
        ConnectLink.pending = null
    }

    @Test
    fun garbageDoesNotCreatePendingOffer() {
        assertFalse(ConnectLink.offer("not a pairing code"))
        assertNull(ConnectLink.pending)
    }

    @Test
    fun validCodeCreatesPendingOffer() {
        assertTrue(ConnectLink.offer("{\"code\":\"abc123\",\"urls\":[\"https://abc.trycloudflare.com\"]}"))

        assertEquals("abc123", ConnectLink.pending?.code)
        assertEquals("https://abc.trycloudflare.com", ConnectLink.pending?.url)
    }

    @Test
    fun secondOfferReplacesPendingOffer() {
        ConnectLink.offer("{\"code\":\"first\",\"urls\":[\"https://one.trycloudflare.com\"]}")

        assertTrue(ConnectLink.offer("{\"code\":\"second\",\"urls\":[\"https://two.trycloudflare.com\"]}"))
        assertEquals("second", ConnectLink.pending?.code)
        assertEquals("https://two.trycloudflare.com", ConnectLink.pending?.url)
    }
}
