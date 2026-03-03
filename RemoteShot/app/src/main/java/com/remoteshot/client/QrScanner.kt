package com.remoteshot.client

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import com.google.zxing.integration.android.IntentIntegrator
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/**
 * Helper object that builds a ZXing [ScanOptions] intent for scanning
 * a RemoteShot server QR code.
 *
 * Usage in a Composable:
 *   val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
 *       result.contents?.let { url -> /* connect to url */ }
 *   }
 *   QrScanner.launch(launcher)
 */
object QrScanner {

    fun buildOptions(): ScanOptions =
        ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Scan the QR code on the Camera phone")
            setBeepEnabled(true)
            setOrientationLocked(true)
        }

    fun launch(launcher: ActivityResultLauncher<ScanOptions>) {
        launcher.launch(buildOptions())
    }
}
