package com.remoteshot.server

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage

/**
 * ImageAnalysis.Analyzer implementation.
 * Converts each YUV_420_888 frame to a JPEG byte array and
 * passes it to [onJpegFrame].  Used by the MJPEG streamer.
 */
class MjpegStreamer(private val onJpegFrame: (ByteArray) -> Unit) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        try {
            val jpeg = imageProxyToJpeg(image)
            onJpegFrame(jpeg)
        } finally {
            image.close()
        }
    }

    private fun imageProxyToJpeg(image: ImageProxy): ByteArray {
        val yBuffer = image.planes[0].buffer  // Y
        val uBuffer = image.planes[1].buffer  // U/Cb
        val vBuffer = image.planes[2].buffer  // V/Cr

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        // NV21 packing: Y plane followed by interleaved V/U
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(
            nv21, ImageFormat.NV21,
            image.width, image.height, null
        )
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(
            Rect(0, 0, image.width, image.height),
            60,   // quality – lower = faster streaming
            out
        )
        return out.toByteArray()
    }
}
