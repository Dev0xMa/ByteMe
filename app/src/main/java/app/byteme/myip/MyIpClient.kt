package app.byteme.myip

import app.byteme.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object MyIpClient {

    data class Info(
        val ip: String,
        val version: Int,
        val country: String?,
        val region: String?,
        val city: String?,
        val timezone: String?,
        val asn: Long?,
        val isp: String?,
    )

    sealed class Result {
        data class Success(val info: Info) : Result()
        data class Rejected(val reason: String) : Result()
        data object NotConfigured : Result()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Throws(IOException::class)
    fun fetch(): Result {
        if (BuildConfig.PORTCHECK_URL.isBlank()) return Result.NotConfigured

        val request = Request.Builder()
            .url(BuildConfig.PORTCHECK_URL.trimEnd('/') + "/whoami")
            .header("X-App-Key", BuildConfig.PORTCHECK_KEY)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val json = JSONObject(response.body.string())
            if (!response.isSuccessful) {
                return Result.Rejected(json.optString("error", "http_${response.code}"))
            }
            return Result.Success(
                Info(
                    ip = json.getString("ip"),
                    version = json.optInt("version", 4),
                    country = json.optStringOrNull("country"),
                    region = json.optStringOrNull("region"),
                    city = json.optStringOrNull("city"),
                    timezone = json.optStringOrNull("timezone"),
                    asn = if (json.isNull("asn")) null else json.optLong("asn"),
                    isp = json.optStringOrNull("isp"),
                )
            )
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
