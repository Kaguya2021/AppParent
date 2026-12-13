package com.parentguard.shared.network

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class WsClient(private val sessionManager: SessionManager) {
    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events

    fun connect(wsBaseUrl: String) {
        val token = sessionManager.token ?: return
        val request = Request.Builder()
            .url("$wsBaseUrl?token=$token")
            .build()

        webSocket?.close(1000, "Reconnect")
        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    _events.tryEmit(text)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _events.tryEmit("""{"type":"WS_DISCONNECTED","error":"${t.message}"}""")
                }
            }
        )
    }

    fun disconnect() {
        webSocket?.close(1000, "Closed")
        webSocket = null
    }
}
