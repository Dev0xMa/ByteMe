package app.byteme.ipscanner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.xbill.DNS.DClass
import org.xbill.DNS.Message
import org.xbill.DNS.PTRRecord
import org.xbill.DNS.Record
import org.xbill.DNS.ReverseMap
import org.xbill.DNS.Section
import org.xbill.DNS.Type
import java.io.File
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import kotlin.random.Random

object NetworkScanner {

    private const val PING_TIMEOUT_MS = 500
    private const val TCP_TIMEOUT_MS = 300
    private const val UDP_TIMEOUT_MS = 700
    private const val REVERSE_DNS_TIMEOUT_MS = 1500L

    private val PROBE_PORTS = listOf(80, 443)

    fun isAlive(ip: String): Boolean {
        val address = InetAddress.getByName(ip)
        if (runCatching { address.isReachable(PING_TIMEOUT_MS) }.getOrDefault(false)) return true
        return PROBE_PORTS.any { port -> tcpAnswers(address, port) }
    }

    private fun tcpAnswers(address: InetAddress, port: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(address, port), TCP_TIMEOUT_MS) }
        true
    } catch (e: ConnectException) {
        true
    } catch (e: SocketTimeoutException) {
        false
    } catch (e: Exception) {
        false
    }

    data class Details(val name: String?, val mac: String?)

    suspend fun details(ip: String): Details = coroutineScope {
        val mdns = async(Dispatchers.IO) { mdnsName(ip) }
        val netbios = async(Dispatchers.IO) { netbiosStatus(ip) }
        val reverse = async(Dispatchers.IO) { reverseDns(ip) }
        val nb = netbios.await()
        Details(
            name = mdns.await() ?: nb?.name ?: reverse.await(),
            mac = nb?.mac ?: arpMac(ip)
        )
    }

    fun mdnsName(ip: String): String? = runCatching {
        val query = Message.newQuery(
            Record.newRecord(ReverseMap.fromAddress(ip), Type.PTR, DClass.IN)
        ).toWire()
        val response = udpExchange(ip, 5353, query) ?: return null
        Message(response).getSection(Section.ANSWER)
            .filterIsInstance<PTRRecord>()
            .firstOrNull()?.target?.toString(true)
            ?.removeSuffix(".local")
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun netbiosStatus(ip: String): NetBios.Status? = runCatching {
        val response = udpExchange(ip, NetBios.PORT, NetBios.buildRequest(Random.nextInt(0xFFFF)))
            ?: return null
        NetBios.parseResponse(response)
    }.getOrNull()

    private suspend fun reverseDns(ip: String): String? = withTimeoutOrNull(REVERSE_DNS_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip }
        }
    }

    fun arpMac(ip: String): String? = runCatching {
        File("/proc/net/arp").readLines().drop(1)
            .map { it.trim().split(Regex("\\s+")) }
            .firstOrNull { it.size >= 4 && it[0] == ip }
            ?.get(3)?.uppercase()
            ?.takeIf { it != "00:00:00:00:00:00" }
    }.getOrNull()

    private fun udpExchange(ip: String, port: Int, payload: ByteArray): ByteArray? =
        DatagramSocket().use { socket ->
            socket.soTimeout = UDP_TIMEOUT_MS
            socket.send(DatagramPacket(payload, payload.size, InetAddress.getByName(ip), port))
            val buffer = ByteArray(1500)
            val packet = DatagramPacket(buffer, buffer.size)
            try {
                socket.receive(packet)
                buffer.copyOf(packet.length)
            } catch (e: SocketTimeoutException) {
                null
            }
        }
}
