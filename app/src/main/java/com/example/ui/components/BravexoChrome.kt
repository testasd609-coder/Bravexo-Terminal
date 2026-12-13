package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.model.AppTab
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.WsConnectionState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoCobalt
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoMist
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale

private val QUICK_BUY_OPTIONS = listOf(0.1, 0.5, 1.0, 2.0, 5.0)
private val PRIORITY_FEE_OPTIONS = listOf(0.0005, 0.001, 0.005, 0.01)

/**
 * Holographic Bravexo Command Top Bar:
 * - Official animated bravexo.pl logo in neon glass capsule + gradient metallic wordmark
 * - Glowing virtual SOL wallet button showing live SOL balance & USD equivalent
 * - Sleek telemetry & Quick-Buy lightning bar (LIVE/SOL USD, Quick Buy 0.1/0.5/1/2/5, Pause/Resume)
 */
@Composable
fun BravexoTopHeader(
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    wsState: WsConnectionState,
    isPaused: Boolean,
    onWalletClick: () -> Unit,
    onToggleCurrency: () -> Unit = {},
    onSwapClick: () -> Unit = {},
    onQuickBuySelected: (Double) -> Unit,
    onTogglePause: () -> Unit,
    onLogoClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BravexoBgDeep.copy(alpha = 0.96f),
                        Color(0xE8050C1F)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onLogoClick)
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0E2144), Color(0xFF071124))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(BravexoBrandBlue, BravexoBrandTeal)),
                            RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BravexoMorphingLogo(size = 28.dp, speedMultiplier = 1.0f)
                }
                Spacer(modifier = Modifier.width(9.dp))
                Column {
                    Text(
                        text = "BRAVEXO",
                        style = TextStyle(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            letterSpacing = 1.8.sp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(BravexoTextPrimary, BravexoMist, BravexoBrandTeal)
                            )
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(BravexoBrandTeal)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PRO TERMINAL",
                            style = MonoMetricSmall,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.5.sp,
                            color = BravexoBrandBlue
                        )
                    }
                }
            }

            // Right cluster: Currency Toggle (SOL / $), Swap Icon, and Neon Virtual Wallet Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onToggleCurrency,
                    modifier = Modifier.testTag("currency_toggle_button"),
                    shape = RoundedCornerShape(11.dp),
                    color = if (displayCurrency == DisplayCurrency.USD) BravexoBuyGreenDim else Color(0xE00C1A35),
                    border = BorderStroke(
                        1.dp,
                        if (displayCurrency == DisplayCurrency.USD) BravexoBuyGreen else BravexoBrandTeal.copy(alpha = 0.7f)
                    )
                ) {
                    Text(
                        text = displayCurrency.shortBadge,
                        style = MonoMetricSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (displayCurrency == DisplayCurrency.USD) BravexoBuyGreen else BravexoBrandTeal,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                    )
                }

                Surface(
                    onClick = onSwapClick,
                    modifier = Modifier.testTag("header_swap_button"),
                    shape = RoundedCornerShape(11.dp),
                    color = Color(0xE00C1A35),
                    border = BorderStroke(1.dp, BravexoBrandBlue.copy(alpha = 0.75f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = strings.swapDesc,
                        tint = BravexoBrandTeal,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(16.dp)
                    )
                }

                val liquidUsd = wallet.solBalance * solPriceUsd + wallet.usdcBalance
                val liquidSol = wallet.solBalance + if (solPriceUsd > 0.0) wallet.usdcBalance / solPriceUsd else 0.0

                Surface(
                    onClick = onWalletClick,
                    modifier = Modifier.testTag("wallet_header_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xE00C1A35),
                    border = BorderStroke(
                        1.1.dp,
                        Brush.horizontalGradient(listOf(BravexoBrandBlue, BravexoBrandTeal))
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BravexoBrandBlue.copy(alpha = 0.14f),
                                        BravexoBrandTeal.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(BravexoBrandTeal.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = strings.walletTitle,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (displayCurrency == DisplayCurrency.USD) {
                                    BravexoFormat.formatUsdCompact(liquidUsd)
                                } else {
                                    String.format(Locale.US, "%.2f SOL", wallet.solBalance)
                                },
                                style = MonoMetricMedium,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = if (displayCurrency == DisplayCurrency.USD) {
                                    String.format(Locale.US, "%.2f SOL", liquidSol)
                                } else if (wallet.usdcBalance >= 0.01) {
                                    "+$${String.format(Locale.US, "%.0f", wallet.usdcBalance)} USDC"
                                } else {
                                    BravexoFormat.formatUsdCompact(liquidUsd)
                                },
                                style = MonoMetricSmall,
                                fontSize = 8.5.sp,
                                color = BravexoBrandTeal
                            )
                        }
                    }
                }
            }
        }

        // Row 2: Live Telemetry + Electric Quick-Buy Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xCC061128),
                            Color(0xCC091834),
                            Color(0xCC061128)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val statusColor = when {
                isPaused -> BravexoWarnAmber
                wsState == WsConnectionState.CONNECTED -> BravexoBuyGreen
                wsState == WsConnectionState.CONNECTING || wsState == WsConnectionState.RECONNECTING -> BravexoBrandBlue
                else -> BravexoSellRose
            }
            val statusText = when {
                isPaused -> strings.statusPaused
                wsState == WsConnectionState.CONNECTED -> strings.statusLive
                wsState == WsConnectionState.CONNECTING -> strings.statusSync
                wsState == WsConnectionState.RECONNECTING -> strings.statusReconnect
                else -> strings.statusOff
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .border(0.8.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = statusText,
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(BravexoGlassFill)
                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "SOL $${String.format(Locale.US, "%.1f", solPriceUsd)}",
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BravexoMist,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Quick Buy",
                tint = BravexoWarnAmber,
                modifier = Modifier.size(14.dp)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_BUY_OPTIONS.forEach { amount ->
                    val selected = kotlin.math.abs(wallet.quickBuySol - amount) < 0.001
                    val rawTag = if (amount >= 1.0) "${amount.toInt()}" else "$amount"
                    val label = if (displayCurrency == DisplayCurrency.USD) {
                        "$${(amount * solPriceUsd).toInt()}"
                    } else {
                        rawTag
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(
                                    listOf(
                                        BravexoBrandBlue.copy(alpha = 0.35f),
                                        BravexoBrandTeal.copy(alpha = 0.28f)
                                    )
                                ) else Brush.horizontalGradient(
                                    listOf(BravexoGlassFill, BravexoGlassFill)
                                )
                            )
                            .border(
                                width = 0.9.dp,
                                color = if (selected) BravexoBrandTeal else BravexoGlassBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onQuickBuySelected(amount) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("quick_buy_preset_$rawTag"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary
                        )
                    }
                }
            }

            Surface(
                onClick = onTogglePause,
                modifier = Modifier.testTag("pause_resume_button"),
                shape = RoundedCornerShape(8.dp),
                color = if (isPaused) BravexoWarnAmber.copy(alpha = 0.20f) else BravexoGlassFill,
                border = BorderStroke(
                    0.9.dp,
                    if (isPaused) BravexoWarnAmber else BravexoGlassBorderBright.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (isPaused) strings.resumeFeedDesc else strings.pauseFeedDesc,
                    tint = if (isPaused) BravexoWarnAmber else BravexoBrandTeal,
                    modifier = Modifier
                        .padding(5.dp)
                        .size(15.dp)
                )
            }
        }

        // Neon prism hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BravexoBrandBlue.copy(alpha = 0.55f),
                            BravexoBrandTeal.copy(alpha = 0.70f),
                            BravexoAuroraViolet.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Floating Cyber-Glass Capsule Bottom Navigation Dock (6 Vector Icons ONLY — ZERO text labels, ZERO emojis).
 * Features active radial neon spotlight, spring icon elevation, and glowing live badges.
 */
