package com.example.data.repository

import com.example.data.local.BravexoDatabase
import com.example.data.local.dao.DatabaseStatsSnapshot
import com.example.data.local.entity.AccessRequestEntity
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.data.remote.AccessRequestMailer
import com.example.data.remote.PumpMarketApiClient
import com.example.data.remote.PumpPortalEvent
import com.example.data.remote.PumpPortalWebSocketClient
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.AccountRole
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ClipTier
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.LaunchpadFilter
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.domain.model.WsConnectionState
import com.example.util.BravexoAuthSecurity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

sealed class TradeExecutionResult {
    data class Success(val fill: TradeFillEntity, val shouldShowClip: Boolean) : TradeExecutionResult()
    data class Error(val message: String) : TradeExecutionResult()
}

sealed class AuthActionResult {
    data class Success(val account: AuthAccountEntity, val message: String) : AuthActionResult()
    data class Error(val message: String) : AuthActionResult()
}

data class AccessRequestSubmitResult(
    val success: Boolean,
    val deliveredAutomatically: Boolean,
    val message: String
)

sealed class SwapExecutionResult {
    data class Success(val summary: String) : SwapExecutionResult()
    data class Error(val message: String) : SwapExecutionResult()
}

sealed class ProfileUpdateOutcome {
    data class Success(val profile: ProfileEntity, val handleChanged: Boolean) : ProfileUpdateOutcome()
    data object InvalidHandle : ProfileUpdateOutcome()
    data class HandleCooldownActive(val remainingMillis: Long) : ProfileUpdateOutcome()
}

private data class PendingTradeDelta(
    val mint: String,
    var marketCapSol: Double,
    var marketCapUsd: Double,
    var priceSol: Double,
    var vSol: Double,
    var vTokens: Double,
    var progress: Double,
    var addTradeSol: Double,
    var addTradeUsd: Double,
    var buyInc: Int,
    var sellInc: Int,
    var timestamp: Long,
    var isMigrated: Boolean
)

/**
 * Single source of truth connecting Room local SQLite DB, live PumpPortal WebSocket,
 * multi-launchpad Solana APIs (Jupiter v2, DexScreener, GeckoTerminal), background deep indexer,
 * batched WS write coalescer (for buttery-smooth 60-120fps scrolling), automatic on-chain
 * callout scanner, and Pump.fun paper trading execution engine.
 */
