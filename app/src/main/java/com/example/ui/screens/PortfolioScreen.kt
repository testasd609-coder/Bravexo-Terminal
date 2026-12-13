package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.BravexoFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.TokenAvatar
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFill
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun PortfolioScreen(
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    totalPortfolioSol: Double,
    unrealizedPnlSol: Double,
    positions: List<PositionEntity>,
    fills: List<TradeFillEntity>,
    actionLogs: List<ActionLogEntity>,
    tokensByMint: Map<String, TokenEntity>,
    scrollResetCounter: Int,
    onSellPercent: (PositionEntity, Double) -> Unit,
    onOpenChart: (String) -> Unit,
    onReplayClip: (TradeFillEntity) -> Unit
) {
    val listState = rememberLazyListState()
    var subTab by remember { mutableIntStateOf(0) } // 0 = Positions, 1 = History, 2 = Action Log
    var historyFilter by remember { mutableStateOf("ALL") } // ALL, BUY, SELL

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
        // 4 KPI Tiles (2x2 Grid)
        item(key = "portfolio_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortfolioKpiCard(
                        title = "Total Portfolio",
                        mainVal = BravexoFormat.formatSol(totalPortfolioSol, 3),
                        subVal = BravexoFormat.formatUsdCompact(totalPortfolioSol * solPriceUsd),
                        accent = BravexoIceLight,
                        modifier = Modifier.weight(1f)
                    )
                    PortfolioKpiCard(
                        title = "Unrealized PnL",
                        mainVal = BravexoFormat.formatSignedSol(unrealizedPnlSol, 3),
                        subVal = BravexoFormat.formatSignedUsd(unrealizedPnlSol * solPriceUsd),
                        accent = if (unrealizedPnlSol >= 0.0) BravexoBuyGreen else BravexoSellRose,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortfolioKpiCard(
                        title = "Realized PnL",
                        mainVal = BravexoFormat.formatSignedSol(wallet.realizedPnlSol, 3),
                        subVal = BravexoFormat.formatSignedUsd(wallet.realizedPnlSol * solPriceUsd),
                        accent = if (wallet.realizedPnlSol >= 0.0) BravexoBuyGreen else BravexoSellRose,
                        modifier = Modifier.weight(1f)
                    )
                    PortfolioKpiCard(
                        title = "Win Rate",
                        mainVal = "${String.format(Locale.US, "%.1f", winRate)}%",
                        subVal = "$wins W / ${closedSells.size - wins} L (${closedSells.size} sells)",
                        accent = if (winRate >= 50.0) BravexoBuyGreen else BravexoWarnAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3 Sub-Tabs Switcher
        item(key = "portfolio_subtabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BravexoGlassFill)
                    .border(1.dp, BravexoGlassBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    "Pozycje (${positions.size})",
                    "Historia (${fills.size})",
                    "Action Log"
                )
                tabs.forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BravexoIcePrimary.copy(alpha = 0.22f) else BravexoBgDeep.copy(alpha = 0.35f))
                            .border(
                                0.8.dp,
                                if (selected) BravexoIcePrimary else BravexoGlassBorder.copy(alpha = 0.3f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { subTab = idx }
                            .padding(vertical = 9.dp, horizontal = 4.dp)
                            .testTag("portfolio_subtab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            color = if (selected) BravexoIceLight else BravexoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                // OPEN POSITIONS
                if (positions.isEmpty()) {
                    item(key = "positions_empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = "Brak otwartych pozycji",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kup dowolny token z Trenches lub Analyzer, aby sledzic pozycje na zywo i sprzedawac jednym kliknieciem.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                } else {
                    items(items = positions, key = { it.mint }) { pos ->
                        val liveTok = tokensByMint[pos.mint]
                        OpenPositionCard(
                            position = pos,
                            liveToken = liveTok,
                            solPriceUsd = solPriceUsd,
                            onOpenChart = { onOpenChart(pos.mint) },
                            onSell25 = { onSellPercent(pos, 25.0) },
                            onSell50 = { onSellPercent(pos, 50.0) },
                            onSell100 = { onSellPercent(pos, 100.0) }
                        )
                    }
                }
            }

            1 -> {
                // TRADE HISTORY
                item(key = "history_filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterPillChip("All", historyFilter == "ALL") { historyFilter = "ALL" }
                        FilterPillChip("Buys", historyFilter == "BUY", BravexoBuyGreen) { historyFilter = "BUY" }
                        FilterPillChip("Sells", historyFilter == "SELL", BravexoSellRose) { historyFilter = "SELL" }
                    }
                }

                if (filteredFills.isEmpty()) {
                    item(key = "history_empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = "Brak transakcji w historii",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Wszystkie paper trade'y zapisuja sie trwale w lokalnej bazie SQLite (.db).",
                                style = MaterialTheme.typography.bodySmall,
                                color = BravexoTextSecondary
                            )
                        }
                    }
                } else {
                    items(items = filteredFills, key = { it.id }) { fill ->
                        TradeHistoryCard(
                            fill = fill,
                            onOpenChart = { onOpenChart(fill.mint) },
                            onReplayClip = { onReplayClip(fill) }
                        )
                    }
                }
            }

            else -> {
                // ACTION LOG (.db)
                if (actionLogs.isEmpty()) {
                    item(key = "logs_empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                            Text(
                                text = "Dziennik akcji jest pusty",
                                style = MaterialTheme.typography.titleSmall,
                                color = BravexoTextPrimary
                            )
                        }
                    }
                } else {
                    items(items = actionLogs, key = { it.id }) { log ->
                        ActionLogCard(
                            log = log,
                            onClickMint = { mint -> onOpenChart(mint) }
                        )
                    }
                }
            }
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
    GlassCard(modifier = modifier, cornerRadius = 14.dp, contentPadding = 11.dp) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = BravexoTextSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mainVal,
            style = MonoMetricLarge,
            fontSize = 16.sp,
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

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("position_card_${position.symbol}"),
        cornerRadius = 16.dp,
        borderColor = pnlAccent.copy(alpha = 0.4f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenChart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TokenAvatar(
                imageUri = liveToken?.imageUri?.ifBlank { position.imageUri } ?: position.imageUri,
                symbol = position.symbol,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = position.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = BravexoTextPrimary
                )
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
                    text = BravexoFormat.formatSol(valueSol, 3),
                    style = MonoMetricMedium,
                    color = BravexoTextPrimary
                )
                Text(
                    text = "${BravexoFormat.formatSignedSol(unrealizedSol, 3)} (${if (roiPct >= 0) "+" else ""}${String.format(Locale.US, "%.1f", roiPct)}%)",
                    style = MonoMetricSmall,
                    fontWeight = FontWeight.Bold,
                    color = pnlAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Direct mobile Sell 25% / Sell 50% / Sell 100% buttons — zero horizontal scrolling!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onSell25,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("pos_sell_25_${position.symbol}"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.55f)),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 25%", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onSell50,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("pos_sell_50_${position.symbol}"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BravexoSellRose.copy(alpha = 0.72f)),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 50%", color = BravexoSellRose, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = onSell100,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("pos_sell_100_${position.symbol}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BravexoSellRose,
                    contentColor = BravexoBgDeep
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Sell 100%", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TradeHistoryCard(
    fill: TradeFillEntity,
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
        cornerRadius = 14.dp,
        contentPadding = 11.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TokenAvatar(imageUri = fill.imageUri, symbol = fill.symbol, size = 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(sideBg)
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
                        color = BravexoTextPrimary
                    )
                    Text(
                        text = BravexoFormat.formatTimestamp(fill.timestampMillis),
                        style = MonoMetricSmall,
                        fontSize = 9.sp,
                        color = BravexoTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${String.format(Locale.US, "%.4f", fill.solAmount)} SOL  |  MC ${BravexoFormat.formatUsdCompact(fill.marketCapUsd)}",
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
                        color = pnlColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        onClick = onReplayClip,
                        modifier = Modifier.testTag("replay_clip_${fill.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = BravexoIcePrimary.copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, BravexoGlassBorderBright)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = "Odtworz klip",
                                tint = BravexoIceLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Clip", style = MonoMetricSmall, color = BravexoIceLight)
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
        "CALLOUT" -> Icons.Rounded.Campaign to BravexoWarnAmber
        "TOP_UP" -> Icons.Rounded.AddCircleOutline to BravexoBuyGreen
        "RESET" -> Icons.Rounded.RestartAlt to BravexoSellRose
        "CHART_OPEN" -> Icons.Rounded.CandlestickChart to BravexoIcePrimary
        "SYNC" -> Icons.Rounded.Sync to BravexoIceLight
        "PROFILE" -> Icons.Rounded.Person to BravexoIceLight
        "SETTINGS", "FILTER_PRESET" -> Icons.Rounded.Settings to BravexoTextSecondary
        else -> Icons.Rounded.History to BravexoIcePrimary
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!log.mint.isNullOrBlank()) Modifier.clickable { onClickMint(log.mint) }
                else Modifier
            ),
        cornerRadius = 13.dp,
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f))
                    .border(0.8.dp, tint.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = log.actionType,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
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
