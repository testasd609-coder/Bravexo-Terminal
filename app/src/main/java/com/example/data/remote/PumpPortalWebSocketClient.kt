package com.example.data.remote

import com.example.domain.model.WsConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit

sealed class PumpPortalEvent {
    data class NewToken(
        val mint: String,
        val name: String,
        val symbol: String,
        val uri: String,
        val creator: String,
        val marketCapSol: Double,
        val vSolInBondingCurve: Double,
        val vTokensInBondingCurve: Double,
        val initialBuyTokens: Double,
        val solAmount: Double,
        val signature: String,
        val pool: String = "pump",
        val timestampMillis: Long
    ) : PumpPortalEvent()

    data class TokenTrade(
        val signature: String,
        val mint: String,
        val traderPublicKey: String,
        val isBuy: Boolean,
        val tokenAmount: Double,
        val solAmount: Double,
        val marketCapSol: Double,
        val vSolInBondingCurve: Double,
        val vTokensInBondingCurve: Double,
        val pool: String,
        val timestampMillis: Long
    ) : PumpPortalEvent()

    data class Migration(
        val signature: String,
        val mint: String,
        val pool: String,
        val marketCapSol: Double,
        val timestampMillis: Long
    ) : PumpPortalEvent()
}

/**
 * Real-time PumpPortal WebSocket client connecting to wss://pumpportal.fun/api/data.
 * Subscribes to subscribeNewToken, subscribeMigration, and dynamic subscribeTokenTrade keys.
 */
