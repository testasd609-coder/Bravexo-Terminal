package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.model.AppTab
import com.example.domain.model.WsConnectionState
import com.example.ui.theme.BravexoBgDeep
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
 * Compact top app bar with animated Bravexo logo, virtual SOL wallet pill,
 * and thin live status bar (LIVE/SOL USD, Quick Buy amounts, Pause/Resume).
 */
@Composable
fun BravexoTopHeader(
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    wsState: WsConnectionState,
    isPaused: Boolean,
    onWalletClick: () -> Unit,
    onQuickBuySelected: (Double) -> Unit,
    onTogglePause: () -> Unit,
    onLogoClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BravexoBgDeep.copy(alpha = 0.96f),
                        BravexoBgDeep.copy(alpha = 0.86f)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        // Row 1: Animated Bravexo Logo + Brand + Virtual Wallet Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLogoClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BravexoMorphingLogo(size = 30.dp, speedMultiplier = 1.0f)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "BRAVEXO",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.6.sp,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = "TERMINAL",
                        style = MonoMetricSmall,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp,
                        color = BravexoIcePrimary
                    )
                }
            }

            // Virtual Wallet Balance Pill
            Surface(
                onClick = onWalletClick,
                modifier = Modifier.testTag("wallet_header_button"),
                shape = RoundedCornerShape(14.dp),
                color = BravexoGlassFillElevated,
                border = BorderStroke(1.dp, BravexoGlassBorderBright)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Portfel wirtualny",
                        tint = BravexoIceLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f SOL", wallet.solBalance),
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        color = BravexoTextPrimary
                    )
                }
            }
        }

        // Row 2: Thin live status bar (LIVE / SOL USD, Quick Buy 0.1/0.5/1/2/5, Pause/Resume)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BravexoMidnight.copy(alpha = 0.72f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val statusColor = when {
                isPaused -> BravexoWarnAmber
                wsState == WsConnectionState.CONNECTED -> BravexoBuyGreen
                wsState == WsConnectionState.CONNECTING || wsState == WsConnectionState.RECONNECTING -> BravexoIcePrimary
                else -> BravexoSellRose
            }
            val statusText = when {
                isPaused -> "PAUSED"
                wsState == WsConnectionState.CONNECTED -> "LIVE"
                wsState == WsConnectionState.CONNECTING -> "SYNC"
                wsState == WsConnectionState.RECONNECTING -> "RECON"
                else -> "OFF"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(0.8.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            Text(
                text = "SOL $${String.format(Locale.US, "%.1f", solPriceUsd)}",
                style = MonoMetricSmall,
                fontSize = 11.sp,
                color = BravexoIceLight,
                maxLines = 1
            )

            // Quick Buy Selector Pills
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_BUY_OPTIONS.forEach { amount ->
                    val selected = kotlin.math.abs(wallet.quickBuySol - amount) < 0.001
                    val label = if (amount >= 1.0) "${amount.toInt()}" else "$amount"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) BravexoIcePrimary.copy(alpha = 0.24f) else BravexoGlassFill)
                            .border(
                                width = 0.8.dp,
                                color = if (selected) BravexoIcePrimary else BravexoGlassBorder,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable { onQuickBuySelected(amount) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("quick_buy_preset_$label"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BravexoIceLight else BravexoTextSecondary
                        )
                    }
                }
            }

            // Pause / Resume Button
            Surface(
                onClick = onTogglePause,
                modifier = Modifier.testTag("pause_resume_button"),
                shape = RoundedCornerShape(8.dp),
                color = if (isPaused) BravexoWarnAmber.copy(alpha = 0.18f) else BravexoGlassFill,
                border = BorderStroke(
                    0.8.dp,
                    if (isPaused) BravexoWarnAmber.copy(alpha = 0.5f) else BravexoGlassBorder
                )
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (isPaused) "Wznow feed live" else "Wstrzymaj feed live",
                    tint = if (isPaused) BravexoWarnAmber else BravexoIceLight,
                    modifier = Modifier
                        .padding(5.dp)
                        .size(16.dp)
                )
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = BravexoGlassBorder)
    }
}

/**
 * Pump.fun-inspired Icon-Only 6-Tab Glass Bottom Navigation Bar.
 * Zero text labels, zero emojis — crisp vector icons with icy-blue highlight and optional small badge.
 */
