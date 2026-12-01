package app.byteme.whois

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

object WhoisClient {

    private const val IANA_WHOIS = "whois.iana.org"
    private const val BOOTSTRAP_DNS = "https://data.iana.org/rdap/dns.json"
    private const val BOOTSTRAP_IPV4 = "https://data.iana.org/rdap/ipv4.json"
    private const val SOCKET_TIMEOUT_MS = 10_000

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile private var dnsServices: JSONArray? = null
    @Volatile private var ipv4Services: JSONArray? = null

    @Throws(IOException::class)
    fun lookup(query: String): WhoisResult {
        val target = query.trim().lowercase().removeSuffix(".")
        val rdap = runCatching { rdap(target) }.getOrNull()
        if (rdap != null && rdap.fields.isNotEmpty()) return rdap
        return port43(target)
    }

    private fun rdap(target: String): WhoisResult? {
        val isIp = target.all { it.isDigit() || it == '.' }
        val base = if (isIp) ipv4Server(target) else domainServer(target)
        base ?: return null
        val url = base.trimEnd('/') + (if (isIp) "/ip/" else "/domain/") + target
        val request = Request.Builder().url(url).header("Accept", "application/rdap+json").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return WhoisParser.parseRdap(JSONObject(response.body.string()), "RDAP · " + response.request.url.host)
        }
    }

    private fun domainServer(domain: String): String? {
        val services = dnsServices ?: fetchBootstrap(BOOTSTRAP_DNS).also { dnsServices = it }

        val labels = domain.split('.')
        for (i in 1 until labels.size) {
            val suffix = labels.drop(i).joinToString(".")
            serverFor(services) { it == suffix }?.let { return it }
        }
        return null
    }

    private fun ipv4Server(ip: String): String? {
        val address = (InetAddress.getByName(ip) as? Inet4Address)?.address ?: return null
        val value = address.fold(0L) { acc, b -> (acc shl 8) or (b.toLong() and 0xFF) }
        val services = ipv4Services ?: fetchBootstrap(BOOTSTRAP_IPV4).also { ipv4Services = it }
        var best: String? = null
        var bestPrefix = -1
        for (i in 0 until services.length()) {
            val entry = services.optJSONArray(i) ?: continue
            val prefixes = entry.optJSONArray(0) ?: continue
            for (j in 0 until prefixes.length()) {
                val cidr = prefixes.optString(j)
                val length = cidr.substringAfter('/', "").toIntOrNull() ?: continue
                if (length > bestPrefix && inCidr(value, cidr.substringBefore('/'), length)) {
                    best = entry.optJSONArray(1)?.let { https(it) }
                    bestPrefix = length
                }
            }
        }
        return best
    }

    private fun inCidr(value: Long, network: String, length: Int): Boolean {
        val parts = network.split('.').map { it.toLongOrNull() ?: return false }
        if (parts.size != 4) return false
        val net = parts.fold(0L) { acc, p -> (acc shl 8) or p }
        val mask = if (length == 0) 0L else (0xFFFFFFFFL shl (32 - length)) and 0xFFFFFFFFL
        return (value and mask) == (net and mask)
    }

    private fun serverFor(services: JSONArray, match: (String) -> Boolean): String? {
        for (i in 0 until services.length()) {
            val entry = services.optJSONArray(i) ?: continue
            val keys = entry.optJSONArray(0) ?: continue
            if ((0 until keys.length()).any { match(keys.optString(it).lowercase()) }) {
                return entry.optJSONArray(1)?.let { https(it) }
            }
        }
        return null
    }

    private fun https(urls: JSONArray): String? =
        (0 until urls.length()).map { urls.optString(it) }.let { list ->
            list.firstOrNull { it.startsWith("https://") } ?: list.firstOrNull()
        }

    private fun fetchBootstrap(url: String): JSONArray {
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("bootstrap http ${response.code}")
            return JSONObject(response.body.string()).getJSONArray("services")
        }
    }

    @Throws(IOException::class)
    private fun port43(target: String): WhoisResult {
        val iana = query(IANA_WHOIS, target)
        val server = WhoisParser.referral(iana)
        if (server == null || server.equals(IANA_WHOIS, true)) return WhoisParser.parseText(iana, IANA_WHOIS)

        val q = if (server.equals("whois.arin.net", true)) "n + $target" else target
        return WhoisParser.parseText(query(server, q), server)
    }

    @Throws(IOException::class)
    private fun query(server: String, text: String): String =
        Socket().use { socket ->
            socket.connect(InetSocketAddress(server, 43), SOCKET_TIMEOUT_MS)
            socket.soTimeout = SOCKET_TIMEOUT_MS
            socket.getOutputStream().apply { write("$text\r\n".toByteArray()); flush() }
            socket.getInputStream().readBytes().toString(Charsets.UTF_8)
        }
}
