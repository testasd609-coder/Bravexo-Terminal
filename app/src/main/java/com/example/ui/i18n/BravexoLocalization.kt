package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String) {
    AUTO("auto", "Auto"),
    PL("pl", "Polski"),
    EN("en", "English"),
    DE("de", "Deutsch"),
    ES("es", "Espanol");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: AUTO
    }
}

data class LanguageState(
    val selectedOption: AppLanguage = AppLanguage.AUTO,
    val resolvedLanguage: AppLanguage = AppLanguage.EN,
    val detectedCountryCode: String = "",
    val detectedCountryName: String = "",
    val detectionSource: String = "",
    val isScanningRegion: Boolean = false
)

/**
 * Interface-based localization contract (zero constructor parameters -> avoids Dalvik/ART
 * 255-argument method limit / VerifyError that occurs with giant Kotlin data classes).
 */
@Immutable
interface AppStrings {
    val lang: AppLanguage

    // Navigation & Chrome
    val navTrenches: String
    val navDatabase: String
    val navCallouts: String
    val navAnalyzer: String
    val navLeaderboards: String
    val navPortfolio: String
    val navProfile: String
    val navAdmin: String
    val walletTitle: String
    val walletSubtitle: String
    val walletTotalEquity: String
    val walletViewPrefix: String
    val walletConvertAssets: String
    val walletUnrealizedPnl: String
    val walletRealizedPnl: String
    val walletPriorityFee: String
    val walletTopUp: String
    val walletReset: String
    val walletCloseDesc: String
    val statusLive: String
    val statusPaused: String
    val statusSync: String
    val statusReconnect: String
    val statusOff: String
    val pauseFeedDesc: String
    val resumeFeedDesc: String
    val swapDesc: String

    // Auth Gate
    val authSubtitle: String
    val authCloudBadge: String
    val authStep1Title: String
    val authStep1Desc: String
    val authContinueGoogle: String
    val authSigningInGoogle: String
    val authConnectedGoogle: String
    val authSwitchGoogle: String
    val authAdminVerifiedTitle: String
    val authAdminVerifiedDesc: String
    val authEnterAdminNow: String
    val authLoginTitle: String
    val authLoginSubtitle: String
    val authUsernameOrEmail: String
    val authPassword: String
    val authShowPassword: String
    val authHidePassword: String
    val authLoginButton: String
    val authCheckingCloud: String
    val authNoAccountCta: String
    val authRequestTitle: String
    val authRequestSubtitle: String
    val authRequestedUsername: String
    val authEmailLabel: String
    val authNoteOptional: String
    val authSubmitRequest: String
    val authSendingRequest: String
    val authBackToLogin: String
    val authRequestSavedTitle: String
    val authSendMailCopy: String
    val authMyRequestsTitle: String
    val authFooterSecurity: String
    val authStatusPending: String
    val authStatusApproved: String
    val authStatusRejected: String

    // Guest Preview Mode
    val guestEnterButton: String
    val guestEnterSublabel: String
    val guestDisplayName: String
    val guestHandle: String
    val guestRoleBadge: String
    val guestBannerText: String
    val guestBannerAction: String
    val guestPopupBadge: String
    val guestPopupTitle: String
    val guestPopupBody: String
    val guestPopupBullet1: String
    val guestPopupBullet2: String
    val guestPopupBullet3: String
    val guestPopupCheckboxLabel: String
    val guestPopupContinueBtn: String
    val guestPopupSignInInsteadBtn: String
    val guestProfileCardDesc: String
    val guestSignInGoogleBtn: String
    val guestSignInGoogleSub: String
    val guestExitPreviewBtn: String
    val guestExitPreviewDesc: String
    val toastGuestReadOnlyBlocked: String

    // Trading Mode Selector
    val modeHeaderSub: String
    val modeRoleAdmin: String
    val modeRoleTrader: String
    val modeHeroBadge: String
    val modeHeroTitle: String
    val modeHeroDesc: String
    val modeStep1Label: String
    val modeMemecoinTitle: String
    val modeMemecoinSub: String
    val modeMemecoinDesc: String
    val modeMemecoinReady: String
    val modeNormalTitle: String
    val modeNormalSub: String
    val modeNormalDesc: String
    val modeUnderConstructionBadge: String
    val modeStep2Label: String
    val modeSelectedPrefix: String
    val modeEnterMemecoinBtn: String
    val modeCheckNormalBtn: String
    val modeSelectFirstBtn: String
    val modeLogoutBtn: String
    val modeNormalDialogBadge: String
    val modeNormalDialogTitle: String
    val modeNormalDialogBody: String
    val modeUnderstoodBtn: String

    // Trenches
    val trenchesNewPairs: String
    val trenchesFinalStretch: String
    val trenchesMigrated: String
    val trenchesSearchPlaceholder: String
    val trenchesFiltersBtn: String
    val trenchesSavePreset: String
    val trenchesNoTokensTitle: String
    val trenchesNoTokensBody: String
    val trenchesResetFilters: String
    val trenchesSyncNow: String
    val trenchesBuyBtn: String
    val trenchesChartBtn: String

    // Callouts
    val calloutsTitle: String
    val calloutsSubtitle: String
    val calloutsChartBtn: String
    val calloutsHitRate: String
    val calloutsAvgPeak: String
    val calloutsBestCall: String
    val calloutsEmptyTitle: String
    val calloutsEmptyBody: String
    val calloutsOpenAnalyzer: String
    val calloutsCallMc: String
    val calloutsLiveMc: String
    val calloutsPeakMc: String

    // Analyzer
    val analyzerNoToken: String
    val analyzerAddCallout: String
    val analyzerBuyToCalloutHint: String
    val analyzerCalloutDialogTitle: String
    val analyzerCalloutNoteLabel: String
    val analyzerPublishCallout: String
    val analyzerBuyTab: String
    val analyzerSellTab: String
    val analyzerExecuteBuy: String
    val analyzerExecuteSell: String
    val analyzerOpenPosition: String
    val analyzerLiveTrades: String
    val analyzerMyFills: String
    val analyzerCancel: String
    val analyzerSave: String

    // Leaderboards (Dedicated Tab)
    val lbTitle: String
    val lbSubtitle: String
    val lbSyncBtn: String
    val lbYourRank: String
    val lbUnranked: String
    val lbRealTradersCount: String
    val lbSortTotalPnl: String
    val lbSortRealized: String
    val lbSortWinRate: String
    val lbSortEquity: String
    val lbYouBadge: String
    val lbClosedShort: String
    val lbEquityLabel: String
    val lbRealizedShort: String
    val lbEmptyTitle: String
    val lbEmptyBody: String
    val lbSyncNowCta: String
    val lbPodiumTitle: String
    val lbRankingsTitle: String

    // Portfolio
    val portfolioHeroTag: String
    val portfolioConvertBtn: String
    val portfolioOpenLiveAccount: String
    val portfolioSoonBadge: String
    val portfolioTabPositions: String
    val portfolioTabHistory: String
    val portfolioTabLogs: String
    val portfolioNoPositionsTitle: String
    val portfolioNoPositionsBody: String
    val portfolioFilterAll: String
    val portfolioFilterBuys: String
    val portfolioFilterSells: String
    val portfolioNoHistoryTitle: String
    val portfolioNoHistoryBody: String
    val portfolioNoLogsTitle: String
    val portfolioLiveDialogBadge: String
    val portfolioLiveDialogBody: String
    val portfolioLeaderboardBanner: String
    val portfolioLeaderboardOpen: String

    // Profile & Settings
    val profileTabProfile: String
    val profileTabSettings: String
    val profileStatTrades: String
    val profileStatVolume: String
    val profileStatCallouts: String
    val profileBadgesTitle: String
    val profilePnlChartTitle: String
    val profilePnlEmptyChart: String
    val profileLogoTitle: String
    val profileLogoDesc: String
    val profilePrismAura: String
    val profileRotationSpeed: String
    val profileNeonGlow: String
    val profileExportPng: String
    val profileShareLogo: String
    val profileLogoSaved: String
    val profileLogoSaveError: String
    val profileAdminShortcutTitle: String
    val profileAdminShortcutPending: String
    val profileAdminShortcutIdle: String
    val profileOpenBtn: String
    val profileEditTitle: String
    val profileDisplayNameLabel: String
    val profileDisplayNameHint: String
    val profileHandleLabel: String
    val profileHandleAvailableHint: String
    val profileHandleCooldownHint: String
    val profileBioLabel: String
    val profileEditBtnDesc: String
    val profileAvatarPickerDesc: String
    val badgeFirstFillTitle: String
    val badgeFirstFillDesc: String
    val badgeGreenLockTitle: String
    val badgeGreenLockDesc: String
    val badgeMoonshotTitle: String
    val badgeMoonshotDesc: String
    val badgeCalloutProTitle: String
    val badgeCalloutProDesc: String
    val badgeHighRollerTitle: String
    val badgeHighRollerDesc: String
    val badgeVeteranTitle: String
    val badgeVeteranDesc: String

    // Settings inside Profile
    val settingsLanguageTitle: String
    val settingsLanguageDesc: String
    val settingsDetectedRegion: String
    val settingsScanningRegion: String
    val settingsRescanRegion: String
    val settingsAutoOptionLabel: String
    val settingsAccountInfoTitle: String
    val settingsAccountInfoDesc: String
    val settingsFieldLogin: String
    val settingsFieldHandle: String
    val settingsFieldEmail: String
    val settingsFieldRole: String
    val settingsFieldGoogleAccount: String
    val settingsFieldHandleCooldown: String
    val settingsHandleReadyNow: String
    val settingsPreferencesTitle: String
    val settingsCurrencyLabel: String
    val settingsCurrencyDesc: String
    val settingsAutoClipsTitle: String
    val settingsAutoClipsDesc: String
    val settingsClipSfxTitle: String
    val settingsClipSfxDesc: String
    val settingsSwitchSimulator: String
    val settingsSwitchSimulatorDesc: String
    val settingsSessionTitle: String
    val settingsLogoutButton: String
    val settingsLogoutDesc: String

    // Admin Panel
    val adminTitle: String
    val adminSubtitle: String
    val adminKpiAccounts: String
    val adminKpiAdmins: String
    val adminKpiRequests: String
    val adminKpiRanking: String
    val adminTabNotifications: String
    val adminTabRequests: String
    val adminTabUsers: String
    val adminCreateUserBtn: String
    val adminRotatePassBtn: String

    // Database
    val dbTitle: String
    val dbDeepSyncBtn: String

    // Common / ViewModel Messages
    val toastProfileSaved: String
    val toastHandleCooldownBlocked: String
    val toastHandleInvalid: String
    val toastLeaderboardSynced: String
    val toastLeaderboardSyncError: String
    val toastSignedOut: String
    val toastAdminOnlyDb: String
    val toastAdminOnlyPanel: String
    val toastTopUp: String
    val toastResetWallet: String
    val toastBuyRequiredForCallout: String
    val toastCalloutAdded: String
    val toastLanguageChanged: String

    // Legal Documents, Consent Gate & Danger Zone Account Deletion
    val legalSectionTitle: String
    val legalSectionDesc: String
    val legalPrivacyPolicyBtn: String
    val legalTermsOfServiceBtn: String
    val legalCloseDocBtn: String
    val legalConsentBadge: String
    val legalConsentTitle: String
    val legalConsentDisclaimer: String
    val legalConsentChecking: String
    val legalConsentCheckboxPrefix: String
    val legalConsentCheckboxAnd: String
    val legalConsentConfirmBtn: String
    val legalConsentSavingBtn: String
    val legalConsentSignOutBtn: String
    val legalConsentSaveError: String
    val dangerZoneTitle: String
    val dangerZoneDesc: String
    val deleteAccountBtn: String
    val deleteDialogBadge: String
    val deleteDialogTitle: String
    val deleteDialogBody: String
    val deleteConfirmKeyword: String
    val deleteConfirmPromptPrefix: String
    val deleteConfirmInputPlaceholder: String
    val deleteConfirmActionBtn: String
    val deleteProgressCloud: String
    val deleteProgressLocal: String
    val deleteProgressAuth: String
    val deleteReauthNotice: String
    val deleteReauthBtn: String
    val deleteAccountSuccessBanner: String
    val deleteAccountErrorGeneric: String
}

open class EnglishStringsBase : AppStrings {
    override val lang get() = AppLanguage.EN

    override val navTrenches get() = "Trenches"
    override val navDatabase get() = "Database"
    override val navCallouts get() = "Callouts"
    override val navAnalyzer get() = "Analyzer"
    override val navLeaderboards get() = "Leaderboards"
    override val navPortfolio get() = "Portfolio"
    override val navProfile get() = "Profile"
    override val navAdmin get() = "Admin Panel"
    override val walletTitle get() = "Virtual Wallet"
    override val walletSubtitle get() = "SOL + USDC PAPER VAULT"
    override val walletTotalEquity get() = "Total Portfolio Equity"
    override val walletViewPrefix get() = "View"
    override val walletConvertAssets get() = "Convert SOL / USDC / Tokens"
    override val walletUnrealizedPnl get() = "Unrealized PnL"
    override val walletRealizedPnl get() = "Realized PnL"
    override val walletPriorityFee get() = "Priority Fee (SOL)"
    override val walletTopUp get() = "Top Up +10"
    override val walletReset get() = "Reset"
    override val walletCloseDesc get() = "Close wallet dialog"
    override val statusLive get() = "LIVE"
    override val statusPaused get() = "PAUSED"
    override val statusSync get() = "SYNC"
    override val statusReconnect get() = "RECON"
    override val statusOff get() = "OFF"
    override val pauseFeedDesc get() = "Pause live feed"
    override val resumeFeedDesc get() = "Resume live feed"
    override val swapDesc get() = "Convert SOL and USDC"