class BravexoRepository(
    private val database: BravexoDatabase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val apiClient by lazy { PumpMarketApiClient() }
    private val wsClient = PumpPortalWebSocketClient(scope)
    private val tradeMutex = Mutex()
    private val syncMutex = Mutex()

    private val tokenDao = database.tokenDao()
    private val walletDao = database.walletDao()
    private val positionDao = database.positionDao()
    private val tradeFillDao = database.tradeFillDao()
    private val calloutDao = database.calloutDao()
    private val filterPresetDao = database.filterPresetDao()
    private val actionLogDao = database.actionLogDao()
    private val profileDao = database.profileDao()
    private val authAccountDao = database.authAccountDao()
    private val accessRequestDao = database.accessRequestDao()

    private val _solPriceUsd = MutableStateFlow(180.0)
    val solPriceUsd: StateFlow<Double> = _solPriceUsd.asStateFlow()

    val wsConnectionState: StateFlow<WsConnectionState> = wsClient.connectionState

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isDeepSyncing = MutableStateFlow(false)
    val isDeepSyncing: StateFlow<Boolean> = _isDeepSyncing.asStateFlow()

    private val _lastSyncStatus = MutableStateFlow("Gotowy")
    val lastSyncStatus: StateFlow<String> = _lastSyncStatus.asStateFlow()

    // High-throughput batched WS write buffers (eliminates per-frame Room invalidations -> 60-120fps scrolling!)
    private val pendingNewTokens = ConcurrentHashMap<String, TokenEntity>()
    private val pendingTradeDeltas = ConcurrentHashMap<String, PendingTradeDelta>()

    // In-memory ring buffer of live market trades per mint (ONLY real on-chain trades, never user paper trades)
    private val liveMarketTradesByMint = ConcurrentHashMap<String, MutableList<LiveMarketTrade>>()
    private val _activeMintLiveTrades = MutableStateFlow<List<LiveMarketTrade>>(emptyList())
    val activeMintLiveTrades: StateFlow<List<LiveMarketTrade>> = _activeMintLiveTrades.asStateFlow()

    private val _activeMintCandles = MutableStateFlow<List<OhlcvCandle>>(emptyList())
    val activeMintCandles: StateFlow<List<OhlcvCandle>> = _activeMintCandles.asStateFlow()

    private val _isLoadingChart = MutableStateFlow(false)
    val isLoadingChart: StateFlow<Boolean> = _isLoadingChart.asStateFlow()

    @Volatile
    private var activeAnalyzerMint: String? = null
    @Volatile
    private var activeChartTimeframe: ChartTimeframe = ChartTimeframe.M1

    // Reactive Room streams
    val walletState: Flow<WalletStateEntity> = walletDao.observeWallet().map { it ?: WalletStateEntity() }
    val positions: Flow<List<PositionEntity>> = positionDao.observePositions()
    val allFills: Flow<List<TradeFillEntity>> = tradeFillDao.observeAllFills()
    val callouts: Flow<List<CalloutEntity>> = calloutDao.observeAllCallouts()
    val filterPresets: Flow<List<FilterPresetEntity>> = filterPresetDao.observeAllPresets()
    val actionLogs: Flow<List<ActionLogEntity>> = actionLogDao.observeLogs(300)
    val profile: Flow<ProfileEntity> = profileDao.observeProfile().map { it ?: ProfileEntity() }
    val activeAccount: Flow<AuthAccountEntity?> = authAccountDao.observeActiveAccount()
    val allAccounts: Flow<List<AuthAccountEntity>> = authAccountDao.observeAllAccounts()
    val hasConfiguredAdmin: Flow<Boolean> = authAccountDao.observeConfiguredAdminCount().map { it > 0 }
    val accessRequests: Flow<List<AccessRequestEntity>> = accessRequestDao.observeAllRequests()

    val newPairs: Flow<List<TokenEntity>> = tokenDao.observeNewPairs(220)
    val almostBonded: Flow<List<TokenEntity>> = tokenDao.observeAlmostBonded(220)
    val migratedTokens: Flow<List<TokenEntity>> = tokenDao.observeMigrated(260)
    val recentTokens: Flow<List<TokenEntity>> = tokenDao.observeRecentTokens(500)

    fun observeToken(mint: String): Flow<TokenEntity?> = tokenDao.observeByMint(mint)
    fun observeFillsForMint(mint: String): Flow<List<TradeFillEntity>> = tradeFillDao.observeFillsForMint(mint)
    fun observePositionForMint(mint: String): Flow<PositionEntity?> = positionDao.observePosition(mint)

    fun observeDatabaseStats(): Flow<DatabaseStatsSnapshot> {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        return tokenDao.observeStats(
            tenMonthsCutoff = now - 300L * dayMs,
            sixMonthsCutoff = now - 180L * dayMs,
            fresh24hCutoff = now - dayMs
        )
    }

    fun observeDatabasePage(
        query: String,
        statusFilter: String,
        launchpadFilter: String,
        maxCreatedAt: Long?,
        minCreatedAt: Long?,
        sortMode: String,
        limit: Int,
        offset: Int
    ): Flow<List<TokenEntity>> = tokenDao.queryDatabasePage(
        query = query,
        statusFilter = statusFilter,
        launchpadFilter = launchpadFilter,
        maxCreatedAt = maxCreatedAt,
        minCreatedAt = minCreatedAt,
        sortMode = sortMode,
        limit = limit,
        offset = offset
    )

    fun observeDatabaseCount(
        query: String,
        statusFilter: String,
        launchpadFilter: String,
        maxCreatedAt: Long?,
        minCreatedAt: Long?
    ): Flow<Int> = tokenDao.countDatabaseMatches(
        query = query,
        statusFilter = statusFilter,
        launchpadFilter = launchpadFilter,
        maxCreatedAt = maxCreatedAt,
        minCreatedAt = minCreatedAt
    )

    fun startServices() {
        scope.launch {
            // Let MainActivity finish initial SurfaceSyncGroup and RenderThread warm-up before SQLite/OkHttp
            delay(1000L)
            ensureDefaultsExist()
            tokenDao.deleteNamelessTokens()
            apiClient.fetchSolPriceUsd()?.let { _solPriceUsd.value = it }
            wsClient.start()
            launch { collectPumpPortalEvents() }
            launch { runBatchedDbFlushLoop() }
            launch {
                while (isActive) {
                    delay(20_000L)
                    if (!_isPaused.value) {
                        apiClient.fetchSolPriceUsd()?.let { _solPriceUsd.value = it }
                        refreshTrackedMintsLive()
                    }
                }
            }
            launch { syncDeepIndex(manual = false) }
            launch { runMetadataResolverLoop() }
        }
    }

    /**
     * Flushes coalesced WebSocket NewToken + TokenTrade writes in a single Room batch every 500ms,
     * keeping UI scrolling rock-solid at 60-120fps even during heavy Pump.fun bursts.
     */
    private suspend fun runBatchedDbFlushLoop() {
        while (true) {
            delay(500L)
            try {
                if (pendingNewTokens.isEmpty() && pendingTradeDeltas.isEmpty()) continue

                val newTokensToWrite = mutableListOf<TokenEntity>()
                val newKeys = pendingNewTokens.keys.toList()
                for (k in newKeys) {
                    pendingNewTokens.remove(k)?.let { newTokensToWrite.add(it) }
                }

                val deltasToApply = mutableMapOf<String, PendingTradeDelta>()
                val deltaKeys = pendingTradeDeltas.keys.toList()
                for (k in deltaKeys) {
                    pendingTradeDeltas.remove(k)?.let { deltasToApply[k] = it }
                }

                val mergedUpserts = linkedMapOf<String, TokenEntity>()
                newTokensToWrite.forEach { mergedUpserts[it.mint] = it }

                if (deltasToApply.isNotEmpty()) {
                    val existingList = tokenDao.getByMints(deltasToApply.keys.toList())
                    val existingMap = existingList.associateBy { it.mint }
                    for ((mint, delta) in deltasToApply) {
                        val base = mergedUpserts[mint] ?: existingMap[mint] ?: continue
                        val updated = base.copy(
                            marketCapSol = if (delta.marketCapSol > 0.0) delta.marketCapSol else base.marketCapSol,
                            marketCapUsd = if (delta.marketCapUsd > 0.0) delta.marketCapUsd else base.marketCapUsd,
                            priceSol = if (delta.priceSol > 0.0) delta.priceSol else base.priceSol,
                            vSolInBondingCurve = if (delta.vSol > 0.0) delta.vSol else base.vSolInBondingCurve,
                            vTokensInBondingCurve = if (delta.vTokens > 0.0) delta.vTokens else base.vTokensInBondingCurve,
                            bondingCurveProgress = if (delta.vSol > 0.0 || delta.isMigrated) delta.progress else base.bondingCurveProgress,
                            volumeSol = base.volumeSol + delta.addTradeSol,
                            volume24hUsd = base.volume24hUsd + delta.addTradeUsd,
                            buyCount = base.buyCount + delta.buyInc,
                            sellCount = base.sellCount + delta.sellInc,
                            lastTradeAtMillis = maxOf(base.lastTradeAtMillis, delta.timestamp),
                            isMigrated = base.isMigrated || delta.isMigrated
                        )
                        mergedUpserts[mint] = updated
                    }
                }

                if (mergedUpserts.isNotEmpty()) {
                    val list = mergedUpserts.values.toList()
                    tokenDao.upsertAll(list)
                    // Update callout live MCaps & check auto-scanner signals for updated tokens
                    for (tok in list) {
                        if (deltasToApply.containsKey(tok.mint)) {
                            calloutDao.updateLiveMcapForMint(
                                mint = tok.mint,
                                liveMcapUsd = tok.marketCapUsd,
                                imageUri = tok.imageUri,
                                timestamp = tok.lastTradeAtMillis
                            )
                            evaluateAutoCallout(tok)
                        }
                    }
                }
            } catch (_: Exception) {
                // Never break the background flush loop
            }
        }
    }

    private suspend fun ensureDefaultsExist() {
        if (walletDao.getWallet() == null) {
            walletDao.upsertWallet(WalletStateEntity())
        }
        if (profileDao.getProfile() == null) {
            profileDao.upsertProfile(ProfileEntity())
        }
        if (authAccountDao.getPrimaryAdmin() == null) {
            try {
                authAccountDao.insertAccount(
                    AuthAccountEntity(
                        username = "admin",
                        email = AccessRequestMailer.SUPPORT_EMAIL,
                        passwordHash = "",
                        passwordSalt = "",
                        role = AccountRole.ADMIN.key,
                        isActive = true,
                        isSessionActive = false
                    )
                )
            } catch (_: Exception) {
                // Admin row already created concurrently
            }
        }
    }

    fun togglePause() {
        val next = !_isPaused.value
        _isPaused.value = next
        wsClient.setPaused(next)
        scope.launch {
            logAction(
                type = "SETTINGS",
                title = if (next) "Wstrzymano feed live" else "Wznowiono feed live",
                details = "Status strumienia PumpPortal: ${if (next) "PAUSED" else "LIVE"}"
            )
        }
    }

    suspend fun syncDeepIndex(manual: Boolean = true) {
        if (!syncMutex.tryLock()) return
        try {
            _isDeepSyncing.value = true
            _lastSyncStatus.value = "Indeksowanie Multi-Launchpad + OG..."
            val solUsd = apiClient.fetchSolPriceUsd()?.also { _solPriceUsd.value = it } ?: _solPriceUsd.value

            val discovered = apiClient.fetchLiveAndArchivalDiscovery(solUsd)

            if (discovered.isNotEmpty()) {
                val existingMap = tokenDao.getByMints(discovered.map { it.mint }).associateBy { it.mint }
                val merged = discovered.map { fresh ->
                    val old = existingMap[fresh.mint]
                    if (old != null) mergeEntity(old, fresh) else fresh
                }
                tokenDao.upsertAll(merged)

                val hotMints = merged
                    .filter { it.launchpad == LaunchpadFilter.PUMP_FUN.key }
                    .sortedByDescending { it.lastTradeAtMillis }
                    .take(35)
                    .map { it.mint }
                if (hotMints.isNotEmpty()) {
                    wsClient.subscribeTokenTrades(hotMints)
                }

                for (token in merged.take(35)) {
                    calloutDao.updateLiveMcapForMint(
                        mint = token.mint,
                        liveMcapUsd = token.marketCapUsd,
                        imageUri = token.imageUri,
                        timestamp = System.currentTimeMillis()
                    )
                    evaluateAutoCallout(token)
                }

                _lastSyncStatus.value = "Zindeksowano ${merged.size} realnych tokenow"
                if (manual) {
                    logAction(
                        type = "SYNC",
                        title = "Sync Deep Index zakonczony",
                        details = "Pobrano ${merged.size} realnych tokenow (Pump.fun, LetsBonk, LaunchLab, Meteora DBC, Moonshot, DEX) do SQLite."
                    )
                }
            } else {
                _lastSyncStatus.value = "Nasluchiwanie WebSocket PumpPortal"
            }
        } catch (_: Exception) {
            _lastSyncStatus.value = "Polaczenie WebSocket aktywne"
        } finally {
            _isDeepSyncing.value = false
            syncMutex.unlock()
        }
    }

    private fun mergeEntity(old: TokenEntity, fresh: TokenEntity): TokenEntity {
        val mergedLp = when {
            fresh.launchpad.isNotBlank() && fresh.launchpad != LaunchpadFilter.DEX.key -> fresh.launchpad
            old.launchpad.isNotBlank() -> old.launchpad
            else -> LaunchpadFilter.PUMP_FUN.key
        }
        return fresh.copy(
            name = if (!apiClient.isPlaceholderName(fresh.name, fresh.mint)) fresh.name else old.name,
            symbol = if (!apiClient.isPlaceholderName(fresh.symbol, fresh.mint)) fresh.symbol else old.symbol,
            imageUri = fresh.imageUri.ifBlank { old.imageUri },
            poolAddress = fresh.poolAddress.ifBlank { old.poolAddress },
            creator = fresh.creator.ifBlank { old.creator },
            launchpad = mergedLp,
            description = fresh.description.ifBlank { old.description },
            twitter = fresh.twitter.ifBlank { old.twitter },
            website = fresh.website.ifBlank { old.website },
            telegram = fresh.telegram.ifBlank { old.telegram },
            marketCapUsd = if (fresh.marketCapUsd > 0.0) fresh.marketCapUsd else old.marketCapUsd,
            marketCapSol = if (fresh.marketCapSol > 0.0) fresh.marketCapSol else old.marketCapSol,
            priceSol = if (fresh.priceSol > 0.0) fresh.priceSol else old.priceSol,
            volumeSol = maxOf(fresh.volumeSol, old.volumeSol),
            volume24hUsd = maxOf(fresh.volume24hUsd, old.volume24hUsd),
            liquidityUsd = maxOf(fresh.liquidityUsd, old.liquidityUsd),
            holderCount = maxOf(fresh.holderCount, old.holderCount),
            topHoldersPercent = if (fresh.topHoldersPercent > 0.0) fresh.topHoldersPercent else old.topHoldersPercent,
            organicScore = maxOf(fresh.organicScore, old.organicScore),
            mintAuthDisabled = fresh.mintAuthDisabled && old.mintAuthDisabled,
            freezeAuthDisabled = fresh.freezeAuthDisabled && old.freezeAuthDisabled,
            isVerified = fresh.isVerified || old.isVerified,
            buyCount = maxOf(fresh.buyCount, old.buyCount),
            sellCount = maxOf(fresh.sellCount, old.sellCount),
            createdAtMillis = minOf(fresh.createdAtMillis, old.createdAtMillis),
            isMigrated = fresh.isMigrated || old.isMigrated,
            bondingCurveProgress = if (fresh.isMigrated || old.isMigrated) 100.0 else maxOf(fresh.bondingCurveProgress, old.bondingCurveProgress)
        )
    }

    private suspend fun collectPumpPortalEvents() {
        wsClient.events.collect { event ->
            val solUsd = _solPriceUsd.value
            when (event) {
                is PumpPortalEvent.NewToken -> {
                    val vSol = if (event.vSolInBondingCurve > 0.0) event.vSolInBondingCurve else 30.0
                    val vTokens = if (event.vTokensInBondingCurve > 0.0) event.vTokensInBondingCurve else 1_073_000_000.0
                    val priceSol = if (vTokens > 0.0) vSol / vTokens else 0.000000028
                    val mcapSol = if (event.marketCapSol > 0.0) event.marketCapSol else priceSol * 1_000_000_000.0
                    val mcapUsd = mcapSol * solUsd
                    val progress = BondingCurveMath.computeProgress(vSol, false)
                    val lp = LaunchpadFilter.normalizeRaw(event.pool, event.mint)

                    val entity = TokenEntity(
                        mint = event.mint,
                        name = event.name,
                        symbol = event.symbol,
                        metadataUri = event.uri,
                        creator = event.creator,
                        createdAtMillis = event.timestampMillis,
                        lastTradeAtMillis = event.timestampMillis,
                        marketCapSol = mcapSol,
                        marketCapUsd = mcapUsd,
                        priceSol = priceSol,
                        volumeSol = event.solAmount.coerceAtLeast(0.0),
                        volume24hUsd = event.solAmount.coerceAtLeast(0.0) * solUsd,
                        bondingCurveProgress = progress,
                        vSolInBondingCurve = vSol,
                        vTokensInBondingCurve = vTokens,
                        totalSupply = BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                        isMigrated = false,
                        buyCount = if (event.solAmount > 0.0) 1 else 0,
                        source = "pumpportal",
                        indexedAtMillis = event.timestampMillis,
                        launchpad = lp,
                        liquidityUsd = vSol * solUsd,
                        holderCount = if (event.solAmount > 0.0) 2 else 1
                    )
                    // Enqueue into batched writer (flushed every 500ms)
                    pendingNewTokens[event.mint] = entity
                    wsClient.subscribeTokenTrades(listOf(event.mint))

                    if (event.solAmount > 0.0) {
                        val trade = LiveMarketTrade(
                            signature = event.signature,
                            mint = event.mint,
                            traderPublicKey = event.creator,
                            isBuy = true,
                            tokenAmount = event.initialBuyTokens,
                            solAmount = event.solAmount,
                            marketCapSol = mcapSol,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            priceSol = priceSol,
                            timestampMillis = event.timestampMillis
                        )
                        recordLiveMarketTrade(trade)
                    }

                    if (event.uri.isNotBlank()) {
                        scope.launch {
                            apiClient.resolveMetadataUri(event.uri)?.let { meta ->
                                pendingNewTokens[event.mint]?.let { pending ->
                                    pendingNewTokens[event.mint] = pending.copy(
                                        imageUri = meta.imageUri,
                                        description = meta.description.ifBlank { pending.description },
                                        twitter = meta.twitter.ifBlank { pending.twitter },
                                        website = meta.website.ifBlank { pending.website },
                                        telegram = meta.telegram.ifBlank { pending.telegram }
                                    )
                                }
                                tokenDao.updateMetadata(
                                    mint = event.mint,
                                    imageUri = meta.imageUri,
                                    description = meta.description,
                                    twitter = meta.twitter,
                                    website = meta.website,
                                    telegram = meta.telegram
                                )
                            }
                        }
                    }
                }

                is PumpPortalEvent.TokenTrade -> {
                    val vSol = event.vSolInBondingCurve
                    val vTokens = event.vTokensInBondingCurve
                    val priceSol = when {
                        vSol > 0.0 && vTokens > 0.0 -> vSol / vTokens
                        event.tokenAmount > 0.0 && event.solAmount > 0.0 -> event.solAmount / event.tokenAmount
                        event.marketCapSol > 0.0 -> event.marketCapSol / BondingCurveMath.DEFAULT_TOTAL_SUPPLY
                        else -> 0.0
                    }
                    val mcapSol = if (event.marketCapSol > 0.0) event.marketCapSol else priceSol * BondingCurveMath.DEFAULT_TOTAL_SUPPLY
                    val mcapUsd = mcapSol * solUsd
                    val isMigrated = event.pool.isNotBlank() && event.pool.lowercase() != "pump"
                    val progress = if (isMigrated) 100.0 else BondingCurveMath.computeProgress(vSol, false)
                    val tradeSol = event.solAmount.coerceAtLeast(0.0)
                    val tradeUsd = tradeSol * solUsd

                    pendingTradeDeltas.compute(event.mint) { _, prev ->
                        if (prev == null) {
                            PendingTradeDelta(
                                mint = event.mint,
                                marketCapSol = mcapSol,
                                marketCapUsd = mcapUsd,
                                priceSol = priceSol,
                                vSol = vSol,
                                vTokens = vTokens,
                                progress = progress,
                                addTradeSol = tradeSol,
                                addTradeUsd = tradeUsd,
                                buyInc = if (event.isBuy) 1 else 0,
                                sellInc = if (!event.isBuy) 1 else 0,
                                timestamp = event.timestampMillis,
                                isMigrated = isMigrated
                            )
                        } else {
                            prev.copy(
                                marketCapSol = if (mcapSol > 0.0) mcapSol else prev.marketCapSol,
                                marketCapUsd = if (mcapUsd > 0.0) mcapUsd else prev.marketCapUsd,
                                priceSol = if (priceSol > 0.0) priceSol else prev.priceSol,
                                vSol = if (vSol > 0.0) vSol else prev.vSol,
                                vTokens = if (vTokens > 0.0) vTokens else prev.vTokens,
                                progress = if (vSol > 0.0 || isMigrated) progress else prev.progress,
                                addTradeSol = prev.addTradeSol + tradeSol,
                                addTradeUsd = prev.addTradeUsd + tradeUsd,
                                buyInc = prev.buyInc + if (event.isBuy) 1 else 0,
                                sellInc = prev.sellInc + if (!event.isBuy) 1 else 0,
                                timestamp = maxOf(prev.timestamp, event.timestampMillis),
                                isMigrated = prev.isMigrated || isMigrated
                            )
                        }
                    }

                    // Active Analyzer live trade tape & live candle update instantaneously in memory!
                    if (priceSol > 0.0) {
                        val liveTrade = LiveMarketTrade(
                            signature = event.signature,
                            mint = event.mint,
                            traderPublicKey = event.traderPublicKey,
                            isBuy = event.isBuy,
                            tokenAmount = event.tokenAmount,
                            solAmount = event.solAmount,
                            marketCapSol = mcapSol,
                            vSolInBondingCurve = vSol,
                            vTokensInBondingCurve = vTokens,
                            priceSol = priceSol,
                            timestampMillis = event.timestampMillis
                        )
                        recordLiveMarketTrade(liveTrade)
                    }
                }

                is PumpPortalEvent.Migration -> {
                    tokenDao.markMigrated(event.mint, event.pool, event.timestampMillis)
                    scope.launch {
                        var token = tokenDao.getByMint(event.mint)
                        val needsFetch = token == null ||
                            token.imageUri.isBlank() ||
                            apiClient.isPlaceholderName(token.name, event.mint) ||
                            apiClient.isPlaceholderName(token.symbol, event.mint)
                        if (needsFetch) {
                            var fetched = apiClient.fetchSingleToken(event.mint, _solPriceUsd.value)
                            if (fetched == null || fetched.imageUri.isBlank()) {
                                delay(4_500L)
                                fetched = apiClient.fetchSingleToken(event.mint, _solPriceUsd.value) ?: fetched
                            }
                            if (fetched != null && fetched.name.isNotBlank() && fetched.symbol.isNotBlank()) {
                                val merged = if (token != null) {
                                    mergeEntity(token, fetched).copy(
                                        poolAddress = event.pool.ifBlank { fetched.poolAddress.ifBlank { token.poolAddress } },
                                        isMigrated = true,
                                        bondingCurveProgress = 100.0,
                                        lastTradeAtMillis = event.timestampMillis
                                    )
                                } else {
                                    fetched.copy(
                                        isMigrated = true,
                                        bondingCurveProgress = 100.0,
                                        poolAddress = event.pool.ifBlank { fetched.poolAddress },
                                        lastTradeAtMillis = event.timestampMillis
                                    )
                                }
                                tokenDao.upsert(merged)
                                token = merged
                            }
                        }
                        if (token != null && token.name.isNotBlank() && token.symbol.isNotBlank()) {
                            evaluateAutoCallout(token.copy(isMigrated = true, bondingCurveProgress = 100.0), forcedCategory = "MIGRATED")
                        }
                    }
                }
            }
        }
    }

    private fun recordLiveMarketTrade(trade: LiveMarketTrade) {
        val list = liveMarketTradesByMint.computeIfAbsent(trade.mint) { mutableListOf() }
        synchronized(list) {
            if (list.any { it.signature == trade.signature }) return
            list.add(trade)
            if (list.size > 300) {
                list.removeAt(0)
            }
            if (trade.mint == activeAnalyzerMint) {
                _activeMintLiveTrades.value = list.sortedByDescending { it.timestampMillis }.take(120)
                appendLiveTradeToCandles(trade)
            }
        }
    }

    private fun appendLiveTradeToCandles(trade: LiveMarketTrade) {
        val bucketSec = activeChartTimeframe.seconds
        val tradeBucket = (trade.timestampMillis / 1000L / bucketSec) * bucketSec
        val current = _activeMintCandles.value.toMutableList()
        val last = current.lastOrNull()
        if (last != null && last.timestampSec == tradeBucket) {
            current[current.lastIndex] = last.copy(
                high = maxOf(last.high, trade.priceSol),
                low = minOf(last.low, trade.priceSol),
                close = trade.priceSol,
                volumeSol = last.volumeSol + trade.solAmount
            )
        } else if (last == null || tradeBucket > last.timestampSec) {
            val open = last?.close ?: trade.priceSol
            current.add(
                OhlcvCandle(
                    timestampSec = tradeBucket,
                    open = open,
                    high = maxOf(open, trade.priceSol),
                    low = minOf(open, trade.priceSol),
                    close = trade.priceSol,
                    volumeSol = trade.solAmount
                )
            )
            if (current.size > 260) current.removeAt(0)
        }
        _activeMintCandles.value = current
    }

    suspend fun selectAnalyzerToken(mint: String, timeframe: ChartTimeframe) {
        activeAnalyzerMint = mint
        activeChartTimeframe = timeframe
        wsClient.subscribeTokenTrades(listOf(mint))
        _isLoadingChart.value = true

        withContext(Dispatchers.IO) {
            try {
                var currentToken = tokenDao.getByMint(mint)
                if (currentToken == null || currentToken.imageUri.isBlank() || currentToken.poolAddress.isBlank() || currentToken.holderCount == 0 || apiClient.isPlaceholderName(currentToken.name, mint)) {
                    apiClient.fetchSingleToken(mint, _solPriceUsd.value)?.let { fetched ->
                        val existing = currentToken
                        val merged = if (existing != null) mergeEntity(existing, fetched) else fetched
                        tokenDao.upsert(merged)
                        currentToken = merged
                    }
                }

                val (historicalCandles, remoteTrades) = apiClient.fetchHistoricalCandles(
                    mint = mint,
                    knownPoolAddress = currentToken?.poolAddress.orEmpty(),
                    timeframe = timeframe,
                    solPriceUsd = _solPriceUsd.value
                )

                val list = liveMarketTradesByMint.computeIfAbsent(mint) { mutableListOf() }
                synchronized(list) {
                    val existingSigs = list.map { it.signature }.toHashSet()
                    remoteTrades.forEach { t ->
                        if (existingSigs.add(t.signature)) {
                            list.add(t)
                        }
                    }
                    list.sortBy { it.timestampMillis }
                    if (list.size > 300) {
                        val trimmed = list.takeLast(300)
                        list.clear()
                        list.addAll(trimmed)
                    }
                    if (activeAnalyzerMint == mint) {
                        _activeMintLiveTrades.value = list.sortedByDescending { it.timestampMillis }.take(120)
                    }
                }

                if (activeAnalyzerMint == mint) {
                    _activeMintCandles.value = historicalCandles
                    val tailTrades = synchronized(list) { list.toList() }
                    val lastCandleTs = historicalCandles.lastOrNull()?.timestampSec ?: 0L
                    tailTrades.filter { (it.timestampMillis / 1000L) >= lastCandleTs }.forEach {
                        appendLiveTradeToCandles(it)
                    }
                }
            } finally {
                if (activeAnalyzerMint == mint) {
                    _isLoadingChart.value = false
                }
            }
        }
    }

    fun computeRiskMomentum(token: TokenEntity?, trades: List<LiveMarketTrade>): RiskMomentumMetrics {
        if (token == null || trades.isEmpty()) return RiskMomentumMetrics()
        val now = System.currentTimeMillis()
        val cut1m = now - 60_000L
        val cut5m = now - 300_000L

        var bVol1m = 0.0
        var sVol1m = 0.0
        var bCnt1m = 0
        var sCnt1m = 0
        var bVol5m = 0.0
        var sVol5m = 0.0
        var bCnt5m = 0
        var sCnt5m = 0

        var devBuys = 0
        var devSells = 0
        var devSolNet = 0.0

        val sniperWindowEnd = token.createdAtMillis + 15_000L
        val snipers = mutableSetOf<String>()
        var sniperSol = 0.0

        for (t in trades) {
            if (t.timestampMillis >= cut1m) {
                if (t.isBuy) {
                    bVol1m += t.solAmount
                    bCnt1m++
                } else {
                    sVol1m += t.solAmount
                    sCnt1m++
                }
            }
            if (t.timestampMillis >= cut5m) {
                if (t.isBuy) {
                    bVol5m += t.solAmount
                    bCnt5m++
                } else {
                    sVol5m += t.solAmount
                    sCnt5m++
                }
            }
            if (token.creator.isNotBlank() && t.traderPublicKey == token.creator) {
                if (t.isBuy) {
                    devBuys++
                    devSolNet += t.solAmount
                } else {
                    devSells++
                    devSolNet -= t.solAmount
                }
            }
            if (t.isBuy && t.timestampMillis <= sniperWindowEnd && t.traderPublicKey != token.creator) {
                if (t.traderPublicKey.isNotBlank()) snipers.add(t.traderPublicKey)
                sniperSol += t.solAmount
            }
        }

        val devSummary = when {
            token.creator.isBlank() -> "Portfel Deva nieznany (para DEX)"
            devSells > 0 -> "Dev sprzedal ($devSells sell / $devBuys buy, netto ${String.format("%.2f", devSolNet)} SOL)"
            devBuys > 0 -> "Dev trzyma / dokupil ($devBuys buy, +${String.format("%.2f", devSolNet)} SOL)"
            else -> "Brak sprzedazy Deva w ostatnich transakcjach"
        }

        return RiskMomentumMetrics(
            buyVolume1mSol = bVol1m,
            sellVolume1mSol = sVol1m,
            buyCount1m = bCnt1m,
            sellCount1m = sCnt1m,
            buyVolume5mSol = bVol5m,
            sellVolume5mSol = sVol5m,
            buyCount5m = bCnt5m,
            sellCount5m = sCnt5m,
            devWalletActivity = devSummary,
            devSoldDetected = devSells > 0,
            sniperCount15s = snipers.size,
            sniperSol15s = sniperSol
        )
    }

    private suspend fun evaluateAutoCallout(token: TokenEntity, forcedCategory: String? = null) {
        if (token.marketCapUsd <= 0.0) return
        val ageMs = System.currentTimeMillis() - token.createdAtMillis
        val category = forcedCategory ?: when {
            token.isMigrated && token.volumeSol >= 50.0 -> "MIGRATED"
            !token.isMigrated && token.bondingCurveProgress >= 72.0 -> "GRADUATION"
            ageMs <= 30 * 60_000L && token.volumeSol >= 12.0 && token.marketCapUsd >= 14_000.0 -> "FRESH_RUNNER"
            token.volumeSol >= 30.0 && token.buyCount > token.sellCount + 5 -> "BREAKOUT"
            else -> return
        }
        val existing = calloutDao.findAutoCallout(token.mint)
        if (existing == null) {
            val lpName = LaunchpadFilter.fromKey(token.launchpad).label
            val note = when (category) {
                "MIGRATED" -> "Auto-skaner ($lpName): token zmigrowal na DEX z realnym wolumenem."
                "GRADUATION" -> "Auto-skaner ($lpName): krzywa bonding curve przekroczyla ${String.format("%.1f", token.bondingCurveProgress)}%."
                "FRESH_RUNNER" -> "Auto-skaner ($lpName): swiezy launch z mocnym naplywem on-chain (${String.format("%.1f", token.volumeSol)} SOL)."
                else -> "Auto-skaner ($lpName): wybicie wolumenowe i przewaga kupujacych on-chain."
            }
            calloutDao.insertCallout(
                CalloutEntity(
                    mint = token.mint,
                    symbol = token.symbol,
                    name = token.name,
                    imageUri = token.imageUri,
                    category = category,
                    isManual = false,
                    note = note,
                    callMcapUsd = token.marketCapUsd,
                    liveMcapUsd = token.marketCapUsd,
                    peakMcapUsd = token.marketCapUsd,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun runMetadataResolverLoop() {
        while (true) {
            delay(6_000L)
            try {
                val missingIpfs = tokenDao.getTokensMissingImage(8)
                for (tok in missingIpfs) {
                    val meta = apiClient.resolveMetadataUri(tok.metadataUri)
                    if (meta != null && meta.imageUri.isNotBlank()) {
                        tokenDao.updateMetadata(
                            mint = tok.mint,
                            imageUri = meta.imageUri,
                            description = meta.description,
                            twitter = meta.twitter,
                            website = meta.website,
                            telegram = meta.telegram
                        )
                    }
                }

                val incomplete = tokenDao.getTokensNeedingEnrichment(20)
                if (incomplete.isNotEmpty()) {
                    val mints = incomplete.map { it.mint }
                    val enriched = apiClient.fetchJupiterTokensByMints(mints, _solPriceUsd.value)
                    if (enriched.isNotEmpty()) {
                        val existingMap = tokenDao.getByMints(enriched.map { it.mint }).associateBy { it.mint }
                        val batch = mutableListOf<TokenEntity>()
                        for (fresh in enriched) {
                            val old = existingMap[fresh.mint] ?: continue
                            batch.add(mergeEntity(old, fresh))
                        }
                        if (batch.isNotEmpty()) {
                            tokenDao.upsertAll(batch)
                            val now = System.currentTimeMillis()
                            for (updated in batch) {
                                if (updated.imageUri.isNotBlank()) {
                                    calloutDao.updateLiveMcapForMint(
                                        mint = updated.mint,
                                        liveMcapUsd = updated.marketCapUsd,
                                        imageUri = updated.imageUri,
                                        timestamp = now
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Continue gracefully
            }
        }
    }

    private suspend fun refreshTrackedMintsLive() {
        try {
            val tracked = buildSet {
                activeAnalyzerMint?.let { add(it) }
                addAll(positionDao.getOpenPositionMints())
            }
            if (tracked.isEmpty()) return
            val freshList = apiClient.fetchJupiterTokensByMints(tracked.toList(), _solPriceUsd.value)
            if (freshList.isEmpty()) return
            val now = System.currentTimeMillis()
            val existingMap = tokenDao.getByMints(freshList.map { it.mint }).associateBy { it.mint }
            val batch = freshList.mapNotNull { fresh ->
                val old = existingMap[fresh.mint] ?: return@mapNotNull null
                mergeEntity(old, fresh).copy(lastTradeAtMillis = now)
            }
            if (batch.isNotEmpty()) {
                tokenDao.upsertAll(batch)
                for (updated in batch) {
                    calloutDao.updateLiveMcapForMint(
                        mint = updated.mint,
                        liveMcapUsd = updated.marketCapUsd,
                        imageUri = updated.imageUri,
                        timestamp = now
                    )
                }
            }
        } catch (_: Exception) {
            // Keep existing values if network hiccups
        }
    }

    /**
     * Paper Buy execution: allows ANY SOL amount up to full wallet balance (including > 0.5 SOL, MAX).
     * Never blocks due to slippage or price impact; never injects fake trades into market candles.
     */
    suspend fun executePaperBuy(token: TokenEntity, requestedSolAmount: Double): TradeExecutionResult =
        tradeMutex.withLock {
            withContext(Dispatchers.IO) {
                ensureDefaultsExist()
                val wallet = walletDao.getWallet() ?: WalletStateEntity()
                val solUsd = _solPriceUsd.value
                if (requestedSolAmount <= 0.0) {
                    return@withContext TradeExecutionResult.Error("Wpisz kwote wieksza od 0 SOL.")
                }
                if (wallet.solBalance <= 0.0) {
                    return@withContext TradeExecutionResult.Error("Brak wolnego salda SOL. Uzyj Top Up +10 SOL.")
                }

                val priorityFee = wallet.priorityFeeSol.coerceAtLeast(0.0)
                val maxSpendable = wallet.solBalance
                if (requestedSolAmount > maxSpendable + 1e-9) {
                    return@withContext TradeExecutionResult.Error(
                        "Kwota przekracza dostepne saldo (${String.format("%.4f", wallet.solBalance)} SOL)."
                    )
                }

                val effectivePriority = if (requestedSolAmount + priorityFee > wallet.solBalance) {
                    (wallet.solBalance - requestedSolAmount).coerceAtLeast(0.0)
                } else {
                    priorityFee
                }
                val totalSolDebit = (requestedSolAmount + effectivePriority).coerceAtMost(wallet.solBalance)
                val quote = BondingCurveMath.quoteBuy(
                    token = token,
                    solAmount = requestedSolAmount,
                    priorityFeeSol = effectivePriority,
                    solPriceUsd = solUsd
                )
                if (quote.tokenOutputOrInput <= 0.0) {
                    return@withContext TradeExecutionResult.Error("Nie udalo sie wyliczyc ilosci tokenow.")
                }

                val now = System.currentTimeMillis()
                val newBalance = (wallet.solBalance - totalSolDebit).coerceAtLeast(0.0)
                walletDao.upsertWallet(
                    wallet.copy(solBalance = newBalance, updatedAtMillis = now)
                )

                val existingPos = positionDao.getPosition(token.mint)
                val updatedPos = if (existingPos != null && existingPos.tokenAmount > 0.0) {
                    val newTokens = existingPos.tokenAmount + quote.tokenOutputOrInput
                    val newCost = existingPos.totalCostSol + totalSolDebit
                    val avgPriceSol = newCost / newTokens
                    val avgMcapUsd = ((existingPos.avgEntryMcapUsd * existingPos.totalCostSol) +
                        (token.marketCapUsd * totalSolDebit)) / newCost
                    existingPos.copy(
                        symbol = token.symbol,
                        name = token.name,
                        imageUri = token.imageUri.ifBlank { existingPos.imageUri },
                        tokenAmount = newTokens,
                        avgEntryPriceSol = avgPriceSol,
                        avgEntryMcapUsd = avgMcapUsd,
                        totalCostSol = newCost,
                        updatedAtMillis = now
                    )
                } else {
                    PositionEntity(
                        mint = token.mint,
                        symbol = token.symbol,
                        name = token.name,
                        imageUri = token.imageUri,
                        tokenAmount = quote.tokenOutputOrInput,
                        avgEntryPriceSol = totalSolDebit / quote.tokenOutputOrInput,
                        avgEntryMcapUsd = token.marketCapUsd,
                        totalCostSol = totalSolDebit,
                        realizedPnlSol = 0.0,
                        openedAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                positionDao.upsertPosition(updatedPos)

                val fill = TradeFillEntity(
                    mint = token.mint,
                    symbol = token.symbol,
                    name = token.name,
                    imageUri = token.imageUri,
                    side = "BUY",
                    solAmount = totalSolDebit,
                    tokenAmount = quote.tokenOutputOrInput,
                    feeSol = quote.totalFeeSol,
                    priceSol = quote.executionPriceSol,
                    priceUsd = quote.executionPriceSol * solUsd,
                    marketCapUsd = token.marketCapUsd,
                    entryMcapUsd = token.marketCapUsd,
                    priceImpactPercent = quote.priceImpactPercent,
                    isClosingTrade = false,
                    clipTier = "",
                    timestampMillis = now
                )
                val fillId = tradeFillDao.insertFill(fill)
                val savedFill = fill.copy(id = fillId)

                wsClient.subscribeTokenTrades(listOf(token.mint))
                addProfileXp(15L)
                logAction(
                    type = "BUY",
                    title = "Kupiono ${token.symbol}",
                    details = "${String.format("%.4f", totalSolDebit)} SOL za ${formatCompactTokens(quote.tokenOutputOrInput)} ${token.symbol} (MC: ${formatCompactUsd(token.marketCapUsd)}, impact ${String.format("%.1f", quote.priceImpactPercent)}%)",
                    mint = token.mint
                )

                TradeExecutionResult.Success(savedFill, shouldShowClip = false)
            }
        }

    /**
     * Paper Sell execution: ZERO slippage blocks and ZERO sell blocks!
     * Sells any owned amount including 100% and tiny dust immediately.
     */
    suspend fun executePaperSell(
        mint: String,
        requestedTokenAmount: Double,
        sellAllFlag: Boolean = false
    ): TradeExecutionResult = tradeMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureDefaultsExist()
            val pos = positionDao.getPosition(mint)
                ?: return@withContext TradeExecutionResult.Error("Nie posiadasz otwartej pozycji dla tego tokena.")
            if (pos.tokenAmount <= 0.0) {
                positionDao.deletePosition(mint)
                return@withContext TradeExecutionResult.Error("Pozycja jest juz zamknieta.")
            }

            val token = tokenDao.getByMint(mint) ?: TokenEntity(
                mint = mint,
                name = pos.name,
                symbol = pos.symbol,
                imageUri = pos.imageUri,
                priceSol = pos.avgEntryPriceSol,
                marketCapSol = pos.avgEntryPriceSol * BondingCurveMath.DEFAULT_TOTAL_SUPPLY,
                marketCapUsd = pos.avgEntryMcapUsd
            )
            val wallet = walletDao.getWallet() ?: WalletStateEntity()
            val solUsd = _solPriceUsd.value

            val tokensToSell = if (sellAllFlag || requestedTokenAmount >= pos.tokenAmount * 0.9999) {
                pos.tokenAmount
            } else {
                requestedTokenAmount.coerceIn(0.0, pos.tokenAmount)
            }

            if (tokensToSell <= 0.0) {
                return@withContext TradeExecutionResult.Error("Wpisz ilosc tokenow do sprzedazy.")
            }

            val quote = BondingCurveMath.quoteSell(
                token = token,
                tokenAmount = tokensToSell,
                priorityFeeSol = wallet.priorityFeeSol,
                solPriceUsd = solUsd
            )

            val fractionSold = (tokensToSell / pos.tokenAmount).coerceIn(0.0, 1.0)
            val costBasisSold = pos.totalCostSol * fractionSold
            val netSolReceived = quote.solInputOrOutput
            val realizedPnlSol = netSolReceived - costBasisSold
            val realizedPnlUsd = realizedPnlSol * solUsd
            val roiPercent = if (costBasisSold > 0.0) (realizedPnlSol / costBasisSold) * 100.0 else 0.0
            val clipTier = ClipTier.fromRoi(roiPercent)

            val now = System.currentTimeMillis()
            val remainingTokens = (pos.tokenAmount - tokensToSell).coerceAtLeast(0.0)
            val isFullClose = sellAllFlag || remainingTokens <= pos.tokenAmount * 1e-6 || remainingTokens < 1e-6

            if (isFullClose) {
                positionDao.deletePosition(mint)
            } else {
                positionDao.upsertPosition(
                    pos.copy(
                        tokenAmount = remainingTokens,
                        totalCostSol = (pos.totalCostSol - costBasisSold).coerceAtLeast(0.0),
                        realizedPnlSol = pos.realizedPnlSol + realizedPnlSol,
                        updatedAtMillis = now
                    )
                )
            }

            walletDao.upsertWallet(
                wallet.copy(
                    solBalance = wallet.solBalance + netSolReceived,
                    realizedPnlSol = wallet.realizedPnlSol + realizedPnlSol,
                    updatedAtMillis = now
                )
            )

            val fill = TradeFillEntity(
                mint = mint,
                symbol = token.symbol,
                name = token.name,
                imageUri = token.imageUri.ifBlank { pos.imageUri },
                side = "SELL",
                solAmount = netSolReceived,
                tokenAmount = tokensToSell,
                feeSol = quote.totalFeeSol,
                priceSol = quote.executionPriceSol,
                priceUsd = quote.executionPriceSol * solUsd,
                marketCapUsd = token.marketCapUsd,
                entryMcapUsd = pos.avgEntryMcapUsd,
                realizedPnlSol = realizedPnlSol,
                realizedPnlUsd = realizedPnlUsd,
                roiPercent = roiPercent,
                priceImpactPercent = quote.priceImpactPercent,
                isClosingTrade = true,
                clipTier = clipTier.key,
                timestampMillis = now
            )
            val fillId = tradeFillDao.insertFill(fill)
            val savedFill = fill.copy(id = fillId)

            val xpEarned = when (clipTier) {
                ClipTier.MOONSHOT -> 120L
                ClipTier.PROFIT -> 55L
                ClipTier.BREAK_EVEN -> 20L
                ClipTier.REKT -> 15L
            }
            addProfileXp(xpEarned)

            logAction(
                type = "SELL",
                title = "Sprzedano ${token.symbol} (${if (isFullClose) "100%" else "${(fractionSold * 100).toInt()}%"})",
                details = "Otrzymano ${String.format("%.4f", netSolReceived)} SOL | PnL: ${if (realizedPnlSol >= 0) "+" else ""}${String.format("%.4f", realizedPnlSol)} SOL (${String.format("%.1f", roiPercent)}%)",
                mint = mint
            )

            TradeExecutionResult.Success(
                fill = savedFill,
                shouldShowClip = wallet.autoPlayClips
            )
        }
    }

    suspend fun topUpWallet(amountSol: Double = 10.0) = tradeMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureDefaultsExist()
            val wallet = walletDao.getWallet() ?: WalletStateEntity()
            val now = System.currentTimeMillis()
            walletDao.upsertWallet(
                wallet.copy(
                    solBalance = wallet.solBalance + amountSol,
                    totalTopUpsSol = wallet.totalTopUpsSol + amountSol,
                    updatedAtMillis = now
                )
            )
            logAction(
                type = "TOP_UP",
                title = "Doladowano portfel +${String.format("%.1f", amountSol)} SOL",
                details = "Nowe saldo: ${String.format("%.4f", wallet.solBalance + amountSol)} SOL"
            )
        }
    }

    suspend fun resetWallet(startingSol: Double = 10.0) = tradeMutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = walletDao.getWallet() ?: WalletStateEntity()
            val now = System.currentTimeMillis()
            positionDao.clearAllPositions()
            walletDao.upsertWallet(
                existing.copy(
                    solBalance = startingSol,
                    usdcBalance = 0.0,
                    initialSolBalance = startingSol,
                    totalTopUpsSol = 0.0,
                    realizedPnlSol = 0.0,
                    updatedAtMillis = now
                )
            )
            logAction(
                type = "RESET",
                title = "Zresetowano portfel wirtualny",
                details = "Saldo przywrocone do ${String.format("%.1f", startingSol)} SOL (0 USDC), otwarte pozycje wyczyszczone."
            )
        }
    }

    suspend fun updateDisplayCurrency(currency: DisplayCurrency) = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val wallet = walletDao.getWallet() ?: WalletStateEntity()
        walletDao.upsertWallet(
            wallet.copy(
                displayCurrency = currency.key,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        logAction(
            type = "SETTINGS",
            title = "Zmieniono walute widoku",
            details = "Aktywny widok waluty: ${currency.label}"
        )
    }

    /**
     * Real-time multi-asset paper converter supporting SOL <-> USDC and held tokens <-> SOL / USDC
     * using live SOL/USD market pricing and bonding curve quotes.
     */
    suspend fun executeAssetSwap(
        fromAssetId: String,
        toAssetId: String,
        inputAmount: Double
    ): SwapExecutionResult {
        if (fromAssetId == toAssetId) {
            return SwapExecutionResult.Error("Wybierz dwie rozne waluty / tokeny")
        }
        if (inputAmount <= 0.0 || inputAmount.isNaN() || inputAmount.isInfinite()) {
            return SwapExecutionResult.Error("Wpisz poprawna kwote konwersji")
        }

        // Direct SOL <-> TOKEN delegates cleanly to existing paper trade engine
        if (fromAssetId == "SOL" && toAssetId != "USDC") {
            val tok = withContext(Dispatchers.IO) { tokenDao.getByMint(toAssetId) }
                ?: return SwapExecutionResult.Error("Nie znaleziono docelowego tokena")
            return when (val res = executePaperBuy(tok, inputAmount)) {
                is TradeExecutionResult.Success -> SwapExecutionResult.Success(
                    "Skonwertowano ${String.format("%.4f", inputAmount)} SOL -> ${formatCompactTokens(res.fill.tokenAmount)} ${tok.symbol}"
                )
                is TradeExecutionResult.Error -> SwapExecutionResult.Error(res.message)
            }
        }
        if (fromAssetId != "SOL" && fromAssetId != "USDC" && toAssetId == "SOL") {
            val pos = withContext(Dispatchers.IO) { positionDao.getPosition(fromAssetId) }
                ?: return SwapExecutionResult.Error("Nie posiadasz tego tokena")
            val sellAll = inputAmount >= pos.tokenAmount * 0.999
            return when (val res = executePaperSell(fromAssetId, inputAmount, sellAllFlag = sellAll)) {
                is TradeExecutionResult.Success -> SwapExecutionResult.Success(
                    "Skonwertowano ${formatCompactTokens(res.fill.tokenAmount)} ${pos.symbol} -> ${String.format("%.4f", res.fill.solAmount)} SOL"
                )
                is TradeExecutionResult.Error -> SwapExecutionResult.Error(res.message)
            }
        }

        return tradeMutex.withLock {
            withContext(Dispatchers.IO) {
                ensureDefaultsExist()
                val wallet = walletDao.getWallet() ?: WalletStateEntity()
                val solUsd = _solPriceUsd.value.coerceAtLeast(1.0)
                val now = System.currentTimeMillis()
                val dexFeeRate = 0.001 // 0.1% live Jupiter-style conversion spread

                when {
                    fromAssetId == "SOL" && toAssetId == "USDC" -> {
                        if (inputAmount > wallet.solBalance + 1e-9) {
                            return@withContext SwapExecutionResult.Error("Niewystarczajace saldo SOL")
                        }
                        val grossUsdc = inputAmount * solUsd
                        val netUsdc = grossUsdc * (1.0 - dexFeeRate)
                        walletDao.upsertWallet(
                            wallet.copy(
                                solBalance = (wallet.solBalance - inputAmount).coerceAtLeast(0.0),
                                usdcBalance = wallet.usdcBalance + netUsdc,
                                updatedAtMillis = now
                            )
                        )
                        logAction(
                            type = "SWAP",
                            title = "Konwersja SOL -> USDC",
                            details = "${String.format("%.4f", inputAmount)} SOL -> $${String.format("%.2f", netUsdc)} USDC (@ $${String.format("%.2f", solUsd)})"
                        )
                        SwapExecutionResult.Success(
                            "Skonwertowano ${String.format("%.4f", inputAmount)} SOL -> $${String.format("%.2f", netUsdc)} USDC"
                        )
                    }

                    fromAssetId == "USDC" && toAssetId == "SOL" -> {
                        if (inputAmount > wallet.usdcBalance + 1e-6) {
                            return@withContext SwapExecutionResult.Error("Niewystarczajace saldo USDC")
                        }
                        val grossSol = inputAmount / solUsd
                        val netSol = grossSol * (1.0 - dexFeeRate)
                        walletDao.upsertWallet(
                            wallet.copy(
                                solBalance = wallet.solBalance + netSol,
                                usdcBalance = (wallet.usdcBalance - inputAmount).coerceAtLeast(0.0),
                                updatedAtMillis = now
                            )
                        )
                        logAction(
                            type = "SWAP",
                            title = "Konwersja USDC -> SOL",
                            details = "$${String.format("%.2f", inputAmount)} USDC -> ${String.format("%.4f", netSol)} SOL (@ $${String.format("%.2f", solUsd)})"
                        )
                        SwapExecutionResult.Success(
                            "Skonwertowano $${String.format("%.2f", inputAmount)} USDC -> ${String.format("%.4f", netSol)} SOL"
                        )
                    }

                    fromAssetId != "SOL" && fromAssetId != "USDC" && toAssetId == "USDC" -> {
                        val pos = positionDao.getPosition(fromAssetId)
                            ?: return@withContext SwapExecutionResult.Error("Nie posiadasz tego tokena")
                        val token = tokenDao.getByMint(fromAssetId) ?: TokenEntity(
                            mint = fromAssetId,
                            name = pos.name,
                            symbol = pos.symbol,
                            imageUri = pos.imageUri,
                            priceSol = pos.avgEntryPriceSol,
                            marketCapUsd = pos.avgEntryMcapUsd
                        )
                        val sellAll = inputAmount >= pos.tokenAmount * 0.999
                        val tokensToSell = if (sellAll) pos.tokenAmount else inputAmount.coerceAtMost(pos.tokenAmount)
                        val quote = BondingCurveMath.quoteSell(token, tokensToSell, wallet.priorityFeeSol, solUsd)
                        val netSol = quote.solInputOrOutput.coerceAtLeast(0.0)
                        val netUsdc = (netSol * solUsd) * (1.0 - dexFeeRate)

                        val fractionSold = (tokensToSell / pos.tokenAmount.coerceAtLeast(1e-12)).coerceIn(0.0, 1.0)
                        val costBasisSol = pos.totalCostSol * fractionSold
                        val realizedPnlSol = netSol - costBasisSol
                        val remainingTokens = if (sellAll) 0.0 else (pos.tokenAmount - tokensToSell).coerceAtLeast(0.0)

                        if (remainingTokens <= 1e-8) {
                            positionDao.deletePosition(fromAssetId)
                        } else {
                            positionDao.upsertPosition(
                                pos.copy(
                                    tokenAmount = remainingTokens,
                                    totalCostSol = (pos.totalCostSol - costBasisSol).coerceAtLeast(0.0),
                                    realizedPnlSol = pos.realizedPnlSol + realizedPnlSol,
                                    updatedAtMillis = now
                                )
                            )
                        }
                        walletDao.upsertWallet(
                            wallet.copy(
                                usdcBalance = wallet.usdcBalance + netUsdc,
                                realizedPnlSol = wallet.realizedPnlSol + realizedPnlSol,
                                updatedAtMillis = now
                            )
                        )
                        logAction(
                            type = "SWAP",
                            title = "Konwersja ${token.symbol} -> USDC",
                            details = "${formatCompactTokens(tokensToSell)} ${token.symbol} -> $${String.format("%.2f", netUsdc)} USDC",
                            mint = token.mint
                        )
                        SwapExecutionResult.Success(
                            "Skonwertowano ${formatCompactTokens(tokensToSell)} ${token.symbol} -> $${String.format("%.2f", netUsdc)} USDC"
                        )
                    }

                    fromAssetId == "USDC" && toAssetId != "SOL" && toAssetId != "USDC" -> {
                        if (inputAmount > wallet.usdcBalance + 1e-6) {
                            return@withContext SwapExecutionResult.Error("Niewystarczajace saldo USDC")
                        }
                        val token = tokenDao.getByMint(toAssetId)
                            ?: return@withContext SwapExecutionResult.Error("Nie znaleziono tokena")
                        val equivSol = (inputAmount / solUsd) * (1.0 - dexFeeRate)
                        val quote = BondingCurveMath.quoteBuy(token, equivSol, wallet.priorityFeeSol, solUsd)
                        if (quote.tokenOutputOrInput <= 0.0) {
                            return@withContext SwapExecutionResult.Error("Kwota zbyt mala do wykonania konwersji")
                        }
                        val existing = positionDao.getPosition(token.mint)
                        val newTokens = (existing?.tokenAmount ?: 0.0) + quote.tokenOutputOrInput
                        val newCostSol = (existing?.totalCostSol ?: 0.0) + equivSol
                        val newAvgPrice = if (newTokens > 0.0) newCostSol / newTokens else quote.executionPriceSol
                        positionDao.upsertPosition(
                            PositionEntity(
                                mint = token.mint,
                                symbol = token.symbol,
                                name = token.name,
                                imageUri = token.imageUri.ifBlank { existing?.imageUri.orEmpty() },
                                tokenAmount = newTokens,
                                avgEntryPriceSol = newAvgPrice,
                                avgEntryMcapUsd = token.marketCapUsd,
                                totalCostSol = newCostSol,
                                realizedPnlSol = existing?.realizedPnlSol ?: 0.0,
                                openedAtMillis = existing?.openedAtMillis ?: now,
                                updatedAtMillis = now
                            )
                        )
                        walletDao.upsertWallet(
                            wallet.copy(
                                usdcBalance = (wallet.usdcBalance - inputAmount).coerceAtLeast(0.0),
                                updatedAtMillis = now
                            )
                        )
                        logAction(
                            type = "SWAP",
                            title = "Konwersja USDC -> ${token.symbol}",
                            details = "$${String.format("%.2f", inputAmount)} USDC -> ${formatCompactTokens(quote.tokenOutputOrInput)} ${token.symbol}",
                            mint = token.mint
                        )
                        SwapExecutionResult.Success(
                            "Skonwertowano $${String.format("%.2f", inputAmount)} USDC -> ${formatCompactTokens(quote.tokenOutputOrInput)} ${token.symbol}"
                        )
                    }

                    else -> SwapExecutionResult.Error("Konwertuj przez SOL lub USDC")
                }
            }
        }
    }

    // --- AUTHENTICATION, FIRST-RUN ADMIN SETUP & ACCESS REQUESTS ---

    suspend fun claimFirstRunAdmin(
        username: String,
        email: String,
        password: String
    ): AuthActionResult = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        if (authAccountDao.countConfiguredAdmins() > 0) {
            return@withContext AuthActionResult.Error("Konto administratora zostalo juz skonfigurowane. Zaloguj sie standardowo.")
        }
        val cleanUser = username.trim()
        val cleanEmail = email.trim().lowercase()
        if (!BravexoAuthSecurity.isValidUsername(cleanUser)) {
            return@withContext AuthActionResult.Error("Nazwa konta musi miec 3-32 znaki (litery, cyfry, ., _, -)")
        }
        if (!BravexoAuthSecurity.isValidEmail(cleanEmail)) {
            return@withContext AuthActionResult.Error("Podaj poprawny adres email")
        }
        if (!BravexoAuthSecurity.isValidPassword(password)) {
            return@withContext AuthActionResult.Error("Haslo musi miec minimum 8 znakow")
        }

        val hashed = BravexoAuthSecurity.hashPassword(password.toCharArray())
        val existingAdmin = authAccountDao.getPrimaryAdmin()
        authAccountDao.clearAllActiveSessions()

        val savedAccount = if (existingAdmin != null) {
            val updated = existingAdmin.copy(
                username = cleanUser,
                email = cleanEmail,
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64,
                role = AccountRole.ADMIN.key,
                isActive = true,
                isSessionActive = true
            )
            authAccountDao.updateAccount(updated)
            updated
        } else {
            val fresh = AuthAccountEntity(
                username = cleanUser,
                email = cleanEmail,
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64,
                role = AccountRole.ADMIN.key,
                isActive = true,
                isSessionActive = true
            )
            val id = authAccountDao.insertAccount(fresh)
            fresh.copy(id = id)
        }

        // Sync profile display name/handle with admin identity on first claim
        val currentProfile = profileDao.getProfile() ?: ProfileEntity()
        profileDao.upsertProfile(
            currentProfile.copy(
                displayName = cleanUser,
                handle = "@${cleanUser.lowercase()}",
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        logAction(
            type = "AUTH",
            title = "Aktywowano konto Administratora",
            details = "$cleanUser ($cleanEmail) | Rola: ADMIN"
        )
        AuthActionResult.Success(savedAccount, "Konto Administratora aktywowane — witaj w Bravexo Terminal")
    }

    suspend fun login(identifier: String, password: String): AuthActionResult = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isEmpty()) {
            return@withContext AuthActionResult.Error("Wpisz nazwe konta lub email oraz haslo")
        }
        val account = authAccountDao.findByIdentifier(cleanId)
            ?: return@withContext AuthActionResult.Error("Nieprawidlowa nazwa konta/email lub haslo")

        if (!account.isActive) {
            return@withContext AuthActionResult.Error("To konto jest nieaktywne. Skontaktuj sie z ${AccessRequestMailer.SUPPORT_EMAIL}")
        }
        if (!account.hasPasswordConfigured) {
            return@withContext AuthActionResult.Error("Najpierw ustaw haslo Administratora w sekcji pierwszego uruchomienia")
        }
        val verified = BravexoAuthSecurity.verifyPassword(
            password = password.toCharArray(),
            expectedHashBase64 = account.passwordHash,
            saltBase64 = account.passwordSalt
        )
        if (!verified) {
            return@withContext AuthActionResult.Error("Nieprawidlowa nazwa konta/email lub haslo")
        }

        authAccountDao.clearAllActiveSessions()
        authAccountDao.activateSession(account.id)

        val currentProfile = profileDao.getProfile() ?: ProfileEntity()
        profileDao.upsertProfile(
            currentProfile.copy(
                displayName = account.username,
                handle = "@${account.username.lowercase()}",
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        logAction(
            type = "AUTH",
            title = "Zalogowano: ${account.username}",
            details = "Rola: ${account.role} | Email: ${account.email}"
        )
        AuthActionResult.Success(account.copy(isSessionActive = true), "Zalogowano jako ${account.username}")
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        authAccountDao.clearAllActiveSessions()
        logAction(
            type = "AUTH",
            title = "Wylogowano z terminala",
            details = "Sesja zostala zakonczona"
        )
    }

    suspend fun submitAccessRequest(
        requestedUsername: String,
        email: String,
        note: String
    ): AccessRequestSubmitResult = withContext(Dispatchers.IO) {
        val cleanUser = requestedUsername.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanNote = note.trim()

        if (!BravexoAuthSecurity.isValidUsername(cleanUser)) {
            return@withContext AccessRequestSubmitResult(
                success = false,
                deliveredAutomatically = false,
                message = "Nazwa konta musi miec 3-32 znaki (litery, cyfry, ., _, -)"
            )
        }
        if (!BravexoAuthSecurity.isValidEmail(cleanEmail)) {
            return@withContext AccessRequestSubmitResult(
                success = false,
                deliveredAutomatically = false,
                message = "Podaj poprawny adres email"
            )
        }

        val dispatch = AccessRequestMailer.sendAccessRequest(
            requestedUsername = cleanUser,
            email = cleanEmail,
            note = cleanNote
        )
        accessRequestDao.insertRequest(
            AccessRequestEntity(
                requestedUsername = cleanUser,
                email = cleanEmail,
                note = cleanNote,
                deliveryStatus = if (dispatch.deliveredAutomatically) "SENT_AUTO" else "QUEUED_LOCAL",
                createdAtMillis = System.currentTimeMillis()
            )
        )
        logAction(
            type = "ACCESS_REQUEST",
            title = "Wniosek o dostep: $cleanUser",
            details = "Email: $cleanEmail | Status: ${if (dispatch.deliveredAutomatically) "Wyslano do ${AccessRequestMailer.SUPPORT_EMAIL}" else "Zapisano lokalnie"}"
        )
        AccessRequestSubmitResult(
            success = true,
            deliveredAutomatically = dispatch.deliveredAutomatically,
            message = dispatch.message
        )
    }

    suspend fun adminCreateAccount(
        username: String,
        email: String,
        password: String,
        role: AccountRole,
        approveRequestId: Long? = null
    ): AuthActionResult = withContext(Dispatchers.IO) {
        if (authAccountDao.countActiveAdminSessions() <= 0) {
            return@withContext AuthActionResult.Error("Brak uprawnien Administratora")
        }

        val cleanUser = username.trim()
        val cleanEmail = email.trim().lowercase()
        if (!BravexoAuthSecurity.isValidUsername(cleanUser)) {
            return@withContext AuthActionResult.Error("Nazwa konta musi miec 3-32 znaki (litery, cyfry, ., _, -)")
        }
        if (!BravexoAuthSecurity.isValidEmail(cleanEmail)) {
            return@withContext AuthActionResult.Error("Podaj poprawny adres email")
        }
        if (!BravexoAuthSecurity.isValidPassword(password)) {
            return@withContext AuthActionResult.Error("Haslo musi miec minimum 8 znakow")
        }
        if (authAccountDao.findByIdentifier(cleanUser) != null) {
            return@withContext AuthActionResult.Error("Konto o takiej nazwie juz istnieje")
        }
        if (authAccountDao.findByIdentifier(cleanEmail) != null) {
            return@withContext AuthActionResult.Error("Konto z tym adresem email juz istnieje")
        }

        val hashed = BravexoAuthSecurity.hashPassword(password.toCharArray())
        val entity = AuthAccountEntity(
            username = cleanUser,
            email = cleanEmail,
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64,
            role = role.key,
            isActive = true,
            isSessionActive = false
        )
        val newId = authAccountDao.insertAccount(entity)
        if (approveRequestId != null) {
            accessRequestDao.updateStatus(approveRequestId, "APPROVED")
        }
        logAction(
            type = "AUTH",
            title = "Admin utworzyl konto: $cleanUser",
            details = "Rola: ${role.label} | Email: $cleanEmail"
        )
        AuthActionResult.Success(entity.copy(id = newId), "Utworzono konto $cleanUser (${role.label})")
    }

    suspend fun updateQuickBuySol(amountSol: Double) = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val wallet = walletDao.getWallet() ?: WalletStateEntity()
        walletDao.upsertWallet(wallet.copy(quickBuySol = amountSol, updatedAtMillis = System.currentTimeMillis()))
        logAction(
            type = "SETTINGS",
            title = "Zmieniono Quick Buy",
            details = "Domyslna kwota Quick Buy: $amountSol SOL"
        )
    }

    suspend fun updatePriorityFeeSol(feeSol: Double) = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val wallet = walletDao.getWallet() ?: WalletStateEntity()
        walletDao.upsertWallet(wallet.copy(priorityFeeSol = feeSol.coerceIn(0.0, 0.5), updatedAtMillis = System.currentTimeMillis()))
        logAction(
            type = "SETTINGS",
            title = "Zmieniono Priority Fee",
            details = "Priority Fee ustawione na ${String.format("%.4f", feeSol)} SOL"
        )
    }

    suspend fun updateClipSettings(autoPlay: Boolean? = null, sfxEnabled: Boolean? = null) = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val wallet = walletDao.getWallet() ?: WalletStateEntity()
        val nextAuto = autoPlay ?: wallet.autoPlayClips
        val nextSfx = sfxEnabled ?: wallet.clipSfxEnabled
        walletDao.upsertWallet(
            wallet.copy(
                autoPlayClips = nextAuto,
                clipSfxEnabled = nextSfx,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        logAction(
            type = "SETTINGS",
            title = "Ustawienia klipow trade",
            details = "Auto-odtwarzanie: ${if (nextAuto) "WL" else "WYL"}, SFX: ${if (nextSfx) "WL" else "WYL"}"
        )
    }

    suspend fun addManualCallout(token: TokenEntity, note: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        calloutDao.insertCallout(
            CalloutEntity(
                mint = token.mint,
                symbol = token.symbol,
                name = token.name,
                imageUri = token.imageUri,
                category = "MANUAL",
                isManual = true,
                note = note.ifBlank { "Reczny callout tradera" },
                callMcapUsd = token.marketCapUsd,
                liveMcapUsd = token.marketCapUsd,
                peakMcapUsd = token.marketCapUsd,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        wsClient.subscribeTokenTrades(listOf(token.mint))
        addProfileXp(25L)
        logAction(
            type = "CALLOUT",
            title = "Dodano callout ${token.symbol}",
            details = "Call MC: ${formatCompactUsd(token.marketCapUsd)} | Teza: ${note.ifBlank { "Brak notatki" }}",
            mint = token.mint
        )
    }

    suspend fun deleteCallout(id: Long) = withContext(Dispatchers.IO) {
        calloutDao.deleteCallout(id)
    }

    suspend fun saveFilterPreset(
        name: String,
        category: String,
        filter: CategoryFilterState
    ) = withContext(Dispatchers.IO) {
        filterPresetDao.insertPreset(
            FilterPresetEntity(
                name = name.trim(),
                category = category,
                searchQuery = filter.searchQuery,
                minMcapUsd = filter.minMcapUsd,
                maxMcapUsd = filter.maxMcapUsd,
                minVolumeSol = filter.minVolumeSol,
                createdAtMillis = System.currentTimeMillis(),
                launchpadsCsv = filter.selectedLaunchpads.joinToString(","),
                excludeKeywords = filter.excludeKeywords,
                maxVolumeSol = filter.maxVolumeSol,
                minLiquidityUsd = filter.minLiquidityUsd,
                minHolders = filter.minHolders,
                maxTopHoldersPct = filter.maxTopHoldersPct,
                minCurvePct = filter.minCurvePct,
                maxCurvePct = filter.maxCurvePct,
                maxAgeMinutes = filter.maxAgeMinutes,
                minTxns = filter.minTxns,
                requireTwitter = filter.requireTwitter,
                requireWebsite = filter.requireWebsite,
                requireTelegram = filter.requireTelegram,
                requireAnySocial = filter.requireAnySocial,
                requireSafeAudit = filter.requireSafeAudit,
                sortMode = filter.sortMode.key
            )
        )
        logAction(
            type = "FILTER_PRESET",
            title = "Zapisano preset filtra: $name",
            details = "Kategoria: $category | Filtry: ${filter.activeFilterCount()}"
        )
    }

    suspend fun deleteFilterPreset(id: Long) = withContext(Dispatchers.IO) {
        filterPresetDao.deletePreset(id)
    }

    suspend fun syncProfileWithAccount(
        accountUsername: String,
        cloudDisplayName: String? = null,
        cloudHandle: String? = null,
        cloudBio: String? = null,
        cloudXp: Long? = null,
        cloudLastHandleChangeMillis: Long? = null
    ): ProfileEntity = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val cleanUser = accountUsername.trim().ifBlank { "Bravexo Trader" }
        val defaultHandleForUser = "@${cleanUser.lowercase().replace(Regex("[^a-z0-9._-]"), "").ifBlank { "trader" }}"
        val current = profileDao.getProfile() ?: ProfileEntity()
        val now = System.currentTimeMillis()

        val isGenericLocal = current.displayName.equals("Bravexo Trader", ignoreCase = true) ||
            current.handle.equals("@bravexo_trader", ignoreCase = true) ||
            current.handle.equals("@bravexo", ignoreCase = true)
        val switchedAccount = current.boundUsername.isNotBlank() &&
            !current.boundUsername.equals(cleanUser, ignoreCase = true)

        val validCloudName = cloudDisplayName?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("Bravexo Trader", ignoreCase = true)
        }
        val validCloudHandle = cloudHandle?.trim()?.takeIf {
            it.isNotBlank() &&
                !it.equals("@bravexo_trader", ignoreCase = true) &&
                !it.equals("@bravexo", ignoreCase = true)
        }

        val resolvedName = when {
            validCloudName != null -> validCloudName
            isGenericLocal || switchedAccount || current.boundUsername.isBlank() -> cleanUser
            else -> current.displayName.ifBlank { cleanUser }
        }
        val resolvedHandle = when {
            validCloudHandle != null -> if (validCloudHandle.startsWith("@")) validCloudHandle else "@$validCloudHandle"
            isGenericLocal || switchedAccount || current.boundUsername.isBlank() -> defaultHandleForUser
            else -> current.handle.ifBlank { defaultHandleForUser }
        }
        val resolvedBio = when {
            !cloudBio.isNullOrBlank() -> cloudBio.trim()
            switchedAccount -> ""
            else -> current.bio
        }
        val resolvedXp = maxOf(current.xp, cloudXp ?: 0L)
        val resolvedLastHandleChange = when {
            switchedAccount -> (cloudLastHandleChangeMillis ?: 0L)
            else -> maxOf(current.lastHandleChangeMillis, cloudLastHandleChangeMillis ?: 0L)
        }

        val synced = current.copy(
            displayName = resolvedName,
            handle = resolvedHandle,
            bio = resolvedBio,
            xp = resolvedXp,
            boundUsername = cleanUser,
            lastHandleChangeMillis = resolvedLastHandleChange,
            updatedAtMillis = now
        )
        profileDao.upsertProfile(synced)
        synced
    }

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarUri: String
    ): ProfileUpdateOutcome = withContext(Dispatchers.IO) {
        ensureDefaultsExist()
        val current = profileDao.getProfile() ?: ProfileEntity()
        val now = System.currentTimeMillis()

        val cleanName = displayName.trim().take(60).ifBlank { current.displayName }
        val rawHandleCore = handle.trim().removePrefix("@").trim()
        val handleRegex = Regex("^[a-zA-Z0-9._-]{3,32}$")
        val normalizedHandle = if (rawHandleCore.isBlank()) current.handle else "@$rawHandleCore"
        val handleChanged = !normalizedHandle.equals(current.handle, ignoreCase = false)

        if (handleChanged) {
            if (!handleRegex.matches(rawHandleCore)) {
                return@withContext ProfileUpdateOutcome.InvalidHandle
            }
            val remainingMs = current.remainingHandleCooldownMs(now)
            if (remainingMs > 0L) {
                return@withContext ProfileUpdateOutcome.HandleCooldownActive(remainingMs)
            }
        }

        val updated = current.copy(
            displayName = cleanName,
            handle = normalizedHandle,
            bio = bio.trim().take(240),
            avatarUri = avatarUri,
            lastHandleChangeMillis = if (handleChanged) now else current.lastHandleChangeMillis,
            updatedAtMillis = now
        )
        profileDao.upsertProfile(updated)
        logAction(
            type = "PROFILE",
            title = "Profile updated",
            details = "${updated.displayName} (${updated.handle})"
        )
        ProfileUpdateOutcome.Success(updated, handleChanged = handleChanged)
    }

    suspend fun logChartOpened(token: TokenEntity) = withContext(Dispatchers.IO) {
        logAction(
            type = "CHART_OPEN",
            title = "Otwarto wykres ${token.symbol}",
            details = "MC: ${formatCompactUsd(token.marketCapUsd)} | Mint: ${token.mint.take(8)}...",
            mint = token.mint
        )
    }

    private suspend fun addProfileXp(delta: Long) {
        val current = profileDao.getProfile() ?: ProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                xp = current.xp + delta,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun logAction(type: String, title: String, details: String, mint: String? = null) {
        actionLogDao.insertLog(
            ActionLogEntity(
                actionType = type,
                title = title,
                details = details,
                mint = mint,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    private fun formatCompactUsd(value: Double): String {
        val v = abs(value)
        return when {
            v >= 1_000_000_000.0 -> "$${String.format("%.2f", value / 1_000_000_000.0)}B"
            v >= 1_000_000.0 -> "$${String.format("%.2f", value / 1_000_000.0)}M"
            v >= 1_000.0 -> "$${String.format("%.1f", value / 1_000.0)}K"
            else -> "$${String.format("%.0f", value)}"
        }
    }

    private fun formatCompactTokens(value: Double): String = when {
        value >= 1_000_000.0 -> "${String.format("%.2f", value / 1_000_000.0)}M"
        value >= 1_000.0 -> "${String.format("%.1f", value / 1_000.0)}K"
        else -> String.format("%.2f", value)
    }

    fun shutdown() {
        wsClient.close()
    }
}
