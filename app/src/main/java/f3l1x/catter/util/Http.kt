package f3l1x.catter.util

import android.os.SystemClock
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

data class HttpResponse(val body: String, val url: String)

object Http {

    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 30_000
    const val PROBE_TIMEOUT_MS = 10_000

    fun connection(
        url: String,
        headers: Map<String, String> = emptyMap(),
        method: String = "GET",
        readTimeoutMs: Int = READ_TIMEOUT_MS,
    ): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = readTimeoutMs
        instanceFollowRedirects = true
        setRequestProperty("Accept-Encoding", "gzip")
        headers.forEach { (name, value) -> setRequestProperty(name, value) }
    }

    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutMs: Int = READ_TIMEOUT_MS,
    ): String = exchange(url, headers = headers, readTimeoutMs = readTimeoutMs).body

    fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutMs: Int = READ_TIMEOUT_MS,
    ): String = exchange(
        url = url,
        method = "POST",
        body = body,
        headers = headers,
        readTimeoutMs = readTimeoutMs,
    ).body

    fun finalUrl(
        url: String,
        headers: Map<String, String> = emptyMap(),
        readTimeoutMs: Int = PROBE_TIMEOUT_MS,
    ): String? = runCatching {
        val connection = connection(url, headers, readTimeoutMs = readTimeoutMs)
        try {
            connection.responseCode
            connection.url?.toString()
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun reachable(url: String, headers: Map<String, String> = emptyMap()): Boolean = runCatching {
        val connection = connection(url, headers, method = "HEAD", readTimeoutMs = PROBE_TIMEOUT_MS)
        try {
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(false)

    fun exchange(
        url: String,
        method: String = "GET",
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
        readTimeoutMs: Int = READ_TIMEOUT_MS,
    ): HttpResponse {
        val shortUrl = url.substringBefore('?')
        val startedAt = SystemClock.elapsedRealtime()
        val connection = connection(url, headers, method, readTimeoutMs)

        try {
            if (body != null) {
                connection.doOutput = true
                if (connection.getRequestProperty("Content-Type") == null) {
                    connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
            }

            connection.connect()
            if (body != null) connection.outputStream.use { it.write(body.toByteArray()) }

            val code = connection.responseCode
            val text = readBody(connection, code)
            Logger.d("$method $shortUrl -> $code (${SystemClock.elapsedRealtime() - startedAt}ms)")
            if (code !in 200..299) throw IOException("HTTP $code: ${text.take(140)}")

            return HttpResponse(text, connection.url?.toString().orEmpty())
        } catch (throwable: Throwable) {
            Logger.e("$method $shortUrl failed after ${SystemClock.elapsedRealtime() - startedAt}ms", throwable)
            throw throwable
        } finally {
            connection.disconnect()
        }
    }

    private fun readBody(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return stream?.let { decoded(connection, it) }?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun decoded(connection: HttpURLConnection, stream: InputStream): InputStream =
        if (connection.contentEncoding?.contains("gzip", true) == true) GZIPInputStream(stream) else stream
}