    override val authSubtitle get() = "Global access to Bravexo Trading Terminal"
    override val authCloudBadge get() = "BRAVEXO GLOBAL CLOUD"
    override val authStep1Title get() = "Step 1: Connect Google Account"
    override val authStep1Desc get() = "Sign in with Google to connect to the global user registry, leaderboards, and access requests."
    override val authContinueGoogle get() = "Sign in with Google"
    override val authSigningInGoogle get() = "Connecting Google..."
    override val authConnectedGoogle get() = "Google Connected"
    override val authSwitchGoogle get() = "Switch"
    override val authAdminVerifiedTitle get() = "Verified Administrator"
    override val authAdminVerifiedDesc get() = "Your Google account holds global Bravexo Administrator privileges."
    override val authEnterAdminNow get() = "Enter as Administrator"
    override val authLoginTitle get() = "Terminal Sign In"
    override val authLoginSubtitle get() = "Enter your assigned username or email and password"
    override val authUsernameOrEmail get() = "Username or email"
    override val authPassword get() = "Password"
    override val authShowPassword get() = "Show password"
    override val authHidePassword get() = "Hide password"
    override val authLoginButton get() = "Sign In"
    override val authCheckingCloud get() = "Verifying in cloud..."
    override val authNoAccountCta get() = "Don't have an account? Request access now ->"
    override val authRequestTitle get() = "Request Bravexo Access"
    override val authRequestSubtitle get() = "Requests are delivered globally to the Admin Panel and kontakt@bravexo.pl"
    override val authRequestedUsername get() = "Preferred username"
    override val authEmailLabel get() = "Email address"
    override val authNoteOptional get() = "Note (optional)"
    override val authSubmitRequest get() = "Submit Access Request"
    override val authSendingRequest get() = "Submitting request..."
    override val authBackToLogin get() = "Already have an account? Back to Sign In"
    override val authRequestSavedTitle get() = "Request saved globally"
    override val authSendMailCopy get() = "Send email copy"
    override val authMyRequestsTitle get() = "Your submitted requests"
    override val authFooterSecurity get() = "Passwords are protected with salted PBKDF2-SHA256 hashing and stored globally in Firestore."
    override val authStatusPending get() = "PENDING"
    override val authStatusApproved get() = "APPROVED"
    override val authStatusRejected get() = "REJECTED"

    override val guestEnterButton get() = "Continue as Guest (Preview)"
    override val guestEnterSublabel get() = "Read-only exploration — trading disabled"
    override val guestDisplayName get() = "Guest"
    override val guestHandle get() = "@guest"
    override val guestRoleBadge get() = "PREVIEW"
    override val guestBannerText get() = "Guest Preview Mode — Read Only"
    override val guestBannerAction get() = "Sign In"
    override val guestPopupBadge get() = "GUEST PREVIEW MODE"
    override val guestPopupTitle get() = "You are browsing as a Guest"
    override val guestPopupBody get() = "You are currently on a read-only Guest preview account. You can freely explore the interface, live token feeds, and charts, but trading and account actions are disabled. For full access to Bravexo Terminal, we recommend signing in and creating an account."
    override val guestPopupBullet1 get() = "Browse Trenches, live charts, and terminal layout"
    override val guestPopupBullet2 get() = "Buying, selling, swaps, callouts, and profile editing are locked"
    override val guestPopupBullet3 get() = "Sign in with Google anytime from Profile to request full access"
    override val guestPopupCheckboxLabel get() = "I have read this notice and understand Guest mode is preview-only"
    override val guestPopupContinueBtn get() = "Continue to Preview"
    override val guestPopupSignInInsteadBtn get() = "Go to Sign In"
    override val guestProfileCardDesc get() = "Sign in with Google to return to the login screen where you can sign in or request a Bravexo account."
    override val guestSignInGoogleBtn get() = "Sign in with Google"
    override val guestSignInGoogleSub get() = "Connect Google to unlock login & account access requests"
    override val guestExitPreviewBtn get() = "Exit Guest Preview"
    override val guestExitPreviewDesc get() = "Return to the login and account request screen"
    override val toastGuestReadOnlyBlocked get() = "Guest preview is read-only. Sign in to trade and use all features."

    override val modeHeaderSub get() = "SIMULATOR SELECTION"
    override val modeRoleAdmin get() = "ADMIN"
    override val modeRoleTrader get() = "TRADER"
    override val modeHeroBadge get() = "MODE VERIFICATION"
    override val modeHeroTitle get() = "Select your trading market"
    override val modeHeroDesc get() = "Select a simulator below, then confirm with the launch button to enter."
    override val modeStep1Label get() = "STEP 1 • CHOOSE MODE"
    override val modeMemecoinTitle get() = "Memecoin Trading"
    override val modeMemecoinSub get() = "Pump.fun based"
    override val modeMemecoinDesc get() = "Live Solana memecoins, bonding curves, migrations, interactive charts, and global leaderboards."
    override val modeMemecoinReady get() = "AVAILABLE"
    override val modeNormalTitle get() = "Normal Trading"
    override val modeNormalSub get() = "Spot / Futures / Classic Markets"
    override val modeNormalDesc get() = "Classic crypto pairs, limit orders, leverage, and technical analysis tools."
    override val modeUnderConstructionBadge get() = "UNDER CONSTRUCTION"
    override val modeStep2Label get() = "STEP 2 • CONFIRM ENTRY"
    override val modeSelectedPrefix get() = "Selected mode"
    override val modeEnterMemecoinBtn get() = "Enter Memecoin Trading"
    override val modeCheckNormalBtn get() = "Check Normal Trading Status"
    override val modeSelectFirstBtn get() = "Select a mode above"
    override val modeLogoutBtn get() = "Log Out"
    override val modeNormalDialogBadge get() = "UNDER CONSTRUCTION"
    override val modeNormalDialogTitle get() = "Normal Trading Unavailable"
    override val modeNormalDialogBody get() = "Normal Trading is not available yet and is currently under construction. Select Memecoin Trading (Pump.fun) to launch the live simulator."
    override val modeUnderstoodBtn get() = "Got it"

    override val trenchesNewPairs get() = "New Pairs"
    override val trenchesFinalStretch get() = "Final 65%+"
    override val trenchesMigrated get() = "Migrated"
    override val trenchesSearchPlaceholder get() = "Search token, symbol, or mint..."
    override val trenchesFiltersBtn get() = "Filters"
    override val trenchesSavePreset get() = "Save Preset"
    override val trenchesNoTokensTitle get() = "No tokens match current filters"
    override val trenchesNoTokensBody get() = "Adjust your filter settings or sync the latest live market pairs."
    override val trenchesResetFilters get() = "Reset Filters"
    override val trenchesSyncNow get() = "Sync Now"
    override val trenchesBuyBtn get() = "Buy"
    override val trenchesChartBtn get() = "Chart"

    override val calloutsTitle get() = "Alpha Signal Radar"
    override val calloutsSubtitle get() = "Post callouts on the chart after buying a token"
    override val calloutsChartBtn get() = "Chart"
    override val calloutsHitRate get() = "2x+ Hit Rate"
    override val calloutsAvgPeak get() = "Avg Peak"
    override val calloutsBestCall get() = "Top Call"
    override val calloutsEmptyTitle get() = "No callouts yet"
    override val calloutsEmptyBody get() = "Open any token chart, buy a position, and post a callout directly on your trade."
    override val calloutsOpenAnalyzer get() = "Open Chart"
    override val calloutsCallMc get() = "Call MC"
    override val calloutsLiveMc get() = "Live MC"
    override val calloutsPeakMc get() = "Peak"

    override val analyzerNoToken get() = "Select a token from Trenches to open its live chart."
    override val analyzerAddCallout get() = "Post Callout"
    override val analyzerBuyToCalloutHint get() = "Buy this token to unlock trade callouts"
    override val analyzerCalloutDialogTitle get() = "Post Trade Callout"
    override val analyzerCalloutNoteLabel get() = "Thesis or note (optional)"
    override val analyzerPublishCallout get() = "Publish Callout"
    override val analyzerBuyTab get() = "BUY"
    override val analyzerSellTab get() = "SELL"
    override val analyzerExecuteBuy get() = "Buy Now"
    override val analyzerExecuteSell get() = "Sell Now"
    override val analyzerOpenPosition get() = "Your Position"
    override val analyzerLiveTrades get() = "Live Trades"
    override val analyzerMyFills get() = "My Trades"
    override val analyzerCancel get() = "Cancel"
    override val analyzerSave get() = "Save"

    override val lbTitle get() = "Global Leaderboards"
    override val lbSubtitle get() = "Real-time earnings of verified Bravexo traders"
    override val lbSyncBtn get() = "Sync"
    override val lbYourRank get() = "Your Rank"
    override val lbUnranked get() = "Unranked"
    override val lbRealTradersCount get() = "active traders"
    override val lbSortTotalPnl get() = "Total PnL"
    override val lbSortRealized get() = "Realized"
    override val lbSortWinRate get() = "Win Rate"
    override val lbSortEquity get() = "Equity"
    override val lbYouBadge get() = "YOU"
    override val lbClosedShort get() = "closed"
    override val lbEquityLabel get() = "Equity"
    override val lbRealizedShort get() = "Real."
    override val lbEmptyTitle get() = "No leaderboard entries yet"
    override val lbEmptyBody get() = "Leaderboards display 100% real paper-trading results synced from Firestore. Tap Sync or complete a trade to appear on the board."
    override val lbSyncNowCta get() = "Sync My Score Now"
    override val lbPodiumTitle get() = "Top 3 Traders"
    override val lbRankingsTitle get() = "Global Standings"

    override val portfolioHeroTag get() = "EQUITY VAULT"
    override val portfolioConvertBtn get() = "Convert SOL/USDC"
    override val portfolioOpenLiveAccount get() = "Open Live Account"
    override val portfolioSoonBadge get() = "SOON"
    override val portfolioTabPositions get() = "Positions"
    override val portfolioTabHistory get() = "History"
    override val portfolioTabLogs get() = "Logs"
    override val portfolioNoPositionsTitle get() = "No open positions"
    override val portfolioNoPositionsBody get() = "Buy any token in Trenches or Analyzer to track live positions and sell in one tap."
    override val portfolioFilterAll get() = "All"
    override val portfolioFilterBuys get() = "Buys"
    override val portfolioFilterSells get() = "Sells"
    override val portfolioNoHistoryTitle get() = "No trade history yet"
    override val portfolioNoHistoryBody get() = "All simulated trades are saved persistently in your portfolio history."
    override val portfolioNoLogsTitle get() = "Action log is empty"
    override val portfolioLiveDialogBadge get() = "STILL IN DEVELOPMENT"
    override val portfolioLiveDialogBody get() = "Opening a real Live Trading account is still under development. Soon we will enable secure live wallet integration and Solana mainnet execution."
    override val portfolioLeaderboardBanner get() = "Check your rank on Global Leaderboards"
    override val portfolioLeaderboardOpen get() = "Open"

    override val profileTabProfile get() = "Profile"
    override val profileTabSettings get() = "Settings"
    override val profileStatTrades get() = "TRADES"
    override val profileStatVolume get() = "VOLUME"
    override val profileStatCallouts get() = "CALLOUTS"
    override val profileBadgesTitle get() = "Achievement Badges"
    override val profilePnlChartTitle get() = "Cumulative PnL"
    override val profilePnlEmptyChart get() = "Close your first trade to see your PnL curve"
    override val profileLogoTitle get() = "Bravexo Logo Showcase"
    override val profileLogoDesc get() = "Official animated bravexo.pl emblem with HD export (1080x1080 PNG)"
    override val profilePrismAura get() = "Prism Aura"
    override val profileRotationSpeed get() = "Rotation Speed"
    override val profileNeonGlow get() = "Neon Glow"
    override val profileExportPng get() = "Export PNG"
    override val profileShareLogo get() = "Share"
    override val profileLogoSaved get() = "Saved HD logo to Gallery (Pictures/Bravexo)"
    override val profileLogoSaveError get() = "Failed to save PNG file"
    override val profileAdminShortcutTitle get() = "Admin Panel"
    override val profileAdminShortcutPending get() = "pending requests — manage accounts"
    override val profileAdminShortcutIdle get() = "Manage global accounts, requests, and roles"
    override val profileOpenBtn get() = "Open"
    override val profileEditTitle get() = "Edit Trader Profile"
    override val profileDisplayNameLabel get() = "Account Name (editable anytime)"
    override val profileDisplayNameHint get() = "You can change your account display name anytime."
    override val profileHandleLabel get() = "@handle (once every 7 days)"
    override val profileHandleAvailableHint get() = "You can update your @handle now. Next change will unlock after 7 days."
    override val profileHandleCooldownHint get() = "@handle locked — next change in"
    override val profileBioLabel get() = "Bio"
    override val profileEditBtnDesc get() = "Edit profile"
    override val profileAvatarPickerDesc get() = "Change profile photo"
    override val badgeFirstFillTitle get() = "First Fill"
    override val badgeFirstFillDesc get() = "First trade"
    override val badgeGreenLockTitle get() = "Green Lock"
    override val badgeGreenLockDesc get() = "Profitable sell"
    override val badgeMoonshotTitle get() = "Moonshot 2x+"
    override val badgeMoonshotDesc get() = "ROI min. +100%"
    override val badgeCalloutProTitle get() = "Callout Pro"
    override val badgeCalloutProDesc get() = "Custom callout"
    override val badgeHighRollerTitle get() = "High Roller"
    override val badgeHighRollerDesc get() = "10+ SOL volume"
    override val badgeVeteranTitle get() = "Veteran"
    override val badgeVeteranDesc get() = "10+ trades"

