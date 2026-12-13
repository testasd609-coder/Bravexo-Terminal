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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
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
import com.example.domain.model.LiveMarketTrade
import com.example.domain.model.OhlcvCandle
import com.example.domain.model.RiskMomentumMetrics
import com.example.ui.components.BondingCurveProgressBar
import com.example.ui.components.BravexoFormat
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveCandlestickChart
import com.example.ui.components.TokenAvatar
import com.example.ui.theme.BravexoBgDeep
import com.example.ui.theme.BravexoBuyGreen
import com.example.ui.theme.BravexoBuyGreenDim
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
import com.example.ui.theme.BravexoWarnAmberDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun AnalyzerScreen(
    token: TokenEntity?,
    position: PositionEntity?,
    wallet: WalletStateEntity,
    solPriceUsd: Double,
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
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                Text(
                    text = "Wybierz token z Trenches lub Database",
                    style = MaterialTheme.typography.titleMedium,
                    color = BravexoTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Kliknij dowolny token lub przycisk Chart, aby otworzyc wykres swiecowy live i terminal Buy/Sell.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BravexoTextSecondary
                )
            }
        }
        return
    }

    val parsedBuySol = BondingCurveMath.parseNumericInput(buySolInput) ?: 0.0
    val parsedSellTokens = BondingCurveMath.parseNumericInput(sellTokenInput) ?: 0.0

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
        // 1. TOKEN HEADER CARD
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            borderColor = BravexoGlassBorderBright,
            contentPadding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TokenAvatar(imageUri = token.imageUri, symbol = token.symbol, size = 46.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = token.symbol,
                            style = MaterialTheme.typography.titleLarge,
                            color = BravexoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = BravexoFormat.formatAge(token.createdAtMillis),
                            style = MonoMetricSmall,
                            color = BravexoIcePrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(token.mint))
                                onCopyMintToast("Skopiowano mint: ${BravexoFormat.shortenAddress(token.mint)}")
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = BravexoFormat.shortenAddress(token.mint),
                            style = MonoMetricSmall,
                            fontSize = 11.sp,
                            color = BravexoTextSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Kopiuj adres mint",
                            tint = BravexoIcePrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Callout Button
                OutlinedButton(
                    onClick = { showCalloutDialog = true },
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("analyzer_callout_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BravexoIcePrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = BravexoIceLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Callout", fontSize = 11.sp, color = BravexoIceLight, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Market Cap", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = BravexoTextMuted)
                    Text(
                        text = BravexoFormat.formatUsdCompact(token.marketCapUsd),
                        style = MonoMetricMedium,
                        fontSize = 16.sp,
                        color = BravexoTextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Cena (SOL)", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = BravexoTextMuted)
                    Text(
                        text = BravexoFormat.formatPriceSol(token.priceSol),
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        color = BravexoIceLight
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Wolumen", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = BravexoTextMuted)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", token.volumeSol)} SOL",
                        style = MonoMetricMedium,
                        fontSize = 13.sp,
                        color = BravexoBuyGreen
                    )
                }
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
                Text(
                    text = if (token.isMigrated) "MIGRATED" else "${String.format(Locale.US, "%.1f", token.bondingCurveProgress)}%",
                    style = MonoMetricSmall,
                    color = if (token.isMigrated) BravexoBuyGreen else BravexoIceLight
                )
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
                        onClick = { onTimeframeSelected(tf) }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                FilterPillChip(
                    label = "Candles",
                    selected = chartStyle == ChartStyle.CANDLES,
                    accent = BravexoIceLight,
                    onClick = { onChartStyleSelected(ChartStyle.CANDLES) }
                )
                FilterPillChip(
                    label = "Area",
                    selected = chartStyle == ChartStyle.AREA,
                    accent = BravexoIceLight,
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
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Odswiez wykres",
                        tint = BravexoIceLight,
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

        // 3. 1:1 PUMP.FUN STYLE BUY / SELL TERMINAL (ZERO SLIPPAGE / SELL BLOCKS)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pump_trade_panel"),
            cornerRadius = 18.dp,
            borderColor = if (isBuyMode) BravexoBuyGreen.copy(alpha = 0.45f) else BravexoSellRose.copy(alpha = 0.45f),
            fillColor = BravexoGlassFillElevated,
            contentPadding = 14.dp
        ) {
            // Buy / Sell Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BravexoBgDeep)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isBuyMode) BravexoBuyGreen else BravexoMidnight)
                        .clickable { isBuyMode = true }
                        .padding(vertical = 10.dp)
                        .testTag("trade_tab_buy"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Buy",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isBuyMode) BravexoBgDeep else BravexoTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!isBuyMode) BravexoSellRose else BravexoMidnight)
                        .clickable { isBuyMode = false }
                        .padding(vertical = 10.dp)
                        .testTag("trade_tab_sell"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sell",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!isBuyMode) BravexoBgDeep else BravexoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isBuyMode) {
                // BUY MODE: Free numeric entry (., supported) for ANY SOL amount up to full MAX balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kwota (SOL)", style = MaterialTheme.typography.labelMedium, color = BravexoTextSecondary)
                    Text(
                        text = "Saldo: ${BravexoFormat.formatSol(wallet.solBalance, 4)}",
                        style = MonoMetricSmall,
                        color = BravexoIceLight
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = buySolInput,
                    onValueChange = { raw ->
                        // Allow digits, dot, and comma freely with zero arbitrary caps!
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        buySolInput = filtered
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_sol_amount_input"),
                    singleLine = true,
                    placeholder = { Text("0.00", color = BravexoTextMuted) },
                    suffix = {
                        Text("SOL", style = MonoMetricMedium, color = BravexoIceLight)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoMetricMedium.copy(fontSize = 17.sp, color = BravexoTextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoBuyGreen,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedContainerColor = BravexoBgDeep,
                        unfocusedContainerColor = BravexoBgDeep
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
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BravexoMidnight)
                                .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(8.dp))
                                .clickable(onClick = action)
                                .padding(vertical = 8.dp)
                                .testTag("buy_preset_${label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MonoMetricSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (label == "MAX") BravexoBuyGreen else BravexoIceLight,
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ilosc (${token.symbol})", style = MaterialTheme.typography.labelMedium, color = BravexoTextSecondary)
                    Text(
                        text = "Masz: ${BravexoFormat.formatTokensCompact(ownedTokens)} (${String.format(Locale.US, "%.3f", estValueSol)} SOL)",
                        style = MonoMetricSmall,
                        color = BravexoIceLight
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
                        Text(token.symbol, style = MonoMetricSmall, color = BravexoSellRose)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoMetricMedium.copy(fontSize = 17.sp, color = BravexoTextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BravexoSellRose,
                        unfocusedBorderColor = BravexoGlassBorder,
                        focusedContainerColor = BravexoBgDeep,
                        unfocusedContainerColor = BravexoBgDeep
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Sell Chips: Reset, 25%, 50%, 75%, 100%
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
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BravexoMidnight)
                                .border(0.8.dp, BravexoGlassBorder, RoundedCornerShape(8.dp))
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
                                fontWeight = FontWeight.SemiBold,
                                color = if (label == "100%") BravexoSellRose else BravexoIceLight,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bonding Curve Quote Preview (x * y = k, 1% Pump.fun fee + Priority Fee)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BravexoBgDeep.copy(alpha = 0.72f))
                    .border(0.7.dp, BravexoGlassBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    valueColor = if (activeQuote.isHighImpactWarning) BravexoWarnAmber else BravexoIceLight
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
                        .border(0.8.dp, BravexoWarnAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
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

            // Place Buy / Sell Order Button (Zero slippage blocking!)
            val canExecute = if (isBuyMode) {
                parsedBuySol > 0.0 && parsedBuySol <= wallet.solBalance + 1e-9
            } else {
                (position?.tokenAmount ?: 0.0) > 0.0 && parsedSellTokens > 0.0
            }

            Button(
                onClick = {
                    if (isBuyMode) {
                        onExecuteBuy(token, parsedBuySol)
                    } else {
                        val owned = position?.tokenAmount ?: 0.0
                        val sellAll = parsedSellTokens >= owned * 0.999
                        onExecuteSell(token.mint, parsedSellTokens, sellAll)
                        if (sellAll) sellTokenInput = ""
                    }
                },
                enabled = canExecute,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(if (isBuyMode) "place_buy_order_button" else "place_sell_order_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBuyMode) BravexoBuyGreen else BravexoSellRose,
                    contentColor = BravexoBgDeep,
                    disabledContainerColor = BravexoMidnight,
                    disabledContentColor = BravexoTextMuted
                )
            ) {
                Text(
                    text = if (isBuyMode) {
                        if (parsedBuySol > wallet.solBalance + 1e-9) "Niewystarczajace saldo SOL"
                        else "Kup ${token.symbol} za ${String.format(Locale.US, "%.3f", parsedBuySol)} SOL"
                    } else {
                        if ((position?.tokenAmount ?: 0.0) <= 0.0) "Brak posiadanych tokenow"
                        else "Sprzedaj ${BravexoFormat.formatTokensCompact(parsedSellTokens)} ${token.symbol}"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        // 4. RISK & MOMENTUM ANALYZER
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = 12.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = BravexoIcePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Risk & Momentum Analyzer",
                    style = MaterialTheme.typography.titleSmall,
                    color = BravexoTextPrimary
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
                        color = if (riskMetrics.devSoldDetected) BravexoSellRose else BravexoBuyGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Sniperzy (pierwsze 15s)", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = BravexoTextSecondary)
                Text(
                    text = "${riskMetrics.sniperCount15s} portfeli (${String.format(Locale.US, "%.2f", riskMetrics.sniperSol15s)} SOL)",
                    style = MonoMetricSmall,
                    color = if (riskMetrics.sniperCount15s > 4) BravexoWarnAmber else BravexoIceLight
                )
            }
        }

        // 5. LIVE TRADE TAPE / MY FILLS
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPillChip(
                    label = "Live Trade Tape (${liveTrades.size})",
                    selected = tapeTabIndex == 0,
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BravexoMidnight.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (t.isBuy) "BUY" else "SELL",
                                    style = MonoMetricSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.3f", t.solAmount)} SOL",
                                    style = MonoMetricSmall,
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
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BravexoMidnight.copy(alpha = 0.8f))
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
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
                                if (!isBuy && f.isClosingTrade) {
                                    Surface(
                                        onClick = { onReplayClip(f) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = BravexoIcePrimary.copy(alpha = 0.2f),
                                        border = BorderStroke(0.8.dp, BravexoIcePrimary)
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
            }
        }
    }

    if (showCalloutDialog) {
        AlertDialog(
            onDismissRequest = { showCalloutDialog = false },
            containerColor = BravexoGlassFillElevated,
            title = { Text("Callout: ${token.symbol}", color = BravexoTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Call MC: ${BravexoFormat.formatUsdCompact(token.marketCapUsd)}",
                        style = MonoMetricSmall,
                        color = BravexoIceLight
                    )
                    OutlinedTextField(
                        value = calloutNote,
                        onValueChange = { calloutNote = it },
                        label = { Text("Teza / notatka") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BravexoIcePrimary,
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
                    colors = ButtonDefaults.buttonColors(containerColor = BravexoIcePrimary, contentColor = BravexoBgDeep)
                ) {
                    Text("Zapisz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalloutDialog = false }) {
                    Text("Anuluj", color = BravexoTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun QuoteLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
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
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BravexoMidnight)
        ) {
            Box(
                modifier = Modifier
                    .weight(buyFraction)
                    .height(7.dp)
                    .background(BravexoBuyGreen)
            )
            Box(
                modifier = Modifier
                    .weight(1f - buyFraction)
                    .height(7.dp)
                    .background(BravexoSellRose)
            )
        }
    }
}
