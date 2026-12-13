package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.PositionEntity
import com.example.data.local.entity.TokenEntity
import com.example.data.local.entity.TradeFillEntity
import com.example.data.local.entity.WalletStateEntity
import com.example.domain.math.BondingCurveMath
import com.example.domain.model.ChartStyle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ChartValueMode
import com.example.domain.model.DisplayCurrency
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.ui.components.BondingCurveProgressBar
import com.example.ui.components.BravexoFormat
import com.example.ui.components.CircularCurveTokenAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveCandlestickChart
import com.example.ui.components.LaunchpadBadge
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.SocialAndAuditStrip
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BravexoAuroraViolet
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBrandBlue
import com.example.ui.theme.BravexoBrandTeal
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenBright
import com.example.ui.theme.BravexoBuyGreenDim
import com.example.ui.theme.BravexoGlassBorder
import com.example.ui.theme.BravexoGlassBorderBright
import com.example.ui.theme.BravexoGlassFillElevated
import com.example.ui.theme.BravexoIceLight
import com.example.ui.theme.BravexoIcePrimary
import com.example.ui.theme.BravexoMidnight
import com.example.ui.theme.BravexoNeonCyan
import com.example.ui.theme.BravexoSellRose
import com.example.ui.theme.BravexoSellRoseDim
import com.example.ui.theme.BravexoTextMuted
import com.example.ui.theme.BravexoTextPrimary
import com.example.ui.theme.BravexoTextSecondary
import com.example.ui.theme.BravexoWarnAmber
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.launchpadAccentColor
import java.util.Locale

