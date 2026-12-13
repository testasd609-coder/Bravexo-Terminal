package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BravexoDatabase
import com.example.data.local.dao.DatabaseStatsSnapshot
import android.util.Log
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.AuthAccountEntity
import com.example.data.local.entity.CalloutEntity
import com.example.data.local.entity.FilterPresetEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.ProfileEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.data.remote.CloudAccessRequest
import com.example.data.remote.CloudAccessRequestOutcome
import com.example.data.remote.CloudAuthRepository
import com.example.data.remote.CloudLeaderboardEntry
import com.example.data.remote.CloudTerminalAccount
import com.example.data.repository.BravexoRepository
import com.example.data.repository.ProfileUpdateOutcome
import com.example.data.repository.SwapExecutionResult
import com.example.data.repository.TradeExecutionResult
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageState
import com.example.util.RegionLanguageManager
import com.example.util.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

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
    private val servicesStarted = AtomicBoolean(false)
    @Volatile
    private var repositoryInitialized = false

    // Lazy DB & Repository: zero Room reflection / DAO / Flow overhead on MainActivity Frame 1
    private val database: BravexoDatabase by lazy { BravexoDatabase.getInstance(application) }
    private val repository: BravexoRepository by lazy {
        repositoryInitialized = true
        BravexoRepository(database)
    }
    private val cloudAuthRepository = CloudAuthRepository(application)
    private val regionLanguageManager = RegionLanguageManager(application)
    val languageState: StateFlow<LanguageState> = regionLanguageManager.state

    // Navigation & scroll-to-top trigger
    private val _selectedSimulatorMode = MutableStateFlow<TradingSimulatorMode?>(null)
    val selectedSimulatorMode: StateFlow<TradingSimulatorMode?> = _selectedSimulatorMode.asStateFlow()

    // Read-only Guest Preview Mode state
    private val _isGuestMode = MutableStateFlow(false)
    val isGuestMode: StateFlow<Boolean> = _isGuestMode.asStateFlow()

    private val _guestDisclaimerAccepted = MutableStateFlow(false)
    val guestDisclaimerAccepted: StateFlow<Boolean> = _guestDisclaimerAccepted.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.TRENCHES)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _scrollResetCounter = MutableStateFlow(0)
    val scrollResetCounter: StateFlow<Int> = _scrollResetCounter.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // Trade clip modal overlay (triggered on closing trade or replay from history)
    private val _activeClipFill = MutableStateFlow<TradeFillEntity?>(null)
    val activeClipFill: StateFlow<TradeFillEntity?> = _activeClipFill.asStateFlow()

    // Core live streams (lazy so Frame 1 never instantiates Room/Repository)
    val solPriceUsd: StateFlow<Double> by lazy { repository.solPriceUsd }
    val wsConnectionState: StateFlow<WsConnectionState> by lazy { repository.wsConnectionState }
    val isPaused: StateFlow<Boolean> by lazy { repository.isPaused }
    val isDeepSyncing: StateFlow<Boolean> by lazy { repository.isDeepSyncing }
    val lastSyncStatus: StateFlow<String> by lazy { repository.lastSyncStatus }

    val walletState: StateFlow<WalletStateEntity> by lazy {
        repository.walletState.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), WalletStateEntity()
        )
    }
    val displayCurrency: StateFlow<DisplayCurrency> by lazy {
        walletState
            .map { DisplayCurrency.fromKey(it.displayCurrency) }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DisplayCurrency.SOL)
    }

    // Global Cloud Auth & Role streams (Firebase Auth + Firestore) initialized off the main thread
    val googleUser: StateFlow<FirebaseUser?> = flow {
        val auth = Firebase.auth
        emit(auth.currentUser)
        emitAll(auth.authStateFlow())
    }
        .flowOn(Dispatchers.IO)
        .distinctUntilChanged { old, new -> old?.uid == new?.uid && old?.email == new?.email }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isCloudAdmin = MutableStateFlow(false)
    val isCloudAdmin: StateFlow<Boolean> = _isCloudAdmin.asStateFlow()

    private val _activeCloudAccount = MutableStateFlow<CloudTerminalAccount?>(null)
    val activeAccount: StateFlow<AuthAccountEntity?> = _activeCloudAccount
        .map { it?.toLocalEntity(active = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isAdmin: StateFlow<Boolean> = combine(_activeCloudAccount, _isCloudAdmin, _isGuestMode) { acc, cloudAdmin, guest ->
        !guest && cloudAdmin && acc?.role.equals("ADMIN", ignoreCase = true)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val cloudAccounts: StateFlow<List<CloudTerminalAccount>> = combine(googleUser, _isCloudAdmin) { user, cloudAdmin ->
        user?.uid?.takeIf { cloudAdmin && it.isNotBlank() }
    }
        .distinctUntilChanged()
        .flatMapLatest { adminUid ->
            if (adminUid == null) {
                flowOf(emptyList())
            } else {
                cloudAuthRepository.observeAllAccountsForAdmin()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w("BravexoVM", "Error observing cloud accounts", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAccounts: StateFlow<List<AuthAccountEntity>> = cloudAccounts
        .map { list -> list.map { it.toLocalEntity(active = false) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudAccessRequests: StateFlow<List<CloudAccessRequest>> = combine(googleUser, _isCloudAdmin) { user, cloudAdmin ->
        val uid = user?.uid?.takeIf { it.isNotBlank() }
        if (uid == null) null else (uid to cloudAdmin)
    }
        .distinctUntilChanged()
        .flatMapLatest { pair ->
            if (pair == null) {
                flowOf(emptyList())
            } else {
                cloudAuthRepository.observeAccessRequests(isAdmin = pair.second)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w("BravexoVM", "Error observing cloud access requests", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingAccessRequestsCount: StateFlow<Int> = cloudAccessRequests
        .map { list -> list.count { it.status.equals("PENDING", ignoreCase = true) } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val leaderboardEntries: StateFlow<List<CloudLeaderboardEntry>> = googleUser
        .map { it?.uid?.takeIf { uid -> uid.isNotBlank() } }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(emptyList())
            } else {
                cloudAuthRepository.observeGlobalLeaderboard()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w("BravexoVM", "Error observing global leaderboard", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _lastCloudAccessRequestResult = MutableStateFlow<CloudAccessRequestOutcome?>(null)
    val lastCloudAccessRequestResult: StateFlow<CloudAccessRequestOutcome?> = _lastCloudAccessRequestResult.asStateFlow()

    val positions: StateFlow<List<PositionEntity>> by lazy {
        repository.positions.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val allFills: StateFlow<List<TradeFillEntity>> by lazy {
        repository.allFills.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val callouts: StateFlow<List<CalloutEntity>> by lazy {
        repository.callouts.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val filterPresets: StateFlow<List<FilterPresetEntity>> by lazy {
        repository.filterPresets.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val actionLogs: StateFlow<List<ActionLogEntity>> by lazy {
        repository.actionLogs.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val profile: StateFlow<ProfileEntity> by lazy {
        repository.profile.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileEntity()
        )
    }

    val recentTokens: StateFlow<List<TokenEntity>> by lazy {
        repository.recentTokens.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    }
    val tokensByMint: StateFlow<Map<String, TokenEntity>> by lazy {
        recentTokens
            .map { list -> list.associateBy { it.mint } }
            .flowOn(Dispatchers.Default)
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    }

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

    private val rawNewPairs: StateFlow<List<TokenEntity>> by lazy {
        repository.newPairs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }
    private val rawAlmostBonded: StateFlow<List<TokenEntity>> by lazy {
        repository.almostBonded.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }
    private val rawMigrated: StateFlow<List<TokenEntity>> by lazy {
        repository.migratedTokens.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    // Live token counts per launchpad for the active Trenches category
    val launchpadCounts: StateFlow<Map<String, Int>> by lazy {
        combine(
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
    }

    // Pro Pump.fun / Axiom filter & sort pipeline running on Dispatchers.Default for silky-smooth UI
    val filteredTrenchesTokens: StateFlow<List<TokenEntity>> by lazy {
        combine(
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
    }

    // --- DATABASE ---
    private val _dbParams = MutableStateFlow(DatabaseQueryParams())
    val dbParams: StateFlow<DatabaseQueryParams> = _dbParams.asStateFlow()

    val databaseStats: StateFlow<DatabaseStatsSnapshot> by lazy {
        repository.observeDatabaseStats().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DatabaseStatsSnapshot(0, 0, 0, 0, 0, 0)
        )
    }

    val databasePageTokens: StateFlow<List<TokenEntity>> by lazy {
        _dbParams.flatMapLatest { params ->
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
    }

    val databaseTotalMatches: StateFlow<Int> by lazy {
        _dbParams.flatMapLatest { params ->
            val (maxCreated, minCreated) = computeAgeBounds(params.ageFilter)
            repository.observeDatabaseCount(
                query = params.searchQuery.trim(),
                statusFilter = params.statusFilter.key,
                launchpadFilter = params.launchpadFilter.key,
                maxCreatedAt = maxCreated,
                minCreatedAt = minCreated
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    }

    // --- ANALYZER ---
    private val _selectedMint = MutableStateFlow<String?>(null)
    val selectedMint: StateFlow<String?> = _selectedMint.asStateFlow()

    private val _chartTimeframe = MutableStateFlow(ChartTimeframe.M1)
    val chartTimeframe: StateFlow<ChartTimeframe> = _chartTimeframe.asStateFlow()

    private val _chartStyle = MutableStateFlow(ChartStyle.CANDLES)
    val chartStyle: StateFlow<ChartStyle> = _chartStyle.asStateFlow()

    private val _chartValueMode = MutableStateFlow(ChartValueMode.MCAP_USD)
    val chartValueMode: StateFlow<ChartValueMode> = _chartValueMode.asStateFlow()

    val activeToken: StateFlow<TokenEntity?> by lazy {
        _selectedMint.flatMapLatest { mint ->
            if (mint.isNullOrBlank()) flowOf(null) else repository.observeToken(mint)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    val activePosition: StateFlow<PositionEntity?> by lazy {
        _selectedMint.flatMapLatest { mint ->
            if (mint.isNullOrBlank()) flowOf(null) else repository.observePositionForMint(mint)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    val activeMintUserFills: StateFlow<List<TradeFillEntity>> by lazy {
        _selectedMint.flatMapLatest { mint ->
            if (mint.isNullOrBlank()) flowOf(emptyList()) else repository.observeFillsForMint(mint)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val activeMintCandles: StateFlow<List<OhlcvCandle>> by lazy { repository.activeMintCandles }
    val activeMintLiveTrades: StateFlow<List<LiveMarketTrade>> by lazy { repository.activeMintLiveTrades }
    val isLoadingChart: StateFlow<Boolean> by lazy { repository.isLoadingChart }

    val riskMomentumMetrics: StateFlow<RiskMomentumMetrics> by lazy {
        combine(
            activeToken,
            activeMintLiveTrades
        ) { tok, trades ->
            repository.computeRiskMomentum(tok, trades)
        }
            .flowOn(Dispatchers.Default)
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiskMomentumMetrics())
    }

    // Portfolio KPI summary
    val unrealizedPnlSol: StateFlow<Double> by lazy {
        combine(positions, tokensByMint) { posList, tokMap ->
            posList.sumOf { pos ->
                val livePrice = tokMap[pos.mint]?.priceSol ?: pos.avgEntryPriceSol
                (pos.tokenAmount * livePrice) - pos.totalCostSol
            }
        }
            .flowOn(Dispatchers.Default)
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    }

    val totalPortfolioValueSol: StateFlow<Double> by lazy {
        combine(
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
    }

    // Live swappable assets (SOL, USDC, and held positions + top live tokens)
    val swapAssetOptions: StateFlow<List<SwapAssetOption>> by lazy {
        combine(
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
    }

    init {
        // Auto-select an initial analyzer token once the user enters the terminal (authenticated or guest preview)
        viewModelScope.launch {
            combine(_activeCloudAccount, _isGuestMode) { acc, guest -> acc != null || guest }
                .distinctUntilChanged()
                .flatMapLatest { active -> if (!active) flowOf(emptyList()) else recentTokens }
                .collect { tokens ->
                    if (_selectedMint.value == null && tokens.isNotEmpty()) {
                        val first = tokens.first()
                        _selectedMint.value = first.mint
                        repository.selectAnalyzerToken(first.mint, _chartTimeframe.value)
                    }
                }
        }
        viewModelScope.launch {
            googleUser.collect { user ->
                if (user == null) {
                    _isCloudAdmin.value = false
                    _activeCloudAccount.value = null
                    if (!_isGuestMode.value) {
                        _selectedSimulatorMode.value = null
                        _selectedTab.value = AppTab.TRENCHES
                    }
                } else {
                    refreshCloudAdminStatus()
                }
            }
        }
        viewModelScope.launch {
            isAdmin.collect { admin ->
                if (!admin && (_selectedTab.value == AppTab.DATABASE || _selectedTab.value == AppTab.ADMIN)) {
                    _selectedTab.value = AppTab.TRENCHES
                }
            }
        }
    }

    /**
     * Triggered by MainActivity once its first Compose frame commits, so background SQLite,
     * OkHttp, WebSocket, and Deep Indexer startup NEVER competes with SurfaceSyncGroup.
     */
    fun onFirstFrameCommitted() {
        if (!servicesStarted.compareAndSet(false, true)) return
        regionLanguageManager.scanRegionAsync(viewModelScope)
        viewModelScope.launch(Dispatchers.IO) {
            repository.startServices()
        }
    }

    fun selectLanguage(language: AppLanguage) {
        regionLanguageManager.selectLanguage(language, viewModelScope)
        val strings = regionLanguageManager.currentStrings()
        emitToast("${strings.toastLanguageChanged}: ${language.nativeLabel}")
    }

    fun rescanRegionLanguage() {
        regionLanguageManager.scanRegionAsync(viewModelScope)
    }

    private fun blockIfGuestReadOnly(): Boolean {
        if (!_isGuestMode.value) return false
        emitToast(regionLanguageManager.currentStrings().toastGuestReadOnlyBlocked)
        return true
    }

    fun enterGuestPreview() {
        _isGuestMode.value = true
        _guestDisclaimerAccepted.value = false
        _activeCloudAccount.value = null
        _selectedSimulatorMode.value = TradingSimulatorMode.MEMECOIN_PUMPFUN
        _selectedTab.value = AppTab.TRENCHES
        _scrollResetCounter.update { it + 1 }
    }

    fun acknowledgeGuestDisclaimer() {
        _guestDisclaimerAccepted.value = true
    }

    fun exitGuestToAuthGate() {
        _isGuestMode.value = false
        _guestDisclaimerAccepted.value = false
        _activeCloudAccount.value = null
        _selectedSimulatorMode.value = null
        _selectedTab.value = AppTab.TRENCHES
        _authError.value = null
    }

    fun exitGuestAfterGoogleSignIn() {
        _isGuestMode.value = false
        _guestDisclaimerAccepted.value = false
        _activeCloudAccount.value = null
        _selectedSimulatorMode.value = null
        _selectedTab.value = AppTab.TRENCHES
        _authError.value = null
        refreshCloudAdminStatus()
    }

    fun selectTab(tab: AppTab) {
        val strings = regionLanguageManager.currentStrings()
        if (tab == AppTab.DATABASE && !isAdmin.value) {
            emitToast(strings.toastAdminOnlyDb)
            return
        }
        if (tab == AppTab.ADMIN && !isAdmin.value) {
            emitToast(strings.toastAdminOnlyPanel)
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
        if (blockIfGuestReadOnly()) return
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
        if (blockIfGuestReadOnly()) return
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
        if (blockIfGuestReadOnly()) return
        val amount = walletState.value.quickBuySol
        executeBuy(token, amount)
    }

    fun executeBuy(token: TokenEntity, solAmount: Double) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch {
            when (val res = repository.executePaperBuy(token, solAmount)) {
                is TradeExecutionResult.Success -> {
                    emitToast("Kupiono ${token.symbol} za ${String.format("%.3f", res.fill.solAmount)} SOL")
                    syncCurrentUserLeaderboard()
                }
                is TradeExecutionResult.Error -> {
                    emitToast(res.message)
                }
            }
        }
    }

    fun executeSell(mint: String, tokenAmount: Double, sellAll: Boolean = false) {
        if (blockIfGuestReadOnly()) return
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
                    syncCurrentUserLeaderboard()
                }
                is TradeExecutionResult.Error -> {
                    emitToast(res.message)
                }
            }
        }
    }

    fun executeSellPercent(position: PositionEntity, percent: Double) {
        if (blockIfGuestReadOnly()) return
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
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch {
            repository.topUpWallet(10.0)
            emitToast(regionLanguageManager.currentStrings().toastTopUp)
            syncCurrentUserLeaderboard()
        }
    }

    fun resetWallet() {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch {
            repository.resetWallet(10.0)
            emitToast(regionLanguageManager.currentStrings().toastResetWallet)
            syncCurrentUserLeaderboard()
        }
    }

    fun setQuickBuySol(amount: Double) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch { repository.updateQuickBuySol(amount) }
    }

    fun setPriorityFeeSol(fee: Double) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch { repository.updatePriorityFeeSol(fee) }
    }

    fun setClipSettings(autoPlay: Boolean? = null, sfxEnabled: Boolean? = null) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch { repository.updateClipSettings(autoPlay, sfxEnabled) }
    }

    fun toggleDisplayCurrency() {
        val next = if (displayCurrency.value == DisplayCurrency.SOL) DisplayCurrency.USD else DisplayCurrency.SOL
        setDisplayCurrency(next)
    }

    fun setDisplayCurrency(currency: DisplayCurrency) {
        viewModelScope.launch {
            repository.updateDisplayCurrency(currency)
            emitToast("${regionLanguageManager.currentStrings().walletViewPrefix}: ${currency.label}")
        }
    }

    fun executeAssetSwap(fromAssetId: String, toAssetId: String, inputAmount: Double, onComplete: (Boolean) -> Unit = {}) {
        if (blockIfGuestReadOnly()) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            when (val res = repository.executeAssetSwap(fromAssetId, toAssetId, inputAmount)) {
                is SwapExecutionResult.Success -> {
                    emitToast(res.summary)
                    syncCurrentUserLeaderboard()
                    onComplete(true)
                }
                is SwapExecutionResult.Error -> {
                    emitToast(res.message)
                    onComplete(false)
                }
            }
        }
    }

    // --- GLOBAL CLOUD AUTH & ADMIN ACTIONS ---

    fun clearAuthFeedback() {
        _authError.value = null
        _lastCloudAccessRequestResult.value = null
    }

    fun refreshCloudAdminStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            delay(200L)
            val admin = cloudAuthRepository.checkIsCloudAdmin()
            _isCloudAdmin.value = admin
            if (admin) {
                cloudAuthRepository.ensureAdminCloudProfile()
            }
        }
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

    private suspend fun syncIdentityForAccount(account: CloudTerminalAccount): ProfileEntity {
        val cloudProfile = cloudAuthRepository.fetchUserProfileFromCloud()
        val synced = repository.syncProfileWithAccount(
            accountUsername = account.username,
            cloudDisplayName = cloudProfile?.displayName,
            cloudHandle = cloudProfile?.handle,
            cloudBio = cloudProfile?.bio,
            cloudXp = cloudProfile?.xp,
            cloudLastHandleChangeMillis = cloudProfile?.lastHandleChangeMillis
        )
        val w = walletState.value
        cloudAuthRepository.syncUserProfileToCloud(
            displayName = synced.displayName,
            handle = synced.handle,
            bio = synced.bio,
            displayCurrency = w.displayCurrency,
            solBalance = w.solBalance,
            usdcBalance = w.usdcBalance,
            xp = synced.xp,
            lastHandleChangeMillis = synced.lastHandleChangeMillis
        )
        return synced
    }

    fun quickEnterAsVerifiedAdmin() {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val outcome = cloudAuthRepository.signInAsVerifiedCloudAdmin()
            if (outcome.success && outcome.account != null) {
                _isCloudAdmin.value = true
                _activeCloudAccount.value = outcome.account
                _selectedSimulatorMode.value = null
                syncIdentityForAccount(outcome.account)
                emitToast(outcome.message)
                syncCurrentUserLeaderboard()
            } else {
                _authError.value = outcome.message
            }
            _isAuthBusy.value = false
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val outcome = cloudAuthRepository.loginWithCredentials(identifier, password)
            if (outcome.success && outcome.account != null) {
                val adminNow = cloudAuthRepository.checkIsCloudAdmin()
                _isCloudAdmin.value = adminNow
                _activeCloudAccount.value = outcome.account
                _selectedSimulatorMode.value = null
                if (!(adminNow && outcome.account.role.equals("ADMIN", ignoreCase = true)) &&
                    (_selectedTab.value == AppTab.DATABASE || _selectedTab.value == AppTab.ADMIN)
                ) {
                    _selectedTab.value = AppTab.TRENCHES
                }
                syncIdentityForAccount(outcome.account)
                emitToast(outcome.message)
                syncCurrentUserLeaderboard()
            } else {
                _authError.value = outcome.message
            }
            _isAuthBusy.value = false
        }
    }

    fun onSignedOutCleanup() {
        _isGuestMode.value = false
        _guestDisclaimerAccepted.value = false
        _activeCloudAccount.value = null
        _isCloudAdmin.value = false
        _selectedSimulatorMode.value = null
        _selectedTab.value = AppTab.TRENCHES
        _authError.value = null
        _lastCloudAccessRequestResult.value = null
        emitToast(regionLanguageManager.currentStrings().toastSignedOut)
    }

    fun submitAccessRequest(requestedUsername: String, email: String, note: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val res = cloudAuthRepository.submitGlobalAccessRequest(requestedUsername, email, note)
            if (res.success) {
                _lastCloudAccessRequestResult.value = res
                emitToast("Wniosek wyslano globalnie do panelu Bravexo")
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
        approveRequest: CloudAccessRequest? = null
    ) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminCreateGlobalAccount(
                username = username,
                email = email,
                password = password,
                role = role,
                approveRequest = approveRequest
            )
            res.fold(
                onSuccess = { msg -> emitToast(msg) },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Nie udalo sie zapisac konta w chmurze") }
            )
        }
    }

    fun adminSetPrimaryPassword(newPassword: String) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminSetPrimaryAdminPassword(newPassword)
            res.fold(
                onSuccess = { emitToast("Zaktualizowano globalne haslo brvterminal_admin") },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Blad zapisu hasla") }
            )
        }
    }

    fun adminRejectAccessRequest(request: CloudAccessRequest) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminRejectAccessRequest(request.id)
            res.fold(
                onSuccess = { msg -> emitToast("$msg (${request.requestedUsername})") },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Nie udalo sie odrzucic wniosku") }
            )
        }
    }

    fun adminDeleteAccessRequest(request: CloudAccessRequest) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminDeleteAccessRequest(request.id)
            res.fold(
                onSuccess = { msg -> emitToast(msg) },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Nie udalo sie usunac wniosku") }
            )
        }
    }

    fun adminDeleteAccount(account: CloudTerminalAccount) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminDeleteGlobalAccount(account)
            res.fold(
                onSuccess = { msg -> emitToast(msg) },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Nie udalo sie usunac konta") }
            )
        }
    }

    fun adminChangeAccountRole(account: CloudTerminalAccount, newRole: AccountRole) {
        viewModelScope.launch {
            val res = cloudAuthRepository.adminUpdateAccountRole(account, newRole)
            res.fold(
                onSuccess = { msg -> emitToast(msg) },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Nie udalo sie zmienic roli") }
            )
        }
    }

    fun syncCurrentUserLeaderboard(showToast: Boolean = false) {
        if (_isGuestMode.value) {
            if (showToast) emitToast(regionLanguageManager.currentStrings().toastGuestReadOnlyBlocked)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (googleUser.value == null) return@launch
            delay(250L)
            val w = walletState.value
            val p = profile.value
            val acc = _activeCloudAccount.value
            val solUsd = solPriceUsd.value.takeIf { it > 0.0 } ?: 180.0
            val posList = positions.value
            val tokMap = tokensByMint.value
            val fills = allFills.value

            val unrealized = posList.sumOf { pos ->
                val livePrice = tokMap[pos.mint]?.priceSol?.takeIf { it > 0.0 } ?: pos.avgEntryPriceSol
                (pos.tokenAmount * livePrice) - pos.totalCostSol
            }
            val posValueSol = posList.sumOf { pos ->
                val livePrice = tokMap[pos.mint]?.priceSol?.takeIf { it > 0.0 } ?: pos.avgEntryPriceSol
                pos.tokenAmount * livePrice
            }
            val totalPortfolioSol = w.solBalance + (w.usdcBalance / solUsd) + posValueSol
            val totalPnlSol = w.realizedPnlSol + unrealized
            val totalPnlUsd = totalPnlSol * solUsd
            val closedSells = fills.filter { it.side == "SELL" }
            val wins = closedSells.count { it.realizedPnlSol > 0.0 }
            val winRate = if (closedSells.isNotEmpty()) (wins.toDouble() / closedSells.size.toDouble()) * 100.0 else 0.0

            val username = acc?.username?.ifBlank { p.displayName } ?: p.displayName
            val effectiveDisplayName = if (p.displayName.equals("Bravexo Trader", ignoreCase = true) && !acc?.username.isNullOrBlank()) {
                acc!!.username
            } else {
                p.displayName
            }
            val effectiveHandle = if ((p.handle.equals("@bravexo_trader", ignoreCase = true) || p.handle.equals("@bravexo", ignoreCase = true)) && !acc?.username.isNullOrBlank()) {
                "@${acc!!.username.lowercase().replace(Regex("[^a-z0-9._-]"), "")}"
            } else {
                p.handle
            }
            val res = cloudAuthRepository.syncLeaderboardStats(
                username = username,
                displayName = effectiveDisplayName,
                handle = effectiveHandle,
                realizedPnlSol = w.realizedPnlSol,
                totalPnlSol = totalPnlSol,
                totalPnlUsd = totalPnlUsd,
                winRatePercent = winRate,
                closedTrades = closedSells.size,
                totalPortfolioSol = totalPortfolioSol
            )
            if (showToast) {
                val strings = regionLanguageManager.currentStrings()
                res.fold(
                    onSuccess = { emitToast(strings.toastLeaderboardSynced) },
                    onFailure = { emitToast(strings.toastLeaderboardSyncError) }
                )
            }
        }
    }

    fun addManualCallout(token: TokenEntity, note: String) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch {
            val strings = regionLanguageManager.currentStrings()
            val hasOpenPosition = positions.value.any { it.mint == token.mint && it.tokenAmount > 0.0 }
            val hasBuyFill = allFills.value.any { it.mint == token.mint && it.side == "BUY" }
            if (!hasOpenPosition && !hasBuyFill) {
                emitToast(strings.toastBuyRequiredForCallout)
                return@launch
            }
            repository.addManualCallout(token, note)
            emitToast("${strings.toastCalloutAdded} ${token.symbol}")
        }
    }

    fun deleteCallout(id: Long) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch { repository.deleteCallout(id) }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarUri: String) {
        if (blockIfGuestReadOnly()) return
        viewModelScope.launch {
            val strings = regionLanguageManager.currentStrings()
            when (val res = repository.updateProfile(displayName, handle, bio, avatarUri)) {
                is ProfileUpdateOutcome.Success -> {
                    val updated = res.profile
                    val w = walletState.value
                    cloudAuthRepository.syncUserProfileToCloud(
                        displayName = updated.displayName,
                        handle = updated.handle,
                        bio = updated.bio,
                        displayCurrency = w.displayCurrency,
                        solBalance = w.solBalance,
                        usdcBalance = w.usdcBalance,
                        xp = updated.xp,
                        lastHandleChangeMillis = updated.lastHandleChangeMillis
                    )
                    syncCurrentUserLeaderboard()
                    emitToast(strings.toastProfileSaved)
                }
                is ProfileUpdateOutcome.InvalidHandle -> {
                    emitToast(strings.toastHandleInvalid)
                }
                is ProfileUpdateOutcome.HandleCooldownActive -> {
                    val totalHours = ((res.remainingMillis + 3_599_999L) / 3_600_000L).coerceAtLeast(1L)
                    val days = totalHours / 24L
                    val hours = totalHours % 24L
                    emitToast("${strings.toastHandleCooldownBlocked} ${days}d ${hours}h")
                }
            }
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
        if (repositoryInitialized) {
            repository.shutdown()
        }
        super.onCleared()
    }
}
