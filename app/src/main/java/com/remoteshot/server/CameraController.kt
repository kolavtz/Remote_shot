package com.remoteshot.server

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.remoteshot.utils.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val TAG = "CameraController"

data class CameraState(
    val isRecording: Boolean = false,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val flashMode: Int = ImageCapture.FLASH_MODE_OFF,
    val zoomRatio: Float = 1f
)

/**
 * Wraps CameraX lifecycle management for the server mode.
 * Must be bound to a [LifecycleOwner] via [bindCamera].
 */
class CameraController(private val context: Context) {

    private val _state = MutableStateFlow(CameraState())
    val state: StateFlow<CameraState> = _state

    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var camera: androidx.camera.core.Camera? = null
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    val mjpegStreamer = MjpegStreamer()

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: androidx.camera.core.Preview.SurfaceProvider? = null
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()
            bindUseCases(provider, lifecycleOwner, surfaceProvider)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindUseCases(
        provider: ProcessCameraProvider,
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: androidx.camera.core.Preview.SurfaceProvider? = null
    ) {
        val selector = CameraSelector.Builder()
            .requireLensFacing(_state.value.lensFacing)
            .build()

        val preview = Preview.Builder().build().also { p ->
            surfaceProvider?.let { p.setSurfaceProvider(it) }
        }

        imageCapture = ImageCapture.Builder()
            .setFlashMode(_state.value.flashMode)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()
        videoCapture = VideoCapture.withOutput(recorder)

        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(cameraExecutor, mjpegStreamer.analyzer) }

        try {
            provider.unbindAll()
            camera = provider.bindToLifecycle(
                lifecycleOwner, selector,
                preview, imageCapture, videoCapture, imageAnalysis
            )
            Log.d(TAG, "Camera bound to lifecycle")
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
        }
    }

    fun takePhoto() {
        val capture = imageCapture ?: return
        val photoFile = createOutputFile("IMG", ".jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo saved: ${photoFile.absolutePath}")
                    // Notify MediaStore
                    android.media.MediaScannerConnection.scanFile(
                        context, arrayOf(photoFile.absolutePath), null, null
                    )
                }
                override fun onError(exc: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed", exc)
                }
            }
        )
    }

    fun startRecording() {
        val vc = videoCapture ?: return
        if (_state.value.isRecording) return
        val videoFile = createOutputFile("VID", ".mp4")
        val outputOptions = FileOutputOptions.Builder(videoFile).build()

        activeRecording = vc.output
            .prepareRecording(context, outputOptions)
            .apply {
                // Requires RECORD_AUDIO permission
                try { withAudioEnabled() } catch (_: SecurityException) {}
            }
            .start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        _state.value = _state.value.copy(isRecording = true)
                        Log.d(TAG, "Recording started")
                    }
                    is VideoRecordEvent.Finalize -> {
                        _state.value = _state.value.copy(isRecording = false)
                        if (!event.hasError()) {
                            Log.d(TAG, "Recording saved: ${videoFile.absolutePath}")
                            android.media.MediaScannerConnection.scanFile(
                                context, arrayOf(videoFile.absolutePath), null, null
                            )
                        } else {
                            Log.e(TAG, "Recording error: ${event.error}")
                        }
                    }
                }
            }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun setZoom(level: Float) {
        val cam = camera ?: return
        val clamped = level.coerceIn(
            cam.cameraInfo.zoomState.value?.minZoomRatio ?: 1f,
            cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 8f
        )
        cam.cameraControl.setZoomRatio(clamped)
        _state.value = _state.value.copy(zoomRatio = clamped)
    }

    fun setFlash(mode: String) {
        val flashMode = when (mode) {
            "on" -> ImageCapture.FLASH_MODE_ON
            "auto" -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        imageCapture?.flashMode = flashMode
        _state.value = _state.value.copy(flashMode = flashMode)
    }

    fun switchLens(facing: String) {
        val newFacing = if (facing == "front") CameraSelector.LENS_FACING_FRONT
        else CameraSelector.LENS_FACING_BACK
        if (_state.value.lensFacing == newFacing) return
        _state.value = _state.value.copy(lensFacing = newFacing)
        // Re-bind is initiated by the ServerService (observes state)
    }

    fun shutdown() {
        stopRecording()
        mjpegStreamer.stopStreaming()
        cameraExecutor.shutdown()
    }

    private fun createOutputFile(prefix: String, suffix: String): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DCIM)
            ?: context.filesDir
        dir.mkdirs()
        return File(dir, "${prefix}_$timestamp$suffix")
    }
}
