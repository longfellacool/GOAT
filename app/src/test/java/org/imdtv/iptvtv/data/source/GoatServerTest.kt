package org.imdtv.iptvtv.data.source

import java.net.InetAddress
import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoatServerTest {
    @Test fun pinsExactlyTheManagedHostname() {
        var lookup: String? = null
        val other = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val fallback = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                lookup = hostname
                return listOf(other)
            }
        }
        val dns = GoatServerDns(fallback)
        assertEquals(GOAT_SERVER_IP, dns.lookup(GOAT_SERVER_HOST).single().hostAddress)
        assertEquals(GOAT_SERVER_IP, dns.lookup("EZPZ928.COM").single().hostAddress)
        assertEquals(null, lookup)
        assertEquals(listOf(other), dns.lookup("example.com"))
        assertEquals("example.com", lookup)
        assertEquals(listOf(other), dns.lookup("ezpz928.com.example.com"))
    }

    @Test fun managesOnlyTheKnownServerWhenEditing() {
        assertTrue(isGoatServer(GOAT_SERVER_URL))
        assertTrue(isGoatServer("http://152.233.94.39:826/"))
        assertFalse(isGoatServer("http://ezpz928.com:8000"))
        assertFalse(isGoatServer("http://other.example:826"))
        assertTrue(usesGoatDns("http://ezpz928.com:826/live/stream.ts"))
        assertFalse(usesGoatDns("https://ezpz928.com.example.com/live"))
    }
}
