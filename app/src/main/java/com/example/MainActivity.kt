package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppTab
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.TradingSimulatorMode
import com.example.ui.BravexoViewModel
import com.example.ui.components.BravexoAtmosphericBackground
import com.example.ui.components.BravexoIconBottomBar
import com.example.ui.components.BravexoTopHeader
import com.example.ui.components.TokenSwapDialog
import com.example.ui.components.TradeClipModalOverlay
import com.example.ui.components.VirtualWalletDialog
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.CalloutsScreen
import com.example.ui.screens.DatabaseScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TradingModeSelectorScreen
import com.example.ui.screens.TrenchesScreen
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BravexoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            BravexoTheme {
                BravexoTerminalApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BravexoTerminalApp(viewModel: BravexoViewModel) {
    // Auth & Role State
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val hasConfiguredAdmin by viewModel.hasConfiguredAdmin.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val accessRequests by viewModel.accessRequests.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val lastAccessRequestResult by viewModel.lastAccessRequestResult.collectAsStateWithLifecycle()

    // Core Terminal State
    val selectedSimulatorMode by viewModel.selectedSimulatorMode.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val scrollResetCounter by viewModel.scrollResetCounter.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val displayCurrency by viewModel.displayCurrency.collectAsStateWithLifecycle()
    val solPriceUsd by viewModel.solPriceUsd.collectAsStateWithLifecycle()
    val wsState by viewModel.wsConnectionState.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val isDeepSyncing by viewModel.isDeepSyncing.collectAsStateWithLifecycle()
    val lastSyncStatus by viewModel.lastSyncStatus.collectAsStateWithLifecycle()

    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val allFills by viewModel.allFills.collectAsStateWithLifecycle()
    val callouts by viewModel.callouts.collectAsStateWithLifecycle()
    val filterPresets by viewModel.filterPresets.collectAsStateWithLifecycle()
    val actionLogs by viewModel.actionLogs.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val recentTokens by viewModel.recentTokens.collectAsStateWithLifecycle()
    val tokensByMint by viewModel.tokensByMint.collectAsStateWithLifecycle()
    val swapAssetOptions by viewModel.swapAssetOptions.collectAsStateWithLifecycle()

    val trenchesCategory by viewModel.trenchesCategory.collectAsStateWithLifecycle()
    val categoryFilters by viewModel.categoryFilters.collectAsStateWithLifecycle()
    val trenchesTokens by viewModel.filteredTrenchesTokens.collectAsStateWithLifecycle()
    val launchpadCounts by viewModel.launchpadCounts.collectAsStateWithLifecycle()

    val dbStats by viewModel.databaseStats.collectAsStateWithLifecycle()
    val dbParams by viewModel.dbParams.collectAsStateWithLifecycle()
    val dbTokens by viewModel.databasePageTokens.collectAsStateWithLifecycle()
    val dbTotalMatches by viewModel.databaseTotalMatches.collectAsStateWithLifecycle()

    val activeToken by viewModel.activeToken.collectAsStateWithLifecycle()
    val activePosition by viewModel.activePosition.collectAsStateWithLifecycle()
    val activeMintCandles by viewModel.activeMintCandles.collectAsStateWithLifecycle()
    val activeMintUserFills by viewModel.activeMintUserFills.collectAsStateWithLifecycle()
    val activeMintLiveTrades by viewModel.activeMintLiveTrades.collectAsStateWithLifecycle()
    val riskMetrics by viewModel.riskMomentumMetrics.collectAsStateWithLifecycle()
    val chartTimeframe by viewModel.chartTimeframe.collectAsStateWithLifecycle()
    val chartStyle by viewModel.chartStyle.collectAsStateWithLifecycle()
    val chartValueMode by viewModel.chartValueMode.collectAsStateWithLifecycle()
    val isLoadingChart by viewModel.isLoadingChart.collectAsStateWithLifecycle()

    val unrealizedPnlSol by viewModel.unrealizedPnlSol.collectAsStateWithLifecycle()
    val totalPortfolioSol by viewModel.totalPortfolioValueSol.collectAsStateWithLifecycle()
    val activeClipFill by viewModel.activeClipFill.collectAsStateWithLifecycle()

    var showWalletDialog by remember { mutableStateOf(false) }
    var showSwapDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Back gesture on any secondary tab returns smoothly to Trenches
    BackHandler(
        enabled = activeAccount != null &&
            selectedSimulatorMode != null &&
            selectedTab != AppTab.TRENCHES &&
            activeClipFill == null
    ) {
        viewModel.selectTab(AppTab.TRENCHES)
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    BravexoAtmosphericBackground {
        val signedInAccount = activeAccount
        if (signedInAccount == null) {
            AuthGateScreen(
                hasConfiguredAdmin = hasConfiguredAdmin,
                authError = authError,
                isBusy = isAuthBusy,
                lastAccessRequestResult = lastAccessRequestResult,
                onLogin = { id, pass -> viewModel.login(id, pass) },
                onClaimAdmin = { user, email, pass -> viewModel.claimFirstRunAdmin(user, email, pass) },
                onSubmitAccessRequest = { user, email, note -> viewModel.submitAccessRequest(user, email, note) },
                onClearFeedback = { viewModel.clearAuthFeedback() }
            )
        } else if (selectedSimulatorMode == null) {
            TradingModeSelectorScreen(
                activeAccount = signedInAccount,
                solPriceUsd = solPriceUsd,
                wsState = wsState,
                onEnterMemecoinSimulator = {
                    viewModel.enterSimulatorMode(TradingSimulatorMode.MEMECOIN_PUMPFUN)
                },
                onLogout = { viewModel.logout() }
            )
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    BravexoTopHeader(
                        wallet = wallet,
                        solPriceUsd = solPriceUsd,
                        displayCurrency = displayCurrency,
                        wsState = wsState,
                        isPaused = isPaused,
                        onWalletClick = { showWalletDialog = true },
                        onToggleCurrency = { viewModel.toggleDisplayCurrency() },
                        onSwapClick = { showSwapDialog = true },
                        onQuickBuySelected = { viewModel.setQuickBuySol(it) },
                        onTogglePause = { viewModel.togglePause() },
                        onLogoClick = { viewModel.selectTab(AppTab.PROFILE) }
                    )
                },
                bottomBar = {
                    BravexoIconBottomBar(
                        selectedTab = selectedTab,
                        isAdmin = isAdmin,
                        openPositionsCount = positions.size,
                        calloutsCount = callouts.size,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(14.dp),
                            containerColor = BravexoGlassFillElevated,
                            contentColor = BravexoTextPrimary,
                            actionColor = BravexoBrandTeal
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val effectiveTab = if (selectedTab == AppTab.DATABASE && !isAdmin) AppTab.TRENCHES else selectedTab
                    when (effectiveTab) {
                        AppTab.TRENCHES -> {
                            TrenchesScreen(
                                selectedCategory = trenchesCategory,
                                tokens = trenchesTokens,
                                filterState = categoryFilters[trenchesCategory] ?: CategoryFilterState(),
                                presets = filterPresets,
                                launchpadCounts = launchpadCounts,
                                quickBuySol = wallet.quickBuySol,
                                solPriceUsd = solPriceUsd,
                                displayCurrency = displayCurrency,
                                isSyncing = isDeepSyncing,
                                scrollResetCounter = scrollResetCounter,
                                onCategorySelected = { viewModel.setTrenchesCategory(it) },
                                onToggleLaunchpad = { viewModel.toggleLaunchpadForActiveCategory(it) },
                                onFilterChanged = { transform -> viewModel.updateCategoryFilter(trenchesCategory, transform) },
                                onSavePreset = { viewModel.saveCurrentCategoryPreset(it) },
                                onApplyPreset = { viewModel.applyFilterPreset(it) },
                                onDeletePreset = { viewModel.deleteFilterPreset(it) },
                                onOpenChart = { viewModel.openTokenChart(it) },
                                onQuickBuy = { viewModel.quickBuy(it) },
                                onTriggerSync = { viewModel.triggerDeepSync() }
                            )
                        }

                        AppTab.DATABASE -> {
                            DatabaseScreen(
                                stats = dbStats,
                                params = dbParams,
                                tokens = dbTokens,
                                totalMatches = dbTotalMatches,
                                isSyncing = isDeepSyncing,
                                lastSyncStatus = lastSyncStatus,
                                quickBuySol = wallet.quickBuySol,
                                scrollResetCounter = scrollResetCounter,
                                onUpdateParams = { viewModel.updateDatabaseParams(it) },
                                onTriggerDeepSync = { viewModel.triggerDeepSync() },
                                onOpenChart = { viewModel.openTokenChart(it) },
                                onQuickBuy = { viewModel.quickBuy(it) }
                            )
                        }

                        AppTab.CALLOUTS -> {
                            CalloutsScreen(
                                callouts = callouts,
                                availableTokens = recentTokens,
                                tokensByMint = tokensByMint,
                                quickBuySol = wallet.quickBuySol,
                                scrollResetCounter = scrollResetCounter,
                                onAddManualCallout = { token, note -> viewModel.addManualCallout(token, note) },
                                onDeleteCallout = { viewModel.deleteCallout(it) },
                                onOpenChart = { viewModel.openTokenChartByMint(it) },
                                onQuickBuy = { viewModel.quickBuy(it) }
                            )
                        }

                        AppTab.ANALYZER -> {
                            AnalyzerScreen(
                                token = activeToken,
                                position = activePosition,
                                wallet = wallet,
                                solPriceUsd = solPriceUsd,
                                displayCurrency = displayCurrency,
                                candles = activeMintCandles,
                                userFills = activeMintUserFills,
                                liveTrades = activeMintLiveTrades,
                                riskMetrics = riskMetrics,
                                timeframe = chartTimeframe,
                                chartStyle = chartStyle,
                                valueMode = chartValueMode,
                                isLoadingChart = isLoadingChart,
                                scrollResetCounter = scrollResetCounter,
                                onTimeframeSelected = { viewModel.setChartTimeframe(it) },
                                onChartStyleSelected = { viewModel.setChartStyle(it) },
                                onValueModeSelected = { viewModel.setChartValueMode(it) },
                                onRefreshChart = { viewModel.refreshActiveChart() },
                                onExecuteBuy = { tok, sol -> viewModel.executeBuy(tok, sol) },
                                onExecuteSell = { mint, amt, all -> viewModel.executeSell(mint, amt, all) },
                                onAddCallout = { tok, note -> viewModel.addManualCallout(tok, note) },
                                onReplayClip = { viewModel.replayTradeClip(it) },
                                onCopyMintToast = { viewModel.emitToast(it) }
                            )
                        }

                        AppTab.PORTFOLIO -> {
                            PortfolioScreen(
                                wallet = wallet,
                                solPriceUsd = solPriceUsd,
                                displayCurrency = displayCurrency,
                                totalPortfolioSol = totalPortfolioSol,
                                unrealizedPnlSol = unrealizedPnlSol,
                                positions = positions,
                                fills = allFills,
                                actionLogs = actionLogs,
                                tokensByMint = tokensByMint,
                                scrollResetCounter = scrollResetCounter,
                                onToggleCurrency = { viewModel.toggleDisplayCurrency() },
                                onOpenSwap = { showSwapDialog = true },
                                onSellPercent = { pos, pct -> viewModel.executeSellPercent(pos, pct) },
                                onOpenChart = { viewModel.openTokenChartByMint(it) },
                                onReplayClip = { viewModel.replayTradeClip(it) }
                            )
                        }

                        AppTab.PROFILE -> {
                            ProfileScreen(
                                profile = profile,
                                wallet = wallet,
                                activeAccount = activeAccount,
                                allAccounts = allAccounts,
                                accessRequests = accessRequests,
                                fills = allFills,
                                callouts = callouts,
                                scrollResetCounter = scrollResetCounter,
                                onUpdateProfile = { name, handle, bio, avatar ->
                                    viewModel.updateProfile(name, handle, bio, avatar)
                                },
                                onClipSettingsChanged = { autoPlay, sfx ->
                                    viewModel.setClipSettings(autoPlay, sfx)
                                },
                                onSwitchSimulatorMode = { viewModel.returnToModeSelector() },
                                onLogout = { viewModel.logout() },
                                onAdminCreateAccount = { user, email, pass, role, reqId ->
                                    viewModel.adminCreateAccount(user, email, pass, role, reqId)
                                },
                                onToast = { viewModel.emitToast(it) }
                            )
                        }
                    }
                }
            }

            if (showWalletDialog) {
                VirtualWalletDialog(
                    wallet = wallet,
                    solPriceUsd = solPriceUsd,
                    displayCurrency = displayCurrency,
                    totalPortfolioSol = totalPortfolioSol,
                    unrealizedPnlSol = unrealizedPnlSol,
                    onTopUp = { viewModel.topUpWallet() },
                    onReset = { viewModel.resetWallet() },
                    onToggleCurrency = { viewModel.toggleDisplayCurrency() },
                    onOpenSwap = { showSwapDialog = true },
                    onPriorityFeeChange = { viewModel.setPriorityFeeSol(it) },
                    onDismiss = { showWalletDialog = false }
                )
            }

            if (showSwapDialog) {
                TokenSwapDialog(
                    assets = swapAssetOptions,
                    solPriceUsd = solPriceUsd,
                    onExecuteSwap = { fromId, toId, amount ->
                        viewModel.executeAssetSwap(fromId, toId, amount) { success ->
                            if (success) showSwapDialog = false
                        }
                    },
                    onDismiss = { showSwapDialog = false }
                )
            }

            activeClipFill?.let { clipFill ->
                TradeClipModalOverlay(
                    fill = clipFill,
                    sfxEnabled = wallet.clipSfxEnabled,
                    onDismiss = { viewModel.dismissTradeClip() },
                    onToast = { viewModel.emitToast(it) }
                )
            }
        }
    }
}
