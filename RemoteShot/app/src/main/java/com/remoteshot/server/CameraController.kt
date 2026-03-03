package com.remoteshot.server

import android.content.Context
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Wraps CameraX lifecycle for the Server (camera) phone.
 * Provides:
 *  - Live MJPEG frame callbacks (via ImageAnalysis)
 *  - Still image capture
 *  - Video recording start/stop
 *  - Zoom, flash, and lens-facing controls
 */
class CameraController(private val context: Context) {

    private val TAG = "CameraController"

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var currentRecording: Recording? = null

    val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    /** True = back camera, false = front camera */
    var useFrontCamera: Boolean = false
        private set

    var onFrameAvailable: ((ByteArray) -> Unit)? = null

    fun startCamera(lifecycleOwner: LifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                bindUseCases(lifecycleOwner)
            } catch (e: Exception) {
                Log.e(TAG, "CameraProvider init failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindUseCases(lifecycleOwner: LifecycleOwner) {
        val provider = cameraProvider ?: return
        provider.unbindAll()

        val selector = if (useFrontCamera)
            CameraSelector.DEFAULT_FRONT_CAMERA
        else
            CameraSelector.DEFAULT_BACK_CAMERA

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()
        videoCapture = VideoCapture.withOutput(recorder)

        imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(cameraExecutor, MjpegStreamer { jpeg ->
                    onFrameAvailable?.invoke(jpeg)
                })
            }

        camera = provider.bindToLifecycle(
            lifecycleOwner,
            selector,
            imageCapture,
            videoCapture,
            imageAnalysis
        )
    }

    /** Capture a still photo and save to [outputFile]. */
    fun takePhoto(outputFile: File, onSaved: (File) -> Unit, onError: (Exception) -> Unit) {
        val capture = imageCapture ?: run { onError(IllegalStateException("Camera not ready")); return }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(outputOptions, ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) = onSaved(outputFile)
                override fun onError(exc: ImageCaptureException) = onError(exc)
            })
    }

    /** Start video recording into the given [outputFile]. */
    @androidx.annotation.RequiresApi(26)
    fun startRecording(outputFile: File, onFinalized: (File) -> Unit, onError: (Exception) -> Unit) {
        val vc = videoCapture ?: run { onError(IllegalStateException("Camera not ready")); return }
        val fileOutputOptions = FileOutputOptions.Builder(outputFile).build()
        currentRecording = vc.output
            .prepareRecording(context, fileOutputOptions)
            .withAudioEnabled()
            .start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    if (event.hasError()) onError(RuntimeException("Recording error: ${event.error}"))
                    else onFinalized(outputFile)
                }
            }
    }

    /** Stop the current recording. */
    fun stopRecording() {
        currentRecording?.stop()
        currentRecording = null
    }

    /** Set zoom ratio (1.0 = no zoom). Clamped to camera's supported range. */
    fun setZoom(level: Float) {
        val cam = camera ?: return
        val range = cam.cameraInfo.zoomState.value
        if (range != null) {
            val clamped = level.coerceIn(range.minZoomRatio, range.maxZoomRatio)
            cam.cameraControl.setZoomRatio(clamped)
        }
    }

    /** Set flash mode: "on", "off", or "auto". */
    fun setFlash(mode: String) {
        imageCapture?.flashMode = when (mode.lowercase()) {
            "on"   -> ImageCapture.FLASH_MODE_ON
            "auto" -> ImageCapture.FLASH_MODE_AUTO
            else   -> ImageCapture.FLASH_MODE_OFF
        }
    }

    /** Switch between front and back camera. */
    fun flipCamera(lifecycleOwner: LifecycleOwner) {
        useFrontCamera = !useFrontCamera
        bindUseCases(lifecycleOwner)
    }

    fun setFacing(front: Boolean, lifecycleOwner: LifecycleOwner) {
        if (useFrontCamera != front) flipCamera(lifecycleOwner)
    }

    fun stopCamera() {
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
    }
}
