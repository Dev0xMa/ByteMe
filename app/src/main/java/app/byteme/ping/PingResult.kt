package app.byteme.ping

data class PingResult(
    val ip: String = "N/A",
    val bytes: String = "0",
    val icmpSeq: String = "?",
    val ttl: String = "N/A",
    val time: String = "Timed Out.",
    val domain: String? = null
)
