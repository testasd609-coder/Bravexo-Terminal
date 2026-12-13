package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ActionLogEntity
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.data.remote.CloudLeaderboardEntry
import com.example.domain.model.DisplayCurrency
import com.example.ui.components.BravexoFormat
import com.example.ui.components.CircularCurveTokenAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.LaunchpadBadge
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.TokenAvatar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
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
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun PortfolioScreen(
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    totalPortfolioSol: Double,
    unrealizedPnlSol: Double,
    positions: List<PositionEntity>,
    fills: List<TradeFillEntity>,
    actionLogs: List<ActionLogEntity>,
    tokensByMint: Map<String, TokenEntity>,
    scrollResetCounter: Int,
    onToggleCurrency: () -> Unit = {},
    onOpenSwap: () -> Unit = {},
    onOpenLeaderboards: () -> Unit = {},
    onSellPercent: (PositionEntity, Double) -> Unit,
    onOpenChart: (String) -> Unit,
    onReplayClip: (TradeFillEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var subTab by remember { mutableIntStateOf(0) } // 0 = Positions, 1 = History, 2 = Logs
    var historyFilter by remember { mutableStateOf("ALL") } // ALL, BUY, SELL
    var showLiveAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(scrollResetCounter, subTab) {
        listState.scrollToItem(0)
    }

    val closedSells = remember(fills) { fills.filter { it.side == "SELL" } }
    val wins = remember(closedSells) { closedSells.count { it.realizedPnlSol > 0.0 } }
    val winRate = if (closedSells.isNotEmpty()) (wins.toDouble() / closedSells.size.toDouble()) * 100.0 else 0.0

    val filteredFills = remember(fills, historyFilter) {
        when (historyFilter) {
            "BUY" -> fills.filter { it.side == "BUY" }
            "SELL" -> fills.filter { it.side == "SELL" }
            else -> fills
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("portfolio_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. HOLOGRAPHIC EQUITY VAULT HERO + CIRCULAR WIN RATE GAUGE
        item(key = "portfolio_kpis", contentType = "portfolio_hero") {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentStart = BravexoBrandBlue,
                accentEnd = BravexoBrandTeal,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.portfolioHeroTag,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = BravexoBrandTeal
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = BravexoFormat.formatCurrencyAmount(totalPortfolioSol, solPriceUsd, displayCurrency, 3),
                            style = MonoMetricLarge,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${BravexoFormat.formatSecondaryCurrencyAmount(totalPortfolioSol, solPriceUsd, displayCurrency, 3)}  |  SOL ${String.format(Locale.US, "%.2f", wallet.solBalance)}",
                            style = MonoMetricSmall,
                            fontSize = 10.5.sp,
                            color = BravexoIceLight
                        )
                        Text(
                            text = "USDC: $${String.format(Locale.US, "%.2f", wallet.usdcBalance)}",
                            style = MonoMetricSmall,
                            fontSize = 10.sp,
                            color = BravexoBuyGreen
                        )
                    }

                    // Circular Win Rate Gauge
                    WinRateGaugeRing(
                        winRatePct = winRate,
                        wins = wins,
                        losses = closedSells.size - wins
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Actions: Swap SOL/USDC & Switch Currency View
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenSwap,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(38.dp)
                            .testTag("portfolio_open_swap_button"),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoBrandTeal,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.portfolioConvertBtn, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onToggleCurrency,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("portfolio_currency_toggle"),
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, BravexoBrandBlue),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "${strings.walletViewPrefix}: ${displayCurrency.label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BravexoIceLight,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Prominent Open Live Account CTA (shows Under Construction notice)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    BravexoBrandBlue.copy(alpha = 0.34f),
                                    BravexoAuroraViolet.copy(alpha = 0.32f),
                                    BravexoBrandTeal.copy(alpha = 0.28f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.horizontalGradient(listOf(BravexoBrandBlue, BravexoAuroraViolet, BravexoBrandTeal)),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { showLiveAccountDialog = true }
                        .testTag("portfolio_open_live_account_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = BravexoBrandTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = strings.portfolioOpenLiveAccount,
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BravexoWarnAmberDim)
                                .border(0.7.dp, BravexoWarnAmber.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = strings.portfolioSoonBadge,
                                style = MonoMetricSmall,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoWarnAmber
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortfolioKpiCard(
                        title = strings.walletUnrealizedPnl,
                        mainVal = BravexoFormat.formatSignedCurrencyAmount(unrealizedPnlSol, solPriceUsd, displayCurrency, 3),
                        subVal = BravexoFormat.formatSignedSecondaryCurrencyAmount(unrealizedPnlSol, solPriceUsd, displayCurrency, 3),
                        accent = if (unrealizedPnlSol >= 0.0) BravexoBuyGreen else BravexoSellRose,
                        modifier = Modifier.weight(1f)
                    )
                    PortfolioKpiCard(
                        title = strings.walletRealizedPnl,
                        mainVal = BravexoFormat.formatSignedCurrencyAmount(wallet.realizedPnlSol, solPriceUsd, displayCurrency, 3),
                        subVal = BravexoFormat.formatSignedSecondaryCurrencyAmount(wallet.realizedPnlSol, solPriceUsd, displayCurrency, 3),
                        accent = if (wallet.realizedPnlSol >= 0.0) BravexoBuyGreen else BravexoSellRose,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Leaderboards Banner
        item(key = "portfolio_lb_banner", contentType = "lb_banner") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenLeaderboards)
                    .testTag("portfolio_open_leaderboards_banner"),
                cornerRadius = 15.dp,
                borderColor = BravexoWarnAmber.copy(alpha = 0.45f),
                contentPadding = 11.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = BravexoWarnAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.portfolioLeaderboardBanner,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BravexoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.portfolioLeaderboardOpen,
                        style = MonoMetricSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoWarnAmber
                    )
                }
            }
        }

        // 2. CYBER-GLASS 3 SUB-TABS SWITCHER (Positions, History, Logs)
        item(key = "portfolio_subtabs", contentType = "portfolio_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(BravexoGlassFill)
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(15.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    "${strings.portfolioTabPositions} (${positions.size})",
                    strings.portfolioTabHistory,
                    strings.portfolioTabLogs
                )
                tabs.forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            BravexoBrandBlue.copy(alpha = 0.30f),
                                            BravexoBrandTeal.copy(alpha = 0.24f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(
                                            BravexoBgDeep.copy(alpha = 0.4f),
                                            BravexoBgDeep.copy(alpha = 0.4f)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = if (selected) 1.dp else 0.6.dp,
                                color = if (selected) BravexoBrandTeal else BravexoGlassBorder.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { subTab = idx }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("portfolio_subtab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BravexoTextPrimary else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                if (positions.isEmpty()) {
                    item(key = "positions_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = strings.portfolioNoPositionsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.portfolioNoPositionsBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                } else {
                    items(
                        items = positions,
                        key = { it.mint },
                        contentType = { "open_position" }
                    ) { pos ->
                        val liveTok = tokensByMint[pos.mint]
                        OpenPositionCard(
                            position = pos,
                            liveToken = liveTok,
                            solPriceUsd = solPriceUsd,
                            displayCurrency = displayCurrency,
                            onOpenChart = { onOpenChart(pos.mint) },
                            onSell25 = { onSellPercent(pos, 25.0) },
                            onSell50 = { onSellPercent(pos, 50.0) },
                            onSell100 = { onSellPercent(pos, 100.0) }
                        )
                    }
                }
            }

            1 -> {
                item(key = "history_filters", contentType = "history_filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterPillChip(strings.portfolioFilterAll, historyFilter == "ALL", BravexoBrandTeal) { historyFilter = "ALL" }
                        FilterPillChip(strings.portfolioFilterBuys, historyFilter == "BUY", BravexoBuyGreen) { historyFilter = "BUY" }
                        FilterPillChip(strings.portfolioFilterSells, historyFilter == "SELL", BravexoSellRose) { historyFilter = "SELL" }
                    }
                }

                if (filteredFills.isEmpty()) {
                    item(key = "history_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = strings.portfolioNoHistoryTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.portfolioNoHistoryBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredFills,
                        key = { it.id },
                        contentType = { "trade_history" }
                    ) { fill ->
                        TradeHistoryCard(
                            fill = fill,
                            solPriceUsd = solPriceUsd,
                            displayCurrency = displayCurrency,
                            onOpenChart = { onOpenChart(fill.mint) },
                            onReplayClip = { onReplayClip(fill) }
                        )
                    }
                }
            }

            else -> {
                if (actionLogs.isEmpty()) {
                    item(key = "logs_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = strings.portfolioNoLogsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                        }
                    }
                } else {
                    items(
                        items = actionLogs,
                        key = { it.id },
                        contentType = { "action_log" }
                    ) { log ->
                        ActionLogCard(
                            log = log,
                            onClickMint = { mint -> onOpenChart(mint) }
                        )
                    }
                }
            }
        }
    }

    if (showLiveAccountDialog) {
        AlertDialog(
            onDismissRequest = { showLiveAccountDialog = false },
            containerColor = BravexoGlassFillElevated,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BravexoWarnAmberDim)
                        .border(1.dp, BravexoWarnAmber.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Construction,
                        contentDescription = null,
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Text(
                    text = strings.portfolioOpenLiveAccount,
                    color = BravexoTextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BravexoWarnAmberDim)
                            .border(0.8.dp, BravexoWarnAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = strings.portfolioLiveDialogBadge,
                            style = MonoMetricSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoWarnAmber
                        )
                    }
                    Text(
                        text = strings.portfolioLiveDialogBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showLiveAccountDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BravexoBrandTeal,
                        contentColor = BravexoBgDeep
                    )
                ) {
                    Text(strings.modeUnderstoodBtn, fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }
}

@Composable
private fun GlobalLeaderboardRowCard(
    rank: Int,
    entry: CloudLeaderboardEntry,
    isCurrentUser: Boolean,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency
) {
    val rankAccent = when (rank) {
        1 -> Color(0xFFF59E0B) // Gold
        2 -> Color(0xFFCBD5E1) // Silver
        3 -> Color(0xFFD97706) // Bronze
        else -> BravexoBrandBlue
    }
    val pnlSol = entry.totalPnlSol
    val isProfit = pnlSol >= 0.0
    val pnlAccent = if (isProfit) BravexoBuyGreen else BravexoSellRose
    val pnlDim = if (isProfit) BravexoBuyGreenDim else BravexoSellRoseDim

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_rank_$rank"),
        cornerRadius = 16.dp,
        borderColor = when {
            isCurrentUser -> BravexoBrandTeal.copy(alpha = 0.85f)
            rank <= 3 -> rankAccent.copy(alpha = 0.55f)
            else -> BravexoGlassBorder
        },
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(rankAccent.copy(alpha = if (rank <= 3) 0.22f else 0.12f))
                    .border(1.dp, rankAccent.copy(alpha = if (rank <= 3) 0.75f else 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (rank <= 3) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Miejsce $rank",
                            tint = rankAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "#$rank",
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = rankAccent
                        )
                    }
                } else {
                    Text(
                        text = "#$rank",
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BravexoIceLight
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = entry.displayName.ifBlank { entry.username },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrentUser) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(BravexoBrandTeal.copy(alpha = 0.22f))
                                .border(0.7.dp, BravexoBrandTeal, RoundedCornerShape(5.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "TY",
                                style = MonoMetricSmall,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoBrandTeal
                            )
                        }
                    }
                }
                Text(
                    text = "${entry.handle}  |  WR ${String.format(Locale.US, "%.0f", entry.winRatePercent)}%  |  ${entry.closedTrades} zamk.",
                    style = MonoMetricSmall,
                    fontSize = 9.5.sp,
                    color = BravexoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pnlDim)
                        .border(0.8.dp, pnlAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = BravexoFormat.formatSignedCurrencyAmount(pnlSol, solPriceUsd, displayCurrency, 2),
                        style = MonoMetricMedium,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pnlAccent
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Equity ${BravexoFormat.formatCurrencyAmount(entry.totalPortfolioSol, solPriceUsd, displayCurrency, 2)}",
                    style = MonoMetricSmall,
                    fontSize = 9.sp,
                    color = BravexoTextMuted
                )
            }
        }
    }
}

