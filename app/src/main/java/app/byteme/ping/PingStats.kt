package app.byteme.ping

object PingStats {

    enum class Level { GOOD, SLOW, BAD }

    private val MS = Regex("""^([0-9]+(?:\.[0-9]+)?) ms$""")

    fun millis(result: PingResult): Double? = MS.find(result.time.trim())?.groupValues?.get(1)?.toDoubleOrNull()

    fun level(ms: Double?): Level = when {
        ms == null -> Level.BAD
        ms < GOOD_LIMIT_MS -> Level.GOOD
        ms < SLOW_LIMIT_MS -> Level.SLOW
        else -> Level.BAD
    }

    data class Summary(val sent: Int, val received: Int, val averageMs: Double?) {
        val lossPercent: Int get() = if (sent == 0) 0 else Math.round((sent - received) * 100.0 / sent).toInt()
    }

    fun summarize(results: List<PingResult>): Summary {
        val times = results.mapNotNull { millis(it) }
        return Summary(results.size, times.size, times.takeIf { it.isNotEmpty() }?.average())
    }

    const val GOOD_LIMIT_MS = 50.0
    const val SLOW_LIMIT_MS = 150.0
}
