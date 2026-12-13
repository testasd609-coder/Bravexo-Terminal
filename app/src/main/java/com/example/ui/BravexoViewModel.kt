package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.AccessRequestSubmitResult
import com.example.data.repository.AuthActionResult
import com.example.data.repository.BravexoRepository
import com.example.data.repository.SwapExecutionResult
import com.example.data.repository.TradeExecutionResult
import com.example.domain.model.AccountRole
import com.example.domain.model.AppTab
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.ChartStyle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ChartValueMode
import com.example.domain.model.DatabaseAgeFilter
import com.example.domain.model.DatabaseSortMode
import com.example.domain.model.DatabaseStatusFilter
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.LaunchpadFilter
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.domain.model.SwapAssetKind
import com.example.domain.model.SwapAssetOption
import com.example.domain.model.TradingSimulatorMode
import com.example.domain.model.TrenchesCategory
import com.example.domain.model.TrenchesSortMode
import com.example.domain.model.WsConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DatabaseQueryParams(
    val searchQuery: String = "",
    val ageFilter: DatabaseAgeFilter = DatabaseAgeFilter.ALL,
    val statusFilter: DatabaseStatusFilter = DatabaseStatusFilter.ALL,
    val launchpadFilter: LaunchpadFilter = LaunchpadFilter.ALL,
    val sortMode: DatabaseSortMode = DatabaseSortMode.MCAP,
    val page: Int = 0,
    val pageSize: Int = 25
)

