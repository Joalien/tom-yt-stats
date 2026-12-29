package io.github.joalien.tom.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Plain GETs. Any answer outside 2xx is an [IOException]. */
object Http {
    private const val AGENT = "TalesOfMemoryWidget/1.0 (Android)"

    fun text(url: String): String = bytes(url).toString(Charsets.UTF_8)

    fun bytes(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", AGENT)
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code pour $url")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}
