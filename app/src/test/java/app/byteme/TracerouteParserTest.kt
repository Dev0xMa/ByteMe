package app.byteme

import app.byteme.tracert.TracerouteParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TracerouteParserTest {

    private val chunks = listOf(
        "traceroute to 8.8.8.8 (8.8.8.8), 30 hops max, 60 byte packets",
        "\n 1 ", " LAPTOP-EXAMPLE.mshome.net (192.168.137.1)", "  1.902 ms", "  1.501 ms", "  1.333 ms",
        "\n 2 ", " *", " *", " *",
        "\n 3 ", " 192.168.1.1 (192.168.1.1)", "  4.231 ms", "  3.101 ms", "  2.124 ms",
    )

    @Test
    fun fragmentsBecomeHops() {
        val parser = TracerouteParser()
        var hops = emptyList<TracerouteParser.Hop>()
        chunks.forEach { hops = parser.feed(it) }

        assertEquals(3, hops.size)
        assertEquals("LAPTOP-EXAMPLE.mshome.net (192.168.137.1)", hops[0].host)
        assertEquals(listOf("1.902", "1.501", "1.333"), hops[0].timesMs)

        assertEquals(2, hops[1].number)
        assertNull(hops[1].host)
        assertEquals(3, hops[1].timeouts)

        assertEquals("192.168.1.1", hops[2].host)
    }

    @Test
    fun headerIsNotAHop() {
        val parser = TracerouteParser()
        assertTrue(parser.feed(chunks[0]).isEmpty())
        assertEquals("8.8.8.8", parser.destinationIp)
    }

    @Test
    fun partialHopIsShownWhileRunning() {
        val parser = TracerouteParser()
        val hops = parser.feed(chunks.take(3).joinToString(""))
        assertEquals(1, hops.size)
        assertTrue(hops[0].timesMs.isEmpty())
    }

    @Test
    fun reachedDestination() {
        val parser = TracerouteParser()
        chunks.forEach { parser.feed(it) }
        assertFalse(parser.reachedDestination())
        parser.feed("\n 4 ")
        parser.feed(" dns.google (8.8.8.8)  20.1 ms")
        assertTrue(parser.reachedDestination())
    }

    @Test
    fun bareIpHop() {
        val hop = TracerouteParser.parseLine(" 5  10.0.0.1  3.4 ms * 2.9 ms")!!
        assertEquals("10.0.0.1", hop.host)
        assertEquals(listOf("3.4", "2.9"), hop.timesMs)
        assertEquals(1, hop.timeouts)
    }
}
