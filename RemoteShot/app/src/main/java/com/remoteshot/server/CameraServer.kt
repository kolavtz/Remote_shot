package com.remoteshot.server

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import fi.iki.elonen.NanoHTTPD
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.concurrent.CopyOnWriteArrayList

/**
 * NanoHTTPD-based HTTP server exposing the RemoteShot REST API.
 *
 * REST routes:
 *  GET  /preview       – MJPEG stream (multipart/x-mixed-replace)
 *  GET  /info          – JSON device info
 *  POST /shutter       – Trigger photo capture
 *  POST /record/start  – Start video recording
 *  POST /record/stop   – Stop video recording
 *  POST /zoom          – Set zoom (body: {"level": 1.5})
 *  POST /flash         – Set flash (body: {"mode": "on"|"off"|"auto"})
 *  POST /lens          – Switch lens (body: {"facing": "front"|"back"})
 */
class CameraServer(
    port: Int,
    private val controller: CameraController,
    private val deviceName: String,
    private val onShutter: () -> Unit,
    private val onRecordStart: () -> Unit,
    private val onRecordStop: () -> Unit,
    private val onZoom: (Float) -> Unit,
    private val onFlash: (String) -> Unit,
    private val onLens: (String) -> Unit
) : NanoHTTPD(port) {

    private val TAG = "CameraServer"
    private val gson = Gson()
    private val BOUNDARY = "rsframe"

    /** Holds output streams for all active MJPEG clients. */
    private val mjpegClients = CopyOnWriteArrayList<PipedOutputStream>()

    /**
     * Push a new JPEG frame to every connected MJPEG client.
     * Call this from the [MjpegStreamer] callback.
     */
    fun pushFrame(jpeg: ByteArray) {
        val deadClients = mutableListOf<PipedOutputStream>()
        for (out in mjpegClients) {
            try {
                val header = "--$BOUNDARY\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpeg.size}\r\n\r\n"
                out.write(header.toByteArray())
                out.write(jpeg)
                out.write("\r\n".toByteArray())
                out.flush()
            } catch (e: Exception) {
                deadClients.add(out)
            }
        }
        mjpegClients.removeAll(deadClients.toSet())
    }

    override fun serve(session: IHTTPSession): Response {
        val uri    = session.uri
        val method = session.method
        Log.d(TAG, "$method $uri")
        return when {
            method == Method.GET  && uri == "/preview"      -> handlePreview()
            method == Method.GET  && uri == "/info"         -> handleInfo()
            method == Method.POST && uri == "/shutter"      -> handleShutter()
            method == Method.POST && uri == "/record/start" -> handleRecordStart()
            method == Method.POST && uri == "/record/stop"  -> handleRecordStop()
            method == Method.POST && uri == "/zoom"         -> handleZoom(session)
            method == Method.POST && uri == "/flash"        -> handleFlash(session)
            method == Method.POST && uri == "/lens"         -> handleLens(session)
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
    }

    // -----------------------------------------------------------------------
    // Handlers
    // -----------------------------------------------------------------------

    private fun handlePreview(): Response {
        val pipedIn  = PipedInputStream(65536)
        val pipedOut = PipedOutputStream(pipedIn)
        mjpegClients.add(pipedOut)

        val response = newChunkedResponse(
            Response.Status.OK,
            "multipart/x-mixed-replace;boundary=$BOUNDARY",
            pipedIn
        )
        response.addHeader("Cache-Control", "no-cache")
        response.addHeader("Connection", "close")
        return response
    }

    private fun handleInfo(): Response {
        val json = JsonObject().apply {
            addProperty("deviceName", deviceName)
            addProperty("serverVersion", "1")
        }
        return newFixedLengthResponse(
            Response.Status.OK, "application/json", gson.toJson(json)
        )
    }

    private fun handleShutter(): Response {
        onShutter()
        return ok()
    }

    private fun handleRecordStart(): Response {
        onRecordStart()
        return ok()
    }

    private fun handleRecordStop(): Response {
        onRecordStop()
        return ok()
    }

    private fun handleZoom(session: IHTTPSession): Response {
        val body = readBody(session)
        return try {
            val level = gson.fromJson(body, JsonObject::class.java)["level"].asFloat
            onZoom(level)
            ok()
        } catch (e: Exception) { badRequest("Invalid JSON: expected {\"level\": <float>}") }
    }

    private fun handleFlash(session: IHTTPSession): Response {
        val body = readBody(session)
        return try {
            val mode = gson.fromJson(body, JsonObject::class.java)["mode"].asString
            onFlash(mode)
            ok()
        } catch (e: Exception) { badRequest("Invalid JSON: expected {\"mode\": \"on\"|\"off\"|\"auto\"}") }
    }

    private fun handleLens(session: IHTTPSession): Response {
        val body = readBody(session)
        return try {
            val facing = gson.fromJson(body, JsonObject::class.java)["facing"].asString
            onLens(facing)
            ok()
        } catch (e: Exception) { badRequest("Invalid JSON: expected {\"facing\": \"front\"|\"back\"}") }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private fun readBody(session: IHTTPSession): String {
        val contentLength = session.headers["content-length"]?.toIntOrNull() ?: 0
        val buf = ByteArray(contentLength)
        session.inputStream.read(buf, 0, contentLength)
        return String(buf)
    }

    private fun ok() =
        newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "OK")

    private fun badRequest(msg: String) =
        newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, msg)
}
