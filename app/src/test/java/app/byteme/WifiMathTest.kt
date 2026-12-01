package app.byteme

import app.byteme.wifiinfo.WifiMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiMathTest {

    @Test
    fun channels() {
        assertEquals(1, WifiMath.channel(2412))
        assertEquals(6, WifiMath.channel(2437))
        assertEquals(14, WifiMath.channel(2484))
        assertEquals(36, WifiMath.channel(5180))
        assertEquals(149, WifiMath.channel(5745))
        assertEquals(1, WifiMath.channel(5955))
        assertNull(WifiMath.channel(-1))
    }

    @Test
    fun signalPercent() {
        assertEquals(0, WifiMath.signalPercent(-110))
        assertEquals(50, WifiMath.signalPercent(-75))
        assertEquals(100, WifiMath.signalPercent(-40))
    }

    @Test
    fun masks() {
        assertEquals("255.255.255.0", WifiMath.prefixToMask(24))
        assertEquals("255.255.240.0", WifiMath.prefixToMask(20))
        assertEquals("0.0.0.0", WifiMath.prefixToMask(0))
        assertEquals("255.255.255.255", WifiMath.prefixToMask(32))
    }

    @Test
    fun ssidAndBssid() {
        assertEquals("Ev Ağı", WifiMath.cleanSsid("\"Ev Ağı\""))
        assertNull(WifiMath.cleanSsid("<unknown ssid>"))
        assertNull(WifiMath.cleanBssid("02:00:00:00:00:00"))
        assertEquals("AA:BB:CC:00:11:22", WifiMath.cleanBssid("aa:bb:cc:00:11:22"))
    }
}
