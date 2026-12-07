package com.abdulraheem.ludoarena.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

data class GuestSession(
    val playerId: String,
    val displayName: String,
    val sessionToken: String,
    val expiresAt: String
)

data class CreatedRoom(
    val roomCode: String,
    val status: String,
    val hostId: String,
    val maxPlayers: Int,
    val webSocketPath: String
)

/**
 * Small REST client for the Cloudflare Worker API. The base URL must be HTTPS.
 * Tokens are kept in memory by the caller; do not write them to logs.
 */
class MultiplayerApi(
    baseUrl: String,
    private val httpClient: OkHttpClient = OkHttpClient()
) {
    private val baseUrl = baseUrl.trimEnd('/')

    init {
        require(this.baseUrl.startsWith("https://", ignoreCase = true)) {
            "Multiplayer API base URL must use HTTPS"
        }
    }

    suspend fun createGuestSession(displayName: String): GuestSession = withContext(Dispatchers.IO) {
        val response = post("/v1/auth/guest", JSONObject().put("displayName", displayName.take(20)))
        GuestSession(
            playerId = response.getString("playerId"),
            displayName = response.getString("displayName"),
            sessionToken = response.getString("sessionToken"),
            expiresAt = response.getString("expiresAt")
        )
    }

    suspend fun createRoom(session: GuestSession, maxPlayers: Int = 4): CreatedRoom =
        withContext(Dispatchers.IO) {
            require(maxPlayers in 2..4) { "Classic Ludo supports 2 to 4 players" }
            val response = post(
                "/v1/rooms",
                JSONObject().put("maxPlayers", maxPlayers),
                session.sessionToken
            )
            val room = response.getJSONObject("room")
            CreatedRoom(
                roomCode = room.getString("code"),
                status = room.getString("status"),
                hostId = room.getString("hostId"),
                maxPlayers = room.getInt("maxPlayers"),
                webSocketPath = response.getString("webSocketPath")
            )
        }

    private fun post(path: String, json: JSONObject, token: String? = null): JSONObject {
        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val builder = Request.Builder()
            .url(baseUrl + path)
            .post(body)
        if (token != null) builder.header("Authorization", "Bearer $token")

        httpClient.newCall(builder.build()).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(responseText).optString("error") }
                    .getOrDefault("Request failed")
                throw IOException(message.ifBlank { "Request failed (HTTP ${response.code})" })
            }
            return JSONObject(responseText)
        }
    }
}
