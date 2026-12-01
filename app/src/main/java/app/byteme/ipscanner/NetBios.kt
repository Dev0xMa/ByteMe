package app.byteme.ipscanner

object NetBios {

    const val PORT = 137

    data class Status(val name: String?, val mac: String?)

    fun buildRequest(transactionId: Int): ByteArray {
        val packet = ByteArray(50)
        packet[0] = (transactionId shr 8).toByte()
        packet[1] = transactionId.toByte()
        packet[5] = 1
        packet[12] = 0x20

        val raw = ByteArray(16).also { it[0] = '*'.code.toByte() }
        raw.forEachIndexed { i, b ->
            val v = b.toInt() and 0xFF
            packet[13 + i * 2] = ('A'.code + (v shr 4)).toByte()
            packet[14 + i * 2] = ('A'.code + (v and 0x0F)).toByte()
        }
        packet[45] = 0
        packet[47] = 0x21
        packet[49] = 0x01
        return packet
    }

    fun parseResponse(data: ByteArray, length: Int = data.size): Status? {

        val countOffset = 56
        if (length <= countOffset) return null
        val count = data[countOffset].toInt() and 0xFF
        var offset = countOffset + 1
        var name: String? = null
        repeat(count) {
            if (offset + 18 > length) return Status(name, null)
            val entry = String(data, offset, 15, Charsets.US_ASCII).trimEnd(' ', '\u0000')
            val suffix = data[offset + 15].toInt() and 0xFF
            val isGroup = (data[offset + 16].toInt() and 0x80) != 0

            if (name == null && suffix == 0x00 && !isGroup && entry.isNotBlank()) name = entry
            offset += 18
        }
        val mac = if (offset + 6 <= length) {
            val bytes = data.copyOfRange(offset, offset + 6)
            if (bytes.all { it.toInt() == 0 }) null
            else bytes.joinToString(":") { "%02X".format(it) }
        } else null
        return Status(name, mac)
    }
}
