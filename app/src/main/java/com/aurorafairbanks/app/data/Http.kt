package com.aurorafairbanks.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** Tiny HTTP helper. HttpURLConnection on Android handles gzip transparently. */
object Http {
    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "AuroraChaser/1.0 (Android; personal aurora app)")
            setRequestProperty("Accept", "application/json")
        }

    suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = open(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun <T> stream(url: String, block: (InputStream) -> T): T = withContext(Dispatchers.IO) {
        val conn = open(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            BufferedInputStream(conn.inputStream).use { block(it) }
        } finally {
            conn.disconnect()
        }
    }
}
