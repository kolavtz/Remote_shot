package com.remoteshot.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QrGenerator {

    /**
     * Generates a QR code Bitmap encoding the given [text].
     * @param size pixel size (width and height) of the output bitmap
     */
    fun generate(text: String, size: Int = 400): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bmp
    }

    /** Returns the server URL string that is encoded in the QR code. */
    fun buildServerUrl(ip: String, port: Int = 8080): String = "http://$ip:$port"
}
