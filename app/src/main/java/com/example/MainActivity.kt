package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.Choreographer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppTab
import com.example.domain.model.CategoryFilterState
import com.example.domain.model.TradingSimulatorMode
import com.example.util.signOutGoogle
import com.example.ui.BravexoViewModel
import com.example.ui.components.BravexoAtmosphericBackground
import com.example.ui.components.BravexoIconBottomBar
import com.example.ui.components.BravexoTopHeader
import com.example.ui.components.GuestPreviewDisclaimerDialog
import com.example.ui.components.GuestReadOnlyBanner
import com.example.ui.components.TokenSwapDialog
import com.example.ui.components.TradeClipModalOverlay
import com.example.ui.components.VirtualWalletDialog
import com.example.ui.i18n.LanguageState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.CalloutsScreen
import com.example.ui.screens.DatabaseScreen
import com.example.ui.screens.LeaderboardsScreen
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
        window.decorView.post {
            Choreographer.getInstance().postFrameCallback {
                viewModel.onFirstFrameCommitted()
            }
        }
    }
}

@Composable
private fun BravexoTerminalApp(viewModel: BravexoViewModel) {
    // Lightweight root auth & routing state ONLY (avoids triggering Room/Flow queries on Frame 1)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()
    val isCloudAdmin by viewModel.isCloudAdmin.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val lastCloudAccessRequestResult by viewModel.lastCloudAccessRequestResult.collectAsStateWithLifecycle()
    val selectedSimulatorMode by viewModel.selectedSimulatorMode.collectAsStateWithLifecycle()
    val isGuestMode by viewModel.isGuestMode.collectAsStateWithLifecycle()
    val guestDisclaimerAccepted by viewModel.guestDisclaimerAccepted.collectAsStateWithLifecycle()
    val languageState by viewModel.languageState.collectAsStateWithLifecycle()
    val appStrings = remember(languageState.resolvedLanguage) {
        stringsFor(languageState.resolvedLanguage)
    }

    val performFullSignOut: () -> Unit = {
        val credentialManager = CredentialManager.create(context)
        signOutGoogle(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { viewModel.onSignedOutCleanup() }
        )
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        BravexoAtmosphericBackground {
            val currentGoogleUser = googleUser
            val signedInAccount = activeAccount
            if (isGuestMode) {
                AuthenticatedTerminalScaffold(
                    viewModel = viewModel,
                    currentUserUid = currentGoogleUser?.uid.orEmpty(),
                    googleEmail = currentGoogleUser?.email.orEmpty(),
                    signedInAccount = null,
                    languageState = languageState,
                    isGuestMode = true,
                    guestDisclaimerAccepted = guestDisclaimerAccepted,
                    isAdmin = false,
                    cloudAccessRequests = emptyList(),
                    onLogout = { viewModel.exitGuestToAuthGate() }
                )
            } else if (currentGoogleUser == null) {
                AuthGateScreen(
                    googleUser = null,
                    isCloudAdmin = false,
                    authError = authError,
                    isBusy = isAuthBusy,
                    myAccessRequests = emptyList(),
                    lastAccessRequestResult = lastCloudAccessRequestResult,
                    onGoogleAuthSynced = { viewModel.refreshCloudAdminStatus() },
                    onGoogleSignOut = performFullSignOut,
                    onQuickEnterAdmin = { viewModel.quickEnterAsVerifiedAdmin() },
                    onLogin = { id, pass -> viewModel.login(id, pass) },
                    onSubmitAccessRequest = { user, email, note -> viewModel.submitAccessRequest(user, email, note) },
                    onEnterGuestPreview = { viewModel.enterGuestPreview() },
                    onClearFeedback = { viewModel.clearAuthFeedback() }
                )
            } else if (signedInAccount == null) {
                val cloudAccessRequests by viewModel.cloudAccessRequests.collectAsStateWithLifecycle()
                AuthGateScreen(
                    googleUser = currentGoogleUser,
                    isCloudAdmin = isCloudAdmin,
                    authError = authError,
                    isBusy = isAuthBusy,
                    myAccessRequests = cloudAccessRequests,
                    lastAccessRequestResult = lastCloudAccessRequestResult,
                    onGoogleAuthSynced = { viewModel.refreshCloudAdminStatus() },
                    onGoogleSignOut = performFullSignOut,
                    onQuickEnterAdmin = { viewModel.quickEnterAsVerifiedAdmin() },
                    onLogin = { id, pass -> viewModel.login(id, pass) },
                    onSubmitAccessRequest = { user, email, note -> viewModel.submitAccessRequest(user, email, note) },
                    onEnterGuestPreview = { viewModel.enterGuestPreview() },
                    onClearFeedback = { viewModel.clearAuthFeedback() }
                )
            } else {
                key(currentGoogleUser.uid) {
                    if (selectedSimulatorMode == null) {
                        val solPriceUsd by viewModel.solPriceUsd.collectAsStateWithLifecycle()
                        val wsState by viewModel.wsConnectionState.collectAsStateWithLifecycle()
                        TradingModeSelectorScreen(
                            activeAccount = signedInAccount,
                            solPriceUsd = solPriceUsd,
                            wsState = wsState,
                            onEnterMemecoinSimulator = {
                                viewModel.enterSimulatorMode(TradingSimulatorMode.MEMECOIN_PUMPFUN)
                            },
                            onLogout = performFullSignOut
                        )
                    } else {
                        val cloudAccessRequests by viewModel.cloudAccessRequests.collectAsStateWithLifecycle()
                        AuthenticatedTerminalScaffold(
                            viewModel = viewModel,
                            currentUserUid = currentGoogleUser.uid,
                            googleEmail = currentGoogleUser.email.orEmpty(),
                            signedInAccount = signedInAccount,
                            languageState = languageState,
                            isGuestMode = false,
                            guestDisclaimerAccepted = true,
                            isAdmin = isAdmin,
                            cloudAccessRequests = cloudAccessRequests,
                            onLogout = performFullSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedTerminalScaffold(
    viewModel: BravexoViewModel,
    currentUserUid: String,
    googleEmail: String,
    signedInAccount: com.example.data.local.entity.AuthAccountEntity?,
    languageState: LanguageState,
    isGuestMode: Boolean,
    guestDisclaimerAccepted: Boolean,
    isAdmin: Boolean,
    cloudAccessRequests: List<com.example.data.remote.CloudAccessRequest>,
    onLogout: () -> Unit
) {
    // Shared top/bottom chrome & badge state
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val scrollResetCounter by viewModel.scrollResetCounter.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val displayCurrency by viewModel.displayCurrency.collectAsStateWithLifecycle()
    val solPriceUsd by viewModel.solPriceUsd.collectAsStateWithLifecycle()
    val wsState by viewModel.wsConnectionState.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val callouts by viewModel.callouts.collectAsStateWithLifecycle()
    val pendingRequestsCount by viewModel.pendingAccessRequestsCount.collectAsStateWithLifecycle()
    val activeClipFill by viewModel.activeClipFill.collectAsStateWithLifecycle()

    var showWalletDialog by remember { mutableStateOf(false) }
    var showSwapDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Back gesture on any secondary tab returns smoothly to Trenches
    BackHandler(
        enabled = selectedTab != AppTab.TRENCHES && activeClipFill == null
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

    val appStrings = LocalAppStrings.current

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
                onWalletClick = {
                    if (isGuestMode) viewModel.emitToast(appStrings.toastGuestReadOnlyBlocked)
                    else showWalletDialog = true
                },
                onToggleCurrency = { viewModel.toggleDisplayCurrency() },
                onSwapClick = {
                    if (isGuestMode) viewModel.emitToast(appStrings.toastGuestReadOnlyBlocked)
                    else showSwapDialog = true
                },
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
                pendingRequestsCount = pendingRequestsCount,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isGuestMode) {
                GuestReadOnlyBanner(
                    onOpenGuestProfile = { viewModel.selectTab(AppTab.PROFILE) }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
            val effectiveTab = if ((selectedTab == AppTab.DATABASE || selectedTab == AppTab.ADMIN) && !isAdmin) {
                AppTab.TRENCHES
            } else {
                selectedTab
            }
            when (effectiveTab) {
                AppTab.TRENCHES -> {
                    val trenchesCategory by viewModel.trenchesCategory.collectAsStateWithLifecycle()
                    val categoryFilters by viewModel.categoryFilters.collectAsStateWithLifecycle()
                    val trenchesTokens by viewModel.filteredTrenchesTokens.collectAsStateWithLifecycle()
                    val launchpadCounts by viewModel.launchpadCounts.collectAsStateWithLifecycle()
                    val filterPresets by viewModel.filterPresets.collectAsStateWithLifecycle()
                    val isDeepSyncing by viewModel.isDeepSyncing.collectAsStateWithLifecycle()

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
                    val dbStats by viewModel.databaseStats.collectAsStateWithLifecycle()
                    val dbParams by viewModel.dbParams.collectAsStateWithLifecycle()
                    val dbTokens by viewModel.databasePageTokens.collectAsStateWithLifecycle()
                    val dbTotalMatches by viewModel.databaseTotalMatches.collectAsStateWithLifecycle()
                    val isDeepSyncing by viewModel.isDeepSyncing.collectAsStateWithLifecycle()
                    val lastSyncStatus by viewModel.lastSyncStatus.collectAsStateWithLifecycle()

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
                    val tokensByMint by viewModel.tokensByMint.collectAsStateWithLifecycle()

                    CalloutsScreen(
                        callouts = callouts,
                        tokensByMint = tokensByMint,
                        quickBuySol = wallet.quickBuySol,
                        scrollResetCounter = scrollResetCounter,
                        onDeleteCallout = { viewModel.deleteCallout(it) },
                        onOpenChart = { viewModel.openTokenChartByMint(it) },
                        onGoToAnalyzer = { viewModel.selectTab(AppTab.ANALYZER) },
                        onQuickBuy = { viewModel.quickBuy(it) }
                    )
                }

                AppTab.ANALYZER -> {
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

                AppTab.LEADERBOARDS -> {
                    val leaderboardEntries by viewModel.leaderboardEntries.collectAsStateWithLifecycle()

                    LeaderboardsScreen(
                        entries = leaderboardEntries,
                        currentUserUid = currentUserUid,
                        solPriceUsd = solPriceUsd,
                        displayCurrency = displayCurrency,
                        scrollResetCounter = scrollResetCounter,
                        onSyncNow = { viewModel.syncCurrentUserLeaderboard(showToast = true) }
                    )
                }

                AppTab.PORTFOLIO -> {
                    val totalPortfolioSol by viewModel.totalPortfolioValueSol.collectAsStateWithLifecycle()
                    val unrealizedPnlSol by viewModel.unrealizedPnlSol.collectAsStateWithLifecycle()
                    val allFills by viewModel.allFills.collectAsStateWithLifecycle()
                    val actionLogs by viewModel.actionLogs.collectAsStateWithLifecycle()
                    val tokensByMint by viewModel.tokensByMint.collectAsStateWithLifecycle()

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
                        onOpenSwap = {
                            if (isGuestMode) viewModel.emitToast(appStrings.toastGuestReadOnlyBlocked)
                            else showSwapDialog = true
                        },
                        onOpenLeaderboards = { viewModel.selectTab(AppTab.LEADERBOARDS) },
                        onSellPercent = { pos, pct -> viewModel.executeSellPercent(pos, pct) },
                        onOpenChart = { viewModel.openTokenChartByMint(it) },
                        onReplayClip = { viewModel.replayTradeClip(it) }
                    )
                }

                AppTab.PROFILE -> {
                    val profile by viewModel.profile.collectAsStateWithLifecycle()
                    val allFills by viewModel.allFills.collectAsStateWithLifecycle()

                    ProfileScreen(
                        profile = profile,
                        wallet = wallet,
                        displayCurrency = displayCurrency,
                        isGuestMode = isGuestMode,
                        activeAccount = signedInAccount,
                        googleEmail = googleEmail,
                        languageState = languageState,
                        pendingRequestsCount = pendingRequestsCount,
                        fills = allFills,
                        callouts = callouts,
                        scrollResetCounter = scrollResetCounter,
                        onUpdateProfile = { name, handle, bio, avatar ->
                            viewModel.updateProfile(name, handle, bio, avatar)
                        },
                        onClipSettingsChanged = { autoPlay, sfx ->
                            viewModel.setClipSettings(autoPlay, sfx)
                        },
                        onToggleCurrency = { viewModel.toggleDisplayCurrency() },
                        onSelectLanguage = { viewModel.selectLanguage(it) },
                        onRescanRegion = { viewModel.rescanRegionLanguage() },
                        onSwitchSimulatorMode = { viewModel.returnToModeSelector() },
                        onOpenAdminPanel = { viewModel.selectTab(AppTab.ADMIN) },
                        onGuestGoogleSignInSuccess = { viewModel.exitGuestAfterGoogleSignIn() },
                        onLogout = onLogout,
                        onToast = { viewModel.emitToast(it) }
                    )
                }

                AppTab.ADMIN -> {
                    val cloudAccounts by viewModel.cloudAccounts.collectAsStateWithLifecycle()
                    val leaderboardEntries by viewModel.leaderboardEntries.collectAsStateWithLifecycle()

                    AdminPanelScreen(
                        cloudAccounts = cloudAccounts,
                        accessRequests = cloudAccessRequests,
                        leaderboardCount = leaderboardEntries.size,
                        scrollResetCounter = scrollResetCounter,
                        onCreateAccount = { user, email, pass, role, reqObj ->
                            viewModel.adminCreateAccount(user, email, pass, role, reqObj)
                        },
                        onRejectRequest = { req -> viewModel.adminRejectAccessRequest(req) },
                        onDeleteRequest = { req -> viewModel.adminDeleteAccessRequest(req) },
                        onDeleteAccount = { acc -> viewModel.adminDeleteAccount(acc) },
                        onChangeAccountRole = { acc, role -> viewModel.adminChangeAccountRole(acc, role) },
                        onSetPrimaryPassword = { newPass -> viewModel.adminSetPrimaryPassword(newPass) }
                    )
                }
            }
            }
        }
    }

    // Mandatory first popup immediately on entering Guest Preview mode
    if (isGuestMode && !guestDisclaimerAccepted) {
        GuestPreviewDisclaimerDialog(
            onContinueToPreview = { viewModel.acknowledgeGuestDisclaimer() },
            onGoToSignIn = { viewModel.exitGuestToAuthGate() }
        )
    }

    if (showWalletDialog) {
        val totalPortfolioSol by viewModel.totalPortfolioValueSol.collectAsStateWithLifecycle()
        val unrealizedPnlSol by viewModel.unrealizedPnlSol.collectAsStateWithLifecycle()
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
        val swapAssetOptions by viewModel.swapAssetOptions.collectAsStateWithLifecycle()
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
