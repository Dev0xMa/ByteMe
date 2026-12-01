package app.byteme

import app.byteme.httpheaders.HttpHeaderClient
import app.byteme.httpheaders.SecurityHeaders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class HttpHeadersTest {

    @Test
    fun normalizeAddsHttps() {
        assertEquals("https://example.com/", HttpHeaderClient.normalize("example.com").toString())
        assertEquals("http://example.com/a", HttpHeaderClient.normalize(" http://example.com/a ").toString())
    }

    @Test
    fun normalizeRejectsGarbage() {
        assertNull(HttpHeaderClient.normalize(""))
        assertNull(HttpHeaderClient.normalize("not a url"))
        assertNull(HttpHeaderClient.normalize("nodot"))
    }

    @Test
    fun securityHeadersCaseInsensitive() {
        val result = SecurityHeaders.evaluate(
            listOf("strict-transport-security" to "max-age=1", "X-Frame-Options" to "DENY"),
            isHttps = true
        ).toMap()
        assertEquals(true, result["Strict-Transport-Security"])
        assertEquals(true, result["X-Frame-Options"])
        assertEquals(false, result["Content-Security-Policy"])
    }

    @Test
    fun hstsSkippedOnPlainHttp() {
        val names = SecurityHeaders.evaluate(emptyList(), isHttps = false).map { it.first }
        assertFalse("Strict-Transport-Security" in names)
    }
}