    override val settingsLanguageTitle get() = "App Language"
    override val settingsLanguageDesc get() = "Auto-detect language from your country or choose manually"
    override val settingsDetectedRegion get() = "Detected region"
    override val settingsScanningRegion get() = "Scanning location..."
    override val settingsRescanRegion get() = "Rescan"
    override val settingsAutoOptionLabel get() = "Auto (Location)"
    override val settingsAccountInfoTitle get() = "Account Information"
    override val settingsAccountInfoDesc get() = "Private login details and Bravexo account status"
    override val settingsFieldLogin get() = "Account Login"
    override val settingsFieldHandle get() = "Current @handle"
    override val settingsFieldEmail get() = "Email Address"
    override val settingsFieldRole get() = "Account Role"
    override val settingsFieldGoogleAccount get() = "Google Cloud Account"
    override val settingsFieldHandleCooldown get() = "@handle Cooldown"
    override val settingsHandleReadyNow get() = "Available now"
    override val settingsPreferencesTitle get() = "Terminal Preferences"
    override val settingsCurrencyLabel get() = "Display Currency"
    override val settingsCurrencyDesc get() = "Switch portfolio and token prices between SOL and USD ($)"
    override val settingsAutoClipsTitle get() = "Auto-play Trade Clips"
    override val settingsAutoClipsDesc get() = "Play animated summary clip after closing a position"
    override val settingsClipSfxTitle get() = "Sound Effects (SFX)"
    override val settingsClipSfxDesc get() = "Audio effects for Moonshot, Profit, Break-Even, and Rekt"
    override val settingsSwitchSimulator get() = "Switch Simulator Mode"
    override val settingsSwitchSimulatorDesc get() = "Return to Memecoin Trading / Normal Trading selector"
    override val settingsSessionTitle get() = "Session & Security"
    override val settingsLogoutButton get() = "Log Out of Bravexo"
    override val settingsLogoutDesc get() = "End your active session on this device"

    override val adminTitle get() = "Admin Panel"
    override val adminSubtitle get() = "Global accounts, requests, and Firestore notifications"
    override val adminKpiAccounts get() = "Accounts"
    override val adminKpiAdmins get() = "Admins"
    override val adminKpiRequests get() = "Requests"
    override val adminKpiRanking get() = "Ranked"
    override val adminTabNotifications get() = "Notifications"
    override val adminTabRequests get() = "Requests"
    override val adminTabUsers get() = "Users"
    override val adminCreateUserBtn get() = "New Account"
    override val adminRotatePassBtn get() = "Primary Key"

    override val dbTitle get() = "SQLite Token Vault"
    override val dbDeepSyncBtn get() = "Deep Sync"

    override val toastProfileSaved get() = "Trader profile saved"
    override val toastHandleCooldownBlocked get() = "You can change @handle once every 7 days. Remaining:"
    override val toastHandleInvalid get() = "Invalid @handle (3-32 chars: letters, numbers, ., _, -)"
    override val toastLeaderboardSynced get() = "Synced your score to Global Leaderboards"
    override val toastLeaderboardSyncError get() = "Failed to sync leaderboard"
    override val toastSignedOut get() = "Signed out of Bravexo Terminal"
    override val toastAdminOnlyDb get() = "Database tab is restricted to Administrators"
    override val toastAdminOnlyPanel get() = "Admin Panel is restricted to ADMIN role"
    override val toastTopUp get() = "Wallet topped up +10.0 SOL"
    override val toastResetWallet get() = "Wallet reset to 10.0 SOL"
    override val toastBuyRequiredForCallout get() = "Buy the token on the chart to post a trade callout"
    override val toastCalloutAdded get() = "Trade callout posted"
    override val toastLanguageChanged get() = "App language updated"

    override val legalSectionTitle get() = "Legal & Privacy"
    override val legalSectionDesc get() = "Read the Privacy Policy and Terms of Service anytime"
    override val legalPrivacyPolicyBtn get() = "Privacy Policy"
    override val legalTermsOfServiceBtn get() = "Terms of Service"
    override val legalCloseDocBtn get() = "Close Document"
    override val legalConsentBadge get() = "MANDATORY LEGAL CONSENT"
    override val legalConsentTitle get() = "Paper Trading Disclaimer & Terms"
    override val legalConsentDisclaimer get() = "Bravexo Terminal is strictly an educational Paper Trading simulator. No real money is used, all balances and trades are virtual, and nothing in this app constitutes financial or investment advice."
    override val legalConsentChecking get() = "Verifying legal consent status..."
    override val legalConsentCheckboxPrefix get() = "I confirm I have read and accept the"
    override val legalConsentCheckboxAnd get() = "and"
    override val legalConsentConfirmBtn get() = "Accept & Continue"
    override val legalConsentSavingBtn get() = "Saving consent..."
    override val legalConsentSignOutBtn get() = "Decline & Sign Out"
    override val legalConsentSaveError get() = "Failed to save consent in cloud. Please retry."
    override val dangerZoneTitle get() = "Danger Zone"
    override val dangerZoneDesc get() = "Permanently delete your account, cloud profile, and all paper-trading history"
    override val deleteAccountBtn get() = "Delete Account"
    override val deleteDialogBadge get() = "IRREVERSIBLE ACTION"
    override val deleteDialogTitle get() = "Permanently Delete Account?"
    override val deleteDialogBody get() = "This action cannot be undone. Your profile, virtual wallet, simulated trade history, leaderboard stats, access requests, local cache, and Firebase Authentication account will be permanently erased."
    override val deleteConfirmKeyword get() = "DELETE"
    override val deleteConfirmPromptPrefix get() = "To confirm, type"
    override val deleteConfirmInputPlaceholder get() = "Type DELETE to unlock"
    override val deleteConfirmActionBtn get() = "Permanently Delete Account"
    override val deleteProgressCloud get() = "Erasing cloud data from Firestore..."
    override val deleteProgressLocal get() = "Clearing local cache and storage..."
    override val deleteProgressAuth get() = "Deleting Firebase Auth account..."
    override val deleteReauthNotice get() = "For your security, Google requires a fresh sign-in before deleting your account. Tap below to re-authenticate and complete deletion."
    override val deleteReauthBtn get() = "Re-authenticate with Google & Delete"
    override val deleteAccountSuccessBanner get() = "Your account and all associated data have been permanently deleted."
    override val deleteAccountErrorGeneric get() = "Could not complete account deletion"
}

object EnglishStrings : EnglishStringsBase()

object PolishStrings : AppStrings {
    override val lang get() = AppLanguage.PL

    override val navTrenches get() = "Trenches"
    override val navDatabase get() = "Baza Danych"
    override val navCallouts get() = "Callouty"
    override val navAnalyzer get() = "Wykres"
    override val navLeaderboards get() = "Ranking"
    override val navPortfolio get() = "Portfel"
    override val navProfile get() = "Profil"
    override val navAdmin get() = "Panel Admina"
    override val walletTitle get() = "Wirtualny Portfel"
    override val walletSubtitle get() = "SOL + USDC PAPER VAULT"
    override val walletTotalEquity get() = "Laczna wartosc portfela"
    override val walletViewPrefix get() = "Widok"
    override val walletConvertAssets get() = "Konwertuj SOL / USDC / Tokeny"
    override val walletUnrealizedPnl get() = "Niezrealizowany PnL"
    override val walletRealizedPnl get() = "Zrealizowany PnL"
    override val walletPriorityFee get() = "Priorytet oplaty (SOL)"
    override val walletTopUp get() = "Doladuj +10"
    override val walletReset get() = "Resetuj"
    override val walletCloseDesc get() = "Zamknij okno portfela"
    override val statusLive get() = "NA ZYWO"
    override val statusPaused get() = "PAUZA"
    override val statusSync get() = "SYNC"
    override val statusReconnect get() = "LACZENIE"
    override val statusOff get() = "OFFLINE"
    override val pauseFeedDesc get() = "Wstrzymaj feed na zywo"
    override val resumeFeedDesc get() = "Wznow feed na zywo"
    override val swapDesc get() = "Konwertuj SOL i USDC"

    override val authSubtitle get() = "Globalny dostep do terminala tradingowego Bravexo"
    override val authCloudBadge get() = "GLOBALNA CHMURA BRAVEXO"
    override val authStep1Title get() = "Krok 1: Polacz konto Google"
    override val authStep1Desc get() = "Zaloguj sie kontem Google, aby polaczyc sie z globalna baza uzytkownikow, rankingiem i wnioskami."
    override val authContinueGoogle get() = "Sign in with Google"
    override val authSigningInGoogle get() = "Laczenie z Google..."
    override val authConnectedGoogle get() = "Polaczono z Google"
    override val authSwitchGoogle get() = "Zmien konto"
    override val authAdminVerifiedTitle get() = "Zweryfikowany Administrator"
    override val authAdminVerifiedDesc get() = "Twoje konto Google posiada uprawnienia globalnego Administratora Bravexo."
    override val authEnterAdminNow get() = "Wejdz jako Administrator"
    override val authLoginTitle get() = "Logowanie do Terminala"
    override val authLoginSubtitle get() = "Podaj przypisany login lub adres email oraz haslo"
    override val authUsernameOrEmail get() = "Nazwa konta lub email"
    override val authPassword get() = "Haslo"
    override val authShowPassword get() = "Pokaz haslo"
    override val authHidePassword get() = "Ukryj haslo"
    override val authLoginButton get() = "Zaloguj sie"
    override val authCheckingCloud get() = "Weryfikacja w chmurze..."
    override val authNoAccountCta get() = "Nie masz konta? Popros o dostep juz teraz ->"
    override val authRequestTitle get() = "Prosba o dostep do Bravexo"
    override val authRequestSubtitle get() = "Wniosek trafi globalnie do panelu Administratora oraz na kontakt@bravexo.pl"
    override val authRequestedUsername get() = "Preferowana nazwa konta"
    override val authEmailLabel get() = "Adres email"
    override val authNoteOptional get() = "Notatka (opcjonalnie)"
    override val authSubmitRequest get() = "Wyslij wniosek o dostep"
    override val authSendingRequest get() = "Wysylanie wniosku..."
    override val authBackToLogin get() = "Mam juz konto — wroc do logowania"
    override val authRequestSavedTitle get() = "Wniosek zapisano globalnie"
    override val authSendMailCopy get() = "Wyslij kopie mailem"
    override val authMyRequestsTitle get() = "Twoje wyslane wnioski"
    override val authFooterSecurity get() = "Hasla sa chronione szyfrowaniem PBKDF2-SHA256 z losowa sola i zapisywane w chmurze Firestore."
    override val authStatusPending get() = "OCZEKUJE"
    override val authStatusApproved get() = "ZATWIERDZONY"
    override val authStatusRejected get() = "ODRZUCONY"

    override val guestEnterButton get() = "Wejdz jako Gosc (Podglad)"
    override val guestEnterSublabel get() = "Tylko podglad aplikacji — bez mozliwosci tradingu"
    override val guestDisplayName get() = "Gosc"
    override val guestHandle get() = "@gosc"
    override val guestRoleBadge get() = "PODGLAD"
    override val guestBannerText get() = "Tryb Goscia — Tylko Podglad"
    override val guestBannerAction get() = "Zaloguj"
    override val guestPopupBadge get() = "KONTO GOSCIA • PODGLAD"
    override val guestPopupTitle get() = "Korzystasz z konta Goscia"
    override val guestPopupBody get() = "Aktualnie znajdujesz sie w trybie podgladu jako Gosc. Mozesz swobodnie przegladac interfejs aplikacji, tokeny i wykresy, ale dokonywanie trade'ow, konwersji i zapisywanie wynikow jest zablokowane. Aby uzyskac pelny dostep do aplikacji, zalecamy zalogowanie sie i utworzenie konta."
    override val guestPopupBullet1 get() = "Przegladaj Trenches, wykresy na zywo i wyglad terminala"
    override val guestPopupBullet2 get() = "Kupno, sprzedaz, swapy, callouty oraz edycja profilu sa zablokowane"
    override val guestPopupBullet3 get() = "W zakladce Profil mozesz kliknac Sign in with Google, aby utworzyc konto"
    override val guestPopupCheckboxLabel get() = "Zapoznalem sie z powyzsza informacja i rozumiem zasady konta Goscia"
    override val guestPopupContinueBtn get() = "Przejdz dalej (Podglad)"
    override val guestPopupSignInInsteadBtn get() = "Wroc do logowania"
    override val guestProfileCardDesc get() = "Zaloguj sie przez Google, aby wrocic do ekranu logowania i poprosic o utworzenie pelnego konta Bravexo."
    override val guestSignInGoogleBtn get() = "Sign in with Google"
    override val guestSignInGoogleSub get() = "Polacz Google, aby przejsc do logowania i wniosku o konto"
    override val guestExitPreviewBtn get() = "Wyjdz z podgladu Goscia"
    override val guestExitPreviewDesc get() = "Wroc do ekranu logowania i prosby o dostep"
    override val toastGuestReadOnlyBlocked get() = "Konto Goscia sluzy tylko do podgladu. Zaloguj sie, aby wykonywac trade'y."

