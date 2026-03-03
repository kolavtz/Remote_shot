package com.remoteshot.server

import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "MjpegStreamer"
private const val JPEG_QUALITY = 50   // lower = less bandwidth, less latency

/**
 * Bridges CameraX [ImageAnalysis] frames into an MJPEG HTTP stream.
 *
 * Usage:
 *  1. Attach [analyzer] to a CameraX [ImageAnalysis] use-case.
 *  2. Call [openStream] to get a piped [InputStream] for NanoHTTPD.
 *  3. When the HTTP connection closes, the piped stream is torn down automatically.
 */
class MjpegStreamer {

    companion object {
        const val BOUNDARY = "mjpegframe"
    }

    private val streaming = AtomicBoolean(false)

    // Active piped streams (one client at a time; expand to list for multi-client)
    @Volatile private var pipedOut: PipedOutputStream? = null
    @Volatile private var pipedIn: PipedInputStream? = null

    /** Attach this to CameraX ImageAnalysis */
    val analyzer = ImageAnalysis.Analyzer { proxy ->
        if (!streaming.get()) {
            proxy.close()
            return@Analyzer
        }
        try {
            val jpeg = proxy.toJpegBytes(JPEG_QUALITY)
            val out = pipedOut ?: run { proxy.close(); return@Analyzer }
            writeFrame(out, jpeg)
        } catch (e: IOException) {
            Log.w(TAG, "Client disconnected: ${e.message}")
            streaming.set(false)
        } catch (e: Exception) {
            Log.e(TAG, "Frame error", e)
        } finally {
            proxy.close()
        }
    }

    /**
     * Opens an MJPEG stream as an [InputStream].
     * Call this once per HTTP connection from NanoHTTPD.
     */
    fun openStream(): InputStream {
        // Close any previous stream
        closePipes()
        val pos = PipedOutputStream()
        val pis = PipedInputStream(pos, 1024 * 64) // 64 KB pipe buffer
        pipedOut = pos
        pipedIn = pis
        streaming.set(true)
        return pis
    }

    fun stopStreaming() {
        streaming.set(false)
        closePipes()
    }

    private fun closePipes() {
        try { pipedOut?.close() } catch (_: IOException) {}
        try { pipedIn?.close() } catch (_: IOException) {}
        pipedOut = null
        pipedIn = null
    }

    /** Write a single MJPEG frame to the output stream. */
    private fun writeFrame(out: PipedOutputStream, jpeg: ByteArray) {
        val header = "--$BOUNDARY\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpeg.size}\r\n\r\n"
            .toByteArray(Charsets.US_ASCII)
        out.write(header)
        out.write(jpeg)
        out.write("\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Extension: ImageProxy → JPEG bytes
// ──────────────────────────────────────────────────────────────────────────────

private fun ImageProxy.toJpegBytes(quality: Int): ByteArray {
    // CameraX ImageAnalysis delivers images in YUV_420_888 format
    if (format != ImageFormat.YUV_420_888) {
        // Fallback: read plane 0 directly (some devices deliver JPEG)
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return bytes
    }

    val yPlane = planes[0]
    val uPlane = planes[1]
    val vPlane = planes[2]

    val yBuffer = yPlane.buffer
    val uBuffer = uPlane.buffer
    val vBuffer = vPlane.buffer

    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    // NV21 = Y + VU interleaved
    val nv21 = ByteArray(ySize + uSize + vSize)
    yBuffer.get(nv21, 0, ySize)
    vBuffer.get(nv21, ySize, vSize)
    uBuffer.get(nv21, ySize + vSize, uSize)

    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, width, height), quality, out)
    return out.toByteArray()
}