@OptIn(ExperimentalCoroutinesApi::class)
class BravexoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = BravexoDatabase.getInstance(application)
    private val repository = BravexoRepository(database)

    // Navigation & scroll-to-top trigger
    private val _selectedSimulatorMode = MutableStateFlow<TradingSimulatorMode?>(null)
    val selectedSimulatorMode: StateFlow<TradingSimulatorMode?> = _selectedSimulatorMode.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.TRENCHES)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _scrollResetCounter = MutableStateFlow(0)
    val scrollResetCounter: StateFlow<Int> = _scrollResetCounter.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // Trade clip modal overlay (triggered on closing trade or replay from history)
    private val _activeClipFill = MutableStateFlow<TradeFillEntity?>(null)
    val activeClipFill: StateFlow<TradeFillEntity?> = _activeClipFill.asStateFlow()

    // Core live streams
    val solPriceUsd: StateFlow<Double> = repository.solPriceUsd
    val wsConnectionState: StateFlow<WsConnectionState> = repository.wsConnectionState
    val isPaused: StateFlow<Boolean> = repository.isPaused
    val isDeepSyncing: StateFlow<Boolean> = repository.isDeepSyncing
    val lastSyncStatus: StateFlow<String> = repository.lastSyncStatus

    val walletState: StateFlow<WalletStateEntity> = repository.walletState.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), WalletStateEntity()
    )
    val displayCurrency: StateFlow<DisplayCurrency> = walletState
        .map { DisplayCurrency.fromKey(it.displayCurrency) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DisplayCurrency.SOL)

    // Auth & Role streams
    val activeAccount: StateFlow<AuthAccountEntity?> = repository.activeAccount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )
    val isAdmin: StateFlow<Boolean> = activeAccount
        .map { it?.isAdmin == true }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val hasConfiguredAdmin: StateFlow<Boolean> = repository.hasConfiguredAdmin.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )
    val allAccounts: StateFlow<List<AuthAccountEntity>> = repository.allAccounts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val accessRequests: StateFlow<List<AccessRequestEntity>> = repository.accessRequests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _lastAccessRequestResult = MutableStateFlow<AccessRequestSubmitResult?>(null)
    val lastAccessRequestResult: StateFlow<AccessRequestSubmitResult?> = _lastAccessRequestResult.asStateFlow()

    val positions: StateFlow<List<PositionEntity>> = repository.positions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val allFills: StateFlow<List<TradeFillEntity>> = repository.allFills.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val callouts: StateFlow<List<CalloutEntity>> = repository.callouts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val filterPresets: StateFlow<List<FilterPresetEntity>> = repository.filterPresets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val actionLogs: StateFlow<List<ActionLogEntity>> = repository.actionLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val profile: StateFlow<ProfileEntity> = repository.profile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileEntity()
    )

    val recentTokens: StateFlow<List<TokenEntity>> = repository.recentTokens.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val tokensByMint: StateFlow<Map<String, TokenEntity>> = recentTokens
        .map { list -> list.associateBy { it.mint } }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // --- TRENCHES ---
    private val _trenchesCategory = MutableStateFlow(TrenchesCategory.NEW_PAIRS)
    val trenchesCategory: StateFlow<TrenchesCategory> = _trenchesCategory.asStateFlow()

    private val _categoryFilters = MutableStateFlow(
        mapOf(
            TrenchesCategory.NEW_PAIRS to CategoryFilterState(),
            TrenchesCategory.ALMOST_BONDED to CategoryFilterState(),
            TrenchesCategory.MIGRATED to CategoryFilterState()
        )
    )
    val categoryFilters: StateFlow<Map<TrenchesCategory, CategoryFilterState>> = _categoryFilters.asStateFlow()

    private val rawNewPairs = repository.newPairs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val rawAlmostBonded = repository.almostBonded.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val rawMigrated = repository.migratedTokens.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live token counts per launchpad for the active Trenches category
    val launchpadCounts: StateFlow<Map<String, Int>> = combine(
        _trenchesCategory,
        rawNewPairs,
        rawAlmostBonded,
        rawMigrated
    ) { category, newP, bonded, migrated ->
        val source = when (category) {
            TrenchesCategory.NEW_PAIRS -> newP
            TrenchesCategory.ALMOST_BONDED -> bonded
            TrenchesCategory.MIGRATED -> migrated
        }
        val counts = mutableMapOf<String, Int>()
        counts[LaunchpadFilter.ALL.key] = source.size
        for (tok in source) {
            val key = LaunchpadFilter.fromKey(tok.launchpad).key
            counts[key] = (counts[key] ?: 0) + 1
        }
        counts
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Pro Pump.fun / Axiom filter & sort pipeline running on Dispatchers.Default for silky-smooth UI
    val filteredTrenchesTokens: StateFlow<List<TokenEntity>> = combine(
        _trenchesCategory,
        _categoryFilters,
        rawNewPairs,
        rawAlmostBonded,
        rawMigrated
    ) { category, filtersMap, newP, bonded, migrated ->
        val source = when (category) {
            TrenchesCategory.NEW_PAIRS -> newP
            TrenchesCategory.ALMOST_BONDED -> bonded
            TrenchesCategory.MIGRATED -> migrated
        }
        val f = filtersMap[category] ?: CategoryFilterState()
        val now = System.currentTimeMillis()
        val includeTerms = f.searchQuery.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val excludeTerms = f.excludeKeywords.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        val filtered = source.filter { tok ->
            if (f.selectedLaunchpads.isNotEmpty()) {
                val lpKey = LaunchpadFilter.fromKey(tok.launchpad).key
                if (lpKey !in f.selectedLaunchpads) return@filter false
            }
            if (includeTerms.isNotEmpty()) {
                val matchesInclude = includeTerms.any { q ->
                    tok.name.contains(q, ignoreCase = true) ||
                        tok.symbol.contains(q, ignoreCase = true) ||
                        tok.mint.contains(q, ignoreCase = true)
                }
                if (!matchesInclude) return@filter false
            }
            if (excludeTerms.isNotEmpty()) {
                val matchesExclude = excludeTerms.any { q ->
                    tok.name.contains(q, ignoreCase = true) ||
                        tok.symbol.contains(q, ignoreCase = true)
                }
                if (matchesExclude) return@filter false
            }
            if (f.minMcapUsd != null && tok.marketCapUsd < f.minMcapUsd) return@filter false
            if (f.maxMcapUsd != null && tok.marketCapUsd > f.maxMcapUsd) return@filter false
            if (f.minVolumeSol != null && tok.volumeSol < f.minVolumeSol) return@filter false
            if (f.maxVolumeSol != null && tok.volumeSol > f.maxVolumeSol) return@filter false
            if (f.minLiquidityUsd != null && tok.liquidityUsd < f.minLiquidityUsd) return@filter false
            if (f.minHolders != null && tok.holderCount < f.minHolders) return@filter false
            if (f.maxTopHoldersPct != null && tok.topHoldersPercent > 0.0 && tok.topHoldersPercent > f.maxTopHoldersPct) return@filter false
            if (f.minCurvePct != null && tok.bondingCurveProgress < f.minCurvePct) return@filter false
            if (f.maxCurvePct != null && tok.bondingCurveProgress > f.maxCurvePct) return@filter false
            if (f.maxAgeMinutes != null) {
                val ageMin = ((now - tok.createdAtMillis).coerceAtLeast(0L)) / 60_000.0
                if (ageMin > f.maxAgeMinutes) return@filter false
            }
            if (f.minTxns != null && (tok.buyCount + tok.sellCount) < f.minTxns) return@filter false

            if (f.requireTwitter && tok.twitter.isBlank()) return@filter false
            if (f.requireWebsite && tok.website.isBlank()) return@filter false
            if (f.requireTelegram && tok.telegram.isBlank()) return@filter false
            if (f.requireAnySocial && tok.twitter.isBlank() && tok.website.isBlank() && tok.telegram.isBlank()) return@filter false
            if (f.requireSafeAudit && (!tok.mintAuthDisabled || !tok.freezeAuthDisabled)) return@filter false

            true
        }

        when (f.sortMode) {
            TrenchesSortMode.DEFAULT -> filtered
            TrenchesSortMode.NEWEST -> filtered.sortedByDescending { it.createdAtMillis }
            TrenchesSortMode.MCAP -> filtered.sortedByDescending { it.marketCapUsd }
            TrenchesSortMode.VOLUME -> filtered.sortedByDescending { it.volumeSol }
            TrenchesSortMode.CURVE -> filtered.sortedByDescending { it.bondingCurveProgress }
            TrenchesSortMode.HOLDERS -> filtered.sortedByDescending { it.holderCount }
            TrenchesSortMode.ACTIVE -> filtered.sortedByDescending { it.buyCount + it.sellCount }
            TrenchesSortMode.ORGANIC -> filtered.sortedByDescending { it.organicScore }
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- DATABASE ---
    private val _dbParams = MutableStateFlow(DatabaseQueryParams())
    val dbParams: StateFlow<DatabaseQueryParams> = _dbParams.asStateFlow()

    val databaseStats: StateFlow<DatabaseStatsSnapshot> = repository.observeDatabaseStats().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DatabaseStatsSnapshot(0, 0, 0, 0, 0, 0)
    )

    val databasePageTokens: StateFlow<List<TokenEntity>> = _dbParams.flatMapLatest { params ->
        val (maxCreated, minCreated) = computeAgeBounds(params.ageFilter)
        repository.observeDatabasePage(
            query = params.searchQuery.trim(),
            statusFilter = params.statusFilter.key,
            launchpadFilter = params.launchpadFilter.key,
            maxCreatedAt = maxCreated,
            minCreatedAt = minCreated,
            sortMode = params.sortMode.key,
            limit = params.pageSize,
            offset = params.page * params.pageSize
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val databaseTotalMatches: StateFlow<Int> = _dbParams.flatMapLatest { params ->
        val (maxCreated, minCreated) = computeAgeBounds(params.ageFilter)
        repository.observeDatabaseCount(
            query = params.searchQuery.trim(),
            statusFilter = params.statusFilter.key,
            launchpadFilter = params.launchpadFilter.key,
            maxCreatedAt = maxCreated,
            minCreatedAt = minCreated
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- ANALYZER ---
    private val _selectedMint = MutableStateFlow<String?>(null)
    val selectedMint: StateFlow<String?> = _selectedMint.asStateFlow()

    private val _chartTimeframe = MutableStateFlow(ChartTimeframe.M1)
    val chartTimeframe: StateFlow<ChartTimeframe> = _chartTimeframe.asStateFlow()

    private val _chartStyle = MutableStateFlow(ChartStyle.CANDLES)
    val chartStyle: StateFlow<ChartStyle> = _chartStyle.asStateFlow()

    private val _chartValueMode = MutableStateFlow(ChartValueMode.MCAP_USD)
    val chartValueMode: StateFlow<ChartValueMode> = _chartValueMode.asStateFlow()

    val activeToken: StateFlow<TokenEntity?> = _selectedMint.flatMapLatest { mint ->
        if (mint.isNullOrBlank()) flowOf(null) else repository.observeToken(mint)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activePosition: StateFlow<PositionEntity?> = _selectedMint.flatMapLatest { mint ->
        if (mint.isNullOrBlank()) flowOf(null) else repository.observePositionForMint(mint)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeMintUserFills: StateFlow<List<TradeFillEntity>> = _selectedMint.flatMapLatest { mint ->
        if (mint.isNullOrBlank()) flowOf(emptyList()) else repository.observeFillsForMint(mint)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMintCandles: StateFlow<List<OhlcvCandle>> = repository.activeMintCandles
    val activeMintLiveTrades: StateFlow<List<LiveMarketTrade>> = repository.activeMintLiveTrades
    val isLoadingChart: StateFlow<Boolean> = repository.isLoadingChart

    val riskMomentumMetrics: StateFlow<RiskMomentumMetrics> = combine(
        activeToken,
        activeMintLiveTrades
    ) { tok, trades ->
        repository.computeRiskMomentum(tok, trades)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiskMomentumMetrics())

    // Portfolio KPI summary
    val unrealizedPnlSol: StateFlow<Double> = combine(positions, tokensByMint) { posList, tokMap ->
        posList.sumOf { pos ->
            val livePrice = tokMap[pos.mint]?.priceSol ?: pos.avgEntryPriceSol
            (pos.tokenAmount * livePrice) - pos.totalCostSol
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPortfolioValueSol: StateFlow<Double> = combine(
        walletState,
        solPriceUsd,
        positions,
        tokensByMint
    ) { wallet, solUsd, posList, tokMap ->
        val posVal = posList.sumOf { pos ->
            val livePrice = tokMap[pos.mint]?.priceSol ?: pos.avgEntryPriceSol
            pos.tokenAmount * livePrice
        }
        val usdcInSol = if (solUsd > 0.0) wallet.usdcBalance / solUsd else 0.0
        wallet.solBalance + usdcInSol + posVal
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10.0)

    // Live swappable assets (SOL, USDC, and held positions + top live tokens)
    val swapAssetOptions: StateFlow<List<SwapAssetOption>> = combine(
        walletState,
        solPriceUsd,
        positions,
        tokensByMint
    ) { wallet, solUsd, posList, tokMap ->
        buildList {
            add(
                SwapAssetOption(
                    id = "SOL",
                    symbol = "SOL",
                    name = "Solana",
                    kind = SwapAssetKind.SOL,
                    balance = wallet.solBalance,
                    priceUsd = solUsd
                )
            )
            add(
                SwapAssetOption(
                    id = "USDC",
                    symbol = "USDC",
                    name = "USD Coin",
                    kind = SwapAssetKind.USDC,
                    balance = wallet.usdcBalance,
                    priceUsd = 1.0
                )
            )
            posList.forEach { pos ->
                val tok = tokMap[pos.mint]
                val priceSol = tok?.priceSol?.takeIf { it > 0.0 } ?: pos.avgEntryPriceSol
                add(
                    SwapAssetOption(
                        id = pos.mint,
                        symbol = pos.symbol,
                        name = pos.name,
                        kind = SwapAssetKind.TOKEN,
                        balance = pos.tokenAmount,
                        priceUsd = priceSol * solUsd,
                        imageUri = tok?.imageUri?.ifBlank { pos.imageUri } ?: pos.imageUri
                    )
                )
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Background sync ALWAYS runs for both Admin and User accounts so tokens stay indexed live
        repository.startServices()
        viewModelScope.launch {
            recentTokens.collect { tokens ->
                if (_selectedMint.value == null && tokens.isNotEmpty()) {
                    val first = tokens.first()
                    _selectedMint.value = first.mint
                    repository.selectAnalyzerToken(first.mint, _chartTimeframe.value)
                }
            }
        }
        viewModelScope.launch {
            isAdmin.collect { admin ->
                if (!admin && _selectedTab.value == AppTab.DATABASE) {
                    _selectedTab.value = AppTab.TRENCHES
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab == AppTab.DATABASE && !isAdmin.value) {
            emitToast("Zakladka Database jest dostepna tylko dla Administratorow")
            return
        }
        _selectedTab.value = tab
        _scrollResetCounter.update { it + 1 }
    }

    fun openTokenChart(token: TokenEntity) {
        _selectedMint.value = token.mint
        _selectedTab.value = AppTab.ANALYZER
        _scrollResetCounter.update { it + 1 }
        viewModelScope.launch {
            repository.logChartOpened(token)
            repository.selectAnalyzerToken(token.mint, _chartTimeframe.value)
        }
    }

    fun openTokenChartByMint(mint: String) {
        val tok = tokensByMint.value[mint]
        if (tok != null) {
            openTokenChart(tok)
        } else {
            _selectedMint.value = mint
            _selectedTab.value = AppTab.ANALYZER
            _scrollResetCounter.update { it + 1 }
            viewModelScope.launch {
                repository.selectAnalyzerToken(mint, _chartTimeframe.value)
            }
        }
    }

    fun setChartTimeframe(timeframe: ChartTimeframe) {
        if (_chartTimeframe.value == timeframe) return
        _chartTimeframe.value = timeframe
        val mint = _selectedMint.value ?: return
        viewModelScope.launch {
            repository.selectAnalyzerToken(mint, timeframe)
        }
    }

    fun setChartStyle(style: ChartStyle) {
        _chartStyle.value = style
    }

    fun setChartValueMode(mode: ChartValueMode) {
        _chartValueMode.value = mode
    }

    fun refreshActiveChart() {
        val mint = _selectedMint.value ?: return
        viewModelScope.launch {
            repository.selectAnalyzerToken(mint, _chartTimeframe.value)
        }
    }

    fun setTrenchesCategory(category: TrenchesCategory) {
        _trenchesCategory.value = category
    }

    fun updateCategoryFilter(category: TrenchesCategory, transform: (CategoryFilterState) -> CategoryFilterState) {
        _categoryFilters.update { current ->
            val old = current[category] ?: CategoryFilterState()
            current + (category to transform(old))
        }
    }

    fun toggleLaunchpadForActiveCategory(launchpad: LaunchpadFilter) {
        val cat = _trenchesCategory.value
        updateCategoryFilter(cat) { old ->
            if (launchpad == LaunchpadFilter.ALL) {
                old.copy(selectedLaunchpads = emptySet())
            } else {
                val next = old.selectedLaunchpads.toMutableSet()
                if (!next.add(launchpad.key)) {
                    next.remove(launchpad.key)
                }
                old.copy(selectedLaunchpads = next)
            }
        }
    }

    fun saveCurrentCategoryPreset(name: String) {
        if (name.isBlank()) return
        val cat = _trenchesCategory.value
        val f = _categoryFilters.value[cat] ?: CategoryFilterState()
        viewModelScope.launch {
            repository.saveFilterPreset(
                name = name,
                category = cat.key,
                filter = f
            )
            emitToast("Zapisano preset: $name")
        }
    }

    fun applyFilterPreset(preset: FilterPresetEntity) {
        val cat = TrenchesCategory.entries.firstOrNull { it.key == preset.category } ?: _trenchesCategory.value
        _trenchesCategory.value = cat
        val launchpads = preset.launchpadsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val sort = TrenchesSortMode.entries.firstOrNull { it.key == preset.sortMode } ?: TrenchesSortMode.DEFAULT
        _categoryFilters.update { current ->
            current + (
                cat to CategoryFilterState(
                    selectedLaunchpads = launchpads,
                    searchQuery = preset.searchQuery,
                    excludeKeywords = preset.excludeKeywords,
                    minMcapUsd = preset.minMcapUsd,
                    maxMcapUsd = preset.maxMcapUsd,
                    minVolumeSol = preset.minVolumeSol,
                    maxVolumeSol = preset.maxVolumeSol,
                    minLiquidityUsd = preset.minLiquidityUsd,
                    minHolders = preset.minHolders,
                    maxTopHoldersPct = preset.maxTopHoldersPct,
                    minCurvePct = preset.minCurvePct,
                    maxCurvePct = preset.maxCurvePct,
                    maxAgeMinutes = preset.maxAgeMinutes,
                    minTxns = preset.minTxns,
                    requireTwitter = preset.requireTwitter,
                    requireWebsite = preset.requireWebsite,
                    requireTelegram = preset.requireTelegram,
                    requireAnySocial = preset.requireAnySocial,
                    requireSafeAudit = preset.requireSafeAudit,
                    sortMode = sort
                )
            )
        }
        emitToast("Zastosowano preset: ${preset.name}")
    }

    fun deleteFilterPreset(id: Long) {
        viewModelScope.launch { repository.deleteFilterPreset(id) }
    }

    fun updateDatabaseParams(transform: (DatabaseQueryParams) -> DatabaseQueryParams) {
        _dbParams.update(transform)
    }

    fun triggerDeepSync() {
        viewModelScope.launch {
            repository.syncDeepIndex(manual = true)
        }
    }

    fun togglePause() {
        repository.togglePause()
    }

    fun quickBuy(token: TokenEntity) {
        val amount = walletState.value.quickBuySol
        executeBuy(token, amount)
    }

    fun executeBuy(token: TokenEntity, solAmount: Double) {
        viewModelScope.launch {
            when (val res = repository.executePaperBuy(token, solAmount)) {
                is TradeExecutionResult.Success -> {
                    emitToast("Kupiono ${token.symbol} za ${String.format("%.3f", res.fill.solAmount)} SOL")
                }
                is TradeExecutionResult.Error -> {
                    emitToast(res.message)
                }
            }
        }
    }

    fun executeSell(mint: String, tokenAmount: Double, sellAll: Boolean = false) {
        viewModelScope.launch {
            when (val res = repository.executePaperSell(mint, tokenAmount, sellAllFlag = sellAll)) {
                is TradeExecutionResult.Success -> {
                    val sign = if (res.fill.realizedPnlSol >= 0.0) "+" else ""
                    emitToast(
                        "Sprzedano ${res.fill.symbol}: ${String.format("%.4f", res.fill.solAmount)} SOL ($sign${String.format("%.1f", res.fill.roiPercent)}%)"
                    )
                    if (res.shouldShowClip) {
                        _activeClipFill.value = res.fill
                    }
                }
                is TradeExecutionResult.Error -> {
                    emitToast(res.message)
                }
            }
        }
    }

    fun executeSellPercent(position: PositionEntity, percent: Double) {
        val isFull = percent >= 99.9
        val amt = if (isFull) position.tokenAmount else position.tokenAmount * (percent / 100.0)
        executeSell(position.mint, amt, sellAll = isFull)
    }

    fun replayTradeClip(fill: TradeFillEntity) {
        _activeClipFill.value = fill
    }

    fun dismissTradeClip() {
        _activeClipFill.value = null
    }

    fun topUpWallet() {
        viewModelScope.launch {
            repository.topUpWallet(10.0)
            emitToast("Doladowano portfel +10.0 SOL")
        }
    }

    fun resetWallet() {
        viewModelScope.launch {
            repository.resetWallet(10.0)
            emitToast("Portfel zresetowany do 10.0 SOL")
        }
    }

    fun setQuickBuySol(amount: Double) {
        viewModelScope.launch { repository.updateQuickBuySol(amount) }
    }

    fun setPriorityFeeSol(fee: Double) {
        viewModelScope.launch { repository.updatePriorityFeeSol(fee) }
    }

    fun setClipSettings(autoPlay: Boolean? = null, sfxEnabled: Boolean? = null) {
        viewModelScope.launch { repository.updateClipSettings(autoPlay, sfxEnabled) }
    }

    fun toggleDisplayCurrency() {
        val next = if (displayCurrency.value == DisplayCurrency.SOL) DisplayCurrency.USD else DisplayCurrency.SOL
        setDisplayCurrency(next)
    }

    fun setDisplayCurrency(currency: DisplayCurrency) {
        viewModelScope.launch {
            repository.updateDisplayCurrency(currency)
            emitToast("Widok waluty: ${currency.label}")
        }
    }

    fun executeAssetSwap(fromAssetId: String, toAssetId: String, inputAmount: Double, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.executeAssetSwap(fromAssetId, toAssetId, inputAmount)) {
                is SwapExecutionResult.Success -> {
                    emitToast(res.summary)
                    onComplete(true)
                }
                is SwapExecutionResult.Error -> {
                    emitToast(res.message)
                    onComplete(false)
                }
            }
        }
    }

    // --- AUTH & ADMIN ACTIONS ---

    fun clearAuthFeedback() {
        _authError.value = null
        _lastAccessRequestResult.value = null
    }

    fun enterSimulatorMode(mode: TradingSimulatorMode) {
        if (mode.isAvailable) {
            _selectedSimulatorMode.value = mode
            _selectedTab.value = AppTab.TRENCHES
            _scrollResetCounter.update { it + 1 }
        }
    }

    fun returnToModeSelector() {
        _selectedSimulatorMode.value = null
    }

    fun claimFirstRunAdmin(username: String, email: String, password: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val res = repository.claimFirstRunAdmin(username, email, password)) {
                is AuthActionResult.Success -> {
                    _selectedSimulatorMode.value = null
                    emitToast(res.message)
                }
                is AuthActionResult.Error -> {
                    _authError.value = res.message
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val res = repository.login(identifier, password)) {
                is AuthActionResult.Success -> {
                    _selectedSimulatorMode.value = null
                    if (!res.account.isAdmin && _selectedTab.value == AppTab.DATABASE) {
                        _selectedTab.value = AppTab.TRENCHES
                    }
                    emitToast(res.message)
                }
                is AuthActionResult.Error -> {
                    _authError.value = res.message
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _selectedSimulatorMode.value = null
            _selectedTab.value = AppTab.TRENCHES
            _authError.value = null
            emitToast("Wylogowano z Bravexo Terminal")
        }
    }

    fun submitAccessRequest(requestedUsername: String, email: String, note: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val res = repository.submitAccessRequest(requestedUsername, email, note)
            if (res.success) {
                _lastAccessRequestResult.value = res
            } else {
                _authError.value = res.message
            }
            _isAuthBusy.value = false
        }
    }

    fun adminCreateAccount(
        username: String,
        email: String,
        password: String,
        role: AccountRole,
        approveRequestId: Long? = null
    ) {
        viewModelScope.launch {
            when (val res = repository.adminCreateAccount(username, email, password, role, approveRequestId)) {
                is AuthActionResult.Success -> emitToast(res.message)
                is AuthActionResult.Error -> emitToast(res.message)
            }
        }
    }

    fun addManualCallout(token: TokenEntity, note: String) {
        viewModelScope.launch {
            repository.addManualCallout(token, note)
            emitToast("Zapisano callout dla ${token.symbol}")
        }
    }

    fun deleteCallout(id: Long) {
        viewModelScope.launch { repository.deleteCallout(id) }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarUri: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio, avatarUri)
            emitToast("Zapisano profil tradera")
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun computeAgeBounds(ageFilter: DatabaseAgeFilter): Pair<Long?, Long?> {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        return when (ageFilter) {
            DatabaseAgeFilter.ALL -> null to null
            DatabaseAgeFilter.OG_10M -> (now - 300L * dayMs) to null
            DatabaseAgeFilter.VET_6M -> (now - 180L * dayMs) to null
            DatabaseAgeFilter.MONTH_1M -> (now - 30L * dayMs) to null
            DatabaseAgeFilter.FRESH_24H -> null to (now - dayMs)
        }
    }

    override fun onCleared() {
        repository.shutdown()
        super.onCleared()
    }
}
