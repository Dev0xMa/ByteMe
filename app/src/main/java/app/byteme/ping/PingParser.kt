package app.byteme.ping

object PingParser {

    private val ipRegex =
        """(\d+)\sbytes\sfrom\s([\d.]+):\sicmp_seq=(\d+)\sttl=(\d+)\stime=([\d.]+)\sms""".toRegex()
    private val domainRegex =
        """(\d+)\sbytes\sfrom\s([a-zA-Z0-9.-]+)\s\(([\d.]+)\):\sicmp_seq=(\d+)\sttl=(\d+)\stime=([\d.]+)\sms""".toRegex()
    private val timeoutRegex = """Request timeout for icmp_seq=(\d+)""".toRegex()
    private val errorRegex = """ping:.*(unknown host|failed|unreachable)""".toRegex()

    fun parse(line: String, timedOutText: String = "Timed Out"): PingResult? {
        timeoutRegex.find(line)?.let {
            return PingResult(ip = "N/A", bytes = "0", icmpSeq = it.groupValues[1], ttl = "N/A", time = timedOutText)
        }
        errorRegex.find(line)?.let {
            return PingResult(ip = "N/A", bytes = "0", icmpSeq = "?", ttl = "N/A", time = it.value)
        }
        domainRegex.find(line)?.let {
            val (bytes, _, ip, icmpSeq, ttl, time) = it.destructured
            return PingResult(ip = ip, bytes = bytes, icmpSeq = icmpSeq, ttl = ttl, time = "$time ms")
        }
        ipRegex.find(line)?.let {
            val (bytes, ip, icmpSeq, ttl, time) = it.destructured
            return PingResult(ip = ip, bytes = bytes, icmpSeq = icmpSeq, ttl = ttl, time = "$time ms")
        }
        return null
    }
}