@Composable
fun BravexoIconBottomBar(
    selectedTab: AppTab,
    isAdmin: Boolean = false,
    openPositionsCount: Int,
    calloutsCount: Int,
    pendingRequestsCount: Int = 0,
    onSelectTab: (AppTab) -> Unit
) {
    val strings = LocalAppStrings.current
    val compactMode = isAdmin
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = if (compactMode) 6.dp else 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xEB071124),
            border = BorderStroke(
                width = 1.15.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        BravexoBrandBlue.copy(alpha = 0.65f),
                        BravexoBrandTeal.copy(alpha = 0.78f),
                        BravexoAuroraViolet.copy(alpha = 0.52f),
                        BravexoBrandBlue.copy(alpha = 0.65f)
                    )
                )
            ),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BravexoBrandBlue.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = if (compactMode) 3.dp else 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compactMode) 1.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomIconTabItem(
                    icon = Icons.Rounded.Radar,
                    contentDesc = strings.navTrenches,
                    selected = selectedTab == AppTab.TRENCHES,
                    badgeCount = 0,
                    compact = compactMode,
                    testTag = "nav_tab_trenches",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.TRENCHES) }
                )
                if (isAdmin) {
                    BottomIconTabItem(
                        icon = Icons.Rounded.Storage,
                        contentDesc = strings.navDatabase,
                        selected = selectedTab == AppTab.DATABASE,
                        badgeCount = 0,
                        compact = true,
                        testTag = "nav_tab_database",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.DATABASE) }
                    )
                }
                BottomIconTabItem(
                    icon = Icons.Rounded.Campaign,
                    contentDesc = strings.navCallouts,
                    selected = selectedTab == AppTab.CALLOUTS,
                    badgeCount = calloutsCount.coerceAtMost(99),
                    showDotOnly = calloutsCount > 0,
                    compact = compactMode,
                    testTag = "nav_tab_callouts",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.CALLOUTS) }
                )
                BottomIconTabItem(
                    icon = Icons.Rounded.CandlestickChart,
                    contentDesc = strings.navAnalyzer,
                    selected = selectedTab == AppTab.ANALYZER,
                    badgeCount = 0,
                    compact = compactMode,
                    testTag = "nav_tab_analyzer",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.ANALYZER) }
                )
                BottomIconTabItem(
                    icon = Icons.Rounded.EmojiEvents,
                    contentDesc = strings.navLeaderboards,
                    selected = selectedTab == AppTab.LEADERBOARDS,
                    badgeCount = 0,
                    accentTint = BravexoWarnAmber,
                    compact = compactMode,
                    testTag = "nav_tab_leaderboards",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.LEADERBOARDS) }
                )
                BottomIconTabItem(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    contentDesc = strings.navPortfolio,
                    selected = selectedTab == AppTab.PORTFOLIO,
                    badgeCount = openPositionsCount,
                    compact = compactMode,
                    testTag = "nav_tab_portfolio",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.PORTFOLIO) }
                )
                BottomIconTabItem(
                    icon = Icons.Rounded.Person,
                    contentDesc = strings.navProfile,
                    selected = selectedTab == AppTab.PROFILE,
                    badgeCount = 0,
                    compact = compactMode,
                    testTag = "nav_tab_profile",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(AppTab.PROFILE) }
                )
                if (isAdmin) {
                    BottomIconTabItem(
                        icon = Icons.Rounded.AdminPanelSettings,
                        contentDesc = strings.navAdmin,
                        selected = selectedTab == AppTab.ADMIN,
                        badgeCount = pendingRequestsCount.coerceAtMost(99),
                        badgeColor = BravexoWarnAmber,
                        accentTint = BravexoWarnAmber,
                        compact = true,
                        testTag = "nav_tab_admin",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.ADMIN) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomIconTabItem(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    badgeCount: Int,
    showDotOnly: Boolean = false,
    badgeColor: Color = BravexoBuyGreen,
    accentTint: Color = BravexoBrandTeal,
    compact: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val iconColor by animateColorAsState(
        targetValue = if (selected) BravexoTextPrimary else BravexoTextMuted,
        label = "tab_icon_color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_icon_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(15.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentTint.copy(alpha = 0.34f),
                                    BravexoBrandBlue.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(listOf(accentTint, BravexoBrandBlue)),
                            shape = RoundedCornerShape(15.dp)
                        )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconColor,
            modifier = Modifier
                .size(if (compact) 20.dp else 22.dp)
                .scale(iconScale)
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .width(14.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(BravexoBrandBlue, accentTint)))
            )
        }

        if (badgeCount > 0) {
            if (showDotOnly) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentTint)
                        .border(1.dp, BravexoBgDeep, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 3.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MonoMetricSmall,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoBgDeep
                    )
                }
            }
        }
    }
}

