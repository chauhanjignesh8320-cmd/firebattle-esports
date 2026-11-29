package com.example.data.firebase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AdminPushNotifier {
    private const val DEPOSIT_ENDPOINT = "https://firebattle-esports-k62s.vercel.app/api/notify-admin"
    private const val ROOM_ENDPOINT = "https://firebattle-esports-k62s.vercel.app/api/notify-room"
    private const val TIMEOUT_MS = 10_000

    suspend fun notifyNewDeposit(idToken: String, depositId: String) {
        if (idToken.isBlank() || depositId.isBlank()) return
        val payload = JSONObject().apply {
            put("depositId", depositId)
        }.toString()
        postJson(DEPOSIT_ENDPOINT, idToken, payload)
    }

    suspend fun notifyRoomReady(idToken: String, matchId: String) {
        if (idToken.isBlank() || matchId.isBlank()) return
        val payload = JSONObject().apply {
            put("matchId", matchId)
        }.toString()
        postJson(ROOM_ENDPOINT, idToken, payload)
    }

    private suspend fun postJson(endpoint: String, idToken: String, payload: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $idToken")
                }
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload)
                        writer.flush()
                    }
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
            }
        }
    }
}