class PumpPortalWebSocketClient(
    private val scope: CoroutineScope
) {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .pingInterval(20, TimeUnit.SECONDS)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _events = MutableSharedFlow<PumpPortalEvent>(extraBufferCapacity = 256)
    val events: SharedFlow<PumpPortalEvent> = _events.asSharedFlow()

    private val _connectionState = MutableStateFlow(WsConnectionState.DISCONNECTED)
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private val subscribedTokenKeys = CopyOnWriteArraySet<String>()
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0
    @Volatile
    private var isPaused = false
    @Volatile
    private var isStarted = false

    fun start() {
        if (isStarted) return
        isStarted = true
        connect()
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        if (paused) {
            _connectionState.value = WsConnectionState.PAUSED
        } else {
            if (webSocket != null) {
                _connectionState.value = WsConnectionState.CONNECTED
            } else {
                connect()
            }
        }
    }

    fun subscribeTokenTrades(mints: Collection<String>) {
        val newKeys = mints.filter { it.isNotBlank() && subscribedTokenKeys.add(it) }
        if (newKeys.isEmpty()) return
        // Keep subscribed keys bounded to 80 to stay fast and respectful of WS limits
        if (subscribedTokenKeys.size > 80) {
            val overflow = subscribedTokenKeys.take(subscribedTokenKeys.size - 80)
            unsubscribeTokenTrades(overflow)
        }
        sendPayload(
            JSONObject().apply {
                put("method", "subscribeTokenTrade")
                put("keys", JSONArray(newKeys))
            }
        )
    }

    fun unsubscribeTokenTrades(mints: Collection<String>) {
        val removed = mints.filter { subscribedTokenKeys.remove(it) }
        if (removed.isEmpty()) return
        sendPayload(
            JSONObject().apply {
                put("method", "unsubscribeTokenTrade")
                put("keys", JSONArray(removed))
            }
        )
    }

    private fun connect() {
        reconnectJob?.cancel()
        if (!isPaused) {
            _connectionState.value = if (reconnectAttempt == 0) {
                WsConnectionState.CONNECTING
            } else {
                WsConnectionState.RECONNECTING
            }
        }

        val request = Request.Builder()
            .url(PUMP_PORTAL_WS_URL)
            .build()

        webSocket?.cancel()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                _connectionState.value = if (isPaused) WsConnectionState.PAUSED else WsConnectionState.CONNECTED
                // Subscribe to live Pump.fun streams
                sendPayload(JSONObject().put("method", "subscribeNewToken"))
                sendPayload(JSONObject().put("method", "subscribeMigration"))
                if (subscribedTokenKeys.isNotEmpty()) {
                    sendPayload(
                        JSONObject().apply {
                            put("method", "subscribeTokenTrade")
                            put("keys", JSONArray(subscribedTokenKeys.toList()))
                        }
                    )
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (isPaused) return
                parseAndEmit(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                this@PumpPortalWebSocketClient.webSocket = null
                if (!isPaused) {
                    _connectionState.value = WsConnectionState.RECONNECTING
                }
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                this@PumpPortalWebSocketClient.webSocket = null
                if (!isPaused && isStarted) {
                    _connectionState.value = WsConnectionState.RECONNECTING
                    scheduleReconnect()
                }
            }
        })
    }

    private fun scheduleReconnect() {
        if (!isStarted) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch(Dispatchers.IO) {
            val backoffMs = (1500L * (1 shl reconnectAttempt.coerceAtMost(4))).coerceAtMost(20_000L)
            reconnectAttempt++
            delay(backoffMs)
            if (isStarted) {
                connect()
            }
        }
    }

    private fun sendPayload(json: JSONObject) {
        try {
            webSocket?.send(json.toString())
        } catch (_: Exception) {
            // Will resubscribe automatically on reconnect
        }
    }

    private fun parseAndEmit(raw: String) {
        try {
            val obj = JSONObject(raw)
            val txType = obj.optString("txType", "").lowercase()
            val mint = obj.optString("mint", "")
            if (mint.isBlank()) return

            val now = System.currentTimeMillis()
            val vSol = obj.optDouble("vSolInBondingCurve", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val vTokens = obj.optDouble("vTokensInBondingCurve", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val mcapSol = obj.optDouble("marketCapSol", 0.0).takeIf { !it.isNaN() } ?: 0.0

            when (txType) {
                "create" -> {
                    val name = obj.optString("name", "").ifBlank { mint.take(6) }
                    val symbol = obj.optString("symbol", "").ifBlank { name.take(6).uppercase() }
                    val uri = obj.optString("uri", "")
                    val creator = obj.optString("traderPublicKey", "")
                    val initialBuy = obj.optDouble("initialBuy", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val solAmount = obj.optDouble("solAmount", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val sig = obj.optString("signature", "$mint-$now")
                    val pool = obj.optString("pool", "pump")
                    _events.tryEmit(
                        PumpPortalEvent.NewToken(
                            mint = mint,
                            name = name,
                            symbol = symbol,
                            uri = uri,
                            creator = creator,
                            marketCapSol = if (mcapSol > 0.0) mcapSol else 28.0,
                            vSolInBondingCurve = if (vSol > 0.0) vSol else 30.0,
                            vTokensInBondingCurve = if (vTokens > 0.0) vTokens else 1_073_000_000.0,
                            initialBuyTokens = initialBuy,
                            solAmount = solAmount,
                            signature = sig,
                            pool = pool,
                            timestampMillis = now
                        )
                    )
                }

                "buy", "sell" -> {
                    val sig = obj.optString("signature", "$mint-$now")
                    val trader = obj.optString("traderPublicKey", "")
                    val tokenAmount = obj.optDouble("tokenAmount", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val solAmount = obj.optDouble("solAmount", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val pool = obj.optString("pool", "pump")
                    _events.tryEmit(
                        PumpPortalEvent.TokenTrade(
                            signature = sig,
                            mint = mint,
                            traderPublicKey = trader,
                            isBuy = txType == "buy",
                            tokenAmount = tokenAmount,
                            solAmount = solAmount,
                            marketCapSol = mcapSol,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            pool = pool,
                            timestampMillis = now
                        )
                    )
                }

                "migrate", "migration" -> {
                    val sig = obj.optString("signature", "$mint-mig-$now")
                    val pool = obj.optString("pool", "pumpswap")
                    _events.tryEmit(
                        PumpPortalEvent.Migration(
                            signature = sig,
                            mint = mint,
                            pool = pool,
                            marketCapSol = mcapSol,
                            timestampMillis = now
                        )
                    )
                }

                else -> {
                    // Some migration messages omit txType and include pool + mint
                    if (obj.has("pool") && !obj.has("solAmount")) {
                        _events.tryEmit(
                            PumpPortalEvent.Migration(
                                signature = obj.optString("signature", "$mint-mig-$now"),
                                mint = mint,
                                pool = obj.optString("pool", "pumpswap"),
                                marketCapSol = mcapSol,
                                timestampMillis = now
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore malformed or subscription confirmation frames
        }
    }

    fun close() {
        isStarted = false
        reconnectJob?.cancel()
        webSocket?.close(1000, "App closed")
        webSocket = null
        _connectionState.value = WsConnectionState.DISCONNECTED
    }

    companion object {
        private const val PUMP_PORTAL_WS_URL = "wss://pumpportal.fun/api/data"
    }
}
