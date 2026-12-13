package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.BravexoRepository
import com.example.data.repository.TradeExecutionResult
import com.example.domain.model.AppTab
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.ChartStyle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ChartValueMode
import com.example.domain.model.DatabaseAgeFilter
import com.example.domain.model.DatabaseSortMode
import com.example.domain.model.DatabaseStatusFilter
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.domain.model.TrenchesCategory
import com.example.domain.model.WsConnectionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DatabaseQueryParams(
    val searchQuery: String = "",
    val ageFilter: DatabaseAgeFilter = DatabaseAgeFilter.ALL,
    val statusFilter: DatabaseStatusFilter = DatabaseStatusFilter.ALL,
    val sortMode: DatabaseSortMode = DatabaseSortMode.MCAP,
    val page: Int = 0,
    val pageSize: Int = 25
)

@OptIn(ExperimentalCoroutinesApi::class)
class BravexoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = BravexoDatabase.getInstance(application)
    private val repository = BravexoRepository(database)

    // Navigation & scroll-to-top trigger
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
        source.filter { tok ->
            val q = f.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                tok.name.contains(q, ignoreCase = true) ||
                tok.symbol.contains(q, ignoreCase = true) ||
                tok.mint.contains(q, ignoreCase = true)
            val matchesMinMc = f.minMcapUsd == null || tok.marketCapUsd >= f.minMcapUsd
            val matchesMaxMc = f.maxMcapUsd == null || tok.marketCapUsd <= f.maxMcapUsd
            val matchesVol = f.minVolumeSol == null || tok.volumeSol >= f.minVolumeSol
            matchesQuery && matchesMinMc && matchesMaxMc && matchesVol
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiskMomentumMetrics())

    // Portfolio KPI summary
    val unrealizedPnlSol: StateFlow<Double> = combine(positions, tokensByMint) { posList, tokMap ->
        posList.sumOf { pos ->
            val livePrice = tokMap[pos.mint]?.priceSol ?: pos.avgEntryPriceSol
            (pos.tokenAmount * livePrice) - pos.totalCostSol
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPortfolioValueSol: StateFlow<Double> = combine(walletState, positions, tokensByMint) { wallet, posList, tokMap ->
        val posVal = posList.sumOf { pos ->
            val livePrice = tokMap[pos.mint]?.priceSol ?: pos.avgEntryPriceSol
            pos.tokenAmount * livePrice
        }
        wallet.solBalance + posVal
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10.0)

    init {
        repository.startServices()
        // Auto-select first available live token if user enters Analyzer before picking one
        viewModelScope.launch {
            recentTokens.collect { tokens ->
                if (_selectedMint.value == null && tokens.isNotEmpty()) {
                    val first = tokens.first()
                    _selectedMint.value = first.mint
                    repository.selectAnalyzerToken(first.mint, _chartTimeframe.value)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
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

    fun saveCurrentCategoryPreset(name: String) {
        if (name.isBlank()) return
        val cat = _trenchesCategory.value
        val f = _categoryFilters.value[cat] ?: CategoryFilterState()
        viewModelScope.launch {
            repository.saveFilterPreset(
                name = name,
                category = cat.key,
                searchQuery = f.searchQuery,
                minMcapUsd = f.minMcapUsd,
                maxMcapUsd = f.maxMcapUsd,
                minVolumeSol = f.minVolumeSol
            )
            emitToast("Zapisano preset: $name")
        }
    }

    fun applyFilterPreset(preset: FilterPresetEntity) {
        val cat = TrenchesCategory.entries.firstOrNull { it.key == preset.category } ?: _trenchesCategory.value
        _trenchesCategory.value = cat
        _categoryFilters.update { current ->
            current + (
                cat to CategoryFilterState(
                    searchQuery = preset.searchQuery,
                    minMcapUsd = preset.minMcapUsd,
                    maxMcapUsd = preset.maxMcapUsd,
                    minVolumeSol = preset.minVolumeSol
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