    override val modeHeaderSub get() = "WYBOR SYMULATORA"
    override val modeRoleAdmin get() = "ADMIN"
    override val modeRoleTrader get() = "TRADER"
    override val modeHeroBadge get() = "WERYFIKACJA TRYBU"
    override val modeHeroTitle get() = "Wybierz rynek tradingowy"
    override val modeHeroDesc get() = "Zaznacz wybrany symulator ponizej, a nastepnie potwierdz wejscie przyciskiem na dole."
    override val modeStep1Label get() = "KROK 1 • ZAZNACZ TRYB"
    override val modeMemecoinTitle get() = "Memecoin Trading"
    override val modeMemecoinSub get() = "Na bazie Pump.fun"
    override val modeMemecoinDesc get() = "Prawdziwe tokeny Solana na zywo, krzywa bondingowa, migracje, wykresy i globalny ranking."
    override val modeMemecoinReady get() = "AKTYWNY"
    override val modeNormalTitle get() = "Normal Trading"
    override val modeNormalSub get() = "Spot / Futures / Rynki klasyczne"
    override val modeNormalDesc get() = "Klasyczne pary kryptowalutowe, zlecenia z limitem, dzwignia i analiza techniczna."
    override val modeUnderConstructionBadge get() = "W BUDOWIE"
    override val modeStep2Label get() = "KROK 2 • POTWIERDZ WEJSCIE"
    override val modeSelectedPrefix get() = "Wybrany tryb"
    override val modeEnterMemecoinBtn get() = "Wejdz do Memecoin Trading"
    override val modeCheckNormalBtn get() = "Sprawdz status Normal Trading"
    override val modeSelectFirstBtn get() = "Wybierz tryb powyzej"
    override val modeLogoutBtn get() = "Wyloguj sie"
    override val modeNormalDialogBadge get() = "W TRAKCIE BUDOWY"
    override val modeNormalDialogTitle get() = "Normal Trading niedostepny"
    override val modeNormalDialogBody get() = "Tryb Normal Trading jest obecnie w budowie i nie jest jeszcze dostepny. Wybierz Memecoin Trading (Pump.fun), aby uruchomic symulator na zywo."
    override val modeUnderstoodBtn get() = "Rozumiem"

    override val trenchesNewPairs get() = "Nowe Pary"
    override val trenchesFinalStretch get() = "Final 65%+"
    override val trenchesMigrated get() = "Zmigrowane"
    override val trenchesSearchPlaceholder get() = "Szukaj tokena, symbolu lub adresu..."
    override val trenchesFiltersBtn get() = "Filtry"
    override val trenchesSavePreset get() = "Zapisz preset"
    override val trenchesNoTokensTitle get() = "Brak tokenow dla obecnych filtrow"
    override val trenchesNoTokensBody get() = "Zmien kryteria filtrowania lub zsynchronizuj najnowsze tokeny z rynku."
    override val trenchesResetFilters get() = "Resetuj filtry"
    override val trenchesSyncNow get() = "Synchronizuj"
    override val trenchesBuyBtn get() = "Kup"
    override val trenchesChartBtn get() = "Wykres"

    override val calloutsTitle get() = "Radar Sygnalow Alpha"
    override val calloutsSubtitle get() = "Callout dodajesz na wykresie po zakupie tokena"
    override val calloutsChartBtn get() = "Wykres"
    override val calloutsHitRate get() = "Skutecznosc 2x+"
    override val calloutsAvgPeak get() = "Sredni szczyt"
    override val calloutsBestCall get() = "Najlepszy call"
    override val calloutsEmptyTitle get() = "Brak aktywnych calloutow"
    override val calloutsEmptyBody get() = "Wejdz na wykres tokena, kup go i dodaj swoj callout na aktywnym trade'ie."
    override val calloutsOpenAnalyzer get() = "Otworz wykres"
    override val calloutsCallMc get() = "MC Call"
    override val calloutsLiveMc get() = "MC Live"
    override val calloutsPeakMc get() = "Szczyt"

    override val analyzerNoToken get() = "Wybierz token z zakladki Trenches, aby otworzyc wykres na zywo."
    override val analyzerAddCallout get() = "Dodaj Callout"
    override val analyzerBuyToCalloutHint get() = "Kup token, aby odblokowac callout"
    override val analyzerCalloutDialogTitle get() = "Dodaj Callout na Trade"
    override val analyzerCalloutNoteLabel get() = "Teza lub komentarz (opcjonalnie)"
    override val analyzerPublishCallout get() = "Opublikuj Callout"
    override val analyzerBuyTab get() = "KUP"
    override val analyzerSellTab get() = "SPRZEDAJ"
    override val analyzerExecuteBuy get() = "Kup teraz"
    override val analyzerExecuteSell get() = "Sprzedaj teraz"
    override val analyzerOpenPosition get() = "Twoja Pozycja"
    override val analyzerLiveTrades get() = "Transakcje Live"
    override val analyzerMyFills get() = "Moje Transakcje"
    override val analyzerCancel get() = "Anuluj"
    override val analyzerSave get() = "Zapisz"

    override val lbTitle get() = "Globalny Ranking"
    override val lbSubtitle get() = "Prawdziwe zarobki traderow Bravexo na zywo"
    override val lbSyncBtn get() = "Sync"
    override val lbYourRank get() = "Twoja pozycja"
    override val lbUnranked get() = "Poza rankingiem"
    override val lbRealTradersCount get() = "aktywnych traderow"
    override val lbSortTotalPnl get() = "Laczny PnL"
    override val lbSortRealized get() = "Zrealizowany"
    override val lbSortWinRate get() = "Win Rate"
    override val lbSortEquity get() = "Kapital"
    override val lbYouBadge get() = "TY"
    override val lbClosedShort get() = "zamk."
    override val lbEquityLabel get() = "Kapital"
    override val lbRealizedShort get() = "Zreal."
    override val lbEmptyTitle get() = "Brak zapisanych wynikow w rankingu"
    override val lbEmptyBody get() = "Ranking pobiera wylacznie prawdziwe wyniki uzytkownikow Bravexo z chmury Firestore. Kliknij Sync lub wykonaj trade, aby pojawic sie na liscie."
    override val lbSyncNowCta get() = "Zapisz moj wynik teraz"
    override val lbPodiumTitle get() = "Top 3 Traderow"
    override val lbRankingsTitle get() = "Klasyfikacja Generalna"

    override val portfolioHeroTag get() = "SKARBIEC PORTFELA"
    override val portfolioConvertBtn get() = "Konwertuj SOL/USDC"
    override val portfolioOpenLiveAccount get() = "Otworz Konto Live"
    override val portfolioSoonBadge get() = "WKROTCE"
    override val portfolioTabPositions get() = "Pozycje"
    override val portfolioTabHistory get() = "Historia"
    override val portfolioTabLogs get() = "Logi"
    override val portfolioNoPositionsTitle get() = "Brak otwartych pozycji"
    override val portfolioNoPositionsBody get() = "Kup dowolny token z Trenches lub Wykresu, aby sledzic pozycje na zywo i sprzedawac jednym kliknieciem."
    override val portfolioFilterAll get() = "Wszystkie"
    override val portfolioFilterBuys get() = "Zakupy"
    override val portfolioFilterSells get() = "Sprzedaze"
    override val portfolioNoHistoryTitle get() = "Brak transakcji w historii"
    override val portfolioNoHistoryBody get() = "Wszystkie Twoje transakcje symulacyjne zapisuja sie trwale w historii portfela."
    override val portfolioNoLogsTitle get() = "Dziennik akcji jest pusty"
    override val portfolioLiveDialogBadge get() = "JESZCZE NAD TYM PRACUJEMY"
    override val portfolioLiveDialogBody get() = "Funkcja otwierania prawdziwego konta Live Trading jest obecnie w trakcie budowy. Wkrotce udostepnimy bezpieczne podpiecie prawdziwych srodkow i egzekucje na mainnecie Solana."
    override val portfolioLeaderboardBanner get() = "Sprawdz swoja pozycje w Globalnym Rankingu"
    override val portfolioLeaderboardOpen get() = "Ranking"

    override val profileTabProfile get() = "Profil"
    override val profileTabSettings get() = "Ustawienia"
    override val profileStatTrades get() = "TRANSAKCJE"
    override val profileStatVolume get() = "WOLUMEN"
    override val profileStatCallouts get() = "CALLOUTY"
    override val profileBadgesTitle get() = "Odznaki Osiagniec"
    override val profilePnlChartTitle get() = "Skumulowany PnL"
    override val profilePnlEmptyChart get() = "Zamknij pierwszy trade, aby zobaczyc krzywa PnL"
    override val profileLogoTitle get() = "Gablota Logo Bravexo"
    override val profileLogoDesc get() = "Oficjalne animowane logo bravexo.pl z eksportem HD (1080x1080 PNG)"
    override val profilePrismAura get() = "Aura pryzmatu"
    override val profileRotationSpeed get() = "Predkosc rotacji"
    override val profileNeonGlow get() = "Neonowy polysk"
    override val profileExportPng get() = "Eksportuj PNG"
    override val profileShareLogo get() = "Udostepnij"
    override val profileLogoSaved get() = "Zapisano logo HD w Galerii (Pictures/Bravexo)"
    override val profileLogoSaveError get() = "Nie udalo sie zapisac pliku PNG"
    override val profileAdminShortcutTitle get() = "Panel Administratora"
    override val profileAdminShortcutPending get() = "oczekujacych wnioskow — zarzadzaj kontami"
    override val profileAdminShortcutIdle get() = "Zarzadzaj globalnymi kontami, wnioskami i rolami"
    override val profileOpenBtn get() = "Otworz"
    override val profileEditTitle get() = "Edytuj Profil Tradera"
    override val profileDisplayNameLabel get() = "Nazwa konta (zawsze edytowalna)"
    override val profileDisplayNameHint get() = "Mozesz zmieniac nazwe konta w dowolnym momencie."
    override val profileHandleLabel get() = "Nazwa @handle (raz na 7 dni)"
    override val profileHandleAvailableHint get() = "Mozesz teraz zmienic @handle. Po zmianie kolejna bedzie mozliwa za 7 dni."
    override val profileHandleCooldownHint get() = "Zmiana @handle zablokowana — dostepna za"
    override val profileBioLabel get() = "Opis / Bio"
    override val profileEditBtnDesc get() = "Edytuj profil"
    override val profileAvatarPickerDesc get() = "Zmien zdjecie profilowe"
    override val badgeFirstFillTitle get() = "Pierwszy Ruch"
    override val badgeFirstFillDesc get() = "Pierwszy trade"
    override val badgeGreenLockTitle get() = "Na Plusie"
    override val badgeGreenLockDesc get() = "Zyskowny sell"
    override val badgeMoonshotTitle get() = "Moonshot 2x+"
    override val badgeMoonshotDesc get() = "ROI min. +100%"
    override val badgeCalloutProTitle get() = "Callout Pro"
    override val badgeCalloutProDesc get() = "Wlasny callout"
    override val badgeHighRollerTitle get() = "High Roller"
    override val badgeHighRollerDesc get() = "Wolumen 10+ SOL"
    override val badgeVeteranTitle get() = "Weteran"
    override val badgeVeteranDesc get() = "Min. 10 transakcji"

    override val settingsLanguageTitle get() = "Jezyk Aplikacji"
    override val settingsLanguageDesc get() = "Automatyczne wykrywanie kraju lub reczny wybor jezyka"
    override val settingsDetectedRegion get() = "Wykryty region"
    override val settingsScanningRegion get() = "Skanowanie lokalizacji..."
    override val settingsRescanRegion get() = "Skanuj"
    override val settingsAutoOptionLabel get() = "Auto (Lokalizacja)"
    override val settingsAccountInfoTitle get() = "Informacje o Koncie"
    override val settingsAccountInfoDesc get() = "Prywatne dane logowania i status konta Bravexo"
    override val settingsFieldLogin get() = "Login konta"
    override val settingsFieldHandle get() = "Aktualny @handle"
    override val settingsFieldEmail get() = "Adres email"
    override val settingsFieldRole get() = "Rola w systemie"
    override val settingsFieldGoogleAccount get() = "Konto Google Cloud"
    override val settingsFieldHandleCooldown get() = "Zmiana @handle"
    override val settingsHandleReadyNow get() = "Dostepna teraz"
    override val settingsPreferencesTitle get() = "Preferencje Terminala"
    override val settingsCurrencyLabel get() = "Waluta wyswietlania"
    override val settingsCurrencyDesc get() = "Przelacz widok portfela i cen miedzy SOL a USD ($)"
    override val settingsAutoClipsTitle get() = "Auto-odtwarzanie klipow"
    override val settingsAutoClipsDesc get() = "Pokazuj animowany klip po kazdym zamknieciu pozycji"
    override val settingsClipSfxTitle get() = "Efekty dzwiekowe (SFX)"
    override val settingsClipSfxDesc get() = "Dzwieki dla Moonshot, Zysku, Break-Even i Rekt"
    override val settingsSwitchSimulator get() = "Zmien tryb symulatora"
    override val settingsSwitchSimulatorDesc get() = "Wroc do wyboru Memecoin Trading / Normal Trading"
    override val settingsSessionTitle get() = "Sesja i Bezpieczenstwo"
    override val settingsLogoutButton get() = "Wyloguj sie z Bravexo"
    override val settingsLogoutDesc get() = "Zakoncz aktywna sesje na tym urzadzeniu"

