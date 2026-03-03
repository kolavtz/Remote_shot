package com.remoteshot.server

import android.util.Log
import com.remoteshot.utils.NetworkUtils
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONObject
import java.io.ByteArrayInputStream

private const val TAG = "CameraServer"

/**
 * Embedded HTTP server exposing the RemoteShot REST API on [NetworkUtils.HTTP_PORT].
 * All camera operations are delegated to [cameraController].
 * MJPEG preview is streamed by [mjpegStreamer].
 */
class CameraServer(
    private val cameraController: CameraController,
    private val mjpegStreamer: MjpegStreamer
) : NanoHTTPD(NetworkUtils.HTTP_PORT) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun serve(session: IHTTPSession): Response {
        return try {
            when {
                session.method == Method.GET && session.uri == "/preview" -> handlePreview()
                session.method == Method.POST && session.uri == "/shutter" -> handleShutter()
                session.method == Method.POST && session.uri == "/record/start" -> handleRecordStart()
                session.method == Method.POST && session.uri == "/record/stop" -> handleRecordStop()
                session.method == Method.POST && session.uri == "/zoom" -> handleZoom(session)
                session.method == Method.POST && session.uri == "/flash" -> handleFlash(session)
                session.method == Method.POST && session.uri == "/lens" -> handleLens(session)
                session.method == Method.GET && session.uri == "/info" -> handleInfo()
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling ${session.uri}", e)
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Error: ${e.message}"
            )
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Endpoint handlers
    // ──────────────────────────────────────────────────────────────────────────

    private fun handlePreview(): Response {
        val stream = mjpegStreamer.openStream()
        val response = newChunkedResponse(
            Response.Status.OK,
            "multipart/x-mixed-replace; boundary=${MjpegStreamer.BOUNDARY}",
            stream
        )
        response.addHeader("Cache-Control", "no-cache")
        response.addHeader("Connection", "keep-alive")
        response.addHeader("Access-Control-Allow-Origin", "*")
        return response
    }

    private fun handleShutter(): Response {
        cameraController.takePhoto()
        return okResponse()
    }

    private fun handleRecordStart(): Response {
        cameraController.startRecording()
        return okResponse()
    }

    private fun handleRecordStop(): Response {
        cameraController.stopRecording()
        return okResponse()
    }

    private fun handleZoom(session: IHTTPSession): Response {
        val body = readBody(session)
        val level = JSONObject(body).optDouble("level", 1.0).toFloat()
        cameraController.setZoom(level)
        return okResponse()
    }

    private fun handleFlash(session: IHTTPSession): Response {
        val body = readBody(session)
        val mode = JSONObject(body).optString("mode", "off")
        cameraController.setFlash(mode)
        return okResponse()
    }

    private fun handleLens(session: IHTTPSession): Response {
        val body = readBody(session)
        val facing = JSONObject(body).optString("facing", "back")
        cameraController.switchLens(facing)
        return okResponse()
    }

    private fun handleInfo(): Response {
        val json = JSONObject().apply {
            put("appName", "RemoteShot")
            put("serverVersion", "1")
            put("port", NetworkUtils.HTTP_PORT)
        }
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        val response = newFixedLengthResponse(
            Response.Status.OK, "application/json", ByteArrayInputStream(bytes), bytes.size.toLong()
        )
        response.addHeader("Access-Control-Allow-Origin", "*")
        return response
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────────

    private fun okResponse(): Response =
        newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "OK")

    private fun readBody(session: IHTTPSession): String {
        val map = mutableMapOf<String, String>()
        session.parseBody(map)
        return map["postData"] ?: "{}"
    }

    fun shutdown() {
        stop()
        scope.cancel()
    }
}
