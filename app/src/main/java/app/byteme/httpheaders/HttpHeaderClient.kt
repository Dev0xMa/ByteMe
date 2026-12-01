package app.byteme.httpheaders

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object HttpHeaderClient {

    private const val MAX_REDIRECTS = 10

    data class Hop(val url: String, val code: Int, val message: String)

    data class Result(
        val redirects: List<Hop>,
        val finalUrl: String,
        val code: Int,
        val message: String,
        val protocol: String,
        val tlsVersion: String?,
        val millis: Long,
        val headers: List<Pair<String, String>>,
    )

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun normalize(input: String): HttpUrl? {
        val text = input.trim()
        if (text.isEmpty() || text.contains(' ')) return null
        val withScheme = if (text.contains("://")) text else "https://$text"
        val url = withScheme.toHttpUrlOrNull() ?: return null
        return url.takeIf { it.host.contains('.') || it.host == "localhost" }
    }

    @Throws(IOException::class)
    fun fetch(start: HttpUrl): Result {
        val redirects = mutableListOf<Hop>()
        var url = start
        repeat(MAX_REDIRECTS + 1) {
            val begin = System.nanoTime()
            val response = execute(url, head = true).let { r ->
                if (r.code == 405 || r.code == 501) { r.close(); execute(url, head = false) } else r
            }
            response.use {
                val millis = (System.nanoTime() - begin) / 1_000_000
                val location = it.header("Location")
                val next = if (it.isRedirect && location != null) url.resolve(location) else null
                if (next == null) {
                    return Result(
                        redirects = redirects,
                        finalUrl = url.toString(),
                        code = it.code,
                        message = it.message,
                        protocol = it.protocol.toString().uppercase(),
                        tlsVersion = it.handshake?.tlsVersion?.javaName,
                        millis = millis,
                        headers = it.headers.map { (name, value) -> name to value },
                    )
                }
                redirects += Hop(url.toString(), it.code, it.message)
                url = next
            }
        }
        throw IOException("too_many_redirects")
    }

    private fun execute(url: HttpUrl, head: Boolean) = client.newCall(
        Request.Builder().url(url)
            .apply { if (head) head() else get() }
            .header("User-Agent", "ByteMe")
            .build()
    ).execute()
}

object SecurityHeaders {

    val CHECKED = listOf(
        "Strict-Transport-Security",
        "Content-Security-Policy",
        "X-Frame-Options",
        "X-Content-Type-Options",
        "Referrer-Policy",
        "Permissions-Policy",
    )

    fun evaluate(headers: List<Pair<String, String>>, isHttps: Boolean): List<Pair<String, Boolean>> {
        val names = headers.map { it.first.lowercase() }.toSet()
        return CHECKED
            .filter { isHttps || it != "Strict-Transport-Security" }
            .map { it to (it.lowercase() in names) }
    }
}