    override val adminTitle get() = "Panel Administratora"
    override val adminSubtitle get() = "Globalne konta, wnioski i powiadomienia Firestore"
    override val adminKpiAccounts get() = "Konta"
    override val adminKpiAdmins get() = "Admini"
    override val adminKpiRequests get() = "Wnioski"
    override val adminKpiRanking get() = "Ranking"
    override val adminTabNotifications get() = "Powiadomienia"
    override val adminTabRequests get() = "Wnioski"
    override val adminTabUsers get() = "Uzytkownicy"
    override val adminCreateUserBtn get() = "Nowe konto"
    override val adminRotatePassBtn get() = "Haslo glowne"

    override val dbTitle get() = "Baza Tokenow SQLite"
    override val dbDeepSyncBtn get() = "Deep Sync"

    override val toastProfileSaved get() = "Zapisano profil tradera"
    override val toastHandleCooldownBlocked get() = "Nazwe @handle mozesz zmienic raz na 7 dni. Pozostalo:"
    override val toastHandleInvalid get() = "Nieprawidlowy @handle (3-32 znaki: litery, cyfry, ., _, -)"
    override val toastLeaderboardSynced get() = "Zsynchronizowano Twoj wynik w globalnym rankingu"
    override val toastLeaderboardSyncError get() = "Blad synchronizacji rankingu"
    override val toastSignedOut get() = "Wylogowano z Bravexo Terminal"
    override val toastAdminOnlyDb get() = "Zakladka Baza Danych jest dostepna tylko dla Administratorow"
    override val toastAdminOnlyPanel get() = "Panel Administratora jest dostepny tylko dla roli ADMIN"
    override val toastTopUp get() = "Doladowano portfel +10.0 SOL"
    override val toastResetWallet get() = "Portfel zresetowany do 10.0 SOL"
    override val toastBuyRequiredForCallout get() = "Kup token na wykresie, aby dodac callout na ten trade"
    override val toastCalloutAdded get() = "Dodano callout na trade"
    override val toastLanguageChanged get() = "Zmieniono jezyk aplikacji"

    override val legalSectionTitle get() = "Dokumenty Prawne"
    override val legalSectionDesc get() = "Pelna Polityka Prywatnosci oraz Regulamin aplikacji"
    override val legalPrivacyPolicyBtn get() = "Polityka Prywatnosci"
    override val legalTermsOfServiceBtn get() = "Regulamin (ToS)"
    override val legalCloseDocBtn get() = "Zamknij dokument"
    override val legalConsentBadge get() = "WYMAGANA AKCEPTACJA"
    override val legalConsentTitle get() = "Symulator Paper Trading i Regulamin"
    override val legalConsentDisclaimer get() = "Bravexo Terminal to wylacznie edukacyjny symulator paper trading bez uzycia prawdziwych pieniedzy. Wszystkie salda i transakcje sa wirtualne, a aplikacja nie stanowi porady finansowej ani inwestycyjnej."
    override val legalConsentChecking get() = "Sprawdzanie statusu zgody w chmurze..."
    override val legalConsentCheckboxPrefix get() = "Oswiadczam, ze zapoznalem/am sie i akceptuje"
    override val legalConsentCheckboxAnd get() = "oraz"
    override val legalConsentConfirmBtn get() = "Akceptuje i wchodze"
    override val legalConsentSavingBtn get() = "Zapisywanie zgody..."
    override val legalConsentSignOutBtn get() = "Nie zgadzam sie — Wyloguj"
    override val legalConsentSaveError get() = "Nie udalo sie zapisac zgody w chmurze. Sprobuj ponownie."
    override val dangerZoneTitle get() = "Strefa Niebezpieczna"
    override val dangerZoneDesc get() = "Trwale usun swoje konto, profil w chmurze oraz cala historie symulacji"
    override val deleteAccountBtn get() = "Usun konto"
    override val deleteDialogBadge get() = "OPERACJA NIEODWRACALNA"
    override val deleteDialogTitle get() = "Trwale usunac konto?"
    override val deleteDialogBody get() = "Ta operacja jest nieodwracalna. Twój profil, wirtualny portfel, historia symulowanych transakcji, ranking, wnioski o dostep, pamiec lokalna oraz konto Firebase Authentication zostana trwale skasowane."
    override val deleteConfirmKeyword get() = "USUŃ"
    override val deleteConfirmPromptPrefix get() = "Aby potwierdzic, wpisz"
    override val deleteConfirmInputPlaceholder get() = "Wpisz USUŃ, aby odblokowac"
    override val deleteConfirmActionBtn get() = "Trwale usun konto"
    override val deleteProgressCloud get() = "Usuwanie danych z chmury Firestore..."
    override val deleteProgressLocal get() = "Czyszczenie lokalnej pamieci i cache..."
    override val deleteProgressAuth get() = "Usuwanie konta Firebase Auth..."
    override val deleteReauthNotice get() = "Ze wzgledow bezpieczenstwa wymagane jest swieze potwierdzenie konta Google przed jego usunieciem. Kliknij ponizej, aby potwierdzic tozsamosc i dokonczyc usuwanie."
    override val deleteReauthBtn get() = "Potwierdz Google i usun konto"
    override val deleteAccountSuccessBanner get() = "Twoje konto oraz wszystkie powiazane dane zostaly trwale usuniete."
    override val deleteAccountErrorGeneric get() = "Nie udalo sie dokonczyc usuwania konta"
}

object GermanStrings : AppStrings {
    override val lang get() = AppLanguage.DE

    override val navTrenches get() = "Trenches"
    override val navDatabase get() = "Datenbank"
    override val navCallouts get() = "Callouts"
    override val navAnalyzer get() = "Chart"
    override val navLeaderboards get() = "Rangliste"
    override val navPortfolio get() = "Portfolio"
    override val navProfile get() = "Profil"
    override val navAdmin get() = "Admin-Panel"
    override val walletTitle get() = "Virtuelle Wallet"
    override val walletSubtitle get() = "SOL + USDC PAPER VAULT"
    override val walletTotalEquity get() = "Gesamtwert Portfolio"
    override val walletViewPrefix get() = "Ansicht"
    override val walletConvertAssets get() = "SOL / USDC / Token tauschen"
    override val walletUnrealizedPnl get() = "Nicht realisierter PnL"
    override val walletRealizedPnl get() = "Realisierter PnL"
    override val walletPriorityFee get() = "Prioritatsgebuhr (SOL)"
    override val walletTopUp get() = "Aufladen +10"
    override val walletReset get() = "Zurucksetzen"
    override val walletCloseDesc get() = "Wallet-Fenster schliessen"
    override val statusLive get() = "LIVE"
    override val statusPaused get() = "PAUSE"
    override val statusSync get() = "SYNC"
    override val statusReconnect get() = "VERBINDEN"
    override val statusOff get() = "OFFLINE"
    override val pauseFeedDesc get() = "Live-Feed pausieren"
    override val resumeFeedDesc get() = "Live-Feed fortsetzen"
    override val swapDesc get() = "SOL und USDC tauschen"

    override val authSubtitle get() = "Globaler Zugang zum Bravexo Trading Terminal"
    override val authCloudBadge get() = "BRAVEXO GLOBALE CLOUD"
    override val authStep1Title get() = "Schritt 1: Google-Konto verbinden"
    override val authStep1Desc get() = "Melde dich mit Google an, um die globale Benutzerdatenbank, Rangliste und Zugangsanfragen zu verbinden."
    override val authContinueGoogle get() = "Mit Google anmelden"
    override val authSigningInGoogle get() = "Verbinde mit Google..."
    override val authConnectedGoogle get() = "Mit Google verbunden"
    override val authSwitchGoogle get() = "Wechseln"
    override val authAdminVerifiedTitle get() = "Verifizierter Administrator"
    override val authAdminVerifiedDesc get() = "Dein Google-Konto besitzt globale Bravexo-Administratorrechte."
    override val authEnterAdminNow get() = "Als Administrator eintreten"
    override val authLoginTitle get() = "Terminal-Anmeldung"
    override val authLoginSubtitle get() = "Gib deinen Benutzernamen oder deine E-Mail sowie dein Passwort ein"
    override val authUsernameOrEmail get() = "Benutzername oder E-Mail"
    override val authPassword get() = "Passwort"
    override val authShowPassword get() = "Passwort anzeigen"
    override val authHidePassword get() = "Passwort ausblenden"
    override val authLoginButton get() = "Anmelden"
    override val authCheckingCloud get() = "Prufe in der Cloud..."
    override val authNoAccountCta get() = "Kein Konto? Jetzt Zugang anfordern ->"
    override val authRequestTitle get() = "Zugang zu Bravexo anfordern"
    override val authRequestSubtitle get() = "Anfragen werden global an das Admin-Panel und kontakt@bravexo.pl gesendet"
    override val authRequestedUsername get() = "Gewunschter Benutzername"
    override val authEmailLabel get() = "E-Mail-Adresse"
    override val authNoteOptional get() = "Notiz (optional)"
    override val authSubmitRequest get() = "Zugangsanfrage senden"
    override val authSendingRequest get() = "Anfrage wird gesendet..."
    override val authBackToLogin get() = "Bereits ein Konto? Zuruck zur Anmeldung"
    override val authRequestSavedTitle get() = "Anfrage global gespeichert"
    override val authSendMailCopy get() = "Kopie per E-Mail senden"
    override val authMyRequestsTitle get() = "Deine gesendeten Anfragen"
    override val authFooterSecurity get() = "Passworter werden mit gesalzenem PBKDF2-SHA256 geschutzt und global in Firestore gespeichert."
    override val authStatusPending get() = "AUSSTEHEND"
    override val authStatusApproved get() = "GENEHMIGT"
    override val authStatusRejected get() = "ABGELEHNT"

    override val guestEnterButton get() = "Als Gast fortfahren (Vorschau)"
    override val guestEnterSublabel get() = "Nur Vorschau — Trading deaktiviert"
    override val guestDisplayName get() = "Gast"
    override val guestHandle get() = "@gast"
    override val guestRoleBadge get() = "VORSCHAU"
    override val guestBannerText get() = "Gast-Vorschau — Nur Ansicht"
    override val guestBannerAction get() = "Anmelden"
    override val guestPopupBadge get() = "GAST-VORSCHAU"
    override val guestPopupTitle get() = "Du nutzt ein Gastkonto"
    override val guestPopupBody get() = "Du befindest dich im schreibgeschutzten Vorschaumodus. Du kannst das Terminal, Live-Token und Charts ansehen, aber Trading und Kontoaktionen sind gesperrt. Fur vollen Zugriff empfehlen wir die Anmeldung und Kontoerstellung."
    override val guestPopupBullet1 get() = "Trenches, Live-Charts und Terminal-Design frei erkunden"
    override val guestPopupBullet2 get() = "Kaufen, Verkaufen, Swaps, Callouts und Profilbearbeitung sind gesperrt"
    override val guestPopupBullet3 get() = "Jederzeit im Profil mit Google anmelden, um vollen Zugang anzufordern"
    override val guestPopupCheckboxLabel get() = "Ich habe diesen Hinweis gelesen und verstanden, dass der Gastmodus nur eine Vorschau ist"
    override val guestPopupContinueBtn get() = "Weiter zur Vorschau"
    override val guestPopupSignInInsteadBtn get() = "Zur Anmeldung"
    override val guestProfileCardDesc get() = "Melde dich mit Google an, um zur Anmeldeseite zuruckzukehren und ein vollstandiges Bravexo-Konto anzufordern."
    override val guestSignInGoogleBtn get() = "Mit Google anmelden"
    override val guestSignInGoogleSub get() = "Google verbinden fur Anmeldung und Kontoanfrage"
    override val guestExitPreviewBtn get() = "Gast-Vorschau verlassen"
    override val guestExitPreviewDesc get() = "Zuruck zur Anmeldung und Zugangsanfrage"
    override val toastGuestReadOnlyBlocked get() = "Gast-Vorschau ist schreibgeschutzt. Melde dich an, um zu handeln."

    override val modeHeaderSub get() = "SIMULATOR-AUSWAHL"
    override val modeRoleAdmin get() = "ADMIN"
    override val modeRoleTrader get() = "TRADER"
    override val modeHeroBadge get() = "MODUS-PRUFUNG"
    override val modeHeroTitle get() = "Trading-Markt wahlen"
    override val modeHeroDesc get() = "Wahle unten einen Simulator aus und bestatige den Einstieg uber die Schaltflache."
    override val modeStep1Label get() = "SCHRITT 1 • MODUS WAHLEN"
    override val modeMemecoinTitle get() = "Memecoin Trading"
    override val modeMemecoinSub get() = "Auf Basis von Pump.fun"
    override val modeMemecoinDesc get() = "Echte Solana-Memecoins live, Bonding-Kurven, Migrationen, interaktive Charts und globale Ranglisten."
    override val modeMemecoinReady get() = "VERFUGBAR"
    override val modeNormalTitle get() = "Normal Trading"
    override val modeNormalSub get() = "Spot / Futures / Klassische Markte"
    override val modeNormalDesc get() = "Klassische Krypto-Paare, Limit-Orders, Hebel und technische Analyse."
    override val modeUnderConstructionBadge get() = "IN ARBEIT"
    override val modeStep2Label get() = "SCHRITT 2 • EINSTIEG BESTATIGEN"
    override val modeSelectedPrefix get() = "Gewahlter Modus"
    override val modeEnterMemecoinBtn get() = "Memecoin Trading starten"
    override val modeCheckNormalBtn get() = "Status von Normal Trading prufen"
    override val modeSelectFirstBtn get() = "Wahle oben einen Modus"
    override val modeLogoutBtn get() = "Abmelden"
    override val modeNormalDialogBadge get() = "IN ARBEIT"
    override val modeNormalDialogTitle get() = "Normal Trading nicht verfugbar"
    override val modeNormalDialogBody get() = "Normal Trading befindet sich derzeit noch im Aufbau. Wahle Memecoin Trading (Pump.fun), um den Live-Simulator zu starten."
    override val modeUnderstoodBtn get() = "Verstanden"

