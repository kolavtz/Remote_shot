package com.remoteshot.client

import android.content.Context
import android.content.Intent
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanIntentResult
import com.journeyapps.barcodescanner.ScanOptions

/**
 * Helper object to build the ZXing scan intent for QR code reading.
 * The Activity result is handled by the caller using [ScanContract].
 *
 * Usage in a Compose screen:
 * ```kotlin
 * val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
 *     QrScanner.handleResult(result)?.let { onServerFound(it) }
 * }
 * Button(onClick = { launcher.launch(QrScanner.buildOptions()) }) { ... }
 * ```
 */
object QrScanner {

    fun buildOptions(): ScanOptions = ScanOptions().apply {
        setPrompt("Point at the RemoteShot QR code")
        setBeepEnabled(false)
        setOrientationLocked(true)
        setBarcodeImageEnabled(false)
        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
    }

    /**
     * Parses the QR scan result into a [ServerInfo].
     * Expects content like `http://192.168.1.5:8080`
     */
    fun handleResult(result: ScanIntentResult): ServerInfo? {
        val text = result.contents ?: return null
        return try {
            val url = java.net.URL(text)
            ServerInfo(ip = url.host, port = url.port.takeIf { it > 0 } ?: 8080, deviceName = "QR")
        } catch (_: Exception) {
            null
        }
    }
}
