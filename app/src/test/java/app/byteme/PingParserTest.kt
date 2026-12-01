package app.byteme

import app.byteme.ping.PingParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PingParserTest {

    @Test
    fun `reply from ip`() {
        val r = PingParser.parse("64 bytes from 8.8.8.8: icmp_seq=1 ttl=117 time=14.2 ms")!!
        assertEquals("8.8.8.8", r.ip)
        assertEquals("64", r.bytes)
        assertEquals("1", r.icmpSeq)
        assertEquals("117", r.ttl)
        assertEquals("14.2 ms", r.time)
    }

    @Test
    fun `reply from domain uses resolved ip`() {
        val r = PingParser.parse("64 bytes from dns.google (8.8.4.4): icmp_seq=3 ttl=116 time=20.5 ms")!!
        assertEquals("8.8.4.4", r.ip)
        assertEquals("3", r.icmpSeq)
        assertEquals("20.5 ms", r.time)
    }

    @Test
    fun `timeout line`() {
        val r = PingParser.parse("Request timeout for icmp_seq=7", timedOutText = "Zaman aşımı")!!
        assertEquals("7", r.icmpSeq)
        assertEquals("Zaman aşımı", r.time)
    }

    @Test
    fun `unknown host error`() {
        val r = PingParser.parse("ping: unknown host nosuch.example")!!
        assertEquals("?", r.icmpSeq)
    }

    @Test
    fun `header and statistics lines are ignored`() {
        assertNull(PingParser.parse("PING 8.8.8.8 (8.8.8.8) 56(84) bytes of data."))
        assertNull(PingParser.parse("1 packets transmitted, 1 received, 0% packet loss, time 0ms"))
        assertNull(PingParser.parse(""))
    }
}
