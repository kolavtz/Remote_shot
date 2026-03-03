package com.remoteshot.client

import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OkHttp-based REST client for the RemoteShot server.
 * All calls are synchronous; wrap in a coroutine or executor when calling from UI.
 */
class CameraHttpClient {

    private val TAG = "CameraHttpClient"

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    var baseUrl: String = ""  // e.g. "http://192.168.1.100:8080"

    // -----------------------------------------------------------------------
    // REST commands
    // -----------------------------------------------------------------------

    /** POST /shutter */
    fun shutter(): Boolean = post("/shutter", "")

    /** POST /record/start */
    fun recordStart(): Boolean = post("/record/start", "")

    /** POST /record/stop */
    fun recordStop(): Boolean = post("/record/stop", "")

    /** POST /zoom {"level": <float>} */
    fun setZoom(level: Float): Boolean = post("/zoom", """{"level":$level}""")

    /** POST /flash {"mode": "on"|"off"|"auto"} */
    fun setFlash(mode: String): Boolean = post("/flash", """{"mode":"$mode"}""")

    /** POST /lens {"facing": "front"|"back"} */
    fun setLens(facing: String): Boolean = post("/lens", """{"facing":"$facing"}""")

    /**
     * GET /info → returns device name or null on failure.
     */
    fun getInfo(): String? {
        return try {
            val req = Request.Builder().url("$baseUrl/info").build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: IOException) {
            Log.e(TAG, "GET /info failed", e)
            null
        }
    }

    /**
     * Returns an OkHttp [Response] for the MJPEG stream.
     * Caller is responsible for consuming and closing the response body.
     * The response is long-lived; use it in a dedicated background thread.
     */
    fun openPreviewStream(): Response? {
        return try {
            val previewClient = client.newBuilder()
                .readTimeout(0, TimeUnit.MILLISECONDS)  // infinite for streaming
                .build()
            val req = Request.Builder().url("$baseUrl/preview").build()
            previewClient.newCall(req).execute()
        } catch (e: IOException) {
            Log.e(TAG, "Preview stream open failed", e)
            null
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private fun post(path: String, jsonBody: String): Boolean {
        return try {
            val body = jsonBody.toRequestBody("application/json".toMediaType())
            val req  = Request.Builder().url("$baseUrl$path").post(body).build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (e: IOException) {
            Log.e(TAG, "POST $path failed", e)
            false
        }
    }
}
