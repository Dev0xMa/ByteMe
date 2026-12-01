package app.byteme

import app.byteme.ipscanner.NetBios
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetBiosTest {

    @Test
    fun requestEncodesWildcardName() {
        val packet = NetBios.buildRequest(0x1234)
        assertEquals(50, packet.size)
        assertEquals(0x12, packet[0].toInt())
        assertEquals(0x34, packet[1].toInt())
        assertEquals("CK" + "AA".repeat(15), String(packet, 13, 32, Charsets.US_ASCII))
        assertEquals(0x21, packet[47].toInt())
    }

    private fun response(vararg names: Triple<String, Int, Boolean>, mac: ByteArray): ByteArray {
        val header = ByteArray(56)
        val body = mutableListOf<Byte>(names.size.toByte())
        for ((name, suffix, group) in names) {
            body += name.padEnd(15).toByteArray(Charsets.US_ASCII).toList()
            body += suffix.toByte()
            body += (if (group) 0x84 else 0x04).toByte()
            body += 0x00
        }
        body += mac.toList()
        return header + body.toByteArray()
    }

    @Test
    fun parsesComputerNameAndMac() {
        val data = response(
            Triple("WORKGROUP", 0x00, true),
            Triple("DESKTOP-ABC", 0x00, false),
            Triple("DESKTOP-ABC", 0x20, false),
            mac = byteArrayOf(0x98.toByte(), 0x9C.toByte(), 0x57, 0x6F, 0x99.toByte(), 0x32)
        )
        val status = NetBios.parseResponse(data)!!
        assertEquals("DESKTOP-ABC", status.name)
        assertEquals("98:9C:57:6F:99:32", status.mac)
    }

    @Test
    fun zeroMacIsIgnored() {
        val data = response(Triple("NAS", 0x00, false), mac = ByteArray(6))
        assertNull(NetBios.parseResponse(data)!!.mac)
    }

    @Test
    fun shortPacketIsRejected() {
        assertNull(NetBios.parseResponse(ByteArray(20)))
    }
}
