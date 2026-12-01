package app.byteme.wifiinfo

object WifiMath {

    enum class Band { GHZ_2_4, GHZ_5, GHZ_6, UNKNOWN }

    fun band(frequencyMhz: Int): Band = when (frequencyMhz) {
        in 2400..2500 -> Band.GHZ_2_4
        in 4900..5899 -> Band.GHZ_5
        in 5925..7125 -> Band.GHZ_6
        else -> Band.UNKNOWN
    }

    fun channel(frequencyMhz: Int): Int? = when (band(frequencyMhz)) {
        Band.GHZ_2_4 -> if (frequencyMhz == 2484) 14 else (frequencyMhz - 2407) / 5
        Band.GHZ_5 -> (frequencyMhz - 5000) / 5
        Band.GHZ_6 -> if (frequencyMhz == 5935) 2 else (frequencyMhz - 5950) / 5
        Band.UNKNOWN -> null
    }

    fun signalPercent(rssi: Int): Int = ((rssi + 100) * 2).coerceIn(0, 100)

    fun prefixToMask(prefix: Int): String {
        val p = prefix.coerceIn(0, 32)
        val mask = if (p == 0) 0L else (0xFFFFFFFFL shl (32 - p)) and 0xFFFFFFFFL
        return (3 downTo 0).joinToString(".") { ((mask shr (it * 8)) and 0xFF).toString() }
    }

    fun cleanSsid(raw: String?): String? {
        val s = raw?.removeSurrounding("\"")?.trim() ?: return null
        return s.takeIf { it.isNotEmpty() && it != "<unknown ssid>" }
    }

    fun cleanBssid(raw: String?): String? =
        raw?.uppercase()?.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" }
}
