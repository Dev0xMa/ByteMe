package app.byteme

data class NetworkInfo(
    val ipAddress: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val usableHostRange: String,
    val subnetMask: String,
    val totalHosts: Long
)

class IpCalculator {

    companion object {
        fun prefixToMask(prefix: Int): String {
            require(prefix in 0..32)
            val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
            return longToIp(mask)
        }

        private fun longToIp(value: Long): String =
            listOf(24, 16, 8, 0).joinToString(".") { ((value shr it) and 0xFF).toString() }

        private fun ipToLong(ip: String): Long =
            ip.split(".").fold(0L) { acc, part -> (acc shl 8) or part.toLong() }
    }

    fun isValidIp(ip: String): Boolean = Validators.isIpv4(ip)

    fun isValidSubnetMask(subnetMask: String): Boolean =
        Validators.isIpv4(subnetMask) && (1..32).any { prefixToMask(it) == subnetMask }

    fun calculateNetworkInfo(ip: String, subnetMask: String): NetworkInfo? {
        if (!isValidIp(ip) || !isValidSubnetMask(subnetMask)) return null

        val ipValue = ipToLong(ip)
        val maskValue = ipToLong(subnetMask)
        val prefix = java.lang.Long.bitCount(maskValue)

        val network = ipValue and maskValue
        val broadcast = network or (maskValue.inv() and 0xFFFFFFFFL)

        val (first, last, hosts) = when (prefix) {
            32 -> Triple(network, network, 1L)
            31 -> Triple(network, broadcast, 2L)
            else -> Triple(network + 1, broadcast - 1, (1L shl (32 - prefix)) - 2)
        }

        return NetworkInfo(
            ipAddress = ip,
            networkAddress = longToIp(network),
            broadcastAddress = longToIp(broadcast),
            usableHostRange = "${longToIp(first)} - ${longToIp(last)}",
            subnetMask = subnetMask,
            totalHosts = hosts
        )
    }
}
