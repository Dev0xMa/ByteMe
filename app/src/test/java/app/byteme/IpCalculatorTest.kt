package app.byteme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpCalculatorTest {

    private val calc = IpCalculator()

    @Test
    fun `slash 24 network`() {
        val info = calc.calculateNetworkInfo("192.168.1.10", "255.255.255.0")!!
        assertEquals("192.168.1.0", info.networkAddress)
        assertEquals("192.168.1.255", info.broadcastAddress)
        assertEquals("192.168.1.1 - 192.168.1.254", info.usableHostRange)
        assertEquals(254L, info.totalHosts)
    }

    @Test
    fun `slash 30 network`() {
        val info = calc.calculateNetworkInfo("10.0.0.6", "255.255.255.252")!!
        assertEquals("10.0.0.4", info.networkAddress)
        assertEquals("10.0.0.7", info.broadcastAddress)
        assertEquals("10.0.0.5 - 10.0.0.6", info.usableHostRange)
        assertEquals(2L, info.totalHosts)
    }

    @Test
    fun `slash 31 point to point has two hosts`() {
        val info = calc.calculateNetworkInfo("10.0.0.1", "255.255.255.254")!!
        assertEquals("10.0.0.0 - 10.0.0.1", info.usableHostRange)
        assertEquals(2L, info.totalHosts)
    }

    @Test
    fun `slash 32 is a single host`() {
        val info = calc.calculateNetworkInfo("8.8.8.8", "255.255.255.255")!!
        assertEquals("8.8.8.8 - 8.8.8.8", info.usableHostRange)
        assertEquals(1L, info.totalHosts)
    }

    @Test
    fun `slash 16 crosses octet boundary`() {
        val info = calc.calculateNetworkInfo("172.16.45.200", "255.255.0.0")!!
        assertEquals("172.16.0.0", info.networkAddress)
        assertEquals("172.16.255.255", info.broadcastAddress)
        assertEquals("172.16.0.1 - 172.16.255.254", info.usableHostRange)
        assertEquals(65534L, info.totalHosts)
    }

    @Test
    fun `slash 1 host count does not overflow`() {
        val info = calc.calculateNetworkInfo("200.1.2.3", "128.0.0.0")!!
        assertEquals("128.0.0.0", info.networkAddress)
        assertEquals(2147483646L, info.totalHosts)
    }

    @Test
    fun `invalid inputs return null`() {
        assertNull(calc.calculateNetworkInfo("256.1.1.1", "255.255.255.0"))
        assertNull(calc.calculateNetworkInfo("192.168.1.1", "255.0.255.0"))
        assertNull(calc.calculateNetworkInfo("abc", "255.255.255.0"))
    }

    @Test
    fun `prefix to mask`() {
        assertEquals("255.255.255.0", IpCalculator.prefixToMask(24))
        assertEquals("255.255.255.128", IpCalculator.prefixToMask(25))
        assertEquals("128.0.0.0", IpCalculator.prefixToMask(1))
        assertEquals("255.255.255.255", IpCalculator.prefixToMask(32))
    }

    @Test
    fun `mask validation`() {
        assertTrue(calc.isValidSubnetMask("255.255.252.0"))
        assertFalse(calc.isValidSubnetMask("255.255.255.1"))
        assertFalse(calc.isValidSubnetMask("0.0.0.0"))
    }
}