    override val trenchesNewPairs get() = "Neue Paare"
    override val trenchesFinalStretch get() = "Finale 65%+"
    override val trenchesMigrated get() = "Migriert"
    override val trenchesSearchPlaceholder get() = "Token, Symbol oder Mint suchen..."
    override val trenchesFiltersBtn get() = "Filter"
    override val trenchesSavePreset get() = "Preset speichern"
    override val trenchesNoTokensTitle get() = "Keine Token fur aktuelle Filter"
    override val trenchesNoTokensBody get() = "Passe deine Filtereinstellungen an oder synchronisiere die neuesten Live-Markte."
    override val trenchesResetFilters get() = "Filter zurucksetzen"
    override val trenchesSyncNow get() = "Jetzt synchronisieren"
    override val trenchesBuyBtn get() = "Kaufen"
    override val trenchesChartBtn get() = "Chart"

    override val calloutsTitle get() = "Alpha-Signalradar"
    override val calloutsSubtitle get() = "Callouts werden nach dem Kauf direkt im Chart erstellt"
    override val calloutsChartBtn get() = "Chart"
    override val calloutsHitRate get() = "2x+ Trefferquote"
    override val calloutsAvgPeak get() = "Durchschn. Hoch"
    override val calloutsBestCall get() = "Bester Call"
    override val calloutsEmptyTitle get() = "Noch keine Callouts"
    override val calloutsEmptyBody get() = "Offne einen Token-Chart, kaufe eine Position und veroffentliche deinen Callout direkt auf dem Trade."
    override val calloutsOpenAnalyzer get() = "Chart offnen"
    override val calloutsCallMc get() = "Call MC"
    override val calloutsLiveMc get() = "Live MC"
    override val calloutsPeakMc get() = "Hoch"

    override val analyzerNoToken get() = "Wahle einen Token in Trenches aus, um den Live-Chart zu offnen."
    override val analyzerAddCallout get() = "Callout erstellen"
    override val analyzerBuyToCalloutHint get() = "Kaufe diesen Token, um Trade-Callouts freizuschalten"
    override val analyzerCalloutDialogTitle get() = "Trade-Callout erstellen"
    override val analyzerCalloutNoteLabel get() = "These oder Notiz (optional)"
    override val analyzerPublishCallout get() = "Callout veroffentlichen"
    override val analyzerBuyTab get() = "KAUFEN"
    override val analyzerSellTab get() = "VERKAUFEN"
    override val analyzerExecuteBuy get() = "Jetzt kaufen"
    override val analyzerExecuteSell get() = "Jetzt verkaufen"
    override val analyzerOpenPosition get() = "Deine Position"
    override val analyzerLiveTrades get() = "Live-Trades"
    override val analyzerMyFills get() = "Meine Trades"
    override val analyzerCancel get() = "Abbrechen"
    override val analyzerSave get() = "Speichern"

    override val lbTitle get() = "Globale Rangliste"
    override val lbSubtitle get() = "Echte Ergebnisse der Bravexo-Trader in Echtzeit"
    override val lbSyncBtn get() = "Sync"
    override val lbYourRank get() = "Dein Rang"
    override val lbUnranked get() = "Ohne Rang"
    override val lbRealTradersCount get() = "aktive Trader"
    override val lbSortTotalPnl get() = "Gesamt-PnL"
    override val lbSortRealized get() = "Realisiert"
    override val lbSortWinRate get() = "Gewinnquote"
    override val lbSortEquity get() = "Kapital"
    override val lbYouBadge get() = "DU"
    override val lbClosedShort get() = "geschl."
    override val lbEquityLabel get() = "Kapital"
    override val lbRealizedShort get() = "Real."
    override val lbEmptyTitle get() = "Noch keine Ranglisteneintrage"
    override val lbEmptyBody get() = "Die Rangliste zeigt 100% echte Paper-Trading-Ergebnisse aus Firestore. Tippe auf Sync oder schliesse einen Trade ab."
    override val lbSyncNowCta get() = "Ergebnis jetzt synchronisieren"
    override val lbPodiumTitle get() = "Top 3 Trader"
    override val lbRankingsTitle get() = "Gesamtrangliste"

    override val portfolioHeroTag get() = "KAPITAL-TRESOR"
    override val portfolioConvertBtn get() = "SOL/USDC tauschen"
    override val portfolioOpenLiveAccount get() = "Live-Konto eroffnen"
    override val portfolioSoonBadge get() = "BALD"
    override val portfolioTabPositions get() = "Positionen"
    override val portfolioTabHistory get() = "Verlauf"
    override val portfolioTabLogs get() = "Protokoll"
    override val portfolioNoPositionsTitle get() = "Keine offenen Positionen"
    override val portfolioNoPositionsBody get() = "Kaufe einen Token in Trenches oder im Chart, um offene Positionen live zu verfolgen."
    override val portfolioFilterAll get() = "Alle"
    override val portfolioFilterBuys get() = "Kaufe"
    override val portfolioFilterSells get() = "Verkaufe"
    override val portfolioNoHistoryTitle get() = "Noch kein Handelsverlauf"
    override val portfolioNoHistoryBody get() = "Alle simulierten Trades werden dauerhaft im Portfolio-Verlauf gespeichert."
    override val portfolioNoLogsTitle get() = "Aktionsprotokoll ist leer"
    override val portfolioLiveDialogBadge get() = "NOCH IN ENTWICKLUNG"
    override val portfolioLiveDialogBody get() = "Die Eroffnung eines echten Live-Trading-Kontos befindet sich noch in Entwicklung. Bald ermoglichen wir echte Wallet-Anbindung und Solana-Mainnet-Ausfuhrung."
    override val portfolioLeaderboardBanner get() = "Prufe deinen Rang in der globalen Rangliste"
    override val portfolioLeaderboardOpen get() = "Offnen"

    override val profileTabProfile get() = "Profil"
    override val profileTabSettings get() = "Einstellungen"
    override val profileStatTrades get() = "TRADES"
    override val profileStatVolume get() = "VOLUMEN"
    override val profileStatCallouts get() = "CALLOUTS"
    override val profileBadgesTitle get() = "Erfolgsabzeichen"
    override val profilePnlChartTitle get() = "Kumulierter PnL"
    override val profilePnlEmptyChart get() = "Schliesse deinen ersten Trade ab, um die PnL-Kurve zu sehen"
    override val profileLogoTitle get() = "Bravexo Logo-Vitrine"
    override val profileLogoDesc get() = "Offizielles animiertes bravexo.pl-Emblem mit HD-Export (1080x1080 PNG)"
    override val profilePrismAura get() = "Prisma-Aura"
    override val profileRotationSpeed get() = "Rotationsgeschwindigkeit"
    override val profileNeonGlow get() = "Neon-Glanz"
    override val profileExportPng get() = "PNG exportieren"
    override val profileShareLogo get() = "Teilen"
    override val profileLogoSaved get() = "HD-Logo in der Galerie gespeichert (Pictures/Bravexo)"
    override val profileLogoSaveError get() = "PNG-Datei konnte nicht gespeichert werden"
    override val profileAdminShortcutTitle get() = "Admin-Panel"
    override val profileAdminShortcutPending get() = "offene Anfragen — Konten verwalten"
    override val profileAdminShortcutIdle get() = "Globale Konten, Anfragen und Rollen verwalten"
    override val profileOpenBtn get() = "Offnen"
    override val profileEditTitle get() = "Trader-Profil bearbeiten"
    override val profileDisplayNameLabel get() = "Kontoname (jederzeit anderbar)"
    override val profileDisplayNameHint get() = "Du kannst deinen Kontonamen jederzeit andern."
    override val profileHandleLabel get() = "@handle (einmal alle 7 Tage)"
    override val profileHandleAvailableHint get() = "Du kannst dein @handle jetzt andern. Die nachste Anderung ist nach 7 Tagen moglich."
    override val profileHandleCooldownHint get() = "@handle gesperrt — nachste Anderung in"
    override val profileBioLabel get() = "Bio"
    override val profileEditBtnDesc get() = "Profil bearbeiten"
    override val profileAvatarPickerDesc get() = "Profilbild andern"
    override val badgeFirstFillTitle get() = "Erster Trade"
    override val badgeFirstFillDesc get() = "Erste Ausfuhrung"
    override val badgeGreenLockTitle get() = "Im Plus"
    override val badgeGreenLockDesc get() = "Gewinnbringender Verkauf"
    override val badgeMoonshotTitle get() = "Moonshot 2x+"
    override val badgeMoonshotDesc get() = "ROI min. +100%"
    override val badgeCalloutProTitle get() = "Callout Pro"
    override val badgeCalloutProDesc get() = "Eigener Callout"
    override val badgeHighRollerTitle get() = "High Roller"
    override val badgeHighRollerDesc get() = "10+ SOL Volumen"
    override val badgeVeteranTitle get() = "Veteran"
    override val badgeVeteranDesc get() = "10+ Trades"

    override val settingsLanguageTitle get() = "App-Sprache"
    override val settingsLanguageDesc get() = "Automatische Lander-Erkennung oder manuelle Wahl"
    override val settingsDetectedRegion get() = "Erkannte Region"
    override val settingsScanningRegion get() = "Standort wird gescannt..."
    override val settingsRescanRegion get() = "Scannen"
    override val settingsAutoOptionLabel get() = "Auto (Standort)"
    override val settingsAccountInfoTitle get() = "Kontoinformationen"
    override val settingsAccountInfoDesc get() = "Private Anmeldedaten und Bravexo-Kontostatus"
    override val settingsFieldLogin get() = "Konto-Login"
    override val settingsFieldHandle get() = "Aktuelles @handle"
    override val settingsFieldEmail get() = "E-Mail-Adresse"
    override val settingsFieldRole get() = "Kontorolle"
    override val settingsFieldGoogleAccount get() = "Google-Cloud-Konto"
    override val settingsFieldHandleCooldown get() = "@handle-Sperre"
    override val settingsHandleReadyNow get() = "Jetzt verfugbar"
    override val settingsPreferencesTitle get() = "Terminal-Einstellungen"
    override val settingsCurrencyLabel get() = "Anzeigewahrung"
    override val settingsCurrencyDesc get() = "Portfolio und Token-Preise zwischen SOL und USD ($) umschalten"
    override val settingsAutoClipsTitle get() = "Trade-Clips automatisch abspielen"
    override val settingsAutoClipsDesc get() = "Animierten Clip nach jedem geschlossenen Trade abspielen"
    override val settingsClipSfxTitle get() = "Soundeffekte (SFX)"
    override val settingsClipSfxDesc get() = "Audioeffekte fur Moonshot, Gewinn, Break-Even und Rekt"
    override val settingsSwitchSimulator get() = "Simulator-Modus wechseln"
    override val settingsSwitchSimulatorDesc get() = "Zuruck zur Auswahl Memecoin Trading / Normal Trading"
    override val settingsSessionTitle get() = "Sitzung & Sicherheit"
    override val settingsLogoutButton get() = "Von Bravexo abmelden"
    override val settingsLogoutDesc get() = "Aktive Sitzung auf diesem Gerat beenden"

    override val adminTitle get() = "Admin-Panel"
    override val adminSubtitle get() = "Globale Konten, Anfragen und Firestore-Meldungen"
    override val adminKpiAccounts get() = "Konten"
    override val adminKpiAdmins get() = "Admins"
    override val adminKpiRequests get() = "Anfragen"
    override val adminKpiRanking get() = "Rangliste"
    override val adminTabNotifications get() = "Meldungen"
    override val adminTabRequests get() = "Anfragen"
    override val adminTabUsers get() = "Benutzer"
    override val adminCreateUserBtn get() = "Neues Konto"
    override val adminRotatePassBtn get() = "Hauptschlussel"

    override val dbTitle get() = "SQLite Token-Tresor"
    override val dbDeepSyncBtn get() = "Deep Sync"

    override val toastProfileSaved get() = "Trader-Profil gespeichert"
    override val toastHandleCooldownBlocked get() = "@handle kann nur alle 7 Tage geandert werden. Verbleibend:"
    override val toastHandleInvalid get() = "Ungultiges @handle (3-32 Zeichen: Buchstaben, Zahlen, ., _, -)"
    override val toastLeaderboardSynced get() = "Dein Ergebnis wurde mit der globalen Rangliste synchronisiert"
    override val toastLeaderboardSyncError get() = "Rangliste konnte nicht synchronisiert werden"
    override val toastSignedOut get() = "Von Bravexo Terminal abgemeldet"
    override val toastAdminOnlyDb get() = "Die Datenbank-Ansicht ist nur fur Administratoren"
    override val toastAdminOnlyPanel get() = "Das Admin-Panel ist nur fur die ADMIN-Rolle"
    override val toastTopUp get() = "Wallet um +10.0 SOL aufgeladen"
    override val toastResetWallet get() = "Wallet auf 10.0 SOL zuruckgesetzt"
    override val toastBuyRequiredForCallout get() = "Kaufe den Token im Chart, um einen Trade-Callout zu erstellen"
    override val toastCalloutAdded get() = "Trade-Callout veroffentlicht"
    override val toastLanguageChanged get() = "App-Sprache aktualisiert"