@Composable
fun BravexoIconBottomBar(
    selectedTab: AppTab,
    openPositionsCount: Int,
    calloutsCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BravexoBgDeep.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, BravexoGlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomIconTabItem(
                icon = Icons.Rounded.Radar,
                contentDesc = "Trenches",
                selected = selectedTab == AppTab.TRENCHES,
                badgeCount = 0,
                testTag = "nav_tab_trenches",
                onClick = { onSelectTab(AppTab.TRENCHES) }
            )
            BottomIconTabItem(
                icon = Icons.Rounded.Storage,
                contentDesc = "Database",
                selected = selectedTab == AppTab.DATABASE,
                badgeCount = 0,
                testTag = "nav_tab_database",
                onClick = { onSelectTab(AppTab.DATABASE) }
            )
            BottomIconTabItem(
                icon = Icons.Rounded.Campaign,
                contentDesc = "Callouts",
                selected = selectedTab == AppTab.CALLOUTS,
                badgeCount = calloutsCount.coerceAtMost(99),
                showDotOnly = calloutsCount > 0,
                testTag = "nav_tab_callouts",
                onClick = { onSelectTab(AppTab.CALLOUTS) }
            )
            BottomIconTabItem(
                icon = Icons.Rounded.CandlestickChart,
                contentDesc = "Analyzer",
                selected = selectedTab == AppTab.ANALYZER,
                badgeCount = 0,
                testTag = "nav_tab_analyzer",
                onClick = { onSelectTab(AppTab.ANALYZER) }
            )
            BottomIconTabItem(
                icon = Icons.Rounded.AccountBalanceWallet,
                contentDesc = "Portfolio",
                selected = selectedTab == AppTab.PORTFOLIO,
                badgeCount = openPositionsCount,
                testTag = "nav_tab_portfolio",
                onClick = { onSelectTab(AppTab.PORTFOLIO) }
            )
            BottomIconTabItem(
                icon = Icons.Rounded.Person,
                contentDesc = "Profil",
                selected = selectedTab == AppTab.PROFILE,
                badgeCount = 0,
                testTag = "nav_tab_profile",
                onClick = { onSelectTab(AppTab.PROFILE) }
            )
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
    testTag: String,
    onClick: () -> Unit
) {
    val iconColor by animateColorAsState(
        targetValue = if (selected) BravexoIceLight else BravexoTextMuted,
        label = "tab_icon_color"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) BravexoIcePrimary.copy(alpha = 0.20f) else Color.Transparent,
        label = "tab_bg_color"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .then(
                if (selected) Modifier.border(1.dp, BravexoGlassBorderBright, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )

        if (badgeCount > 0) {
            if (showDotOnly) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 9.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(BravexoIcePrimary)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .clip(CircleShape)
                        .background(BravexoBuyGreen)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MonoMetricSmall,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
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
    totalPortfolioSol: Double,
    unrealizedPnlSol: Double,
    onTopUp: () -> Unit,
    onReset: () -> Unit,
    onPriorityFeeChange: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            fillColor = BravexoGlassFillElevated,
            borderColor = BravexoGlassBorderBright,
            contentPadding = 16.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BravexoMorphingLogo(size = 26.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Wirtualny Portfel SOL",
                        style = MaterialTheme.typography.titleMedium,
                        color = BravexoTextPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zamknij okno portfela",
                        tint = BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Balance Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BravexoCobalt.copy(alpha = 0.25f), BravexoMidnight)
                        )
                    )
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        text = "Dostepne saldo",
                        style = MaterialTheme.typography.labelMedium,
                        color = BravexoTextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = BravexoFormat.formatSol(wallet.solBalance, 4),
                        style = MonoMetricMedium,
                        fontSize = 22.sp,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = "${BravexoFormat.formatUsdCompact(wallet.solBalance * solPriceUsd)}  |  Lacznie: ${BravexoFormat.formatSol(totalPortfolioSol, 3)}",
                        style = MonoMetricSmall,
                        color = BravexoIceLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unrealized / Realized PnL Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletPnlTile(
                    label = "Unrealized PnL",
                    solValue = unrealizedPnlSol,
                    solPriceUsd = solPriceUsd,
                    modifier = Modifier.weight(1f)
                )
                WalletPnlTile(
                    label = "Realized PnL",
                    solValue = wallet.realizedPnlSol,
                    solPriceUsd = solPriceUsd,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Priority Fee selector
            Text(
                text = "Priority Fee (SOL)",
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
                            .background(if (selected) BravexoIcePrimary.copy(alpha = 0.22f) else BravexoMidnight)
                            .border(
                                1.dp,
                                if (selected) BravexoIcePrimary else BravexoGlassBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onPriorityFeeChange(fee) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$fee",
                            style = MonoMetricSmall,
                            color = if (selected) BravexoIceLight else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Top Up & Reset Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTopUp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_topup_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBuyGreen,
                        contentColor = BravexoBgDeep
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Top Up +10", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_reset_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BravexoSellRose),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Reset", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
    modifier: Modifier = Modifier
) {
    val isPositive = solValue >= 0.0
    val accent = if (isPositive) BravexoBuyGreen else BravexoSellRose
    val bg = if (isPositive) BravexoBuyGreenDim else BravexoSellRoseDim

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = BravexoTextSecondary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = BravexoFormat.formatSignedSol(solValue, 3),
            style = MonoMetricMedium,
            fontSize = 13.sp,
            color = accent
        )
        Text(
            text = BravexoFormat.formatSignedUsd(solValue * solPriceUsd),
            style = MonoMetricSmall,
            color = accent.copy(alpha = 0.85f)
        )
    }
}
