package com.remoteshot.client

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import okhttp3.Response
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream

/**
 * Parses an MJPEG stream (multipart/x-mixed-replace) from an OkHttp [Response]
 * and delivers each frame as a [Bitmap] via [onFrame].
 *
 * Runs synchronously on the calling thread – call from a background coroutine.
 */
class MjpegDecoder {

    private val TAG = "MjpegDecoder"
    @Volatile var running = false

    /**
     * Starts consuming the MJPEG response stream.
     * Blocks until [stop] is called or the stream ends.
     *
     * @param response The MJPEG HTTP response (must be kept open during decode)
     * @param onFrame  Called on every decoded JPEG frame
     */
    fun start(response: Response, onFrame: (Bitmap) -> Unit) {
        running = true
        val stream = BufferedInputStream(response.body?.byteStream() ?: return)
        val buffer = ByteArrayOutputStream(65536)

        try {
            var prevByte = -1
            while (running) {
                val b = stream.read()
                if (b == -1) break  // stream closed

                // JPEG markers: SOI = 0xFF 0xD8, EOI = 0xFF 0xD9
                if (prevByte == 0xFF && b == 0xD8) {
                    buffer.reset()
                    buffer.write(0xFF)
                    buffer.write(0xD8)
                } else if (prevByte == 0xFF && b == 0xD9) {
                    buffer.write(0xFF)
                    buffer.write(0xD9)
                    val jpegBytes = buffer.toByteArray()
                    val bmp = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                    if (bmp != null) onFrame(bmp)
                    buffer.reset()
                } else {
                    if (buffer.size() > 0) buffer.write(b)
                }
                prevByte = b
            }
        } catch (e: Exception) {
            if (running) Log.e(TAG, "MJPEG decode error", e)
        } finally {
            response.close()
        }
    }

    fun stop() { running = false }
}
