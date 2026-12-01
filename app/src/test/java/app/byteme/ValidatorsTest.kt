package app.byteme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun ipv4() {
        assertTrue(Validators.isIpv4("192.168.0.1"))
        assertTrue(Validators.isIpv4("0.0.0.0"))
        assertFalse(Validators.isIpv4("256.0.0.1"))
        assertFalse(Validators.isIpv4("1.2.3"))
        assertFalse(Validators.isIpv4("1.2.3.4.5"))
    }

    @Test
    fun ipv6FullForm() {
        assertTrue(Validators.isIp("2001:0db8:0000:0000:0000:ff00:0042:8329"))
    }

    @Test
    fun domains() {
        assertTrue(Validators.isDomain("google.com"))
        assertTrue(Validators.isDomain("sub.example.com.tr"))
        assertFalse(Validators.isDomain("-bad.com"))
        assertFalse(Validators.isDomain("localhost"))
        assertFalse(Validators.isDomain("http://google.com"))
    }

    @Test
    fun ports() {
        assertTrue(Validators.isPort(1))
        assertTrue(Validators.isPort(65535))
        assertFalse(Validators.isPort(0))
        assertFalse(Validators.isPort(65536))
        assertFalse(Validators.isPort(null))
    }
}
