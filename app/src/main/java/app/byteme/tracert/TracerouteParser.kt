package app.byteme.tracert

class TracerouteParser {

    data class Hop(
        val number: Int,
        val host: String?,
        val timesMs: List<String>,
        val timeouts: Int,
    )

    private val text = StringBuilder()

    val destinationIp: String?
        get() = HEADER.find(text)?.groupValues?.get(1)

    fun feed(chunk: String): List<Hop> {
        text.append(chunk)
        return hops()
    }

    fun hops(): List<Hop> = text.lines().mapNotNull { parseLine(it) }

    fun reachedDestination(): Boolean {
        val ip = destinationIp ?: return false
        return hops().lastOrNull()?.host?.let { it == ip || it.endsWith("($ip)") } == true
    }

    companion object {
        private val HEADER = Regex("""traceroute to \S+ \(([^)]+)\)""")
        private val HOP_LINE = Regex("""^\s*(\d+)\s+(.*)$""")
        private val NAMED_HOST = Regex("""([^\s()*]+)\s+\(([^)]+)\)""")
        private val BARE_HOST = Regex("""^\s*([0-9]{1,3}(?:\.[0-9]{1,3}){3}|[0-9a-fA-F]*:[0-9a-fA-F:]+)(?=\s|$)""")
        private val TIME = Regex("""([0-9]+(?:\.[0-9]+)?)\s*ms""")

        fun parseLine(line: String): Hop? {
            val match = HOP_LINE.find(line) ?: return null
            val number = match.groupValues[1].toInt()
            val rest = match.groupValues[2]

            val host = NAMED_HOST.find(rest)?.let { m ->
                val (name, ip) = m.destructured
                if (name == ip) ip else "$name ($ip)"
            } ?: BARE_HOST.find(rest)?.groupValues?.get(1)

            return Hop(
                number = number,
                host = host,
                timesMs = TIME.findAll(rest).map { it.groupValues[1] }.toList(),
                timeouts = rest.count { it == '*' },
            )
        }
    }
}
