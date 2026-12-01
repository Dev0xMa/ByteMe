package app.byteme.portcheck

import app.byteme.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object PortCheckClient {

    sealed class Result {
        data class Checked(val open: Boolean, val millis: Long?) : Result()
        data class Rejected(val reason: String) : Result()
        data object NotConfigured : Result()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean get() = BuildConfig.PORTCHECK_URL.isNotBlank()

    @Throws(IOException::class)
    fun check(host: String, port: Int): Result {
        if (!isConfigured) return Result.NotConfigured

        val body = JSONObject().put("host", host).put("port", port).toString()
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(BuildConfig.PORTCHECK_URL)
            .header("X-App-Key", BuildConfig.PORTCHECK_KEY)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val json = JSONObject(response.body.string())
            if (!response.isSuccessful) {
                return Result.Rejected(json.optString("error", "http_${response.code}"))
            }
            return Result.Checked(
                open = json.optBoolean("open", false),
                millis = if (json.has("ms")) json.optLong("ms") else null
            )
        }
    }
}
