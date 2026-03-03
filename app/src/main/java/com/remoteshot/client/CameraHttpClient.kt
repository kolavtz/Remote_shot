package com.remoteshot.client

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "CameraHttpClient"

/**
 * Sends remote-control commands to the [com.remoteshot.server.CameraServer] over HTTP.
 */
class CameraHttpClient {

    private val json = "application/json".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private var baseUrl: String = ""

    fun connect(serverInfo: ServerInfo) {
        baseUrl = serverInfo.baseUrl
        Log.d(TAG, "HTTP client configured for $baseUrl")
    }

    fun disconnect() {
        baseUrl = ""
    }

    val isConnected get() = baseUrl.isNotEmpty()

    // ──────────────────────────────────────────────────────────────────────────
    // Commands
    // ──────────────────────────────────────────────────────────────────────────

    suspend fun shutter(): Result<Unit> = post("/shutter")
    suspend fun recordStart(): Result<Unit> = post("/record/start")
    suspend fun recordStop(): Result<Unit> = post("/record/stop")

    suspend fun setZoom(level: Float): Result<Unit> =
        post("/zoom", JSONObject().put("level", level).toString())

    suspend fun setFlash(mode: String): Result<Unit> =
        post("/flash", JSONObject().put("mode", mode).toString())

    suspend fun switchLens(facing: String): Result<Unit> =
        post("/lens", JSONObject().put("facing", facing).toString())

    suspend fun fetchInfo(): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url("$baseUrl/info").get().build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                Result.success(JSONObject(resp.body?.string() ?: "{}"))
            } else {
                Result.failure(IOException("HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "fetchInfo failed", e)
            Result.failure(e)
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────────

    private suspend fun post(path: String, bodyStr: String = ""): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val body = bodyStr.toRequestBody(json)
                val req = Request.Builder()
                    .url("$baseUrl$path")
                    .post(body)
                    .build()
                val resp = client.newCall(req).execute()
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IOException("HTTP ${resp.code}: ${resp.message}"))
            } catch (e: Exception) {
                Log.e(TAG, "POST $path failed", e)
                Result.failure(e)
            }
        }
}