@Composable
private fun WinRateGaugeRing(
    winRatePct: Double,
    wins: Int,
    losses: Int
) {
    val sweep = (winRatePct.coerceIn(0.0, 100.0) * 3.6).toFloat()
    val ringColor = when {
        wins + losses == 0 -> BravexoBrandBlue
        winRatePct >= 50.0 -> BravexoBuyGreen
        else -> BravexoWarnAmber
    }

    Box(
        modifier = Modifier.size(78.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawArc(
                color = BravexoMidnight,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (sweep > 0f) {
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(ringColor, BravexoBrandTeal, ringColor)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${String.format(Locale.US, "%.0f", winRatePct)}%",
                style = MonoMetricMedium,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
            Text(
                text = "${wins}W/${losses}L",
                style = MonoMetricSmall,
                fontSize = 8.5.sp,
                color = BravexoTextSecondary
            )
        }
    }
}

@Composable
private fun PortfolioKpiCard(
    title: String,
    mainVal: String,
    subVal: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BravexoBgDeep.copy(alpha = 0.65f))
            .border(0.9.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = BravexoTextSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = mainVal,
            style = MonoMetricLarge,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subVal,
            style = MonoMetricSmall,
            fontSize = 10.sp,
            color = BravexoTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OpenPositionCard(
    position: PositionEntity,
    liveToken: TokenEntity?,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    onOpenChart: () -> Unit,
    onSell25: () -> Unit,
    onSell50: () -> Unit,
    onSell100: () -> Unit
) {
    val livePriceSol = liveToken?.priceSol?.takeIf { it > 0.0 } ?: position.avgEntryPriceSol
    val liveMcapUsd = liveToken?.marketCapUsd?.takeIf { it > 0.0 } ?: position.avgEntryMcapUsd
    val valueSol = position.tokenAmount * livePriceSol
    val unrealizedSol = valueSol - position.totalCostSol
    val roiPct = if (position.totalCostSol > 0.0) (unrealizedSol / position.totalCostSol) * 100.0 else 0.0
    val isProfit = unrealizedSol >= 0.0
    val pnlAccent = if (isProfit) BravexoBuyGreen else BravexoSellRose
    val pnlDim = if (isProfit) BravexoBuyGreenDim else BravexoSellRoseDim

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("position_card_${position.symbol}"),
        cornerRadius = 18.dp,
        borderColor = pnlAccent.copy(alpha = 0.45f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenChart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularCurveTokenAvatar(
                imageUri = liveToken?.imageUri?.ifBlank { position.imageUri } ?: position.imageUri,
                symbol = position.symbol,
                launchpad = liveToken?.launchpad ?: "pump.fun",
                progressPercent = liveToken?.bondingCurveProgress ?: 100.0,
                isMigrated = liveToken?.isMigrated ?: false,
                size = 48.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = position.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    if (liveToken != null) {
                        LaunchpadBadge(launchpadKey = liveToken.launchpad)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${BravexoFormat.formatTokensCompact(position.tokenAmount)} tok  |  MC ${BravexoFormat.formatUsdCompact(liveMcapUsd)}",
                    style = MonoMetricSmall,
                    fontSize = 10.sp,
                    color = BravexoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BravexoFormat.formatCurrencyAmount(valueSol, solPriceUsd, displayCurrency, 3),
                    style = MonoMetricMedium,
                    fontWeight = FontWeight.Bold,
                    color = BravexoTextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(pnlDim)
                        .border(0.7.dp, pnlAccent.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${BravexoFormat.formatSignedCurrencyAmount(unrealizedSol, solPriceUsd, displayCurrency, 3)} (${if (roiPct >= 0) "+" else ""}${String.format(Locale.US, "%.1f", roiPct)}%)",
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pnlAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onSell25,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("pos_sell_25_${position.symbol}"),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.55f)),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 25%", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onSell50,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("pos_sell_50_${position.symbol}"),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.78f)),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 50%", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onSell100,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("pos_sell_100_${position.symbol}"),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BravexoSellRose,
                    contentColor = BravexoBgDeep
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 100%", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun TradeHistoryCard(
    fill: TradeFillEntity,
    solPriceUsd: Double = 180.0,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    onOpenChart: () -> Unit,
    onReplayClip: () -> Unit
) {
    val isBuy = fill.side == "BUY"
    val sideColor = if (isBuy) BravexoBuyGreen else BravexoSellRose
    val sideBg = if (isBuy) BravexoBuyGreenDim else BravexoSellRoseDim

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChart),
        cornerRadius = 15.dp,
        borderColor = sideColor.copy(alpha = 0.35f),
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TokenAvatar(imageUri = fill.imageUri, symbol = fill.symbol, size = 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(sideBg)
                            .border(0.6.dp, sideColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = fill.side,
                            style = MonoMetricSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = sideColor
                        )
                    }
                    Text(
                        text = fill.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = BravexoFormat.formatTimestamp(fill.timestampMillis),
                        style = MonoMetricSmall,
                        fontSize = 9.sp,
                        color = BravexoTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${BravexoFormat.formatCurrencyAmount(fill.solAmount, solPriceUsd, displayCurrency, 4)}  |  MC ${BravexoFormat.formatUsdCompact(fill.marketCapUsd)}",
                    style = MonoMetricSmall,
                    fontSize = 11.sp,
                    color = BravexoTextSecondary
                )
            }

            if (!isBuy) {
                Column(horizontalAlignment = Alignment.End) {
                    val pnlColor = if (fill.realizedPnlSol >= 0.0) BravexoBuyGreen else BravexoSellRose
                    Text(
                        text = "${if (fill.roiPercent >= 0) "+" else ""}${String.format(Locale.US, "%.1f", fill.roiPercent)}%",
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = pnlColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        onClick = onReplayClip,
                        modifier = Modifier.testTag("replay_clip_${fill.id}"),
                        shape = RoundedCornerShape(9.dp),
                        color = BravexoBrandBlue.copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, BravexoBrandTeal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = "Odtworz klip",
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Clip", style = MonoMetricSmall, fontWeight = FontWeight.Bold, color = BravexoTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionLogCard(
    log: ActionLogEntity,
    onClickMint: (String) -> Unit
) {
    val (icon, tint) = when (log.actionType) {
        "BUY" -> Icons.Rounded.TrendingUp to BravexoBuyGreen
        "SELL" -> Icons.Rounded.TrendingDown to BravexoSellRose
        "SWAP" -> Icons.Rounded.CurrencyExchange to BravexoBrandTeal
        "AUTH", "ACCESS_REQUEST" -> Icons.Rounded.AdminPanelSettings to BravexoWarnAmber
        "CALLOUT" -> Icons.Rounded.Campaign to BravexoWarnAmber
        "TOP_UP" -> Icons.Rounded.AddCircleOutline to BravexoBuyGreen
        "RESET" -> Icons.Rounded.RestartAlt to BravexoSellRose
        "CHART_OPEN" -> Icons.Rounded.CandlestickChart to BravexoBrandBlue
        "SYNC" -> Icons.Rounded.Sync to BravexoBrandTeal
        "PROFILE" -> Icons.Rounded.Person to BravexoAuroraViolet
        "SETTINGS", "FILTER_PRESET" -> Icons.Rounded.Settings to BravexoIceLight
        else -> Icons.Rounded.History to BravexoIcePrimary
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!log.mint.isNullOrBlank()) Modifier.clickable { onClickMint(log.mint) }
                else Modifier
            ),
        cornerRadius = 14.dp,
        borderColor = tint.copy(alpha = 0.28f),
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f))
                    .border(0.9.dp, tint.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = log.actionType,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = log.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = BravexoTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = BravexoFormat.formatShortTime(log.timestampMillis),
                        style = MonoMetricSmall,
                        fontSize = 9.sp,
                        color = BravexoTextMuted
                    )
                }
                Text(
                    text = log.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
