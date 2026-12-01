package app.byteme

import app.byteme.ping.PingResult
import app.byteme.ping.PingStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PingStatsTest {

    @Test
    fun readsMillisecondsOnlyFromRealReplies() {
        assertEquals(14.2, PingStats.millis(PingResult(time = "14.2 ms"))!!, 0.001)
        assertNull(PingStats.millis(PingResult(time = "Timed out")))
        assertNull(PingStats.millis(PingResult(time = "Failed: unknown host")))
    }

    @Test
    fun levelsFollowLimits() {
        assertEquals(PingStats.Level.GOOD, PingStats.level(49.9))
        assertEquals(PingStats.Level.SLOW, PingStats.level(50.0))
        assertEquals(PingStats.Level.BAD, PingStats.level(150.0))
        assertEquals(PingStats.Level.BAD, PingStats.level(null))
    }

    @Test
    fun summaryCountsLossAndAverage() {
        val s = PingStats.summarize(listOf(
            PingResult(time = "10 ms"), PingResult(time = "20 ms"),
            PingResult(time = "Timed out"), PingResult(time = "30 ms"),
        ))
        assertEquals(4, s.sent)
        assertEquals(3, s.received)
        assertEquals(25, s.lossPercent)
        assertEquals(20.0, s.averageMs!!, 0.001)
        assertNull(PingStats.summarize(emptyList()).averageMs)
        assertEquals(0, PingStats.summarize(emptyList()).lossPercent)
    }
}