/**
 * Virtual Paper Wallet Modal Popup (Top Up +10 SOL, Reset, Unrealized/Realized PnL, Priority Fee).
 */
@Composable
fun VirtualWalletDialog(
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    totalPortfolioSol: Double,
    unrealizedPnlSol: Double,
    onTopUp: () -> Unit,
    onReset: () -> Unit,
    onToggleCurrency: () -> Unit = {},
    onOpenSwap: () -> Unit = {},
    onPriorityFeeChange: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss) {
        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            accentStart = BravexoBrandBlue,
            accentEnd = BravexoBrandTeal,
            contentPadding = 16.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BravexoMorphingLogo(size = 28.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.walletTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = BravexoTextPrimary
                        )
                        Text(
                            text = strings.walletSubtitle,
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            letterSpacing = 1.2.sp,
                            color = BravexoBrandTeal
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.walletCloseDesc,
                        tint = BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                BravexoCobalt.copy(alpha = 0.34f),
                                BravexoMidnight,
                                BravexoBrandTeal.copy(alpha = 0.16f)
                            )
                        )
                    )
                    .border(1.dp, BravexoGlassBorderBright, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.walletTotalEquity,
                            style = MaterialTheme.typography.labelMedium,
                            color = BravexoTextSecondary
                        )
                        Surface(
                            onClick = onToggleCurrency,
                            shape = RoundedCornerShape(8.dp),
                            color = BravexoBrandTeal.copy(alpha = 0.18f),
                            border = BorderStroke(0.8.dp, BravexoBrandTeal)
                        ) {
                            Text(
                                text = "${strings.walletViewPrefix}: ${displayCurrency.label}",
                                style = MonoMetricSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BravexoBrandTeal,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = BravexoFormat.formatCurrencyAmount(totalPortfolioSol, solPriceUsd, displayCurrency, 3),
                        style = MonoMetricMedium,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = "SOL: ${String.format(Locale.US, "%.4f", wallet.solBalance)}  |  USDC: $${String.format(Locale.US, "%.2f", wallet.usdcBalance)}",
                        style = MonoMetricSmall,
                        fontSize = 10.5.sp,
                        color = BravexoBrandTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    onDismiss()
                    onOpenSwap()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_open_swap_button"),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BravexoBrandTeal,
                    contentColor = BravexoBgDeep
                ),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.walletConvertAssets, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletPnlTile(
                    label = strings.walletUnrealizedPnl,
                    solValue = unrealizedPnlSol,
                    solPriceUsd = solPriceUsd,
                    displayCurrency = displayCurrency,
                    modifier = Modifier.weight(1f)
                )
                WalletPnlTile(
                    label = strings.walletRealizedPnl,
                    solValue = wallet.realizedPnlSol,
                    solPriceUsd = solPriceUsd,
                    displayCurrency = displayCurrency,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = strings.walletPriorityFee,
                style = MaterialTheme.typography.labelMedium,
                color = BravexoTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PRIORITY_FEE_OPTIONS.forEach { fee ->
                    val selected = kotlin.math.abs(wallet.priorityFeeSol - fee) < 0.00001
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BravexoBrandTeal.copy(alpha = 0.22f) else BravexoMidnight)
                            .border(
                                1.dp,
                                if (selected) BravexoBrandTeal else BravexoGlassBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onPriorityFeeChange(fee) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$fee",
                            style = MonoMetricSmall,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTopUp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_topup_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBuyGreen,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.walletTopUp, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_reset_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BravexoSellRose),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.walletReset, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun WalletPnlTile(
    label: String,
    solValue: Double,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    modifier: Modifier = Modifier
) {
    val isPositive = solValue >= 0.0
    val accent = if (isPositive) BravexoBuyGreen else BravexoSellRose
    val bg = if (isPositive) BravexoBuyGreenDim else BravexoSellRoseDim

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = BravexoTextSecondary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = BravexoFormat.formatSignedCurrencyAmount(solValue, solPriceUsd, displayCurrency, 3),
            style = MonoMetricMedium,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = BravexoFormat.formatSignedSecondaryCurrencyAmount(solValue, solPriceUsd, displayCurrency, 3),
            style = MonoMetricSmall,
            color = accent.copy(alpha = 0.88f)
        )
    }
}