    override val legalSectionTitle get() = "Rechtliches & Datenschutz"
    override val legalSectionDesc get() = "Datenschutzerklarung und Nutzungsbedingungen jederzeit einsehen"
    override val legalPrivacyPolicyBtn get() = "Datenschutz"
    override val legalTermsOfServiceBtn get() = "Nutzungsbedingungen"
    override val legalCloseDocBtn get() = "Dokument schliessen"
    override val legalConsentBadge get() = "PFLICHTZUSTIMMUNG"
    override val legalConsentTitle get() = "Paper-Trading-Hinweis & Bedingungen"
    override val legalConsentDisclaimer get() = "Bravexo Terminal ist ausschliesslich ein Paper-Trading-Simulator ohne echtes Geld. Alle Guthaben und Trades sind virtuell und stellen keine Finanz- oder Anlageberatung dar."
    override val legalConsentChecking get() = "Prufe Zustimmungsstatus in der Cloud..."
    override val legalConsentCheckboxPrefix get() = "Ich habe Folgendes gelesen und akzeptiere:"
    override val legalConsentCheckboxAnd get() = "und"
    override val legalConsentConfirmBtn get() = "Akzeptieren & Fortfahren"
    override val legalConsentSavingBtn get() = "Zustimmung wird gespeichert..."
    override val legalConsentSignOutBtn get() = "Ablehnen & Abmelden"
    override val legalConsentSaveError get() = "Zustimmung konnte nicht gespeichert werden. Bitte erneut versuchen."
    override val dangerZoneTitle get() = "Gefahrenzone"
    override val dangerZoneDesc get() = "Losche dein Konto, Cloud-Profil und alle Paper-Trading-Daten dauerhaft"
    override val deleteAccountBtn get() = "Konto loschen"
    override val deleteDialogBadge get() = "UNWIDERRUFLICHE AKTION"
    override val deleteDialogTitle get() = "Konto dauerhaft loschen?"
    override val deleteDialogBody get() = "Dieser Vorgang kann nicht ruckgangig gemacht werden. Dein Profil, deine virtuelle Wallet, die gesamte Handelsgeschichte, Ranglisteneintrage, der lokale Cache und dein Firebase-Konto werden dauerhaft geloscht."
    override val deleteConfirmKeyword get() = "LÖSCHEN"
    override val deleteConfirmPromptPrefix get() = "Zur Bestatigung tippe"
    override val deleteConfirmInputPlaceholder get() = "LÖSCHEN eingeben"
    override val deleteConfirmActionBtn get() = "Konto endgultig loschen"
    override val deleteProgressCloud get() = "Losche Cloud-Daten in Firestore..."
    override val deleteProgressLocal get() = "Leere lokalen Speicher und Cache..."
    override val deleteProgressAuth get() = "Losche Firebase-Auth-Konto..."
    override val deleteReauthNotice get() = "Aus Sicherheitsgrunden erfordert Google eine erneute Anmeldung vor dem Loschen des Kontos. Tippe unten, um dich neu zu bestatigen und das Loschen abzuschliessen."
    override val deleteReauthBtn get() = "Mit Google bestatigen & loschen"
    override val deleteAccountSuccessBanner get() = "Dein Konto und alle zugehorigen Daten wurden dauerhaft geloscht."
    override val deleteAccountErrorGeneric get() = "Kontoloschung konnte nicht abgeschlossen werden"
}

object SpanishStrings : AppStrings {
    override val lang get() = AppLanguage.ES

    override val navTrenches get() = "Trenches"
    override val navDatabase get() = "Base de Datos"
    override val navCallouts get() = "Callouts"
    override val navAnalyzer get() = "Grafico"
    override val navLeaderboards get() = "Clasificacion"
    override val navPortfolio get() = "Portafolio"
    override val navProfile get() = "Perfil"
    override val navAdmin get() = "Panel Admin"
    override val walletTitle get() = "Cartera Virtual"
    override val walletSubtitle get() = "SOL + USDC PAPER VAULT"
    override val walletTotalEquity get() = "Valor Total del Portafolio"
    override val walletViewPrefix get() = "Vista"
    override val walletConvertAssets get() = "Convertir SOL / USDC / Tokens"
    override val walletUnrealizedPnl get() = "PnL no realizado"
    override val walletRealizedPnl get() = "PnL realizado"
    override val walletPriorityFee get() = "Tarifa de prioridad (SOL)"
    override val walletTopUp get() = "Recargar +10"
    override val walletReset get() = "Reiniciar"
    override val walletCloseDesc get() = "Cerrar ventana de cartera"
    override val statusLive get() = "EN VIVO"
    override val statusPaused get() = "PAUSA"
    override val statusSync get() = "SYNC"
    override val statusReconnect get() = "CONECTANDO"
    override val statusOff get() = "OFFLINE"
    override val pauseFeedDesc get() = "Pausar feed en vivo"
    override val resumeFeedDesc get() = "Reanudar feed en vivo"
    override val swapDesc get() = "Convertir SOL y USDC"

    override val authSubtitle get() = "Acceso global al Terminal de Trading Bravexo"
    override val authCloudBadge get() = "NUBE GLOBAL BRAVEXO"
    override val authStep1Title get() = "Paso 1: Conectar cuenta de Google"
    override val authStep1Desc get() = "Inicia sesion con Google para conectar el registro global de usuarios, clasificaciones y solicitudes."
    override val authContinueGoogle get() = "Iniciar sesion con Google"
    override val authSigningInGoogle get() = "Conectando con Google..."
    override val authConnectedGoogle get() = "Conectado con Google"
    override val authSwitchGoogle get() = "Cambiar"
    override val authAdminVerifiedTitle get() = "Administrador Verificado"
    override val authAdminVerifiedDesc get() = "Tu cuenta de Google tiene privilegios globales de Administrador de Bravexo."
    override val authEnterAdminNow get() = "Entrar como Administrador"
    override val authLoginTitle get() = "Acceso al Terminal"
    override val authLoginSubtitle get() = "Introduce tu usuario o correo asignado y tu contrasena"
    override val authUsernameOrEmail get() = "Usuario o correo"
    override val authPassword get() = "Contrasena"
    override val authShowPassword get() = "Mostrar contrasena"
    override val authHidePassword get() = "Ocultar contrasena"
    override val authLoginButton get() = "Entrar"
    override val authCheckingCloud get() = "Verificando en la nube..."
    override val authNoAccountCta get() = "No tienes cuenta? Solicita acceso ahora ->"
    override val authRequestTitle get() = "Solicitar acceso a Bravexo"
    override val authRequestSubtitle get() = "Las solicitudes se envian globalmente al Panel Admin y a kontakt@bravexo.pl"
    override val authRequestedUsername get() = "Usuario preferido"
    override val authEmailLabel get() = "Correo electronico"
    override val authNoteOptional get() = "Nota (opcional)"
    override val authSubmitRequest get() = "Enviar solicitud"
    override val authSendingRequest get() = "Enviando solicitud..."
    override val authBackToLogin get() = "Ya tienes cuenta? Volver al inicio de sesion"
    override val authRequestSavedTitle get() = "Solicitud guardada globalmente"
    override val authSendMailCopy get() = "Enviar copia por correo"
    override val authMyRequestsTitle get() = "Tus solicitudes enviadas"
    override val authFooterSecurity get() = "Las contrasenas se protegen con PBKDF2-SHA256 con sal y se guardan globalmente en Firestore."
    override val authStatusPending get() = "PENDIENTE"
    override val authStatusApproved get() = "APROBADO"
    override val authStatusRejected get() = "RECHAZADO"

    override val guestEnterButton get() = "Entrar como Invitado (Vista previa)"
    override val guestEnterSublabel get() = "Solo vista previa — trading desactivado"
    override val guestDisplayName get() = "Invitado"
    override val guestHandle get() = "@invitado"
    override val guestRoleBadge get() = "VISTA PREVIA"
    override val guestBannerText get() = "Modo Invitado — Solo Lectura"
    override val guestBannerAction get() = "Entrar"
    override val guestPopupBadge get() = "MODO INVITADO"
    override val guestPopupTitle get() = "Estas en una cuenta de Invitado"
    override val guestPopupBody get() = "Estas en modo vista previa de solo lectura. Puedes explorar la interfaz, tokens y graficos en vivo, pero el trading y los cambios estan bloqueados. Para acceso completo recomendamos iniciar sesion y crear una cuenta."
    override val guestPopupBullet1 get() = "Explora Trenches, graficos en vivo y el diseno del terminal"
    override val guestPopupBullet2 get() = "Compras, ventas, swaps, callouts y edicion de perfil estan bloqueados"
    override val guestPopupBullet3 get() = "Inicia sesion con Google desde Perfil para solicitar acceso completo"
    override val guestPopupCheckboxLabel get() = "He leido este aviso y entiendo que el modo Invitado es solo vista previa"
    override val guestPopupContinueBtn get() = "Continuar a vista previa"
    override val guestPopupSignInInsteadBtn get() = "Ir a Iniciar Sesion"
    override val guestProfileCardDesc get() = "Inicia sesion con Google para volver a la pantalla de acceso y solicitar una cuenta completa de Bravexo."
    override val guestSignInGoogleBtn get() = "Iniciar sesion con Google"
    override val guestSignInGoogleSub get() = "Conecta Google para iniciar sesion y solicitar cuenta"
    override val guestExitPreviewBtn get() = "Salir de vista previa"
    override val guestExitPreviewDesc get() = "Volver a la pantalla de acceso y solicitud de cuenta"
    override val toastGuestReadOnlyBlocked get() = "El modo invitado es solo lectura. Inicia sesion para operar."

    override val modeHeaderSub get() = "SELECCION DE SIMULADOR"
    override val modeRoleAdmin get() = "ADMIN"
    override val modeRoleTrader get() = "TRADER"
    override val modeHeroBadge get() = "VERIFICACION DE MODO"
    override val modeHeroTitle get() = "Elige tu mercado de trading"
    override val modeHeroDesc get() = "Selecciona un simulador abajo y confirma el acceso con el boton inferior."
    override val modeStep1Label get() = "PASO 1 • ELEGIR MODO"
    override val modeMemecoinTitle get() = "Memecoin Trading"
    override val modeMemecoinSub get() = "Basado en Pump.fun"
    override val modeMemecoinDesc get() = "Memecoins reales de Solana en vivo, curvas de vinculacion, migraciones, graficos interactivos y clasificacion global."
    override val modeMemecoinReady get() = "DISPONIBLE"
    override val modeNormalTitle get() = "Normal Trading"
    override val modeNormalSub get() = "Spot / Futuros / Mercados clasicos"
    override val modeNormalDesc get() = "Pares clasicos de cripto, ordenes limite, apalancamiento y analisis tecnico."
    override val modeUnderConstructionBadge get() = "EN CONSTRUCCION"
    override val modeStep2Label get() = "PASO 2 • CONFIRMAR ACCESO"
    override val modeSelectedPrefix get() = "Modo seleccionado"
    override val modeEnterMemecoinBtn get() = "Entrar a Memecoin Trading"
    override val modeCheckNormalBtn get() = "Ver estado de Normal Trading"
    override val modeSelectFirstBtn get() = "Selecciona un modo arriba"
    override val modeLogoutBtn get() = "Cerrar sesion"
    override val modeNormalDialogBadge get() = "EN CONSTRUCCION"
    override val modeNormalDialogTitle get() = "Normal Trading no disponible"
    override val modeNormalDialogBody get() = "Normal Trading aun esta en construccion y no esta disponible. Elige Memecoin Trading (Pump.fun) para abrir el simulador en vivo."
    override val modeUnderstoodBtn get() = "Entendido"

    override val trenchesNewPairs get() = "Nuevos Pares"
    override val trenchesFinalStretch get() = "Final 65%+"
    override val trenchesMigrated get() = "Migrados"
    override val trenchesSearchPlaceholder get() = "Buscar token, simbolo o mint..."
    override val trenchesFiltersBtn get() = "Filtros"
    override val trenchesSavePreset get() = "Guardar filtro"
    override val trenchesNoTokensTitle get() = "Sin tokens para estos filtros"
    override val trenchesNoTokensBody get() = "Ajusta los filtros o sincroniza los pares mas recientes del mercado en vivo."
    override val trenchesResetFilters get() = "Restablecer filtros"
    override val trenchesSyncNow get() = "Sincronizar"
    override val trenchesBuyBtn get() = "Comprar"
    override val trenchesChartBtn get() = "Grafico"

    override val calloutsTitle get() = "Radar de Senales Alpha"
    override val calloutsSubtitle get() = "Publica callouts en el grafico tras comprar un token"
    override val calloutsChartBtn get() = "Grafico"
    override val calloutsHitRate get() = "Aciertos 2x+"
    override val calloutsAvgPeak get() = "Pico medio"
    override val calloutsBestCall get() = "Mejor call"
    override val calloutsEmptyTitle get() = "Aun no hay callouts"
    override val calloutsEmptyBody get() = "Abre el grafico de un token, compra una posicion y publica tu callout sobre el trade."
    override val calloutsOpenAnalyzer get() = "Abrir grafico"
    override val calloutsCallMc get() = "MC Call"
    override val calloutsLiveMc get() = "MC Vivo"
    override val calloutsPeakMc get() = "Pico"

