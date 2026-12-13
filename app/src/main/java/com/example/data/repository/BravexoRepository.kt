package com.example.data.repository

import com.example.data.local.BravexoDatabase
import com.example.data.local.dao.DatabaseStatsSnapshot
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.data.remote.PumpMarketApiClient
import com.example.data.remote.PumpPortalEvent
import com.example.data.remote.PumpPortalWebSocketClient
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ClipTier
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.domain.model.WsConnectionState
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

/**
 * Single source of truth connecting Room local SQLite DB, live PumpPortal WebSocket,
 * Pump.fun / DexScreener / GeckoTerminal real market APIs, background deep indexer,
 * automatic on-chain callout scanner, and Pump.fun paper trading execution engine.
 */
class BravexoRepository(
    private val database: BravexoDatabase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val apiClient = PumpMarketApiClient()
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

    private val _solPriceUsd = MutableStateFlow(180.0)
    val solPriceUsd: StateFlow<Double> = _solPriceUsd.asStateFlow()

    val wsConnectionState: StateFlow<WsConnectionState> = wsClient.connectionState

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isDeepSyncing = MutableStateFlow(false)
    val isDeepSyncing: StateFlow<Boolean> = _isDeepSyncing.asStateFlow()

    private val _lastSyncStatus = MutableStateFlow("Gotowy")
    val lastSyncStatus: StateFlow<String> = _lastSyncStatus.asStateFlow()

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

    val newPairs: Flow<List<TokenEntity>> = tokenDao.observeNewPairs(180)
    val almostBonded: Flow<List<TokenEntity>> = tokenDao.observeAlmostBonded(180)
    val migratedTokens: Flow<List<TokenEntity>> = tokenDao.observeMigrated(180)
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
        maxCreatedAt: Long?,
        minCreatedAt: Long?,
        sortMode: String,
        limit: Int,
        offset: Int
    ): Flow<List<TokenEntity>> = tokenDao.queryDatabasePage(
        query = query,
        statusFilter = statusFilter,
        maxCreatedAt = maxCreatedAt,
        minCreatedAt = minCreatedAt,
        sortMode = sortMode,
        limit = limit,
        offset = offset
    )

    fun observeDatabaseCount(
        query: String,
        statusFilter: String,
        maxCreatedAt: Long?,
        minCreatedAt: Long?
    ): Flow<Int> = tokenDao.countDatabaseMatches(
        query = query,
        statusFilter = statusFilter,
        maxCreatedAt = maxCreatedAt,
        minCreatedAt = minCreatedAt
    )

    fun startServices() {
        scope.launch {
            ensureDefaultsExist()
            tokenDao.deleteNamelessTokens()
            // Fetch live SOL/USD immediately
            apiClient.fetchSolPriceUsd()?.let { _solPriceUsd.value = it }
            // Start live PumpPortal WS
            wsClient.start()
            // Start event collector
            launch { collectPumpPortalEvents() }
            // Periodic SOL price + active/positions live DEX quote updater (every 18s)
            launch {
                while (isActive) {
                    delay(18_000L)
                    if (!_isPaused.value) {
                        apiClient.fetchSolPriceUsd()?.let { _solPriceUsd.value = it }
                        refreshTrackedMintsLive()
                    }
                }
            }
            // Initial background deep index sync for real live + migrated + OG archival tokens
            launch { syncDeepIndex(manual = false) }
            // Background metadata & image self-healing worker
            launch { runMetadataResolverLoop() }
        }
    }

    private suspend fun ensureDefaultsExist() {
        if (walletDao.getWallet() == null) {
            walletDao.upsertWallet(WalletStateEntity())
        }
        if (profileDao.getProfile() == null) {
            profileDao.upsertProfile(ProfileEntity())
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
            _lastSyncStatus.value = "Indeksowanie Pump.fun + Migrated + OG..."
            val solUsd = apiClient.fetchSolPriceUsd()?.also { _solPriceUsd.value = it } ?: _solPriceUsd.value

            val discovered = apiClient.fetchLiveAndArchivalDiscovery(solUsd)

            if (discovered.isNotEmpty()) {
                val merged = discovered.map { fresh ->
                    val old = tokenDao.getByMint(fresh.mint)
                    if (old != null) {
                        fresh.copy(
                            name = if (!apiClient.isPlaceholderName(fresh.name, fresh.mint)) fresh.name else old.name,
                            symbol = if (!apiClient.isPlaceholderName(fresh.symbol, fresh.mint)) fresh.symbol else old.symbol,
                            imageUri = fresh.imageUri.ifBlank { old.imageUri },
                            poolAddress = fresh.poolAddress.ifBlank { old.poolAddress },
                            creator = fresh.creator.ifBlank { old.creator },
                            volumeSol = maxOf(fresh.volumeSol, old.volumeSol),
                            volume24hUsd = maxOf(fresh.volume24hUsd, old.volume24hUsd),
                            buyCount = maxOf(fresh.buyCount, old.buyCount),
                            sellCount = maxOf(fresh.sellCount, old.sellCount),
                            createdAtMillis = minOf(fresh.createdAtMillis, old.createdAtMillis),
                            isMigrated = fresh.isMigrated || old.isMigrated,
                            bondingCurveProgress = if (fresh.isMigrated || old.isMigrated) 100.0 else maxOf(fresh.bondingCurveProgress, old.bondingCurveProgress)
                        )
                    } else fresh
                }
                tokenDao.upsertAll(merged)

                val hotMints = merged
                    .sortedByDescending { it.lastTradeAtMillis }
                    .take(35)
                    .map { it.mint }
                wsClient.subscribeTokenTrades(hotMints)

                for (token in merged.take(30)) {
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
                        details = "Pobrano i zapisano ${merged.size} realnych tokenow (Live + Migrated + OG) w SQLite."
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
                        indexedAtMillis = event.timestampMillis
                    )
                    tokenDao.upsert(entity)
                    wsClient.subscribeTokenTrades(listOf(event.mint))

                    // Record initial real on-chain dev buy into live market trade buffer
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

                    // Resolve real IPFS avatar asynchronously
                    if (event.uri.isNotBlank()) {
                        scope.launch {
                            apiClient.resolveMetadataUri(event.uri)?.let { meta ->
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

                    val existing = tokenDao.getByMint(event.mint)
                    if (existing != null) {
                        tokenDao.applyLiveTrade(
                            mint = event.mint,
                            marketCapSol = if (mcapSol > 0.0) mcapSol else existing.marketCapSol,
                            marketCapUsd = if (mcapUsd > 0.0) mcapUsd else existing.marketCapUsd,
                            priceSol = if (priceSol > 0.0) priceSol else existing.priceSol,
                            vSol = if (vSol > 0.0) vSol else existing.vSolInBondingCurve,
                            vTokens = if (vTokens > 0.0) vTokens else existing.vTokensInBondingCurve,
                            progress = if (vSol > 0.0 || isMigrated) progress else existing.bondingCurveProgress,
                            tradeSol = event.solAmount.coerceAtLeast(0.0),
                            tradeUsd = event.solAmount.coerceAtLeast(0.0) * solUsd,
                            buyInc = if (event.isBuy) 1 else 0,
                            sellInc = if (!event.isBuy) 1 else 0,
                            timestamp = event.timestampMillis,
                            migrated = if (isMigrated) 1 else 0
                        )
                        val updated = existing.copy(
                            marketCapSol = if (mcapSol > 0.0) mcapSol else existing.marketCapSol,
                            marketCapUsd = if (mcapUsd > 0.0) mcapUsd else existing.marketCapUsd,
                            priceSol = if (priceSol > 0.0) priceSol else existing.priceSol,
                            bondingCurveProgress = if (vSol > 0.0 || isMigrated) progress else existing.bondingCurveProgress,
                            volumeSol = existing.volumeSol + event.solAmount.coerceAtLeast(0.0),
                            isMigrated = existing.isMigrated || isMigrated,
                            lastTradeAtMillis = event.timestampMillis
                        )
                        calloutDao.updateLiveMcapForMint(
                            mint = event.mint,
                            liveMcapUsd = updated.marketCapUsd,
                            imageUri = updated.imageUri,
                            timestamp = event.timestampMillis
                        )
                        evaluateAutoCallout(updated)
                    }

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
                                // Brand-new PumpSwap migration may take a few seconds to index on Jupiter/DexScreener
                                delay(4_500L)
                                fetched = apiClient.fetchSingleToken(event.mint, _solPriceUsd.value) ?: fetched
                            }
                            if (fetched != null && fetched.name.isNotBlank() && fetched.symbol.isNotBlank()) {
                                val merged = if (token != null) {
                                    token.copy(
                                        name = if (!apiClient.isPlaceholderName(fetched.name, event.mint)) fetched.name else token.name,
                                        symbol = if (!apiClient.isPlaceholderName(fetched.symbol, event.mint)) fetched.symbol else token.symbol,
                                        imageUri = fetched.imageUri.ifBlank { token.imageUri },
                                        poolAddress = event.pool.ifBlank { fetched.poolAddress.ifBlank { token.poolAddress } },
                                        marketCapSol = if (fetched.marketCapSol > 0.0) fetched.marketCapSol else token.marketCapSol,
                                        marketCapUsd = if (fetched.marketCapUsd > 0.0) fetched.marketCapUsd else token.marketCapUsd,
                                        priceSol = if (fetched.priceSol > 0.0) fetched.priceSol else token.priceSol,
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
                // Ensure latest real token metadata, pool address, name, and image are present
                var currentToken = tokenDao.getByMint(mint)
                if (currentToken == null || currentToken.imageUri.isBlank() || currentToken.poolAddress.isBlank() || apiClient.isPlaceholderName(currentToken.name, mint)) {
                    apiClient.fetchSingleToken(mint, _solPriceUsd.value)?.let { fetched ->
                        val existing = currentToken
                        val merged = if (existing != null) {
                            existing.copy(
                                name = if (!apiClient.isPlaceholderName(fetched.name, mint)) fetched.name else existing.name,
                                symbol = if (!apiClient.isPlaceholderName(fetched.symbol, mint)) fetched.symbol else existing.symbol,
                                imageUri = fetched.imageUri.ifBlank { existing.imageUri },
                                poolAddress = fetched.poolAddress.ifBlank { existing.poolAddress },
                                description = fetched.description.ifBlank { existing.description },
                                marketCapSol = if (fetched.marketCapSol > 0.0) fetched.marketCapSol else existing.marketCapSol,
                                marketCapUsd = if (fetched.marketCapUsd > 0.0) fetched.marketCapUsd else existing.marketCapUsd,
                                priceSol = if (fetched.priceSol > 0.0) fetched.priceSol else existing.priceSol,
                                isMigrated = existing.isMigrated || fetched.isMigrated,
                                bondingCurveProgress = if (existing.isMigrated || fetched.isMigrated) 100.0 else maxOf(existing.bondingCurveProgress, fetched.bondingCurveProgress)
                            )
                        } else fetched
                        tokenDao.upsert(merged)
                        currentToken = merged
                    }
                }

                // Fetch real historical OHLCV candles + real on-chain pool trades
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
            val note = when (category) {
                "MIGRATED" -> "Auto-skaner: token zmigrowal na PumpSwap/Raydium z realnym wolumenem."
                "GRADUATION" -> "Auto-skaner: krzywa bonding curve przekroczyla ${String.format("%.1f", token.bondingCurveProgress)}%."
                "FRESH_RUNNER" -> "Auto-skaner: swiezy launch z mocnym naplywem on-chain (${String.format("%.1f", token.volumeSol)} SOL)."
                else -> "Auto-skaner: wybicie wolumenowe i przewaga kupujacych on-chain."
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
            delay(5_000L)
            try {
                // 1. Resolve IPFS metadata JSON for brand-new PumpPortal WS launches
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

                // 2. Self-healing batch enrichment via Jupiter v2 for any migrated/bonding token lacking image or real name
                val incomplete = tokenDao.getTokensNeedingEnrichment(20)
                if (incomplete.isNotEmpty()) {
                    val mints = incomplete.map { it.mint }
                    val enriched = apiClient.fetchJupiterTokensByMints(mints, _solPriceUsd.value)
                    for (fresh in enriched) {
                        val old = tokenDao.getByMint(fresh.mint) ?: continue
                        val updated = old.copy(
                            name = if (!apiClient.isPlaceholderName(fresh.name, fresh.mint)) fresh.name else old.name,
                            symbol = if (!apiClient.isPlaceholderName(fresh.symbol, fresh.mint)) fresh.symbol else old.symbol,
                            imageUri = fresh.imageUri.ifBlank { old.imageUri },
                            poolAddress = fresh.poolAddress.ifBlank { old.poolAddress },
                            creator = fresh.creator.ifBlank { old.creator },
                            marketCapUsd = if (fresh.marketCapUsd > 0.0) fresh.marketCapUsd else old.marketCapUsd,
                            marketCapSol = if (fresh.marketCapSol > 0.0) fresh.marketCapSol else old.marketCapSol,
                            priceSol = if (fresh.priceSol > 0.0) fresh.priceSol else old.priceSol,
                            isMigrated = old.isMigrated || fresh.isMigrated,
                            bondingCurveProgress = if (old.isMigrated || fresh.isMigrated) 100.0 else maxOf(old.bondingCurveProgress, fresh.bondingCurveProgress)
                        )
                        tokenDao.upsert(updated)
                        if (updated.imageUri.isNotBlank()) {
                            calloutDao.updateLiveMcapForMint(
                                mint = updated.mint,
                                liveMcapUsd = updated.marketCapUsd,
                                imageUri = updated.imageUri,
                                timestamp = System.currentTimeMillis()
                            )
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
            val now = System.currentTimeMillis()
            for (fresh in freshList) {
                val old = tokenDao.getByMint(fresh.mint) ?: continue
                val updated = old.copy(
                    name = if (!apiClient.isPlaceholderName(fresh.name, fresh.mint)) fresh.name else old.name,
                    symbol = if (!apiClient.isPlaceholderName(fresh.symbol, fresh.mint)) fresh.symbol else old.symbol,
                    imageUri = fresh.imageUri.ifBlank { old.imageUri },
                    poolAddress = fresh.poolAddress.ifBlank { old.poolAddress },
                    marketCapUsd = if (fresh.marketCapUsd > 0.0) fresh.marketCapUsd else old.marketCapUsd,
                    marketCapSol = if (fresh.marketCapSol > 0.0) fresh.marketCapSol else old.marketCapSol,
                    priceSol = if (fresh.priceSol > 0.0) fresh.priceSol else old.priceSol,
                    volumeSol = maxOf(old.volumeSol, fresh.volumeSol),
                    volume24hUsd = maxOf(old.volume24hUsd, fresh.volume24hUsd),
                    isMigrated = old.isMigrated || fresh.isMigrated,
                    bondingCurveProgress = if (old.isMigrated || fresh.isMigrated) 100.0 else maxOf(old.bondingCurveProgress, fresh.bondingCurveProgress),
                    lastTradeAtMillis = now
                )
                tokenDao.upsert(updated)
                calloutDao.updateLiveMcapForMint(
                    mint = updated.mint,
                    liveMcapUsd = updated.marketCapUsd,
                    imageUri = updated.imageUri,
                    timestamp = now
                )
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

                // Allow spending up to full balance smoothly (if user entered exact balance, reserve priority fee inside)
                val priorityFee = wallet.priorityFeeSol.coerceAtLeast(0.0)
                val maxSpendable = wallet.solBalance
                if (requestedSolAmount > maxSpendable + 1e-9) {
                    return@withContext TradeExecutionResult.Error(
                        "Kwota przekracza dostepne saldo (${String.format("%.4f", wallet.solBalance)} SOL)."
                    )
                }

                // If buying near MAX, deduct priority fee from total debit so MAX never fails!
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
                    initialSolBalance = startingSol,
                    totalTopUpsSol = 0.0,
                    realizedPnlSol = 0.0,
                    updatedAtMillis = now
                )
            )
            logAction(
                type = "RESET",
                title = "Zresetowano portfel wirtualny",
                details = "Saldo przywrocone do ${String.format("%.1f", startingSol)} SOL, otwarte pozycje wyczyszczone."
            )
        }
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
        searchQuery: String,
        minMcapUsd: Double?,
        maxMcapUsd: Double?,
        minVolumeSol: Double?
    ) = withContext(Dispatchers.IO) {
        filterPresetDao.insertPreset(
            FilterPresetEntity(
                name = name.trim(),
                category = category,
                searchQuery = searchQuery,
                minMcapUsd = minMcapUsd,
                maxMcapUsd = maxMcapUsd,
                minVolumeSol = minVolumeSol,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        logAction(
            type = "FILTER_PRESET",
            title = "Zapisano preset filtra: $name",
            details = "Kategoria: $category"
        )
    }

    suspend fun deleteFilterPreset(id: Long) = withContext(Dispatchers.IO) {
        filterPresetDao.deletePreset(id)
    }

    suspend fun updateProfile(displayName: String, handle: String, bio: String, avatarUri: String) =
        withContext(Dispatchers.IO) {
            ensureDefaultsExist()
            val current = profileDao.getProfile() ?: ProfileEntity()
            val normalizedHandle = if (handle.startsWith("@")) handle else "@$handle"
            profileDao.upsertProfile(
                current.copy(
                    displayName = displayName.trim().ifBlank { current.displayName },
                    handle = normalizedHandle.trim().ifBlank { current.handle },
                    bio = bio.trim(),
                    avatarUri = avatarUri,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            logAction(
                type = "PROFILE",
                title = "Zaktualizowano profil tradera",
                details = "${displayName.trim()} ($normalizedHandle)"
            )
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