@Composable
fun AnalyzerScreen(
    token: TokenEntity?,
    position: PositionEntity?,
    wallet: WalletStateEntity,
    solPriceUsd: Double,
    displayCurrency: DisplayCurrency = DisplayCurrency.SOL,
    candles: List<OhlcvCandle>,
    userFills: List<TradeFillEntity>,
    liveTrades: List<LiveMarketTrade>,
    riskMetrics: RiskMomentumMetrics,
    timeframe: ChartTimeframe,
    chartStyle: ChartStyle,
    valueMode: ChartValueMode,
    isLoadingChart: Boolean,
    scrollResetCounter: Int,
    onTimeframeSelected: (ChartTimeframe) -> Unit,
    onChartStyleSelected: (ChartStyle) -> Unit,
    onValueModeSelected: (ChartValueMode) -> Unit,
    onRefreshChart: () -> Unit,
    onExecuteBuy: (TokenEntity, Double) -> Unit,
    onExecuteSell: (String, Double, Boolean) -> Unit,
    onAddCallout: (TokenEntity, String) -> Unit,
    onReplayClip: (TradeFillEntity) -> Unit,
    onCopyMintToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val clipboard = LocalClipboardManager.current

    var isBuyMode by remember { mutableStateOf(true) }
    var buySolInput by remember(token?.mint) { mutableStateOf("0.5") }
    var sellTokenInput by remember(token?.mint) { mutableStateOf("") }
    var tapeTabIndex by remember { mutableIntStateOf(0) } // 0 = Live Tape, 1 = My Fills
    var showCalloutDialog by remember { mutableStateOf(false) }
    var calloutNote by remember { mutableStateOf("") }

    LaunchedEffect(scrollResetCounter) {
        scrollState.scrollTo(0)
    }

    if (token == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentStart = BravexoBrandBlue,
                accentEnd = BravexoBrandTeal,
                contentPadding = 24.dp
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BravexoBrandTeal.copy(alpha = 0.16f))
                        .border(1.dp, BravexoBrandTeal.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CandlestickChart,
                        contentDescription = null,
                        tint = BravexoBrandTeal,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.navAnalyzer,
                    style = MaterialTheme.typography.titleMedium,
                    color = BravexoTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.analyzerNoToken,
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
            }
        }
        return
    }

    val parsedBuySol = BondingCurveMath.parseNumericInput(buySolInput) ?: 0.0
    val parsedSellTokens = BondingCurveMath.parseNumericInput(sellTokenInput) ?: 0.0
    val lpAccent = launchpadAccentColor(token.launchpad)
    val hasBoughtToken = remember(position, userFills) {
        (position != null && position.tokenAmount > 0.0) || userFills.any { it.side == "BUY" }
    }

    val activeQuote = remember(token, isBuyMode, parsedBuySol, parsedSellTokens, wallet.priorityFeeSol, solPriceUsd) {
        if (isBuyMode) {
            BondingCurveMath.quoteBuy(token, parsedBuySol, wallet.priorityFeeSol, solPriceUsd)
        } else {
            BondingCurveMath.quoteSell(token, parsedSellTokens, wallet.priorityFeeSol, solPriceUsd)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("analyzer_scroll_container"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. HOLOGRAPHIC TOKEN HEADER CARD
        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            accentStart = lpAccent,
            accentEnd = BravexoBrandTeal,
            contentPadding = 13.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularCurveTokenAvatar(
                    imageUri = token.imageUri,
                    symbol = token.symbol,
                    launchpad = token.launchpad,
                    progressPercent = token.bondingCurveProgress,
                    isMigrated = token.isMigrated,
                    size = 54.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = token.symbol,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BravexoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LaunchpadBadge(launchpadKey = token.launchpad)
                        Text(
                            text = BravexoFormat.formatAge(token.createdAtMillis),
                            style = MonoMetricSmall,
                            color = BravexoBrandTeal
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(BravexoBgDeep.copy(alpha = 0.65f))
                                .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(7.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(token.mint))
                                    onCopyMintToast("Skopiowano mint: ${BravexoFormat.shortenAddress(token.mint)}")
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BravexoFormat.shortenAddress(token.mint),
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                color = BravexoTextSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Kopiuj adres mint",
                                tint = BravexoBrandTeal,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        SocialAndAuditStrip(
                            twitter = token.twitter,
                            website = token.website,
                            telegram = token.telegram,
                            mintAuthDisabled = token.mintAuthDisabled,
                            freezeAuthDisabled = token.freezeAuthDisabled,
                            isVerified = token.isVerified
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (hasBoughtToken) {
                            showCalloutDialog = true
                        } else {
                            onCopyMintToast(strings.toastBuyRequiredForCallout)
                        }
                    },
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("analyzer_callout_button"),
                    shape = RoundedCornerShape(11.dp),
                    color = if (hasBoughtToken) BravexoWarnAmberDim else BravexoMidnight,
                    border = BorderStroke(
                        1.dp,
                        if (hasBoughtToken) BravexoWarnAmber.copy(alpha = 0.85f) else BravexoGlassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasBoughtToken) Icons.Rounded.Campaign else Icons.Rounded.Lock,
                            contentDescription = if (hasBoughtToken) strings.analyzerAddCallout else strings.analyzerBuyToCalloutHint,
                            tint = if (hasBoughtToken) BravexoWarnAmber else BravexoTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Call",
                            fontSize = 11.sp,
                            color = if (hasBoughtToken) BravexoTextPrimary else BravexoTextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(11.dp))

            // Primary Telemetry Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.58f))
                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyzerHeroMetric(
                    label = "Market Cap",
                    value = BravexoFormat.formatUsdCompact(token.marketCapUsd),
                    valueColor = BravexoTextPrimary,
                    align = Alignment.Start
                )
                AnalyzerHeroMetric(
                    label = if (displayCurrency == DisplayCurrency.USD) "Cena ($)" else "Cena (SOL)",
                    value = if (displayCurrency == DisplayCurrency.USD) {
                        val pUsd = token.priceSol * solPriceUsd
                        if (pUsd >= 0.01) "$${String.format(Locale.US, "%.4f", pUsd)}"
                        else "$${String.format(Locale.US, "%.7f", pUsd)}"
                    } else {
                        BravexoFormat.formatPriceSol(token.priceSol)
                    },
                    valueColor = BravexoIceLight,
                    align = Alignment.CenterHorizontally
                )
                AnalyzerHeroMetric(
                    label = "Wolumen",
                    value = if (displayCurrency == DisplayCurrency.USD) {
                        val vUsd = if (token.volume24hUsd > 0.0) token.volume24hUsd else token.volumeSol * solPriceUsd
                        BravexoFormat.formatUsdCompact(vUsd)
                    } else {
                        "${String.format(Locale.US, "%.1f", token.volumeSol)} SOL"
                    },
                    valueColor = BravexoBuyGreen,
                    align = Alignment.End
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Pro On-Chain Micro Telemetry Strip (Liquidity, Holders, Top10, Organic)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnalyzerMicroStatPill(
                    label = "LIQ",
                    value = if (token.liquidityUsd > 0.0) BravexoFormat.formatUsdCompact(token.liquidityUsd) else "--",
                    accent = BravexoBrandBlue,
                    modifier = Modifier.weight(1f)
                )
                AnalyzerMicroStatPill(
                    label = "HOLD",
                    value = if (token.holderCount > 0) BravexoFormat.formatCountCompact(token.holderCount) else "--",
                    accent = BravexoBrandTeal,
                    modifier = Modifier.weight(1f)
                )
                AnalyzerMicroStatPill(
                    label = "TOP10",
                    value = if (token.topHoldersPercent > 0.0) "${String.format(Locale.US, "%.0f", token.topHoldersPercent)}%" else "--",
                    accent = if (token.topHoldersPercent > 35.0) BravexoSellRose else BravexoIceLight,
                    modifier = Modifier.weight(1f)
                )
                AnalyzerMicroStatPill(
                    label = "ORG",
                    value = if (token.organicScore > 0.0) "${token.organicScore.toInt()}" else "--",
                    accent = if (token.organicScore >= 60.0) BravexoBuyGreen else BravexoWarnAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BondingCurveProgressBar(
                    progressPercent = token.bondingCurveProgress,
                    isMigrated = token.isMigrated,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (token.isMigrated) BravexoBuyGreenDim else BravexoBrandBlue.copy(alpha = 0.16f)
                        )
                        .border(
                            0.7.dp,
                            if (token.isMigrated) BravexoBuyGreen.copy(alpha = 0.6f) else BravexoBrandTeal.copy(alpha = 0.5f),
                            RoundedCornerShape(7.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (token.isMigrated) "MIGRATED" else "${String.format(Locale.US, "%.1f", token.bondingCurveProgress)}%",
                        style = MonoMetricSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (token.isMigrated) BravexoBuyGreen else BravexoBrandTeal
                    )
                }
            }
        }

        // 2. CHART CONTROLS & INTERACTIVE CANDLESTICK/AREA CHART
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartTimeframe.entries.forEach { tf ->
                    FilterPillChip(
                        label = tf.label,
                        selected = timeframe == tf,
                        accent = BravexoBrandTeal,
                        onClick = { onTimeframeSelected(tf) }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                FilterPillChip(
                    label = "Candles",
                    selected = chartStyle == ChartStyle.CANDLES,
                    accent = BravexoBrandBlue,
                    onClick = { onChartStyleSelected(ChartStyle.CANDLES) }
                )
                FilterPillChip(
                    label = "Area",
                    selected = chartStyle == ChartStyle.AREA,
                    accent = BravexoAuroraViolet,
                    onClick = { onChartStyleSelected(ChartStyle.AREA) }
                )
                FilterPillChip(
                    label = if (valueMode == ChartValueMode.MCAP_USD) "MCap ($)" else "Price (SOL)",
                    selected = true,
                    accent = BravexoBuyGreen,
                    onClick = {
                        onValueModeSelected(
                            if (valueMode == ChartValueMode.MCAP_USD) ChartValueMode.PRICE_SOL
                            else ChartValueMode.MCAP_USD
                        )
                    }
                )
                IconButton(
                    onClick = onRefreshChart,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Odswiez wykres",
                        tint = BravexoBrandTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            InteractiveCandlestickChart(
                candles = candles,
                userFills = userFills,
                chartStyle = chartStyle,
                valueMode = valueMode,
                solPriceUsd = solPriceUsd,
                totalSupply = token.totalSupply,
                isLoading = isLoadingChart
            )
        }

        // 3. 1:1 PUMP.FUN GLOWING COCKPIT BUY / SELL TERMINAL (ZERO SLIPPAGE / SELL BLOCKS)
        NeonGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pump_trade_panel"),
            cornerRadius = 20.dp,
            accentStart = if (isBuyMode) BravexoBuyGreen else BravexoSellRose,
            accentEnd = if (isBuyMode) BravexoBrandTeal else BravexoAuroraViolet,
            contentPadding = 14.dp
        ) {
            // Luminous Buy / Sell Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.85f))
                    .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(13.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isBuyMode) {
                                Brush.horizontalGradient(listOf(BravexoBuyGreen, BravexoBrandTeal))
                            } else {
                                Brush.horizontalGradient(listOf(BravexoMidnight, BravexoMidnight))
                            }
                        )
                        .clickable { isBuyMode = true }
                        .padding(vertical = 11.dp)
                        .testTag("trade_tab_buy"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BUY",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = if (isBuyMode) BravexoBgDeep else BravexoTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (!isBuyMode) {
                                Brush.horizontalGradient(listOf(BravexoSellRose, Color(0xFFF43F5E)))
                            } else {
                                Brush.horizontalGradient(listOf(BravexoMidnight, BravexoMidnight))
                            }
                        )
                        .clickable { isBuyMode = false }
                        .padding(vertical = 11.dp)
                        .testTag("trade_tab_sell"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SELL",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = if (!isBuyMode) BravexoBgDeep else BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isBuyMode) {
                // BUY MODE: Free numeric entry (., supported) for ANY SOL amount up to full MAX balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kwota (SOL)", style = MaterialTheme.typography.labelMedium, color = BravexoTextSecondary)
                    Text(
                        text = if (displayCurrency == DisplayCurrency.USD) {
                            "Saldo: ${BravexoFormat.formatUsdCompact(wallet.solBalance * solPriceUsd)} (${String.format(Locale.US, "%.2f", wallet.solBalance)} SOL)"
                        } else {
                            "Saldo: ${BravexoFormat.formatSol(wallet.solBalance, 4)}"
                        },
                        style = MonoMetricSmall,
                        color = BravexoBrandTeal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = buySolInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        buySolInput = filtered
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_sol_amount_input"),
                    singleLine = true,
                    placeholder = { Text("0.00", color = BravexoTextMuted) },
                    suffix = {
                        Text("SOL", style = MonoMetricMedium, color = BravexoBuyGreen, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoMetricMedium.copy(fontSize = 18.sp, color = BravexoTextPrimary),
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBuyGreen,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedContainerColor = BravexoBgDeep.copy(alpha = 0.9f),
                        unfocusedContainerColor = BravexoBgDeep.copy(alpha = 0.85f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Pump.fun Quick Buy Chips: Reset, 0.1, 0.5, 1, 5, MAX
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val buyChips = listOf(
                        "Reset" to { buySolInput = "" },
                        "0.1" to { buySolInput = "0.1" },
                        "0.5" to { buySolInput = "0.5" },
                        "1" to { buySolInput = "1" },
                        "5" to { buySolInput = "5" },
                        "MAX" to {
                            val maxSol = wallet.solBalance.coerceAtLeast(0.0)
                            buySolInput = String.format(Locale.US, "%.4f", maxSol).trimEnd('0').trimEnd('.')
                        }
                    )
                    buyChips.forEach { (label, action) ->
                        val isMax = label == "MAX"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isMax) BravexoBuyGreenDim else BravexoMidnight)
                                .border(
                                    0.9.dp,
                                    if (isMax) BravexoBuyGreen.copy(alpha = 0.65f) else BravexoGlassBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable(onClick = action)
                                .padding(vertical = 8.dp)
                                .testTag("buy_preset_${label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMax) BravexoBuyGreen else BravexoIceLight,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                // SELL MODE: Free numeric entry + Reset / 25% / 50% / 75% / 100% (ZERO blocks!)
                val ownedTokens = position?.tokenAmount ?: 0.0
                val estValueSol = ownedTokens * token.priceSol
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ilosc (${token.symbol})", style = MaterialTheme.typography.labelMedium, color = BravexoTextSecondary)
                    Text(
                        text = "Masz: ${BravexoFormat.formatTokensCompact(ownedTokens)} (${String.format(Locale.US, "%.3f", estValueSol)} SOL)",
                        style = MonoMetricSmall,
                        color = BravexoSellRose
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = sellTokenInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        sellTokenInput = filtered
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sell_token_amount_input"),
                    singleLine = true,
                    placeholder = { Text("0.00", color = BravexoTextMuted) },
                    suffix = {
                        Text(token.symbol, style = MonoMetricSmall, color = BravexoSellRose, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoMetricMedium.copy(fontSize = 18.sp, color = BravexoTextPrimary),
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoSellRose,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedContainerColor = BravexoBgDeep.copy(alpha = 0.9f),
                        unfocusedContainerColor = BravexoBgDeep.copy(alpha = 0.85f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val sellChips = listOf(
                        "Reset" to 0.0,
                        "25%" to 0.25,
                        "50%" to 0.50,
                        "75%" to 0.75,
                        "100%" to 1.00
                    )
                    sellChips.forEach { (label, frac) ->
                        val isAll = label == "100%"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isAll) BravexoSellRoseDim else BravexoMidnight)
                                .border(
                                    0.9.dp,
                                    if (isAll) BravexoSellRose.copy(alpha = 0.65f) else BravexoGlassBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    sellTokenInput = if (frac <= 0.0 || ownedTokens <= 0.0) ""
                                    else String.format(Locale.US, "%.4f", ownedTokens * frac).trimEnd('0').trimEnd('.')
                                }
                                .padding(vertical = 8.dp)
                                .testTag("sell_preset_${label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAll) BravexoSellRose else BravexoIceLight,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bonding Curve Quote Breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.74f))
                    .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                QuoteLine(
                    label = if (isBuyMode) "Otrzymasz (szac.)" else "Otrzymasz SOL",
                    value = if (isBuyMode) {
                        "${BravexoFormat.formatTokensCompact(activeQuote.tokenOutputOrInput)} ${token.symbol}"
                    } else {
                        "${BravexoFormat.formatSol(activeQuote.solInputOrOutput, 4)} (${BravexoFormat.formatUsdCompact(activeQuote.solInputOrOutput * solPriceUsd)})"
                    },
                    valueColor = BravexoTextPrimary
                )
                QuoteLine(
                    label = "Prowizja Pump.fun (1%) + Priority",
                    value = "${String.format(Locale.US, "%.5f", activeQuote.totalFeeSol)} SOL",
                    valueColor = BravexoTextSecondary
                )
                QuoteLine(
                    label = "Price Impact (x*y=k)",
                    value = "${String.format(Locale.US, "%.2f", activeQuote.priceImpactPercent)}%",
                    valueColor = if (activeQuote.isHighImpactWarning) BravexoWarnAmber else BravexoBrandTeal
                )
            }

            // Non-blocking high price impact warning (>= 10%)
            if (activeQuote.isHighImpactWarning) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BravexoWarnAmberDim)
                        .border(0.9.dp, BravexoWarnAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = BravexoWarnAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Wysoki price impact (${String.format(Locale.US, "%.1f", activeQuote.priceImpactPercent)}%). Informacja nieblokujaca — zlecenie przejdzie natychmiast.",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = BravexoWarnAmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val canExecute = if (isBuyMode) {
                parsedBuySol > 0.0 && parsedBuySol <= wallet.solBalance + 1e-9
            } else {
                (position?.tokenAmount ?: 0.0) > 0.0 && parsedSellTokens > 0.0
            }

            val ctaBrush = when {
                !canExecute -> Brush.horizontalGradient(listOf(BravexoMidnight, BravexoMidnight))
                isBuyMode -> Brush.horizontalGradient(listOf(BravexoBuyGreenBright, BravexoBuyGreen, BravexoBrandTeal))
                else -> Brush.horizontalGradient(listOf(BravexoSellRose, Color(0xFFF43F5E)))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ctaBrush)
                    .border(
                        width = if (canExecute) 1.dp else 0.7.dp,
                        color = if (canExecute) Color.White.copy(alpha = 0.28f) else BravexoGlassBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = canExecute) {
                        if (isBuyMode) {
                            onExecuteBuy(token, parsedBuySol)
                        } else {
                            val owned = position?.tokenAmount ?: 0.0
                            val sellAll = parsedSellTokens >= owned * 0.999
                            onExecuteSell(token.mint, parsedSellTokens, sellAll)
                            if (sellAll) sellTokenInput = ""
                        }
                    }
                    .testTag(if (isBuyMode) "place_buy_order_button" else "place_sell_order_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (canExecute) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = BravexoBgDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = if (isBuyMode) {
                            if (parsedBuySol > wallet.solBalance + 1e-9) "Niewystarczajace saldo SOL"
                            else "Kup ${token.symbol} za ${String.format(Locale.US, "%.3f", parsedBuySol)} SOL"
                        } else {
                            if ((position?.tokenAmount ?: 0.0) <= 0.0) "Brak posiadanych tokenow"
                            else "Sprzedaj ${BravexoFormat.formatTokensCompact(parsedSellTokens)} ${token.symbol}"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (canExecute) BravexoBgDeep else BravexoTextMuted
                    )
                }
            }
        }

        // 3B. PUMP.FUN-STYLE TRADE CALLOUT BANNER (UNLOCKED AFTER BUYING THIS TOKEN)
        if (hasBoughtToken) {
            val latestBuy = remember(userFills) { userFills.lastOrNull { it.side == "BUY" } }
            val entryMcap = position?.avgEntryMcapUsd?.takeIf { it > 0.0 }
                ?: latestBuy?.marketCapUsd
                ?: token.marketCapUsd
            NeonGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trade_callout_unlocked_card"),
                cornerRadius = 17.dp,
                accentStart = BravexoWarnAmber,
                accentEnd = BravexoBrandTeal,
                contentPadding = 12.dp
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
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BravexoWarnAmberDim)
                                .border(0.9.dp, BravexoWarnAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = BravexoWarnAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        Column {
                            Text(
                                text = strings.analyzerAddCallout,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BravexoTextPrimary
                            )
                            Text(
                                text = "${strings.calloutsCallMc} ${BravexoFormat.formatUsdCompact(entryMcap)}  |  ${strings.calloutsLiveMc} ${BravexoFormat.formatUsdCompact(token.marketCapUsd)}",
                                style = MonoMetricSmall,
                                fontSize = 9.5.sp,
                                color = BravexoBrandTeal
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showCalloutDialog = true },
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("trade_add_callout_cta"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BravexoWarnAmber,
                            contentColor = BravexoBgDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("Callout", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // 4. RISK, AUDIT & MOMENTUM ANALYZER
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            borderColor = BravexoBrandBlue.copy(alpha = 0.45f),
            contentPadding = 13.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = BravexoBrandTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Audit & Momentum Telemetry",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BravexoTextPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (token.mintAuthDisabled && token.freezeAuthDisabled) BravexoBuyGreen else BravexoSellRose,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Contract Security Audit Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuditBadgePill(
                    label = if (token.mintAuthDisabled) "Mint Auth: OFF" else "Mint Auth: ON",
                    isSafe = token.mintAuthDisabled,
                    modifier = Modifier.weight(1f)
                )
                AuditBadgePill(
                    label = if (token.freezeAuthDisabled) "Freeze Auth: OFF" else "Freeze Auth: ON",
                    isSafe = token.freezeAuthDisabled,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            PressureBarRow(
                label = "Presja 1m",
                buyVol = riskMetrics.buyVolume1mSol,
                sellVol = riskMetrics.sellVolume1mSol,
                buyCnt = riskMetrics.buyCount1m,
                sellCnt = riskMetrics.sellCount1m
            )
            Spacer(modifier = Modifier.height(8.dp))
            PressureBarRow(
                label = "Presja 5m",
                buyVol = riskMetrics.buyVolume5mSol,
                sellVol = riskMetrics.sellVolume5mSol,
                buyCnt = riskMetrics.buyCount5m,
                sellCnt = riskMetrics.sellCount5m
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.7.dp, color = BravexoGlassBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aktywnosc portfela Deva", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = BravexoTextMuted)
                    Text(
                        text = riskMetrics.devWalletActivity,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (riskMetrics.devSoldDetected) BravexoSellRose else BravexoBuyGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sniperzy (pierwsze 15s)", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = BravexoTextSecondary)
                Text(
                    text = "${riskMetrics.sniperCount15s} portfeli (${String.format(Locale.US, "%.2f", riskMetrics.sniperSol15s)} SOL)",
                    style = MonoMetricSmall,
                    color = if (riskMetrics.sniperCount15s > 4) BravexoWarnAmber else BravexoBrandTeal
                )
            }
        }

        // 5. LIVE TRADE TAPE / MY FILLS
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            contentPadding = 13.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPillChip(
                    label = "Live Trade Tape (${liveTrades.size})",
                    selected = tapeTabIndex == 0,
                    accent = BravexoBrandTeal,
                    onClick = { tapeTabIndex = 0 }
                )
                FilterPillChip(
                    label = "My Fills (${userFills.size})",
                    selected = tapeTabIndex == 1,
                    accent = BravexoBuyGreen,
                    onClick = { tapeTabIndex = 1 }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (tapeTabIndex == 0) {
                if (liveTrades.isEmpty()) {
                    Text(
                        text = "Nasluchiwanie prawdziwych transakcji on-chain z PumpPortal...",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        liveTrades.take(25).forEach { t ->
                            val accent = if (t.isBuy) BravexoBuyGreen else BravexoSellRose
                            val pillBg = if (t.isBuy) BravexoBuyGreenDim else BravexoSellRoseDim
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(BravexoMidnight.copy(alpha = 0.78f))
                                    .border(0.6.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(pillBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (t.isBuy) "BUY" else "SELL",
                                        style = MonoMetricSmall,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = if (displayCurrency == DisplayCurrency.USD) {
                                        BravexoFormat.formatUsdCompact(t.solAmount * solPriceUsd)
                                    } else {
                                        "${String.format(Locale.US, "%.3f", t.solAmount)} SOL"
                                    },
                                    style = MonoMetricSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BravexoTextPrimary
                                )
                                Text(
                                    text = BravexoFormat.formatTokensCompact(t.tokenAmount),
                                    style = MonoMetricSmall,
                                    color = BravexoTextSecondary
                                )
                                Text(
                                    text = BravexoFormat.formatShortTime(t.timestampMillis),
                                    style = MonoMetricSmall,
                                    fontSize = 10.sp,
                                    color = BravexoTextMuted
                                )
                            }
                        }
                    }
                }
            } else {
                if (userFills.isEmpty()) {
                    Text(
                        text = "Brak Twoich paper trade'ow dla ${token.symbol}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BravexoTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        userFills.reversed().forEach { f ->
                            val isBuy = f.side == "BUY"
                            val accent = if (isBuy) BravexoBuyGreen else BravexoSellRose
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BravexoMidnight.copy(alpha = 0.82f))
                                    .border(0.7.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${f.side}  ${String.format(Locale.US, "%.4f", f.solAmount)} SOL",
                                        style = MonoMetricSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "MC ${BravexoFormat.formatUsdCompact(f.marketCapUsd)}  |  ${BravexoFormat.formatTimestamp(f.timestampMillis)}",
                                        style = MonoMetricSmall,
                                        fontSize = 9.sp,
                                        color = BravexoTextMuted
                                    )
                                }
                                if (isBuy) {
                                    Surface(
                                        onClick = { showCalloutDialog = true },
                                        modifier = Modifier.testTag("fill_callout_button_${f.id}"),
                                        shape = RoundedCornerShape(9.dp),
                                        color = BravexoWarnAmberDim,
                                        border = BorderStroke(0.9.dp, BravexoWarnAmber.copy(alpha = 0.75f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Campaign,
                                                contentDescription = "Dodaj callout na trade",
                                                tint = BravexoWarnAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Callout", style = MonoMetricSmall, fontWeight = FontWeight.Bold, color = BravexoTextPrimary)
                                        }
                                    }
                                } else if (f.isClosingTrade) {
                                    Surface(
                                        onClick = { onReplayClip(f) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = BravexoBrandBlue.copy(alpha = 0.22f),
                                        border = BorderStroke(0.9.dp, BravexoBrandTeal)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayCircleOutline,
                                                contentDescription = "Odtworz klip",
                                                tint = BravexoBrandTeal,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Clip", style = MonoMetricSmall, fontWeight = FontWeight.Bold, color = BravexoTextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showCalloutDialog) {
        AlertDialog(
            onDismissRequest = { showCalloutDialog = false },
            containerColor = BravexoGlassFillElevated,
            title = { Text("${strings.analyzerCalloutDialogTitle}: ${token.symbol}", color = BravexoTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${strings.calloutsCallMc}: ${BravexoFormat.formatUsdCompact(token.marketCapUsd)}",
                        style = MonoMetricSmall,
                        color = BravexoBrandTeal
                    )
                    OutlinedTextField(
                        value = calloutNote,
                        onValueChange = { calloutNote = it },
                        label = { Text(strings.analyzerCalloutNoteLabel) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BravexoBrandTeal,
                            unfocusedBorderColor = BravexoGlassBorder,
                            focusedTextColor = BravexoTextPrimary,
                            unfocusedTextColor = BravexoTextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCallout(token, calloutNote)
                        calloutNote = ""
                        showCalloutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoBrandTeal, contentColor = BravexoBgDeep)
                ) {
                    Text(strings.analyzerPublishCallout, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalloutDialog = false }) {
                    Text(strings.analyzerCancel, color = BravexoTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AnalyzerHeroMetric(
    label: String,
    value: String,
    valueColor: Color,
    align: Alignment.Horizontal
) {
    Column(horizontalAlignment = align) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 9.5.sp, color = BravexoTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoMetricMedium,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun AnalyzerMicroStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(BravexoBgDeep.copy(alpha = 0.56f))
            .border(0.7.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MonoMetricSmall, fontSize = 8.5.sp, color = BravexoTextMuted)
        Text(
            text = value,
            style = MonoMetricSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AuditBadgePill(
    label: String,
    isSafe: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isSafe) BravexoBuyGreen else BravexoSellRose
    val bg = if (isSafe) BravexoBuyGreenDim else BravexoSellRoseDim
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(0.8.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MonoMetricSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun QuoteLine(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = BravexoTextSecondary)
        Text(value, style = MonoMetricSmall, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
private fun PressureBarRow(
    label: String,
    buyVol: Double,
    sellVol: Double,
    buyCnt: Int,
    sellCnt: Int
) {
    val total = buyVol + sellVol
    val buyFraction = if (total > 0.0) (buyVol / total).toFloat().coerceIn(0.05f, 0.95f) else 0.5f

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$label  B: ${String.format(Locale.US, "%.2f", buyVol)} SOL ($buyCnt)",
                style = MonoMetricSmall,
                fontSize = 10.sp,
                color = BravexoBuyGreen
            )
            Text(
                text = "S: ${String.format(Locale.US, "%.2f", sellVol)} SOL ($sellCnt)",
                style = MonoMetricSmall,
                fontSize = 10.sp,
                color = BravexoSellRose
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BravexoMidnight)
                .border(0.5.dp, BravexoGlassBorder, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(buyFraction)
                    .height(8.dp)
                    .background(Brush.horizontalGradient(listOf(BravexoBuyGreenBright, BravexoBrandTeal)))
            )
            Box(
                modifier = Modifier
                    .weight(1f - buyFraction)
                    .height(8.dp)
                    .background(Brush.horizontalGradient(listOf(BravexoSellRose, Color(0xFFF43F5E))))
            )
        }
    }
}