    override val analyzerNoToken get() = "Selecciona un token en Trenches para abrir su grafico en vivo."
    override val analyzerAddCallout get() = "Publicar Callout"
    override val analyzerBuyToCalloutHint get() = "Compra este token para desbloquear callouts"
    override val analyzerCalloutDialogTitle get() = "Publicar Callout del Trade"
    override val analyzerCalloutNoteLabel get() = "Tesis o nota (opcional)"
    override val analyzerPublishCallout get() = "Publicar Callout"
    override val analyzerBuyTab get() = "COMPRAR"
    override val analyzerSellTab get() = "VENDER"
    override val analyzerExecuteBuy get() = "Comprar ahora"
    override val analyzerExecuteSell get() = "Vender ahora"
    override val analyzerOpenPosition get() = "Tu Posicion"
    override val analyzerLiveTrades get() = "Trades en vivo"
    override val analyzerMyFills get() = "Mis Trades"
    override val analyzerCancel get() = "Cancelar"
    override val analyzerSave get() = "Guardar"

    override val lbTitle get() = "Clasificacion Global"
    override val lbSubtitle get() = "Ganancias reales de los traders de Bravexo en vivo"
    override val lbSyncBtn get() = "Sync"
    override val lbYourRank get() = "Tu posicion"
    override val lbUnranked get() = "Sin clasificar"
    override val lbRealTradersCount get() = "traders activos"
    override val lbSortTotalPnl get() = "PnL Total"
    override val lbSortRealized get() = "Realizado"
    override val lbSortWinRate get() = "Win Rate"
    override val lbSortEquity get() = "Capital"
    override val lbYouBadge get() = "TU"
    override val lbClosedShort get() = "cerr."
    override val lbEquityLabel get() = "Capital"
    override val lbRealizedShort get() = "Real."
    override val lbEmptyTitle get() = "Aun no hay resultados en el ranking"
    override val lbEmptyBody get() = "La clasificacion muestra resultados 100% reales sincronizados desde Firestore. Toca Sync o completa un trade."
    override val lbSyncNowCta get() = "Sincronizar mi puntuacion"
    override val lbPodiumTitle get() = "Top 3 Traders"
    override val lbRankingsTitle get() = "Tabla General"

    override val portfolioHeroTag get() = "BOVEDA DE CAPITAL"
    override val portfolioConvertBtn get() = "Convertir SOL/USDC"
    override val portfolioOpenLiveAccount get() = "Abrir Cuenta Real"
    override val portfolioSoonBadge get() = "PRONTO"
    override val portfolioTabPositions get() = "Posiciones"
    override val portfolioTabHistory get() = "Historial"
    override val portfolioTabLogs get() = "Registro"
    override val portfolioNoPositionsTitle get() = "Sin posiciones abiertas"
    override val portfolioNoPositionsBody get() = "Compra cualquier token en Trenches o Grafico para seguir tus posiciones en vivo."
    override val portfolioFilterAll get() = "Todos"
    override val portfolioFilterBuys get() = "Compras"
    override val portfolioFilterSells get() = "Ventas"
    override val portfolioNoHistoryTitle get() = "Sin historial de operaciones"
    override val portfolioNoHistoryBody get() = "Todas las operaciones simuladas se guardan permanentemente en tu historial."
    override val portfolioNoLogsTitle get() = "El registro de acciones esta vacio"
    override val portfolioLiveDialogBadge get() = "AUN EN DESARROLLO"
    override val portfolioLiveDialogBody get() = "La apertura de cuentas de Live Trading real sigue en desarrollo. Pronto habilitaremos integracion de wallets y ejecucion en Solana mainnet."
    override val portfolioLeaderboardBanner get() = "Consulta tu puesto en la Clasificacion Global"
    override val portfolioLeaderboardOpen get() = "Abrir"

    override val profileTabProfile get() = "Perfil"
    override val profileTabSettings get() = "Ajustes"
    override val profileStatTrades get() = "TRADES"
    override val profileStatVolume get() = "VOLUMEN"
    override val profileStatCallouts get() = "CALLOUTS"
    override val profileBadgesTitle get() = "Insignias de Logros"
    override val profilePnlChartTitle get() = "PnL Acumulado"
    override val profilePnlEmptyChart get() = "Cierra tu primer trade para ver tu curva de PnL"
    override val profileLogoTitle get() = "Vitrina de Logo Bravexo"
    override val profileLogoDesc get() = "Emblema animado oficial de bravexo.pl con exportacion HD (1080x1080 PNG)"
    override val profilePrismAura get() = "Aura Prisma"
    override val profileRotationSpeed get() = "Velocidad de rotacion"
    override val profileNeonGlow get() = "Brillo Neon"
    override val profileExportPng get() = "Exportar PNG"
    override val profileShareLogo get() = "Compartir"
    override val profileLogoSaved get() = "Logo HD guardado en Galeria (Pictures/Bravexo)"
    override val profileLogoSaveError get() = "No se pudo guardar el archivo PNG"
    override val profileAdminShortcutTitle get() = "Panel Admin"
    override val profileAdminShortcutPending get() = "solicitudes pendientes — gestionar cuentas"
    override val profileAdminShortcutIdle get() = "Gestionar cuentas globales, solicitudes y roles"
    override val profileOpenBtn get() = "Abrir"
    override val profileEditTitle get() = "Editar Perfil de Trader"
    override val profileDisplayNameLabel get() = "Nombre de cuenta (editable siempre)"
    override val profileDisplayNameHint get() = "Puedes cambiar tu nombre de cuenta en cualquier momento."
    override val profileHandleLabel get() = "@handle (una vez cada 7 dias)"
    override val profileHandleAvailableHint get() = "Puedes cambiar tu @handle ahora. El proximo cambio se desbloqueara en 7 dias."
    override val profileHandleCooldownHint get() = "@handle bloqueado — proximo cambio en"
    override val profileBioLabel get() = "Bio"
    override val profileEditBtnDesc get() = "Editar perfil"
    override val profileAvatarPickerDesc get() = "Cambiar foto de perfil"
    override val badgeFirstFillTitle get() = "Primer Trade"
    override val badgeFirstFillDesc get() = "Primera operacion"
    override val badgeGreenLockTitle get() = "En Verde"
    override val badgeGreenLockDesc get() = "Venta con beneficio"
    override val badgeMoonshotTitle get() = "Moonshot 2x+"
    override val badgeMoonshotDesc get() = "ROI min. +100%"
    override val badgeCalloutProTitle get() = "Callout Pro"
    override val badgeCalloutProDesc get() = "Callout propio"
    override val badgeHighRollerTitle get() = "High Roller"
    override val badgeHighRollerDesc get() = "Volumen 10+ SOL"
    override val badgeVeteranTitle get() = "Veterano"
    override val badgeVeteranDesc get() = "10+ trades"

    override val settingsLanguageTitle get() = "Idioma de la App"
    override val settingsLanguageDesc get() = "Deteccion automatica por pais o seleccion manual"
    override val settingsDetectedRegion get() = "Region detectada"
    override val settingsScanningRegion get() = "Escaneando ubicacion..."
    override val settingsRescanRegion get() = "Escanear"
    override val settingsAutoOptionLabel get() = "Auto (Ubicacion)"
    override val settingsAccountInfoTitle get() = "Informacion de la Cuenta"
    override val settingsAccountInfoDesc get() = "Datos privados de acceso y estado de la cuenta"
    override val settingsFieldLogin get() = "Usuario de cuenta"
    override val settingsFieldHandle get() = "@handle actual"
    override val settingsFieldEmail get() = "Correo electronico"
    override val settingsFieldRole get() = "Rol de cuenta"
    override val settingsFieldGoogleAccount get() = "Cuenta Google Cloud"
    override val settingsFieldHandleCooldown get() = "Cambio de @handle"
    override val settingsHandleReadyNow get() = "Disponible ahora"
    override val settingsPreferencesTitle get() = "Preferencias del Terminal"
    override val settingsCurrencyLabel get() = "Moneda de visualizacion"
    override val settingsCurrencyDesc get() = "Cambia los precios y el portafolio entre SOL y USD ($)"
    override val settingsAutoClipsTitle get() = "Reproduccion automatica de clips"
    override val settingsAutoClipsDesc get() = "Mostrar clip animado tras cerrar una posicion"
    override val settingsClipSfxTitle get() = "Efectos de sonido (SFX)"
    override val settingsClipSfxDesc get() = "Audio para Moonshot, Beneficio, Break-Even y Rekt"
    override val settingsSwitchSimulator get() = "Cambiar modo de simulador"
    override val settingsSwitchSimulatorDesc get() = "Volver al selector Memecoin Trading / Normal Trading"
    override val settingsSessionTitle get() = "Sesion y Seguridad"
    override val settingsLogoutButton get() = "Cerrar sesion en Bravexo"
    override val settingsLogoutDesc get() = "Finalizar tu sesion activa en este dispositivo"

    override val adminTitle get() = "Panel Admin"
    override val adminSubtitle get() = "Cuentas globales, solicitudes y notificaciones Firestore"
    override val adminKpiAccounts get() = "Cuentas"
    override val adminKpiAdmins get() = "Admins"
    override val adminKpiRequests get() = "Solicitudes"
    override val adminKpiRanking get() = "Ranking"
    override val adminTabNotifications get() = "Avisos"
    override val adminTabRequests get() = "Solicitudes"
    override val adminTabUsers get() = "Usuarios"
    override val adminCreateUserBtn get() = "Nueva cuenta"
    override val adminRotatePassBtn get() = "Clave maestra"

    override val dbTitle get() = "Boveda SQLite de Tokens"
    override val dbDeepSyncBtn get() = "Deep Sync"

    override val toastProfileSaved get() = "Perfil de trader guardado"
    override val toastHandleCooldownBlocked get() = "Solo puedes cambiar @handle cada 7 dias. Restante:"
    override val toastHandleInvalid get() = "@handle invalido (3-32 caracteres: letras, numeros, ., _, -)"
    override val toastLeaderboardSynced get() = "Puntuacion sincronizada en la Clasificacion Global"
    override val toastLeaderboardSyncError get() = "Error al sincronizar la clasificacion"
    override val toastSignedOut get() = "Sesion cerrada en Bravexo Terminal"
    override val toastAdminOnlyDb get() = "La pestana Base de Datos es exclusiva para Administradores"
    override val toastAdminOnlyPanel get() = "El Panel Admin es exclusivo para el rol ADMIN"
    override val toastTopUp get() = "Cartera recargada +10.0 SOL"
    override val toastResetWallet get() = "Cartera reiniciada a 10.0 SOL"
    override val toastBuyRequiredForCallout get() = "Compra el token en el grafico para publicar un callout"
    override val toastCalloutAdded get() = "Callout publicado"
    override val toastLanguageChanged get() = "Idioma de la app actualizado"

    override val legalSectionTitle get() = "Legal y Privacidad"
    override val legalSectionDesc get() = "Consulta la Politica de Privacidad y los Terminos de Servicio"
    override val legalPrivacyPolicyBtn get() = "Politica de Privacidad"
    override val legalTermsOfServiceBtn get() = "Terminos de Servicio"
    override val legalCloseDocBtn get() = "Cerrar documento"
    override val legalConsentBadge get() = "ACEPTACION OBLIGATORIA"
    override val legalConsentTitle get() = "Aviso Paper Trading y Terminos"
    override val legalConsentDisclaimer get() = "Bravexo Terminal es unicamente un simulador educativo de paper trading sin dinero real. Todos los fondos y operaciones son virtuales y no constituyen asesoramiento financiero."
    override val legalConsentChecking get() = "Verificando estado de consentimiento..."
    override val legalConsentCheckboxPrefix get() = "Confirmo que he leido y acepto los"
    override val legalConsentCheckboxAnd get() = "y la"
    override val legalConsentConfirmBtn get() = "Aceptar y Continuar"
    override val legalConsentSavingBtn get() = "Guardando consentimiento..."
    override val legalConsentSignOutBtn get() = "Rechazar y Cerrar Sesion"
    override val legalConsentSaveError get() = "No se pudo guardar el consentimiento. Intentalo de nuevo."
    override val dangerZoneTitle get() = "Zona de Peligro"
    override val dangerZoneDesc get() = "Elimina permanentemente tu cuenta, perfil en la nube e historial de simulacion"
    override val deleteAccountBtn get() = "Eliminar cuenta"
    override val deleteDialogBadge get() = "ACCION IRREVERSIBLE"
    override val deleteDialogTitle get() = "Eliminar cuenta permanentemente?"
    override val deleteDialogBody get() = "Esta accion no se puede deshacer. Tu perfil, cartera virtual, historial de operaciones simuladas, clasificacion, solicitudes, cache local y cuenta de Firebase Authentication se borraran de forma permanente."
    override val deleteConfirmKeyword get() = "ELIMINAR"
    override val deleteConfirmPromptPrefix get() = "Para confirmar, escribe"
    override val deleteConfirmInputPlaceholder get() = "Escribe ELIMINAR para desbloquear"
    override val deleteConfirmActionBtn get() = "Eliminar cuenta permanentemente"
    override val deleteProgressCloud get() = "Eliminando datos en la nube Firestore..."
    override val deleteProgressLocal get() = "Limpiando almacenamiento local y cache..."
    override val deleteProgressAuth get() = "Eliminando cuenta de Firebase Auth..."
    override val deleteReauthNotice get() = "Por seguridad, Google requiere confirmar tu sesion recientemente antes de eliminar la cuenta. Pulsa abajo para reautenticar con Google y completar la eliminacion."
    override val deleteReauthBtn get() = "Reautenticar con Google y Eliminar"
    override val deleteAccountSuccessBanner get() = "Tu cuenta y todos los datos asociados han sido eliminados permanentemente."
    override val deleteAccountErrorGeneric get() = "No se pudo completar la eliminacion de la cuenta"
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.PL -> PolishStrings
    AppLanguage.DE -> GermanStrings
    AppLanguage.ES -> SpanishStrings
    AppLanguage.EN, AppLanguage.AUTO -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
