package app.byteme

object Validators {

    private val ipv4 = Regex(
        "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
    )
    private val ipv6Full = Regex("^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$")
    private val domain = Regex("^(?!-)[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*(\\.[A-Za-z]{2,})$")

    fun isIpv4(input: String): Boolean = ipv4.matches(input)

    fun isIp(input: String): Boolean = ipv4.matches(input) || ipv6Full.matches(input)

    fun isDomain(input: String): Boolean = domain.matches(input)

    fun isIpv4OrDomain(input: String): Boolean = isIpv4(input) || isDomain(input)

    fun isPort(port: Int?): Boolean = port != null && port in 1..65535
}
