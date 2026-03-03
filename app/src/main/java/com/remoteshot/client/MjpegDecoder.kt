package com.remoteshot.client

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.util.concurrent.TimeUnit

private const val TAG = "MjpegDecoder"
private const val BOUNDARY_MARKER = "--mjpegframe"
private const val CONTENT_LENGTH_HEADER = "content-length:"

/**
 * Streams MJPEG frames from the server's `/preview` endpoint
 * and emits each decoded [Bitmap] as a Flow.
 *
 * Uses a simple line-by-line parser for the MJPEG multipart envelope
 * rather than a regex for performance.
 */
class MjpegDecoder {

    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)   // infinite – streaming connection
        .build()

    @Volatile private var active = false

    /**
     * Opens a streaming connection to [url] and emits Bitmaps.
     * The Flow completes when [stop] is called or an error occurs.
     */
    fun frames(url: String): Flow<Bitmap> = flow {
        active = true
        val request = Request.Builder().url(url).build()
        try {
            val response = streamClient.newCall(request).execute()
            val inputStream = response.body?.byteStream()
                ?: throw IllegalStateException("Empty response body")
            val bis = BufferedInputStream(inputStream, 32 * 1024)

            while (active) {
                // 1. Read headers until empty line
                val headers = mutableMapOf<String, String>()
                var line = readLine(bis)
                // skip boundary marker lines
                while (line.startsWith("--")) line = readLine(bis)
                while (line.isNotBlank()) {
                    val colonIdx = line.indexOf(':')
                    if (colonIdx > 0) {
                        headers[line.substring(0, colonIdx).trim().lowercase()] =
                            line.substring(colonIdx + 1).trim()
                    }
                    line = readLine(bis)
                }

                // 2. Read the JPEG payload
                val contentLength = headers["content-length"]?.toIntOrNull() ?: continue
                val jpeg = ByteArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = bis.read(jpeg, read, contentLength - read)
                    if (n == -1) break
                    read += n
                }

                // 3. Decode and emit
                val bmp = BitmapFactory.decodeByteArray(jpeg, 0, read)
                if (bmp != null) emit(bmp)
            }
        } catch (e: Exception) {
            if (active) Log.e(TAG, "MJPEG stream error", e)
        }
    }.flowOn(Dispatchers.IO)

    fun stop() {
        active = false
    }

    /** Read a line from the stream (terminated by LF or CRLF). */
    private fun readLine(bis: BufferedInputStream): String {
        val sb = StringBuilder()
        var b: Int
        while (true) {
            b = bis.read()
            if (b == -1 || b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
        }
        return sb.toString()
    }
}
